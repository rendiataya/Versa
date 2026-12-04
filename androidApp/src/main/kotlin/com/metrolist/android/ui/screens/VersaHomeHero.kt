package com.metrolist.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.screens.HomeShelf
import com.metrolist.shared.ui.screens.HomeShelfStyle
import com.metrolist.shared.viewmodels.HomeViewModel
import java.util.Calendar

/*
 * Versa "Fusion" home (design/home-fusion.html): editorial greeting on an aurora,
 * artist stories, vinyl spotlight, bento grid, card deck and a numbered top 5.
 */

private val Cream = Color(0xFFF4F3EE)
private val Ink = Color(0xFF08080A)
private val Peach = Color(0xFFFFB38A)

private val glassFill = Color.White.copy(alpha = 0.07f)
private val glassBorder =
    BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.06f))))

/** Callbacks the fusion home needs from HomeScreen. */
class VersaHomeActions(
    val onSearch: (() -> Unit)? = null,
    val onItemClick: (YTItem) -> Unit,
    val onPlaySong: (SongItem) -> Unit,
    val onPlayAlbum: (AlbumItem) -> Unit,
    val onArtistClick: (String) -> Unit,
    val onLiked: () -> Unit,
    val onMenu: (YTItem) -> Unit = {},
)

/** Greeting + aurora, placed before the mood chips. */
fun LazyListScope.versaHomeTop(
    state: HomeViewModel.HomeUiState,
    actions: VersaHomeActions,
) {
    vItem(key = "versa_hero") { VersaHero(state.quickPicks.size, actions.onSearch) }
}

/**
 * Draws every Home shelf in Versa style: stories + spotlight on top, then each shelf as a
 * numbered list, cover carousel, bento or card deck depending on what it holds. Shelf types
 * with special behaviour (speed dial, moods, podcasts) go to [fallback], the stock renderer.
 */
/** What the listener actually does: artists they subscribed to and their most played songs (last 30 days). */
class VersaTaste(
    val subscribedArtists: List<ArtistTiny> = emptyList(),
    val mostPlayed: List<SongItem> = emptyList(),
) {
    private val subscribedIds = subscribedArtists.mapNotNull { it.id }.toSet()
    private val playedArtistWeight: Map<String, Int> =
        mostPlayed
            .flatMapIndexed { rank, song -> song.artists.mapNotNull { a -> a.id?.let { it to (mostPlayed.size - rank) } } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, weights) -> weights.sum() }

    /** How strongly an artist matches the listener: subscription counts most, then play time. */
    fun artistScore(id: String?): Int = if (id == null) 0 else (if (id in subscribedIds) 1000 else 0) + (playedArtistWeight[id] ?: 0)

    fun itemScore(item: YTItem): Int =
        when (item) {
            is SongItem -> item.artists.maxOfOrNull { artistScore(it.id) } ?: 0
            is AlbumItem -> item.artists.maxOfOrNull { artistScore(it.id) } ?: 0
            is ArtistItem -> artistScore(item.id)
            else -> 0
        }

    /** Average match of a shelf's first items, so shelves full of the listener's artists rise to the top. */
    fun shelfScore(shelf: HomeShelf): Int = shelf.items.take(10).sumOf(::itemScore) / maxOf(1, minOf(10, shelf.items.size))
}

