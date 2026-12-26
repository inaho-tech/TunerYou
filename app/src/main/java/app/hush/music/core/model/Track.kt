package app.hush.music.core.model

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val url: String,
    val thumbnailUrl: String?,
    val durationSeconds: Long,
    val isLive: Boolean = false,
    val source: String = "YouTube",
)

data class Artist(
    val id: String,
    val name: String,
    val url: String,
    val thumbnailUrl: String?,
    val subscriberCount: Long? = null,
    val verified: Boolean = false,
)

data class Playlist(
    val id: Long,
    val name: String,
    val createdAt: Long,
)

data class MusicRelease(
    val id: String,
    val title: String,
    val artist: String,
    val url: String,
    val thumbnailUrl: String?,
    val trackCount: Long? = null,
)

data class LyricsSegment(
    val startMs: Long,
    val endMs: Long,
    val startOffset: Int,
    val endOffset: Int,
)

data class LyricsLine(
    val timeMs: Long,
    val text: String,
    val segments: List<LyricsSegment> = emptyList(),
)

data class LyricsResult(
    val lines: List<LyricsLine>,
    val plainText: String?,
    val source: String,
)
