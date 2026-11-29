package com.metrolist.shared.ui.settings

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/** Versa: settings rows are frosted glass on the black background instead of grey cards. */
fun ColorScheme.settingsRowContainerColor(pressed: Boolean = false): Color =
    onSurface.copy(alpha = if (pressed) 0.12f else 0.06f)
