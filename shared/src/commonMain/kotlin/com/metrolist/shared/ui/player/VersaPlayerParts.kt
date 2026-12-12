package com.metrolist.shared.ui.player

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlin.math.abs
import kotlin.math.sin

/*
 * Versa player (design/player-combo.html): Now Playing P1+P3+P4, the full lyrics mode and the
 * com.metrolist.shared.ui.vt("Up next", "Berikutnya") bar. Drawn from scratch; only playback state and actions come from Metrolist.
 */

private val Cream = Color(0xFFF4F3EE)
private val Cyan = Color(0xFF7FE3FF)
private val Pink = Color(0xFFFF6F8A)
private val Glow = Color(0xFFE6DEFF)
private val Lilac = Color(0xFFC9B8FF)

private val versaGlassBorder =
    BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))))

// ------------------------------------------------------------------------------------------ shared bits

private fun glowStyle(size: TextUnit) =
    TextStyle(
        color = Glow,
        fontSize = size,
        lineHeight = size * 1.15f,
        fontWeight = FontWeight.ExtraBold,
        shadow = Shadow(Color(0xE6AA8CFF), blurRadius = 28f),
    )

/** Index of the lyric line sung at [positionMs], or -1. */
internal fun versaLyricIndex(
    lyrics: List<LyricsEntry>,
    positionMs: Long,
): Int = lyrics.indexOfLast { it.time <= positionMs && it.text.isNotBlank() }

/** Same bar shape everywhere so the mini player and the player waveform match. */
fun DrawScope.drawVersaWave(
    progress: Float,
    bars: Int,
    played: Color,
    idle: Color,
    gapPx: Float,
    glow: Boolean,
    phase: Float = 0f,
) {
    val w = (size.width - gapPx * (bars - 1)) / bars
    for (i in 0 until bars) {
        val shape = abs(sin(i * 1.37f) * 0.7f + sin(i * 0.41f) * 0.3f)
        val h = size.height * (0.18f + 0.82f * shape)
        val isPlayed = (i * (w + gapPx) + w) <= progress * size.width
        val left = i * (w + gapPx)
        val top = (size.height - h) / 2
        if (isPlayed && glow) {
            drawRoundRect(played.copy(alpha = 0.25f), Offset(left - 1f, top - 1f), Size(w + 2f, h + 2f), CornerRadius(w, w))
        }
        drawRoundRect(if (isPlayed) played else idle, Offset(left, top), Size(w, h), CornerRadius(w / 2, w / 2))
        // Versa: the colour flows across the bar under the playhead (exact position, no jumps).
        val fillTo = progress * size.width
        if (!isPlayed && fillTo > left) {
            clipRect(left = left, top = 0f, right = fillTo.coerceAtMost(left + w), bottom = size.height) {
                drawRoundRect(played, Offset(left, top), Size(w, h), CornerRadius(w / 2, w / 2))
            }
        }
    }
}

@Composable
private fun GlassCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    size: Dp = 42.dp,
    color: Color = Cream,
) {
    VersaPressable(
        onClick = onClick,
        modifier =
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(versaGlassBorder, CircleShape),
        pressedScale = 0.88f,
    ) { androidx.compose.material3.Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.5f)) }
}

/** Black vinyl that spins while playing, with the artwork as its centre label. */
@Composable
fun VersaVinyl(
    thumbnail: String?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "versaVinyl")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "versaVinylSpin",
    )
    // Keep the last angle while paused instead of snapping back.
    val angle = remember { floatArrayOf(0f) }
    if (isPlaying) angle[0] = spin
    Box(
        modifier
            .shadow(24.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF1C1C1C), Color(0xFF0E0E0E))))
            .rotate(angle[0]),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            for (i in 0 until 24) {
                drawCircle(Color.White.copy(alpha = 0.04f), radius = r * (0.40f + i * 0.025f), style = Stroke(1.2f))
            }
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent)),
                startAngle = -60f,
                sweepAngle = 70f,
                useCenter = true,
            )
        }
        AsyncImage(
            url = thumbnail,
            modifier = Modifier.fillMaxSize(0.30f).border(4.dp, Cream, CircleShape),
            shape = CircleShape,
        )
    }
}

/** Waveform progress you can tap or drag to seek. */
@Composable
private fun SeekWave(
    progress: () -> Float,
    playing: Boolean,
    height: Dp,
    played: Color,
    onSeek: (Float) -> Unit,
) {
    var dragProgress by remember { mutableFloatStateOf(-1f) }
    val phaseAnim = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0.001f) }
    androidx.compose.runtime.LaunchedEffect(playing) {
        while (playing) {
            androidx.compose.runtime.withFrameNanos { }
            phaseAnim.snapTo(phaseAnim.value + 0.016f)
        }
    }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(Unit) {
                detectTapGestures { onSeek((it.x / size.width).coerceIn(0f, 1f)) }
            }.pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragProgress = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        onSeek(dragProgress)
                        dragProgress = -1f
                    },
                    onDragCancel = { dragProgress = -1f },
                ) { change, _ -> dragProgress = (change.position.x / size.width).coerceIn(0f, 1f) }
            },
    ) {
        val shown = if (dragProgress >= 0f) dragProgress else progress()
        drawVersaWave(shown, bars = 56, phase = phaseAnim.value, played = played, idle = Color.White.copy(alpha = 0.18f), gapPx = 3.dp.toPx(), glow = true)
    }
}

private fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

// ------------------------------------------------------------------------------------------ now playing

/** Everything the Versa player needs from the stock player screen. */
internal class VersaPlayerState(
    val song: PlayerViewModel.SongUiModel?,
    val isPlaying: Boolean,
    val isLiked: Boolean,
    val durationMs: Long,
    val lyrics: List<LyricsEntry>,
    val lyricsOffsetMs: Long,
    val isLyricsMode: Boolean,
    val queueTitle: String?,
    val queuePosition: Int,
    val queueSize: Int,
    val isShuffleOn: Boolean,
    val repeatMode: Int,
)

internal class VersaPlayerActions(
    val onCollapse: () -> Unit,
    val onMenu: () -> Unit,
    val onAlbum: () -> Unit,
    val onToggleLike: () -> Unit,
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onShuffle: () -> Unit,
    val onRepeat: () -> Unit,
    val onLyricsMode: (Boolean) -> Unit,
    val onLyricsSource: () -> Unit = {},
)

/**
 * The whole portrait Now Playing screen. Leaves [bottomReserve] free at the bottom for the
 * com.metrolist.shared.ui.vt("Up next", "Berikutnya") bar that lives in the queue sheet.
 */
