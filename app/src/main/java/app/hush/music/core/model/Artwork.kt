package app.hush.music.core.model

/** Artwork sources ordered from the best usable image to the original fallback. */
fun Track.artworkCandidates(): List<String> {
    val original = thumbnailUrl
    if (original.isLocalArtworkUri()) return listOfNotNull(original)

    val videoId = id.takeIf { it.matches(YOUTUBE_VIDEO_ID) }
        ?: YOUTUBE_URL_VIDEO_ID.find(url)?.groupValues?.getOrNull(1)
    return buildList {
        if (videoId != null) {
            add("https://i.ytimg.com/vi/$videoId/maxresdefault.jpg")
            add("https://i.ytimg.com/vi/$videoId/sddefault.jpg")
            add("https://i.ytimg.com/vi/$videoId/hqdefault.jpg")
        }
        original?.let(::add)
    }.distinct()
}

fun String?.isLocalArtworkUri(): Boolean =
    this?.startsWith("file://", ignoreCase = true) == true ||
        this?.startsWith("content://", ignoreCase = true) == true

private val YOUTUBE_VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")
private val YOUTUBE_URL_VIDEO_ID = Regex("(?:v=|youtu\\.be/)([A-Za-z0-9_-]{11})")
