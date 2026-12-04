package com.metrolist.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.HistoryEntryUi
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.player.VersaPressable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Versa history (design/other-screens.html #4): cyan glow, com.metrolist.shared.ui.vt("History.", "Riwayat."), minutes listened today,
 * filter chips, then a per-day timeline with a dashed rail; the newest play gets a glowing dot.
 */

private val HCream = Color(0xFFF4F3EE)
private val HLilac = Color(0xFFC9B8FF)
private val HBg = Color(0xFF08080A)

@Composable
fun VersaHistoryContent(
    entries: List<HistoryEntryUi>,
    hasMore: Boolean,
    bottomInset: Dp,
    onBack: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    onPlay: (HistoryEntryUi) -> Unit,
    onMenu: (HistoryEntryUi) -> Unit,
    onLoadMore: () -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    var searching by rememberSaveable { androidx.compose.runtime.mutableStateOf(query.isNotEmpty()) }
    val today = remember { LocalDate.now(zone) }
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 semua, 1 hari ini, 2 minggu ini
    val dated = remember(entries) { entries.map { it to Instant.ofEpochMilli(it.playedAt).atZone(zone).toLocalDate() } }
    val shown =
        dated.filter { (_, d) ->
            when (filter) {
                1 -> d == today
                2 -> !d.isBefore(today.minusDays(6))
                else -> true
            }
        }
    val todayEntries = dated.filter { it.second == today }.map { it.first }
    val todayMs = todayEntries.sumOf { it.playTimeMs ?: 0L }
    val todayText =
        when {
            todayMs >= 60_000L -> {
                val m = todayMs / 60_000L
                if (m >= 60) "${m / 60} jam ${m % 60} mnt" else "$m mnt"
            }
            todayEntries.isNotEmpty() -> "${todayEntries.size} ${com.metrolist.shared.ui.vt("songs", "lagu")}"
            else -> null
        }
    val groups = shown.groupBy { it.second }.toList()
    val newestId = entries.maxByOrNull { it.playedAt }?.id
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dayFmt = remember { DateTimeFormatter.ofPattern("EEEE, d MMM", Locale("id")) }

    Box(Modifier.fillMaxSize().background(HBg)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(Brush.radialGradient(listOf(Color(0x4D00C2FF), Color.Transparent), center = Offset(1100f, 0f), radius = 900f)),
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomInset + 24.dp)) {
            item(key = "top") {
                Column(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        VersaGlassCircle(MetrolistIcons.AutoMirrored.Filled.ArrowBack, com.metrolist.shared.ui.vt("Back", "Kembali"), onBack)
                        Spacer(Modifier.weight(1f))
                        VersaGlassCircle(MetrolistIcons.Filled.Search, com.metrolist.shared.ui.vt("Search", "Cari"), onClick = { searching = true })
                    }
                    if (searching) {
                        VersaSearchPill(query, onQueryChange, com.metrolist.shared.ui.vt("Search history", "Cari di riwayat"), onClose = { searching = false }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    }
                    Text(
                        com.metrolist.shared.ui.vt("History.", "Riwayat."),
                        color = HCream,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1).sp,
                        modifier = Modifier.padding(start = 22.dp, top = 8.dp),
                    )
                    Text(
                        buildAnnotatedString {
                            if (todayText != null) {
                                append(com.metrolist.shared.ui.vt("Today you listened for ", "Hari ini kamu mendengar "))
                                withStyle(SpanStyle(color = HLilac, fontWeight = FontWeight.Bold)) { append(todayText) }
                            } else {
                                append(com.metrolist.shared.ui.vt("No songs played today", "Belum ada lagu hari ini"))
                            }
                        },
                        color = HCream.copy(alpha = 0.55f),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(start = 22.dp, top = 4.dp),
                    )
                    Row(Modifier.padding(start = 22.dp, top = 14.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(com.metrolist.shared.ui.vt("All", "Semua"), com.metrolist.shared.ui.vt("Today", "Hari ini"), com.metrolist.shared.ui.vt("This week", "Minggu ini")).forEachIndexed { i, label ->
                            val on = filter == i
                            VersaPressable(
                                onClick = { filter = i },
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) HCream else Color.White.copy(alpha = 0.08f)),
                            ) {
                                Text(
                                    label,
                                    color = if (on) HBg else HCream,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
            groups.forEach { (day, list) ->
                item(key = "day_$day") {
                    val label =
                        when (day) {
                            today -> com.metrolist.shared.ui.vt("TODAY", "HARI INI")
                            today.minusDays(1) -> com.metrolist.shared.ui.vt("YESTERDAY", "KEMARIN")
                            else -> day.format(dayFmt).uppercase()
                        }
                    Text(
                        label,
                        color = HCream.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(start = 22.dp, top = 18.dp, bottom = 8.dp),
                    )
                }
                items(list, key = { it.first.id }) { (entry, _) ->
                    val newest = entry.id == newestId
                    val time = if (newest && day == today) "sekarang" else Instant.ofEpochMilli(entry.playedAt).atZone(zone).format(timeFmt)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .combinedClickable(onClick = { onPlay(entry) }, onLongClick = { onMenu(entry) })
                            .padding(start = 26.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Timeline rail with a dot per play.
                        Box(Modifier.width(18.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0xFF333333)))
                            Box(
                                Modifier
                                    .size(9.dp)
                                    .then(if (newest) Modifier.shadow(8.dp, CircleShape, ambientColor = HLilac, spotColor = HLilac) else Modifier)
                                    .clip(CircleShape)
                                    .background(if (newest) HLilac else Color(0xFF333333)),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        AsyncImage(url = entry.thumbnailUrl, modifier = Modifier.size(46.dp), shape = RoundedCornerShape(12.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, color = HCream, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${entry.artists} · $time",
                                color = HCream.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        VersaPressable(onClick = { onMenu(entry) }, modifier = Modifier.size(40.dp)) {
                            Icon(MetrolistIcons.Filled.MoreHoriz, contentDescription = "Menu", tint = HCream.copy(alpha = 0.6f))
                        }
                    }
                }
            }
            if (hasMore) {
                item(key = "more") { LaunchedEffect(entries.size) { onLoadMore() } }
            }
        }
    }
}
