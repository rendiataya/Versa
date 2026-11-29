package com.metrolist.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import sh.calvin.reorderable.ReorderableItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.player.VersaHeart
import com.metrolist.shared.ui.player.VersaPressable

/*
 * Versa playlist page (design/other-screens.html): purple/cyan aurora, 2x2 cover mosaic with the
 * owner, a giant "Title.", description, round play + glass actions, then cover rows with a menu.
 */

private val PCream = Color(0xFFF4F3EE)
private val PGlow = Color(0xFFE6DEFF)
private val pGlassBorder =
    BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))))

class VersaPlaylistActions(
    val onBack: () -> Unit,
    val onMenu: () -> Unit,
    val onPlay: () -> Unit,
    val onShuffle: () -> Unit,
    val onDownload: () -> Unit,
    val onAddSong: (() -> Unit)?,
    val onFavorite: (() -> Unit)?,
    val onTrack: (SongItem, Int) -> Unit,
    val onTrackMenu: (SongItem) -> Unit,
    val onTrackLongClick: (SongItem) -> Unit,
    val onToggleReorder: (() -> Unit)? = null,
    val onEditCover: (() -> Unit)? = null,
)

@Composable
fun VersaPlaylistContent(
    playlist: PlaylistItem,
    songs: List<SongItem>,
    isFavorite: Boolean,
    currentSongId: String?,
    isPlaying: Boolean,
    bottomInset: Dp,
    actions: VersaPlaylistActions,
    footer: (@Composable () -> Unit)? = null,
    searchQuery: String = "",
    onSearchChange: ((String) -> Unit)? = null,
    songKey: (SongItem, Int) -> String = { s, i -> "${s.id}_$i" },
    selectionActive: Boolean = false,
    isSelected: (SongItem) -> Boolean = { false },
    reorderMode: Boolean = false,
    onReorder: (Int, Int) -> Unit = { _, _ -> },
    onReorderFinished: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
) {
    var searching by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(searchQuery.isNotEmpty()) }
    val covers = (playlist.artworkThumbnails + songs.mapNotNull { it.thumbnail }).distinct().take(4)
    val totalSeconds = songs.sumOf { it.duration ?: 0 }
    val meta =
        listOfNotNull(
            playlist.author,
            playlist.songCount ?: "${songs.size} ${com.metrolist.shared.ui.vt("songs", "lagu")}",
            totalSeconds.takeIf { it > 0 }?.let { s -> if (s >= 3600) "${s / 3600} jam ${(s % 3600) / 60} mnt" else "${s / 60} mnt" },
        ).joinToString(" · ")

    val keys = songs.mapIndexed { i, s -> songKey(s, i) }
    val indexByKey = androidx.compose.runtime.remember(keys) { keys.withIndex().associate { (i, k) -> k to i } }
    val reorderState =
        sh.calvin.reorderable.rememberReorderableLazyListState(listState) { from, to ->
            val a = indexByKey[from.key]
            val b = indexByKey[to.key]
            if (a != null && b != null) onReorder(a, b)
        }
    Box(Modifier.fillMaxSize().background(Color(0xFF08080A))) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomInset + 24.dp)) {
            item(key = "header") {
                Box(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(Brush.radialGradient(listOf(Color(0x807B2FF7), Color.Transparent), center = Offset(100f, 0f), radius = 1000f))
                            .background(Brush.radialGradient(listOf(Color(0x4D00C2FF), Color.Transparent), center = Offset(1100f, 300f), radius = 700f)),
                    )
                    Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            VersaGlassCircle(MetrolistIcons.AutoMirrored.Filled.ArrowBack, com.metrolist.shared.ui.vt("Back", "Kembali"), actions.onBack)
                            Spacer(Modifier.weight(1f))
                            if (onSearchChange != null) {
                                VersaGlassCircle(MetrolistIcons.Filled.Search, com.metrolist.shared.ui.vt("Search", "Cari"), onClick = { searching = true })
                                Spacer(Modifier.width(8.dp))
                            }
                            VersaGlassCircle(MetrolistIcons.Filled.MoreHoriz, "Menu", actions.onMenu)
                        }
                        if (searching && onSearchChange != null) {
                            VersaSearchPill(searchQuery, onSearchChange, com.metrolist.shared.ui.vt("Search in playlist", "Cari di playlist"), onClose = { searching = false }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                        }
                        Row(Modifier.padding(start = 22.dp, end = 22.dp, top = 10.dp), verticalAlignment = Alignment.Bottom) {
                            Box(
                                Modifier
                                    .size(150.dp)
                                    .shadow(24.dp, RoundedCornerShape(24.dp))
                                    .clip(RoundedCornerShape(24.dp))
                                    .then(actions.onEditCover?.let { Modifier.combinedClickable(onClick = it) } ?: Modifier)
                                    .background(Brush.linearGradient(listOf(Color(0xFF7B2FF7), Color(0xFF00C2FF)))),
                            ) {
                                val single = playlist.customThumbnail ?: playlist.thumbnail.takeIf { covers.size < 4 }
                                if (single != null || covers.size < 4) {
                                    AsyncImage(url = single ?: covers.firstOrNull(), modifier = Modifier.fillMaxSize())
                                } else {
                                    Column {
                                        covers.chunked(2).forEach { pair ->
                                            Row(Modifier.weight(1f)) {
                                                pair.forEach { url -> AsyncImage(url = url, modifier = Modifier.weight(1f).fillMaxSize()) }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("PLAYLIST", color = PCream.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                                Box(
                                    Modifier.size(26.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFFFB347), Color(0xFFFF5E62)))),
                                ) { playlist.authorThumbnail?.let { AsyncImage(url = it, modifier = Modifier.fillMaxSize(), shape = CircleShape) } }
                                Text(meta, color = PCream.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Text(
                            playlist.title + ".",
                            color = PCream,
                            fontSize = 34.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp),
                        )
                        playlist.description?.takeIf(String::isNotBlank)?.let {
                            Text(
                                it,
                                color = PCream.copy(alpha = 0.55f),
                                fontSize = 13.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 4.dp),
                            )
                        }
                        Row(
                            Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VersaPressable(
                                onClick = actions.onPlay,
                                pressedScale = 0.9f,
                                modifier = Modifier.size(56.dp).shadow(20.dp, CircleShape, ambientColor = Color.White, spotColor = Color.White).clip(CircleShape).background(PCream),
                            ) { Icon(MetrolistIcons.Filled.PlayArrow, contentDescription = com.metrolist.shared.ui.vt("Play", "Putar"), tint = Color(0xFF08080A), modifier = Modifier.size(28.dp)) }
                            VersaGlassCircle(MetrolistIcons.Filled.Shuffle, com.metrolist.shared.ui.vt("Shuffle", "Acak"), actions.onShuffle)
                            VersaGlassCircle(MetrolistIcons.Outlined.Download, com.metrolist.shared.ui.vt("Download", "Unduh"), actions.onDownload)
                            actions.onAddSong?.let { VersaGlassCircle(MetrolistIcons.Filled.Add, com.metrolist.shared.ui.vt("Add songs", "Tambah ${com.metrolist.shared.ui.vt("songs", "lagu")}"), it) }
                            actions.onEditCover?.let { VersaGlassCircle(MetrolistIcons.Outlined.Image, com.metrolist.shared.ui.vt("Change cover", "Ganti cover"), it) }
                            actions.onToggleReorder?.let {
                                VersaGlassCircle(if (reorderMode) MetrolistIcons.Rounded.LockOpen else MetrolistIcons.Rounded.Lock, if (reorderMode) com.metrolist.shared.ui.vt("Lock order", "Kunci urutan") else com.metrolist.shared.ui.vt("Reorder", "Urutkan ulang"), it)
                            }
                            actions.onFavorite?.let { fav ->
                                VersaPressable(
                                    onClick = fav,
                                    modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).border(pGlassBorder, CircleShape),
                                ) { VersaHeart(isFavorite, 17.sp, PCream) }
                            }
                        }
                    }
                }
            }
            itemsIndexed(songs, key = { index, song -> keys.getOrElse(index) { "${song.id}_$index" } }) { index, song ->
                ReorderableItem(reorderState, key = keys.getOrElse(index) { "${song.id}_$index" }, enabled = reorderMode) { dragging ->
                    VersaCoverTrackRow(
                        song = song,
                        isCurrent = song.id == currentSongId,
                        isPlaying = isPlaying,
                        selected = if (selectionActive) isSelected(song) else null,
                        dragging = dragging,
                        dragHandle =
                            if (reorderMode) {
                                Modifier.draggableHandle(onDragStopped = { onReorderFinished() })
                            } else {
                                null
                            },
                        onClick = { actions.onTrack(song, index) },
                        onLongClick = { actions.onTrackLongClick(song) },
                        onMenu = { actions.onTrackMenu(song) },
                    )
                }
            }
            footer?.let { item(key = "footer") { it() } }
        }
    }
}

