@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package app.hush.music.ui

import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import kotlin.math.roundToInt
import android.app.Activity
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.content.ContextCompat
import app.hush.music.MainViewModel
import app.hush.music.SearchUiState
import app.hush.music.SearchMode
import app.hush.music.ArtistPageUiState
import app.hush.music.PlaylistPageUiState
import app.hush.music.ReleasePageUiState
import app.hush.music.RecommendationsUiState
import app.hush.music.core.model.Artist
import app.hush.music.core.model.Playlist
import app.hush.music.core.model.MusicRelease
import app.hush.music.core.model.LyricsResult
import app.hush.music.core.model.Track
import app.hush.music.core.model.artworkCandidates
import app.hush.music.core.settings.AppFontOption
import app.hush.music.R
import app.hush.music.BuildConfig
import app.hush.music.data.offline.OfflineDownloadState
import app.hush.music.playback.PlaybackUiState
import app.hush.music.playback.PlaybackService
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import kotlinx.coroutines.delay
import kotlin.math.abs

private val Ink = Color(0xFF09090B)
private val Paper = Color(0xFFF5F2EC)
private val Muted: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val PlayerContent: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onBackground

private enum class Destination(val label: String, val icon: Int) {
    Home("ホーム", Keyline.House),
    Search("検索", Keyline.Search),
    Library("ライブラリ", Keyline.Books),
    Settings("設定", Keyline.Gear),
}

private enum class LibraryPage { Overview, Offline, Favorites, History, Playlists, Artists }

private enum class ContentPage { Main, Playlist, Artist, Release }

private fun libraryPageForQueue(name: String): LibraryPage? = when (name) {
    "お気に入り" -> LibraryPage.Favorites
    "再生履歴" -> LibraryPage.History
    "ダウンロード" -> LibraryPage.Offline
    else -> null
}

private data class OfflineUiActions(
    val downloadedIds: Set<String> = emptySet(),
    val states: Map<String, OfflineDownloadState> = emptyMap(),
    val toggle: (Track) -> Unit = {},
)

private val LocalOfflineUiActions = staticCompositionLocalOf { OfflineUiActions() }

private const val ARTIST_TRACK_DISPLAY_PAGE_SIZE = 20

private val MushinFontFamily = FontFamily(Font(R.font.mushin))

private fun AppFontOption.toFontFamily(): FontFamily = when (this) {
    AppFontOption.Current -> FontFamily.Default
    AppFontOption.Mincho -> FontFamily.Serif
    AppFontOption.Mushin -> MushinFontFamily
}

private fun typographyFor(fontFamily: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = fontFamily),
    )
}

@Composable
private fun ScreenHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        modifier = modifier.padding(top = 8.dp, bottom = 13.dp),
        fontSize = 31.sp,
        lineHeight = 37.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.05).sp,
    )
}

@Composable
private fun NavigationHeader(
    title: String,
    meta: String? = null,
    contentDescription: String,
    onBack: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(42.dp).clickable(onClick = onBack),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .72f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                KeylineIcon(Keyline.ArrowLeft, contentDescription, size = 21.dp)
            }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                title,
                fontSize = 27.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-.75).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            meta?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, lineHeight = 15.sp)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onBackground) {
    Text(
        title,
        modifier = modifier,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-.35).sp,
        color = color,
    )
}