@Composable
internal fun VersaNowPlaying(
    viewModel: PlayerViewModel,
    state: VersaPlayerState,
    actions: VersaPlayerActions,
    bottomReserve: Dp,
    modifier: Modifier = Modifier,
) {
    val position by viewModel.currentPosition.collectAsState()
    val lyricPosition = position + state.lyricsOffsetMs
    val lyricsOffset by androidx.compose.runtime.rememberUpdatedState(state.lyricsOffsetMs)
    val versaClock =
        rememberSmoothClock(lyricPosition, state.isPlaying) {
            val p = viewModel.currentPositionMs()
            // Versa: the detected-vocals correction wins while confident; else the user's offset.
            p + (com.metrolist.shared.playback.VersaVocal.autoOffset(p) ?: lyricsOffset.toLong())
        }
    val progress = if (state.durationMs > 0) (position.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    val song = state.song

    Column(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(bottom = bottomReserve),
    ) {
        // Top bar: collapse · com.metrolist.shared.ui.vt("Playing from", "Diputar dari") (or the song pill in lyrics mode) · menu
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassCircle(com.metrolist.shared.ui.icons.MetrolistIcons.Outlined.KeyboardArrowDown, actions.onCollapse)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.isLyricsMode) {
                    Row(
                        Modifier
                            .fillMaxWidth(0.9f) // Versa: fixed size, ~5% gap to the circles on both sides
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(versaGlassBorder, RoundedCornerShape(50))
                            .clickable { actions.onLyricsMode(false) }
                            .padding(start = 5.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(url = song?.displayThumbnail, modifier = Modifier.size(30.dp), shape = CircleShape)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${song?.title.orEmpty()} · ${song?.artists?.firstOrNull()?.name.orEmpty()}",
                            color = Cream,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1_500, velocity = 30.dp),
                        )
                    }
                } else {
                    Text(com.metrolist.shared.ui.vt("PLAYING FROM", "DIPUTAR DARI"), color = Cream.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    val source = state.queueTitle?.takeIf { it.isNotBlank() } ?: com.metrolist.shared.ui.vt("Queue", "Antrian")
                    val count = if (state.queueSize > 0) " · ${state.queuePosition + 1} / ${state.queueSize}" else ""
                    Text("$source$count", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            // In lyrics mode the right button picks the lyrics provider; otherwise it opens the menu.

            if (state.isLyricsMode) {

                GlassCircle(com.metrolist.shared.ui.icons.MetrolistIcons.Filled.Lyrics, actions.onLyricsSource)

            } else {

                GlassCircle(com.metrolist.shared.ui.icons.MetrolistIcons.Filled.MoreHoriz, actions.onMenu)

            }
        }

        AnimatedContent(
            targetState = state.isLyricsMode,
            transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
            label = "versaLyricsMode",
            modifier = Modifier.weight(1f),
        ) { lyricsMode ->
            if (lyricsMode) {
                androidx.compose.runtime.CompositionLocalProvider(LocalVersaClock provides versaClock) { LyricsMode(state.lyrics, lyricPosition, actions, state.song) }
            } else {
                androidx.compose.runtime.CompositionLocalProvider(LocalVersaClock provides versaClock) { PlayerBody(state, lyricPosition, actions) }
            }
        }

        // Waveform progress + times
        Column(Modifier.padding(horizontal = 24.dp)) {
            SeekWave({ if (state.durationMs > 0) ((versaClock() - lyricsOffset).toFloat() / state.durationMs).coerceIn(0f, 1f) else progress }, state.isPlaying, 36.dp, Cream) { fraction -> actions.onSeek((fraction * state.durationMs).toLong()) }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text(formatTime(position), color = Cream.copy(alpha = 0.55f), fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text(formatTime(state.durationMs), color = Cream.copy(alpha = 0.55f), fontSize = 12.sp)
            }
        }

        // Controls
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ControlText(com.metrolist.shared.ui.icons.MetrolistIcons.Filled.Shuffle, if (state.isShuffleOn) Lilac else Cream.copy(alpha = 0.55f), 20.sp, actions.onShuffle)
            ControlText(com.metrolist.shared.ui.icons.MetrolistIcons.Rounded.SkipPrevious, Cream, 34.sp, actions.onPrevious)
            VersaPressable(
                onClick = actions.onPlayPause,
                modifier =
                    Modifier
                        .size(74.dp)
                        .shadow(24.dp, CircleShape, ambientColor = Color.White, spotColor = Color.White)
                        .clip(CircleShape)
                        .background(Cream),
                pressedScale = 0.9f,
            ) {
                VersaPlayPauseGlyph(state.isPlaying, Color(0xFF08080A), 24.sp)
            }
            ControlText(com.metrolist.shared.ui.icons.MetrolistIcons.Filled.SkipNext, Cream, 34.sp, actions.onNext)
            ControlText(
                if (state.repeatMode == 1) com.metrolist.shared.ui.icons.MetrolistIcons.Filled.RepeatOne else com.metrolist.shared.ui.icons.MetrolistIcons.Filled.Repeat,
                if (state.repeatMode != 0) Lilac else Cream.copy(alpha = 0.55f),
                20.sp,
                actions.onRepeat,
            )
        }
    }
}

@Composable
private fun ControlText(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    size: TextUnit,
    onClick: () -> Unit,
) {
    // Skip / shuffle / repeat squish on press; colour changes (shuffle, repeat) fade in.
    val animatedColor by animateColorAsState(color, tween(250), label = "controlColor")
    VersaPressable(onClick = onClick, modifier = Modifier.size(48.dp).clip(CircleShape)) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = animatedColor, modifier = Modifier.size(size.value.dp))
    }
}

