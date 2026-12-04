package com.metrolist.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.ui.component.AdaptiveModalBottomSheet
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsBrand
import com.metrolist.shared.ui.player.VersaPressable
import com.metrolist.shared.ui.vt

private val SCream = Color(0xFFF4F3EE)

/**
 * Versa sign-in sheet (design B): opens from the Home avatar when nobody is signed in. Versa
 * mark, three reasons to sign in, "Continue with YouTube Music", "Maybe later", and a note that
 * the password is typed on Google's own page.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun VersaSignInSheet(
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        VersaSignInContent(onSignIn = onSignIn, onDismiss = onDismiss)
    }
}

@Composable
private fun VersaSignInContent(
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(58.dp)
                        .shadow(24.dp, RoundedCornerShape(18.dp), ambientColor = Color(0xFFC9B8FF), spotColor = Color(0xFFC9B8FF))
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF1C1C1A)),
                    contentAlignment = Alignment.Center,
                ) { VersaMark(Modifier.size(38.dp), SCream) }
                Spacer(Modifier.width(14.dp))
                Text(
                    vt("Bring your music\nto Versa.", "Bawa musikmu\nke Versa."),
                    color = SCream,
                    fontSize = 26.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                )
            }
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Perk(MetrolistIcons.Outlined.LibraryMusic, listOf(Color(0xFF7B2FF7), Color(0xFF00C2FF)), vt("Your playlists & albums, synced", "Playlist & album kamu, tersinkron"))
                Perk(MetrolistIcons.Filled.FavoriteBorder, listOf(Color(0xFFFF3D7F), Color(0xFF7B2FF7)), vt("Likes and history everywhere", "Suka & riwayat di mana saja"))
                Perk(MetrolistIcons.Outlined.Home, listOf(Color(0xFFFFB347), Color(0xFFFF3D7F)), vt("A Home made from your taste", "Home dari seleramu"))
            }
            Spacer(Modifier.height(22.dp))
            VersaPressable(
                onClick = onSignIn,
                pressedScale = 0.96f,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(SCream),
            ) {
                Row(Modifier.fillMaxWidth().padding(vertical = 15.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(MetrolistIconsBrand.Youtube, contentDescription = null, tint = Color(0xFFFF0033), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(vt("Continue with YouTube Music", "Lanjut dengan YouTube Music"), color = Color(0xFF08080A), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.height(10.dp))
            VersaPressable(
                onClick = onDismiss,
                pressedScale = 0.97f,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50)),
            ) {
                Text(
                    vt("Maybe later", "Nanti saja"),
                    color = SCream,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(MetrolistIcons.Rounded.Lock, contentDescription = null, tint = SCream.copy(alpha = 0.5f), modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    vt("You sign in on Google's own page. Versa never sees your password.", "Login di halaman Google sendiri. Versa tidak pernah melihat password-mu."),
                    color = SCream.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                )
            }
        }
}

@Preview(name = "Versa sign-in sheet", showBackground = true, backgroundColor = 0xFF08080A, widthDp = 412, heightDp = 620)
@Composable
private fun VersaSignInContentPreview() {
    VersaSignInContent(onSignIn = {}, onDismiss = {})
}

@Composable
private fun Perk(
    icon: ImageVector,
    colors: List<Color>,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(colors)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp)) }
        Spacer(Modifier.width(12.dp))
        Text(text, color = SCream.copy(alpha = 0.85f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
