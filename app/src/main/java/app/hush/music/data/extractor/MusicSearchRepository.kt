package app.hush.music.data.extractor

import app.hush.music.core.model.Track
import app.hush.music.core.model.Artist
import app.hush.music.core.model.MusicRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.search.filter.FilterItem
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.ChannelTabInfo
import org.schabi.newpipe.extractor.linkhandler.ChannelTabs
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.playlist.PlaylistInfo

data class ArtistTracksPage(
    val tracks: List<Track>,
    val hasMore: Boolean,
)

class MusicSearchRepository {
    private data class ArtistChannelSource(
        val handler: ListLinkHandler,
        var nextPage: org.schabi.newpipe.extractor.Page,
    )

    private val service: StreamingService = ServiceList.YouTube
    private var currentQuery = ""
    private var currentHandler: SearchQueryHandler? = null
    private var nextPage: org.schabi.newpipe.extractor.Page? = null
    private var artistHandler: SearchQueryHandler? = null
    private var artistNextPage: org.schabi.newpipe.extractor.Page? = null
    private val artistChannelSources = ArrayDeque<ArtistChannelSource>()
    private var artistSessionId: String? = null

    suspend fun search(query: String): List<Track> = withContext(Dispatchers.IO) {
        if (isYoutubeUrl(query)) {
            return@withContext listOf(StreamInfoCache.get(query).toTrack())
        }
        val factory = service.searchQHFactory as YoutubeSearchQueryHandlerFactory
        val handler = factory.fromQuery(
            query.trim(),
            listOf(factory.musicSongsFilter()),
            emptyList(),
        )
        val info = SearchInfo.getInfo(service, handler)
        currentQuery = query
        currentHandler = handler
        nextPage = info.nextPage
        info.relatedItems.mapNotNull(::mapItem).filter(::isUsefulMusicResult)
    }

    suspend fun discover(): List<Track> = withContext(Dispatchers.IO) {
        val factory = service.searchQHFactory as YoutubeSearchQueryHandlerFactory
        val filter = factory.musicSongsFilter()
        val handler = factory.fromQuery("人気の曲", listOf(filter), emptyList())
        SearchInfo.getInfo(service, handler).relatedItems
            .mapNotNull(::mapItem)
            .filter(::isUsefulMusicResult)
            .take(16)
    }

    suspend fun searchArtists(query: String): List<Artist> = withContext(Dispatchers.IO) {
        val factory = service.searchQHFactory as YoutubeSearchQueryHandlerFactory
        val handler = factory.fromQuery(
            query.trim(),
            listOf(factory.filterNamed(YoutubeSearchQueryHandlerFactory.MUSIC_ARTISTS)),
            emptyList(),
        )
        SearchInfo.getInfo(service, handler).relatedItems.mapNotNull(::mapArtist).distinctBy(Artist::id)
    }

    suspend fun searchPlaylists(query: String): List<MusicRelease> = withContext(Dispatchers.IO) {
        val factory = service.searchQHFactory as YoutubeSearchQueryHandlerFactory
        val handler = factory.fromQuery(
            query.trim(),
            listOf(factory.filterNamed(YoutubeSearchQueryHandlerFactory.MUSIC_PLAYLISTS)),
            emptyList(),
        )
        SearchInfo.getInfo(service, handler).relatedItems
            .mapNotNull(::mapRelease)
            .distinctBy(MusicRelease::id)
    }

    suspend fun resolveArtist(name: String): Artist? {
        val results = searchArtists(name)
        val expected = canonicalArtist(name)
        return results.firstOrNull { canonicalArtist(it.name) == expected } ?: results.firstOrNull()
    }

    suspend fun discoverArtists(): List<Artist> = withContext(Dispatchers.IO) {
        val factory = service.searchQHFactory as YoutubeSearchQueryHandlerFactory
        val handler = factory.fromQuery(
            "人気 アーティスト",
            listOf(factory.filterNamed(YoutubeSearchQueryHandlerFactory.MUSIC_ARTISTS)),
            emptyList(),
        )
        SearchInfo.getInfo(service, handler).relatedItems.mapNotNull(::mapArtist).distinctBy(Artist::id).take(12)
    }

