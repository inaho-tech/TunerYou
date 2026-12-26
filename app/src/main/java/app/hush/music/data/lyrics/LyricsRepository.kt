package app.hush.music.data.lyrics

import app.hush.music.core.database.HushDao
import app.hush.music.core.database.LyricsCacheEntity
import app.hush.music.core.model.LyricsLine
import app.hush.music.core.model.LyricsSegment
import app.hush.music.core.model.LyricsResult
import app.hush.music.core.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import org.json.JSONArray
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class LyricsRepository(
    private val dao: HushDao,
    private val metadataResolver: MusicMetadataResolver,
    private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(12, TimeUnit.SECONDS).build(),
) {
    suspend fun cachedLyrics(trackId: String): LyricsResult? = withContext(Dispatchers.IO) {
        dao.lyrics(trackId)?.let { cached ->
            LyricsResult(parseLrc(cached.syncedLyrics.orEmpty()), cached.plainLyrics, cached.source)
        }
    }

    suspend fun lyrics(track: Track): LyricsResult? = withContext(Dispatchers.IO) {
        cachedLyrics(track.id)?.let { return@withContext it }
        val fastIdentity = metadataResolver.fast(track)
        fetchLyrics(fastIdentity)?.let { fetched ->
            return@withContext cache(track, fetched.synced, fetched.plain, fetched.source)
        }

        // Only fall back to expensive video-description extraction when display metadata misses.
        val detailedIdentity = metadataResolver.resolve(track)
        if (detailedIdentity != fastIdentity) {
            fetchLyrics(detailedIdentity)?.let { fetched ->
                return@withContext cache(track, fetched.synced, fetched.plain, fetched.source)
            }
        }
        null
    }

    private data class FetchedLyrics(
        val synced: String?,
        val plain: String?,
        val source: String,
    )

    private suspend fun fetchLyrics(identity: MusicIdentity): FetchedLyrics? {
        val kugou = kugouLyrics(identity)
        if (kugou != null) return FetchedLyrics(kugou, plainFromLrc(kugou), "KuGou")

        val lrclib = exactMatch(identity) ?: bestSearchMatch(identity)
        val synced = lrclib?.optString("syncedLyrics")?.takeIf(String::isNotBlank)
        val plain = lrclib?.optString("plainLyrics")?.takeIf(String::isNotBlank)
        if (synced != null || plain != null) {
            return FetchedLyrics(synced, plain, "LRCLIB")
        }
        return null
    }

    private suspend fun cache(
        track: Track,
        synced: String?,
        plain: String?,
        source: String,
    ): LyricsResult {
        dao.cacheLyrics(LyricsCacheEntity(track.id, synced, plain, source, System.currentTimeMillis()))
        return LyricsResult(parseLrc(synced.orEmpty()), plain, source)
    }

    private suspend fun exactMatch(identity: MusicIdentity): JSONObject? {
        val builder = "https://lrclib.net/api/get".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", identity.title)
            .addQueryParameter("artist_name", identity.artist)
        if (identity.durationSeconds > 0) {
            builder.addQueryParameter("duration", identity.durationSeconds.toString())
        }
        return requestObject(builder.build().toString())
    }

    private suspend fun bestSearchMatch(identity: MusicIdentity): JSONObject? {
        val url = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", "${identity.artist} ${identity.title}")
            .build()
        val candidates = requestArray(url.toString()) ?: return null
        return (0 until candidates.length())
            .mapNotNull { candidates.optJSONObject(it) }
            .maxByOrNull { candidate -> matchScore(identity, candidate) }
            ?.takeIf { matchScore(identity, it) >= 4 }
    }

    private suspend fun kugouLyrics(identity: MusicIdentity): String? {
        val keyword = "${identity.artist} - ${identity.title}"
        val searchUrl = "https://krcs.kugou.com/search".toHttpUrl().newBuilder()
            .addQueryParameter("ver", "1")
            .addQueryParameter("man", "yes")
            .addQueryParameter("client", "mobi")
            .addQueryParameter("keyword", keyword)
            .build().toString()
        val candidates = requestObject(searchUrl)?.optJSONArray("candidates") ?: return null
        val best = (0 until candidates.length()).mapNotNull(candidates::optJSONObject)
            .maxByOrNull { candidate -> kugouScore(identity, candidate) }
            ?.takeIf { kugouScore(identity, it) >= 7 }
            ?: return null
        val id = best.optString("id").takeIf(String::isNotBlank) ?: return null
        val accessKey = best.optString("accesskey").takeIf(String::isNotBlank) ?: return null
        val downloadUrl = "https://krcs.kugou.com/download".toHttpUrl().newBuilder()
            .addQueryParameter("ver", "1")
            .addQueryParameter("man", "yes")
            .addQueryParameter("client", "pc")
            .addQueryParameter("fmt", "lrc")
            .addQueryParameter("id", id)
            .addQueryParameter("accesskey", accessKey)
            .build().toString()
        val encoded = requestObject(downloadUrl)?.optString("content")?.takeIf(String::isNotBlank)
            ?: return null
        return runCatching {
            String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8)
        }.getOrNull()?.takeIf(String::isNotBlank)
    }

    private fun kugouScore(identity: MusicIdentity, candidate: JSONObject): Int {
        val title = normalize(candidate.optString("song"))
        val artist = normalize(candidate.optString("singer"))
        val expectedTitle = normalize(identity.title)
        val expectedArtist = normalize(identity.artist)
        val durationSeconds = candidate.optLong("duration", 0L) / 1_000
        var score = 0
        if (title == expectedTitle) score += 6 else if (title.contains(expectedTitle) || expectedTitle.contains(title)) score += 3
        if (artist == expectedArtist) score += 4 else if (artist.contains(expectedArtist) || expectedArtist.contains(artist)) score += 2
        if (identity.durationSeconds > 0 && kotlin.math.abs(durationSeconds - identity.durationSeconds) <= 4) score += 3
        return score
    }

    private fun matchScore(identity: MusicIdentity, candidate: JSONObject): Int {
        val expectedTitle = normalize(identity.title)
        val expectedArtist = normalize(identity.artist)
        val title = normalize(candidate.optString("trackName"))
        val artist = normalize(candidate.optString("artistName"))
        val duration = candidate.optDouble("duration", 0.0).toLong()
        var score = 0
        if (title == expectedTitle) score += 5 else if (title.contains(expectedTitle) || expectedTitle.contains(title)) score += 2
        if (artist == expectedArtist) score += 4 else if (artist.contains(expectedArtist) || expectedArtist.contains(artist)) score += 2
        if (identity.durationSeconds > 0 && kotlin.math.abs(duration - identity.durationSeconds) <= 3) score += 3
        return score
    }

    private suspend fun requestObject(url: String): JSONObject? = request(url)?.let {
        runCatching { JSONObject(it) }.getOrNull()
    }

    private suspend fun requestArray(url: String): JSONArray? = request(url)?.let {
        runCatching { JSONArray(it) }.getOrNull()
    }

    private suspend fun request(url: String): String? = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(
            Request.Builder().url(url).header("User-Agent", "TunerYou/${app.hush.music.BuildConfig.VERSION_NAME} (Android)").build(),
        )
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, error: IOException) {
                if (continuation.isActive) continuation.resume(null)
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.use { if (it.isSuccessful) it.body.string() else null }
                if (continuation.isActive) continuation.resume(body)
            }
        })
    }

    companion object {
        private val timestamp = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
        private val inlineTimestamp = Regex("<(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?>")
        private val punctuation = Regex("[^\\p{L}\\p{N}]+")

        private fun normalize(value: String): String = value.lowercase().replace(punctuation, "")

        private fun plainFromLrc(value: String): String = value.lineSequence()
            .map { line -> line.replace(timestamp, "").trim() }
            .filter { it.isNotBlank() && !it.startsWith("[") }
            .joinToString("\n")

        fun parseLrc(value: String): List<LyricsLine> = value.lineSequence().mapNotNull { rawLine ->
            val lineMatch = timestamp.find(rawLine) ?: return@mapNotNull null
            val lineTime = timestampMs(lineMatch) ?: return@mapNotNull null
            val content = rawLine.substring(lineMatch.range.last + 1).trim()
            val inline = inlineTimestamp.findAll(content).toList()
            if (inline.isEmpty()) return@mapNotNull LyricsLine(lineTime, content)

            val cleanText = buildString {
                var cursor = 0
                inline.forEach { marker ->
                    append(content.substring(cursor, marker.range.first))
                    cursor = marker.range.last + 1
                }
                append(content.substring(cursor))
            }.trim()
            val segments = inline.mapIndexedNotNull { index, marker ->
                val start = timestampMs(marker) ?: return@mapIndexedNotNull null
                val rawStart = marker.range.last + 1
                val rawEnd = inline.getOrNull(index + 1)?.range?.first ?: content.length
                val segmentText = content.substring(rawStart, rawEnd)
                val prefix = content.substring(0, rawStart).replace(inlineTimestamp, "").trimStart()
                val startOffset = prefix.length.coerceAtMost(cleanText.length)
                val endOffset = (startOffset + segmentText.length).coerceAtMost(cleanText.length)
                val end = inline.getOrNull(index + 1)?.let(::timestampMs) ?: start + 700
                LyricsSegment(start, end.coerceAtLeast(start + 1), startOffset, endOffset)
            }
            LyricsLine(lineTime, cleanText, segments)
        }.sortedBy { it.timeMs }.toList()

        private fun timestampMs(match: MatchResult): Long? {
            val minutes = match.groupValues[1].toLongOrNull() ?: return null
            val seconds = match.groupValues[2].toLongOrNull() ?: return null
            val fraction = match.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0
            return (minutes * 60 + seconds) * 1_000 + fraction
        }
    }
}
