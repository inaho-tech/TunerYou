package app.hush.music.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkTest {
    @Test
    fun localArtworkIsAlwaysTheOnlyPreferredCandidate() {
        val track = track(thumbnailUrl = "file:///data/user/0/app.hush.music/files/offline_artwork/a.artwork")

        assertEquals(listOf(track.thumbnailUrl), track.artworkCandidates())
    }

    @Test
    fun youtubeCandidatesPreferHighResolutionAndKeepOriginalFallback() {
        val track = track(thumbnailUrl = "https://example.com/original.jpg")

        val candidates = track.artworkCandidates()
        assertTrue(candidates.first().endsWith("/maxresdefault.jpg"))
        assertEquals(track.thumbnailUrl, candidates.last())
    }

    private fun track(thumbnailUrl: String?) = Track(
        id = "dQw4w9WgXcQ",
        title = "Title",
        artist = "Artist",
        url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        thumbnailUrl = thumbnailUrl,
        durationSeconds = 120,
    )
}