    suspend fun artistSongs(artist: Artist): ArtistTracksPage = withContext(Dispatchers.IO) {
        artistChannelSources.clear()
        artistHandler = null
        artistNextPage = null
        artistSessionId = artist.id

        if (artist.url.isNotBlank()) {
            val channelResult = runCatching {
                val channel = ChannelInfo.getInfo(service, artist.url)
                val tab = channel.tab(ChannelTabs.TRACKS)
                tab?.let { it to ChannelTabInfo.getInfo(service, it) }
            }.getOrNull()
            if (channelResult != null) {
                val (handler, info) = channelResult
                info.nextPage?.let { page ->
                    artistChannelSources.addLast(ArtistChannelSource(handler, page))
                }
                val channelTracks = info.relatedItems.asSequence()
                    .mapNotNull(::mapItem)
                    .filter(::isUsefulMusicResult)
                    .toList()
                // The channel TRACKS tab can omit a canonical song while exposing an
                // alternate arrangement. Supplement it with YouTube Music song search.
                val searchableSongs = runCatching { musicSongMatches(artist) }.getOrDefault(emptyList())
                return@withContext ArtistTracksPage(
                    (channelTracks + searchableSongs).distinctBy(Track::id),
                    artistChannelSources.isNotEmpty(),
                )
            }
        }
        val factory = service.searchQHFactory as YoutubeSearchQueryHandlerFactory
        val handler = factory.fromQuery(
            artist.name,
            listOf(factory.musicSongsFilter()),
            emptyList(),
        )
        val firstPage = SearchInfo.getInfo(service, handler)
        artistHandler = handler
        artistNextPage = firstPage.nextPage
        val tracks = firstPage.relatedItems.asSequence().mapNotNull(::mapItem).filter(::isUsefulMusicResult)
            .filter { track -> artistMatches(track.artist, artist.name) }
            .distinctBy(Track::id)
            .toList()
        ArtistTracksPage(tracks, firstPage.nextPage != null)
    }

    suspend fun loadMoreArtistSongs(artist: Artist): ArtistTracksPage = withContext(Dispatchers.IO) {
        if (artistSessionId != artist.id) {
            return@withContext ArtistTracksPage(emptyList(), false)
        }

        while (artistChannelSources.isNotEmpty()) {
            val source = artistChannelSources.first()
            val result = runCatching {
                ChannelTabInfo.getMoreItems(service, source.handler, source.nextPage)
            }.getOrElse {
                artistChannelSources.removeFirst()
                null
            } ?: continue
            val next = result.nextPage
            if (next == null) artistChannelSources.removeFirst() else source.nextPage = next
            val tracks = result.items.asSequence()
                .mapNotNull(::mapItem)
                .filter(::isUsefulMusicResult)
                .distinctBy(Track::id)
                .toList()
            return@withContext ArtistTracksPage(tracks, artistChannelSources.isNotEmpty())
        }

        val searchHandler = artistHandler
        val page = artistNextPage
        if (searchHandler == null || page == null) {
            return@withContext ArtistTracksPage(emptyList(), false)
        }
        val result = SearchInfo.getMoreItems(service, searchHandler, page)
        artistNextPage = result.nextPage
        val tracks = result.items.asSequence().mapNotNull(::mapItem).filter(::isUsefulMusicResult)
            .filter { track -> artistMatches(track.artist, artist.name) }
            .distinctBy(Track::id)
            .toList()
        ArtistTracksPage(tracks, result.nextPage != null)
    }

