package com.metrolist.shared.ui.menu

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Versa "⋯" menu (design/song-menu.html): cover header with glow, then one clean list of actions —
 * thin icon + label, destructive rows in pink. Built from the shared pieces in VersaMenuParts.kt,
 * so albums, playlists, artists and the player menu all look the same.
 */

@Composable
fun VersaMediaMenu(model: MediaMenuModel) {
    VersaMenuHeader(
        title = model.title,
        subtitle = model.subtitle,
        thumbnail = model.thumbnail,
        fallbackIcon = model.fallbackIcon,
        headerActions = model.headerActions,
    )

    model.description?.takeIf(String::isNotBlank)?.let {
        Text(
            it,
            color = VersaMenuCream.copy(alpha = 0.6f),
            fontSize = 13.sp,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )
    }

    val groups = (listOf(model.primaryActions) + model.actionGroups).filter { it.isNotEmpty() }
    groups.forEachIndexed { groupIndex, group ->
        if (groupIndex > 0) {
            Box(
                Modifier
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.06f)),
            )
        }
        group.forEach { action -> VersaMenuRow(action) }
    }
    Spacer(Modifier.height(8.dp))
}

/** Purple pill switch used in menus and settings. */
@Composable
fun VersaSwitch(checked: Boolean) {
    val bg by animateColorAsState(
        if (checked) VersaMenuLilac else Color.White.copy(alpha = 0.15f),
        label = "versaSwitchBg",
    )
    val x by animateDpAsState(
        if (checked) 21.dp else 3.dp,
        spring(dampingRatio = 0.6f, stiffness = 500f),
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
