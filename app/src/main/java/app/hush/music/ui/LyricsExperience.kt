package app.hush.music.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hush.music.core.model.LyricsLine
import app.hush.music.core.model.LyricsResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import java.text.BreakIterator
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

@Composable
internal fun LyricsExperience(
    lyrics: LyricsResult?,
    basePositionMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    timingOffsetMs: Int,
    fontScale: Float,
    reduceMotion: Boolean,
    onSeek: (Long) -> Unit,
    error: String? = null,
    onRetry: () -> Unit = {},
) {
    val lyricColor = MaterialTheme.colorScheme.onBackground
    val lyricFontFamily = MaterialTheme.typography.bodyLarge.fontFamily
    if (lyrics == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (error == null) {
                Text("歌詞を探しています…", color = lyricColor.copy(alpha = .55f), fontFamily = lyricFontFamily)
            } else {
                androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("歌詞を取得できませんでした", color = lyricColor, fontWeight = FontWeight.SemiBold, fontFamily = lyricFontFamily)
                    Text(error, color = lyricColor.copy(alpha = .58f), fontSize = 12.sp, fontFamily = lyricFontFamily, modifier = Modifier.padding(top = 6.dp))
                    Surface(
                        modifier = Modifier.padding(top = 16.dp).clickable(onClick = onRetry),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Text("もう一度試す", Modifier.padding(horizontal = 18.dp, vertical = 9.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = lyricFontFamily)
                    }
                }
            }
        }
        return
    }
    if (lyrics.lines.isEmpty()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 24.dp)) {
            item {
                Text(
                    lyrics.plainText.orEmpty(),
                    color = lyricColor,
                    fontSize = (22 * fontScale).sp,
                    lineHeight = (34 * fontScale).sp,
                    fontFamily = lyricFontFamily,
                )
            }
        }
        return
    }

    val visualPosition by interpolatedPlaybackPosition(
        basePositionMs = basePositionMs,
        isPlaying = isPlaying,
        speed = playbackSpeed,
        offsetMs = timingOffsetMs,
    )
    val lines = lyrics.lines
    val active = remember(visualPosition, lines) { activeLineIndex(lines, visualPosition) }
    val listState = rememberLazyListState()
    var viewportHeight by remember { mutableStateOf(0) }
    var manualMode by remember(lyrics) { mutableStateOf(false) }
    var lastManualInteraction by remember(lyrics) { mutableLongStateOf(0L) }

    LaunchedEffect(listState.interactionSource, lyrics) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    manualMode = true
                    lastManualInteraction = System.currentTimeMillis()
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    lastManualInteraction = System.currentTimeMillis()
                }
            }
        }
    }
    LaunchedEffect(manualMode, lastManualInteraction) {
        if (manualMode) {
            delay(5_000)
            if (System.currentTimeMillis() - lastManualInteraction >= 4_800) manualMode = false
        }
    }

    suspend fun settleOnActive(animate: Boolean) {
        if (active !in lines.indices || viewportHeight <= 0) return
        var item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == active }
        if (item == null) {
            // Only distant seeks need an index-based approach; normal lyric changes use measured coordinates.
            listState.scrollToItem((active - 2).coerceAtLeast(0))
            withFrameNanos { }
            item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == active }
        }
        item ?: return
        val targetCenter = listState.layoutInfo.viewportStartOffset + viewportHeight * .425f
        val actualCenter = item.offset + item.size / 2f
        val delta = actualCenter - targetCenter
        if (abs(delta) < 1f) return
        val gap = (lines.getOrNull(active + 1)?.timeMs ?: (lines[active].timeMs + 1_400)) - lines[active].timeMs
        val duration = if (!animate || reduceMotion) 1 else (gap * .42f).toInt().coerceIn(260, 680)
        listState.animateScrollBy(delta, tween(durationMillis = duration, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(active, manualMode, viewportHeight, reduceMotion) {
        if (!manualMode) settleOnActive(animate = true)
    }

    Box(Modifier.fillMaxSize().onSizeChanged { viewportHeight = it.height }) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 180.dp, start = 4.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            itemsIndexed(
                items = lines,
                key = { _, line -> "${line.timeMs}:${line.text.hashCode()}" },
                contentType = { _, line -> line.segments.isNotEmpty() },
            ) { index, line ->
                LyricLineView(
                    line = line,
                    current = index == active,
                    distance = abs(index - active),
                    positionMs = if (index == active) visualPosition else if (index < active) Long.MAX_VALUE else Long.MIN_VALUE,
                    fontScale = fontScale,
                    fontFamily = lyricFontFamily,
                    reduceMotion = reduceMotion,
                    onClick = { onSeek(line.timeMs) },
                )
            }
        }

        AnimatedVisibility(
            visible = manualMode,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = .92f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.clickable {
                    manualMode = false
                },
            ) {
                Text("●  現在位置に戻る", Modifier.padding(horizontal = 18.dp, vertical = 11.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = lyricFontFamily)
            }
        }
    }
}

