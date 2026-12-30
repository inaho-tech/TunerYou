package app.hush.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.hush.music.HushApplication
import app.hush.music.core.model.Track
import app.hush.music.core.model.isLocalArtworkUri
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val current: Track? = null,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val playbackSpeed: Float = 1f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queue: List<Track> = emptyList(),
    val queueTitle: String? = null,
    val sourcePlaylistId: Long? = null,
    val error: String? = null,
)

class PlaybackConnection(context: Context) : Player.Listener {
    private val appContext = context.applicationContext
    private val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
    private val controllerFuture: ListenableFuture<MediaController> =
        MediaController.Builder(appContext, token).buildAsync()
    private var controller: MediaController? = null
    private var pendingSelection: Track? = null
    private var activeQueue: List<Track> = emptyList()
    private var activeIndex: Int = -1
    private var activeQueueTitle: String? = null
    private var activeSourcePlaylistId: Long? = null
    private val state = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = state.asStateFlow()

    init {
        controllerFuture.addListener({
            runCatching { controllerFuture.get() }.onSuccess {
                controller = it
                it.addListener(this)
                publish()
            }.onFailure { error -> state.value = state.value.copy(error = error.message) }
        }, ContextCompat.getMainExecutor(appContext))
    }

    fun play(
        track: Track,
        queue: List<Track> = listOf(track),
        queueTitle: String? = null,
        sourcePlaylistId: Long? = null,
    ) {
        val player = controller ?: return
        pendingSelection = track
        state.value = PlaybackUiState(
            connected = true,
            isPlaying = false,
            isLoading = true,
            current = track,
            positionMs = 0L,
            durationMs = track.durationSeconds * 1_000,
            playbackSpeed = player.playbackParameters.speed,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            queue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue,
            queueTitle = queueTitle,
            sourcePlaylistId = sourcePlaylistId,
        )
        // Do not let the previous track continue while the newly selected stream URL is
        // being resolved. setMediaItem also cancels the service-side pending resolution.
        player.pause()
        player.stop()
        activeQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
        activeIndex = activeQueue.indexOfFirst { it.id == track.id }
        activeQueueTitle = queueTitle
        activeSourcePlaylistId = sourcePlaylistId
        // Keep only the selected item in Media3. Resolving the entire queue here made a
        // later selection wait behind unrelated extractor work.
        player.setMediaItem(toMediaItem(track))
        player.prepare()
        player.play()
    }

    fun toggle() {
        val player = controller ?: return
        if (player.playerError != null) {
            val track = activeQueue.getOrNull(activeIndex) ?: state.value.current ?: return
            play(track, activeQueue, activeQueueTitle, activeSourcePlaylistId)
        } else if (player.isPlaying) player.pause() else player.play()
    }
    fun next() = skipFromSession(1)

    internal fun skipFromSession(direction: Int) {
        val app = appContext as HushApplication
        val queue = if (app.container.network.isOnline.value) activeQueue
            else activeQueue.filter { app.container.offline.isDownloaded(it.id) }
        val index = if (queue === activeQueue) activeIndex else queue.indexOfFirst { it.id == state.value.current?.id }
        if (queue.isEmpty()) return
        val target = when {
            direction > 0 && state.value.shuffleEnabled && queue.size > 1 ->
                queue.indices.filter { it != index }.random()
            index + direction in queue.indices -> index + direction
            state.value.repeatMode == Player.REPEAT_MODE_ALL -> if (direction > 0) 0 else queue.lastIndex
            direction < 0 -> {
                controller?.seekTo(0)
                return
            }
            else -> return
        }
        play(queue[target], queue, activeQueueTitle, activeSourcePlaylistId)
    }
    fun previous() {
        val player = controller ?: return
        if (player.currentPosition > 5_000) {
            player.seekTo(0)
            return
        }
        skipFromSession(-1)
    }
    fun seekTo(positionMs: Long) = controller?.seekTo(positionMs)
    fun setShuffle(enabled: Boolean) { controller?.shuffleModeEnabled = enabled }
    fun setRepeat(mode: Int) { controller?.repeatMode = mode }
    fun setSpeed(speed: Float) { controller?.setPlaybackSpeed(speed.coerceIn(.5f, 2f)) }

    fun position(): Pair<Long, Long> = controller?.let { it.currentPosition to it.duration.coerceAtLeast(0) }
        ?: (0L to 0L)

