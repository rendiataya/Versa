package com.metrolist.shared.ui.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.player.VersaPressable

/*
 * Shared building blocks for every Versa menu: the cover header with its lilac halo, UPPERCASE
 * section captions, the quick-action tiles and the dark glass cards. The player "⋯" menu and the
 * song/album/playlist menus are all assembled from these, so they stay one family.
 */

internal val VersaMenuCream = Color(0xFFF4F3EE)
internal val VersaMenuLilac = Color(0xFFC9B8FF)
internal val VersaMenuGlow = Color(0xFFE6DEFF)
internal val VersaMenuPink = Color(0xFFFF6F8A)

internal val versaMenuGlassBorder =
    BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.05f))))

internal val versaMenuTileGradients =
    listOf(
        listOf(Color(0xFF7B2FF7), Color(0xFF00C2FF)),
        listOf(Color(0xFFFF6F61), Color(0xFF6B5B95)),
        listOf(Color(0xFF3A7BD5), Color(0xFF00D2FF)),
        listOf(Color(0xFF11998E), Color(0xFF0B486B)),
        listOf(Color(0xFFFF3D7F), Color(0xFF7B2FF7)),
        listOf(Color(0xFFF7971E), Color(0xFFFF512F)),
    )

/** Titles that delete, block or remove something get the pink "danger" treatment. */
internal fun PlayerMenuAction.isVersaDestructive(): Boolean {
    val t = title.lowercase()
    return listOf("hapus", "remove", "delete", "dislike", "block", "blokir", "sembunyikan", "hide").any { it in t }
}

/** Cover + title, with an optional UPPERCASE eyebrow line and glass-circle header actions. */
@Composable
fun VersaMenuHeader(
    title: String,
    subtitle: String?,
    thumbnail: String?,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector? = null,
    eyebrow: String? = null,
    headerActions: List<PlayerMenuAction> = emptyList(),
) {
    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(76.dp)
                    .background(
                        Brush.radialGradient(listOf(VersaMenuLilac.copy(alpha = 0.35f), Color.Transparent)),
                        CircleShape,
                    ),
            )
            Box(
                Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(versaMenuTileGradients[0]))
                    .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbnail != null) {
                    AsyncImage(url = thumbnail, modifier = Modifier.fillMaxSize())
                } else {
                    fallbackIcon?.let {
                        Icon(it, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            eyebrow?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it.uppercase(),
                    color = VersaMenuLilac.copy(alpha = 0.85f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                title,
                color = VersaMenuCream,
                fontSize = 17.5.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    color = VersaMenuCream.copy(alpha = 0.55f),
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        headerActions.forEach { action ->
            Spacer(Modifier.width(8.dp))
            VersaPressable(
                onClick = action.onClick,
                enabled = action.enabled,
                pressedScale = 0.88f,
                modifier =
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(versaMenuGlassBorder, CircleShape),
            ) {
                Icon(
                    action.icon,
                    contentDescription = action.title,
                    tint = if (action.selected == true) VersaMenuPink else VersaMenuCream,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Small UPPERCASE section label ("Quick actions", "Playback", …). */
@Composable
fun VersaMenuCaption(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text.uppercase(),
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 8.dp),
        color = VersaMenuCream.copy(alpha = 0.5f),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.7.sp,
    )
}

/** Dark glass container: white fill at 7% with the 1 dp light border from the Versa system. */
@Composable
fun VersaGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.035f)),
                ),
            )
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))),
                RoundedCornerShape(24.dp),
            ),
        content = content,
    )
}

/** One action line: thin icon, label (+ optional description), and a lilac switch when it toggles. */
@Composable
fun VersaMenuRow(
    action: PlayerMenuAction,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 24.dp,
) {
    val danger = action.isVersaDestructive()
    Row(
        modifier
            .fillMaxWidth()
            .alpha(if (action.enabled) 1f else 0.4f)
            .combinedClickable(
                enabled = action.enabled,
                onClick = action.onClick,
                onLongClick = action.onLongClick,
            ).padding(horizontal = horizontalPadding, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            action.icon,
            contentDescription = null,
            tint = if (danger) VersaMenuPink else VersaMenuCream.copy(alpha = 0.8f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(
                action.title,
                color = if (danger) VersaMenuPink else VersaMenuCream,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            action.description?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    color = VersaMenuCream.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        action.selected?.let { VersaSwitch(it) }
    }
}

/** Glass card filled with action rows and hairline separators. */
@Composable
fun VersaMenuSection(
    actions: List<PlayerMenuAction>,
    modifier: Modifier = Modifier,
    caption: String? = null,
    header: (@Composable () -> Unit)? = null,
) {
    if (actions.isEmpty() && header == null) return
    Column(modifier.fillMaxWidth()) {
        caption?.takeIf { it.isNotBlank() }?.let { VersaMenuCaption(it) }
        VersaGlassCard {
            header?.let {
                it()
                if (actions.isNotEmpty()) VersaMenuDivider(start = 18.dp)
            }
            actions.forEachIndexed { index, action ->
                VersaMenuRow(action, horizontalPadding = 18.dp)
                if (index != actions.lastIndex) VersaMenuDivider()
            }
        }
    }
}

/** Hairline separator used between rows inside a Versa glass card. */
@Composable
fun VersaMenuDivider(start: Dp = 56.dp) {
    Box(
        Modifier
            .padding(start = start, end = 18.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.06f)),
    )
}

/** Row of round glass buttons with a short label under each (player menu, design B). */
@Composable
fun VersaMenuCircleActions(
    actions: List<PlayerMenuAction>,
    modifier: Modifier = Modifier,
) {
    if (actions.isEmpty()) return
    Row(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        actions.forEach { action ->
            val danger = action.isVersaDestructive()
            VersaPressable(
                onClick = action.onClick,
                enabled = action.enabled,
                pressedScale = 0.88f,
                onLongClick = action.onLongClick,
                modifier = Modifier.width(76.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth().alpha(if (action.enabled) 1f else 0.4f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(versaMenuGlassBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            action.icon,
                            contentDescription = action.title,
                            tint = if (danger) VersaMenuPink else if (action.selected == true) VersaMenuLilac else VersaMenuGlow,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        action.title,
                        color = if (danger) VersaMenuPink else VersaMenuCream.copy(alpha = 0.92f),
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Row of equal-width glass tiles with a glowing icon and a small label, for the main actions. */
@Composable
fun VersaMenuQuickActions(
    actions: List<PlayerMenuAction>,
    modifier: Modifier = Modifier,
) {
    if (actions.isEmpty()) return
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        actions.forEach { action ->
            val danger = action.isVersaDestructive()
            VersaPressable(
                onClick = action.onClick,
                enabled = action.enabled,
                pressedScale = 0.9f,
                onLongClick = action.onLongClick,
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .alpha(if (action.enabled) 1f else 0.4f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.035f)),
                            ),
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))),
                            RoundedCornerShape(20.dp),
                        )
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    if (danger) {
                                        listOf(VersaMenuPink.copy(alpha = 0.26f), VersaMenuPink.copy(alpha = 0.08f))
                                    } else {
                                        listOf(VersaMenuLilac.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f))
                                    },
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            action.icon,
                            contentDescription = null,
                            tint = if (danger) VersaMenuPink else VersaMenuGlow,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        action.title,
                        color = if (danger) VersaMenuPink else VersaMenuCream.copy(alpha = 0.92f),
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