fun LazyListScope.versaHomeShelves(
    rawShelves: List<HomeShelf>,
    actions: VersaHomeActions,
    taste: VersaTaste,
    fallback: LazyListScope.(List<HomeShelf>) -> Unit,
) {
    // Shelves that match the listener's artists come first; ties keep YouTube Music's own order.
    val shelves = rawShelves.withIndex().sortedWith(compareByDescending<IndexedValue<HomeShelf>> { taste.shelfScore(it.value) }.thenBy { it.index }).map { it.value }
    val allItems = shelves.flatMap { it.items }
    val songs = allItems.filterIsInstance<SongItem>()

    // Stories: subscribed artists first (most listened first), then artists you play a lot, then the rest.
    val subscribed = taste.subscribedArtists.filter { it.id != null }.map { it to it.thumbnail }
    val played = taste.mostPlayed.flatMap { song -> song.artists.filter { it.id != null }.map { it to song.thumbnail } }
    val discovered =
        allItems.filterIsInstance<ArtistItem>().map { ArtistTiny(it.id, it.title, it.thumbnail) to it.thumbnail } +
            songs.flatMap { song -> song.artists.filter { it.id != null }.map { it to song.thumbnail } }
    val artists =
        (subscribed.sortedByDescending { taste.artistScore(it.first.id) } + played + discovered)
            .distinctBy { it.first.id }
            .take(15)
    if (artists.isNotEmpty()) {
        vItem(key = "versa_stories") { ArtistStories(artists, actions.onArtistClick) }
    }

    // Spotlight: the album/playlist that best matches your artists, not just the first one.
    allItems
        .filter { it is AlbumItem || it is PlaylistItem }
        .maxByOrNull(taste::itemScore)
        ?.let { spot -> vItem(key = "versa_spotlight") { Spotlight(spot, actions) } }

    // Your own top 5 from listening history.
    if (taste.mostPlayed.isNotEmpty()) {
        vItem(key = "versa_mine_h") { SectionHeader(com.metrolist.shared.ui.vt("Your most played", "Paling sering kamu putar")) }
        taste.mostPlayed.take(5).forEachIndexed { index, song ->
            vItem(key = "versa_mine_${song.id}") { TopRow(index + 1, song, actions) }
        }
    }

    var songShelves = 1 // the history list above is already numbered, so the first song shelf is a carousel
    var collectionShelves = 0
    shelves.forEach { shelf ->
        val items = shelf.items
        val kind = shelfKind(shelf)
        when (kind) {
            ShelfKind.SONGS -> {
                val numbered = songShelves++ % 2 == 0
                vItem(key = "v_${shelf.key}_h") { SectionHeader(shelf.title) }
                val list = items.filterIsInstance<SongItem>()
                if (numbered) {
                    list.take(5).forEachIndexed { index, song ->
                        vItem(key = "v_${shelf.key}_${song.id}_$index") { TopRow(index + 1, song, actions) }
                    }
                    if (list.size > 5) {
                        vItem(key = "v_${shelf.key}_more") { SongCarousel(list.drop(5), actions) }
                    }
                } else {
                    vItem(key = "v_${shelf.key}_c") { SongCarousel(list, actions) }
                }
            }

            ShelfKind.COLLECTIONS -> {
                val variant = collectionShelves++ % 2
                vItem(key = "v_${shelf.key}_h") { SectionHeader(shelf.title) }
                if (variant == 0 && items.size >= 2) {
                    vItem(key = "v_${shelf.key}_b") { Bento(items[0], items.getOrNull(1), items.getOrNull(2), actions) }
                    if (items.size > 3) vItem(key = "v_${shelf.key}_r") { CoverCarousel(items.drop(3), actions) }
                } else {
                    vItem(key = "v_${shelf.key}_d") { Deck(items.take(3), actions) }
                    if (items.size > 3) vItem(key = "v_${shelf.key}_r") { CoverCarousel(items.drop(3), actions) }
                }
            }

            ShelfKind.ARTISTS -> {
                vItem(key = "v_${shelf.key}_h") { SectionHeader(shelf.title) }
                val list = items.filterIsInstance<ArtistItem>().map { ArtistTiny(it.id, it.title, it.thumbnail) to it.thumbnail }
                vItem(key = "v_${shelf.key}_s") { ArtistStories(list, actions.onArtistClick) }
            }

            ShelfKind.OTHER -> {
                // Versa: stock Metrolist shelves (speed dial, moods, podcasts, mixed) are not shown.
                Unit
            }
        }
    }
}

private enum class ShelfKind { SONGS, COLLECTIONS, ARTISTS, OTHER }

