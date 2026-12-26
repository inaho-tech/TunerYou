package app.hush.music.data.offline

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import app.hush.music.core.database.HushDao
import app.hush.music.core.database.toOfflineEntity
import app.hush.music.core.database.toTrackModel
import app.hush.music.core.model.Track
import app.hush.music.core.model.artworkCandidates
import app.hush.music.core.model.isLocalArtworkUri
import app.hush.music.data.extractor.StreamInfoCache
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod

data class OfflineDownloadState(
    val progress: Float = 0f,
    val error: String? = null,
)

object OfflineMediaStore {
    private const val DIRECTORY = "offline_audio"

    fun file(context: Context, trackId: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(trackId.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return File(File(context.filesDir, DIRECTORY).apply { mkdirs() }, "$digest.media")
    }
}

object OfflineArtworkStore {
    private const val DIRECTORY = "offline_artwork"

    fun file(context: Context, trackId: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(trackId.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return File(File(context.filesDir, DIRECTORY).apply { mkdirs() }, "$digest.artwork")
    }

    fun uriIfPresent(context: Context, trackId: String): String? =
        file(context, trackId).takeIf(File::isFile)?.let { Uri.fromFile(it).toString() }
}

class OfflineRepository(
    context: Context,
    private val dao: HushDao,
) {
    private val appContext = context.applicationContext
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
    val tracks = dao.offlineTracks().map { entries -> entries.map { it.toTrackModel() } }
    val downloadStates = dao.offlineTracks().map { entries ->
        entries.filter { it.downloadStatus != STATUS_COMPLETE }.associate { entry ->
            entry.trackId to OfflineDownloadState(
                progress = entry.downloadProgress.coerceIn(0, 100) / 100f,
                error = entry.downloadError,
            )
        }
    }

    fun isDownloaded(trackId: String): Boolean = OfflineMediaStore.file(appContext, trackId).isFile

    suspend fun enqueue(track: Track) = withContext(Dispatchers.IO) {
        val target = OfflineMediaStore.file(appContext, track.id)
        val partial = File(target.parentFile, "${target.name}.part")
        val existing = dao.offlineTrack(track.id)
        if (target.isFile && existing?.downloadStatus == STATUS_COMPLETE) {
            val artworkUri = saveArtwork(track) ?: existing.thumbnailUrl
            if (artworkUri != existing.thumbnailUrl) {
                dao.upsertOfflineTrack(existing.copy(thumbnailUrl = artworkUri))
            }
            return@withContext
        }
        dao.upsertOfflineTrack(
            track.toOfflineEntity(
                localPath = target.absolutePath,
                mimeType = existing?.mimeType,
                fileSize = partial.length(),
                downloadedAt = existing?.downloadedAt ?: System.currentTimeMillis(),
                downloadStatus = STATUS_QUEUED,
                downloadProgress = existing?.downloadProgress ?: 0,
            ).copy(thumbnailUrl = existing?.thumbnailUrl ?: track.thumbnailUrl),
        )
        val request = OneTimeWorkRequestBuilder<OfflineDownloadWorker>()
            .setInputData(track.toDownloadWorkData())
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .addTag(DOWNLOAD_TAG)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            workName(track.id),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    suspend fun performDownload(track: Track) = withContext(Dispatchers.IO) {
        val existing = dao.offlineTrack(track.id)
        if (isDownloaded(track.id) && existing?.downloadStatus == STATUS_COMPLETE) {
            val artworkUri = saveArtwork(track) ?: existing.thumbnailUrl
            if (artworkUri != existing.thumbnailUrl) {
                dao.upsertOfflineTrack(existing.copy(thumbnailUrl = artworkUri))
            }
            return@withContext
        }
        val target = OfflineMediaStore.file(appContext, track.id)
        val temporary = File(target.parentFile, "${target.name}.part")
        var lastPercent = dao.offlineTrack(track.id)?.downloadProgress ?: 0
        dao.updateOfflineDownload(track.id, STATUS_DOWNLOADING, lastPercent, null, temporary.length())
        try {
            val info = StreamInfoCache.get(track.url)
            val stream = chooseDownloadableAudio(info.audioStreams)
            var resumeOffset = temporary.length()
            val requestBuilder = Request.Builder()
                .url(stream.content)
                .header("User-Agent", USER_AGENT)
            if (resumeOffset > 0L) requestBuilder.header("Range", "bytes=$resumeOffset-")
            val request = requestBuilder.build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("ダウンロードに失敗しました (${response.code})")
                val body = response.body ?: error("音声データがありません")
                val append = resumeOffset > 0L && response.code == 206
                if (!append) {
                    resumeOffset = 0L
                    temporary.delete()
                }
                val responseLength = body.contentLength()
                val total = if (responseLength > 0L) resumeOffset + responseLength else -1L
                var copied = resumeOffset
                body.byteStream().use { input ->
                    FileOutputStream(temporary, append).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            copied += count
                            if (total > 0) {
                                val percent = ((copied * 100) / total).toInt().coerceIn(0, 100)
                                if (percent == lastPercent) continue
                                lastPercent = percent
                                dao.updateOfflineDownload(track.id, STATUS_DOWNLOADING, percent, null, copied)
                            }
                        }
                    }
                }
                if (!temporary.renameTo(target)) {
                    temporary.copyTo(target, overwrite = true)
                    temporary.delete()
                }
                val artworkUri = saveArtwork(track)
                dao.upsertOfflineTrack(
                    track.toOfflineEntity(
                        localPath = target.absolutePath,
                        mimeType = stream.format?.mimeType,
                        fileSize = target.length(),
                    ).copy(thumbnailUrl = artworkUri ?: track.thumbnailUrl),
                )
            }
        } catch (cancelled: CancellationException) {
            dao.updateOfflineDownload(track.id, STATUS_QUEUED, lastPercent, null, temporary.length())
            throw cancelled
        } catch (error: Throwable) {
            dao.updateOfflineDownload(
                track.id,
                STATUS_FAILED,
                lastPercent,
                error.message ?: "ダウンロードできませんでした",
                temporary.length(),
            )
            throw error
        }
    }

