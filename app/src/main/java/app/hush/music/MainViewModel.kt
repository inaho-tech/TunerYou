package app.hush.music

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.hush.music.core.model.LyricsResult
import app.hush.music.core.model.Track
import app.hush.music.core.settings.AppFontOption
import app.hush.music.core.model.Artist
import app.hush.music.core.model.Playlist
import app.hush.music.core.model.MusicRelease
import app.hush.music.data.extractor.ArtistTracksPage
import app.hush.music.playback.PlaybackConnection
import app.hush.music.playback.PlaybackUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

data class SearchUiState(
    val query: String = "",
    val results: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<MusicRelease> = emptyList(),
    val mode: SearchMode = SearchMode.Songs,
    val suggestions: List<String> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
)

enum class SearchMode { Songs, Artists, Playlists }

data class ArtistPageUiState(
    val artist: Artist? = null,
    val tracks: List<Track> = emptyList(),
    val releases: List<MusicRelease> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val catalogProgress: String? = null,
    val error: String? = null,
)

data class PlaylistPageUiState(
    val playlist: Playlist? = null,
    val tracks: List<Track> = emptyList(),
)

data class ReleasePageUiState(
    val release: MusicRelease? = null,
    val tracks: List<Track> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val isPlaylist: Boolean = false,
)

