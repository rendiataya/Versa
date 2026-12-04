package com.metrolist.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.player.VersaPressable

/** Versa: full-screen "something went wrong" with a glowing tile and a cream retry pill. */
@Composable
fun VersaErrorState(
    message: String?,
    onRetry: () -> Unit,
    onBack: (() -> Unit)?,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF08080A))
            .background(Brush.radialGradient(listOf(Color(0x40FF6F8A), Color.Transparent), center = Offset(540f, 700f), radius = 900f)),
    ) {
        onBack?.let {
            Row(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 16.dp, vertical = 6.dp)) {
                VersaGlassCircle(MetrolistIcons.AutoMirrored.Filled.ArrowBack, com.metrolist.shared.ui.vt("Back", "Kembali"), it)
            }
        }
        Column(
            Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .size(84.dp)
                    .shadow(30.dp, RoundedCornerShape(26.dp), ambientColor = Color(0xFFFF6F8A), spotColor = Color(0xFFFF6F8A))
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF1C1A26)),
                contentAlignment = Alignment.Center,
            ) { Icon(MetrolistIcons.Filled.Error, contentDescription = null, tint = Color(0xFFFF6F8A), modifier = Modifier.size(38.dp)) }
            Text(com.metrolist.shared.ui.vt("Couldn't load.", "Gagal memuat."), color = Color(0xFFF4F3EE), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                message ?: com.metrolist.shared.ui.vt("Check your connection, then try again.", "Cek koneksi internet, lalu coba lagi."),
                color = Color(0xFFF4F3EE).copy(alpha = 0.55f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
            VersaPressable(
                onClick = onRetry,
                modifier = Modifier.padding(top = 8.dp).clip(CircleShape).background(Color(0xFFF4F3EE)),
            ) {
                Text(
                    com.metrolist.shared.ui.vt("Try again", "Coba lagi"),
                    color = Color(0xFF08080A),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 13.dp),
                )
            }
        }
    }
}

/** Versa: glass search pill used inside pages (history, playlist). */
@Composable
fun VersaSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.08f))
            .androidx_border()
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(MetrolistIcons.Filled.Search, contentDescription = null, tint = Color(0xFFF4F3EE).copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 14.dp)) {
            if (query.isEmpty()) Text(placeholder, color = Color(0xFFF4F3EE).copy(alpha = 0.4f), fontSize = 14.sp)
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Color(0xFFF4F3EE), fontSize = 14.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(0xFFC9B8FF)),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        VersaPressable(onClick = { onQueryChange(""); onClose() }, modifier = Modifier.size(36.dp)) {
            Icon(MetrolistIcons.Filled.Close, contentDescription = com.metrolist.shared.ui.vt("Close", "Tutup"), tint = Color(0xFFF4F3EE).copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
        }
    }
}

private fun Modifier.androidx_border(): Modifier =
    this.then(Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50)))
