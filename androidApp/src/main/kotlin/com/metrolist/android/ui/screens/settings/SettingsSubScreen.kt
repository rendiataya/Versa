/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.ui.screens.settings

import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.beta_tag
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.components.singleLineMarquee
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.settings.LocalSettingsPageHasTopBar
import com.metrolist.shared.ui.settings.rememberSettingsPageScrollBehavior
import com.metrolist.shared.ui.tv.tvFocusHighlight
import com.metrolist.shared.ui.utils.segmentedGroupShape
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSubScreen(
    title: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    floatingActionButton: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    persistentHeader: @Composable () -> Unit = {},
    contentScrollable: Boolean = true,
    compactTopBar: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scrollBehavior = rememberSettingsPageScrollBehavior(compactTopBar)
    val miniPlayerInset = LocalMiniPlayerBottomInset.current

    Scaffold(
        modifier = scrollBehavior?.let { modifier.nestedScroll(it.nestedScrollConnection) } ?: modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            if (LocalSettingsPageHasTopBar.current) {
                Row(content = actions)
            } else {
                // Versa: glass back circle + actions on black; the big title sits in the content.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF08080A).copy(alpha = 0.92f))
                        .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    com.metrolist.android.ui.screens.VersaGlassCircle(MetrolistIcons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.back), onNavigateBack)
                    Spacer(Modifier.weight(1f))
                    actions()
                }
            }
        },
        containerColor = Color(0xFF08080A),
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = miniPlayerInset)) {
                floatingActionButton()
            }
        },
    ) { paddingValues ->
        Column(
            Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x597B2FF7), Color.Transparent), center = androidx.compose.ui.geometry.Offset.Zero, radius = 1000f))
                .padding(paddingValues),
        ) {
            if (!compactTopBar && !LocalSettingsPageHasTopBar.current) {
                Text(
                    "$title.",
                    color = VCream,
                    fontSize = 34.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp,
                    modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 6.dp),
                )
            }
            persistentHeader()
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .then(
                            if (contentScrollable) {
                                Modifier.verticalScroll(rememberScrollState()).padding(bottom = miniPlayerInset)
                            } else {
                                Modifier.padding(bottom = miniPlayerInset)
                            },
                        ).focusGroup()
                        .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
fun SettingsSubScreenGroup(
    title: String? = null,
    description: String? = null,
    isBeta: Boolean = false,
    titleColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().focusGroup(),
    ) {
        title?.let {
            Text(
                text = (if (isBeta) "$it ${stringResource(Res.string.beta_tag)}" else it).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.5.sp),
                color = VCream.copy(alpha = 0.55f),
                modifier =
                    Modifier.padding(
                        bottom = if (description == null) 10.dp else 4.dp,
                        start = 22.dp,
                        end = 32.dp,
                    ),
            )
        }

        description?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = VCream.copy(alpha = 0.55f),
                modifier =
                    Modifier.padding(
                        bottom = 12.dp,
                        start = 16.dp,
                        end = 24.dp,
                    ),
            )
        }

        content()
    }
}

@Composable
fun SettingsSubScreenGroup(
    title: String? = null,
    description: String? = null,
    isBeta: Boolean = false,
    titleColor: Color = MaterialTheme.colorScheme.primary,
    items: List<SettingsSubScreenItem>,
) {
    SettingsSubScreenGroup(
        title = title,
        description = description,
        isBeta = isBeta,
        titleColor = titleColor,
    ) {
        if (items.isNotEmpty()) {
            Column(
                modifier =
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
            ) {
                items.forEachIndexed { index, item ->
                    if (index > 0) Box(Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
                    SettingsSubScreenItemRow(
                        inCard = true,
                        item = item,
                        isFirst = index == 0,
                        isLast = index == items.lastIndex,
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun SettingsSubScreenItemRow(
    item: SettingsSubScreenItem,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    inCard: Boolean = false,
) {
    val isTv = LocalIsTv.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = if (inCard) RoundedCornerShape(0.dp) else RoundedCornerShape(24.dp)
    val backgroundColor by animateColorAsState(
        targetValue =
            if (isPressed) {
                Color.White.copy(alpha = 0.08f)
            } else if (inCard) {
                Color.Transparent
            } else {
                Color.White.copy(alpha = 0.06f)
            },
        label = "backgroundColor",
    )

    Box(item.modifier) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusProperties { canFocus = item.enabled && item.onClick != null }
                    .padding(horizontal = if (inCard) 0.dp else 16.dp)
                    .clip(shape)
                    .background(
                        color = backgroundColor,
                        shape = shape,
                    ).tvFocusHighlight(shape)
                    .then(
                        if (item.checked != null) {
                            Modifier.toggleable(
                                value = item.checked,
                                enabled = item.enabled && item.onClick != null,
                                role = Role.Switch,
                                interactionSource = interactionSource,
                                indication = LocalIndication.current,
                                onValueChange = { item.onClick?.invoke() },
                            )
                        } else {
                            Modifier.clickable(
                                interactionSource = interactionSource,
                                indication = LocalIndication.current,
                                enabled = item.enabled && item.onClick != null,
                                onClick = { item.onClick?.invoke() },
                            )
                        },
                    ).padding(
                        horizontal = 16.dp,
                        vertical = 16.dp,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item.icon?.let { icon ->
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = item.iconTint.takeOrElse { VCream },
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = if (item.isBeta) "${item.title} ${stringResource(Res.string.beta_tag)}" else item.title,
                    style =
                        MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                            letterSpacing = 0.15.sp,
                            color =
                                if (!item.enabled) {
                                    VCream.copy(alpha = 0.38f)
                                } else {
                                    VCream
                                },
                        ),
                    maxLines = if (item.wrapTitle) Int.MAX_VALUE else 1,
                    modifier = if (item.wrapTitle) Modifier else Modifier.singleLineMarquee(),
                )

                item.description?.let { desc ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = desc,
                        style =
                            MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.W400,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                letterSpacing = 0.4.sp,
                                color =
                                    if (!item.enabled) {
                                        VCream.copy(alpha = 0.2f)
                                    } else {
                                        VCream.copy(alpha = 0.55f)
                                    },
                            ),
                    )
                }
            }

            item.trailingContent?.let { trailing ->
                Spacer(modifier = Modifier.width(8.dp))
                CompositionLocalProvider(LocalSettingsRowIsTv provides isTv) { trailing() }
            }
        }
        item.menuContent?.invoke(this)
    }
}

private val VCream = Color(0xFFF4F3EE)

internal val LocalSettingsRowIsTv = staticCompositionLocalOf { false }

data class SettingsSubScreenItem(
    val title: String,
    val description: String? = null,
    val icon: ImageVector? = null,
    val iconTint: Color = Color.Unspecified,
    val trailingContent: (@Composable () -> Unit)? = null,
    val enabled: Boolean = true,
    val isBeta: Boolean = false,
    val checked: Boolean? = null,
    val onClick: (() -> Unit)? = null,
    val modifier: Modifier = Modifier,
    val menuContent: (@Composable BoxScope.() -> Unit)? = null,
    val wrapTitle: Boolean = false,
)
