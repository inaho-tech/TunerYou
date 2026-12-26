package app.hush.music.playback

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import app.hush.music.MainActivity
import app.hush.music.data.extractor.StreamInfoCache
import app.hush.music.data.offline.OfflineMediaStore
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.future
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var session: MediaSession? = null
    private var activeResolution: ListenableFuture<List<MediaItem>>? = null

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        val activityIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .setCallback(ResolverCallback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        activeResolution?.cancel(true)
        serviceScope.cancel()
        session?.let { mediaSession ->
            mediaSession.player.release()
            mediaSession.release()
        }
        session = null
        super.onDestroy()
    }

    private inner class ResolverCallback : MediaSession.Callback {
        @Synchronized
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> {
            // A new selection supersedes every unresolved selection. Cancelling the
            // future lets MediaSession discard a late result from the previous song.
            activeResolution?.cancel(true)
            return serviceScope.future {
                mediaItems.map { item -> resolve(item) }
            }.also { activeResolution = it }
        }

        private suspend fun resolve(item: MediaItem): MediaItem {
            val sourceUrl = item.requestMetadata.mediaUri?.toString()
                ?: item.localConfiguration?.uri?.toString()
                ?: error("The queue item has no source URL")
            val offlineFile = OfflineMediaStore.file(this@PlaybackService, item.mediaId)
            if (offlineFile.isFile) {
                return MediaItem.Builder()
                    .setMediaId(item.mediaId)
                    .setUri(Uri.fromFile(offlineFile))
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(item.mediaMetadata.title)
                            .setArtist(item.mediaMetadata.artist)
                            .setArtworkUri(item.mediaMetadata.artworkUri)
                            .setDurationMs(item.mediaMetadata.durationMs)
                            .setExtras(Bundle().apply {
                                putString(EXTRA_ORIGINAL_URL, sourceUrl)
                                item.mediaMetadata.extras?.getString(EXTRA_QUEUE_TITLE)?.let { putString(EXTRA_QUEUE_TITLE, it) }
                                val playlistId = item.mediaMetadata.extras?.getLong(EXTRA_SOURCE_PLAYLIST_ID, -1L) ?: -1L
                                if (playlistId >= 0) putLong(EXTRA_SOURCE_PLAYLIST_ID, playlistId)
                            })
                            .build(),
                    )
                    .build()
            }
            val info = StreamInfoCache.get(sourceUrl)
            val stream = chooseAudio(info.audioStreams)
            val uri = stream.content.takeIf { it.isNotBlank() }
                ?: error("This track requires YouTube SABR playback, which is unavailable")
            return MediaItem.Builder()
                .setMediaId(info.id)
                .setUri(uri)
                .setMimeType(mimeType(stream))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(info.name)
                        .setArtist(info.uploaderName)
                        .setArtworkUri(item.mediaMetadata.artworkUri)
                        .setDurationMs(info.duration * 1_000)
                        .setExtras(Bundle().apply {
                            putString(EXTRA_ORIGINAL_URL, sourceUrl)
                            item.mediaMetadata.extras?.getString(EXTRA_QUEUE_TITLE)?.let { putString(EXTRA_QUEUE_TITLE, it) }
                            val playlistId = item.mediaMetadata.extras?.getLong(EXTRA_SOURCE_PLAYLIST_ID, -1L) ?: -1L
                            if (playlistId >= 0) putLong(EXTRA_SOURCE_PLAYLIST_ID, playlistId)
                        })
                        .build(),
                )
                .build()
        }

        private fun chooseAudio(streams: List<AudioStream>): AudioStream = streams
            .filter { it.deliveryMethod != DeliveryMethod.SABR && it.content.isNotBlank() }
            .maxByOrNull { it.averageBitrate }
            ?: streams.firstOrNull()
            ?: error("No playable audio stream was returned")

        private fun mimeType(stream: AudioStream): String? = when (stream.deliveryMethod) {
            DeliveryMethod.HLS -> MimeTypes.APPLICATION_M3U8
            DeliveryMethod.DASH -> MimeTypes.APPLICATION_MPD
            else -> stream.format?.mimeType
        }
    }

    companion object {
        const val EXTRA_ORIGINAL_URL = "original_url"
        const val EXTRA_QUEUE_TITLE = "queue_title"
        const val EXTRA_SOURCE_PLAYLIST_ID = "source_playlist_id"
    }
}
