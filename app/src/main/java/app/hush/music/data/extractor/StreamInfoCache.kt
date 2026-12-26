package app.hush.music.data.extractor

import android.os.SystemClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.util.concurrent.ConcurrentHashMap
import java.util.LinkedHashMap

/** Shares expensive YouTube extraction between playback and lyrics. */
object StreamInfoCache {
    private const val MAX_AGE_MS = 15 * 60 * 1_000L
    private const val MAX_ENTRIES = 64
    private data class Entry(val info: StreamInfo, val storedAt: Long)

    private val entries = LinkedHashMap<String, Entry>(16, .75f, true)
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<Result<StreamInfo>>>()

    fun invalidate(url: String) {
        synchronized(entries) { entries.remove(url) }
    }

    suspend fun get(url: String): StreamInfo {
        val now = SystemClock.elapsedRealtime()
        synchronized(entries) {
            entries[url]?.takeIf { now - it.storedAt < MAX_AGE_MS }?.let { return it.info }
        }

        val request = CompletableDeferred<Result<StreamInfo>>()
        val existing = inFlight.putIfAbsent(url, request)
        if (existing != null) return existing.await().getOrThrow()

        val result = runCatching { withContext(Dispatchers.IO) { StreamInfo.getInfo(url) } }
        result.getOrNull()?.let {
            synchronized(entries) {
                entries[url] = Entry(it, SystemClock.elapsedRealtime())
                if (entries.size > MAX_ENTRIES) entries.entries.iterator().run { next(); remove() }
            }
        }
        request.complete(result)
        inFlight.remove(url, request)
        return result.getOrThrow()
    }
}