    suspend fun remove(trackId: String) = withContext(Dispatchers.IO) {
        val entry = dao.offlineTrack(trackId)
        entry?.localPath?.let(::File)?.delete()
        val target = OfflineMediaStore.file(appContext, trackId)
        target.delete()
        File(target.parentFile, "${target.name}.part").delete()
        entry?.thumbnailUrl
            ?.takeIf(String::isLocalArtworkUri)
            ?.let { localUri ->
                Uri.parse(localUri).path
                    ?.takeIf(String::isNotBlank)
                    ?.let { path -> runCatching { File(path).delete() } }
            }
        val artwork = OfflineArtworkStore.file(appContext, trackId)
        artwork.delete()
        File(artwork.parentFile, "${artwork.name}.part").delete()
        WorkManager.getInstance(appContext).cancelUniqueWork(workName(trackId))
        dao.deleteOfflineTrack(trackId)
    }

    private fun saveArtwork(track: Track): String? {
        OfflineArtworkStore.uriIfPresent(appContext, track.id)?.let { return it }
        val target = OfflineArtworkStore.file(appContext, track.id)
        val temporary = File(target.parentFile, "${target.name}.part")
        track.artworkCandidates()
            .asSequence()
            .filter { it.startsWith("https://") || it.startsWith("http://") }
            .forEach { source ->
                val saved = runCatching {
                    val request = Request.Builder().url(source).header("User-Agent", USER_AGENT).build()
                    client.newCall(request).execute().use responseUse@ { response ->
                        if (!response.isSuccessful) return@responseUse false
                        val body = response.body ?: return@responseUse false
                        val declaredSize = body.contentLength()
                        if (declaredSize > MAX_ARTWORK_BYTES) return@responseUse false
                        temporary.delete()
                        var copied = 0L
                        var tooLarge = false
                        body.byteStream().use { input ->
                            FileOutputStream(temporary).use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    copied += count
                                    if (copied > MAX_ARTWORK_BYTES) {
                                        tooLarge = true
                                        break
                                    }
                                    output.write(buffer, 0, count)
                                }
                            }
                        }
                        if (tooLarge) {
                            temporary.delete()
                            return@responseUse false
                        }
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(temporary.absolutePath, bounds)
                        if (bounds.outWidth < MIN_ARTWORK_EDGE || bounds.outHeight < MIN_ARTWORK_EDGE) {
                            temporary.delete()
                            return@responseUse false
                        }
                        if (!temporary.renameTo(target)) {
                            temporary.copyTo(target, overwrite = true)
                            temporary.delete()
                        }
                        true
                    }
                }.getOrDefault(false)
                if (saved) return Uri.fromFile(target).toString()
                temporary.delete()
            }
        return null
    }

    private fun chooseDownloadableAudio(streams: List<AudioStream>): AudioStream = streams
        .filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.content.isNotBlank() }
        .maxByOrNull { it.averageBitrate }
        ?: error("オフライン保存できる音声形式がありません")

    private companion object {
        const val STATUS_QUEUED = "queued"
        const val STATUS_DOWNLOADING = "downloading"
        const val STATUS_FAILED = "failed"
        const val STATUS_COMPLETE = "complete"
        const val DOWNLOAD_TAG = "hush.offline.download"
        const val MAX_ARTWORK_BYTES = 12L * 1024L * 1024L
        const val MIN_ARTWORK_EDGE = 200

        fun workName(trackId: String) = "offline-download-$trackId"

        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/128.0 Mobile Safari/537.36"
    }
}
