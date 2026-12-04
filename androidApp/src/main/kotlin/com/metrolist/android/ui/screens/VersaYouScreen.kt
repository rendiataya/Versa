package com.metrolist.android.ui.screens

import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsBrand
import com.metrolist.shared.ui.player.VersaPressable

/*
 * Versa "Kamu" tab (design/other-screens.html): ringed avatar on an aurora, the YouTube Music
 * account and quick links to history, statistics, Spotify import, settings and about.
 */

private val Cream = Color(0xFFF4F3EE)
private val glassBorder =
    BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))))

class VersaYouActions(
    val onAccount: () -> Unit,
    val onHistory: () -> Unit,
    val onStatistics: () -> Unit,
    val onSpotify: () -> Unit,
    val onSettings: () -> Unit,
    val onAbout: () -> Unit,
    val onIntegrations: () -> Unit = {},
    val onEqualizer: () -> Unit = {},
    val onLyricsSources: () -> Unit = {},
)

@Composable
fun VersaYouScreen(
    accountName: String?,
    accountThumbnail: String?,
    bottomInset: Dp,
    actions: VersaYouActions,
) {
    val signedIn = !accountName.isNullOrBlank()
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(460.dp)
                .background(Brush.radialGradient(listOf(Color(0x807B2FF7), Color.Transparent), center = Offset(540f, 0f), radius = 900f)),
        )
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomInset + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Room for the floating top bar so it never overlaps the avatar.
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars)); Spacer(Modifier.height(132.dp))
            // Ringed avatar, like the artist stories.
            Box(
                Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFFF5E3A), Color(0xFFFFD200), Color(0xFF7B2FF7))))
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF08080A))
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFFFB347), Color(0xFFFF5E62)))),
                contentAlignment = Alignment.Center,
            ) {
                if (accountThumbnail != null) {
                    AsyncImage(url = accountThumbnail, modifier = Modifier.fillMaxSize(), shape = CircleShape)
                } else {
                    Text((accountName ?: "V").take(1).uppercase(), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (signedIn) accountName!! else com.metrolist.shared.ui.vt("Not signed in", "Belum masuk"),
                color = Cream,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                if (signedIn) "YouTube Music · tersinkron" else com.metrolist.shared.ui.vt("Sign in to sync your music", "Masuk untuk menyinkronkan musikmu"),
                color = Cream.copy(alpha = 0.55f),
                fontSize = 13.sp,
            )
            if (!signedIn) {
                Spacer(Modifier.height(16.dp))
                VersaPressable(
                    onClick = actions.onAccount,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Cream),
                ) {
                    Text(
                        com.metrolist.shared.ui.vt("Sign in with YouTube Music", "Masuk dengan YouTube Music"),
                        color = Color(0xFF08080A),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 13.dp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            // Stats: hours this month, liked songs, subscribed artists.
            val database = org.koin.compose.koinInject<com.metrolist.shared.db.MusicDatabase>()
            val monthStart =
                androidx.compose.runtime.remember {
                    java.time.LocalDate.now().withDayOfMonth(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
                }
            val monthMs by androidx.compose.runtime.remember(database) { database.dao().versaPlayTimeSince(monthStart) }
                .collectAsState(initial = 0L)
            val artistCount by androidx.compose.runtime.remember(database) { database.dao().versaSubscribedArtistCount() }
                .collectAsState(initial = 0)
            val liked by com.metrolist.shared.state.SongLikeState.likedSongsFlow.collectAsState()
            val hours = monthMs / 3_600_000L
            Row(Modifier.padding(horizontal = 22.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(com.metrolist.shared.ui.vt("THIS MONTH", "BULAN INI"), if (hours > 0) "$hours jam" else "${monthMs / 60_000L} mnt", Modifier.weight(1f))
                StatTile(com.metrolist.shared.ui.vt("LIKED", "DISUKAI"), "${liked.size}", Modifier.weight(1f))
                StatTile(com.metrolist.shared.ui.vt("ARTISTS", "ARTIS"), "$artistCount", Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            var showPulse by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
            if (versaPulseMonth() != null) VersaPulseCard(Modifier.padding(horizontal = 16.dp)) { showPulse = true }
            if (showPulse) VersaPulseDialog { showPulse = false }
            Spacer(Modifier.height(16.dp))

            Card {
                Row1(IconTile.YouTube, "YouTube Music", if (signedIn) com.metrolist.shared.ui.vt("Connected", "Tersambung") else com.metrolist.shared.ui.vt("Not connected", "Belum tersambung"), actions.onAccount, connected = signedIn)
                Divider()
                Row1(IconTile.Spotify, "Spotify", com.metrolist.shared.ui.vt("Import playlists", "Import playlist"), actions.onSpotify)
            }
            Spacer(Modifier.height(14.dp))
            Card {
                Row1(IconTile.Symbol(com.metrolist.shared.ui.icons.VersaSettingsIcons.History, listOf(0xFFF7971E, 0xFFFF512F)), com.metrolist.shared.ui.vt("History", "Riwayat"), com.metrolist.shared.ui.vt("Songs you played recently", "Lagu yang baru kamu putar"), actions.onHistory)
                Divider()
                Row1(IconTile.Symbol(com.metrolist.shared.ui.icons.VersaSettingsIcons.Stats, listOf(0xFF7B2FF7, 0xFF00C2FF)), com.metrolist.shared.ui.vt("Statistics", "Statistik"), com.metrolist.shared.ui.vt("Top songs & artists", "Top lagu & artis"), actions.onStatistics)
                Divider()
                Row1(IconTile.Symbol(com.metrolist.shared.ui.icons.VersaSettingsIcons.Link, listOf(0xFF11998E, 0xFF38EF7D)), com.metrolist.shared.ui.vt("Integrations", "Integrasi"), "Discord, Last.fm, ListenBrainz", actions.onIntegrations)
                Divider()
                Row1(IconTile.Symbol(com.metrolist.shared.ui.icons.VersaSettingsIcons.Prism, listOf(0xFFFF3D7F, 0xFF7B2FF7)), "Versa Prism", com.metrolist.shared.ui.vt("Equalizer · shape your sound", "Equalizer · atur karakter suara"), actions.onEqualizer)
            }
            Spacer(Modifier.height(14.dp))
            Card {
                Row1(IconTile.Symbol(com.metrolist.shared.ui.icons.VersaSettingsIcons.Settings, listOf(0xFF3A7BD5, 0xFF00D2FF)), com.metrolist.shared.ui.vt("Settings", "Pengaturan"), null, actions.onSettings)
                Divider()
                Row1(IconTile.Symbol(com.metrolist.shared.ui.icons.VersaSettingsIcons.Info, listOf(0xFFFF6F61, 0xFF6B5B95)), com.metrolist.shared.ui.vt("About Versa", "Tentang Versa"), null, actions.onAbout)
            }
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(glassBorder, RoundedCornerShape(24.dp)),
    ) { content() }
}

@Composable
private fun Divider() {
    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
}

/** Icon tile at the start of a row: real brand logos for YouTube Music / Spotify, symbols otherwise. */
sealed class IconTile {
    data object YouTube : IconTile()

    data object Spotify : IconTile()

    class Symbol(
        val icon: androidx.compose.ui.graphics.vector.ImageVector,
        val colors: List<Long>,
    ) : IconTile()
}

@Composable
fun VersaIconTile(
    tile: IconTile,
    size: Dp = 36.dp,
) {
    if (tile is IconTile.Symbol) {
        // Versa: neutral glass circle with a lilac line icon (no colourful backgrounds).
        Box(
            Modifier
                .size(size + 2.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.06f))), androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(tile.icon, contentDescription = null, tint = Color(0xFFE6DEFF), modifier = Modifier.size(size * 0.52f))
        }
        return
    }
    val (background, icon, tint) =
        when (tile) {
            IconTile.YouTube -> Triple(Brush.linearGradient(listOf(Color.White, Color.White)), MetrolistIconsBrand.Youtube, Color(0xFFFF0033))
            IconTile.Spotify -> Triple(Brush.linearGradient(listOf(Color(0xFF121212), Color(0xFF121212))), MetrolistIconsBrand.Spotify, Color(0xFF1DB954))
            is IconTile.Symbol -> Triple(Brush.linearGradient(tile.colors.map { Color(it) }), tile.icon, Color.White)
        }
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.56f))
    }
}

@Composable
private fun Row1(
    tile: IconTile,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    connected: Boolean = false,
) {
    VersaPressable(onClick = onClick, pressedScale = 0.97f, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            VersaIconTile(tile)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Cream, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                subtitle?.let { Text(it, color = Cream.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            if (connected) {
                Box(Modifier.padding(end = 8.dp).size(8.dp).clip(CircleShape).background(Color(0xFF38EF7D)))
            }
            androidx.compose.material3.Icon(MetrolistIcons.Outlined.ChevronRight, contentDescription = null, tint = Cream.copy(alpha = 0.4f))
        }
    }
}

/** Versa sign-in welcome (design/other-screens.html com.metrolist.shared.ui.vt("Sign in", "Masuk")): shown before the Google sign-in page. */
@Composable
fun VersaSignInIntro(
    onYouTube: () -> Unit,
    onLater: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF08080A))
            .background(Brush.radialGradient(listOf(Color(0x8C7B2FF7), Color.Transparent), center = Offset(100f, 200f), radius = 1000f))
            .background(Brush.radialGradient(listOf(Color(0x4DFF3D7F), Color.Transparent), center = Offset(1100f, 1500f), radius = 900f)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp)
                .padding(bottom = com.metrolist.android.LocalMiniPlayerBottomInset.current + 12.dp), // Versa: keep the sign-in button above the mini player
        ) {
            Spacer(Modifier.height(16.dp))
            VersaPressable(
                onClick = onLater,
                modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).border(glassBorder, CircleShape),
            ) { androidx.compose.material3.Icon(MetrolistIcons.Default.Close, contentDescription = com.metrolist.shared.ui.vt("Close", "Tutup"), tint = Cream, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.weight(0.6f))
            VersaMark(Modifier.size(44.dp), Cream)
            Spacer(Modifier.height(10.dp))
            Text(
                com.metrolist.shared.ui.vt("Bring your music\nto Versa.", "Bawa musikmu\nke Versa."),
                color = Cream,
                fontSize = 40.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                com.metrolist.shared.ui.vt("Sign in so your playlists, liked songs and history sync along.", "Masuk supaya playlist, lagu yang disukai, dan riwayatmu ikut tersinkron."),
                color = Cream.copy(alpha = 0.6f),
                fontSize = 14.sp,
            )
            Spacer(Modifier.weight(1f))
            VersaPressable(onClick = onYouTube, pressedScale = 0.96f, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Cream)) {
                Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(MetrolistIconsBrand.Youtube, contentDescription = null, tint = Color(0xFFFF0033), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(com.metrolist.shared.ui.vt("Continue with YouTube Music", "Lanjut dengan YouTube Music"), color = Color(0xFF08080A), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.height(14.dp))
            VersaPressable(onClick = onLater, modifier = Modifier.fillMaxWidth()) {
                Text(com.metrolist.shared.ui.vt("Maybe later", "Nanti saja"), color = Cream.copy(alpha = 0.55f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(10.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(glassBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, color = Cream.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text(value, color = Cream, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
    }
}
