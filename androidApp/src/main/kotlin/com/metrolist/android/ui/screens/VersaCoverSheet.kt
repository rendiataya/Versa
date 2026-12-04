package com.metrolist.android.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.ui.component.AdaptiveModalBottomSheet
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.player.VersaPressable
import com.metrolist.shared.ui.vt
import java.io.ByteArrayOutputStream
import java.net.URL

private val CCream = Color(0xFFF4F3EE)
private val CLilac = Color(0xFFC9B8FF)

/**
 * Versa "Change cover" sheet: pick up to 4 songs of the playlist for a 1 / 2x2 collage, choose a
 * photo from the gallery, or go back to the original cover.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun VersaCoverSheet(
    songs: List<SongItem>,
    busy: Boolean,
    onGallery: () -> Unit,
    onUseSongs: (List<SongItem>) -> Unit,
    onReset: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val picked = remember { mutableStateListOf<SongItem>() }
    var pickingSongs by remember { mutableStateOf(false) }
    val choices = remember(songs) { songs.filter { it.thumbnail != null }.distinctBy { it.thumbnail } }
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(vt("Change cover.", "Ganti cover."), color = CCream, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(14.dp))
            if (!pickingSongs) {
                CoverOption(MetrolistIcons.Filled.MusicNote, vt("Pick songs", "Pilih ${com.metrolist.shared.ui.vt("songs", "lagu")}"), vt("Up to 4 covers from this playlist", "Maksimal 4 cover dari playlist ini")) { pickingSongs = true }
                CoverOption(MetrolistIcons.Outlined.Image, vt("From gallery", "Dari galeri"), vt("Use any photo", "Pakai foto apa saja"), onGallery)
                onReset?.let { CoverOption(MetrolistIcons.Outlined.Delete, vt("Original cover", "Cover asli"), vt("Remove the custom cover", "Hapus cover custom"), it) }
            } else {
                Text(
                    vt("${picked.size} / 4 selected", "${picked.size} / 4 dipilih"),
                    color = CCream.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(choices, key = { it.id }) { song ->
                        val index = picked.indexOf(song)
                        Box(
                            Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (index >= 0) picked.remove(song) else if (picked.size < 4) picked.add(song)
                                }.then(if (index >= 0) Modifier.border(2.dp, CLilac, RoundedCornerShape(14.dp)) else Modifier),
                        ) {
                            AsyncImage(url = song.thumbnail, modifier = Modifier.fillMaxSize())
                            if (index >= 0) {
                                Box(
                                    Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape).background(CLilac),
                                    contentAlignment = Alignment.Center,
                                ) { Text("${index + 1}", color = Color(0xFF08080A), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                VersaPressable(
                    onClick = { if (picked.isNotEmpty() && !busy) onUseSongs(picked.toList()) },
                    enabled = picked.isNotEmpty() && !busy,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(if (picked.isNotEmpty()) CCream else CCream.copy(alpha = 0.3f)),
                ) {
                    Text(
                        if (busy) vt("Making cover…", "Membuat cover…") else vt("Use as cover", "Jadikan cover"),
                        color = Color(0xFF08080A),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = CCream, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = CCream, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = CCream.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(MetrolistIcons.Outlined.ChevronRight, contentDescription = null, tint = CCream.copy(alpha = 0.4f))
    }
}

/** Builds a JPEG cover from 1–4 song covers: one fills the square, more make a 2x2 grid. Runs off the main thread. */
fun buildVersaCoverMosaic(urls: List<String>): ByteArray? {
    val size = 720
    val bitmaps =
        urls.take(4).mapNotNull { url ->
            runCatching { URL(url).openStream().use { BitmapFactory.decodeStream(it) } }.getOrNull()
        }
    if (bitmaps.isEmpty()) return null
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    fun draw(
        b: Bitmap,
        dst: Rect,
    ) {
        val side = minOf(b.width, b.height)
        val src = Rect((b.width - side) / 2, (b.height - side) / 2, (b.width + side) / 2, (b.height + side) / 2)
        canvas.drawBitmap(b, src, dst, null)
    }
    if (bitmaps.size == 1) {
        draw(bitmaps[0], Rect(0, 0, size, size))
    } else {
        val h = size / 2
        val cells = listOf(Rect(0, 0, h, h), Rect(h, 0, size, h), Rect(0, h, h, size), Rect(h, h, size, size))
        cells.forEachIndexed { i, r -> draw(bitmaps[i % bitmaps.size], r) }
    }
    return ByteArrayOutputStream().use { stream ->
        out.compress(Bitmap.CompressFormat.JPEG, 90, stream)
        stream.toByteArray()
    }
}
