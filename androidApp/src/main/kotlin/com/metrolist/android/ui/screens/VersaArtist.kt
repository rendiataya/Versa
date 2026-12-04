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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.player.VersaPressable

/*
 * Versa artist page (design/other-screens.html #3): full photo fading into black, a subscribe
 * caption, the giant "Name.", play / Radio / Subscribe, numbered com.metrolist.shared.ui.vt("Popular", "Populer") songs, then shelves.
 */

private val ACream = Color(0xFFF4F3EE)
private val ALilac = Color(0xFFC9B8FF)
private val ABg = Color(0xFF08080A)

@Composable
fun VersaArtistContent(
    artist: ArtistItem,
    sections: Map<String, List<YTItem>>,
    currentSongId: String?,
    isPlaying: Boolean,
    isSubscribed: Boolean,
    bottomInset: Dp,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    onPlay: () -> Unit,
    onRadio: () -> Unit,
    onSubscribe: () -> Unit,
    onSong: (SongItem) -> Unit,
    onSongMenu: (SongItem) -> Unit,
    onItem: (YTItem) -> Unit,
    onItemMenu: (YTItem) -> Unit,
    onAbout: () -> Unit,
) {
    val popularEntry = sections.entries.firstOrNull { (_, items) -> items.any { it is SongItem } }
    val popular = popularEntry?.value?.filterIsInstance<SongItem>()?.take(10).orEmpty()
    val shelves = sections.entries.filter { it.key != popularEntry?.key && it.value.isNotEmpty() }
    val audience = artist.monthlyListeners ?: artist.subscribers
    val caption =
        listOfNotNull(if (isSubscribed) "✓ KAMU SUBSCRIBE" else null, audience?.uppercase()).joinToString(" · ")

    LazyColumn(Modifier.fillMaxSize().background(ABg), contentPadding = PaddingValues(bottom = bottomInset + 24.dp)) {
        item(key = "hero") {
            Box(Modifier.fillMaxWidth().height(420.dp)) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFFF512F), Color(0xFFDD2476), Color(0xFF3A0C2A)))))
                AsyncImage(url = artist.banner ?: artist.thumbnail, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to ABg)))
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VersaGlassCircle(MetrolistIcons.AutoMirrored.Filled.ArrowBack, com.metrolist.shared.ui.vt("Back", "Kembali"), onBack)
                    Spacer(Modifier.weight(1f))
                    VersaGlassCircle(MetrolistIcons.Filled.MoreHoriz, "Menu", onMenu)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (caption.isNotBlank()) {
                        Text(caption, color = ACream.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    }
                    Text(
                        artist.title + ".",
                        color = ACream,
                        fontSize = 56.sp,
                        lineHeight = 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-2).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        item(key = "actions") {
            Row(
                Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VersaPressable(
                    onClick = onPlay,
                    pressedScale = 0.9f,
                    modifier = Modifier.size(56.dp).shadow(20.dp, CircleShape, ambientColor = Color.White, spotColor = Color.White).clip(CircleShape).background(ACream),
                ) { Icon(MetrolistIcons.Filled.PlayArrow, contentDescription = com.metrolist.shared.ui.vt("Play", "Putar"), tint = ABg, modifier = Modifier.size(28.dp)) }
                ArtistChip(MetrolistIcons.Filled.Shuffle, "Radio", selected = false, onClick = onRadio)
                ArtistChip(
                    if (isSubscribed) MetrolistIcons.Filled.Check else MetrolistIcons.Filled.Add,
                    if (isSubscribed) "Subscribe" else "Subscribe",
                    selected = isSubscribed,
                    onClick = onSubscribe,
                )
            }
        }
        if (popular.isNotEmpty()) {
            item(key = "popularTitle") {
                Text(com.metrolist.shared.ui.vt("Popular", "Populer"), color = ACream, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 22.dp, top = 24.dp, bottom = 6.dp))
            }
            itemsIndexed(popular, key = { i, s -> "pop_${s.id}_$i" }) { index, song ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${index + 1}",
                        color = ACream.copy(alpha = 0.45f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 22.dp).width(20.dp),
                    )
                    Box(Modifier.weight(1f)) {
                        VersaCoverTrackRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying,
                            subtitle = song.album?.name ?: song.artists.joinToString { it.name },
                            onClick = { onSong(song) },
                            onLongClick = { onSongMenu(song) },
                            onMenu = { onSongMenu(song) },
                        )
                    }
                }
            }
        }
        shelves.forEach { (title, items) ->
            item(key = "shelf_$title") {
                Column(Modifier.padding(top = 24.dp)) {
                    Text(title, color = ACream, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 22.dp, bottom = 12.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 22.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(items, key = { it.id }) { item ->
                            val round = item is ArtistItem
                            Column(
                                Modifier
                                    .width(140.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .combinedClickable(
                                        onClick = { if (item is SongItem) onSong(item) else onItem(item) },
                                        onLongClick = { onItemMenu(item) },
                                    ),
                            ) {
                                AsyncImage(
                                    url = item.thumbnail,
                                    modifier = Modifier.size(140.dp),
                                    shape = if (round) CircleShape else RoundedCornerShape(18.dp),
                                )
                                Text(
                                    item.title,
                                    color = ACream,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                                val sub = (item as? AlbumItem)?.year?.toString()
                                if (sub != null) Text(sub, color = ACream.copy(alpha = 0.55f), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
        if (!artist.description.isNullOrBlank()) {
            item(key = "about") {
                Column(
                    Modifier
                        .padding(start = 22.dp, end = 22.dp, top = 28.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .combinedClickable(onClick = onAbout)
                        .padding(18.dp),
                ) {
                    Text(com.metrolist.shared.ui.vt("About", "Tentang"), color = ALilac, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text(
                        artist.description.orEmpty(),
                        color = ACream.copy(alpha = 0.75f),
                        fontSize = 13.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    VersaPressable(
        onClick = onClick,
        modifier =
            Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) ALilac else Color.White.copy(alpha = 0.08f)),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = if (selected) ABg else ACream, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = if (selected) ABg else ACream, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}