/** P1 + P4: sleeve with the vinyl sliding out, album info on the right, giant title, 3 lyric lines (P3). */
@Composable
private fun PlayerBody(
    state: VersaPlayerState,
    lyricPosition: Long,
    actions: VersaPlayerActions,
) {
    val song = state.song
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val artSize = minOf(maxWidth * 0.47f, maxHeight * 0.36f)
        val sideWidth = maxWidth * 0.3f
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(artSize + 26.dp).padding(top = 10.dp)) {
                VersaVinyl(
                    thumbnail = song?.displayThumbnail,
                    isPlaying = state.isPlaying,
                    modifier = Modifier.offset(x = 24.dp + artSize * 0.47f, y = 8.dp).size(artSize),
                )
                AsyncImage(
                    url = song?.displayThumbnail,
                    modifier =
                        Modifier
                            .offset(x = 24.dp)
                            .size(artSize)
                            .shadow(24.dp, RoundedCornerShape(20.dp))
                            .clickable(onClick = actions.onAlbum),
                    shape = RoundedCornerShape(20.dp),
                )
                Column(Modifier.align(Alignment.TopEnd).padding(end = 22.dp, top = 16.dp), horizontalAlignment = Alignment.End) {
                    Text(
                        song?.artists?.firstOrNull()?.name.orEmpty().uppercase(),
                        color = Cyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(sideWidth),
                    )
                    song?.album?.let {
                        Text(
                            it,
                            color = Cream.copy(alpha = 0.55f),
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(sideWidth).padding(top = 6.dp),
                        )
                    }
                    VersaPressable(onClick = actions.onToggleLike, modifier = Modifier.padding(top = 4.dp).size(44.dp)) {
                        VersaHeart(state.isLiked, 24.sp, Cream.copy(alpha = 0.7f), Pink)
                    }
                }
            }
            // Giant editorial title.
            Text(
                (song?.title ?: "") + ".",
                color = Cream,
                fontSize = 48.sp,
                lineHeight = 46.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-2).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 10.dp),
            )
            Text(
                song?.artists?.joinToString { it.name }.orEmpty(),
                color = Cream.copy(alpha = 0.55f),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp),
            )
            // Lyric window: the lines scroll smoothly upward (no jumping) with the sung one glowing.
            val visible = state.lyrics.withIndex().filter { it.value.text.isNotBlank() }
            if (visible.isNotEmpty()) {
                val index = versaLyricIndex(state.lyrics, lyricPosition)
                val currentPos = visible.indexOfFirst { it.index == index }
                val firstAgent = remember(state.lyrics) { state.lyrics.firstOrNull { it.agent != null && versaVoiceOf(it, null) != VersaVoice.BOTH }?.agent }
                val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(currentPos) { listState.versaScrollToLine(currentPos.coerceAtLeast(0), 0.32f) }
                androidx.compose.foundation.lazy.LazyColumn(
                    state = listState,
                    userScrollEnabled = false,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .padding(start = 24.dp, end = 24.dp, top = 10.dp)
                            .versaFadeEdges()
                            .clickable { actions.onLyricsMode(true) },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(visible.size, key = { visible[it].index }) { pos ->
                        val (i, entry) = visible[pos]
                        val distance = if (currentPos < 0) 2 else abs(pos - currentPos)
                        val dim by androidx.compose.animation.core.animateFloatAsState(
                            when (distance) {
                                0 -> 1f
                                1 -> 0.34f
                                else -> 0.18f
                            },
                            tween(600),
                            label = "lineDim",
                        )
                        Box(Modifier.fillMaxWidth().graphicsLayer { alpha = dim }) {
                            if (distance == 0) {
                                if (versaInInterlude(state.lyrics, lyricPosition)) {
                                    Column {
                                        VersaKaraokeLine(entry, versaLineEnd(state.lyrics, i), lyricPosition, 21.sp, voice = versaVoiceOf(entry, firstAgent))
                                        VersaInterludeDots(dot = 8.dp, modifier = Modifier.padding(top = 10.dp))
                                    }
                                } else {
                                    VersaKaraokeLine(entry, versaLineEnd(state.lyrics, i), lyricPosition, 21.sp, voice = versaVoiceOf(entry, firstAgent))
                                }
                            } else {
                                VersaStaticLyricLine(entry, 21.sp, 24.sp, Cream, versaVoiceOf(entry, firstAgent).textAlign, Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** P3 full: big lyric lines around the sung one, which glows. Tap anywhere to go back. */
@Composable
private fun LyricsMode(
    lyrics: List<LyricsEntry>,
    lyricPosition: Long,
    actions: VersaPlayerActions,
    song: PlayerViewModel.SongUiModel? = null,
) {
    val visible = lyrics.withIndex().filter { it.value.text.isNotBlank() }
    val firstAgent = remember(lyrics) { lyrics.firstOrNull { it.agent != null && versaVoiceOf(it, null) != VersaVoice.BOTH }?.agent }
    if (visible.isEmpty()) {
        Box(Modifier.fillMaxSize().clickable { actions.onLyricsMode(false) }) {
            Text(
                com.metrolist.shared.ui.vt("Lyrics not available", "Lirik belum tersedia"),
                color = Cream.copy(alpha = 0.5f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        return
    }
    val index = versaLyricIndex(lyrics, lyricPosition)
    val currentPos = visible.indexOfFirst { it.index == index }
    // Scrollable: the list follows the song, but pauses for a few seconds after you scroll by hand.
    // Tap a line to jump to it.
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    var lastUserScroll by remember { mutableStateOf<kotlin.time.TimeSource.Monotonic.ValueTimeMark?>(null) }
    val dragging by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragging) { if (dragging) lastUserScroll = kotlin.time.TimeSource.Monotonic.markNow() }
    // Versa share: pick one connected block of lines; the rest goes dark.
    val picking by com.metrolist.shared.state.VersaLyricShare.picking.collectAsState()
    var selA by remember { mutableStateOf(-1) }
    var selB by remember { mutableStateOf(-1) }
    LaunchedEffect(picking) {
        if (!picking) {
            selA = -1
            selB = -1
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { com.metrolist.shared.state.VersaLyricShare.picking.value = false } }
    fun linesOf(a: Int, b: Int) = (a..b).map { visible[it].value.text }
    fun pick(p: Int) {
        when {
            selA < 0 || p in selA..selB -> { selA = p; selB = p }
            p < selA -> if (com.metrolist.shared.state.VersaLyricShare.fits(linesOf(p, selB))) selA = p
            else -> if (com.metrolist.shared.state.VersaLyricShare.fits(linesOf(selA, p))) selB = p
        }
    }
    LaunchedEffect(currentPos) {
        if (currentPos < 0) return@LaunchedEffect
        if (picking) return@LaunchedEffect
        val sinceUser = lastUserScroll?.elapsedNow()?.inWholeMilliseconds ?: Long.MAX_VALUE
        if (sinceUser < 3_000L) return@LaunchedEffect
        listState.versaScrollToLine(currentPos, 0.3f)
    }
    Box(Modifier.fillMaxSize()) {
    androidx.compose.foundation.lazy.LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 26.dp, end = 26.dp, top = 40.dp, bottom = if (picking) 120.dp else 40.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        items(visible.size, key = { visible[it].index }) { pos ->
            val entry = visible[pos].value
            val distance = if (currentPos < 0) 3 else abs(pos - currentPos)
            Box(
                Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        interactionSource = null,
                        indication = null,
                        onLongClick = {
                            com.metrolist.shared.state.VersaLyricShare.picking.value = true
                            selA = pos
                            selB = pos
                        },
                    ) { if (picking) pick(pos) else actions.onSeek(entry.time) }, // Versa: no clip, so glow and pop are never cut
            ) {
                if (picking) {
                    val on = selA >= 0 && pos in selA..selB
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (on) Color(0x1FC9B8FF) else Color.Transparent)
                            .border(1.dp, if (on) Color(0x59C9B8FF) else Color.Transparent, RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        if (on) Box(Modifier.align(Alignment.CenterStart).offset(x = (-14).dp).width(4.dp).height(26.dp).clip(CircleShape).background(Color(0xFFC9B8FF)))
                        VersaStaticLyricLine(entry, 26.sp, 30.sp, if (on) Cream else Cream.copy(alpha = 0.14f), versaVoiceOf(entry, firstAgent).textAlign, extrasAlpha = if (on) 1f else 0.2f)
                    }
                } else if (distance == 0) {
                    Column {
                        VersaKaraokeLine(entry, versaLineEnd(lyrics, visible[pos].index), lyricPosition, 30.sp, voice = versaVoiceOf(entry, firstAgent))
                        if (versaInInterlude(lyrics, lyricPosition)) VersaInterludeDots(modifier = Modifier.padding(top = 22.dp))
                    }
                } else {
                    val alpha =
                        when (distance) {
                            1 -> 0.42f
                            2 -> 0.28f
                            else -> 0.2f
                        }
                    VersaStaticLyricLine(entry, 26.sp, 30.sp, Cream.copy(alpha = alpha), versaVoiceOf(entry, firstAgent).textAlign, extrasAlpha = (alpha + 0.2f).coerceAtMost(1f))
                }
            }
        }
    }
    if (picking) {
        VersaPickBar(
            count = if (selA < 0) 0 else selB - selA + 1,
            modifier = Modifier.align(Alignment.BottomCenter),
            onCancel = { com.metrolist.shared.state.VersaLyricShare.picking.value = false },
            onShare = {
                if (selA >= 0 && song != null) {
                    com.metrolist.shared.state.VersaLyricShare.share?.invoke(
                        com.metrolist.shared.state.VersaLyricShareRequest(
                            songId = song.id,
                            title = song.title,
                            artist = song.artists.joinToString(", ") { it.name },
                            artwork = song.thumbnail,
                            lines = linesOf(selA, selB),
                        ),
                    )
                    com.metrolist.shared.state.VersaLyricShare.picking.value = false
                }
            },
        )
    }
    }
}

/** Bottom glass bar while picking lines to share. */
@Composable
private fun VersaPickBar(
    count: Int,
    modifier: Modifier,
    onCancel: () -> Unit,
    onShare: () -> Unit,
) {
    Row(
        modifier
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Color(0xE6141220))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(32.dp))
            .padding(start = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            com.metrolist.shared.ui.vt("Cancel", "Batal"),
            color = Cream.copy(alpha = 0.7f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(CircleShape).clickable(onClick = onCancel).padding(horizontal = 14.dp, vertical = 10.dp),
        )
        Text(
            if (count == 0) com.metrolist.shared.ui.vt("Tap a line", "Ketuk baris") else com.metrolist.shared.ui.vt("$count lines", "$count baris"),
            color = Cream,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(if (count > 0) Cream else Cream.copy(alpha = 0.3f))
                .clickable(enabled = count > 0, onClick = onShare)
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(com.metrolist.shared.ui.vt("Share", "Bagikan"), color = Color(0xFF0D0B14), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

// ------------------------------------------------------------------------------------------ up next bar

/** Bottom glass card (P4): next song plus Lirik / Antrian shortcuts. Sits in the queue sheet's collapsed slot. */
@Composable
internal fun VersaUpNextBar(
    next: PlayerViewModel.QueueItemUiModel?,
    onNext: () -> Unit,
    onLyrics: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .clip(shape)
            .background(Color(0xFF16141E).copy(alpha = 0.72f))
            .border(versaGlassBorder, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(com.metrolist.shared.ui.vt("UP NEXT", "BERIKUTNYA"), color = Cream.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.weight(1f))
            Text(com.metrolist.shared.ui.vt("Lyrics", "Lirik"), color = Cream.copy(alpha = 0.75f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onLyrics).padding(4.dp))
            Text("·", color = Cream.copy(alpha = 0.4f), fontSize = 12.sp)
            Text(com.metrolist.shared.ui.vt("Queue", "Antrian"), color = Cream.copy(alpha = 0.75f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onQueue).padding(4.dp))
        }
        if (next != null) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onNext), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(url = next.thumbnail, modifier = Modifier.size(40.dp), shape = RoundedCornerShape(10.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(next.title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(next.artists, color = Cream.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                androidx.compose.material3.Icon(com.metrolist.shared.ui.icons.MetrolistIcons.Filled.SkipNext, contentDescription = null, tint = Cream.copy(alpha = 0.55f), modifier = Modifier.size(22.dp))
            }
        } else {
            Text(com.metrolist.shared.ui.vt("Nothing up next", "Tidak ada lagu berikutnya"), color = Cream.copy(alpha = 0.55f), fontSize = 13.sp)
        }
    }
}

/** Room the up-next bar takes at the bottom of the player. */
internal val VersaUpNextBarHeight = 118.dp

// ------------------------------------------------------------------------------------------ lyric motion

/**
 * Lyric line change: the old line slides up and fades away while the new one rises from below,
 * scaling in slightly. Used everywhere Versa shows lyrics so they all move the same way.
 */
@Composable
fun <T> VersaLyricSwap(
    target: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = target,
        modifier = modifier,
        transitionSpec = {
            (
                androidx.compose.animation.slideInVertically(tween(460, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 2 } +
                    fadeIn(tween(420, delayMillis = 60)) +
                    androidx.compose.animation.scaleIn(tween(460), initialScale = 0.94f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f))
            ).togetherWith(
                androidx.compose.animation.slideOutVertically(tween(360, easing = androidx.compose.animation.core.FastOutLinearInEasing)) { -it / 2 } +
                    fadeOut(tween(260)),
            ).using(androidx.compose.animation.SizeTransform(clip = false))
        },
        label = "versaLyricSwap",
    ) { content(it) }
}

/** The sung line: its glow blooms in when it appears, then breathes softly while it lasts. */
@Composable
fun GlowingLine(
    text: String,
    size: TextUnit,
    maxLines: Int = Int.MAX_VALUE,
) {
    val bloom = remember(text) { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(text) { bloom.animateTo(1f, tween(600)) }
    val breathe by rememberInfiniteTransition(label = "glowBreathe").animateFloat(
        initialValue = 0.75f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "glowBreatheValue",
    )
    val radius = 32f * bloom.value * breathe
    Text(
        text,
        style =
            TextStyle(
                color = androidx.compose.ui.graphics.lerp(Cream, Glow, bloom.value),
                fontSize = size,
                lineHeight = size * 1.15f,
                fontWeight = FontWeight.ExtraBold,
                shadow = Shadow(Color(0xE6AA8CFF).copy(alpha = 0.9f * bloom.value), blurRadius = radius.coerceAtLeast(0.1f)),
            ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

// ------------------------------------------------------------------------------------------ tap motion

/** Tappable box that squishes while pressed and springs back on release. */
@Composable
fun VersaPressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pressedScale: Float = 0.82f,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) pressedScale else 1f,
        spring(dampingRatio = 0.45f, stiffness = 600f),
        label = "versaPress",
    )
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.combinedClickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onLongClick = onLongClick,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * Heart that pops when liked: it shrinks, overshoots to 1.4x and settles, the colour flows to
 * pink and a soft ring bursts outwards. Unliking just shrinks it back quietly.
 */
@Composable
fun VersaHeart(
    liked: Boolean,
    size: TextUnit,
    idleColor: Color,
    likedColor: Color = Color(0xFFFF6F8A),
) {
    val pop = remember { Animatable(1f) }
    val ring = remember { Animatable(0f) }
    var first by remember { androidx.compose.runtime.mutableStateOf(true) }
    LaunchedEffect(liked) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        if (liked) {
            ring.snapTo(0f)
            kotlinx.coroutines.coroutineScope {
                launch {
                    pop.animateTo(0.7f, tween(80))
                    pop.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = 400f))
                }
                launch { ring.animateTo(1f, tween(450)) }
            }
        } else {
            pop.animateTo(0.85f, tween(90))
            pop.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 500f))
        }
    }
    val color by animateColorAsState(if (liked) likedColor else idleColor, tween(250), label = "heartColor")
    Box(contentAlignment = Alignment.Center) {
        if (ring.value in 0.01f..0.99f) {
            Canvas(Modifier.size((size.value * 2.2f).dp)) {
                drawCircle(
                    likedColor.copy(alpha = 0.6f * (1f - ring.value)),
                    radius = this.size.minDimension / 2 * (0.4f + 0.6f * ring.value),
                    style = Stroke(width = 3f * (1f - ring.value) + 0.5f),
                )
            }
        }
        androidx.compose.material3.Icon(
            if (liked) com.metrolist.shared.ui.icons.MetrolistIcons.Filled.Favorite else com.metrolist.shared.ui.icons.MetrolistIcons.Outlined.FavoriteBorder,
            contentDescription = if (liked) com.metrolist.shared.ui.vt("Liked", "Disukai") else com.metrolist.shared.ui.vt("Like", "Suka"),
            tint = color,
            modifier =
                Modifier.size((size.value * 1.15f).dp).graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                },
        )
    }
}

/** Play/pause glyph that spins and fades between the two states. */
@Composable
fun VersaPlayPauseGlyph(
    isPlaying: Boolean,
    color: Color,
    size: TextUnit,
) {
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (fadeIn(tween(180)) + androidx.compose.animation.scaleIn(tween(220), initialScale = 0.5f))
                .togetherWith(fadeOut(tween(120)) + androidx.compose.animation.scaleOut(tween(150), targetScale = 0.5f))
        },
        label = "versaPlayPause",
    ) { playing ->
        androidx.compose.material3.Icon(if (playing) com.metrolist.shared.ui.icons.MetrolistIcons.Filled.Pause else com.metrolist.shared.ui.icons.MetrolistIcons.Filled.PlayArrow, contentDescription = if (playing) com.metrolist.shared.ui.vt("Pause", "Jeda") else com.metrolist.shared.ui.vt("Play", "Putar"), tint = color, modifier = Modifier.size((size.value * 1.4f).dp))
    }
}

// ------------------------------------------------------------------------------------------ karaoke

/**
 * Smooth song clock for lyrics. Read it only inside draw / graphicsLayer lambdas: it ticks every
 * frame without recomposing anything, and it only re-syncs to the player when it drifts > 350ms,
 * so the fill never jumps back and forth.
 */
@Composable
fun rememberSmoothClock(
    positionMs: Long,
    isPlaying: Boolean,
    livePositionMs: (() -> Long)? = null,
): () -> Long {
    if (livePositionMs != null) return rememberLiveClock(positionMs, isPlaying, livePositionMs)
    val frame = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val anchor = remember { LongArray(2) } // [0] position, [1] frame time it was taken at
    val playing by androidx.compose.runtime.rememberUpdatedState(isPlaying)
    androidx.compose.runtime.LaunchedEffect(isPlaying) {
        while (isPlaying) androidx.compose.runtime.withFrameMillis { frame.longValue = it }
    }
    androidx.compose.runtime.LaunchedEffect(positionMs, isPlaying) {
        val now = androidx.compose.runtime.withFrameMillis { it }
        val predicted = anchor[0] + (now - anchor[1])
        if (!isPlaying || anchor[1] == 0L || abs(predicted - positionMs) > 350L) {
            anchor[0] = positionMs
            anchor[1] = now
        }
    }
    return remember {
        {
            val f = frame.longValue
            if (playing && anchor[1] != 0L) anchor[0] + (f - anchor[1]).coerceAtLeast(0L) else anchor[0]
        }
    }
}

/**
 * Lyric clock driven by the audio player itself: every frame it asks the player for its real
 * position (which follows the audio clock and playback speed), so lyrics never drift. Tiny
 * backward jitters while playing are ignored so the fill never twitches.
 */
@Composable
private fun rememberLiveClock(
    positionMs: Long,
    isPlaying: Boolean,
    livePositionMs: () -> Long,
): () -> Long {
    val frame = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val live by androidx.compose.runtime.rememberUpdatedState(livePositionMs)
    val playing by androidx.compose.runtime.rememberUpdatedState(isPlaying)
    val fallback by androidx.compose.runtime.rememberUpdatedState(positionMs)
    val last = remember { LongArray(1) }
    androidx.compose.runtime.LaunchedEffect(isPlaying) {
        while (isPlaying) androidx.compose.runtime.withFrameMillis { frame.longValue = it }
    }
    return remember {
        {
            frame.longValue // read so the draw phase re-runs every frame
            val p = runCatching { live() }.getOrElse { fallback }
            val prev = last[0]
            val out = if (playing && p < prev && prev - p < 120L) prev else p
            last[0] = out
            out
        }
    }
}

/** The lyric clock of the open player; karaoke text reads it in the draw phase. */
val LocalVersaClock = androidx.compose.runtime.staticCompositionLocalOf<(() -> Long)?> { null }

/**
 * Text whose sung part is painted in [sung] (with a steady glow) over a dim copy, revealed left to
 * right by [progress] with a soft edge. Everything moves in the draw phase, so it never stutters.
 */
@Composable
fun VersaFillText(
    text: String,
    style: TextStyle,
    sung: Color,
    rest: Color,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    glow: Color? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    Box(modifier) {
        Text(text, style = style.copy(color = rest, shadow = null), maxLines = maxLines, overflow = overflow)
        Text(
            text,
            style = style.copy(color = sung, shadow = glow?.let { Shadow(it, blurRadius = 18f) }),
            maxLines = maxLines,
            overflow = overflow,
            modifier =
                Modifier
                    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                    .drawWithContent {
                        val p = progress().coerceIn(0f, 1f)
                        if (p <= 0f) return@drawWithContent
                        drawContent()
                        if (p >= 1f) return@drawWithContent
                        // Versa: a soft edge no wider than a third of the word, so short words and
                        // single characters light up as soon as they start (not after the edge passes).
                        val edge = minOf(18.dp.toPx(), size.width * 0.3f)
                        val x = p * (size.width + edge)
                        drawRect(
                            Brush.horizontalGradient(
                                0f to Color.Black,
                                1f to Color.Transparent,
                                startX = x - edge,
                                endX = x,
                            ),
                            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                        )
                    },
        )
    }
}

/** Real words, not an empty line or a bare "♪" marker. */
fun versaIsSung(text: String): Boolean = text.any { it.isLetterOrDigit() }

/**
 * When the singer actually finishes a line. Uses the provider's end time or last word, otherwise
 * an estimate from the word count — never stretched over a long music-only gap before the next line.
 */
fun versaLineEnd(
    lyrics: List<LyricsEntry>,
    index: Int,
): Long {
    val e = lyrics[index]
    val next = lyrics.drop(index + 1).firstOrNull { versaIsSung(it.text) }?.time
    // Always finish the fill a moment before the next line takes over.
    val cap = next?.let { it - 180L } ?: Long.MAX_VALUE
    e.endTime?.let { return minOf(it, cap).coerceAtLeast(e.time + 200L) }
    e.words?.lastOrNull()?.let { return minOf((it.endTime * 1000).toLong(), cap).coerceAtLeast(e.time + 200L) }
    val words = e.text.split(' ').count { it.isNotBlank() }.coerceAtLeast(1)
    // Line-synced only: sing until the next line starts (minus a breath) when that gap is a
    // believable singing length for this many words; a longer gap means music, so estimate.
    val estimate = e.time + 600L + words * 380L
    if (next == null) return estimate
    val gap = next - e.time
    val maxSing = 1_500L + words * 750L
    return if (gap <= maxSing) next - minOf(250L, gap / 8) else estimate
}

/** True during an instrumental break: the last line is done and the next one is still a while away. */
fun versaInInterlude(
    lyrics: List<LyricsEntry>,
    positionMs: Long,
): Boolean {
    val idx = lyrics.indexOfLast { it.time <= positionMs && versaIsSung(it.text) }
    val next = lyrics.drop(idx + 1).firstOrNull { versaIsSung(it.text) }?.time ?: return false
    if (next - positionMs < 1_200L) return false
    if (idx < 0) return next - positionMs > 2_000L
    return positionMs > versaLineEnd(lyrics, idx) + 400L
}

/** Spotify-like three dots that breathe while only the music plays. */
@Composable
fun VersaInterludeDots(
    color: Color = Glow,
    dot: Dp = 10.dp,
    modifier: Modifier = Modifier,
) {
    val t = rememberInfiniteTransition(label = "interlude")
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(dot * 0.8f), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            val a by t.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1200, delayMillis = i * 160, easing = androidx.compose.animation.core.FastOutSlowInEasing), RepeatMode.Reverse),
                label = "dot$i",
            )
            Box(
                Modifier
                    .size(dot)
                    .graphicsLayer {
                        val s = 0.7f + 0.5f * a
                        scaleX = s
                        scaleY = s
                        alpha = 0.35f + 0.65f * a
                    }.clip(CircleShape)
                    .background(color),
            )
        }
    }
}

