package com.metrolist.android.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.Song
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.vt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

/*
 * Versa Pulse: a monthly recap told as swipeable story cards — how long you listened, your
 * song of the month, your artist, your top five. In the first week of a month it covers the
 * month before; later it shows the month so far.
 */

private val PCream = Color(0xFFF4F3EE)

data class VersaPulseData(
    val monthName: String,
    val minutes: Long,
    val songCount: Int,
    val topSongs: List<Song>,
    val topArtist: String?,
    val topArtistImage: String?,
)

/**
 * The month the Pulse covers, or null when it is not Pulse time. It opens 3 days before a month
 * ends and stays until the 3rd of the next one: February's Pulse runs 25 Feb â 3 Mar.
 */
fun versaPulseMonth(today: LocalDate = LocalDate.now()): LocalDate? {
    val lastDay = today.lengthOfMonth()
    return when {
        today.dayOfMonth >= lastDay - 3 -> today.withDayOfMonth(1)
        today.dayOfMonth <= 3 -> today.minusMonths(1).withDayOfMonth(1)
        else -> null
    }
}

suspend fun loadVersaPulse(database: MusicDatabase): VersaPulseData {
    val month = versaPulseMonth() ?: LocalDate.now().withDayOfMonth(1)
    val from = month.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val endDay = month.plusMonths(1)
    val to = minOf(endDay.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), System.currentTimeMillis())
    val dao = database.dao()
    val minutes = dao.versaPlayTimeBetween(from, to) / 60_000L
    val count = dao.versaSongCountBetween(from, to)
    val top = dao.mostPlayedSongs(from, 30, 0, to).first()
    val artist =
        top
            .flatMap { s -> s.artists.map { it } }
            .groupBy { it.id }
            .maxByOrNull { it.value.size }
            ?.value
            ?.first()
    val lang = if (vt("en", "id") == "id") Locale("id") else Locale.ENGLISH
    return VersaPulseData(
        monthName = month.month.getDisplayName(TextStyle.FULL, lang),
        minutes = minutes,
        songCount = count,
        topSongs = top.take(5),
        topArtist = artist?.name,
        topArtistImage = artist?.thumbnailUrl,
    )
}

/** Entry card for Profile / Home: "Your October Pulse". */
@Composable
fun VersaPulseCard(
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
) {
    val month = remember { (versaPulseMonth() ?: LocalDate.now()).month.getDisplayName(TextStyle.FULL, if (vt("en", "id") == "id") Locale("id") else Locale.ENGLISH) }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF7B2FF7), Color(0xFFFF3D7F), Color(0xFFFFB347))))
            .clickable(onClick = onOpen)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("VERSA PULSE", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text(vt("Your $month, replayed.", "$month-mu, diputar ulang."), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Icon(MetrolistIcons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFF08080A))
        }
    }
}

@Composable
fun VersaPulseDialog(onDismiss: () -> Unit) {
    val database = koinInject<MusicDatabase>()
    var data by remember { mutableStateOf<VersaPulseData?>(null) }
    LaunchedEffect(Unit) { data = runCatching { loadVersaPulse(database) }.getOrNull() ?: VersaPulseData("", 0, 0, emptyList(), null, null) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xFF08080A))) {
            val d = data
            if (d == null) {
                Text(vt("Loading…", "Memuat…"), color = PCream.copy(alpha = 0.6f), modifier = Modifier.align(Alignment.Center))
            } else {
                PulseStories(d, onDismiss)
            }
        }
    }
}

