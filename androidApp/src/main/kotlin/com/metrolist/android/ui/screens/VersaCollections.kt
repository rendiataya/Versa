package com.metrolist.android.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.player.VersaHeart
import com.metrolist.shared.ui.player.VersaPressable
import com.metrolist.shared.ui.player.VersaVinyl
import com.metrolist.shared.utils.formatDuration

/*
 * Versa collection screens (design/other-screens.html). Album: warm glow behind a sleeve with the
 * vinyl peeking out, centred "ALBUM · YEAR", title and meta, ♥ / Putar / Acak, then a numbered
 * track list where the playing song glows. Drawn from scratch; only data and actions come in.
 */

private val Cream = Color(0xFFF4F3EE)
private val Cyan = Color(0xFF7FE3FF)
private val Lilac = Color(0xFFC9B8FF)
private val Glow = Color(0xFFE6DEFF)
private val glassBorder =
    BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))))

class VersaAlbumActions(
    val onBack: () -> Unit,
    val onDownload: () -> Unit,
    val onMenu: () -> Unit,
    val onFavorite: (() -> Unit)?,
    val onPlay: () -> Unit,
    val onShuffle: () -> Unit,
    val onArtist: (String) -> Unit,
    val onTrack: (SongItem, Int) -> Unit,
    val onTrackMenu: (SongItem) -> Unit,
    val onTrackLongClick: (SongItem) -> Unit,
)

@Composable
fun VersaGlassCircle(
    icon: ImageVector,
    description: String?,
    onClick: () -> Unit,
    size: Dp = 42.dp,
    tint: Color = Cream,
) {
    VersaPressable(
        onClick = onClick,
        pressedScale = 0.88f,
        modifier =
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(glassBorder, CircleShape),
    ) { Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(size * 0.48f)) }
}