/** Scripts written without spaces (Japanese, Chinese, Korean syllables, Thai): timed per character. */
fun Char.isVersaNoSpaceScript(): Boolean =
    this.code in 0x3040..0x30FF || // hiragana, katakana
        this.code in 0x3400..0x4DBF || // CJK ext A
        this.code in 0x4E00..0x9FFF || // CJK ideographs
        this.code in 0xF900..0xFAFF ||
        this.code in 0xFF66..0xFF9F || // half-width katakana
        this.code in 0xAC00..0xD7AF || // hangul
        this.code in 0x0E00..0x0E7F // thai

/**
 * Word timings for a line. Each unit carries its own trailing space, so units can be laid out
 * with no extra gap. Latin syllables of one word are joined ("rin"+"du" → "rindu"); scripts
 * without spaces (Japanese, Chinese, Korean, Thai) stay per character / syllable as timed.
 * Without provider timings, Latin splits by word and those scripts by character.
 */
fun versaWordTimes(
    entry: LyricsEntry,
    endMs: Long,
): List<Triple<String, Long, Long>> = versaWordSegments(entry, endMs).map { Triple(it.text, it.start, it.end) }

/**
 * True when [entry] has provider word timings that look real: they start near the line, stay inside
 * it, and are not squashed (zero-length) or all the same length (generated, not sung).
 */
