package app.hush.music.playback

import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackRetriesTest {
    @Test fun stopsAfterThreeSpacedRetries() = runTest {
        val times = mutableListOf<Long>()
        val result = runCatching {
            PlaybackRetries().resolve<Unit> {
                times.add(currentTime)
                throw IOException()
            }
        }
        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals(listOf(0L, 1000L, 3000L, 7000L), times)
    }

    @Test fun extractionAndPlayerShareBudget() = runTest {
        val retries = PlaybackRetries()
        retries.resolve { if (retries.used == 0) throw IOException() }
        val next = PlaybackRetries(retries.used)
        next.resolve(retrying = true) { if (next.used == 2) throw IOException() }
        assertEquals(3, next.used)
        assertEquals(7000L, currentTime)
    }

    @Test fun stopsImmediatelyWhenRestricted() = runTest {
        val retries = PlaybackRetries { it is IllegalAccessException }
        val result = runCatching {
            retries.resolve<Unit> { throw IOException(IllegalAccessException()) }
        }
        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals(0, retries.used)
    }
}