/** Track row with its cover: cover (equalizer overlay when playing), glowing title, artist, menu. */
@Composable
fun VersaCoverTrackRow(
    song: SongItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    subtitle: String? = null,
    selected: Boolean? = null,
    dragging: Boolean = false,
    dragHandle: Modifier? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenu: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (dragging) Color.White.copy(alpha = 0.10f) else if (selected == true) Color(0x33C9B8FF) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 22.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AsyncImage(url = song.thumbnail, modifier = Modifier.size(48.dp), shape = RoundedCornerShape(12.dp))
            if (isCurrent) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x99000000)), contentAlignment = Alignment.Center) {
                    VersaNowPlayingBars(isPlaying)
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                style =
                    TextStyle(
                        color = if (isCurrent) PGlow else PCream,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = if (isCurrent) Shadow(Color(0xE6AA8CFF), blurRadius = 20f) else null,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle ?: song.artists.joinToString { it.name },
                color = PCream.copy(alpha = 0.55f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when {
            dragHandle != null ->
                Box(dragHandle.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(MetrolistIcons.Filled.DragHandle, contentDescription = com.metrolist.shared.ui.vt("Drag", "Geser"), tint = PCream.copy(alpha = 0.6f))
                }
            selected != null ->
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .then(if (selected) Modifier.background(Color(0xFFC9B8FF)) else Modifier.border(1.5.dp, Color.White.copy(alpha = 0.3f), CircleShape)),
                        contentAlignment = Alignment.Center,
                    ) { if (selected) Icon(MetrolistIcons.Filled.Check, contentDescription = null, tint = Color(0xFF08080A), modifier = Modifier.size(15.dp)) }
                }
            else ->
                VersaPressable(onClick = onMenu, modifier = Modifier.size(40.dp)) {
                    Icon(MetrolistIcons.Filled.MoreHoriz, contentDescription = "Menu", tint = PCream.copy(alpha = 0.6f))
                }
        }
    }
}
