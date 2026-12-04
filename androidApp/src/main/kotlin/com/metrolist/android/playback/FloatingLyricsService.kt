package com.metrolist.android.playback

import com.metrolist.shared.ui.player.isVersaNoSpaceScript

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.metrolist.android.MainActivity
import com.metrolist.shared.state.FloatingLyricsBridge
import com.metrolist.shared.ui.components.images.AsyncImage
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Versa Lyric Island (design/floating-lyrics.html): a black pill near the camera that shows the
 * line being sung. Tap to expand into full controls, swipe up or sideways to tuck it into a dot.
 */
class FloatingLyricsService : Service() {
    private var windowManager: WindowManager? = null
    private var view: ComposeView? = null
    private val owner = OverlayOwner()
    private val mode = mutableStateOf(IslandMode.COMPACT)

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        if (!canDrawOverlays(this)) {
            stopSelf()
            return
        }
        owner.start()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val camera = findCamera()
        val composeView =
            ComposeView(this).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setContent {
                    LyricIsland(
                        mode = mode.value,
                        camera = camera,
                        onModeChange = { mode.value = it },
                        onOpenApp = ::openApp,
                    )
                }
                // A tap anywhere else shrinks the expanded island back to the pill.
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_OUTSIDE && mode.value == IslandMode.FULL) {
                        mode.value = IslandMode.COMPACT
                    }
                    false
                }
            }
        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
        val params =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                // Wrapped around the punch-hole. The pill is tall enough that its lower half sits
                // below the status bar, so it can still be tapped and swiped.
                y = (camera.topPx + camera.sizePx / 2 - 20 * resources.displayMetrics.density).toInt().coerceAtLeast(0) // Versa: pill (36dp + 2dp padding) centred on the camera
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        runCatching { windowManager?.addView(composeView, params) }.onFailure {
            stopSelf()
            return
        }
        view = composeView
        applyOrientation(resources.configuration)
    }

    // Versa: no island in landscape (video, games); it comes back in portrait.
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        applyOrientation(newConfig)
    }

    private fun applyOrientation(config: android.content.res.Configuration) {
        val landscape = config.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        view?.visibility = if (landscape) android.view.View.GONE else android.view.View.VISIBLE
    }

    override fun onDestroy() {
        view?.let { runCatching { windowManager?.removeView(it) } }
        view = null
        owner.stop()
        super.onDestroy()
    }

    @SuppressLint("DiscouragedApi", "InternalInsetResource")
    private fun statusBarHeight(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else (24 * resources.displayMetrics.density).toInt()
    }

    /** Where the front camera punch-hole is; falls back to the top centre of the screen. */
    private fun findCamera(): CameraHole {
        val metrics = resources.displayMetrics
        val screenW = metrics.widthPixels.toFloat()
        val fallback = CameraHole(centerXPx = screenW / 2, topPx = 8 * metrics.density, sizePx = 24 * metrics.density, screenWidthPx = screenW, density = metrics.density)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return fallback
        val rect =
            runCatching {
                @Suppress("DEPRECATION")
                windowManager?.defaultDisplay?.cutout?.boundingRects?.firstOrNull { it.top < metrics.heightPixels / 4 }
            }.getOrNull() ?: return fallback
        return CameraHole(
            centerXPx = rect.exactCenterX(),
            topPx = rect.top.toFloat(),
            sizePx = maxOf(rect.width(), rect.height()).toFloat(),
            screenWidthPx = screenW,
            density = metrics.density,
        )
    }

    private fun openApp() {
        mode.value = IslandMode.COMPACT
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    companion object {
        fun canDrawOverlays(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

        fun start(context: Context) {
            if (!canDrawOverlays(context)) return
            runCatching { context.startService(Intent(context, FloatingLyricsService::class.java)) }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingLyricsService::class.java))
        }
    }
}

/** Lifecycle + saved state for a ComposeView that lives in a window, not an activity. */
private class OverlayOwner :
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    fun start() {
        savedState.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}

