package com.metrolist.shared.ui

import com.metrolist.shared.settings.Settings

/** Versa UI text: English by default, Bahasa Indonesia when the app language is set to it. */
fun vt(
    en: String,
    id: String,
): String = if (Settings.shared.appLanguage.startsWith("id", ignoreCase = true)) id else en