@Composable
private fun LyricLineView(
    line: LyricsLine,
    current: Boolean,
    distance: Int,
    positionMs: Long,
    fontScale: Float,
    fontFamily: FontFamily?,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val lyricColor = MaterialTheme.colorScheme.onBackground
    val glowColor = MaterialTheme.colorScheme.primary
    val animation = if (reduceMotion) tween<Float>(1) else spring(dampingRatio = .9f, stiffness = 300f)
    val alpha by animateFloatAsState(
        targetValue = when (distance) { 0 -> 1f; 1 -> .52f; else -> .27f },
        animationSpec = animation,
        label = "lyric-depth",
    )
    val scale by animateFloatAsState(
        targetValue = if (current && !reduceMotion) 1.038f else 1f,
        animationSpec = animation,
        label = "lyric-focus-scale",
    )
    val lift by animateDpAsState(
        targetValue = if (current && !reduceMotion) 0.dp else 6.dp,
        animationSpec = if (reduceMotion) tween(1) else tween(360, easing = FastOutSlowInEasing),
        label = "lyric-lift",
    )
    val baseColor by animateColorAsState(
        targetValue = lyricColor.copy(alpha = alpha),
        animationSpec = if (reduceMotion) tween(1) else tween(330),
        label = "lyric-color",
    )
    val highlightOffset = when {
        !current -> 0f
        line.segments.isNotEmpty() -> timedCharacterOffset(line, positionMs)
        else -> line.text.length.toFloat()
    }

    var layout by remember(line.text, fontScale, fontFamily) { mutableStateOf<TextLayoutResult?>(null) }
    Box(
        Modifier
            .fillMaxWidth()
            .offset(y = lift)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, .5f)
            }
            .clickable(onClick = onClick)
            .padding(vertical = if (current) 10.dp else 6.dp),
    ) {
        val style = TextStyle(
            // Layout metrics stay identical across state changes; focus uses graphicsLayer scale only.
            fontSize = (27f * fontScale).sp,
            lineHeight = (34f * fontScale).sp,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-.25).sp,
            shadow = if (current && !reduceMotion) Shadow(glowColor.copy(.34f), blurRadius = 26f) else null,
        )
        Text(line.text, color = baseColor.copy(alpha = if (current) .34f else alpha), style = style, onTextLayout = { layout = it })
        if (highlightOffset > 0f) {
            Text(
                line.text,
                color = lyricColor,
                style = style,
                modifier = Modifier.drawWithContent {
                    val result = layout ?: return@drawWithContent
                    val offset = highlightOffset.coerceIn(0f, line.text.length.toFloat())
                    for (visualLine in 0 until result.lineCount) {
                        val start = result.getLineStart(visualLine)
                        val end = result.getLineEnd(visualLine, visibleEnd = true)
                        if (offset <= start) continue
                        val top = result.getLineTop(visualLine)
                        val bottom = result.getLineBottom(visualLine)
                        val right = when {
                            offset >= end -> result.getLineRight(visualLine)
                            else -> {
                                val whole = floor(offset).toInt().coerceIn(start, (end - 1).coerceAtLeast(start))
                                val fraction = offset - floor(offset)
                                val box = result.getBoundingBox(whole)
                                box.left + box.width * fraction
                            }
                        }
                        clipRect(left = result.getLineLeft(visualLine), top = top, right = right + 1f, bottom = bottom) {
                            this@drawWithContent.drawContent()
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun interpolatedPlaybackPosition(
    basePositionMs: Long,
    isPlaying: Boolean,
    speed: Float,
    offsetMs: Int,
) = produceState(
    initialValue = (basePositionMs + offsetMs).coerceAtLeast(0L),
    basePositionMs,
    isPlaying,
    speed,
    offsetMs,
) {
    val base = basePositionMs + offsetMs
    if (!isPlaying) {
        value = base.coerceAtLeast(0L)
        return@produceState
    }
    var firstFrame = 0L
    while (true) {
        withFrameNanos { frame ->
            if (firstFrame == 0L) firstFrame = frame
            value = (base + ((frame - firstFrame) / 1_000_000.0 * speed)).toLong().coerceAtLeast(0L)
        }
    }
}

private fun activeLineIndex(lines: List<LyricsLine>, positionMs: Long): Int {
    var low = 0
    var high = lines.lastIndex
    var answer = 0
    while (low <= high) {
        val middle = (low + high) ushr 1
        if (lines[middle].timeMs <= positionMs) {
            answer = middle
            low = middle + 1
        } else high = middle - 1
    }
    return answer
}

private fun timedCharacterOffset(line: LyricsLine, positionMs: Long): Float {
    if (positionMs < line.timeMs) return 0f
    val segment = line.segments.lastOrNull { positionMs >= it.startMs } ?: return 0f
    if (positionMs >= segment.endMs) return segment.endOffset.toFloat()
    val fraction = ((positionMs - segment.startMs).toFloat() / (segment.endMs - segment.startMs)).coerceIn(0f, 1f)
    val iterator = BreakIterator.getCharacterInstance(Locale.ROOT).apply { setText(line.text) }
    val boundaries = buildList {
        var boundary = iterator.first()
        while (boundary != BreakIterator.DONE) {
            if (boundary in segment.startOffset..segment.endOffset) add(boundary)
            boundary = iterator.next()
        }
    }
    if (boundaries.size < 2) return segment.startOffset + (segment.endOffset - segment.startOffset) * fraction
    val clusterPosition = fraction * (boundaries.size - 1)
    val cluster = floor(clusterPosition).toInt().coerceAtMost(boundaries.lastIndex - 1)
    val withinCluster = clusterPosition - cluster
    return boundaries[cluster] + (boundaries[cluster + 1] - boundaries[cluster]) * withinCluster
}