/** Little lilac equalizer marking the playing track. */
@Composable
fun VersaNowPlayingBars(playing: Boolean) {
    val t = rememberInfiniteTransition(label = "trackEq")
    Row(Modifier.height(14.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        repeat(3) { i ->
            val h by t.animateFloat(4f, 14f, infiniteRepeatable(tween(450, delayMillis = i * 150), RepeatMode.Reverse), label = "bar$i")
            Box(Modifier.width(3.dp).height((if (playing) h else 6f).dp).clip(RoundedCornerShape(2.dp)).background(Lilac))
        }
    }
}

@Composable
fun VersaAlbumContent(
    album: AlbumItem,
    songs: List<SongItem>,
    isFavorite: Boolean,
    currentSongId: String?,
    isPlaying: Boolean,
    bottomInset: Dp,
    actions: VersaAlbumActions,
    listState: LazyListState = rememberLazyListState(),
    isSelected: ((SongItem) -> Boolean)? = null,
) {
    val totalSeconds = songs.sumOf { it.duration ?: 0 }
    val meta =
        buildList {
            album.artists.firstOrNull()?.name?.let(::add)
            add("${songs.size.takeIf { it > 0 } ?: album.songCount ?: 0} ${com.metrolist.shared.ui.vt("songs", "lagu")}")
            if (totalSeconds > 0) add("${totalSeconds / 60} mnt")
        }.joinToString(" · ")

    Box(Modifier.fillMaxSize().background(Color(0xFF08080A))) {
        // Warm glow behind the header (scrolls away with the list's first item).
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomInset + 24.dp),
        ) {
            item(key = "header") {
                Box(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(Brush.radialGradient(listOf(Color(0x73FF6F61), Color.Transparent), center = Offset(540f, 260f), radius = 900f)),
                    )
                    Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            VersaGlassCircle(MetrolistIcons.AutoMirrored.Filled.ArrowBack, com.metrolist.shared.ui.vt("Back", "Kembali"), actions.onBack)
                            Spacer(Modifier.weight(1f))
                            VersaGlassCircle(MetrolistIcons.Outlined.Download, com.metrolist.shared.ui.vt("Download", "Unduh"), actions.onDownload)
                            Spacer(Modifier.width(8.dp))
                            VersaGlassCircle(MetrolistIcons.Filled.MoreHoriz, "Menu", actions.onMenu)
                        }
                        // Sleeve with the vinyl sliding out to the right.
                        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                            val art = minOf(maxWidth * 0.52f, 220.dp)
                            Box(Modifier.fillMaxWidth().height(art + 10.dp)) {
                                VersaVinyl(
                                    thumbnail = album.thumbnail,
                                    isPlaying = isPlaying && songs.any { it.id == currentSongId },
                                    modifier = Modifier.align(Alignment.Center).offset(x = art * 0.30f, y = 6.dp).size(art * 0.9f),
                                )
                                AsyncImage(
                                    url = album.thumbnail,
                                    modifier =
                                        Modifier
                                            .align(Alignment.Center)
                                            .offset(x = -art * 0.18f)
                                            .size(art)
                                            .shadow(30.dp, RoundedCornerShape(22.dp)),
                                    shape = RoundedCornerShape(22.dp),
                                )
                            }
                        }
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                listOfNotNull((album.type ?: "Album").uppercase(), album.year).joinToString(" · "),
                                color = Cyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                            )
                            Text(
                                album.title,
                                color = Cream,
                                fontSize = 30.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            Text(
                                meta,
                                color = Cream.copy(alpha = 0.55f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier =
                                    Modifier
                                        .padding(top = 4.dp)
                                        .combinedClickable(onClick = { album.artists.firstOrNull()?.id?.let(actions.onArtist) }),
                            )
                            Row(
                                Modifier.padding(top = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                actions.onFavorite?.let { fav ->
                                    VersaPressable(
                                        onClick = fav,
                                        modifier = Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).border(glassBorder, CircleShape),
                                    ) { VersaHeart(isFavorite, 18.sp, Cream) }
                                }
                                VersaPressable(onClick = actions.onPlay, pressedScale = 0.93f, modifier = Modifier.clip(RoundedCornerShape(50)).background(Cream)) {
                                    Row(Modifier.padding(horizontal = 22.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(MetrolistIcons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFF08080A), modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(com.metrolist.shared.ui.vt("Play", "Putar"), color = Color(0xFF08080A), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                VersaPressable(
                                    onClick = actions.onShuffle,
                                    pressedScale = 0.93f,
                                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f)).border(glassBorder, RoundedCornerShape(50)),
                                ) {
                                    Row(Modifier.padding(horizontal = 18.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(MetrolistIcons.Filled.Shuffle, contentDescription = null, tint = Cream, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(com.metrolist.shared.ui.vt("Shuffle", "Acak"), color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            itemsIndexed(songs, key = { index, song -> "${song.id}_$index" }) { index, song ->
                VersaTrackRow(
                    number = index + 1,
                    song = song,
                    isCurrent = song.id == currentSongId,
                    isPlaying = isPlaying,
                    selected = isSelected?.invoke(song),
                    onClick = { actions.onTrack(song, index) },
                    onLongClick = { actions.onTrackLongClick(song) },
                    onMenu = { actions.onTrackMenu(song) },
                )
            }
        }
    }
}

/** Numbered track row: number (or live equalizer when playing), title (glowing when current), duration, ⋯. */
@Composable
fun VersaTrackRow(
    number: Int,
    song: SongItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    selected: Boolean? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenu: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected == true) Color(0x33C9B8FF) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 22.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(30.dp)) {
            if (isCurrent) {
                VersaNowPlayingBars(isPlaying)
            } else {
                Text(number.toString().padStart(2, '0'), color = Cream.copy(alpha = 0.3f), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                style =
                    TextStyle(
                        color = if (isCurrent) Glow else Cream,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = if (isCurrent) Shadow(Color(0xE6AA8CFF), blurRadius = 20f) else null,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                song.artists.joinToString { it.name },
                color = Cream.copy(alpha = 0.55f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        song.duration?.takeIf { it > 0 }?.let {
            Text(formatDuration(it * 1000), color = Cream.copy(alpha = 0.5f), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp))
        }
        if (selected != null) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .then(if (selected) Modifier.background(Color(0xFFC9B8FF)) else Modifier.border(1.5.dp, Color.White.copy(alpha = 0.3f), CircleShape)),
                    contentAlignment = Alignment.Center,
                ) { if (selected) Icon(MetrolistIcons.Filled.Check, contentDescription = null, tint = Color(0xFF08080A), modifier = Modifier.size(15.dp)) }
            }
        } else {
            VersaPressable(onClick = onMenu, modifier = Modifier.size(40.dp)) {
                Icon(MetrolistIcons.Filled.MoreHoriz, contentDescription = "Menu", tint = Cream.copy(alpha = 0.6f))
            }
        }
    }
}
