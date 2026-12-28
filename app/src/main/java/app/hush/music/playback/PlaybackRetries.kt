package app.hush.music.playback

import kotlinx.coroutines.delay
import java.io.IOException
import kotlinx.coroutines.CancellationException

/** One budget shared by URL extraction and playback for this selection. */
internal class PlaybackRetries(var used: Int = 0, private val restricted: (Throwable) -> Boolean = { false }) {
    suspend fun <T> resolve(retrying: Boolean = false, load: suspend () -> T): T {
        if (retrying) waitForRetry()
        while (true) {
            try {
                return load()
            } catch (failure: Exception) {
                val causes = generateSequence<Throwable>(failure) { it.cause }.toList()
                if (used >= LIMIT || causes.none { it is IOException } || causes.any {
                        it is CancellationException || restricted(it)
                    }) throw failure
                waitForRetry()
            }
        }
    }

    private suspend fun waitForRetry() {
        check(used < LIMIT)
        delay(1_000L shl used)
        used++
    }

    companion object {
        const val LIMIT = 3
    }
}