    suspend fun artistReleases(artist: Artist): List<MusicRelease> = withContext(Dispatchers.IO) {
        if (artist.url.isNotBlank()) {
            val releases = runCatching {
                val channel = ChannelInfo.getInfo(service, artist.url)
                val tab = channel.tab(ChannelTabs.ALBUMS) ?: return@runCatching emptyList()
                ChannelTabInfo.getInfo(service, tab).relatedItems.mapNotNull(::mapRelease)
                    .distinctBy(MusicRelease::id)
            }.getOrNull()
            if (!releases.isNullOrEmpty()) return@withContext releases
        }
        val factory = service.searchQHFactory as YoutubeSearchQueryHandlerFactory
        val handler = factory.fromQuery(
            artist.name,
            listOf(factory.filterNamed(YoutubeSearchQueryHandlerFactory.MUSIC_ALBUMS)),
            emptyList(),
        )
        SearchInfo.getInfo(service, handler).relatedItems.mapNotNull(::mapRelease)
            .filter { release -> artistMatches(release.artist, artist.name) }
            .distinctBy(MusicRelease::id).take(16)
    }

    private fun musicSongMatches(artist: Artist): List<Track> {
        val factory = service.searchQHFactory as YoutubeSearchQueryHandlerFactory
        val handler = factory.fromQuery(
            artist.name,
            listOf(factory.musicSongsFilter()),
            emptyList(),
        )
        return SearchInfo.getInfo(service, handler).relatedItems
            .mapNotNull(::mapItem)
            .filter(::isUsefulMusicResult)
            .filter { track -> artistMatches(track.artist, artist.name) }
            .distinctBy(Track::id)
    }

    suspend fun albumTracks(release: MusicRelease): List<Track> = withContext(Dispatchers.IO) {
        PlaylistInfo.getInfo(service, release.url).relatedItems
            .mapNotNull(::mapItem)
            .filter(::isUsefulMusicResult)
            .distinctBy(Track::id)
    }

    suspend fun relatedTracks(track: Track): List<Track> = withContext(Dispatchers.IO) {
        val factory = service.searchQHFactory as YoutubeSearchQueryHandlerFactory
        val handler = factory.fromQuery(
            "${track.artist} ${track.title}",
            listOf(factory.musicSongsFilter()),
            emptyList(),
        )
        SearchInfo.getInfo(service, handler).relatedItems
            .mapNotNull(::mapItem)
            .filter(::isUsefulMusicResult)
            .filterNot { it.id == track.id }
            .distinctBy(Track::id)
            .take(30)
    }

    suspend fun loadMore(): List<Track> = withContext(Dispatchers.IO) {
        val handler = currentHandler ?: return@withContext emptyList()
        val page = nextPage ?: return@withContext emptyList()
        val result = SearchInfo.getMoreItems(service, handler, page)
        nextPage = result.nextPage
        result.items.mapNotNull(::mapItem).filter(::isUsefulMusicResult)
    }

