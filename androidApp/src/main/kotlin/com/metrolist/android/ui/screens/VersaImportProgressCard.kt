package com.metrolist.android.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.playlistimport.AndroidPlaylistImportService
import com.metrolist.android.playlistimport.AndroidPlaylistImportTransfer
import com.metrolist.android.playlistimport.VersaImportProgress
import com.metrolist.shared.playlistimport.PlaylistImportStatusManager
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.vt
import kotlinx.coroutines.delay

private val ICream = Color(0xFFF4F3EE)
private val IGlass = Color(0xFF1C1A26)

/**
 * The only import progress UI: a glass card above the mini player. On the import screen it is a
 * full card; elsewhere, or while you scroll, it folds into a small pill with a progress ring.
 * Both have an ✕ that cancels the import. Tap the pill to open it up.
 */
@Composable
fun VersaImportProgressCard(
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val state by VersaImportProgress.state.collectAsState()
    val lastScroll by VersaImportProgress.lastScrollAt.collectAsState()
    var scrolling by remember { mutableStateOf(false) }
    var peek by remember { mutableStateOf(false) }
    LaunchedEffect(lastScroll) {
        if (lastScroll == 0L) return@LaunchedEffect
        scrolling = true
        peek = false
        delay(1_200)
        scrolling = false
    }
    val context = LocalContext.current
    fun cancel() {
        val s = state ?: return
        PlaylistImportStatusManager.activeImport.value?.let { PlaylistImportStatusManager.cancel(it.id) }
        runCatching {
            context.startService(
                Intent(context, AndroidPlaylistImportService::class.java)
                    .setAction(AndroidPlaylistImportTransfer.ACTION_CANCEL)
                    .putExtra(AndroidPlaylistImportTransfer.EXTRA_REQUEST_ID, s.requestId),
            )
        }
        VersaImportProgress.state.value = null
    }

    AnimatedVisibility(
        visible = state != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        val s = state ?: return@AnimatedVisibility
        val target = s.total?.takeIf { it > 0 }?.let { (s.current.toFloat() / it).coerceIn(0f, 1f) } ?: 0.04f
        val fraction by animateFloatAsState(target, tween(500), label = "importProgress")
        val big = (expanded || peek) && !scrolling
        AnimatedContent(
            targetState = big,
            transitionSpec = { (fadeIn(tween(220)) togetherWith fadeOut(tween(160))).using(SizeTransform(clip = false)) },
            label = "importCardSize",
            contentAlignment = Alignment.BottomEnd,
        ) { isBig ->
            if (isBig) {
                Column(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .shadow(24.dp, RoundedCornerShape(26.dp), ambientColor = Color(0xFF7B2FF7), spotColor = Color(0xFF7B2FF7))
                        .clip(RoundedCornerShape(26.dp))
                        .background(IGlass.copy(alpha = 0.96f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                        .clickable(enabled = !expanded) { peek = false }
                        .padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.status, color = ICream, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(s.title, color = ICream.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        s.total?.let { Text("${s.current} / $it", color = ICream.copy(alpha = 0.55f), fontSize = 12.sp) }
                        Spacer(Modifier.width(10.dp))
                        CancelButton(::cancel)
                    }
                    Box(
                        Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.12f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF7B2FF7), Color(0xFF00C2FF)))),
                        )
                    }
                }
            } else {
                // Small pill: progress ring + percentage + cancel. Tap to see details.
                Row(
                    Modifier
                        .padding(end = 16.dp)
                        .shadow(18.dp, RoundedCornerShape(50), ambientColor = Color(0xFF7B2FF7), spotColor = Color(0xFF7B2FF7))
                        .clip(RoundedCornerShape(50))
                        .background(IGlass.copy(alpha = 0.96f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                        .clickable { peek = true }
                        .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Canvas(Modifier.size(26.dp)) {
                        val w = 3.dp.toPx()
                        drawCircle(Color.White.copy(alpha = 0.15f), style = Stroke(w))
                        drawArc(
                            Brush.sweepGradient(listOf(Color(0xFF7B2FF7), Color(0xFF00C2FF), Color(0xFF7B2FF7)), Offset(size.width / 2, size.height / 2)),
                            startAngle = -90f,
                            sweepAngle = 360f * fraction,
                            useCenter = false,
                            style = Stroke(w, cap = StrokeCap.Round),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        vt("Importing", "Mengimpor") + " · ${(fraction * 100).toInt()}%",
                        color = ICream,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(6.dp))
                    CancelButton(::cancel, small = true)
                }
            }
        }
    }
}

@Composable
private fun CancelButton(
    onClick: () -> Unit,
    small: Boolean = false,
) {
    Box(
        Modifier
            .size(if (small) 28.dp else 32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.1f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(MetrolistIcons.Filled.Close, contentDescription = vt("Cancel import", "Batalkan impor"), tint = ICream, modifier = Modifier.size(if (small) 15.dp else 17.dp))
    }
}
