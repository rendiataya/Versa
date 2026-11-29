@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.selection

import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.deselect_all
import com.metrolist.shared.generated.resources.menu
import com.metrolist.shared.generated.resources.n_selected
import com.metrolist.shared.generated.resources.select_all
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.navigationPopupSource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The one selection top bar used by every screen: close (X), "N selected", a select-all
 * checkbox and the three-dots button that opens the screen's selection menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopBar(
    count: Int,
    allSelected: Boolean,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    moreEnabled: Boolean = count > 0,
    showSelectAll: Boolean = true,
    showClose: Boolean = true,
) {
    val selectedLabel = pluralStringResource(Res.plurals.n_selected, count, count)
    val selectAllChecked = allSelected && count > 0
    val selectAllLabel = stringResource(if (selectAllChecked) Res.string.deselect_all else Res.string.select_all)
    // Versa: glass circles, big count, lilac select-all tick.
    val cream = androidx.compose.ui.graphics.Color(0xFFF4F3EE)
    val glass = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f)
    val border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f))
    androidx.compose.foundation.layout.Row(
        modifier
            .fillMaxWidth()
            .background(androidx.compose.ui.graphics.Color(0xFF08080A))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showClose) {
            androidx.compose.foundation.layout.Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(glass)
                    .border(border, CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { Icon(MetrolistIcons.Filled.Close, contentDescription = stringResource(Res.string.cancel), tint = cream, modifier = Modifier.size(20.dp)) }
            androidx.compose.foundation.layout.Spacer(Modifier.width(12.dp))
        }
        Text(
            text = selectedLabel,
            color = cream,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (showSelectAll) {
            androidx.compose.foundation.layout.Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSelectAll)
                    .semantics(mergeDescendants = true) { contentDescription = selectAllLabel },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .then(
                            if (selectAllChecked) {
                                Modifier.background(androidx.compose.ui.graphics.Color(0xFFC9B8FF))
                            } else {
                                Modifier.border(1.5.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.3f), CircleShape)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selectAllChecked) {
                        Icon(MetrolistIcons.Filled.Check, contentDescription = null, tint = androidx.compose.ui.graphics.Color(0xFF08080A), modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
        androidx.compose.foundation.layout.Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(glass)
                .border(border, CircleShape)
                .navigationPopupSource()
                .clickable(enabled = moreEnabled, onClick = onMore),
            contentAlignment = Alignment.Center,
        ) { Icon(MetrolistIcons.Filled.MoreHoriz, contentDescription = stringResource(Res.string.menu), tint = cream.copy(alpha = if (moreEnabled) 1f else 0.4f), modifier = Modifier.size(20.dp)) }
    }
}