    suspend fun suggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank() || isYoutubeUrl(query)) return@withContext emptyList()
        val client = JSONObject()
            .put("clientName", "WEB_REMIX")
            .put("clientVersion", YoutubeParsingHelper.getYoutubeMusicClientVersion())
            .put("hl", "ja").put("gl", "JP")
        val payload = JSONObject()
            .put("context", JSONObject().put("client", client))
            .put("input", query)
        val headers = YoutubeParsingHelper.getYoutubeMusicHeaders() +
            ("Content-Type" to listOf("application/json"))
        val response = NewPipe.getDownloader().post(
            "https://music.youtube.com/youtubei/v1/music/get_search_suggestions?prettyPrint=false",
            headers,
            payload.toString().toByteArray(Charsets.UTF_8),
        )
        if (response.responseCode() !in 200..299) return@withContext emptyList()
        val sections = JSONObject(response.responseBody()).optJSONArray("contents") ?: return@withContext emptyList()
        buildList {
            for (index in 0 until sections.length()) {
                val entries = sections.optJSONObject(index)?.optJSONObject("searchSuggestionsSectionRenderer")
                    ?.optJSONArray("contents") ?: continue
                for (entry in 0 until entries.length()) {
                    val suggestion = entries.optJSONObject(entry)?.optJSONObject("searchSuggestionRenderer")
                        ?.optJSONObject("navigationEndpoint")?.optJSONObject("searchEndpoint")
                        ?.optString("query").orEmpty()
                    if (suggestion.isNotBlank()) add(suggestion)
                }
            }
        }.distinct().take(8)
    }

    private fun mapItem(item: InfoItem): Track? = (item as? StreamInfoItem)?.let {
        Track(
            id = it.url.substringAfterLast("=").substringBefore("&").ifBlank { it.url },
            title = it.name,
            artist = it.uploaderName ?: "YouTube Music",
            url = it.url,
            thumbnailUrl = it.thumbnailUrl,
            durationSeconds = it.duration,
            isLive = it.streamType.name.contains("LIVE"),
        )
    }

    private fun mapArtist(item: InfoItem): Artist? = (item as? ChannelInfoItem)?.let {
        Artist(
            id = it.uploaderId?.takeIf(String::isNotBlank) ?: it.url,
            name = it.name,
            url = it.url,
            thumbnailUrl = it.thumbnailUrl,
            subscriberCount = it.subscriberCount.takeIf { count -> count >= 0 },
            verified = it.isVerified,
        )
    }

    private fun mapRelease(item: InfoItem): MusicRelease? = (item as? PlaylistInfoItem)?.let {
        MusicRelease(
            id = it.url,
            title = it.name,
            artist = it.uploaderName ?: "YouTube Music",
            url = it.url,
            thumbnailUrl = it.thumbnailUrl,
            trackCount = it.streamCount.takeIf { count -> count > 0 },
        )
    }

    private fun artistMatches(candidate: String, expected: String): Boolean {
        val wanted = canonicalArtist(expected)
        if (wanted.isBlank()) return false
        val candidateNames = candidate
            .split(Regex("(?i)\\s*(?:,|、|&|＆|×|/|feat\\.?|featuring)\\s*"))
            .map(::canonicalArtist)
            .filter(String::isNotBlank)
        return candidateNames.any { it == wanted } || canonicalArtist(candidate) == wanted
    }

    private fun ChannelInfo.tab(name: String): ListLinkHandler? = tabs.firstOrNull { handler ->
        handler.contentFilters.any { it.name == name }
    }

    private fun canonicalArtist(value: String): String = value.lowercase()
        .replace(Regex("(?i)\\s*[-–—・]?\\s*(official( artist)? channel|topic|vevo)\\s*$"), "")
        .replace(Regex("[^\\p{L}\\p{N}]"), "")

    private fun StreamInfo.toTrack() = Track(
        id = id,
        title = name,
        artist = uploaderName ?: "YouTube",
        url = url,
        thumbnailUrl = getThumbnails().lastOrNull()?.getUrl(),
        durationSeconds = duration,
        isLive = streamType.name.contains("LIVE"),
    )

    private fun isUsefulMusicResult(track: Track): Boolean {
        val haystack = "${track.title} ${track.artist}".lowercase()
        val nonMusicTerms = listOf(
            "workout", "yoga", "news", "trailer", "reaction", "podcast", "interview",
            "how to", "tutorial", "exercise", "breaking news", "ライブ配信", "ニュース",
        )
        return !track.isLive && track.durationSeconds in MIN_DURATION_SECONDS..MAX_DURATION_SECONDS &&
            !track.url.contains("/shorts/") && nonMusicTerms.none(haystack::contains)
    }

    private fun isYoutubeUrl(value: String): Boolean =
        value.startsWith("https://youtu.be/") || value.contains("youtube.com/watch")

    private fun YoutubeSearchQueryHandlerFactory.musicSongsFilter(): FilterItem =
        filterNamed(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS)

    private fun YoutubeSearchQueryHandlerFactory.filterNamed(name: String): FilterItem =
        availableContentFilter.filterGroups.asSequence()
            .flatMap { it.filterItems.asSequence() }
            .first { it.name == name }

    companion object {
        private const val MIN_DURATION_SECONDS = 45L
        private const val MAX_DURATION_SECONDS = 60L * 60L
    }
}