fun versaTimingReliable(
    entry: LyricsEntry,
    endMs: Long,
): Boolean {
    val words = entry.words?.filter { it.text.isNotBlank() }.orEmpty()
    if (words.isEmpty()) return false
    if (words.size == 1) return true
    val starts = words.map { (it.startTime * 1000).toLong() }
    val ends = words.map { (it.endTime * 1000).toLong() }
    // Words out of order or far outside the line.
    if (starts.zipWithNext().any { (a, b) -> b < a - 30 }) return false
    if (kotlin.math.abs(starts.first() - entry.time) > 1500) return false
    if (endMs > entry.time && ends.last() > endMs + 1500) return false
    val durations = starts.indices.map { ends[it] - starts[it] }
    // Many words with (almost) no length: the provider only knew the line.
    if (durations.count { it < 40 } * 3 > durations.size) return false
    // Every word exactly as long as the others: spread evenly by a tool, not timed to the voice.
    if (durations.size >= 4) {
        val avg = durations.average()
        val spread = durations.maxOf { kotlin.math.abs(it - avg) }
        if (avg > 0 && spread < avg * 0.04) return false
    }
    return true
}

/** A karaoke word with its syllables: (characters, start, end) for each, in order. */
class VersaWordSeg(
    val text: String,
    val start: Long,
    val end: Long,
    val syllables: List<Triple<Int, Long, Long>>,
) {
    /** Fill fraction (0..1 of the characters) at [t], syllable by syllable. */
    fun fill(t: Long): Float {
        val total = syllables.sumOf { it.first }.coerceAtLeast(1)
        var done = 0f
        for ((n, s, e) in syllables) {
            if (t >= e) {
                done += n
            } else {
                if (t > s) done += n * (t - s).toFloat() / (e - s).coerceAtLeast(1L)
                break
            }
        }
        return done / total
    }
}