private fun shelfKind(shelf: HomeShelf): ShelfKind {
    if (shelf.style == HomeShelfStyle.SPEED_DIAL || shelf.style == HomeShelfStyle.MOOD_AND_GENRES) return ShelfKind.OTHER
    val items = shelf.items
    if (items.isEmpty()) return ShelfKind.OTHER
    val songs = items.count { it is SongItem }
    val collections = items.count { it is AlbumItem || it is PlaylistItem }
    val artists = items.count { it is ArtistItem }
    return when {
        songs * 10 >= items.size * 7 -> ShelfKind.SONGS
        collections * 10 >= items.size * 7 -> ShelfKind.COLLECTIONS
        artists * 10 >= items.size * 7 -> ShelfKind.ARTISTS
        else -> ShelfKind.OTHER
    }
}

private fun subtitleOf(item: YTItem): String? =
    when (item) {
        is SongItem -> item.artists.joinToString { it.name }
        is AlbumItem -> item.artists.joinToString { it.name }
        is PlaylistItem -> item.author
        else -> null
    }?.takeIf { it.isNotBlank() }

// ---------------------------------------------------------------- hero

@Composable
private fun VersaHero(
    readyCount: Int,
    onSearch: (() -> Unit)?,
) {
    val greeting =
        remember {
            when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
                in 4..10 -> com.metrolist.shared.ui.vt("Good\nmorning.", "Selamat\npagi.")
                in 11..14 -> com.metrolist.shared.ui.vt("Good\nafternoon.", "Selamat\nsiang.")
                in 15..17 -> com.metrolist.shared.ui.vt("Good\nevening.", "Selamat\nsore.")
                else -> com.metrolist.shared.ui.vt("Good\nnight.", "Selamat\nmalam.")
            }
        }
    val day =
        remember {
            val names = listOf(com.metrolist.shared.ui.vt("Sunday", "Minggu"), com.metrolist.shared.ui.vt("Monday", "Senin"), com.metrolist.shared.ui.vt("Tuesday", "Selasa"), com.metrolist.shared.ui.vt("Wednesday", "Rabu"), com.metrolist.shared.ui.vt("Thursday", "Kamis"), com.metrolist.shared.ui.vt("Friday", "Jumat"), com.metrolist.shared.ui.vt("Saturday", "Sabtu"))
            val c = Calendar.getInstance()
            "%s · %02d:%02d".format(names[c.get(Calendar.DAY_OF_WEEK) - 1], c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
        }
    Box(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp)) {
            Text(
                greeting,
                color = Cream,
                fontSize = 42.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.2).sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                if (readyCount > 0) "$day · $readyCount lagu siap diputar" else day,
                color = Cream.copy(alpha = 0.55f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

// ---------------------------------------------------------------- stories

@Composable
private fun ArtistStories(
    artists: List<Pair<ArtistTiny, String?>>,
    onArtistClick: (String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(vertical = 10.dp),
    ) {
        items(artists, key = { it.first.id!! }) { (artist, fallback) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(64.dp).clickable { onArtistClick(artist.id!!) },
            ) {
                Box(
                    Modifier
                        .size(62.dp)
                        .background(
                            Brush.linearGradient(listOf(Color(0xFFFF5E3A), Color(0xFFFFD200), Color(0xFF7B2FF7))),
                            CircleShape,
                        ).padding(2.5.dp)
                        .background(Ink, CircleShape)
                        .padding(3.dp),
                ) {
                    AsyncImage(
                        url = artist.thumbnail ?: fallback,
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    artist.name,
                    color = Cream,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- spotlight

@Composable
private fun Spotlight(
    album: YTItem,
    actions: VersaHomeActions,
) {
    Box(
        Modifier
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(listOf(Color(0xF2FF6F61), Color(0xF26B5B95))))
            .clickable { actions.onItemClick(album) },
    ) {
        // Vinyl sliding out of the sleeve.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = 22.dp)
                .size(200.dp)
                .shadow(18.dp, CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF1B1B1B), Color(0xFF0D0D0D))), CircleShape),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                for (i in 1..14) {
                    drawCircle(Color.White.copy(alpha = 0.04f), radius = size.minDimension / 2 * (0.35f + i * 0.045f), style = Stroke(1f))
                }
            }
            AsyncImage(
                url = album.thumbnail,
                modifier = Modifier.align(Alignment.Center).size(64.dp),
                shape = CircleShape,
            )
        }
        AsyncImage(
            url = album.thumbnail,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-70).dp, y = 22.dp)
                    .size(150.dp)
                    .shadow(18.dp, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
        )
        // Readability scrim behind the text.
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xCC1A0F1F))),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
            Text("SPOTLIGHT", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text(
                album.title,
                color = Color.White,
                fontSize = 26.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp, end = 120.dp),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Waveform()
                Spacer(Modifier.weight(1f))
                if (album is AlbumItem) {
                    Pill(com.metrolist.shared.ui.vt("Play album", "Putar album"), filled = true) { actions.onPlayAlbum(album) }
                } else {
                    Pill(com.metrolist.shared.ui.vt("Open", "Buka"), filled = true) { actions.onItemClick(album) }
                }
            }
        }
    }
}