@Composable
private fun PulseStories(
    d: VersaPulseData,
    onDismiss: () -> Unit,
) {
    val pages = 5
    val pager = rememberPagerState { pages }
    val scope = rememberCoroutineScope()
    val gradients =
        listOf(
            listOf(Color(0xFF7B2FF7), Color(0xFF08080A)),
            listOf(Color(0xFF00C2FF), Color(0xFF08080A)),
            listOf(Color(0xFFFF3D7F), Color(0xFF08080A)),
            listOf(Color(0xFFFFB347), Color(0xFF08080A)),
            listOf(Color(0xFF11998E), Color(0xFF08080A)),
        )
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
            val shown by animateFloatAsState(if (pager.currentPage == page) 1f else 0f, tween(700), label = "pulseIn")
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(gradients[page]))
                    .clickable { scope.launch { if (page < pages - 1) pager.animateScrollToPage(page + 1) else onDismiss() } }
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 28.dp, vertical = 70.dp),
            ) {
                Column(
                    Modifier.align(Alignment.CenterStart).graphicsLayer {
                        alpha = shown
                        translationY = (1f - shown) * 40.dp.toPx()
                    },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (page) {
                        0 -> {
                            Text("VERSA PULSE", color = PCream.copy(alpha = 0.7f), fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text(vt("Your ${d.monthName}.", "${d.monthName}-mu."), color = PCream, fontSize = 52.sp, lineHeight = 54.sp, fontWeight = FontWeight.ExtraBold)
                            Text(vt("Tap to see how it sounded.", "Ketuk untuk lihat bunyinya."), color = PCream.copy(alpha = 0.6f), fontSize = 16.sp)
                        }
                        1 -> {
                            Text(vt("You listened for", "Kamu mendengarkan"), color = PCream.copy(alpha = 0.7f), fontSize = 18.sp)
                            Text("${d.minutes}", color = PCream, fontSize = 88.sp, lineHeight = 90.sp, fontWeight = FontWeight.ExtraBold)
                            Text(vt("minutes · ${d.songCount} different songs", "menit · ${d.songCount} lagu berbeda"), color = PCream.copy(alpha = 0.7f), fontSize = 18.sp)
                        }
                        2 -> {
                            val s = d.topSongs.firstOrNull()
                            Text(vt("Song of the month", "Lagu bulan ini"), color = PCream.copy(alpha = 0.7f), fontSize = 18.sp)
                            if (s != null) {
                                AsyncImage(url = s.song.thumbnailUrl, modifier = Modifier.size(220.dp).shadow(40.dp, RoundedCornerShape(28.dp)), shape = RoundedCornerShape(28.dp))
                                Text(s.song.title, color = PCream, fontSize = 32.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(s.artists.joinToString { it.name }, color = PCream.copy(alpha = 0.7f), fontSize = 16.sp)
                            } else {
                                Text(vt("Not enough plays yet.", "Belum cukup diputar."), color = PCream, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        3 -> {
                            Text(vt("Your artist", "Artismu"), color = PCream.copy(alpha = 0.7f), fontSize = 18.sp)
                            if (d.topArtist != null) {
                                d.topArtistImage?.let { AsyncImage(url = it, modifier = Modifier.size(200.dp), shape = CircleShape) }
                                Text(d.topArtist + ".", color = PCream, fontSize = 44.sp, lineHeight = 46.sp, fontWeight = FontWeight.ExtraBold)
                            } else {
                                Text(vt("Still discovering.", "Masih menjelajah."), color = PCream, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        else -> {
                            Text(vt("Top 5", "5 teratas"), color = PCream.copy(alpha = 0.7f), fontSize = 18.sp)
                            d.topSongs.forEachIndexed { i, s ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${i + 1}", color = PCream.copy(alpha = 0.5f), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(32.dp))
                                    AsyncImage(url = s.song.thumbnailUrl, modifier = Modifier.size(52.dp), shape = RoundedCornerShape(12.dp))
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(s.song.title, color = PCream, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(s.artists.joinToString { it.name }, color = PCream.copy(alpha = 0.6f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(vt("See you next month.", "Sampai bulan depan."), color = PCream.copy(alpha = 0.6f), fontSize = 15.sp, textAlign = TextAlign.Start)
                        }
                    }
                }
            }
        }
        // Story progress bars + close.
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(pages) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i <= pager.currentPage) PCream else PCream.copy(alpha = 0.25f)),
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                Icon(MetrolistIcons.Filled.Close, contentDescription = vt("Close", "Tutup"), tint = PCream, modifier = Modifier.size(18.dp))
            }
        }
    }
}