@Composable
fun HushApp(viewModel: MainViewModel, playOpeningAnimation: Boolean = true) {
    val deviceDarkTheme = isSystemInDarkTheme()
    val rootView = LocalView.current
    val hideNavigationBar by viewModel.hideNavigationBar.collectAsStateWithLifecycle()
    val hideStatusBar by viewModel.hideStatusBar.collectAsStateWithLifecycle()
    LaunchedEffect(rootView, hideNavigationBar, hideStatusBar) {
        val window = (rootView.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, rootView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (hideNavigationBar) hide(WindowInsetsCompat.Type.navigationBars())
            else show(WindowInsetsCompat.Type.navigationBars())
            if (hideStatusBar) hide(WindowInsetsCompat.Type.statusBars())
            else show(WindowInsetsCompat.Type.statusBars())
        }
    }
    SideEffect {
        val window = (rootView.context as? Activity)?.window ?: return@SideEffect
        window.navigationBarColor = if (deviceDarkTheme) AndroidColor.BLACK else AndroidColor.WHITE
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, rootView).isAppearanceLightNavigationBars = !deviceDarkTheme
    }
    val dark by viewModel.darkTheme.collectAsStateWithLifecycle()
    val playerState by viewModel.playbackState.collectAsStateWithLifecycle()
    val recoveringTrack by PlaybackService.recoveringTrack.collectAsStateWithLifecycle()
    val playback = if (recoveringTrack != null && playerState.current?.id == recoveringTrack) {
        playerState.copy(isLoading = true, error = null)
    } else playerState
    val position by viewModel.position.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val mostPlayed by viewModel.mostPlayed.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val followedArtists by viewModel.followedArtists.collectAsStateWithLifecycle()
    val offlineTracks by viewModel.offlineTracks.collectAsStateWithLifecycle()
    val offlineDownloadStates by viewModel.offlineDownloadStates.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val offlineNotice by viewModel.offlineNotice.collectAsStateWithLifecycle()
    val playlistPage by viewModel.playlistPage.collectAsStateWithLifecycle()
    val releasePage by viewModel.releasePage.collectAsStateWithLifecycle()
    val recommendations by viewModel.recommendations.collectAsStateWithLifecycle()
    val currentRemotePlaylist by viewModel.currentRemotePlaylist.collectAsStateWithLifecycle()
    val currentRemoteIsPlaylist by viewModel.currentRemoteIsPlaylist.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val lyrics by viewModel.lyrics.collectAsStateWithLifecycle()
    val lyricsError by viewModel.lyricsError.collectAsStateWithLifecycle()
    val artistPage by viewModel.artistPage.collectAsStateWithLifecycle()
    val reduceMotion by viewModel.reduceMotion.collectAsStateWithLifecycle()
    val lyricsFontScale by viewModel.lyricsFontScale.collectAsStateWithLifecycle()
    val appFont by viewModel.appFont.collectAsStateWithLifecycle()
    var destination by remember { mutableStateOf(Destination.Home) }
    var libraryPage by remember { mutableStateOf(LibraryPage.Overview) }
    val destinationHistory = remember { mutableStateListOf<Destination>() }
    var fullPlayer by remember { mutableStateOf(false) }
    var openingVisible by remember { mutableStateOf(playOpeningAnimation) }
    var pendingOfflineDownload by remember { mutableStateOf<Track?>(null) }
    var pendingOfflineRemoval by remember { mutableStateOf<Track?>(null) }
    var retainedPlaylistPage by remember { mutableStateOf(playlistPage) }
    var retainedArtistPage by remember { mutableStateOf(artistPage) }
    var retainedReleasePage by remember { mutableStateOf(releasePage) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    val artworkAccent = rememberArtworkAccent(playback.current)
    val offlineTrackIds = offlineTracks.mapTo(mutableSetOf()) { it.id }
    val completedOfflineTrackIds = offlineTrackIds - offlineDownloadStates.keys
    val contentPage = when {
        releasePage.release != null -> ContentPage.Release
        artistPage.artist != null -> ContentPage.Artist
        playlistPage.playlist != null -> ContentPage.Playlist
        else -> ContentPage.Main
    }
    if (playlistPage.playlist != null) SideEffect { retainedPlaylistPage = playlistPage }
    if (artistPage.artist != null) SideEffect { retainedArtistPage = artistPage }
    if (releasePage.release != null) SideEffect { retainedReleasePage = releasePage }

    LaunchedEffect(playOpeningAnimation) {
        if (playOpeningAnimation) {
            delay(1_700)
            openingVisible = false
        }
    }
    LaunchedEffect(playback.error, playback.current?.id) {
        val message = playback.error ?: return@LaunchedEffect
        kotlinx.coroutines.delay(2500)
        android.widget.Toast.makeText(rootView.context, message, android.widget.Toast.LENGTH_SHORT).show()
    }
    LaunchedEffect(offlineNotice) {
        if (offlineNotice != null) {
            delay(4_000)
            viewModel.consumeOfflineNotice()
        }
    }

    fun navigateTo(next: Destination) {
        viewModel.closeArtist()
        viewModel.closePlaylist()
        viewModel.closeRelease()
        if (next == destination) return
        destinationHistory.add(destination)
        destination = next
    }

    BackHandler(enabled = fullPlayer || releasePage.release != null || artistPage.artist != null || playlistPage.playlist != null || destination != Destination.Home || destinationHistory.isNotEmpty()) {
        when {
            fullPlayer -> fullPlayer = false
            releasePage.release != null -> viewModel.closeRelease()
            artistPage.artist != null -> viewModel.closeArtist()
            playlistPage.playlist != null -> viewModel.closePlaylist()
            destinationHistory.isNotEmpty() -> destination = destinationHistory.removeAt(destinationHistory.lastIndex)
            destination != Destination.Home -> destination = Destination.Home
        }
    }

    val lightPrimary = if (artworkAccent.luminance() > .72f) lerp(artworkAccent, Ink, .35f) else artworkAccent

    val targetScheme = if (dark) darkColorScheme(
        background = lerp(Ink, artworkAccent, .10f),
        surface = lerp(Color(0xFF111114), artworkAccent, .15f),
        surfaceVariant = lerp(Color(0xFF1B1B1F), artworkAccent, .22f),
        onBackground = Paper,
        onSurface = Paper,
        onSurfaceVariant = Color(0xFFAAA7A2),
        primary = artworkAccent,
        onPrimary = if (artworkAccent.luminance() > .42f) Ink else Paper,
    ) else lightColorScheme(
        background = lerp(Paper, artworkAccent, .07f),
        surface = lerp(Color.White, artworkAccent, .08f),
        surfaceVariant = lerp(Color(0xFFE8E4DD), artworkAccent, .16f),
        onBackground = Ink,
        onSurface = Ink,
        primary = lightPrimary,
        onPrimary = if (lightPrimary.luminance() > .48f) Ink else Paper,
        onSurfaceVariant = Color(0xFF625F5A),
    )
    val background by animateColorAsState(targetScheme.background, tween(520), label = "theme-background")
    val surface by animateColorAsState(targetScheme.surface, tween(520), label = "theme-surface")
    val surfaceVariant by animateColorAsState(targetScheme.surfaceVariant, tween(520), label = "theme-surface-variant")
    val onBackground by animateColorAsState(targetScheme.onBackground, tween(440), label = "theme-on-background")
    val onSurface by animateColorAsState(targetScheme.onSurface, tween(440), label = "theme-on-surface")
    val onSurfaceVariant by animateColorAsState(targetScheme.onSurfaceVariant, tween(440), label = "theme-on-surface-variant")
    val primary by animateColorAsState(targetScheme.primary, tween(520), label = "theme-primary")
    val onPrimary by animateColorAsState(targetScheme.onPrimary, tween(440), label = "theme-on-primary")
    val scheme = if (dark) darkColorScheme(
        background = background,
        surface = surface,
        surfaceVariant = surfaceVariant,
        onBackground = onBackground,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        primary = primary,
        onPrimary = onPrimary,
    ) else lightColorScheme(
        background = background,
        surface = surface,
        surfaceVariant = surfaceVariant,
        onBackground = onBackground,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        primary = primary,
        onPrimary = onPrimary,
    )
    val appFontFamily = remember(appFont) { appFont.toFontFamily() }
    val appTypography = remember(appFontFamily) { typographyFor(appFontFamily) }

    MaterialTheme(colorScheme = scheme, typography = appTypography) {
        val updates = rememberAppUpdates()
        CompositionLocalProvider(
            LocalOfflineUiActions provides OfflineUiActions(
                downloadedIds = completedOfflineTrackIds,
                states = offlineDownloadStates,
                toggle = { track ->
                    when {
                        track.id in completedOfflineTrackIds -> pendingOfflineRemoval = track
                        !isOnline -> viewModel.toggleOffline(track)
                        else -> pendingOfflineDownload = track
                    }
                },
            ),
        ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    Column {
                        playback.current?.let { track ->
                            MiniPlayer(
                                track = track,
                                playback = playback,
                                position = position,
                                onOpen = { fullPlayer = true },
                                onToggle = viewModel::togglePlayback,
                                onNext = viewModel::next,
                            )
                        }
                        BottomNav(destination, ::navigateTo)
                    }
                },
            ) { padding ->
                AnimatedContent(
                    targetState = contentPage,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        val initialDepth = when (initialState) {
                            ContentPage.Main -> 0
                            ContentPage.Release -> 2
                            else -> 1
                        }
                        val targetDepth = when (targetState) {
                            ContentPage.Main -> 0
                            ContentPage.Release -> 2
                            else -> 1
                        }
                        if (reduceMotion) {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                        } else if (targetDepth > initialDepth) {
                            (slideInHorizontally(tween(420)) { it } + fadeIn(tween(280))) togetherWith
                                (slideOutHorizontally(tween(360)) { -it / 3 } + fadeOut(tween(220)))
                        } else {
                            (slideInHorizontally(tween(420)) { -it / 3 } + fadeIn(tween(280))) togetherWith
                                (slideOutHorizontally(tween(360)) { it } + fadeOut(tween(220)))
                        }
                    },
                    label = "content-page",
                ) { targetPage ->
                    when (targetPage) {
                        ContentPage.Release -> ReleaseDetailScreen(
                            state = if (releasePage.release != null) releasePage else retainedReleasePage,
                            favorites = favorites,
                            playlists = playlists,
                            onBack = viewModel::closeRelease,
                            onPlay = { track, queue ->
                                val displayed = if (releasePage.release != null) releasePage else retainedReleasePage
                                displayed.release?.let { release ->
                                    viewModel.playFromSearchPlaylist(track, queue, release, displayed.isPlaylist)
                                } ?: viewModel.play(track, queue)
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAddToPlaylist = viewModel::addToPlaylist,
                            onCreatePlaylist = { name, track -> viewModel.createPlaylist(name, track) },
                            modifier = Modifier.padding(padding),
                        )
                        ContentPage.Artist -> ArtistScreen(
                            state = if (artistPage.artist != null) artistPage else retainedArtistPage,
                            isFollowed = followedArtists.any {
                                val displayedArtist = (if (artistPage.artist != null) artistPage else retainedArtistPage).artist
                                it.id == displayedArtist?.id || it.name.equals(displayedArtist?.name, ignoreCase = true)
                            },
                            onBack = viewModel::closeArtist,
                            onPlay = { track, queue ->
                                (if (artistPage.artist != null) artistPage else retainedArtistPage).artist?.let { artist ->
                                    viewModel.playFromArtist(track, queue, artist)
                                }
                            },
                            onOpenRelease = viewModel::openRelease,
                            onToggleFollow = viewModel::toggleFollow,
                            favorites = favorites,
                            playlists = playlists,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAddToPlaylist = viewModel::addToPlaylist,
                            onCreatePlaylist = { name, track -> viewModel.createPlaylist(name, track) },
                            modifier = Modifier.padding(padding),
                        )
                        ContentPage.Playlist -> PlaylistDetailScreen(
                            state = if (playlistPage.playlist != null) playlistPage else retainedPlaylistPage,
                            onBack = viewModel::closePlaylist,
                            onPlay = { track, queue ->
                                (if (playlistPage.playlist != null) playlistPage else retainedPlaylistPage).playlist?.let { playlist ->
                                    viewModel.playFromPlaylist(track, queue, playlist.id, playlist.name)
                                }
                            },
                            onRemove = viewModel::removeFromPlaylist,
                            onDelete = viewModel::deletePlaylist,
                            favorites = favorites,
                            playlists = playlists,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAddToPlaylist = viewModel::addToPlaylist,
                            onCreatePlaylist = { name, track -> viewModel.createPlaylist(name, track) },
                            modifier = Modifier.padding(padding),
                        )
                        ContentPage.Main -> AnimatedContent(
                            targetState = destination,
                            modifier = Modifier.padding(padding),
                            label = "destination",
                        ) { page ->
                            when (page) {
                                Destination.Home -> HomeScreen(
                                    recent = recent,
                                    mostPlayed = mostPlayed,
                                    favorites = favorites,
                                    followedArtists = followedArtists,
                                    play = viewModel::play,
                                    openArtist = viewModel::openArtist,
                                )
                                Destination.Search -> SearchScreen(search, history, favorites, playlists, viewModel)
                                Destination.Library -> LibraryScreen(
                                    favorites, recent, offlineTracks, playlists, followedArtists,
                                    libraryPage,
                                    reduceMotion,
                                    { libraryPage = it },
                                    { track, queue, page ->
                                        val name = when (page) {
                                            LibraryPage.Offline -> "ダウンロード"
                                            LibraryPage.History -> "再生履歴"
                                            LibraryPage.Favorites -> "お気に入り"
                                            else -> "ライブラリ"
                                        }
                                        viewModel.playFromLibrary(track, queue, name)
                                    },
                                    viewModel::openPlaylist, viewModel::openArtist, viewModel::createPlaylist,
                                    viewModel::toggleFavorite, viewModel::addToPlaylist,
                                    { name, track -> viewModel.createPlaylist(name, track) },
                                )
                                Destination.Settings -> SettingsScreen(dark, reduceMotion, lyricsFontScale, appFont, hideNavigationBar, updates, viewModel)
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = fullPlayer && playback.current != null,
                enter = fadeIn() + scaleIn(initialScale = if (reduceMotion) 1f else .96f, animationSpec = spring()),
                exit = fadeOut() + scaleOut(targetScale = if (reduceMotion) 1f else .97f),
            ) {
                playback.current?.let { track ->
                    FullPlayer(
                        track = track,
                        playback = playback,
                        position = position,
                        lyrics = lyrics,
                        lyricsError = lyricsError,
                        lyricsFontScale = lyricsFontScale,
                        reduceMotion = reduceMotion,
                        darkMode = dark,
                        isFavorite = favorites.any { it.id == track.id },
                        favoriteIds = favorites.mapTo(mutableSetOf()) { it.id },
                        playlists = playlists,
                        recommendations = recommendations,
                        currentRemotePlaylist = currentRemotePlaylist,
                        currentRemoteIsPlaylist = currentRemoteIsPlaylist,
                        onClose = { fullPlayer = false },
                        onToggle = viewModel::togglePlayback,
                        onNext = viewModel::next,
                        onPrevious = viewModel::previous,
                        onSeek = viewModel::seekTo,
                        onFavorite = { viewModel.toggleFavorite(track) },
                        onToggleTrackFavorite = viewModel::toggleFavorite,
                        onShuffle = viewModel::toggleShuffle,
                        onRepeat = viewModel::cycleRepeat,
                        onSpeed = viewModel::setPlaybackSpeed,
                        onAddToPlaylist = { playlistId -> viewModel.addToPlaylist(playlistId, track) },
                        onCreatePlaylist = { name -> viewModel.createPlaylist(name, track) },
                        onRemoveFromPlaylist = viewModel::removeFromPlaylist,
                        onAddTrackToPlaylist = viewModel::addToPlaylist,
                        onCreatePlaylistWithTrack = { name, selected -> viewModel.createPlaylist(name, selected) },
                        onArtist = { fullPlayer = false; viewModel.openCurrentArtist() },
                        onPlayRecommendation = { selected -> viewModel.play(selected, recommendations.tracks) },
                        onOpenPlaylist = { playlist -> fullPlayer = false; viewModel.openPlaylist(playlist) },
                        onOpenLibraryQueue = { queueName ->
                            libraryPageForQueue(queueName)?.let { targetPage ->
                                libraryPage = targetPage
                                fullPlayer = false
                                navigateTo(Destination.Library)
                            }
                        },
                        onOpenRemotePlaylist = { playlist, isPlaylist ->
                            fullPlayer = false
                            if (isPlaylist) viewModel.openSearchPlaylist(playlist) else viewModel.openRelease(playlist)
                        },
                        onRetryLyrics = { viewModel.loadLyrics(track) },
                        isOnline = isOnline,
                    )
                }
            }
            AnimatedVisibility(
                visible = openingVisible,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(300)) + scaleOut(targetScale = 1.015f, animationSpec = tween(320)),
            ) {
                OpeningAnimation(reduceMotion = reduceMotion, deviceDarkTheme = deviceDarkTheme)
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
                    .background(if (deviceDarkTheme) Color.Black else Color.White),
            )
            AnimatedVisibility(
                visible = (!isOnline || offlineNotice != null) && !openingVisible,
                modifier = Modifier.align(Alignment.TopCenter),
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
            ) {
                Surface(
                    modifier = Modifier.statusBarsPadding().padding(top = 8.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .96f),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KeylineIcon(Keyline.MusicNotes, "オフライン", size = 17.dp, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            offlineNotice ?: "オフラインモード",
                            Modifier.padding(start = 8.dp).widthIn(max = 290.dp),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        }
        pendingOfflineDownload?.let { track ->
            OfflineDownloadConfirmationDialog(
                track = track,
                onDismiss = { pendingOfflineDownload = null },
                onConfirm = {
                    pendingOfflineDownload = null
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(rootView.context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    viewModel.toggleOffline(track)
                },
            )
        }
        pendingOfflineRemoval?.let { track ->
            OfflineRemovalConfirmationDialog(
                track = track,
                onDismiss = { pendingOfflineRemoval = null },
                onConfirm = {
                    pendingOfflineRemoval = null
                    viewModel.toggleOffline(track)
                },
            )
        }
        }
    }
}

@Composable
private fun OfflineRemovalConfirmationDialog(
    track: Track,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = Color(0xFFFF6B6B).copy(alpha = .14f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    KeylineIcon(Keyline.Close, "ダウンロードを削除", size = 25.dp, tint = Color(0xFFFF6B6B))
                }
            }
        },
        title = { Text("ダウンロードを削除しますか？", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Artwork(track, Modifier.size(54.dp))
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                        Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Muted, fontSize = 13.sp)
                    }
                }
                Text(
                    "この端末に保存した音源・ジャケット・歌詞を削除します。お気に入りやプレイリストからは削除されません。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("端末から削除", color = Color(0xFFFF6B6B), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
    )
}

@Composable
private fun OfflineDownloadConfirmationDialog(
    track: Track,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val context = LocalContext.current
    val estimatedBytes = remember(track.id, track.durationSeconds) {
        track.durationSeconds.takeIf { it > 0 }?.let { duration ->
            // The repository selects the best progressive audio stream. 256 kbps is
            // intentionally conservative so the confirmation does not understate usage.
            duration * 256_000L / 8L
        }
    }
    val availableBytes = remember {
        runCatching { android.os.StatFs(context.filesDir.absolutePath).availableBytes }.getOrNull()
    }
    val hasEnoughSpace = estimatedBytes == null || availableBytes == null || estimatedBytes <= availableBytes

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = .14f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    KeylineIcon(
                        Keyline.Download,
                        "オフラインに保存",
                        size = 27.dp,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        title = { Text("オフラインに保存しますか？", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Artwork(track, Modifier.size(54.dp))
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                        Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Muted, fontSize = 13.sp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .72f),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OfflineDownloadDetail(
                            "推定ダウンロード容量",
                            estimatedBytes?.let(::formatStorageSize) ?: "取得できません",
                        )
                        OfflineDownloadDetail(
                            "端末の空き容量",
                            availableBytes?.let(::formatStorageSize) ?: "取得できません",
                        )
                        OfflineDownloadDetail("保存先", "このアプリ内")
                    }
                }
                Text(
                    "音源とジャケット、取得できる場合は歌詞も保存します。実際の容量は配信形式により変わることがあります。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
                if (!hasEnoughSpace) {
                    Text(
                        "空き容量が不足しているため保存できません。",
                        color = Color(0xFFFF6B6B),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = hasEnoughSpace) {
                KeylineIcon(Keyline.Download, "保存", size = 18.dp)
                Text("保存する", Modifier.padding(start = 7.dp))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
    )
}

@Composable
private fun OfflineDownloadDetail(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

private fun formatStorageSize(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> "%.1f GB".format(bytes / 1_000_000_000.0)
    bytes >= 1_000_000L -> "%.1f MB".format(bytes / 1_000_000.0)
    bytes >= 1_000L -> "%.1f KB".format(bytes / 1_000.0)
    else -> "$bytes B"
}

@Composable
private fun OpeningAnimation(reduceMotion: Boolean, deviceDarkTheme: Boolean) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val reveal by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(if (reduceMotion) 180 else 650),
        label = "opening-reveal",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (deviceDarkTheme) Color.Black else Color.White)
            .pointerInput(Unit) { detectTapGestures(onTap = {}) },
        contentAlignment = Alignment.Center,
    ) {
        val ink = if (deviceDarkTheme) Color.White else Color.Black
        Column(
            modifier = Modifier.safeDrawingPadding().graphicsLayer {
                alpha = reveal
                val logoScale = if (reduceMotion) 1f else .96f + reveal * .04f
                scaleX = logoScale
                scaleY = logoScale
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(R.drawable.ic_launcher), null, Modifier.size(88.dp).clip(RoundedCornerShape(22.dp)))
            Text(stringResource(R.string.app_name), Modifier.padding(top = 16.dp), color = ink,
                fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp)
            Text("Inaho Tech", Modifier.padding(top = 4.dp), color = ink.copy(alpha = .68f),
                fontSize = 15.sp, letterSpacing = .6.sp)
        }
    }
}

@Composable
private fun HomeScreen(
    recent: List<Track>,
    mostPlayed: List<Track>,
    favorites: List<Track>,
    followedArtists: List<Artist>,
    play: (Track, List<Track>) -> Unit,
    openArtist: (Artist) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(30.dp),
    ) {
        item {
            Column(Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.app_name), color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                Text(
                    "今すぐ聴く",
                    fontSize = 31.sp,
                    lineHeight = 37.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.05).sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
                Text("あなたの音楽を、もっと近くに。", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 3.dp))
            }
        }
        if (recent.isEmpty() && mostPlayed.isEmpty() && favorites.isEmpty() && followedArtists.isEmpty()) {
            item {
                EmptyState("まだ静かなままです", "検索から最初の一曲を見つけてください。")
            }
        }
        if (followedArtists.isNotEmpty()) item {
            ArtistShelf("フォロー中", followedArtists, openArtist)
        }
        if (recent.isNotEmpty()) item { Shelf("最近再生した曲", recent) { play(it, recent) } }
        if (mostPlayed.isNotEmpty()) item { Shelf("よく聴く曲", mostPlayed) { play(it, mostPlayed) } }
        if (favorites.isNotEmpty()) item { Shelf("お気に入り", favorites) { play(it, favorites) } }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun Shelf(title: String, tracks: List<Track>, onClick: (Track) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader(title)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(tracks, key = Track::id) { track ->
                Column(Modifier.widthIn(min = 154.dp, max = 154.dp).clickable { onClick(track) }) {
                    Artwork(track, Modifier.size(154.dp))
                    Spacer(Modifier.height(9.dp))
                    Text(track.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                    Text(track.artist.replace(Regex("[\\r\\n]+"), " "), maxLines = 1, overflow = TextOverflow.Ellipsis, color = Muted, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun ArtistShelf(title: String, artists: List<Artist>, onClick: (Artist) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader(title)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(artists, key = Artist::id) { artist ->
                Column(
                    Modifier.size(width = 126.dp, height = 158.dp).clickable { onClick(artist) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ArtistImage(artist, Modifier.size(116.dp))
                    Text(
                        artist.name,
                        modifier = Modifier.padding(top = 9.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(
    state: SearchUiState,
    history: List<String>,
    favorites: List<Track>,
    playlists: List<Playlist>,
    viewModel: MainViewModel,
) {
    val focusManager = LocalFocusManager.current
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        ScreenHeader("検索", Modifier.padding(top = 12.dp))
        SearchField(state.query, viewModel::updateQuery) { viewModel.search() }
        SearchTypeSelector(state.mode, viewModel::setSearchMode)
        when {
            state.loading -> SkeletonList()
            state.error != null -> EmptyState("見つけられませんでした", state.error)
            state.mode == SearchMode.Songs && state.results.isNotEmpty() -> {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp)) {
                    items(state.results, key = Track::id) { track ->
                        TrackRow(
                            track = track,
                            onClick = { viewModel.play(track) },
                            isFavorite = favorites.any { it.id == track.id },
                            playlists = playlists,
                            onToggleFavorite = { viewModel.toggleFavorite(track) },
                            onAddToPlaylist = { viewModel.addToPlaylist(it, track) },
                            onCreatePlaylist = { viewModel.createPlaylist(it, track) },
                        )
                    }
                    item {
                        Box(
                            Modifier.fillMaxWidth().clickable { viewModel.loadMore() }.padding(22.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.loadingMore) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                            else Text("さらに読み込む", color = Muted)
                        }
                    }
                }
            }
            state.mode == SearchMode.Artists && state.artists.isNotEmpty() -> {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp)) {
                    items(state.artists, key = Artist::id) { artist ->
                        ArtistRow(artist) { viewModel.openArtist(artist) }
                    }
                }
            }
            state.mode == SearchMode.Playlists && state.playlists.isNotEmpty() -> {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp)) {
                    items(state.playlists, key = MusicRelease::id) { playlist ->
                        RemotePlaylistRow(playlist) { viewModel.openSearchPlaylist(playlist) }
                    }
                }
            }
            state.suggestions.isNotEmpty() -> {
                LazyColumn(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    items(state.suggestions, key = { it }) { suggestion ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                focusManager.clearFocus()
                                viewModel.search(suggestion)
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KeylineIcon(Keyline.Search, "検索候補", size = 19.dp, tint = Muted)
                            Text(suggestion, Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
            else -> {
                Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("最近の検索", fontWeight = FontWeight.SemiBold)
                    history.forEach { query ->
                        Row(
                            Modifier.fillMaxWidth().clickable { viewModel.search(query) }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KeylineIcon(Keyline.Clock, "履歴", size = 19.dp, tint = Muted)
                            Text(query, Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTypeSelector(selected: SearchMode, onSelect: (SearchMode) -> Unit) {
    Row(
        Modifier.padding(top = 12.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .74f), RoundedCornerShape(15.dp)).padding(3.dp),
    ) {
        listOf(
            SearchMode.Songs to "曲",
            SearchMode.Artists to "アーティスト",
            SearchMode.Playlists to "プレイリスト",
        ).forEach { (mode, label) ->
            val active = selected == mode
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                    .background(if (active) MaterialTheme.colorScheme.surface.copy(alpha = .96f) else Color.Transparent)
                    .clickable { onSelect(mode) }.padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, fontSize = 13.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun RemotePlaylistRow(playlist: MusicRelease, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(Modifier.size(64.dp), RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            if (playlist.thumbnailUrl != null) {
                AsyncImage(highResolutionArtworkUrl(playlist.thumbnailUrl), playlist.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                KeylineIcon(Keyline.Queue, "プレイリスト", size = 26.dp, tint = Muted)
            }
        }
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(playlist.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            Text(playlist.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Muted, fontSize = 12.sp)
        }
        KeylineIcon(Keyline.CaretDown, "開く", Modifier.graphicsLayer { rotationZ = -90f }, size = 17.dp, tint = Muted)
    }
}

@Composable
private fun ArtistRow(artist: Artist, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtistImage(artist, Modifier.size(64.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(artist.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val subscribers = artist.subscriberCount?.let(::formatSubscribers)
            Text(subscribers ?: "アーティスト", color = Muted, fontSize = 13.sp)
        }
        KeylineIcon(Keyline.CaretDown, "開く", Modifier.graphicsLayer { rotationZ = -90f }, size = 17.dp, tint = Muted)
    }
}

@Composable
private fun ArtistImage(artist: Artist, modifier: Modifier = Modifier) {
    Surface(modifier, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
        if (artist.thumbnailUrl != null) {
            AsyncImage(
                model = highResolutionArtworkUrl(artist.thumbnailUrl),
                contentDescription = "${artist.name}の画像",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                KeylineIcon(Keyline.MusicNotes, "アーティスト", size = 30.dp, tint = Muted)
            }
        }
    }
}

@Composable
private fun ArtistScreen(
    state: ArtistPageUiState,
    isFollowed: Boolean,
    onBack: () -> Unit,
    onPlay: (Track, List<Track>) -> Unit,
    onOpenRelease: (MusicRelease) -> Unit,
    onToggleFollow: (Artist) -> Unit,
    favorites: List<Track>,
    playlists: List<Playlist>,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Long, Track) -> Unit,
    onCreatePlaylist: (String, Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val artist = state.artist ?: return
    var visibleTrackCount by remember(artist.id) { mutableIntStateOf(ARTIST_TRACK_DISPLAY_PAGE_SIZE) }
    var showUnfollowConfirmation by remember(artist.id) { mutableStateOf(false) }
    val catalogTracks = state.tracks.drop(5)
    val visibleCatalogTracks = catalogTracks.take(visibleTrackCount)
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    KeylineIcon(Keyline.ArrowLeft, "戻る", size = 22.dp)
                }
                Text("アーティスト", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
        if (state.loadingMore) item {
            Surface(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(.72f),
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(state.catalogProgress ?: "曲一覧を取得中", Modifier.padding(start = 11.dp), fontSize = 13.sp, color = Muted)
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().height(328.dp).clip(RoundedCornerShape(28.dp))) {
                artist.thumbnailUrl?.let { image ->
                    AsyncImage(
                        model = highResolutionArtworkUrl(image),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.35f; scaleY = 1.35f }.blur(38.dp).alpha(.46f),
                    )
                }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(.92f)))))
                Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    ArtistImage(artist, Modifier.size(148.dp))
                    Row(Modifier.padding(top = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            artist.name,
                            fontSize = 28.sp,
                            lineHeight = 33.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-.65).sp,
                            textAlign = TextAlign.Center,
                        )
                        if (artist.verified) KeylineIcon(Keyline.Verified, "認証済み", Modifier.padding(start = 6.dp), size = 18.dp, tint = MaterialTheme.colorScheme.primary)
                    }
                    artist.subscriberCount?.let { Text(formatSubscribers(it), color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 3.dp)) }
                    Surface(
                        modifier = Modifier.padding(top = 9.dp).clip(RoundedCornerShape(16.dp)).clickable {
                            if (isFollowed) showUnfollowConfirmation = true else onToggleFollow(artist)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isFollowed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                        contentColor = if (isFollowed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KeylineIcon(
                                if (isFollowed) Keyline.User else Keyline.UserPlus,
                                if (isFollowed) "フォロー中" else "フォロー",
                                size = 17.dp,
                            )
                            Text(
                                if (isFollowed) "フォロー中" else "フォロー",
                                modifier = Modifier.padding(start = 6.dp),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
        if (state.tracks.isNotEmpty()) item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    Modifier.weight(1f).clickable { onPlay(state.tracks.first(), state.tracks) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        KeylineIcon(Keyline.Play, "再生", size = 19.dp)
                        Text("再生", Modifier.padding(start = 7.dp), fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    Modifier.weight(1f).clickable {
                        val shuffled = state.tracks.shuffled()
                        onPlay(shuffled.first(), shuffled)
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        KeylineIcon(Keyline.Shuffle, "シャッフル", size = 19.dp)
                        Text("シャッフル", Modifier.padding(start = 7.dp), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item { Text("人気の曲", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) }
        when {
            state.loading -> item { SkeletonList() }
            state.error != null -> item { EmptyState("曲を取得できませんでした", state.error) }
            state.tracks.isEmpty() -> item { EmptyState("曲がありません", "このアーティストの曲を見つけられませんでした。") }
            else -> itemsIndexed(state.tracks.take(5), key = { _, track -> track.id }) { index, track ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}", color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.size(width = 26.dp, height = 20.dp))
                    Box(Modifier.weight(1f)) {
                        TrackRow(
                            track, { onPlay(track, state.tracks) }, favorites.any { it.id == track.id }, playlists,
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAddToPlaylist = { onAddToPlaylist(it, track) },
                            onCreatePlaylist = { onCreatePlaylist(it, track) },
                        )
                    }
                }
            }
        }
        if (state.releases.isNotEmpty()) item {
            ReleaseShelf("アルバム／シングル", state.releases, onOpenRelease)
        }
        if (state.tracks.size > 5) {
            item {
                Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("すべての曲", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (state.loadingMore) "  取得中 · ${state.tracks.size}曲" else "  ${state.tracks.size}曲",
                        color = Muted,
                        fontSize = 13.sp,
                    )
                }
            }
            items(visibleCatalogTracks, key = Track::id) { track ->
                TrackRow(
                    track, { onPlay(track, state.tracks) }, favorites.any { it.id == track.id }, playlists,
                    onToggleFavorite = { onToggleFavorite(track) },
                    onAddToPlaylist = { onAddToPlaylist(it, track) },
                    onCreatePlaylist = { onCreatePlaylist(it, track) },
                )
            }
            if (visibleCatalogTracks.size < catalogTracks.size) {
                item(key = "artist-tracks-${visibleCatalogTracks.size}") {
                    LaunchedEffect(artist.id, visibleCatalogTracks.size, catalogTracks.size) {
                        delay(120)
                        visibleTrackCount = minOf(
                            visibleTrackCount + ARTIST_TRACK_DISPLAY_PAGE_SIZE,
                            catalogTracks.size,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("曲を表示中", Modifier.padding(start = 9.dp), color = Muted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
    if (showUnfollowConfirmation) {
        AlertDialog(
            onDismissRequest = { showUnfollowConfirmation = false },
            title = { Text("フォローを解除しますか？") },
            text = { Text("${artist.name}のフォローを解除します。") },
            confirmButton = {
                TextButton(onClick = {
                    showUnfollowConfirmation = false
                    onToggleFollow(artist)
                }) { Text("フォロー解除") }
            },
            dismissButton = {
                TextButton(onClick = { showUnfollowConfirmation = false }) { Text("キャンセル") }
            },
        )
    }
}

@Composable
private fun ReleaseShelf(title: String, releases: List<MusicRelease>, onClick: (MusicRelease) -> Unit) {
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(releases, key = MusicRelease::id) { release ->
                Column(Modifier.widthIn(min = 154.dp, max = 154.dp).clickable { onClick(release) }) {
                    Surface(Modifier.size(154.dp), RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        if (release.thumbnailUrl != null) {
                            AsyncImage(
                                model = highResolutionArtworkUrl(release.thumbnailUrl),
                                contentDescription = release.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                KeylineIcon(Keyline.MusicNotes, "作品", size = 34.dp, tint = Muted)
                            }
                        }
                    }
                    Text(
                        release.title.trim(),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        release.trackCount?.let { "${it}曲" } ?: release.artist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Muted,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, onSearch: () -> Unit) {
    val focusManager = LocalFocusManager.current
    Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .82f)) {
        Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            KeylineIcon(Keyline.Search, "検索", size = 21.dp, tint = Muted)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    focusManager.clearFocus()
                    onSearch()
                }),
                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                decorationBox = { field ->
                    Box { if (value.isEmpty()) Text("曲、アーティスト、YouTube URL", color = Muted); field() }
                },
            )
            if (value.isNotEmpty()) Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.clickable {
                    focusManager.clearFocus()
                    onSearch()
                },
            ) { Text("検索", Modifier.padding(horizontal = 13.dp, vertical = 7.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun LibraryScreen(
    favorites: List<Track>,
    recent: List<Track>,
    offlineTracks: List<Track>,
    playlists: List<Playlist>,
    followedArtists: List<Artist>,
    page: LibraryPage,
    reduceMotion: Boolean,
    onPageChange: (LibraryPage) -> Unit,
    play: (Track, List<Track>, LibraryPage) -> Unit,
    openPlaylist: (Playlist) -> Unit,
    openArtist: (Artist) -> Unit,
    createPlaylist: (String) -> Unit,
    toggleFavorite: (Track) -> Unit,
    addToPlaylist: (Long, Track) -> Unit,
    createPlaylistWithTrack: (String, Track) -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }
    BackHandler(enabled = page != LibraryPage.Overview) { onPageChange(LibraryPage.Overview) }
    AnimatedContent(
        targetState = page,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(150)) togetherWith fadeOut(tween(120))
            } else if (targetState == LibraryPage.Overview) {
                (slideInHorizontally(tween(340)) { -it / 5 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(280)) { it / 4 } + fadeOut(tween(190)))
            } else {
                (slideInHorizontally(tween(340)) { it / 4 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(280)) { -it / 5 } + fadeOut(tween(190)))
            }
        },
        label = "library-page",
    ) { animatedPage ->
        val page = animatedPage
        val tracks = when (page) {
            LibraryPage.History -> recent
            LibraryPage.Offline -> offlineTracks
            else -> favorites
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        item {
            if (page == LibraryPage.Overview) {
                ScreenHeader("ライブラリ")
            } else {
                val title = when (page) {
                    LibraryPage.Offline -> "ダウンロード"
                    LibraryPage.Favorites -> "お気に入り"
                    LibraryPage.History -> "再生履歴"
                    LibraryPage.Playlists -> "プレイリスト"
                    LibraryPage.Artists -> "フォロー中"
                    else -> "ライブラリ"
                }
                val count = when (page) {
                    LibraryPage.Offline -> "${offlineTracks.size}曲"
                    LibraryPage.Favorites -> "${favorites.size}曲"
                    LibraryPage.History -> "${recent.size}曲"
                    LibraryPage.Playlists -> "${playlists.size}件"
                    LibraryPage.Artists -> "${followedArtists.size}人"
                    else -> null
                }
                NavigationHeader(title, count, "ライブラリへ戻る") { onPageChange(LibraryPage.Overview) }
            }
        }
        if (page == LibraryPage.Overview) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LibraryStat("お気に入り", favorites.size, "曲", Keyline.Heart, Modifier.weight(1f)) {
                            onPageChange(LibraryPage.Favorites)
                        }
                        LibraryStat("再生履歴", recent.size, "曲", Keyline.Clock, Modifier.weight(1f)) {
                            onPageChange(LibraryPage.History)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LibraryStat("プレイリスト", playlists.size, "件", Keyline.Queue, Modifier.weight(1f)) {
                            onPageChange(LibraryPage.Playlists)
                        }
                        LibraryStat("フォロー中", followedArtists.size, "人", Keyline.User, Modifier.weight(1f)) {
                            onPageChange(LibraryPage.Artists)
                        }
                        LibraryStat("ダウンロード", offlineTracks.size, "曲", Keyline.Download, Modifier.weight(1f)) {
                            onPageChange(LibraryPage.Offline)
                        }
                    }
                }
            }
            item { SectionHeader("お気に入りの曲", Modifier.padding(top = 12.dp, bottom = 6.dp)) }
        }
        if (page == LibraryPage.Artists) {
            if (followedArtists.isEmpty()) item { EmptyState("フォロー中のアーティストはいません", "アーティストページからフォローできます。") }
            items(followedArtists, key = Artist::id) { artist -> ArtistRow(artist) { openArtist(artist) } }
        } else if (page == LibraryPage.Playlists) {
            item {
                Surface(
                    Modifier.fillMaxWidth().clickable { showCreate = true },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        KeylineIcon(Keyline.Plus, "作成", size = 22.dp)
                        Text("新しいプレイリスト", Modifier.padding(start = 12.dp), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (playlists.isEmpty()) item { EmptyState("プレイリストはありません", "好きな曲をまとめるプレイリストを作成できます。") }
            items(playlists, key = Playlist::id) { playlist ->
                Row(
                    Modifier.fillMaxWidth().clickable { openPlaylist(playlist) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(Modifier.size(58.dp), RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Box(contentAlignment = Alignment.Center) { KeylineIcon(Keyline.Queue, playlist.name, size = 25.dp) }
                    }
                    Column(Modifier.weight(1f).padding(start = 13.dp)) {
                        Text(playlist.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("プレイリスト", color = Muted, fontSize = 12.sp)
                    }
                    KeylineIcon(Keyline.CaretDown, "開く", Modifier.graphicsLayer { rotationZ = -90f }, size = 17.dp, tint = Muted)
                }
            }
        } else if (tracks.isEmpty()) {
            item {
                EmptyState(
                    when (page) {
                        LibraryPage.History -> "再生履歴は空です"
                        LibraryPage.Offline -> "ダウンロードした曲はありません"
                        else -> "お気に入りは空です"
                    },
                    when (page) {
                        LibraryPage.History -> "再生した曲がここに並びます。"
                        LibraryPage.Offline -> "曲のメニューからオフラインに保存できます。"
                        else -> "ハートを押した曲がここに並びます。"
                    },
                )
            }
        }
        if (page != LibraryPage.Playlists && page != LibraryPage.Artists) {
            items(tracks, key = Track::id) { track ->
                TrackRow(
                    track, { play(track, tracks, page) }, favorites.any { it.id == track.id }, playlists,
                    onToggleFavorite = { toggleFavorite(track) },
                    onAddToPlaylist = { addToPlaylist(it, track) },
                    onCreatePlaylist = { createPlaylistWithTrack(it, track) },
                )
            }
        }
        }
    }
    if (showCreate) {
        CreatePlaylistDialog(
            onDismiss = { showCreate = false },
            onCreate = { createPlaylist(it); showCreate = false },
        )
    }
}

@Composable
private fun LibraryStat(
    label: String,
    count: Int,
    unit: String,
    glyph: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .height(102.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .68f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                Modifier.size(34.dp),
                shape = RoundedCornerShape(11.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = .16f),
            ) {
                Box(contentAlignment = Alignment.Center) { KeylineIcon(glyph, label, size = 18.dp) }
            }
            Spacer(Modifier.weight(1f))
            Text("$count$unit", color = Muted, fontSize = 11.sp, maxLines = 1)
        }
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CreatePlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新しいプレイリスト") },
        text = {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    decorationBox = { field -> Box { if (name.isBlank()) Text("プレイリスト名", color = Muted); field() } },
                )
            }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onCreate(name) }) { Text("作成") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
    )
}

@Composable
private fun PlaylistDetailScreen(
    state: PlaylistPageUiState,
    onBack: () -> Unit,
    onPlay: (Track, List<Track>) -> Unit,
    onRemove: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    favorites: List<Track>,
    playlists: List<Playlist>,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Long, Track) -> Unit,
    onCreatePlaylist: (String, Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val playlist = state.playlist ?: return
    var confirmDelete by remember(playlist.id) { mutableStateOf(false) }
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    KeylineIcon(Keyline.ArrowLeft, "戻る", size = 22.dp)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { confirmDelete = true }) { Text("削除", color = Color(0xFFFF8A80)) }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(Modifier.size(176.dp), RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    state.tracks.firstOrNull()?.let { Artwork(it, Modifier.fillMaxSize()) }
                        ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { KeylineIcon(Keyline.Queue, playlist.name, size = 48.dp) }
                }
                Text(
                    playlist.name,
                    fontSize = 28.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-.65).sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Text("${state.tracks.size}曲", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                if (state.tracks.isNotEmpty()) {
                    Surface(
                        Modifier.padding(top = 16.dp).clickable { onPlay(state.tracks.first(), state.tracks) },
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Row(Modifier.padding(horizontal = 25.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            KeylineIcon(Keyline.Play, "再生", size = 19.dp)
                            Text("すべて再生", Modifier.padding(start = 8.dp), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        if (state.tracks.isEmpty()) item { EmptyState("曲がありません", "プレイヤーのメニューから曲を追加できます。") }
        items(state.tracks, key = Track::id) { track ->
            TrackRow(
                track, { onPlay(track, state.tracks) }, favorites.any { it.id == track.id }, playlists,
                onToggleFavorite = { onToggleFavorite(track) },
                onAddToPlaylist = { onAddToPlaylist(it, track) },
                onCreatePlaylist = { onCreatePlaylist(it, track) },
                onRemoveFromPlaylist = { onRemove(playlist.id, track.id) },
            )
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("プレイリストを削除") },
            text = { Text("「${playlist.name}」を削除します。曲自体は削除されません。") },
            confirmButton = { TextButton(onClick = { onDelete(playlist.id); confirmDelete = false }) { Text("削除", color = Color(0xFFFF8A80)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("キャンセル") } },
        )
    }
}

@Composable
private fun ReleaseDetailScreen(
    state: ReleasePageUiState,
    favorites: List<Track>,
    playlists: List<Playlist>,
    onBack: () -> Unit,
    onPlay: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Long, Track) -> Unit,
    onCreatePlaylist: (String, Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val release = state.release ?: return
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    KeylineIcon(Keyline.ArrowLeft, "戻る", size = 22.dp)
                }
                Text(if (state.isPlaylist) "プレイリスト" else "アルバム", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(Modifier.size(210.dp), RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    if (release.thumbnailUrl != null) {
                        AsyncImage(highResolutionArtworkUrl(release.thumbnailUrl), release.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        KeylineIcon(if (state.isPlaylist) Keyline.Queue else Keyline.MusicNotes, if (state.isPlaylist) "プレイリスト" else "アルバム", size = 48.dp, tint = Muted)
                    }
                }
                Text(release.title, fontSize = 27.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
                Text(release.artist, color = Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                if (state.tracks.isNotEmpty()) {
                    Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            Modifier.clickable { onPlay(state.tracks.first(), state.tracks) },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Row(Modifier.padding(horizontal = 24.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                                KeylineIcon(Keyline.Play, "再生", size = 19.dp)
                                Text("再生", Modifier.padding(start = 8.dp), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(
                            Modifier.clickable {
                                val shuffled = state.tracks.shuffled()
                                onPlay(shuffled.first(), shuffled)
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            KeylineIcon(Keyline.Shuffle, "シャッフル", Modifier.padding(horizontal = 18.dp, vertical = 11.dp), size = 21.dp)
                        }
                    }
                }
            }
        }
        when {
            state.loading -> item { SkeletonList() }
            state.error != null -> item { EmptyState(if (state.isPlaylist) "プレイリストを取得できませんでした" else "アルバムを取得できませんでした", state.error) }
            state.tracks.isEmpty() -> item { EmptyState("曲がありません", "このアルバムの曲を取得できませんでした。") }
            else -> itemsIndexed(state.tracks, key = { _, track -> track.id }) { index, track ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}", color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.size(width = 28.dp, height = 20.dp))
                    Box(Modifier.weight(1f)) {
                        TrackRow(
                            track, { onPlay(track, state.tracks) }, favorites.any { it.id == track.id }, playlists,
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAddToPlaylist = { onAddToPlaylist(it, track) },
                            onCreatePlaylist = { onCreatePlaylist(it, track) },
                        )
                    }
                }
            }
        }
    }
}

private fun highResolutionArtworkUrl(url: String): String {
    if (!url.contains("googleusercontent.com") && !url.contains("ggpht.com")) return url
    return when {
        Regex("=w\\d+-h\\d+.*$").containsMatchIn(url) ->
            url.replace(Regex("=w\\d+-h\\d+.*$"), "=w1200-h1200-l90-rj")
        Regex("=s\\d+.*$").containsMatchIn(url) ->
            url.replace(Regex("=s\\d+.*$"), "=s1200-c-k-c0x00ffffff-no-rj")
        else -> "$url=w1200-h1200-l90-rj"
    }
}

@Composable
private fun SettingsScreen(
    dark: Boolean,
    reduceMotion: Boolean,
    lyricsFontScale: Float,
    appFont: AppFontOption,
    hideNavigationBar: Boolean,
    updates: AppUpdateActions,
    viewModel: MainViewModel,
) {
    var showLicenses by remember { mutableStateOf(false) }
    BackHandler(enabled = showLicenses) { showLicenses = false }
    if (showLicenses) {
        LicensesScreen(onBack = { showLicenses = false })
        return
    }
    val hideStatusBar by viewModel.hideStatusBar.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            ScreenHeader("設定")
            SettingsGroup("外観") {
                Setting(Keyline.Moon, "ダークテーマ", dark) { viewModel.setDarkTheme(it) }
                var expanded by remember { mutableStateOf(false) }
                Box {
                    SettingsAction(Keyline.Font, "フォント", appFont.label) { expanded = true }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        AppFontOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label, fontFamily = option.toFontFamily()) },
                                leadingIcon = {
                                    if (option == appFont) KeylineIcon(Keyline.Check, "選択中", size = 20.dp)
                                },
                                onClick = {
                                    expanded = false
                                    viewModel.setAppFont(option)
                                },
                            )
                        }
                    }
                }
                Setting(Keyline.Motion, "動きを減らす", reduceMotion) { viewModel.setReduceMotion(it) }
            }
            SettingsGroup("システムバー") {
                Setting(Keyline.Top, "ステータスバーを隠す", hideStatusBar, "上部の時刻・電池残量など") {
                    viewModel.setHideStatusBar(it)
                }
                Setting(Keyline.Bottom, "ナビゲーションバーを隠す", hideNavigationBar, "下部の操作バー・タスクバー") {
                    viewModel.setHideNavigationBar(it)
                }
            }
            if (hideStatusBar || hideNavigationBar) {
                Text("画面端からスワイプすると一時的に表示できます。", Modifier.padding(start = 12.dp, top = 8.dp),
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            SettingsGroup("歌詞") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("文字サイズ", Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        Text("${(lyricsFontScale * 100).roundToInt()}%", color = Muted)
                        TextButton(onClick = { viewModel.setLyricsFontScale(1f) }) { Text("標準に戻す") }
                    }
                    Slider(
                        value = lyricsFontScale,
                        onValueChange = viewModel::setLyricsFontScale,
                        valueRange = .82f..1.28f,
                        modifier = Modifier.semantics { contentDescription = "歌詞の文字サイズ" },
                    )
                }
            }
            SettingsGroup("アプリ情報") {
                SettingsAction(Keyline.Update, "アップデートを確認", updates.status ?: "TunerYou ${BuildConfig.VERSION_NAME}",
                    enabled = !updates.busy, onClick = updates.check)
                SettingsAction(Keyline.License, "オープンソースライセンス") { showLicenses = true }
            }
            DeveloperSettings()
        }
    }
}

@Composable
private fun DeveloperSettings() {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    fun open(url: String) {
        try {
            uriHandler.openUri(url)
        } catch (_: IllegalArgumentException) {
            android.widget.Toast.makeText(context, "リンクを開けませんでした", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    SettingsGroup("開発者・リンク") {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { open("https://github.com/inaho-tech") }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(painterResource(R.drawable.inaho_tech), null, Modifier.size(48.dp).clip(CircleShape),
                contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f)) {
                Text("Inaho Tech", fontWeight = FontWeight.SemiBold)
                Text("GitHub · @inaho-tech", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            KeylineIcon(Keyline.CaretDown, null, Modifier.graphicsLayer { rotationZ = -90f }, size = 16.dp, tint = Muted)
        }
        SettingsAction(Keyline.Books, "リポジトリ", "inaho-tech/TunerYou") {
            open("https://github.com/inaho-tech/TunerYou")
        }
        SettingsAction(Keyline.User, "X", "@inaho_tech") { open("https://x.com/inaho_tech") }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Text(title, Modifier.padding(start = 10.dp, top = 20.dp, bottom = 8.dp),
        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .62f),
    ) { Column { content() } }
}

@Composable
private fun SettingsAction(icon: Int, title: String, detail: String? = null, enabled: Boolean = true, onClick: () -> Unit) {
    SettingsRow(icon, title, detail, Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)) {
        KeylineIcon(Keyline.CaretDown, null, Modifier.graphicsLayer { rotationZ = -90f }, size = 16.dp, tint = Muted)
    }
}

@Composable
private fun Setting(icon: Int, title: String, checked: Boolean, detail: String? = null, onChange: (Boolean) -> Unit) {
    SettingsRow(icon, title, detail, Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange)) {
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
private fun SettingsRow(icon: Int, title: String, detail: String?, modifier: Modifier, trailing: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        KeylineIcon(icon, null, size = 21.dp, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            if (detail != null) Text(detail, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        trailing()
    }
}

private data class LicenseNotice(
    val component: String,
    val license: String,
    val notice: String,
)

@Composable
private fun LicensesScreen(onBack: () -> Unit) {
    val assets = LocalContext.current.assets
    val notices = remember(assets) {
        listOf(
            LicenseNotice(
                component = "PipePipeExtractor",
                license = "GNU General Public License v3.0",
                notice = "Copyright © PipePipeExtractor and NewPipe Extractor contributors\n\nSource: https://github.com/InfinityLoop1308/PipePipeExtractor/tree/8c06357974919550168d2de1bdc05b04dfe0714a\n\n" +
                    assets.open("licenses/GPL-3.0.txt").bufferedReader().use { it.readText() },
            ),
            LicenseNotice(
                component = "Keyline Icons",
                license = "MIT License",
                notice = assets.open("licenses/Keyline.txt").bufferedReader().use { it.readText() },
            ),
            LicenseNotice(
                component = "Bouncy Castle",
                license = "MIT License",
                notice = "Copyright (c) 2000-2026 The Legion of the Bouncy Castle Inc. (https://www.bouncycastle.org)\n\n$MIT_LICENSE_TEXT",
            ),
            LicenseNotice(
                component = "jsoup",
                license = "MIT License",
                notice = "Copyright (c) 2009-2026 Jonathan Hedley <https://jsoup.org/>\n\n$MIT_LICENSE_TEXT",
            ),
            LicenseNotice(
                component = "AndroidX / Jetpack Compose / Media3 / Room / DataStore / Palette\nCoil / OkHttp / Okio / Kotlin / Kotlin Coroutines / Guava",
                license = "Apache License 2.0",
                notice = assets.open("licenses/APACHE-2.0.txt").bufferedReader().use { it.readText() },
            ),
        )
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            NavigationHeader("ライセンス", contentDescription = "設定へ戻る", onBack = onBack)
        }
        item {
            Text(
                "このアプリに含まれる、表示義務のある第三者ソフトウェアのみ掲載しています。",
                color = Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        items(notices, key = LicenseNotice::component) { notice ->
            var expanded by remember(notice.component) { mutableStateOf(false) }
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .68f),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(notice.component, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
                            Text(notice.license, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                        }
                        KeylineIcon(
                            Keyline.CaretDown,
                            if (expanded) "閉じる" else "開く",
                            Modifier.graphicsLayer { rotationZ = if (expanded) 180f else 0f },
                            size = 17.dp,
                            tint = Muted,
                        )
                    }
                    AnimatedVisibility(visible = expanded) {
                        SelectionContainer {
                            Text(
                                notice.notice,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(top = 14.dp),
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

private const val MIT_LICENSE_TEXT = """Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE."""

@Composable
private fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    isFavorite: Boolean = false,
    playlists: List<Playlist> = emptyList(),
    onToggleFavorite: (() -> Unit)? = null,
    onAddToPlaylist: ((Long) -> Unit)? = null,
    onCreatePlaylist: ((String) -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
) {
    var menuExpanded by remember(track.id) { mutableStateOf(false) }
    var showPlaylistPicker by remember(track.id) { mutableStateOf(false) }
    val offlineActions = LocalOfflineUiActions.current
    val downloadState = offlineActions.states[track.id]
    val isDownloaded = track.id in offlineActions.downloadedIds
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).clickable(enabled = downloadState == null, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(58.dp).clip(RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Artwork(track, Modifier.fillMaxSize())
            downloadState?.let { state ->
                Box(
                    Modifier.fillMaxSize().background(Color.Black.copy(alpha = .58f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.error != null) {
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = CircleShape,
                            color = Color(0xFFFF6B6B).copy(alpha = .92f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                KeylineIcon(Keyline.Close, "ダウンロード失敗", size = 18.dp, tint = Color.White)
                            }
                        }
                    } else {
                        if (state.progress > 0f) {
                            CircularProgressIndicator(
                                progress = { state.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.size(40.dp),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = .24f),
                                strokeWidth = 3.dp,
                            )
                        } else {
                            CircularProgressIndicator(
                                modifier = Modifier.size(40.dp),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = .24f),
                                strokeWidth = 3.dp,
                            )
                        }
                        KeylineIcon(Keyline.Download, "ダウンロード中", size = 19.dp, tint = Color.White)
                    }
                }
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            Text("${track.artist}  ·  ${formatTime(track.durationSeconds * 1_000)}", maxLines = 1, overflow = TextOverflow.Ellipsis, color = Muted, fontSize = 13.sp)
        }
        Box {
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable { menuExpanded = true },
                contentAlignment = Alignment.Center,
            ) {
                KeylineIcon(Keyline.DotsThree, "その他", size = 22.dp, tint = Muted)
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                onToggleFavorite?.let { toggle ->
                    DropdownMenuItem(
                        text = { Text(if (isFavorite) "お気に入りを解除" else "お気に入りに追加") },
                        onClick = { menuExpanded = false; toggle() },
                        leadingIcon = {
                            if (isFavorite) KeylineIcon(Keyline.HeartFill, "お気に入り登録済み", size = 20.dp, tint = MaterialTheme.colorScheme.primary)
                            else KeylineIcon(Keyline.Heart, "お気に入り", size = 20.dp)
                        },
                    )
                }
                if (onAddToPlaylist != null && onCreatePlaylist != null) {
                    DropdownMenuItem(
                        text = { Text("プレイリストに追加") },
                        onClick = { menuExpanded = false; showPlaylistPicker = true },
                        leadingIcon = { KeylineIcon(Keyline.Queue, "プレイリストに追加", size = 20.dp) },
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            when {
                                downloadState?.error != null -> "保存を再試行"
                                downloadState != null -> "保存中 ${(downloadState.progress * 100).toInt()}%"
                                isDownloaded -> "端末から削除"
                                else -> "オフラインに保存"
                            },
                            color = if (isDownloaded && downloadState == null) Color(0xFFFF6B6B) else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    enabled = downloadState == null || downloadState.error != null,
                    onClick = {
                        menuExpanded = false
                        offlineActions.toggle(track)
                    },
                    leadingIcon = {
                        KeylineIcon(
                            if (isDownloaded) Keyline.Close else Keyline.Download,
                            "オフライン",
                            size = 19.dp,
                            tint = if (isDownloaded && downloadState == null) Color(0xFFFF6B6B) else MaterialTheme.colorScheme.primary,
                        )
                    },
                )
                onRemoveFromPlaylist?.let { remove ->
                    DropdownMenuItem(
                        text = { Text("このプレイリストから削除", color = Color(0xFFFF6B6B)) },
                        onClick = { menuExpanded = false; remove() },
                        leadingIcon = { KeylineIcon(Keyline.Close, "プレイリストから削除", size = 19.dp, tint = Color(0xFFFF6B6B)) },
                    )
                }
            }
        }
    }
    if (showPlaylistPicker && onAddToPlaylist != null && onCreatePlaylist != null) {
        PlaylistPickerDialog(
            playlists = playlists,
            onDismiss = { showPlaylistPicker = false },
            onSelect = { onAddToPlaylist(it); showPlaylistPicker = false },
            onCreate = { onCreatePlaylist(it); showPlaylistPicker = false },
        )
    }
}

@Composable
private fun Artwork(track: Track, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(14.dp), color = accentFor(track).copy(alpha = .32f)) {
        if (track.thumbnailUrl != null) {
            TrackArtworkImage(
                track = track,
                contentDescription = "${track.title} のジャケット",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            KeylineIcon(Keyline.MusicNotes, "ジャケットなし", size = 34.dp, tint = PlayerContent.copy(.75f))
        }
    }
}

@Composable
private fun MiniPlayer(
    track: Track,
    playback: PlaybackUiState,
    position: Pair<Long, Long>,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
) {
    var drag by remember { mutableFloatStateOf(0f) }
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = .96f),
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(19.dp),
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp).fillMaxWidth().height(62.dp).pointerInput(track.id) {
            detectHorizontalDragGestures(
                onDragEnd = { if (abs(drag) > 80) onNext(); drag = 0f },
                onHorizontalDrag = { _, amount -> drag += amount },
            )
        }.clickable(onClick = onOpen),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(2.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                val fraction = if (position.second > 0) position.first.toFloat() / position.second else 0f
                Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
            }
            Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(track, Modifier.size(48.dp))
                Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                    Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                    Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Muted, fontSize = 12.sp)
                }
                if (playback.isLoading) {
                    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                } else {
                    PlayerButton(if (playback.isPlaying) Keyline.Pause else Keyline.Play, "再生/一時停止", 42.dp, onToggle)
                }
                PlayerButton(Keyline.Next, "次へ", 40.dp, onNext)
            }
        }
    }
}

@Composable
private fun BottomNav(selected: Destination, onSelect: (Destination) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background.copy(alpha = .98f), shadowElevation = 0.dp, tonalElevation = 0.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(70.dp).padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceAround) {
            Destination.entries.forEach { item ->
                val active = item == selected
                val interaction = remember(item) { MutableInteractionSource() }
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp))
                        .clickable(interactionSource = interaction, indication = null) { onSelect(item) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.background(
                            if (active) MaterialTheme.colorScheme.primary.copy(.20f) else Color.Transparent,
                            CircleShape,
                        ).padding(horizontal = 13.dp, vertical = 3.dp),
                    ) {
                        KeylineIcon(item.icon, item.label, size = 23.dp, tint = if (active) MaterialTheme.colorScheme.primary else Muted)
                    }
                    Text(item.label, fontSize = 10.sp, lineHeight = 11.sp, color = if (active) MaterialTheme.colorScheme.primary else Muted, modifier = Modifier.padding(top = 1.dp))
                }
            }
        }
    }
}

@Composable
private fun FullPlayer(
    track: Track,
    playback: PlaybackUiState,
    position: Pair<Long, Long>,
    lyrics: LyricsResult?,
    lyricsError: String?,
    lyricsFontScale: Float,
    reduceMotion: Boolean,
    darkMode: Boolean,
    isFavorite: Boolean,
    favoriteIds: Set<String>,
    playlists: List<Playlist>,
    recommendations: RecommendationsUiState,
    currentRemotePlaylist: MusicRelease?,
    currentRemoteIsPlaylist: Boolean,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onFavorite: () -> Unit,
    onToggleTrackFavorite: (Track) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onSpeed: (Float) -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onAddTrackToPlaylist: (Long, Track) -> Unit,
    onCreatePlaylistWithTrack: (String, Track) -> Unit,
    onArtist: () -> Unit,
    onPlayRecommendation: (Track) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenLibraryQueue: (String) -> Unit,
    onOpenRemotePlaylist: (MusicRelease, Boolean) -> Unit,
    onRetryLyrics: () -> Unit,
    isOnline: Boolean,
) {
    var tab by remember(track.id) { mutableIntStateOf(0) }
    var showControlOptions by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showSpeedPicker by remember { mutableStateOf(false) }
    var showRemoveFromPlaylistConfirmation by remember { mutableStateOf(false) }
    LaunchedEffect(isOnline) {
        if (!isOnline && tab == 2) tab = 0
    }
    val offlineActions = LocalOfflineUiActions.current
    val isDownloaded = track.id in offlineActions.downloadedIds
    val downloadState = offlineActions.states[track.id]
    val accent = MaterialTheme.colorScheme.primary
    val playerBackground = MaterialTheme.colorScheme.background
    val artworkBackdropAlpha by animateFloatAsState(
        targetValue = if (darkMode) .52f else .22f,
        animationSpec = tween(520),
        label = "player-backdrop-alpha",
    )
    val touchBlocker = remember { MutableInteractionSource() }
    val sourcePlaylist = playlists.firstOrNull { it.id == playback.sourcePlaylistId }
        ?: if (playback.sourcePlaylistId != null && playback.queueTitle != null) {
            Playlist(playback.sourcePlaylistId, playback.queueTitle, 0L)
        } else null
    val accessiblePlaylist = sourcePlaylist
    val libraryQueuePage = playback.queueTitle?.let(::libraryPageForQueue)
    val displayedPlaylistName = accessiblePlaylist?.name ?: currentRemotePlaylist?.title ?: playback.queueTitle
    val openCurrentPlaylist = {
        when {
            accessiblePlaylist != null -> onOpenPlaylist(accessiblePlaylist)
            currentRemotePlaylist != null -> onOpenRemotePlaylist(currentRemotePlaylist, currentRemoteIsPlaylist)
            libraryQueuePage != null -> onOpenLibraryQueue(playback.queueTitle.orEmpty())
            playback.queueTitle != null -> onArtist()
        }
    }
    Box(
        Modifier.fillMaxSize().background(playerBackground)
            .clickable(interactionSource = touchBlocker, indication = null) {},
    ) {
        track.thumbnailUrl?.let {
            TrackArtworkImage(
                track = track,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.35f; scaleY = 1.35f }
                    .blur(96.dp).alpha(artworkBackdropAlpha),
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface.copy(alpha = .18f),
                        accent.copy(alpha = .12f),
                        playerBackground.copy(alpha = .94f),
                    ),
                ),
            ),
        )
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(54.dp)) {
                Box(Modifier.align(Alignment.CenterStart)) { PlayerButton(Keyline.CaretDown, "閉じる", 42.dp, onClose) }
                if (displayedPlaylistName != null) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center).widthIn(max = 210.dp).clip(RoundedCornerShape(14.dp))
                            .clickable {
                                openCurrentPlaylist()
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = PlayerContent.copy(.10f),
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            KeylineIcon(Keyline.Queue, "プレイリスト", size = 14.dp, tint = PlayerContent.copy(.72f))
                            Text(displayedPlaylistName, color = PlayerContent.copy(.82f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
            AnimatedContent(
                targetState = tab,
                modifier = Modifier.fillMaxWidth().weight(1f),
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(280)) { it / 7 * direction } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(240)) { -it / 7 * direction } + fadeOut(tween(180)))
                },
                label = "player-tab-content",
            ) { selectedTab ->
                when (selectedTab) {
                    0 -> PlayerMain(
                        track, playback, position, isFavorite, onToggle, onNext, onPrevious, onSeek,
                        onFavorite, onShuffle, onRepeat, { showControlOptions = true }, onArtist,
                    )
                    1 -> LyricsExperience(
                        lyrics = lyrics,
                        basePositionMs = position.first,
                        isPlaying = playback.isPlaying,
                        playbackSpeed = playback.playbackSpeed,
                        timingOffsetMs = 0,
                        fontScale = lyricsFontScale,
                        reduceMotion = reduceMotion,
                        onSeek = onSeek,
                        error = lyricsError,
                        onRetry = onRetryLyrics,
                    )
                    else -> RecommendationsPanel(
                        recommendations, onPlayRecommendation, favoriteIds, playlists,
                        onToggleTrackFavorite, onAddTrackToPlaylist, onCreatePlaylistWithTrack,
                    )
                }
            }
            Segmented(tab, showRelated = isOnline) { tab = it }
            Spacer(Modifier.height(8.dp))
        }
        if (showControlOptions) {
            AlertDialog(
                onDismissRequest = { showControlOptions = false },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("再生オプション", fontSize = 21.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlayerPopupAction(
                            icon = Keyline.Clock,
                            title = "再生速度",
                            subtitle = "現在 ${playback.playbackSpeed.formatSpeed()}×",
                        ) {
                            showControlOptions = false
                            showSpeedPicker = true
                        }
                        PlayerPopupAction(
                            icon = Keyline.Queue,
                            title = "プレイリストに追加",
                            subtitle = "追加先または新しいプレイリストを選択",
                        ) {
                            showControlOptions = false
                            showPlaylistPicker = true
                        }
                        if (accessiblePlaylist != null) {
                            PlayerPopupAction(
                                icon = Keyline.Close,
                                title = "このプレイリストから削除",
                                subtitle = accessiblePlaylist.name,
                                destructive = true,
                            ) {
                                showControlOptions = false
                                showRemoveFromPlaylistConfirmation = true
                            }
                        }
                        PlayerPopupAction(
                            icon = Keyline.Download,
                            title = when {
                                downloadState?.error != null -> "ダウンロードを再試行"
                                downloadState != null -> "ダウンロード中 ${(downloadState.progress * 100).toInt()}%"
                                isDownloaded -> "ダウンロードを削除"
                                else -> "ダウンロード"
                            },
                            subtitle = if (isDownloaded) "この端末から削除します" else "オフラインで再生できます",
                            destructive = isDownloaded,
                            enabled = downloadState == null || downloadState.error != null,
                        ) {
                            showControlOptions = false
                            offlineActions.toggle(track)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showControlOptions = false }) { Text("閉じる") }
                },
            )
        }
        if (showRemoveFromPlaylistConfirmation && accessiblePlaylist != null) {
            AlertDialog(
                onDismissRequest = { showRemoveFromPlaylistConfirmation = false },
                shape = RoundedCornerShape(26.dp),
                title = { Text("プレイリストから削除しますか？") },
                text = { Text("「${accessiblePlaylist.name}」から「${track.title}」を削除します。再生は停止しません。") },
                confirmButton = {
                    TextButton(onClick = {
                        onRemoveFromPlaylist(accessiblePlaylist.id, track.id)
                        showRemoveFromPlaylistConfirmation = false
                    }) { Text("削除", color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showRemoveFromPlaylistConfirmation = false }) { Text("キャンセル") }
                },
            )
        }
        if (showSpeedPicker) {
            var selectedSpeed by remember { mutableFloatStateOf(playback.playbackSpeed) }
            AlertDialog(
                onDismissRequest = { showSpeedPicker = false },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("再生速度", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${selectedSpeed.formatSpeed()}×",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Slider(
                            value = selectedSpeed,
                            onValueChange = { selectedSpeed = it },
                            onValueChangeFinished = { onSpeed(selectedSpeed) },
                            valueRange = .5f..2f,
                            steps = 29,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("0.5×", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text("1.0×", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text("1.5×", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text("2.0×", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                        TextButton(
                            onClick = {
                                selectedSpeed = 1f
                                onSpeed(1f)
                            },
                            modifier = Modifier.align(Alignment.End),
                        ) { Text("標準に戻す") }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSpeedPicker = false }) {
                        Text("完了", fontWeight = FontWeight.SemiBold)
                    }
                },
            )
        }
        if (showPlaylistPicker) {
            PlaylistPickerDialog(
                playlists = playlists,
                onDismiss = { showPlaylistPicker = false },
                onSelect = { onAddToPlaylist(it); showPlaylistPicker = false },
                onCreate = { onCreatePlaylist(it); showPlaylistPicker = false },
            )
        }
    }
}

@Composable
private fun PlayerPopupAction(
    icon: Int,
    title: String,
    subtitle: String,
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val actionColor = if (destructive) Color(0xFFFF6B6B) else MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) .72f else .4f),
    ) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(Modifier.size(38.dp), CircleShape, color = actionColor.copy(alpha = .14f)) {
                Box(contentAlignment = Alignment.Center) { KeylineIcon(icon, title, size = 19.dp, tint = actionColor) }
            }
            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (destructive) actionColor else MaterialTheme.colorScheme.onSurface)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            KeylineIcon(Keyline.CaretDown, "開く", Modifier.graphicsLayer { rotationZ = -90f }, size = 15.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TrackArtworkImage(
    track: Track,
    contentDescription: String?,
    contentScale: ContentScale,
    modifier: Modifier,
) {
    val candidates = remember(track.id, track.url, track.thumbnailUrl) { track.artworkCandidates() }
    var candidateIndex by remember(track.id, candidates) { mutableIntStateOf(0) }
    AsyncImage(
        model = candidates.getOrNull(candidateIndex),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
        onError = {
            if (candidateIndex < candidates.lastIndex) candidateIndex++
        },
    )
}

@Composable
private fun Segmented(selected: Int, showRelated: Boolean, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().height(58.dp).background(PlayerContent.copy(.10f), RoundedCornerShape(22.dp)).padding(4.dp)) {
        val tabs = buildList {
            add("再生" to Keyline.MusicNotes)
            add("歌詞" to Keyline.Queue)
            if (showRelated) add("関連" to Keyline.Sparkle)
        }
        tabs.forEachIndexed { index, item ->
            Row(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(if (selected == index) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(index) }.padding(horizontal = 5.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val tabColor = if (selected == index) MaterialTheme.colorScheme.onPrimary else PlayerContent.copy(.72f)
                KeylineIcon(item.second, item.first, size = 18.dp, tint = tabColor)
                Text(item.first, color = tabColor, fontSize = 11.sp, lineHeight = 13.sp, modifier = Modifier.padding(start = 5.dp))
            }
        }
    }
}

@Composable
private fun RecommendationsPanel(
    state: RecommendationsUiState,
    onPlay: (Track) -> Unit,
    favoriteIds: Set<String>,
    playlists: List<Playlist>,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Long, Track) -> Unit,
    onCreatePlaylist: (String, Track) -> Unit,
) {
    when {
        state.loading -> Box(Modifier.fillMaxSize().padding(top = 18.dp)) { SkeletonList() }
        state.tracks.isEmpty() -> EmptyState("関連する曲がありません", "この曲に関連する楽曲を取得できませんでした。")
        else -> LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 28.dp),
        ) {
            item {
                SectionHeader("関連する曲", Modifier.padding(bottom = 6.dp), color = PlayerContent)
                Text("この曲をもとに選びました", color = PlayerContent.copy(.58f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
            }
            items(state.tracks, key = Track::id) { track ->
                TrackRow(
                    track, { onPlay(track) }, track.id in favoriteIds, playlists,
                    onToggleFavorite = { onToggleFavorite(track) },
                    onAddToPlaylist = { onAddToPlaylist(it, track) },
                    onCreatePlaylist = { onCreatePlaylist(it, track) },
                )
            }
        }
    }
}

@Composable
private fun PlayerMain(
    track: Track,
    playback: PlaybackUiState,
    position: Pair<Long, Long>,
    isFavorite: Boolean,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onFavorite: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onOpenControls: () -> Unit,
    onArtist: () -> Unit,
) {
    val artworkScale by animateFloatAsState(
        targetValue = if (playback.isPlaying) 1f else .93f,
        animationSpec = tween(durationMillis = 420),
        label = "now playing artwork",
    )
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
    Artwork(
        track,
        Modifier.fillMaxWidth(.86f).aspectRatio(1f)
            .shadow(24.dp, RoundedCornerShape(22.dp), clip = false)
            .graphicsLayer { scaleX = artworkScale; scaleY = artworkScale },
    )
    Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(track.title, color = PlayerContent, fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        track.artist,
                        color = PlayerContent.copy(.74f),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onArtist).padding(vertical = 4.dp),
                    )
                }
                FavoriteButton(isFavorite, onFavorite)
            }
            StylishSeekBar(
                positionMs = position.first,
                durationMs = position.second,
                onSeek = onSeek,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(Modifier.fillMaxWidth()) {
                Text(formatTime(position.first), color = PlayerContent.copy(.55f), fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                Text(formatTime(position.second), color = PlayerContent.copy(.55f), fontSize = 11.sp)
            }
        }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        PlayerButton(Keyline.Previous, "前へ", 60.dp, onPrevious)
        Surface(
            Modifier.size(76.dp).clickable(enabled = !playback.isLoading, onClick = onToggle),
            CircleShape,
            color = MaterialTheme.colorScheme.primary,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (playback.isLoading) CircularProgressIndicator(Modifier.size(29.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.5.dp)
                else KeylineIcon(if (playback.isPlaying) Keyline.Pause else Keyline.Play, "再生/一時停止", size = 32.dp, tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
        PlayerButton(Keyline.Next, "次へ", 60.dp, onNext)
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerButton(
            Keyline.Shuffle,
            if (playback.shuffleEnabled) "シャッフル オン" else "シャッフル オフ",
            40.dp,
            onShuffle,
            tint = if (playback.shuffleEnabled) MaterialTheme.colorScheme.onPrimary else PlayerContent.copy(.48f),
            containerColor = if (playback.shuffleEnabled) MaterialTheme.colorScheme.primary else PlayerContent.copy(.08f),
        )
        PlayerButton(
            if (playback.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE) Keyline.RepeatOnce else Keyline.Repeat,
            when (playback.repeatMode) {
                androidx.media3.common.Player.REPEAT_MODE_ONE -> "1曲リピート"
                androidx.media3.common.Player.REPEAT_MODE_ALL -> "全曲リピート"
                else -> "リピート オフ"
            },
            40.dp,
            onRepeat,
            tint = if (playback.repeatMode == androidx.media3.common.Player.REPEAT_MODE_OFF) PlayerContent.copy(.48f) else MaterialTheme.colorScheme.onPrimary,
            containerColor = if (playback.repeatMode == androidx.media3.common.Player.REPEAT_MODE_OFF) PlayerContent.copy(.08f) else MaterialTheme.colorScheme.primary,
        )
        PlayerButton(
            Keyline.DotsThree,
            "再生オプション",
            40.dp,
            onOpenControls,
            tint = PlayerContent.copy(.58f),
            containerColor = PlayerContent.copy(.08f),
        )
    }
    }
}

@Composable
private fun StylishSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val inactive = PlayerContent
    var widthPx by remember { mutableIntStateOf(1) }
    val seekAt: (Float) -> Unit = { x ->
        val fraction = (x / widthPx.toFloat()).coerceIn(0f, 1f)
        onSeek((durationMs.coerceAtLeast(0L) * fraction).toLong())
    }
    val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Canvas(
        modifier.fillMaxWidth().height(28.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(durationMs) { detectTapGestures { seekAt(it.x) } }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { seekAt(it.x) },
                    onHorizontalDrag = { change, _ -> seekAt(change.position.x) },
                )
            },
    ) {
        val startX = 7.dp.toPx()
        val endX = size.width - startX
        val y = size.height / 2f
        val progressX = startX + (endX - startX) * fraction
        drawLine(inactive.copy(alpha = .20f), Offset(startX, y), Offset(endX, y), 4.dp.toPx(), StrokeCap.Round)
        drawLine(accent.copy(alpha = .95f), Offset(startX, y), Offset(progressX, y), 4.dp.toPx(), StrokeCap.Round)
        drawCircle(accent.copy(alpha = .20f), 10.dp.toPx(), Offset(progressX, y))
        drawCircle(accent, 5.dp.toPx(), Offset(progressX, y))
    }
}

@Composable
private fun rememberArtworkAccent(track: Track?): Color {
    val context = LocalContext.current
    var extracted by remember { mutableStateOf(Color(0xFF6D88A8)) }

    LaunchedEffect(track?.id, track?.thumbnailUrl) {
        if (track == null) {
            extracted = Color(0xFF6D88A8)
            return@LaunchedEffect
        }
        extracted = runCatching {
            val request = ImageRequest.Builder(context)
                .data(track.thumbnailUrl)
                .allowHardware(false)
                .size(160)
                .build()
            val result = context.imageLoader.execute(request) as? SuccessResult
            val bitmap = result?.drawable?.toBitmap(width = 160, height = 160)
            val palette = bitmap?.let { Palette.from(it).maximumColorCount(24).generate() }
            val raw = palette?.vibrantSwatch?.rgb
                ?: palette?.mutedSwatch?.rgb
                ?: palette?.dominantSwatch?.rgb
                ?: return@runCatching accentFor(track)
            Color(raw).let { color ->
                when {
                    color.luminance() < .09f -> lerp(color, Color.White, .30f)
                    color.luminance() > .82f -> lerp(color, Ink, .18f)
                    else -> color
                }
            }
        }.getOrElse { accentFor(track) }
    }

    return animateColorAsState(
        targetValue = extracted,
        animationSpec = tween(durationMillis = 1_100),
        label = "artwork theme",
    ).value
}

@Composable
private fun PlayerButton(
    glyph: Int,
    description: String,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    tint: Color? = null,
    containerColor: Color = Color.Transparent,
) {
    val haptic = LocalHapticFeedback.current
    val resolvedTint = tint ?: MaterialTheme.colorScheme.primary
    Box(
        Modifier.size(size).clip(CircleShape).background(containerColor).clickable {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
        },
        contentAlignment = Alignment.Center,
    ) { KeylineIcon(glyph, description, size = size * .52f, tint = resolvedTint) }
}

@Composable
private fun FavoriteButton(filled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier.size(46.dp).clip(CircleShape).clickable {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
        },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = filled,
            transitionSpec = {
                (scaleIn(tween(260), initialScale = .55f) + fadeIn(tween(200)))
                    .togetherWith(scaleOut(tween(180), targetScale = .72f) + fadeOut(tween(140)))
            },
            label = "favorite-fill",
        ) { active ->
            if (active) {
                KeylineIcon(Keyline.HeartFill, "お気に入り登録済み", size = 24.dp, tint = MaterialTheme.colorScheme.primary)
            } else {
                KeylineIcon(Keyline.Heart, "お気に入り", size = 24.dp, tint = MaterialTheme.colorScheme.primary.copy(.76f))
            }
        }
    }
}

@Composable
private fun PlaylistPickerDialog(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("プレイリストに追加", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("追加先を選択してください", color = Muted, fontSize = 12.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).clickable { creating = !creating },
                    shape = RoundedCornerShape(17.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = .12f),
                ) {
                    Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(Modifier.size(38.dp), CircleShape, color = MaterialTheme.colorScheme.primary) {
                            Box(contentAlignment = Alignment.Center) { KeylineIcon(Keyline.Plus, "新規作成", size = 19.dp, tint = MaterialTheme.colorScheme.onPrimary) }
                        }
                        Column(Modifier.padding(start = 11.dp)) {
                            Text("新しいプレイリスト", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("名前を付けて曲を追加", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                AnimatedVisibility(visible = creating) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                            decorationBox = { field -> Box { if (name.isBlank()) Text("プレイリスト名", color = Muted); field() } },
                        )
                    }
                }
                if (playlists.isEmpty() && !creating) Text("プレイリストはまだありません。", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(playlists, key = Playlist::id) { playlist ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).clickable { onSelect(playlist.id) },
                            shape = RoundedCornerShape(15.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .62f),
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(Modifier.size(38.dp), RoundedCornerShape(11.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = .14f)) {
                                    Box(contentAlignment = Alignment.Center) { KeylineIcon(Keyline.Queue, playlist.name, size = 19.dp, tint = MaterialTheme.colorScheme.primary) }
                                }
                                Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                    Text(playlist.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("プレイリスト", color = Muted, fontSize = 11.sp)
                                }
                                KeylineIcon(Keyline.Plus, "追加", size = 17.dp, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (creating) {
                TextButton(enabled = name.isNotBlank(), onClick = { onCreate(name) }) {
                    Text("作成して追加", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
    )
}

@Composable
private fun SkeletonList() {
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(7) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(58.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)))
                Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(.65f).height(14.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape))
                    Box(Modifier.fillMaxWidth(.4f).height(11.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape))
                }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, detail: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(detail, color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
    }
}

private fun accentFor(track: Track): Color {
    val palette = listOf(Color(0xFF6D88A8), Color(0xFF8E6D78), Color(0xFF567D73), Color(0xFF8B7856), Color(0xFF706889))
    return palette[(track.id.hashCode() and Int.MAX_VALUE) % palette.size]
}

private fun formatTime(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0) / 1_000)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

private fun Float.formatSpeed(): String {
    val hundredths = kotlin.math.round(this * 100f).toInt()
    return when {
        hundredths % 100 == 0 -> (hundredths / 100).toString()
        hundredths % 10 == 0 -> "${hundredths / 100}.${hundredths % 100 / 10}"
        else -> "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}"
    }
}

private fun formatSubscribers(count: Long): String = when {
    count >= 100_000_000 -> "%.1f億人の登録者".format(count / 100_000_000.0)
    count >= 10_000 -> "%.1f万人の登録者".format(count / 10_000.0)
    else -> "%,d人の登録者".format(count)
}