@Composable
private fun Waveform() {
    val bars = listOf(9, 17, 22, 12, 20, 7, 18, 11, 21, 14)
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(22.dp)) {
        bars.forEach { Box(Modifier.width(3.dp).height(it.dp).background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(2.dp))) }
    }
}

// ---------------------------------------------------------------- bento

private val tileGradients =
    listOf(
        listOf(Color(0xFFFF3D7F), Color(0xFF7B2FF7)),
        listOf(Color(0xFF00C2FF), Color(0xFF0052D4)),
        listOf(Color(0xFFF7971E), Color(0xFFFF512F)),
        listOf(Color(0xFF11998E), Color(0xFF0B486B)),
    )

private fun labelOf(item: YTItem): String =
    when (item) {
        is AlbumItem -> "ALBUM"
        is PlaylistItem -> "PLAYLIST"
        else -> com.metrolist.shared.ui.vt("FOR YOU", "UNTUKMU")
    }

/** One big tile + two small ones; the second small one is the glass com.metrolist.shared.ui.vt("Liked", "Disukai") shortcut when there are only two items. */
@Composable
private fun Bento(
    first: YTItem,
    second: YTItem?,
    third: YTItem?,
    actions: VersaHomeActions,
) {
    Row(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(220.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CoverTile(
            label = labelOf(first),
            title = first.title,
            subtitle = subtitleOf(first),
            image = first.thumbnail,
            gradient = tileGradients[0],
            big = true,
            modifier = Modifier.weight(1.55f).fillMaxHeight(),
        ) { actions.onItemClick(first) }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (third == null) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(glassFill)
                        .border(glassBorder, RoundedCornerShape(26.dp))
                        .clickable(onClick = actions.onLiked)
                        .padding(16.dp),
                ) {
                    androidx.compose.material3.Icon(com.metrolist.shared.ui.icons.MetrolistIcons.Filled.Favorite, contentDescription = null, tint = Color(0xFFFF6F8A), modifier = Modifier.align(Alignment.TopStart).size(18.dp))
                    Text(com.metrolist.shared.ui.vt("Liked", "Disukai"), color = Cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.BottomStart))
                }
            }
            listOfNotNull(second, third).forEachIndexed { index, item ->
                CoverTile(
                    label = labelOf(item),
                    title = item.title,
                    subtitle = subtitleOf(item),
                    image = item.thumbnail,
                    gradient = tileGradients[1 + index],
                    big = false,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { actions.onItemClick(item) }
            }
        }
    }
}