/** Splits a Latin word into syllables (CV pattern; "ng"/"ny" stay together). */
fun versaSyllables(word: String): List<String> {
    val vowels = "aeiouyAEIOUYàáâãäåèéêëìíîïòóôõöùúûüÀÁÂÃÄÈÉÊËÌÍÎÏÒÓÔÕÖÙÚÛÜ"
    fun isV(c: Char) = c in vowels
    val letters = word.trimEnd()
    if (letters.length <= 3 || letters.any { it.isVersaNoSpaceScript() }) return listOf(word)
    val groups = mutableListOf<Int>() // index of each vowel group start
    var i = 0
    while (i < letters.length) {
        if (isV(letters[i])) {
            groups += i
            while (i < letters.length && isV(letters[i])) i++
        } else {
            i++
        }
    }
    if (groups.size < 2) return listOf(word)
    val cuts = mutableListOf<Int>()
    for (g in 1 until groups.size) {
        var prevEnd = groups[g - 1]
        while (prevEnd < letters.length && isV(letters[prevEnd])) prevEnd++
        val cons = groups[g] - prevEnd
        val cut =
            when {
                cons <= 1 -> prevEnd
                cons == 2 && letters.substring(prevEnd, groups[g]).lowercase() in setOf("ng", "ny", "sy", "kh", "ch", "sh", "th", "ph") -> prevEnd
                else -> prevEnd + 1
            }
        if (cut > 0 && cut < letters.length) cuts += cut
    }
    val out = mutableListOf<String>()
    var at = 0
    for (c in cuts) {
        out += word.substring(at, c)
        at = c
    }
    out += word.substring(at)
    return out.filter { it.isNotEmpty() }
}

fun versaWordSegments(
    entry: LyricsEntry,
    endMs: Long,
): List<VersaWordSeg> {
    val timed = entry.words?.filter { it.text.isNotBlank() }.orEmpty()
    if (timed.isNotEmpty()) {
        data class U(
            var text: String,
            val start: Long,
            var end: Long,
            var cjk: Boolean,
            val parts: MutableList<Triple<Int, Long, Long>> = mutableListOf(),
        )
        val units = mutableListOf<U>()
        var joinNext = false
        for (w in timed) {
            val t = w.text.trim()
            val s = (w.startTime * 1000).toLong()
            val e = (w.endTime * 1000).toLong()
            val cjk = t.any { it.isVersaNoSpaceScript() }
            val last = units.lastOrNull()
            if (joinNext && last != null && !cjk && !last.cjk) {
                last.text += t
                last.end = e
                last.parts += Triple(t.length, s, e)
            } else {
                units += U(t, s, e, cjk).also { it.parts += Triple(t.length, s, e) }
            }
            val spaced = w.hasTrailingSpace || w.text.endsWith(" ")
            joinNext = !spaced
            if (spaced && !cjk) units.last().text += " "
        }
        val lastEnd = units.lastOrNull()?.end ?: return emptyList()
        val clip = lastEnd > endMs && endMs > entry.time
        // Keep the provider's real timings; only words that run past the next line are clipped.
        fun c(s: Long, e: Long): Pair<Long, Long> {
            if (!clip) return s to e
            val cs = s.coerceAtMost(endMs - 1)
            return cs to e.coerceIn(cs + 1, endMs)
        }
        return units.map { u ->
            val (s, e) = c(u.start, u.end)
            VersaWordSeg(u.text, s, e, u.parts.map { (n, ps, pe) -> c(ps, pe).let { Triple(n, it.first, it.second) } })
        }
    }
    // No provider timings: tokens are Latin words (with their space) or single CJK/Thai characters.
    val tokens = mutableListOf<String>()
    val buf = StringBuilder()
    fun flush() {
        if (buf.isNotEmpty()) tokens += buf.toString()
        buf.clear()
    }
    for (c in entry.text) {
        when {
            c.isVersaNoSpaceScript() -> {
                flush()
                tokens += c.toString()
            }
            c == ' ' -> {
                buf.append(' ')
                flush()
            }
            else -> {
                buf.append(c)
            }
        }
    }
    flush()
    val parts = tokens.filter { it.isNotBlank() }
    // Versa: time is shared per syllable (how singers pace words), not per letter.
    val sylls = parts.map { versaSyllables(it) }
    val total = sylls.sumOf { it.size }.coerceAtLeast(1)
    var acc = 0
    val span = (endMs - entry.time).coerceAtLeast(1L)
    return parts.mapIndexed { k, w ->
        val s = entry.time + span * acc / total
        val pieces =
            sylls[k].map { p ->
                val ps = entry.time + span * acc / total
                acc++
                Triple(p.trimEnd().length.coerceAtLeast(1), ps, entry.time + span * acc / total)
            }
        VersaWordSeg(w, s, entry.time + span * acc / total, pieces)
    }
}

