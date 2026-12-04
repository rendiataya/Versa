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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.BrowsePageData
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlin.math.abs

/*
 * Versa mood & genre page (design/other-screens.html #5): a tinted gradient hero, giant "Title.",
 * a short line, then the category's shelves as 140dp cover carousels (songs as cover rows).
 */

private val BCream = Color(0xFFF4F3EE)
private val BBg = Color(0xFF08080A)

private val heroGradients =
    listOf(
        listOf(Color(0xFF355C7D), Color(0xFF6C5B7B)),
        listOf(Color(0xFFFF512F), Color(0xFFDD2476)),
        listOf(Color(0xFF7B2FF7), Color(0xFF00C2FF)),
        listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
        listOf(Color(0xFFF7971E), Color(0xFFFF512F)),
        listOf(Color(0xFFC33764), Color(0xFF1D2671)),
    )

@Composable
fun VersaBrowseContent(
    page: BrowsePageData,
    title: String,
    hasMore: Boolean,
    currentSongId: String?,
    isPlaying: Boolean,
    bottomInset: Dp,
    onBack: () -> Unit,
    onPlayAll: (() -> Unit)?,
    onItem: (YTItem, List<SongItem>) -> Unit,
    onItemMenu: (YTItem) -> Unit,
    onLoadMore: () -> Unit,
) {
    val gradient = heroGradients[abs(title.hashCode()) % heroGradients.size]
    val shelfCount = page.sections.count { it.items.isNotEmpty() }
    val tagline = page.sections.firstOrNull()?.subtitle ?: if (shelfCount > 0) com.metrolist.shared.ui.vt("$shelfCount shelves picked for you.", "$shelfCount rak pilihan untukmu.") else null

    LazyColumn(Modifier.fillMaxSize().background(BBg), contentPadding = PaddingValues(bottom = bottomInset + 24.dp)) {
        item(key = "hero") {
            Box(Modifier.fillMaxWidth().height(300.dp)) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(gradient + BBg)))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to BBg)))
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VersaGlassCircle(MetrolistIcons.AutoMirrored.Filled.ArrowBack, com.metrolist.shared.ui.vt("Back", "Kembali"), onBack)
                    Spacer(Modifier.weight(1f))
                    onPlayAll?.let { VersaGlassCircle(MetrolistIcons.Filled.PlayArrow, com.metrolist.shared.ui.vt("Play all", "Putar semua"), it) }
                }
                Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "$title.",
                        color = BCream,
                        fontSize = 44.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.5).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    tagline?.let { Text(it, color = BCream.copy(alpha = 0.55f), fontSize = 13.sp, maxLines = 2) }
                }
            }
        }
        page.sections.filter { it.items.isNotEmpty() }.forEachIndexed { index, section ->
            val songs = section.items.filterIsInstance<SongItem>()
            item(key = "title_${index}_${section.title}") {
                if (section.hasTitle && section.title.isNotBlank()) {
                    Text(
                        section.title,
                        color = BCream,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(start = 22.dp, top = 26.dp, bottom = 12.dp),
                    )
                } else {
                    Spacer(Modifier.height(18.dp))
                }
            }
            if (songs.size == section.items.size) {
                itemsIndexed(songs, key = { i, s -> "s_${index}_${s.id}_$i" }) { _, song ->
                    VersaCoverTrackRow(
                        song = song,
                        isCurrent = song.id == currentSongId,
                        isPlaying = isPlaying,
                        onClick = { onItem(song, songs) },
                        onLongClick = { onItemMenu(song) },
                        onMenu = { onItemMenu(song) },
                    )
                }
            } else {
                item(key = "row_${index}_${section.title}") {
                    LazyRow(contentPadding = PaddingValues(horizontal = 22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(section.items, key = { it.id }) { item ->
                            val round = item is ArtistItem
                            Column(
                                Modifier
                                    .width(140.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .combinedClickable(onClick = { onItem(item, songs) }, onLongClick = { onItemMenu(item) }),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(140.dp)
                                        .clip(if (round) CircleShape else RoundedCornerShape(24.dp))
                                        .background(Brush.linearGradient(gradient)),
                                ) { AsyncImage(url = item.thumbnail, modifier = Modifier.fillMaxSize()) }
                                Text(item.title, color = BCream, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        if (hasMore) item(key = "more") { LaunchedEffect(page.sections.size) { onLoadMore() } }
    }
}
