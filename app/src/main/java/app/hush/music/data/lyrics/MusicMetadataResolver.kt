package app.hush.music.data.lyrics

import app.hush.music.core.model.Track
import app.hush.music.data.extractor.StreamInfoCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.stream.StreamInfo

data class MusicIdentity(
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationSeconds: Long,
)

class MusicMetadataResolver {
    fun fast(track: Track): MusicIdentity = fromDisplayMetadata(track)

    suspend fun resolve(track: Track): MusicIdentity = withContext(Dispatchers.IO) {
        val info = runCatching { StreamInfoCache.get(track.url) }.getOrNull()
            ?: return@withContext fromDisplayMetadata(track)
        val description = info.description?.content.orEmpty()
        fromProvidedToYoutube(description, info.duration)
            ?: fromMusicSection(description, info.duration)
            ?: fromDescriptionCredits(description, info.name, info.uploaderName.orEmpty(), info.duration)
            ?: fromTitle(
                title = info.name,
                uploader = info.uploaderName.orEmpty(),
                duration = info.duration,
                tags = info.tags.orEmpty(),
            )
    }

    private fun fromProvidedToYoutube(text: String, duration: Long): MusicIdentity? {
        if (!text.contains("Provided to YouTube by", ignoreCase = true) &&
            !text.contains("YouTube に提供", ignoreCase = true)
        ) return null
        val lines = text.lines().map(String::trim).filter(String::isNotBlank)
        val providedIndex = lines.indexOfFirst {
            it.contains("Provided to YouTube by", true) || it.contains("YouTube に提供", true)
        }
        val credit = lines.drop((providedIndex + 1).coerceAtLeast(0)).firstOrNull { " · " in it }
            ?: return null
        val parts = credit.split(" · ").map(String::trim).filter(String::isNotBlank)
        if (parts.size < 2) return null
        return MusicIdentity(parts.first(), parts.last(), parts.getOrNull(2), duration)
    }

    private fun fromMusicSection(text: String, duration: Long): MusicIdentity? {
        val lines = text.lines().map(String::trim).filter(String::isNotBlank)
        fun valueAfter(vararg labels: String): String? {
            val index = lines.indexOfFirst { line -> labels.any { line.equals(it, true) } }
            return lines.getOrNull(index + 1)?.takeIf { it.length in 1..160 }
        }
        val title = valueAfter("Song", "曲", "楽曲") ?: return null
        val artist = valueAfter("Artist", "アーティスト") ?: return null
        return MusicIdentity(title, artist, valueAfter("Album", "アルバム"), duration)
    }

    private fun fromDescriptionCredits(
        text: String,
        title: String,
        uploader: String,
        duration: Long,
    ): MusicIdentity? {
        val musicCredit = Regex(
            "(?im)^[◆◇]?\\s*(?:music|作詞|作曲|詞・曲)\\s*[：:]\\s*(.+)$",
        ).find(text)?.groupValues?.getOrNull(1)?.trim()
        val artist = musicCredit?.substringBefore("/")?.substringBefore("｜")?.trim()
            ?.takeIf(String::isNotBlank)
            ?: uploaderArtist(uploader).takeIf(String::isNotBlank)
            ?: return null
        val song = quotedSongTitle(cleanTitle(title)) ?: return null
        return MusicIdentity(song, artist, durationSeconds = duration)
    }

    private fun fromTitle(
        title: String,
        uploader: String,
        duration: Long,
        tags: List<String>,
    ): MusicIdentity {
        val cleanedTitle = cleanTitle(title)
        val split = cleanedTitle.split(Regex("\\s[-–—｜|]\\s"), limit = 2)
        val uploaderArtist = uploaderArtist(uploader)
        val likelyArtist = when {
            split.size == 2 && title.startsWith(split[0]) -> split[0]
            uploaderArtist.isNotBlank() -> uploaderArtist
            else -> tags.firstOrNull().orEmpty()
        }
        val likelyTitle = if (split.size == 2) split[1] else quotedSongTitle(cleanedTitle) ?: cleanedTitle
        return MusicIdentity(likelyTitle, likelyArtist, durationSeconds = duration)
    }

    private fun fromDisplayMetadata(track: Track): MusicIdentity {
        val cleaned = cleanTitle(track.title)
        val translatedTitle = cleaned.split(" - ", limit = 2).let { parts ->
            if (parts.size == 2 && parts[0].any { it.code > 127 } && parts[1].any(Char::isLetter)) parts[0] else cleaned
        }
        return MusicIdentity(
        quotedSongTitle(translatedTitle) ?: translatedTitle,
        uploaderArtist(track.artist),
        durationSeconds = track.durationSeconds,
    )
    }

    private fun quotedSongTitle(value: String): String? =
        Regex("^[^『「【]+[『「【](.+?)[』」】]$").matchEntire(value)
            ?.groupValues?.getOrNull(1)?.trim()?.takeIf(String::isNotBlank)

    private fun uploaderArtist(value: String): String = value
        .removeSuffix(" - Topic")
        .removeSuffix(" – Topic")
        .removeSuffix("VEVO")
        .trim()

    private fun cleanTitle(value: String): String = value
        .replace(Regex("(?i)\\s*[\\[(](official\\s*)?(music\\s*)?(video|audio|visualizer|lyric(s)?)(\\s*video)?[\\])]"), "")
        .replace(Regex("(?i)\\s*[\\[(](full|hd|4k)[\\])]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}