/**
 * Karaoke line: each word fills from left to right with a soft edge as it is sung and floats up
 * gently when it starts; the glow is steady. A second vocalist gets cyan, right-aligned words
 * that slide in sideways. All motion is driven by [LocalVersaClock] in the draw phase.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun VersaKaraokeLine(
    entry: LyricsEntry,
    endMs: Long,
    positionMs: Long,
    size: TextUnit,
    modifier: Modifier = Modifier,
    secondVoice: Boolean = false,
    voice: VersaVoice = if (secondVoice) VersaVoice.SECOND else VersaVoice.LEAD,
    restColor: Color = Cream.copy(alpha = 0.35f),
) {
    val baseClock = LocalVersaClock.current ?: { positionMs }
    // Versa: lines without provider word timings follow the detected singing, so music between
    // phrases pauses the fill instead of stretching it.
    val clock = if (entry.words.isNullOrEmpty()) rememberVocalPacedClock(entry, endMs, baseClock) else baseClock
    val sungColor = voice.sung
    val glow = voice.glow
    val words = remember(entry, endMs) { versaWordSegments(entry, endMs) }
    // Versa: only animate word by word when the timings can follow the singer; otherwise the
    // whole line lights up at once when it starts (never early, never lagging behind).
    val wordByWord = remember(entry, endMs) { versaTimingReliable(entry, endMs) }
    val scale = if (entry.isBackground) 0.8f else 1f
    val style =
        TextStyle(
            fontSize = size * scale,
            lineHeight = size * scale * 1.15f,
            fontWeight = FontWeight.ExtraBold,
        )
    // Versa: kanji runs carry a small kana reading above them (furigana).
    val units = remember(entry, words) { versaRubyUnits(entry, words) }
    val hasRuby = units.any { it.reading != null }
    val rubyStyle = versaRubyStyle(size * scale)
    Column(modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement =
            when (voice) {
                VersaVoice.SECOND -> Arrangement.spacedBy(0.dp, Alignment.End) // units carry their own spaces
                VersaVoice.BOTH -> Arrangement.spacedBy(0.dp, Alignment.CenterHorizontally)
                VersaVoice.LEAD -> Arrangement.spacedBy(0.dp)
            },
        verticalArrangement = Arrangement.Bottom,
    ) {
        units.forEach { unit ->
            val w = unit.text
            val s = if (wordByWord) unit.start else entry.time
            val e = if (wordByWord) unit.end else endMs
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (hasRuby) {
                Text(unit.reading ?: "", style = rubyStyle, color = voice.sung.copy(alpha = 0.75f), maxLines = 1, softWrap = false)
            }
            VersaFillText(
                text = w,
                style = style,
                sung = sungColor,
                rest = restColor,
                glow = glow,
                progress = {
                    if (wordByWord) unit.fill(clock()) else ((baseClock() - entry.time) / 160f).coerceIn(0f, 1f)
                },
                modifier =
                    Modifier.graphicsLayer {
                        val t = clock()
                        // Ease in over 450ms from the word's start; soft lift while it is sung.
                        val enter = ((t - s) / 450f).coerceIn(0f, 1f).let { 1f - (1f - it) * (1f - it) * (1f - it) }
                        val sing = (((t - s) / 250f).coerceIn(0f, 1f) * ((e - t) / 250f).coerceIn(0f, 1f))
                        val off = (1f - enter) * 5.dp.toPx() * if (t >= s - 600) 1f else 1f
                        if (voice == VersaVoice.SECOND) translationX = off else translationY = off
                        val sc = 1f + 0.03f * sing
                        scaleX = sc
                        scaleY = sc
                    },
            )
            }
        }
    }
    VersaLyricExtras(entry, size * scale, voice.textAlign, 1f)
    }
}

private fun versaRubyStyle(size: TextUnit) =
    TextStyle(fontSize = size * 0.42f, lineHeight = size * 0.5f, fontWeight = FontWeight.Bold)

/** A karaoke unit; kanji runs become one unit so their reading sits above them while sung. */
class VersaRubyUnit(
    val text: String,
    val start: Long,
    val end: Long,
    val reading: String?,
    val syllables: List<Triple<Int, Long, Long>> = listOf(Triple(text.trimEnd().length.coerceAtLeast(1), start, end)),
) {
    fun fill(t: Long): Float = VersaWordSeg(text, start, end, syllables).fill(t)
}

fun versaRubyUnits(
    entry: LyricsEntry,
    segs: List<VersaWordSeg>,
): List<VersaRubyUnit> {
    val rubies = entry.rubies?.sortedBy { it.start }
    if (rubies.isNullOrEmpty()) return segs.map { VersaRubyUnit(it.text, it.start, it.end, null, it.syllables) }
    // Cut every word at kanji-run edges (time shared per character), then join the pieces of one run.
    class Piece(val text: String, val s: Long, val e: Long, val ruby: com.metrolist.shared.model.VersaRuby?)
    val pieces = mutableListOf<Piece>()
    var cursor = 0
    for (seg in segs) {
        val core = seg.text.trimEnd()
        val tail = seg.text.substring(core.length)
        val at = if (core.isEmpty()) -1 else entry.text.indexOf(core, cursor)
        if (at < 0) {
            pieces += Piece(seg.text, seg.start, seg.end, null)
            continue
        }
        cursor = at + core.length
        val cuts = mutableSetOf(0, core.length)
        rubies.forEach { r ->
            if (r.start - at in 1 until core.length) cuts += r.start - at
            if (r.end - at in 1 until core.length) cuts += r.end - at
        }
        val list = cuts.sorted()
        val span = (seg.end - seg.start).coerceAtLeast(1L)
        for (k in 0 until list.size - 1) {
            val a = list[k]
            val b = list[k + 1]
            val ps = seg.start + span * a / core.length
            val pe = seg.start + span * b / core.length
            val ruby = rubies.firstOrNull { at + a >= it.start && at + a < it.end }
            pieces += Piece(core.substring(a, b) + if (k == list.size - 2) tail else "", ps, pe, ruby)
        }
    }
    val out = mutableListOf<VersaRubyUnit>()
    var i = 0
    while (i < pieces.size) {
        val p = pieces[i]
        if (p.ruby == null) {
            out += VersaRubyUnit(p.text, p.s, p.e, null)
            i++
            continue
        }
        var j = i
        val parts = mutableListOf<Triple<Int, Long, Long>>()
        val sb = StringBuilder()
        while (j < pieces.size && pieces[j].ruby === p.ruby) {
            sb.append(pieces[j].text)
            parts += Triple(pieces[j].text.trimEnd().length.coerceAtLeast(1), pieces[j].s, pieces[j].e)
            j++
        }
        out += VersaRubyUnit(sb.toString(), p.s, pieces[j - 1].e, p.ruby.reading, parts)
        i = j
    }
    return out
}

