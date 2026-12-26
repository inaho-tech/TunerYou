package app.hush.music.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsRepositoryTest {
    @Test
    fun parsesAndSortsLrcTimestamps() {
        val result = LyricsRepository.parseLrc("[00:12.50]later\n[00:01.005]first")
        assertEquals("first", result.first().text)
        assertEquals(1_005L, result.first().timeMs)
        assertEquals(12_500L, result.last().timeMs)
    }

    @Test
    fun parsesEnhancedLrcWithoutChangingVisibleJapaneseText() {
        val result = LyricsRepository.parseLrc(
            "[00:10.00]<00:10.00>君<00:10.40>の<00:10.70>声",
        ).single()

        assertEquals("君の声", result.text)
        assertEquals(3, result.segments.size)
        assertEquals(0, result.segments.first().startOffset)
        assertEquals(1, result.segments.first().endOffset)
        assertEquals(10_400L, result.segments[1].startMs)
        assertEquals(3, result.segments.last().endOffset)
    }
}
