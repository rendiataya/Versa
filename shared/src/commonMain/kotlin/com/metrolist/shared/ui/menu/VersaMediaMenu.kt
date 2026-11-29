package com.metrolist.shared.ui.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.player.VersaPressable

/*
 * Versa "⋯" menu (design/song-menu.html): cover header with glow, a 4-wide grid of quick actions,
 * then glass cards of actions with colourful icon tiles. Works for every MediaMenuModel
 * (songs, albums, playlists, artists, the player), so all menus look the same.
 */

private val Cream = Color(0xFFF4F3EE)
private val Danger = Color(0xFFFF6F8A)

private val glassBorder =
    BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))))

private val tileGradients =
    listOf(
        listOf(Color(0xFF7B2FF7), Color(0xFF00C2FF)),
        listOf(Color(0xFFFF6F61), Color(0xFF6B5B95)),
        listOf(Color(0xFF3A7BD5), Color(0xFF00D2FF)),
        listOf(Color(0xFF11998E), Color(0xFF0B486B)),
        listOf(Color(0xFFFF3D7F), Color(0xFF7B2FF7)),
        listOf(Color(0xFFF7971E), Color(0xFFFF512F)),
    )

/** Titles that delete or remove something get the pink "danger" treatment. */
private fun PlayerMenuAction.isDestructive(): Boolean {
    val t = title.lowercase()
    return listOf("hapus", "remove", "delete", "dislike", "block", "blokir", "sembunyikan", "hide").any { it in t }
}

@Composable
fun VersaMediaMenu(model: MediaMenuModel) {
    // "Daftar Bersih": cover + title with the header actions (like) as glass circles, then one
    // plain list — thin icon + label, no coloured tiles. Destructive rows go pink.
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(tileGradients[0])),
            contentAlignment = Alignment.Center,
        ) {
            if (model.thumbnail != null) {
                AsyncImage(url = model.thumbnail, modifier = Modifier.size(56.dp))
            } else {
                model.fallbackIcon?.let { Icon(it, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp)) }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(model.title, color = Cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            model.subtitle?.let {
                Text(it, color = Cream.copy(alpha = 0.55f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        model.headerActions.forEach { action ->
            Spacer(Modifier.width(8.dp))
            VersaPressable(
                onClick = action.onClick,
                enabled = action.enabled,
                modifier =
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(glassBorder, CircleShape),
            ) {
                Icon(
                    action.icon,
                    contentDescription = action.title,
                    tint = if (action.selected == true) Danger else Cream,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    model.description?.takeIf(String::isNotBlank)?.let {
        Text(
            it,
            color = Cream.copy(alpha = 0.6f),
            fontSize = 13.sp,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )
    }

    val groups = (listOf(model.primaryActions) + model.actionGroups).filter { it.isNotEmpty() }
    groups.forEachIndexed { groupIndex, group ->
        if (groupIndex > 0) {
            Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
        }
        group.forEach { action ->
            val danger = action.isDestructive()
            Row(
                Modifier
                    .fillMaxWidth()
                    .alpha(if (action.enabled) 1f else 0.4f)
                    .combinedClickable(
                        enabled = action.enabled,
                        onClick = action.onClick,
                        onLongClick = action.onLongClick,
                    ).padding(horizontal = 24.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    action.icon,
                    contentDescription = null,
                    tint = if (danger) Danger else Cream.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        action.title,
                        color = if (danger) Danger else Cream,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    action.description?.let {
                        Text(it, color = Cream.copy(alpha = 0.5f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                action.selected?.let { VersaSwitch(it) }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
}

/** Purple pill switch used in menus and settings. */
@Composable
fun VersaSwitch(checked: Boolean) {
    val bg by androidx.compose.animation.animateColorAsState(
        if (checked) Color(0xFFC9B8FF) else Color.White.copy(alpha = 0.15f),
        label = "versaSwitchBg",
    )
    val x by androidx.compose.animation.core.animateDpAsState(
        if (checked) 21.dp else 3.dp,
        androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "versaSwitchKnob",
    )
    Box(Modifier.size(width = 44.dp, height = 26.dp).clip(RoundedCornerShape(50)).background(bg)) {
        Box(
            Modifier
                .padding(start = x, top = 3.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}
