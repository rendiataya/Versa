package com.metrolist.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.ui.screens.VersaGlassCircle
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsBrand
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.ui.vt
import org.koin.compose.koinInject
import java.time.LocalDate
import java.time.ZoneOffset

private val HCream = Color(0xFFF4F3EE)
private val HBg = Color(0xFF08080A)

private data class Service(
    val page: SettingsPageId,
    val name: String,
    val description: String,
    val icon: ImageVector,
    val color: Color,
    val connectedAs: String?,
)

/**
 * Versa integrations hub (design C): tilted stack of service logos, "Your music, everywhere.",
 * one list with Connect / Connected, and this month's scrobbles. Each row opens the service page.
 */
@Composable
fun VersaIntegrationsHub(
    bottomInset: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onOpen: (SettingsPageId) -> Unit,
    onListenTogether: () -> Unit,
) {
    val s = Settings.shared
    val services =
        listOf(
            Service(
                SettingsPageId.DISCORD,
                "Discord",
                vt("Show what you're playing on your profile", "Tampilkan lagu yang diputar di profilmu"),
                MetrolistIconsBrand.Discord,
                Color(0xFF5865F2),
                s.discordUsername.takeIf { s.discordAccessToken.isNotBlank() }?.ifBlank { "Discord" },
            ),
            Service(
                SettingsPageId.LAST_FM,
                "Last.fm",
                vt("Scrobble every song you play", "Scrobble setiap lagu yang diputar"),
                MetrolistIconsBrand.LastFm,
                Color(0xFFD51007),
                s.lastFmUsername.takeIf { s.lastFmSession.isNotBlank() }?.ifBlank { "Last.fm" },
            ),
            Service(
                SettingsPageId.LISTEN_BRAINZ,
                "ListenBrainz",
                vt("Open-source scrobbling", "Scrobbling open-source"),
                MetrolistIcons.Outlined.LibraryMusic,
                Color(0xFF353070),
                s.listenBrainzUsername.takeIf { s.listenBrainzToken.isNotBlank() }?.ifBlank { "ListenBrainz" },
            ),
        )
    val connected = services.count { it.connectedAs != null }
    val database = koinInject<MusicDatabase>()
    var monthPlays by remember { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) {
        val from = LocalDate.now().withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        monthPlays = runCatching { database.dao().versaPlayCountBetween(from, System.currentTimeMillis()) }.getOrDefault(-1)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(HBg)
            .background(Brush.radialGradient(listOf(Color(0x4DD51007), Color.Transparent), center = Offset(540f, 200f), radius = 1000f))
            .background(Brush.radialGradient(listOf(Color(0x4D5865F2), Color.Transparent), center = Offset(0f, 1500f), radius = 900f)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = bottomInset + 28.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                VersaGlassCircle(MetrolistIcons.AutoMirrored.Filled.ArrowBack, vt("Back", "Kembali"), onBack)
                Text(
                    vt("INTEGRATIONS", "INTEGRASI"),
                    color = HCream.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(42.dp))
            }
            // Tilted logo stack.
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp), horizontalArrangement = Arrangement.Center) {
                services.forEachIndexed { i, sv ->
                    Box(
                        Modifier
                            .offset(x = (-12 * i).dp)
                            .rotate((i - 1) * 8f)
                            .size(70.dp)
                            .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = sv.color, spotColor = sv.color)
                            .clip(RoundedCornerShape(22.dp))
                            .background(sv.color)
                            .border(3.dp, HBg, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(sv.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp)) }
                }
            }
            Text(
                vt("Your music, everywhere.", "Musikmu, di mana saja."),
                color = HCream,
                fontSize = 30.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                vt("$connected of ${services.size} connected", "$connected dari ${services.size} tersambung"),
                color = HCream.copy(alpha = 0.55f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            Spacer(Modifier.height(22.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.White.copy(alpha = 0.055f))
                    .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(26.dp)),
            ) {
                services.forEachIndexed { i, sv ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpen(sv.page) }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(sv.color), contentAlignment = Alignment.Center) {
                            Icon(sv.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(sv.name, color = HCream, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                sv.connectedAs?.let { vt("Connected as ", "Tersambung sebagai ") + it } ?: sv.description,
                                color = HCream.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (sv.connectedAs != null) {
                            Text(
                                vt("Connected", "Tersambung"),
                                color = Color(0xFF38EF7D),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0x2438EF7D)).padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        } else {
                            Text(
                                vt("Connect", "Sambungkan"),
                                color = HBg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(HCream).padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
            if (monthPlays >= 0) {
                val scrobblers = services.drop(1).filter { it.connectedAs != null }.joinToString(" & ") { it.name }
                Row(
                    Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.055f))
                        .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFFFFB347), Color(0xFFFF3D7F)))), contentAlignment = Alignment.Center) {
                        Icon(MetrolistIcons.Filled.History, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(vt("%,d plays this month".format(monthPlays), "%,d putaran bulan ini".format(monthPlays)), color = HCream, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            if (scrobblers.isNotEmpty()) vt("Sent to ", "Dikirim ke ") + scrobblers else vt("Connect Last.fm or ListenBrainz to keep a record", "Sambungkan Last.fm atau ListenBrainz untuk mencatatnya"),
                            color = HCream.copy(alpha = 0.55f),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
            // Listen Together shortcut.
            Row(
                Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.055f))
                    .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(24.dp))
                    .clickable(onClick = onListenTogether)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFF7B2FF7), Color(0xFF00C2FF)))), contentAlignment = Alignment.Center) {
                    Icon(MetrolistIcons.Outlined.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Listen Together", color = HCream, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text(vt("Rooms, server & blocked users", "Room, server & user diblokir"), color = HCream.copy(alpha = 0.55f), fontSize = 12.sp)
                }
                Icon(MetrolistIcons.Outlined.ChevronRight, contentDescription = null, tint = HCream.copy(alpha = 0.45f))
            }
        }
    }
}