/** Romanized line and translation, small, under the original lyric (when switched on). */
@Composable
fun VersaLyricExtras(
    entry: LyricsEntry,
    size: TextUnit,
    align: TextAlign,
    alpha: Float,
) {
    val settings = com.metrolist.shared.settings.Settings.shared
    val roman = entry.romanizedText?.takeIf { settings.lyricsRomanizationEnabled && it.isNotBlank() && it.trim() != entry.text.trim() }
    val translated = entry.translatedText?.takeIf { settings.lyricsShowTranslations && it.isNotBlank() && it.trim() != entry.text.trim() }
    if (roman != null) {
        Text(
            roman,
            color = Cream.copy(alpha = 0.6f * alpha),
            fontSize = size * 0.42f,
            lineHeight = size * 0.54f,
            fontWeight = FontWeight.SemiBold,
            textAlign = align,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }
    if (translated != null) {
        Text(
            translated,
            color = Color(0xFFC9B8FF).copy(alpha = 0.8f * alpha),
            fontSize = size * 0.48f,
            lineHeight = size * 0.6f,
            fontWeight = FontWeight.SemiBold,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            textAlign = align,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }
}

/** A lyric line that is not being sung: plain text, with furigana and extras when present. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun VersaStaticLyricLine(
    entry: LyricsEntry,
    size: TextUnit,
    lineHeight: TextUnit,
    color: Color,
    align: TextAlign,
    modifier: Modifier = Modifier,
    extrasAlpha: Float = 1f,
) {
    Column(modifier.fillMaxWidth()) {
        val rubies = entry.rubies
        if (rubies.isNullOrEmpty()) {
            Text(entry.text, color = color, fontSize = size, lineHeight = lineHeight, fontWeight = FontWeight.ExtraBold, textAlign = align, modifier = Modifier.fillMaxWidth())
        } else {
            // Split into plain pieces and kanji runs with their reading.
            val pieces = mutableListOf<Pair<String, String?>>()
            var at = 0
            rubies.sortedBy { it.start }.forEach { r ->
                if (r.start < at || r.end > entry.text.length) return@forEach
                if (r.start > at) versaSplitPlain(entry.text.substring(at, r.start)).forEach { pieces += it to null }
                pieces += entry.text.substring(r.start, r.end) to r.reading
                at = r.end
            }
            if (at < entry.text.length) versaSplitPlain(entry.text.substring(at)).forEach { pieces += it to null }
            val style = TextStyle(fontSize = size, lineHeight = lineHeight, fontWeight = FontWeight.ExtraBold)
            val rubyStyle = versaRubyStyle(size)
            androidx.compose.foundation.layout.FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement =
                    when (align) {
                        TextAlign.End -> Arrangement.End
                        TextAlign.Center -> Arrangement.Center
                        else -> Arrangement.Start
                    },
                verticalArrangement = Arrangement.Bottom,
            ) {
                pieces.forEach { (t, reading) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(reading ?: "", style = rubyStyle, color = color, maxLines = 1, softWrap = false)
                        Text(t, style = style, color = color, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        VersaLyricExtras(entry, size, align, extrasAlpha)
    }
}

/**
 * Who sings a line. Lead sits left, the second singer right, and lines sung together (a "group"
 * agent) sit in the centre in a blend of both singers' colours (lilac + cyan).
 */
enum class VersaVoice(
    val sung: Color,
    val glow: Color,
    val textAlign: TextAlign,
) {
    LEAD(Color(0xFFE6DEFF), Color(0xB3AA8CFF), TextAlign.Start),
    SECOND(Color(0xFF7FE3FF), Color(0xB37FE3FF), TextAlign.End),
    BOTH(
        androidx.compose.ui.graphics.lerp(Color(0xFFE6DEFF), Color(0xFF7FE3FF), 0.5f),
        androidx.compose.ui.graphics.lerp(Color(0xB3AA8CFF), Color(0xB37FE3FF), 0.5f),
        TextAlign.Center,
    ),
}

/** Voice of [entry]; [firstAgent] is the song's first singer (the lead). */
fun versaVoiceOf(
    entry: LyricsEntry,
    firstAgent: String?,
): VersaVoice {
    val agent = entry.agent ?: return VersaVoice.LEAD
    // Group agents ("v1001", "v1002"…) mean several singers at once.
    val number = agent.removePrefix("v").toIntOrNull()
    if (number != null && number in 1000..1999) return VersaVoice.BOTH
    return if (agent == firstAgent) VersaVoice.LEAD else VersaVoice.SECOND
}

/**
 * Time for a line-synced lyric line paced by the singer: it advances only while the played audio
 * sounds like singing, over the time the words need (about 230 ms a syllable-ish unit). If the
 * detector misses the voice it still finishes by [endMs]; without vocal data it is plain time.
 */
@Composable
fun rememberVocalPacedClock(
    entry: LyricsEntry,
    endMs: Long,
    base: () -> Long,
): () -> Long {
    val memo = remember(entry, endMs) { LongArray(2) { Long.MIN_VALUE } }
    return remember(entry, endMs, base) {
        {
            val t = base()
            if (memo[0] == t) {
                memo[1]
            } else {
                val start = entry.time
                val span = (endMs - start).coerceAtLeast(1L)
                val units = entry.text.count { it.isVersaNoSpaceScript() } + entry.text.split(' ').count { it.any(Char::isLetterOrDigit) }
                val need = (300L + units * 230L).coerceIn(400L, span)
                val out =
                    if (t <= start || t >= endMs || need >= span) {
                        t
                    } else {
                        val sung = com.metrolist.shared.playback.VersaVocal.singingMsBetween(start, t)
                        if (sung == null) {
                            t
                        } else {
                            val paced = start + sung * span / need
                            // never further behind than the music the line has room for
                            paced.coerceIn(t - (span - need), endMs)
                        }
                    }
                memo[0] = t
                memo[1] = out
                out
            }
        }
    }
}

/** Glide (not jump) so [index] sits at [anchor] of the viewport height; far jumps snap first. */
suspend fun androidx.compose.foundation.lazy.LazyListState.versaScrollToLine(
    index: Int,
    anchor: Float,
) {
    // Always glide: when the line is off screen, estimate the distance from the average line
    // height, glide there, then settle precisely on the line.
    val target = (layoutInfo.viewportSize.height * anchor).toInt()
    val visible = layoutInfo.visibleItemsInfo
    if (visible.isEmpty()) return
    val item = visible.firstOrNull { it.index == index }
    val distance =
        if (item != null) {
            (item.offset - target).toFloat()
        } else {
            val avg = visible.sumOf { it.size }.toFloat() / visible.size + layoutInfo.mainAxisItemSpacing
            val first = visible.first()
            (index - first.index) * avg + first.offset - target
        }
    animateScrollBy(distance, tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    val settled = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val rest = (settled.offset - target).toFloat()
    if (kotlin.math.abs(rest) > 2f) animateScrollBy(rest, tween(250))
}

/** Soft fade at the top and bottom of a lyric window. */
fun Modifier.versaFadeEdges(): Modifier =
    this
        .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.18f to Color.Black,
                    0.82f to Color.Black,
                    1f to Color.Transparent,
                ),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }

/** Plain text pieces for a flow layout: CJK characters one by one, other words with their space. */
private fun versaSplitPlain(text: String): List<String> {
    val out = mutableListOf<String>()
    val buf = StringBuilder()
    for (c in text) {
        if (c.isVersaNoSpaceScript()) {
            if (buf.isNotEmpty()) out += buf.toString()
            buf.clear()
            out += c.toString()
        } else {
            buf.append(c)
            if (c == ' ') {
                out += buf.toString()
                buf.clear()
            }
        }
    }
    if (buf.isNotEmpty()) out += buf.toString()
    return out
}