data class RecommendationsUiState(
    val trackId: String? = null,
    val tracks: List<Track> = emptyList(),
    val loading: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as HushApplication).container
    private val playback = PlaybackConnection(application)
    private val mutableSearch = MutableStateFlow(SearchUiState())
    val search: StateFlow<SearchUiState> = mutableSearch.asStateFlow()
    val playbackState = playback.uiState
    val favorites = container.library.favorites.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recent = container.library.recent.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val mostPlayed = container.library.mostPlayed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val history = container.library.searchHistory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val playlists = container.library.playlists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val followedArtists = container.library.followedArtists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val offlineTracks = container.offline.tracks.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val offlineDownloadStates = container.offline.downloadStates.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val isOnline = container.network.isOnline
    private val mutableOfflineNotice = MutableStateFlow<String?>(null)
    val offlineNotice: StateFlow<String?> = mutableOfflineNotice.asStateFlow()
    val reduceMotion = container.settings.reduceMotion.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val darkTheme = container.settings.darkTheme.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val lyricsFontScale = container.settings.lyricsFontScale.stateIn(viewModelScope, SharingStarted.Eagerly, 1f)
    val appFont = container.settings.appFont.stateIn(viewModelScope, SharingStarted.Eagerly, AppFontOption.Current)
    val hideNavigationBar = container.settings.hideNavigationBar.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val hideStatusBar = container.settings.hideStatusBar.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private var suggestionJob: Job? = null
    private var searchPaginationJob: Job? = null
    private var searchJob: Job? = null
    private var lyricsJob: Job? = null
    private var recommendationJob: Job? = null
    private val mutableLyrics = MutableStateFlow<LyricsResult?>(null)
    val lyrics: StateFlow<LyricsResult?> = mutableLyrics.asStateFlow()
    private val mutableLyricsError = MutableStateFlow<String?>(null)
    val lyricsError: StateFlow<String?> = mutableLyricsError.asStateFlow()
    private val mutablePosition = MutableStateFlow(0L to 0L)
    val position: StateFlow<Pair<Long, Long>> = mutablePosition.asStateFlow()
    private val mutableArtistPage = MutableStateFlow(ArtistPageUiState())
    val artistPage: StateFlow<ArtistPageUiState> = mutableArtistPage.asStateFlow()
    private var artistPageJob: Job? = null
    private var artistSearchHasMore = false
    private val mutablePlaylistPage = MutableStateFlow(PlaylistPageUiState())
    val playlistPage: StateFlow<PlaylistPageUiState> = mutablePlaylistPage.asStateFlow()
    private var playlistTracksJob: Job? = null
    private val mutableReleasePage = MutableStateFlow(ReleasePageUiState())
    val releasePage: StateFlow<ReleasePageUiState> = mutableReleasePage.asStateFlow()
    private val mutableRecommendations = MutableStateFlow(RecommendationsUiState())
    val recommendations: StateFlow<RecommendationsUiState> = mutableRecommendations.asStateFlow()
    private val mutableCurrentRemotePlaylist = MutableStateFlow<MusicRelease?>(null)
    val currentRemotePlaylist: StateFlow<MusicRelease?> = mutableCurrentRemotePlaylist.asStateFlow()
    private val mutableCurrentRemoteIsPlaylist = MutableStateFlow(false)
    val currentRemoteIsPlaylist: StateFlow<Boolean> = mutableCurrentRemoteIsPlaylist.asStateFlow()

    init {
        viewModelScope.launch {
            isOnline.collect { online ->
                if (!online) mutableOfflineNotice.value = "オフラインモードです。保存済みの曲のみ再生できます。"
            }
        }
        viewModelScope.launch {
            playbackState
                .map { it.current }
                .distinctUntilChangedBy { it?.id }
                .collect { track ->
                    lyricsJob?.cancel()
                    recommendationJob?.cancel()
                    mutableLyrics.value = null
                    mutableLyricsError.value = null
                    mutableRecommendations.value = RecommendationsUiState(trackId = track?.id, loading = track != null)
                    if (track != null) {
                        lyricsJob = viewModelScope.launch {
                            fetchLyricsFor(track)
                        }
                        recommendationJob = viewModelScope.launch {
                            if (!isOnline.value) {
                                mutableRecommendations.value = RecommendationsUiState(track.id, emptyList(), loading = false)
                                return@launch
                            }
                            val related = runCatching { container.search.relatedTracks(track) }.getOrDefault(emptyList())
                            if (playbackState.value.current?.id == track.id) {
                                mutableRecommendations.value = RecommendationsUiState(track.id, related, loading = false)
                            }
                        }
                    }
                }
        }
        viewModelScope.launch {
            while (isActive) {
                mutablePosition.value = playback.position()
                delay(200)
            }
        }
    }

    fun updateQuery(value: String) {
        suggestionJob?.cancel()
        searchJob?.cancel()
        searchPaginationJob?.cancel()
        val query = value.trim()
        val local = history.value.filter { query.isNotEmpty() && it.contains(query, ignoreCase = true) }.take(8)
        mutableSearch.value = mutableSearch.value.copy(
            query = value,
            results = emptyList(),
            artists = emptyList(),
            playlists = emptyList(),
            suggestions = local,
            loading = false,
            loadingMore = false,
            error = null,
        )
        if (query.isNotEmpty()) {
            suggestionJob = viewModelScope.launch {
                delay(280)
                val remote = if (isOnline.value) {
                    try {
                        container.search.suggestions(query)
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        emptyList()
                    }
                } else emptyList()
                if (mutableSearch.value.query == value) {
                    mutableSearch.value = mutableSearch.value.copy(
                        suggestions = (local + remote).distinctBy { it.lowercase() }.take(8),
                    )
                }
            }
        }
    }

    fun search(query: String = search.value.query) {
        if (query.isBlank()) return
        suggestionJob?.cancel()
        searchPaginationJob?.cancel()
        searchJob?.cancel()
        if (!isOnline.value) {
            mutableSearch.value = mutableSearch.value.copy(
                query = query,
                results = emptyList(),
                artists = emptyList(),
                playlists = emptyList(),
                loading = false,
                loadingMore = false,
                suggestions = emptyList(),
                error = "オフライン中は検索できません。ライブラリの「オフライン」を利用してください。",
            )
            return
        }
        mutableSearch.value = mutableSearch.value.copy(query = query, loading = true, suggestions = emptyList(), error = null)
        searchJob = viewModelScope.launch {
            runCatching {
                container.library.rememberSearch(query)
                supervisorScope {
                    val songs = async { runCatching { container.search.search(query) } }
                    val artists = async { runCatching { container.search.searchArtists(query) } }
                    val playlists = async { runCatching { container.search.searchPlaylists(query) } }
                    val songResult = songs.await()
                    val artistResult = artists.await()
                    val playlistResult = playlists.await()
                    if (songResult.isFailure && artistResult.isFailure && playlistResult.isFailure) throw songResult.exceptionOrNull()!!
                    Triple(
                        songResult.getOrDefault(emptyList()),
                        artistResult.getOrDefault(emptyList()),
                        playlistResult.getOrDefault(emptyList()),
                    )
                }
            }.onSuccess { (songs, artists, playlists) ->
                if (mutableSearch.value.query != query) return@onSuccess
                mutableSearch.value = mutableSearch.value.copy(results = songs, artists = artists, playlists = playlists, loading = false)
            }.onFailure { error ->
                if (mutableSearch.value.query != query) return@onFailure
                Log.e("hush.search", "Music search failed for query=$query", error)
                mutableSearch.value = mutableSearch.value.copy(loading = false, error = friendlyError(error))
            }
        }
    }

    fun loadMore() {
        if (!isOnline.value || search.value.loadingMore || search.value.mode != SearchMode.Songs) return
        mutableSearch.value = mutableSearch.value.copy(loadingMore = true)
        searchPaginationJob = viewModelScope.launch {
            try {
                val more = container.search.loadMore()
                mutableSearch.value = mutableSearch.value.copy(
                    results = (mutableSearch.value.results + more).distinctBy(Track::id),
                    loadingMore = false,
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableSearch.value = mutableSearch.value.copy(loadingMore = false)
            }
        }
    }

    fun setSearchMode(mode: SearchMode) {
        if (mutableSearch.value.mode == mode) return
        mutableSearch.value = mutableSearch.value.copy(
            mode = mode,
            loadingMore = false,
        )
    }

    fun openArtist(artist: Artist) {
        artistPageJob?.cancel()
        artistSearchHasMore = false
        mutableArtistPage.value = ArtistPageUiState(
            artist = artist,
            loading = true,
        )
        artistPageJob = viewModelScope.launch {
            val cachedTracks = runCatching { container.library.cachedArtistTracks(artist.id) }.getOrDefault(emptyList())
            if (cachedTracks.isNotEmpty() && mutableArtistPage.value.artist?.id == artist.id) {
                mutableArtistPage.value = ArtistPageUiState(
                    artist = artist,
                    tracks = cachedTracks,
                    loading = false,
                    loadingMore = true,
                    catalogProgress = "保存済みの${cachedTracks.size}曲を表示 · 最新情報を確認中",
                )
            }
            if (!isOnline.value) {
                mutableArtistPage.value = mutableArtistPage.value.copy(
                    loading = false,
                    loadingMore = false,
                    catalogProgress = null,
                    error = if (cachedTracks.isEmpty()) "このアーティストはオフラインでは開けません。" else null,
                )
                return@launch
            }
            runCatching {
                supervisorScope {
                    val tracks = async {
                        runCatching { container.search.artistSongs(artist) }
                            .getOrDefault(ArtistTracksPage(emptyList(), false))
                    }
                    val releases = async { runCatching { container.search.artistReleases(artist) }.getOrDefault(emptyList()) }
                    tracks.await() to releases.await()
                }
            }
                .onSuccess { (page, releases) ->
                    if (mutableArtistPage.value.artist?.id == artist.id) {
                        artistSearchHasMore = page.hasMore
                        val youtubeMusicTracks = page.tracks.distinctBy(Track::id)
                        val initialTracks = if (cachedTracks.isNotEmpty()) {
                            (youtubeMusicTracks + cachedTracks).distinctBy(Track::id)
                        } else {
                            youtubeMusicTracks
                        }
                        mutableArtistPage.value = ArtistPageUiState(
                            artist = artist,
                            tracks = initialTracks,
                            releases = releases,
                            loading = false,
                            loadingMore = cachedTracks.isEmpty() && (page.hasMore || releases.isNotEmpty()),
                            catalogProgress = if (cachedTracks.isEmpty() && (page.hasMore || releases.isNotEmpty())) "曲一覧を取得中 · ${initialTracks.size}曲" else null,
                        )
                    }
                    if (cachedTracks.isNotEmpty()) {
                        if (mutableArtistPage.value.artist?.id == artist.id) {
                            runCatching { container.library.cacheArtistTracks(artist.id, mutableArtistPage.value.tracks) }
                                .onFailure { Log.w("hush.artist", "Artist cache refresh failed for ${artist.id}", it) }
                            mutableArtistPage.value = mutableArtistPage.value.copy(
                                loading = false,
                                loadingMore = false,
                                catalogProgress = null,
                            )
                        }
                        return@onSuccess
                    }
                    var loadedPages = 1
                    while (
                        artistSearchHasMore &&
                        loadedPages < MAX_AUTOMATIC_ARTIST_PAGES &&
                        mutableArtistPage.value.artist?.id == artist.id
                    ) {
                        delay(ARTIST_REQUEST_INTERVAL_MS)
                        val next = try {
                            container.search.loadMoreArtistSongs(artist)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Throwable) {
                            artistSearchHasMore = false
                            break
                        }
                        artistSearchHasMore = next.hasMore
                        loadedPages++
                        val current = mutableArtistPage.value
                        val merged = (current.tracks + next.tracks).distinctBy(Track::id)
                        mutableArtistPage.value = current.copy(
                            tracks = merged,
                            catalogProgress = "チャンネルから取得中 · ${merged.size}曲",
                        )
                    }
                    releases.take(MAX_AUTOMATIC_RELEASES).forEachIndexed { index, release ->
                        if (mutableArtistPage.value.artist?.id != artist.id) return@forEachIndexed
                        delay(ARTIST_REQUEST_INTERVAL_MS)
                        val releaseTracks = runCatching { container.search.albumTracks(release) }.getOrDefault(emptyList())
                        val current = mutableArtistPage.value
                        val merged = (current.tracks + releaseTracks).distinctBy(Track::id)
                        mutableArtistPage.value = current.copy(
                            tracks = merged,
                            catalogProgress = "作品 ${index + 1}/${minOf(releases.size, MAX_AUTOMATIC_RELEASES)} · ${merged.size}曲",
                        )
                    }
                    if (mutableArtistPage.value.artist?.id == artist.id) {
                        runCatching {
                            container.library.cacheArtistTracks(artist.id, mutableArtistPage.value.tracks)
                        }.onFailure { Log.w("hush.artist", "Artist cache update failed for ${artist.id}", it) }
                        mutableArtistPage.value = mutableArtistPage.value.copy(loadingMore = false, catalogProgress = null)
                    }
                }
                .onFailure { error ->
                    if (mutableArtistPage.value.artist?.id == artist.id) {
                        val current = mutableArtistPage.value
                        mutableArtistPage.value = if (current.tracks.isNotEmpty()) {
                            current.copy(loading = false, loadingMore = false, catalogProgress = null)
                        } else {
                            ArtistPageUiState(artist, loading = false, error = friendlyError(error))
                        }
                    }
                }
        }
    }

    fun closeArtist() {
        artistPageJob?.cancel()
        mutableArtistPage.value = ArtistPageUiState()
    }

    fun openRelease(release: MusicRelease) {
        openRelease(release, isPlaylist = false)
    }

    fun openSearchPlaylist(release: MusicRelease) {
        openRelease(release, isPlaylist = true)
    }

    private fun openRelease(release: MusicRelease, isPlaylist: Boolean) {
        if (!isOnline.value) {
            mutableReleasePage.value = ReleasePageUiState(
                release = release,
                loading = false,
                error = "アルバムやプレイリストの取得には通信が必要です。",
                isPlaylist = isPlaylist,
            )
            return
        }
        mutableReleasePage.value = ReleasePageUiState(release = release, loading = true, isPlaylist = isPlaylist)
        viewModelScope.launch {
            runCatching { container.search.albumTracks(release) }
                .onSuccess { tracks ->
                    if (mutableReleasePage.value.release?.id == release.id) {
                        mutableReleasePage.value = ReleasePageUiState(release, tracks, loading = false, isPlaylist = isPlaylist)
                    }
                }
                .onFailure { error ->
                    if (mutableReleasePage.value.release?.id == release.id) {
                        mutableReleasePage.value = ReleasePageUiState(release = release, loading = false, error = friendlyError(error), isPlaylist = isPlaylist)
                    }
                }
        }
    }

    fun closeRelease() { mutableReleasePage.value = ReleasePageUiState() }

    fun openCurrentArtist() {
        val track = playbackState.value.current ?: return
        viewModelScope.launch {
            val resolved = (if (isOnline.value) {
                runCatching { container.search.resolveArtist(track.artist) }.getOrNull()
            } else null) ?: Artist(
                    id = track.artist.lowercase(),
                    name = track.artist,
                    url = "",
                    thumbnailUrl = null,
                )
            if (playbackState.value.current?.id != track.id) return@launch
            container.library.refreshFollowedArtist(resolved)
            closeRelease()
            openArtist(resolved)
        }
    }

    fun openPlaylist(playlist: Playlist) {
        playlistTracksJob?.cancel()
        mutablePlaylistPage.value = PlaylistPageUiState(playlist)
        playlistTracksJob = viewModelScope.launch {
            container.library.playlistTracks(playlist.id).collect { tracks ->
                if (mutablePlaylistPage.value.playlist?.id == playlist.id) {
                    mutablePlaylistPage.value = PlaylistPageUiState(playlist, tracks)
                }
            }
        }
    }

    fun closePlaylist() {
        playlistTracksJob?.cancel()
        mutablePlaylistPage.value = PlaylistPageUiState()
    }

    fun createPlaylist(name: String, track: Track? = null) = viewModelScope.launch {
        val id = container.library.createPlaylist(name)
        if (track != null) container.library.addToPlaylist(id, track)
    }

    fun addToPlaylist(playlistId: Long, track: Track) = viewModelScope.launch {
        container.library.addToPlaylist(playlistId, track)
    }

    fun removeFromPlaylist(playlistId: Long, trackId: String) = viewModelScope.launch {
        container.library.removeFromPlaylist(playlistId, trackId)
    }

    fun deletePlaylist(playlistId: Long) = viewModelScope.launch {
        container.library.deletePlaylist(playlistId)
        if (mutablePlaylistPage.value.playlist?.id == playlistId) closePlaylist()
    }

    fun play(track: Track, queue: List<Track> = search.value.results.ifEmpty { listOf(track) }) {
        val playableQueue = offlineQueueOrNull(track, queue) ?: return
        mutableCurrentRemotePlaylist.value = null
        mutableCurrentRemoteIsPlaylist.value = false
        playback.play(track, playableQueue)
        viewModelScope.launch {
            container.library.markPlayed(track)
        }
    }

    fun playFromPlaylist(track: Track, queue: List<Track>, playlistId: Long, playlistName: String) {
        val playableQueue = offlineQueueOrNull(track, queue) ?: return
        mutableCurrentRemotePlaylist.value = null
        mutableCurrentRemoteIsPlaylist.value = false
        playback.play(track, playableQueue, playlistName, playlistId)
        viewModelScope.launch { container.library.markPlayed(track) }
    }

    fun playFromLibrary(track: Track, queue: List<Track>, collectionName: String) {
        val playableQueue = offlineQueueOrNull(track, queue) ?: return
        mutableCurrentRemotePlaylist.value = null
        mutableCurrentRemoteIsPlaylist.value = false
        playback.play(track, playableQueue, collectionName, null)
        viewModelScope.launch { container.library.markPlayed(track) }
    }

    fun playFromArtist(track: Track, queue: List<Track>, artist: Artist) {
        val playableQueue = offlineQueueOrNull(track, queue) ?: return
        mutableCurrentRemotePlaylist.value = null
        mutableCurrentRemoteIsPlaylist.value = false
        playback.play(track, playableQueue, artist.name, null)
        viewModelScope.launch { container.library.markPlayed(track) }
    }

    fun playFromCurrentQueue(track: Track) {
        val current = playbackState.value
        val playableQueue = offlineQueueOrNull(track, current.queue) ?: return
        playback.play(track, playableQueue, current.queueTitle, current.sourcePlaylistId)
        viewModelScope.launch { container.library.markPlayed(track) }
    }

    fun playFromSearchPlaylist(track: Track, queue: List<Track>, playlist: MusicRelease, isPlaylist: Boolean = true) {
        val playableQueue = offlineQueueOrNull(track, queue) ?: return
        mutableCurrentRemotePlaylist.value = playlist
        mutableCurrentRemoteIsPlaylist.value = isPlaylist
        playback.play(track, playableQueue, playlist.title, null)
        viewModelScope.launch { container.library.markPlayed(track) }
    }

    fun loadLyrics(track: Track) {
        lyricsJob?.cancel()
        mutableLyricsError.value = null
        mutableLyrics.value = null
        lyricsJob = viewModelScope.launch { fetchLyricsFor(track) }
    }

    private suspend fun fetchLyricsFor(track: Track) {
        try {
            val result = if (isOnline.value) {
                withTimeout(LYRICS_TIMEOUT_MS) { container.lyrics.lyrics(track) }
            } else {
                container.lyrics.cachedLyrics(track.id)
            }
            if (playbackState.value.current?.id != track.id) return
            if (result != null) {
                mutableLyrics.value = result
                mutableLyricsError.value = null
            } else {
                mutableLyricsError.value = if (isOnline.value) {
                    "この曲の歌詞を見つけられませんでした。"
                } else {
                    "この曲の歌詞はオフラインに保存されていません。"
                }
            }
        } catch (_: TimeoutCancellationException) {
            if (playbackState.value.current?.id == track.id) {
                mutableLyricsError.value = "歌詞の取得に時間がかかりすぎました。もう一度お試しください。"
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            Log.e("hush.lyrics", "Lyrics failed for ${track.url}", error)
            if (playbackState.value.current?.id == track.id) {
                mutableLyricsError.value = friendlyError(error)
            }
        }
    }

    fun toggleFavorite(track: Track) = viewModelScope.launch { container.library.toggleFavorite(track) }
    fun toggleOffline(track: Track) = viewModelScope.launch {
        if (container.offline.isDownloaded(track.id)) {
            container.offline.remove(track.id)
        } else if (!isOnline.value) {
            mutableOfflineNotice.value = "ダウンロードには通信が必要です。"
        } else {
            runCatching { container.offline.enqueue(track) }
                .onFailure { mutableOfflineNotice.value = it.message ?: "オフライン保存に失敗しました。" }
        }
    }
    fun consumeOfflineNotice() { mutableOfflineNotice.value = null }
    fun toggleFollow(artist: Artist) = viewModelScope.launch { container.library.toggleFollow(artist) }
    fun togglePlayback() = playback.toggle()
    fun next() {
        if (isOnline.value) playback.next() else offlineAdjacent(1)
    }
    fun previous() {
        if (isOnline.value) playback.previous() else offlineAdjacent(-1)
    }
    fun seekTo(value: Long) = playback.seekTo(value)
    fun toggleShuffle() = playback.setShuffle(!playbackState.value.shuffleEnabled)
    fun cycleRepeat() {
        val next = when (playbackState.value.repeatMode) {
            androidx.media3.common.Player.REPEAT_MODE_OFF -> androidx.media3.common.Player.REPEAT_MODE_ALL
            androidx.media3.common.Player.REPEAT_MODE_ALL -> androidx.media3.common.Player.REPEAT_MODE_ONE
            else -> androidx.media3.common.Player.REPEAT_MODE_OFF
        }
        playback.setRepeat(next)
    }
    fun setPlaybackSpeed(value: Float) = playback.setSpeed(value)
    fun setReduceMotion(value: Boolean) = viewModelScope.launch { container.settings.setReduceMotion(value) }
    fun setHideNavigationBar(value: Boolean) = viewModelScope.launch { container.settings.setHideNavigationBar(value) }
    fun setHideStatusBar(value: Boolean) = viewModelScope.launch { container.settings.setHideStatusBar(value) }
    fun setDarkTheme(value: Boolean) = viewModelScope.launch { container.settings.setDarkTheme(value) }
    fun setLyricsFontScale(value: Float) = viewModelScope.launch { container.settings.setLyricsFontScale(value) }
    fun setAppFont(value: AppFontOption) = viewModelScope.launch { container.settings.setAppFont(value) }

    private fun offlineQueueOrNull(track: Track, queue: List<Track>): List<Track>? {
        if (isOnline.value) return queue
        if (!container.offline.isDownloaded(track.id)) {
            mutableOfflineNotice.value = "この曲はオフラインに保存されていません。"
            return null
        }
        return queue.filter { container.offline.isDownloaded(it.id) }
            .ifEmpty { listOf(track) }
    }

    private fun offlineAdjacent(direction: Int) {
        val current = playbackState.value
        val available = current.queue.filter { container.offline.isDownloaded(it.id) }
        val index = available.indexOfFirst { it.id == current.current?.id }
        val target = available.getOrNull(index + direction) ?: return
        playback.play(target, available, current.queueTitle, current.sourcePlaylistId)
        viewModelScope.launch { container.library.markPlayed(target) }
    }

    private fun friendlyError(error: Throwable): String = when {
        error.message?.contains("429") == true -> "検索が一時的に制限されています。少し待って再試行してください。"
        else -> error.message ?: "音楽を取得できませんでした。"
    }

    override fun onCleared() {
        playback.release()
        super.onCleared()
    }

    companion object {
        private const val ARTIST_REQUEST_INTERVAL_MS = 450L
        private const val MAX_AUTOMATIC_ARTIST_PAGES = 24
        private const val MAX_AUTOMATIC_RELEASES = 40
        private const val LYRICS_TIMEOUT_MS = 25_000L
    }
}
