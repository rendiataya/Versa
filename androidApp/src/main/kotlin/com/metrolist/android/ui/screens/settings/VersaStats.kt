package com.metrolist.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.ui.screens.VersaGlassCircle
import com.metrolist.android.viewmodels.StatsUiState
import com.metrolist.shared.db.HistoryStatGroup
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.screens.StatisticsDetail
import com.metrolist.shared.ui.screens.StatisticsPeriod
import com.metrolist.shared.ui.vt
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/*
 * Versa statistics: one long glass page — your time, activity by day and on a calendar, when you
 * listen (hour and weekday), listening habits with a listening type, then top tracks, artists and
 * albums. Everything is computed from the play history the app already keeps.
 */

private val SCream = Color(0xFFF4F3EE)
private val SLilac = Color(0xFFC9B8FF)
private val SBg = Color(0xFF08080A)

private data class Habit(
    val icon: ImageVector,
    val colors: List<Color>,
    val title: String,
    val detail: String,
    val value: String,
)

private fun formatDuration(ms: Long): String {
    val m = ms / 60_000
    return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
}

@Composable
fun VersaStatsContent(
    state: StatsUiState,
    bottomInset: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onPeriod: (StatisticsPeriod) -> Unit,
    onPlaySong: (Int) -> Unit,
    onSongMenu: (Int) -> Unit,
    onSeeAll: (StatisticsDetail) -> Unit,
) {
    val locale = if (vt("en", "id") == "id") Locale("id") else Locale.ENGLISH
    val daily = remember(state.dailyStats) { state.dailyStats.mapNotNull { (k, v) -> runCatching { LocalDate.parse(k) to v }.getOrNull() }.sortedBy { it.first } }
    val hourly = remember(state.hourlyStats) { IntArray(24) { state.hourlyStats[it] ?: 0 } }
    val activeDays = daily.count { it.second > 0 }
    val spanDays =
        when (state.period) {
            StatisticsPeriod.WEEK -> 7
            StatisticsPeriod.MONTH -> 30
            StatisticsPeriod.THREE_MONTHS -> 90
            StatisticsPeriod.SIX_MONTHS -> 182
            StatisticsPeriod.YEAR -> 365
            StatisticsPeriod.ALL -> daily.firstOrNull()?.let { (LocalDate.now().toEpochDay() - it.first.toEpochDay() + 1).toInt() } ?: 1
        }.coerceAtLeast(1)
    val busiest = daily.maxByOrNull { it.second }
    val peakHour = hourly.indices.maxByOrNull { hourly[it] }?.takeIf { hourly[it] > 0 }
    val hourTotal = hourly.sum().coerceAtLeast(1)
    val nightShare = ((20..23).sumOf { hourly[it] } + (0..3).sumOf { hourly[it] }) * 100 / hourTotal
    val morningShare = (5..11).sumOf { hourly[it] } * 100 / hourTotal
    val weekday = remember(daily) { DayOfWeek.entries.associateWith { d -> daily.filter { it.first.dayOfWeek == d }.sumOf { it.second } } }
    val streak =
        remember(daily) {
            var best = 0
            var cur = 0
            var prev: LocalDate? = null
            daily.filter { it.second > 0 }.forEach { (d, _) ->
                cur = if (prev != null && d == prev!!.plusDays(1)) cur + 1 else 1
                best = maxOf(best, cur)
                prev = d
            }
            best
        }
    val topSong = state.topSongs.firstOrNull()
    val weekendShare = (weekday[DayOfWeek.SATURDAY]!! + weekday[DayOfWeek.SUNDAY]!!) * 100 / weekday.values.sum().coerceAtLeast(1)
    val type =
        when {
            nightShare >= 45 && (topSong?.playCount ?: 0) >= 10 -> vt("The Late-Night Loyalist", "Setia Larut Malam") to vt("Few favourites, played deep into the night.", "Sedikit favorit, diputar sampai larut.")
            nightShare >= 45 -> vt("The Night Owl", "Burung Hantu") to vt("Your music comes alive after dark.", "Musikmu hidup setelah gelap.")
            morningShare >= 40 -> vt("The Early Riser", "Si Pagi Hari") to vt("You start the day with sound.", "Harimu dimulai dengan musik.")
            weekendShare >= 45 -> vt("The Weekend Spinner", "Pemutar Akhir Pekan") to vt("Saturdays and Sundays are for music.", "Sabtu dan Minggu milik musik.")
            else -> vt("The Everyday Listener", "Pendengar Setiap Hari") to vt("Music is part of every day.", "Musik ada di setiap harimu.")
        }
    val habits =
        listOfNotNull(
            Habit(MetrolistIcons.Filled.History, listOf(Color(0xFF3A7BD5), Color(0xFF7B2FF7)), vt("Night owl", "Burung hantu"), vt("Listening after 8 PM", "Dengar di atas jam 8 malam"), "$nightShare%"),
            Habit(MetrolistIcons.Filled.Repeat, listOf(Color(0xFFFF512F), Color(0xFFFFB347)), vt("Longest streak", "Streak terpanjang"), vt("Days in a row with music", "Hari berturut-turut dengan musik"), vt("$streak days", "$streak hari")),
            Habit(MetrolistIcons.Filled.Check, listOf(Color(0xFF11998E), Color(0xFF38EF7D)), vt("Active days", "Hari aktif"), vt("Days you played anything", "Hari kamu memutar lagu"), "$activeDays / $spanDays"),
            busiest?.let {
                Habit(MetrolistIcons.Filled.Shuffle, listOf(Color(0xFFFF3D7F), Color(0xFF7B2FF7)), vt("Busiest day", "Hari tersibuk"), it.first.dayOfMonth.toString() + " " + it.first.month.getDisplayName(TextStyle.SHORT, locale), vt("${it.second} plays", "${it.second} putaran"))
            },
            peakHour?.let { h -> Habit(MetrolistIcons.Filled.PlayArrow, listOf(Color(0xFF00C2FF), Color(0xFF7B2FF7)), vt("Peak hour", "Jam puncak"), vt("When you listen the most", "Waktu kamu paling sering dengar"), "%02d:00".format(h)) },
            topSong?.let { Habit(MetrolistIcons.Filled.Favorite, listOf(Color(0xFFFF3D7F), Color(0xFFC33764)), vt("On repeat", "Diulang-ulang"), it.title, "${it.playCount}×") },
            Habit(MetrolistIcons.Filled.LibraryMusic, listOf(Color(0xFFF7971E), Color(0xFFFF512F)), vt("Daily average", "Rata-rata harian"), vt("Plays per day", "Putaran per hari"), "%.1f".format(state.totalScrobbles.toFloat() / spanDays)),
            Habit(MetrolistIcons.Filled.Home, listOf(Color(0xFF3A7BD5), Color(0xFF00D2FF)), vt("Weekend share", "Porsi akhir pekan"), vt("Plays on Saturday and Sunday", "Putaran di Sabtu & Minggu"), "$weekendShare%"),
        )

    Box(
        Modifier
            .fillMaxSize()
            .background(SBg)
            .background(Brush.radialGradient(listOf(Color(0x8C7B2FF7), Color.Transparent), center = Offset(200f, 100f), radius = 1100f)),
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomInset + 32.dp)) {
            item {
                Column(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        VersaGlassCircle(MetrolistIcons.AutoMirrored.Filled.ArrowBack, vt("Back", "Kembali"), onBack)
                        Text(
                            vt("STATISTICS", "STATISTIK"),
                            color = SCream.copy(alpha = 0.55f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        VersaGlassCircle(MetrolistIcons.Filled.Share, vt("Share", "Bagikan"), onShare)
                    }
                    Text(vt("Your", "Musik"), color = SCream, fontSize = 40.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp, modifier = Modifier.padding(top = 14.dp))
                    Text(vt("sound.", "kamu."), color = SLilac, fontSize = 40.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, letterSpacing = (-1.5).sp)
                    LazyRow(Modifier.padding(top = 16.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val periods =
                            listOf(
                                StatisticsPeriod.WEEK to vt("Week", "Minggu"),
                                StatisticsPeriod.MONTH to vt("Month", "Bulan"),
                                StatisticsPeriod.THREE_MONTHS to vt("3 months", "3 bulan"),
                                StatisticsPeriod.YEAR to vt("Year", "Tahun"),
                                StatisticsPeriod.ALL to vt("All time", "Semua"),
                            )
                        itemsIndexed(periods) { _, (p, label) ->
                            val on = state.period == p
                            Text(
                                label,
                                color = if (on) SBg else SCream,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier =
                                    Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (on) SCream else Color.White.copy(alpha = 0.08f))
                                        .clickable { onPeriod(p) }
                                        .padding(horizontal = 16.dp, vertical = 9.dp),
                            )
                        }
                    }
                    // Hero: listening time.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.linearGradient(listOf(Color(0x737B2FF7), Color(0x26FF3D7F))))
                            .background(Color(0x66141220))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
                            .padding(18.dp),
                    ) {
                        Cap(vt("Listening time", "Waktu dengar"))
                        Text(
                            if (state.isLoading && !state.hasLoaded) "…" else formatDuration(state.totalTimeMs),
                            color = SCream,
                            fontSize = 56.sp,
                            lineHeight = 58.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-2).sp,
                        )
                        Text(
                            "≈ " + formatDuration(state.totalTimeMs / spanDays) + vt(" a day", " per hari"),
                            color = SCream.copy(alpha = 0.65f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val tiles =
                        listOf(
                            "%,d".format(state.totalScrobbles) to vt("plays", "putaran"),
                            "${state.artistCount}" to vt("artists", "artis"),
                            "${state.albumCount}" to vt("albums", "album"),
                            "$activeDays" to vt("active days", "hari aktif"),
                            "$streak" to vt("day streak", "streak hari"),
                            (peakHour?.let { "%02d".format(it) } ?: "–") to vt("peak hour", "jam puncak"),
                        )
                    tiles.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEachIndexed { i, (n, l) ->
                                Column(Modifier.weight(1f).glass(20.dp).padding(14.dp)) {
                                    Text(n, color = if (l.contains("streak")) Color(0xFFFFB347) else SCream, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                    Text(l, color = SCream.copy(alpha = 0.55f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
            // Activity.
            item { Section(vt("Activity", "Aktivitas")) }
            item {
                Column(Modifier.fillMaxWidth().glass(26.dp).padding(16.dp)) {
                    Cap(vt("Day by day", "Per hari"))
                    val recent = daily.takeLast(30)
                    val max = recent.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                    Row(Modifier.fillMaxWidth().height(100.dp).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                        recent.forEach { (d, v) ->
                            val top = d == busiest?.first
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight((v.toFloat() / max).coerceIn(0.04f, 1f))
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (top) Brush.verticalGradient(listOf(Color(0xFFFF3D7F), Color(0xFF7B2FF7))) else Brush.verticalGradient(listOf(SLilac.copy(alpha = 0.32f), SLilac.copy(alpha = 0.32f)))),
                            )
                        }
                    }
                    busiest?.let {
                        Text(
                            vt("Busiest · ", "Tersibuk · ") + it.first.dayOfMonth + " " + it.first.month.getDisplayName(TextStyle.SHORT, locale) + vt(" · ${it.second} plays", " · ${it.second} putaran"),
                            color = Color(0xFFFF8FB0),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
            item {
                // Calendar: last 5 weeks, Monday first.
                Column(Modifier.fillMaxWidth().glass(26.dp).padding(16.dp)) {
                    Cap(vt("Listening calendar", "Kalender dengar"))
                    val map = daily.toMap()
                    val today = LocalDate.now()
                    val start = today.minusDays(34L).let { it.minusDays((it.dayOfWeek.value - 1).toLong()) }
                    val max = daily.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        DayOfWeek.entries.forEach {
                            Text(it.getDisplayName(TextStyle.NARROW, locale), color = SCream.copy(alpha = 0.45f), fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f))
                        }
                    }
                    (0 until 5).forEach { w ->
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (0 until 7).forEach { d ->
                                val day = start.plusDays((w * 7 + d).toLong())
                                val v = map[day] ?: 0
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (day.isAfter(today)) Color.White.copy(alpha = 0.03f) else SLilac.copy(alpha = 0.07f + 0.85f * v / max))
                                        .then(if (day == busiest?.first) Modifier.border(2.dp, Color(0xFFFF3D7F), RoundedCornerShape(8.dp)) else Modifier),
                                )
                            }
                        }
                    }
                }
            }
            // When you listen.
            item { Section(vt("When you listen", "Kapan kamu dengar")) }
            item {
                Column(Modifier.fillMaxWidth().glass(26.dp).padding(16.dp)) {
                    Row { Cap(vt("Hour of day", "Jam dalam sehari")); Spacer(Modifier.weight(1f)); peakHour?.let { Text(vt("peak ", "puncak ") + "%02d:00".format(it), color = SCream.copy(alpha = 0.5f), fontSize = 11.sp) } }
                    val max = hourly.maxOrNull()?.coerceAtLeast(1) ?: 1
                    Row(Modifier.fillMaxWidth().height(90.dp).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                        hourly.forEachIndexed { h, v ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight((v.toFloat() / max).coerceIn(0.04f, 1f))
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (h == peakHour) Brush.verticalGradient(listOf(Color(0xFFFF3D7F), Color(0xFF7B2FF7))) else Brush.verticalGradient(listOf(Color(0x4D7FE3FF), Color(0x4D7FE3FF)))),
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("00", "06", "12", "18", "23").forEach { Text(it, color = SCream.copy(alpha = 0.45f), fontSize = 11.sp) }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
            item {
                Column(Modifier.fillMaxWidth().glass(26.dp).padding(16.dp)) {
                    Cap(vt("Day of week", "Hari dalam seminggu"))
                    val max = weekday.values.maxOrNull()?.coerceAtLeast(1) ?: 1
                    DayOfWeek.entries.forEach { d ->
                        val v = weekday[d] ?: 0
                        Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(d.getDisplayName(TextStyle.SHORT, locale), color = SCream.copy(alpha = 0.55f), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(40.dp))
                            Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = 0.06f))) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(v.toFloat() / max)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (v == max) Brush.horizontalGradient(listOf(Color(0xFF7B2FF7), Color(0xFFFF3D7F))) else Brush.horizontalGradient(listOf(SLilac.copy(alpha = 0.45f), SLilac.copy(alpha = 0.45f)))),
                                )
                            }
                            Text("$v", color = SCream, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.width(44.dp))
                        }
                    }
                }
            }
            // Habits.
            item { Section(vt("Listening habits", "Kebiasaan dengar")) }
            item {
                Column(Modifier.fillMaxWidth().glass(26.dp).padding(horizontal = 16.dp, vertical = 6.dp)) {
                    habits.forEach { h ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(h.colors)), contentAlignment = Alignment.Center) {
                                Icon(h.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(h.title, color = SCream, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text(h.detail, color = SCream.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(h.value, color = SCream, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(Color(0x4000C2FF), Color(0x407B2FF7))))
                        .background(Color(0x99121A24))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFF00C2FF), Color(0xFF7B2FF7)))), contentAlignment = Alignment.Center) {
                        Icon(MetrolistIcons.Filled.Lyrics, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Cap(vt("Your listening type", "Tipe pendengarmu"))
                        Text(type.first, color = SCream, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Text(type.second, color = SCream.copy(alpha = 0.6f), fontSize = 12.sp)
                    }
                }
            }
            // Top tracks.
            item { Section(vt("Top tracks", "Lagu teratas")) }
            item {
                Column(Modifier.fillMaxWidth().glass(26.dp).padding(10.dp)) {
                    val max = state.topSongs.firstOrNull()?.playCount?.coerceAtLeast(1) ?: 1
                    state.topSongs.take(5).forEachIndexed { i, s -> TrackRow(i, s, max, onClick = { onPlaySong(i) }, onLongClick = { onSongMenu(i) }) }
                    if (state.topSongs.size > 5) SeeAll(vt("See all songs ›", "Lihat semua lagu ›")) { onSeeAll(StatisticsDetail.TRACKS) }
                }
            }
            // Top artists.
            item { Section(vt("Top artists", "Artis teratas")) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(state.topArtists.take(10)) { i, a ->
                        Column(Modifier.width(104.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box {
                                Box(
                                    Modifier
                                        .size(104.dp)
                                        .then(if (i == 0) Modifier.shadow(24.dp, CircleShape, ambientColor = Color(0xFF7B2FF7), spotColor = Color(0xFF7B2FF7)) else Modifier)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(Color(0xFF7B2FF7), Color(0xFF00C2FF)))),
                                ) { a.thumbnailUrl?.let { AsyncImage(url = it, modifier = Modifier.fillMaxSize(), shape = CircleShape) } }
                                Box(Modifier.padding(4.dp).size(26.dp).clip(CircleShape).background(SBg), contentAlignment = Alignment.Center) {
                                    Text("${i + 1}", color = SCream, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Text(a.name, color = SCream, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                            Text(formatDuration(a.playTimeMs), color = SCream.copy(alpha = 0.5f), fontSize = 11.sp)
                        }
                    }
                }
            }
            // Top albums.
            item { Section(vt("Top albums", "Album teratas")) }
            state.topAlbums.take(6).chunked(2).forEach { pair ->
                item {
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { al ->
                            Column(Modifier.weight(1f).glass(22.dp).padding(10.dp)) {
                                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFFC33764), Color(0xFF1D2671))))) {
                                    al.thumbnailUrl?.let { AsyncImage(url = it, modifier = Modifier.fillMaxSize()) }
                                }
                                Text(al.name, color = SCream, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                                Text(al.artists, color = SCream.copy(alpha = 0.5f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (state.topAlbums.size > 6) item { SeeAll(vt("See all albums ›", "Lihat semua album ›")) { onSeeAll(StatisticsDetail.ALBUMS) } }
        }
    }
}

private fun Modifier.glass(radius: androidx.compose.ui.unit.Dp): Modifier =
    this
        .clip(RoundedCornerShape(radius))
        .background(Color.White.copy(alpha = 0.055f))
        .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(radius))

@Composable
private fun Cap(text: String) {
    Text(text.uppercase(), color = SCream.copy(alpha = 0.55f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
}

@Composable
private fun Section(text: String) {
    Text(text, color = SCream, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 12.dp))
}

@Composable
private fun SeeAll(
    text: String,
    onClick: () -> Unit,
) {
    Text(
        text,
        color = SCream.copy(alpha = 0.6f),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(12.dp),
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TrackRow(
    index: Int,
    s: HistoryStatGroup,
    max: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .fillMaxWidth(s.playCount.toFloat() / max)
                .background(Brush.horizontalGradient(listOf(SLilac.copy(alpha = 0.22f), SLilac.copy(alpha = 0.04f)))),
        )
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${index + 1}", color = SCream.copy(alpha = 0.45f), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(22.dp))
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFF7B2FF7), Color(0xFF00C2FF))))) {
                s.thumbnailUrl?.let { AsyncImage(url = it, modifier = Modifier.fillMaxSize()) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.title, color = SCream, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    s.artists + " · " + vt("${s.playCount} plays", "${s.playCount} putaran") + " · " + formatDuration(s.playTimeMs),
                    color = SCream.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