private enum class IslandMode { COMPACT, FULL, HIDDEN }

private val Ink = Color(0xFFF4F3EE)
private val Muted = Color(0xFF77777D)
private val Track = Color(0xFF2A2A30)
private val Mint = Color(0xFF9FE1CB)
private val HeartPink = Color(0xFFD4537E)

/** Snapshot of the bridge, refreshed a few times a second. */
private data class IslandSnapshot(
    val line: String?,
    val chunk: Triple<String, Long, Long>?,
    val interlude: Boolean = false,
    val next: String?,
    val title: String,
    val artist: String,
    val artwork: String?,
    val positionMs: Long,
    val durationMs: Long,
    val isPlaying: Boolean,
    val isLiked: Boolean,
    val entry: Pair<com.metrolist.shared.model.LyricsEntry, Long>? = null,
)

private fun snapshot() =
    IslandSnapshot(
        line = FloatingLyricsBridge.currentLine(),
        chunk = compactChunk(),
        interlude = com.metrolist.shared.ui.player.versaInInterlude(FloatingLyricsBridge.lyrics.value, FloatingLyricsBridge.lyricClock()),
        next = FloatingLyricsBridge.nextLine(),
        title = FloatingLyricsBridge.title.value,
        artist = FloatingLyricsBridge.artist.value,
        artwork = FloatingLyricsBridge.artwork.value,
        positionMs = FloatingLyricsBridge.positionProvider(),
        durationMs = FloatingLyricsBridge.durationMs.value,
        isPlaying = FloatingLyricsBridge.isPlaying.value,
        isLiked = FloatingLyricsBridge.isLiked.value,
        entry = islandEntry,
    )

/**
 * Versa: the compact island only fits a few words, so a long line is cut into small chunks
 * (about 18 characters) that follow the song — by word timings when the lyrics have them,
 * otherwise spread evenly over the line's duration.
 */
/** Word timings of the chunk the island shows, so its fill follows each sung word. */
@Volatile private var islandEntry: Pair<com.metrolist.shared.model.LyricsEntry, Long>? = null

@Volatile private var islandChunkWords: List<Triple<String, Long, Long>> = emptyList()

private fun compactChunk(): Triple<String, Long, Long>? {
    val entries = FloatingLyricsBridge.lyrics.value
    if (entries.isEmpty()) return null
    val pos = FloatingLyricsBridge.lyricClock()
    val idx = entries.indexOfLast { it.time <= pos && com.metrolist.shared.ui.player.versaIsSung(it.text) }
    if (idx < 0) {
        islandEntry = null
        return null
    }
    val e = entries[idx]
    val end = com.metrolist.shared.ui.player.versaLineEnd(entries, idx)
    islandEntry = e to end
    // Shared word timings: syllables joined ("rin"+"du" = "rindu"), line end not stretched over gaps.
    val timedWords = com.metrolist.shared.ui.player.versaWordTimes(e, end)
    val words = timedWords.map { it.first to it.second }
    if (words.isEmpty()) return null
    val chunks = mutableListOf<Pair<String, Long>>()
    var text = ""
    var at = words.first().second
    // Units carry their own spaces; CJK / Thai characters count double because they are wide.
    fun width(s: String) = s.sumOf { if (it.isVersaNoSpaceScript()) 2 else 1 }
    for ((w, t) in words) {
        if (text.isNotEmpty() && width(text) + width(w) > 34) {
            chunks += text.trim() to at
            text = w
            at = t
        } else {
            if (text.isEmpty()) at = t
            text += w
        }
    }
    if (text.isNotBlank()) chunks += text.trim() to at
    val ci = chunks.indexOfLast { it.second <= pos }.coerceAtLeast(0)
    val cEnd = chunks.getOrNull(ci + 1)?.second ?: end
    islandChunkWords = timedWords.filter { it.second >= chunks[ci].second && it.second < cEnd }
    return Triple(chunks[ci].first, chunks[ci].second, cEnd)
}

private fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/** Front camera punch-hole position, in pixels. */
class CameraHole(
    val centerXPx: Float,
    val topPx: Float,
    val sizePx: Float,
    val screenWidthPx: Float,
    val density: Float,
)

@Composable
private fun LyricIsland(
    mode: IslandMode,
    camera: CameraHole,
    onModeChange: (IslandMode) -> Unit,
    onOpenApp: () -> Unit,
) {
    val state by produceState(snapshot()) {
        while (true) {
            value = snapshot()
            delay(60)
        }
    }
    // Smooth clock between the 60ms snapshots, read only while drawing.
    // Same clock as the player's lyrics (live position + auto / user offset) and, for lines
    // without word timings, the same singing-paced fill.
    val baseClock = com.metrolist.shared.ui.player.rememberSmoothClock(state.positionMs, state.isPlaying) { FloatingLyricsBridge.lyricClock() }
    val paced = state.entry?.takeIf { it.first.words.isNullOrEmpty() }
    val islandClock = if (paced != null) com.metrolist.shared.ui.player.rememberVocalPacedClock(paced.first, paced.second, baseClock) else baseClock
    val springy = spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.62f, stiffness = 380f)
    // The window is 92% of the screen wide (4% margin each side); the island moves inside it.
    val screenWidth = (camera.screenWidthPx / camera.density).dp
    val frameWidth = screenWidth * 0.92f
    val frameLeft = screenWidth * 0.04f
    val cameraX = (camera.centerXPx / camera.density).dp - frameLeft
    val cameraSize = (camera.sizePx / camera.density).dp
    // Compact pill: [cover][camera gap][lyric…] — the camera sits between cover and lyric,
    // and the lyric runs to the right of the punch-hole up to the frame edge.
    val compactCoverArea = 7.dp + 24.dp
    val compactGap = cameraSize + 14.dp
    val compactWidth = frameWidth * 0.84f
    val compactLeft = (frameWidth - compactWidth) / 2
    val lyricStart = (cameraX - compactLeft + cameraSize / 2 + 10.dp).coerceAtLeast(compactCoverArea + 8.dp)
    // Left half sits between the cover and the camera, the rest to the right of the camera.
    val leftStart = compactCoverArea + 6.dp
    val leftWidth = (cameraX - compactLeft - cameraSize / 2 - 8.dp - leftStart).coerceAtLeast(0.dp)
    val rightWidth = (compactWidth - lyricStart - 22.dp) // clear of the rounded end.coerceAtLeast(1.dp)
    val pillHeight = 36.dp
    val width by animateDpAsState(
        when (mode) {
            IslandMode.COMPACT -> compactWidth
            IslandMode.FULL -> frameWidth
            IslandMode.HIDDEN -> pillHeight
        },
        springy,
        label = "islandWidth",
    )
    val left by animateDpAsState(
        when (mode) {
            IslandMode.COMPACT -> compactLeft
            IslandMode.FULL -> 0.dp
            IslandMode.HIDDEN -> (cameraX - pillHeight / 2).coerceAtLeast(0.dp)
        },
        springy,
        label = "islandLeft",
    )
    val height by animateDpAsState(
        when (mode) {
            IslandMode.COMPACT -> pillHeight
            IslandMode.FULL -> 226.dp
            IslandMode.HIDDEN -> pillHeight
        },
        springy,
        label = "islandHeight",
    )
    val radius by animateDpAsState(
        when (mode) {
            IslandMode.COMPACT -> pillHeight / 2
            IslandMode.FULL -> 32.dp
            IslandMode.HIDDEN -> pillHeight / 2
        },
        label = "islandRadius",
    )
    val fullAlpha by animateFloatAsState(if (mode == IslandMode.FULL) 1f else 0f, tween(250, delayMillis = 100), label = "fullAlpha")
    val compactAlpha by animateFloatAsState(if (mode == IslandMode.COMPACT) 1f else 0f, tween(200), label = "compactAlpha")

    // Live drag feedback: the pill follows the finger and shrinks a little.
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val pull = maxOf(-dragY, abs(dragX))

    Box(Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).width(frameWidth).padding(vertical = 2.dp)) {
    Box(
        Modifier
            .offset(x = left)
            .graphicsLayer {
                translationX = dragX * 0.4f
                val scale = (1f - pull / 600f).coerceIn(0.7f, 1f)
                scaleX = scale
                scaleY = scale
            }.size(width, height)
            .clip(RoundedCornerShape(radius))
            .background(Color.Black)
            .pointerInput(mode) {
                detectTapGestures {
                    when (mode) {
                        IslandMode.HIDDEN -> onModeChange(IslandMode.COMPACT)
                        IslandMode.COMPACT -> onModeChange(IslandMode.FULL)
                        IslandMode.FULL -> onOpenApp()
                    }
                }
            }.pointerInput(mode) {
                if (mode == IslandMode.HIDDEN) return@pointerInput
                detectDragGestures(
                    onDragEnd = {
                        // Up towards the camera, or out to either side, tucks it into the dot.
                        if (dragY < -90f || abs(dragX) > 120f) onModeChange(IslandMode.HIDDEN)
                        dragX = 0f
                        dragY = 0f
                    },
                    onDragCancel = {
                        dragX = 0f
                        dragY = 0f
                    },
                ) { change, amount ->
                    change.consume()
                    dragX += amount.x
                    dragY = (dragY + amount.y).coerceAtMost(0f)
                }
            },
    ) {
        // Cover: moves between the pill and the expanded header.
        val coverSize by animateDpAsState(if (mode == IslandMode.FULL) 38.dp else 24.dp, springy, label = "coverSize")
        val coverX by animateDpAsState(if (mode == IslandMode.FULL) 18.dp else 7.dp, springy, label = "coverX")
        val coverY by animateDpAsState(if (mode == IslandMode.FULL) 16.dp else 6.dp, springy, label = "coverY")
        if (mode != IslandMode.HIDDEN) {
            Box(
                Modifier
                    .offset(coverX, coverY)
                    .size(coverSize)
                    .clip(RoundedCornerShape(if (mode == IslandMode.FULL) 10.dp else 16.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF7F77DD), Color(0xFFD4537E), Color(0xFFEF9F27)))),
            ) {
                AsyncImage(url = state.artwork, modifier = Modifier.fillMaxSize())
            }
        }

        // Compact: the sung chunk split around the punch-hole — "kota ini tak" (camera) "sama tanpamu".
        if (compactAlpha > 0f) {
            if (state.interlude) {
                com.metrolist.shared.ui.player.VersaInterludeDots(Ink, 6.dp, Modifier.alpha(compactAlpha).align(Alignment.CenterStart).padding(start = lyricStart))
            } else
            com.metrolist.shared.ui.player.VersaLyricSwap(
                target = state.chunk?.first ?: state.line ?: state.next ?: state.title,
                modifier = Modifier.alpha(compactAlpha).align(Alignment.CenterStart).fillMaxWidth(),
            ) { text ->
                // Spaced scripts split by word; Japanese / Chinese / Korean / Thai by character.
                val spaced = text.contains(' ')
                val words = if (spaced) text.split(' ').filter { it.isNotBlank() } else text.map { it.toString() }
                val joiner = if (spaced) " " else ""
                // Versa: split by real text width, so a word never hides behind the clipped left
                // side ("oh asmara" used to show as "oh"). The text shrinks a little if it still
                // does not fit, instead of dropping words.
                val measurer = androidx.compose.ui.text.rememberTextMeasurer()
                val density = androidx.compose.ui.platform.LocalDensity.current
                val leftPx = with(density) { leftWidth.toPx() }
                val rightPx = with(density) { rightWidth.toPx() }
                fun widthOf(s: String, size: Float): Float =
                    if (s.isEmpty()) 0f else measurer.measure(s, androidx.compose.ui.text.TextStyle(fontSize = size.sp, fontWeight = FontWeight.SemiBold), softWrap = false, maxLines = 1).size.width.toFloat()
                var fontSize = 12f
                var cut = 0
                while (true) {
                    cut = 0
                    if (words.size > 1 && leftWidth > 24.dp) {
                        // as many words on the left as fit, but keep the halves balanced
                        while (cut < words.size - 1) {
                            val l = widthOf(words.take(cut + 1).joinToString(joiner), fontSize)
                            val r = widthOf(words.drop(cut + 1).joinToString(joiner), fontSize)
                            if (l > leftPx || l > r + rightPx * 0.25f) break
                            cut++
                        }
                    }
                    val l = widthOf(words.take(cut).joinToString(joiner), fontSize)
                    val r = widthOf(words.drop(cut).joinToString(joiner), fontSize)
                    if ((l <= leftPx && r <= rightPx) || fontSize <= 9f) break
                    fontSize -= 0.5f
                }
                val left = words.take(cut).joinToString(joiner)
                val right = words.drop(cut).joinToString(joiner)
                // Same size everywhere; the sung part fills in from left to right.
                val chunk = state.chunk?.takeIf { it.first == text }
                val chunkWords = islandChunkWords
                // Per word: finished words count fully, the sung word by how far into it the singer is.
                val pOf = {
                    if (chunk == null || chunkWords.isEmpty()) {
                        1f
                    } else {
                        val t = islandClock()
                        val total = chunkWords.sumOf { it.first.length + 1 }.coerceAtLeast(1)
                        val done = chunkWords.sumOf { (w, s, e2) -> (w.length + 1) * ((t - s).toFloat() / (e2 - s).coerceAtLeast(1L)).coerceIn(0f, 1f).toDouble() }
                        (done / total).toFloat()
                    }
                }
                val leftFrac = if (left.isEmpty()) 0f else (left.length + 1f) / (text.length + 1f)
                val leftP = { if (leftFrac <= 0f) 1f else (pOf() / leftFrac).coerceIn(0f, 1f) }
                val rightP = { if (leftFrac >= 1f) 1f else ((pOf() - leftFrac) / (1f - leftFrac)).coerceIn(0f, 1f) }
                val style = androidx.compose.ui.text.TextStyle(fontSize = fontSize.sp, fontWeight = FontWeight.SemiBold)
                Box(Modifier.fillMaxWidth()) {
                    if (left.isNotEmpty()) {
                        Box(Modifier.padding(start = leftStart).width(leftWidth), contentAlignment = Alignment.CenterEnd) {
                            com.metrolist.shared.ui.player.VersaFillText(left, style, sung = Ink, rest = Ink.copy(alpha = 0.4f), progress = leftP)
                        }
                    }
                    Box(Modifier.padding(start = lyricStart).width(rightWidth), contentAlignment = Alignment.CenterStart) {
                        com.metrolist.shared.ui.player.VersaFillText(right, style, sung = Ink, rest = Ink.copy(alpha = 0.4f), progress = rightP, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Full: header, two lyric lines, seek bar and controls.
        if (fullAlpha > 0f) {
            Column(Modifier.alpha(fullAlpha).fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(48.dp))
                    Column(Modifier.weight(1f)) {
                        Text(state.title, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(state.artist, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    EqualizerBars(state.isPlaying)
                }
                // Current + next line roll up together; the next line becomes the current one.
                com.metrolist.shared.ui.player.VersaLyricSwap(
                    target = (if (state.interlude) "• • •" else state.line ?: state.next ?: state.title) to (if (state.line != null) state.next.orEmpty() else ""),
                    modifier = Modifier.padding(top = 14.dp),
                ) { (now, next) ->
                    Column {
                        Text(
                            now,
                            color = Ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            next,
                            color = Muted,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                SeekBar(state)
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    com.metrolist.shared.ui.player.VersaPressable(
                        onClick = { FloatingLyricsBridge.controls?.toggleLike() },
                        modifier = Modifier.size(36.dp),
                    ) {
                        com.metrolist.shared.ui.player.VersaHeart(state.isLiked, 18.sp, Ink, HeartPink)
                    }
                    IslandButton(com.metrolist.shared.ui.icons.MetrolistIcons.Rounded.SkipPrevious, Ink) {
                        // Restart the song if it is past 3 s, otherwise go to the previous one.
                        if (state.positionMs > 3000) FloatingLyricsBridge.controls?.seekTo(0) else FloatingLyricsBridge.controls?.previous()
                    }
                    com.metrolist.shared.ui.player.VersaPressable(
                        onClick = { FloatingLyricsBridge.controls?.togglePlayPause() },
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Ink),
                        pressedScale = 0.86f,
                    ) {
                        com.metrolist.shared.ui.player.VersaPlayPauseGlyph(state.isPlaying, Color(0xFF0F0F14), 15.sp)
                    }
                    IslandButton(com.metrolist.shared.ui.icons.MetrolistIcons.Filled.SkipNext, Ink) { FloatingLyricsBridge.controls?.next() }
                    IslandButton(com.metrolist.shared.ui.icons.MetrolistIcons.Filled.Lyrics, Ink, onClick = onOpenApp)
                }
            }
        }
    }
    }
}

@Composable
private fun IslandButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit,
) {
    com.metrolist.shared.ui.player.VersaPressable(onClick = onClick, modifier = Modifier.size(36.dp)) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
    }
}

/** Three mint bars bouncing while music plays. */
@Composable
private fun EqualizerBars(playing: Boolean) {
    val transition = rememberInfiniteTransition(label = "eq")
    Row(Modifier.height(14.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        repeat(3) { i ->
            val h by transition.animateFloat(
                initialValue = 4f,
                targetValue = 14f,
                animationSpec = infiniteRepeatable(tween(500, delayMillis = i * 200), RepeatMode.Reverse),
                label = "eqBar$i",
            )
            Box(
                Modifier
                    .width(2.5.dp)
                    .height((if (playing) h else 4f).dp)
                    .background(Mint),
            )
        }
    }
}

/** Track with a knob; tap or drag to seek. The knob grows while dragging. */
@Composable
private fun SeekBar(state: IslandSnapshot) {
    var dragFraction by remember { mutableFloatStateOf(-1f) }
    val duration = state.durationMs.coerceAtLeast(1)
    val fraction = if (dragFraction >= 0f) dragFraction else (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val knob by animateFloatAsState(if (dragFraction >= 0f) 1.35f else 1f, label = "knob")
    Column(Modifier.padding(top = 12.dp)) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(16.dp)
                .pointerInput(duration) {
                    detectTapGestures { offset ->
                        FloatingLyricsBridge.controls?.seekTo(((offset.x / size.width).coerceIn(0f, 1f) * duration).toLong())
                    }
                }.pointerInput(duration) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragFraction = (it.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = {
                            FloatingLyricsBridge.controls?.seekTo((dragFraction * duration).toLong())
                            dragFraction = -1f
                        },
                        onDragCancel = { dragFraction = -1f },
                    ) { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Track))
            Box(Modifier.width(maxWidth * fraction).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Ink))
            Box(
                Modifier
                    .offset(x = maxWidth * fraction - 6.dp)
                    .size(12.dp)
                    .graphicsLayer {
                        scaleX = knob
                        scaleY = knob
                    }.clip(CircleShape)
                    .background(Ink),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text(formatTime(if (dragFraction >= 0f) (dragFraction * duration).toLong() else state.positionMs), color = Muted, fontSize = 10.5.sp)
            Spacer(Modifier.weight(1f))
            Text(formatTime(state.durationMs), color = Muted, fontSize = 10.5.sp)
        }
    }
}