/** Horizontal row of large covers with a glass caption over the bottom. */
@Composable
private fun CoverCarousel(
    items: List<YTItem>,
    actions: VersaHomeActions,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(top = 10.dp),
    ) {
        items(items, key = { it.id }) { item ->
            Box(
                Modifier
                    .size(156.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(tileGradients[(item.id.hashCode() and 3)]))
                    .clickable { actions.onItemClick(item) },
            ) {
                AsyncImage(url = item.thumbnail, modifier = Modifier.fillMaxSize())
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD908080A))))
                        .padding(start = 12.dp, end = 12.dp, top = 24.dp, bottom = 12.dp),
                ) {
                    Text(item.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    subtitleOf(item)?.let {
                        Text(it, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Two-row grid of song cards that scrolls sideways. */
@Composable
private fun SongCarousel(
    songs: List<SongItem>,
    actions: VersaHomeActions,
) {
    val columns = songs.chunked(2)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(top = 6.dp),
    ) {
        items(columns.size) { index ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                columns[index].forEach { song ->
                    Row(
                        Modifier
                            .width(270.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(glassFill)
                            .border(glassBorder, RoundedCornerShape(20.dp))
                            .clickable { actions.onPlaySong(song) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(url = song.thumbnail, modifier = Modifier.size(52.dp), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(song.title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                song.artists.joinToString { it.name },
                                color = Cream.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        com.metrolist.shared.ui.player.VersaPressable(onClick = { actions.onMenu(song) }, modifier = Modifier.size(36.dp)) {
                            androidx.compose.material3.Icon(com.metrolist.shared.ui.icons.MetrolistIcons.Filled.MoreHoriz, contentDescription = "Menu", tint = Cream.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverTile(
    label: String,
    title: String,
    subtitle: String?,
    image: String?,
    gradient: List<Color>,
    big: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(gradient))
            .clickable(onClick = onClick),
    ) {
        if (image != null) {
            AsyncImage(url = image, modifier = Modifier.fillMaxSize())
            // Tint the cover with the tile color so text stays readable.
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(gradient[0].copy(alpha = 0.35f), gradient[1].copy(alpha = 0.92f)))))
        }
        TileText(label, title, subtitle, big)
    }
}

@Composable
private fun BoxScope.TileText(
    label: String,
    title: String,
    subtitle: String?,
    big: Boolean,
) {
    Text(
        label,
        color = Color.White.copy(alpha = 0.85f),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp,
        modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
    )
    Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
        Text(
            title,
            color = Color.White,
            fontSize = if (big) 22.sp else 15.sp,
            lineHeight = if (big) 24.sp else 17.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(subtitle, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ---------------------------------------------------------------- deck

@Composable
private fun Deck(
    playlists: List<YTItem>,
    actions: VersaHomeActions,
) {
    val top = playlists.first()
    Row(
        Modifier.padding(horizontal = 20.dp, vertical = 14.dp).clickable { actions.onItemClick(top) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = 170.dp, height = 140.dp)) {
            playlists.reversed().forEachIndexed { reversedIndex, playlist ->
                val depth = playlists.size - 1 - reversedIndex
                AsyncImage(
                    url = playlist.thumbnail,
                    modifier =
                        Modifier
                            .offset(x = (depth * 18).dp, y = (depth * 6).dp)
                            .rotate(depth * 4.5f)
                            .size(124.dp)
                            .shadow(12.dp, RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                )
            }
        }
        Spacer(Modifier.width(18.dp))
        Column {
            Text("TUMPUKAN · ${playlists.size}", color = Peach, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text(top.title, color = Cream, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            subtitleOf(top)?.let { Text(it, color = Cream.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1) }
        }
    }
}

// ---------------------------------------------------------------- top 5

@Composable
private fun TopRow(
    rank: Int,
    song: SongItem,
    actions: VersaHomeActions,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { actions.onPlaySong(song) }
            .padding(horizontal = 20.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "%02d".format(rank),
            color = Cream.copy(alpha = 0.22f),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.width(36.dp),
        )
        AsyncImage(url = song.thumbnail, modifier = Modifier.size(46.dp), shape = RoundedCornerShape(12.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, color = Cream, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                song.artists.joinToString { it.name },
                color = Cream.copy(alpha = 0.55f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // ⋯ opens the Versa song menu.
        com.metrolist.shared.ui.player.VersaPressable(onClick = { actions.onMenu(song) }, modifier = Modifier.size(40.dp)) {
            androidx.compose.material3.Icon(com.metrolist.shared.ui.icons.MetrolistIcons.Filled.MoreHoriz, contentDescription = "Menu", tint = Cream.copy(alpha = 0.6f))
        }
    }
}

// ---------------------------------------------------------------- shared bits

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        color = Cream,
        fontSize = 20.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
    )
}

@Composable
private fun Pill(
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (filled) Cream else glassFill,
        contentColor = if (filled) Ink else Cream,
        border = if (filled) null else glassBorder,
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
    }
}

/** The Versa wave mark (same paths as public/brand/versa-mark-*.svg, 72-unit viewBox). */
@Composable
fun VersaMark(
    modifier: Modifier,
    color: Color,
) {
    Canvas(modifier) {
        val s = size.minDimension / 40f
        val ox = size.width / 2 - 36 * s
        val oy = size.height / 2 - 38 * s

        fun p(
            x: Float,
            y: Float,
        ) = Offset(ox + x * s, oy + y * s)
        val main =
            Path().apply {
                p(16f, 22f).let { moveTo(it.x, it.y) }
                val (a, b, c) = Triple(p(24f, 22f), p(28f, 54f), p(36f, 54f))
                cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
                val (d, e, f) = Triple(p(44f, 54f), p(48f, 22f), p(56f, 22f))
                cubicTo(d.x, d.y, e.x, e.y, f.x, f.y)
            }
        val echo =
            Path().apply {
                p(22f, 22f).let { moveTo(it.x, it.y) }
                val (a, b, c) = Triple(p(28f, 22f), p(31f, 44f), p(36f, 44f))
                cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
            }
        drawPath(main, color, style = Stroke(width = 2.5f * s, cap = StrokeCap.Round))
        drawPath(echo, color.copy(alpha = 0.5f), style = Stroke(width = 1.5f * s, cap = StrokeCap.Round))
    }
}


/**
 * Aurora glow drawn behind the whole Home list (not inside one row), so it spills down
 * under the chips, stories and spotlight. It drifts up and fades as the list scrolls.
 */
@Composable
fun VersaAurora(listState: androidx.compose.foundation.lazy.LazyListState) =
    VersaAurora { if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 2000f }

/** Same aurora for grids (Library): [scrolledPx] is how far the first item has scrolled. */
@Composable
fun VersaAurora(scrolledPx: () -> Float) {
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(760.dp)
            .graphicsLayer {
                val scrolled = scrolledPx()
                translationY = -scrolled * 0.5f
                alpha = (1f - scrolled / 1400f).coerceIn(0f, 1f)
            },
    ) {
        val w = size.width
        val h = size.height
        drawCircle(
            Brush.radialGradient(listOf(Color(0x997B2FF7), Color.Transparent), center = Offset(w * 0.1f, h * 0.05f), radius = w * 1.0f),
            radius = w * 1.0f,
            center = Offset(w * 0.1f, h * 0.05f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x5C00C2FF), Color.Transparent), center = Offset(w * 0.95f, h * 0.18f), radius = w * 0.8f),
            radius = w * 0.8f,
            center = Offset(w * 0.95f, h * 0.18f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x33FF3D7F), Color.Transparent), center = Offset(w * 0.3f, h * 0.75f), radius = w * 0.75f),
            radius = w * 0.75f,
            center = Offset(w * 0.3f, h * 0.75f),
        )
    }
}

/** A list row whose texts all use the app font from the theme, so Versa rows match the rest of the app. */
private fun LazyListScope.vItem(
    key: String,
    content: @Composable () -> Unit,
) {
    item(key = key) {
        androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.bodyLarge.copy(letterSpacing = 0.sp)) {
            content()
        }
    }
}
