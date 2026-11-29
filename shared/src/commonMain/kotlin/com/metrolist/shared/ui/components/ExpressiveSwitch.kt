/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons

@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = rememberMetrolistHaptics()
    Switch(
        checked = checked,
        onCheckedChange =
            onCheckedChange?.let { onChange ->
                { value ->
                    haptics.toggle(value)
                    onChange(value)
                }
            },
        modifier = modifier,
        enabled = enabled,
        // Versa: lilac track, white thumb, no icons — same as the design's settings switch.
        colors =
            SwitchDefaults.colors(
                checkedTrackColor = androidx.compose.ui.graphics.Color(0xFFC9B8FF),
                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                checkedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                uncheckedTrackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.15f),
                uncheckedThumbColor = androidx.compose.ui.graphics.Color.White,
                uncheckedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
            ),
    )
}