    override fun onEvents(player: Player, events: Player.Events) {
        if (player.playbackState == Player.STATE_ENDED && activeQueue.isNotEmpty()) {
            if (state.value.repeatMode == Player.REPEAT_MODE_ONE) {
                player.seekTo(0)
                player.play()
                return
            }
            val canAdvance = state.value.shuffleEnabled ||
                activeIndex < activeQueue.lastIndex ||
                state.value.repeatMode == Player.REPEAT_MODE_ALL
            if (canAdvance) {
                next()
                return
            }
        }
        publish()
    }

    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
        pendingSelection = null
        state.value = state.value.copy(isLoading = false, error = error.cause?.message ?: error.message)
    }

    private fun publish() {
        val player = controller ?: return
        val currentItem = player.currentMediaItem
        pendingSelection?.let { requested ->
            if (currentItem?.mediaId != requested.id) {
                state.value = state.value.copy(isPlaying = false, isLoading = true, error = null)
                return
            }
            if (player.playbackState == Player.STATE_READY) pendingSelection = null
        }
        val metadata = player.mediaMetadata
        // Absence means this item was not started from a playlist. Assign null
        // explicitly instead of retaining the previous item's source metadata.
        activeQueueTitle = metadata.extras
            ?.getString(PlaybackService.EXTRA_QUEUE_TITLE)
            ?.takeIf(String::isNotBlank)
        activeSourcePlaylistId = metadata.extras
            ?.getLong(PlaybackService.EXTRA_SOURCE_PLAYLIST_ID, -1L)
            ?.takeIf { it >= 0L }
        val originalUrl = metadata.extras?.getString(PlaybackService.EXTRA_ORIGINAL_URL)
            ?: player.currentMediaItem?.requestMetadata?.mediaUri?.toString().orEmpty()
        val track = currentItem?.let {
            Track(
                id = it.mediaId,
                title = metadata.title?.toString().orEmpty(),
                artist = metadata.artist?.toString().orEmpty(),
                url = originalUrl,
                thumbnailUrl = metadata.artworkUri?.toString(),
                durationSeconds = player.duration.coerceAtLeast(0) / 1_000,
            )
        }
        state.value = PlaybackUiState(
            connected = true,
            isPlaying = player.isPlaying,
            isLoading = pendingSelection != null || player.playbackState == Player.STATE_BUFFERING,
            current = track,
            positionMs = player.currentPosition,
            durationMs = player.duration.coerceAtLeast(0),
            playbackSpeed = player.playbackParameters.speed,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            queue = activeQueue,
            error = player.playerError?.let { "再生できませんでした。再生ボタンで再試行できます。" },
            queueTitle = activeQueueTitle,
            sourcePlaylistId = activeSourcePlaylistId,
        )
    }

    private fun toMediaItem(track: Track) = MediaItem.Builder()
        .setMediaId(track.id)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(Uri.parse(track.url)).build())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setArtworkUri(notificationArtworkUrl(track)?.let(Uri::parse))
                .setDurationMs(track.durationSeconds * 1_000)
                .setExtras(android.os.Bundle().apply {
                    activeQueueTitle?.let { putString(PlaybackService.EXTRA_QUEUE_TITLE, it) }
                    activeSourcePlaylistId?.let { putLong(PlaybackService.EXTRA_SOURCE_PLAYLIST_ID, it) }
                })
                .build(),
        )
        .build()

    private fun notificationArtworkUrl(track: Track): String? {
        val original = track.thumbnailUrl
        if (original.isLocalArtworkUri()) return original
        if (original != null && (original.contains("googleusercontent.com") || original.contains("ggpht.com"))) {
            return when {
                Regex("=w\\d+-h\\d+.*$").containsMatchIn(original) ->
                    original.replace(Regex("=w\\d+-h\\d+.*$"), "=w1200-h1200-l90-rj")
                Regex("=s\\d+.*$").containsMatchIn(original) ->
                    original.replace(Regex("=s\\d+.*$"), "=s1200-c-k-c0x00ffffff-no-rj")
                else -> "$original=w1200-h1200-l90-rj"
            }
        }
        val videoId = track.id.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }
            ?: Regex("(?:v=|youtu\\.be/)([A-Za-z0-9_-]{11})")
                .find(track.url)?.groupValues?.getOrNull(1)
        return videoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" } ?: original
    }

    fun release() {
        controller?.removeListener(this)
        MediaController.releaseFuture(controllerFuture)
    }
}
