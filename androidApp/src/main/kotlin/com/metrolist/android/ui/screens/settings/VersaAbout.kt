package com.metrolist.android.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.ui.screens.VersaGlassCircle
import com.metrolist.android.ui.screens.VersaMark
import com.metrolist.shared.ui.icons.MetrolistIcons

/*
 * Versa com.metrolist.shared.ui.vt("About", "Tentang") (design/other-screens.html #11): glowing logo tile, name and version, then a
 * glass card crediting Metrolist (GPL-3.0), the license and the source code.
 */

private val TCream = Color(0xFFF4F3EE)
private val tBorder =
    BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))))

@Composable
fun VersaAboutContent(
    version: String,
    isDebug: Boolean,
    bottomInset: Dp,
    onBack: (() -> Unit)?,
    onLogoClick: () -> Unit,
    onCredits: () -> Unit,
    onLicense: () -> Unit,
    onSource: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF08080A))
            .background(Brush.radialGradient(listOf(Color(0x597B2FF7), Color.Transparent), center = Offset(540f, 450f), radius = 1000f)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomInset + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                onBack?.let { VersaGlassCircle(MetrolistIcons.AutoMirrored.Filled.ArrowBack, com.metrolist.shared.ui.vt("Back", "Kembali"), it) }
            }
            Spacer(Modifier.height(40.dp))
            Box(
                Modifier
                    .size(110.dp)
                    .shadow(40.dp, RoundedCornerShape(30.dp), ambientColor = Color(0xFF7B2FF7), spotColor = Color(0xFF7B2FF7))
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xFF1C1C1A))
                    .clickable(onClick = onLogoClick),
                contentAlignment = Alignment.Center,
            ) { VersaMark(Modifier.size(70.dp), TCream) }
            Spacer(Modifier.height(12.dp))
            Text("Versa", color = TCream, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                com.metrolist.shared.ui.vt("Version ", "Versi ") + version + if (isDebug) " · debug" else "",
                color = TCream.copy(alpha = 0.55f),
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(30.dp))
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(tBorder, RoundedCornerShape(24.dp)),
            ) {
                AboutRow(com.metrolist.shared.ui.vt("Built on Metrolist", "Dibuat dari Metrolist"), com.metrolist.shared.ui.vt("Thanks to the Metrolist developers", "Terima kasih kepada pengembang Metrolist"), MetrolistIcons.Outlined.ChevronRight, onCredits)
                AboutDivider()
                AboutRow(com.metrolist.shared.ui.vt("License", "Lisensi"), "GPL-3.0", MetrolistIcons.Outlined.ChevronRight, onLicense)
                AboutDivider()
                AboutRow(com.metrolist.shared.ui.vt("Source code", "Kode sumber"), null, MetrolistIcons.Outlined.Link, onSource)
            }
        }
    }
}

@Composable
private fun AboutDivider() {
    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
}

@Composable
private fun AboutRow(
    title: String,
    subtitle: String?,
    trailing: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TCream, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            subtitle?.let { Text(it, color = TCream.copy(alpha = 0.55f), fontSize = 12.sp) }
        }
        Icon(trailing, contentDescription = null, tint = TCream.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
    }
}
