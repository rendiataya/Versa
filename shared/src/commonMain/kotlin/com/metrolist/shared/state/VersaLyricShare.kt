package com.metrolist.shared.state

import kotlinx.coroutines.flow.MutableStateFlow

/** Lines picked in the lyrics, handed to the platform to draw the share card. */
data class VersaLyricShareRequest(
    val songId: String,
    val title: String,
    val artist: String,
    val artwork: String?,
    val lines: List<String>,
) {
    val link: String get() = "https://music.youtube.com/watch?v=$songId"
}

/** Versa lyric sharing: pick a connected block of lines in the lyrics, then share a 3:4 card. */
object VersaLyricShare {
    /** True while the lyrics view is in "pick lines" mode. */
    val picking = MutableStateFlow(false)

    /** Set by the Android app: draws the card and opens the share sheet. */
    var share: ((VersaLyricShareRequest) -> Unit)? = null

    /** Rough fit test for the 3:4 card: at most 8 lines and about 9 wrapped rows. */
    fun fits(lines: List<String>): Boolean {
        if (lines.size > 8) return false
        val rows = lines.sumOf { line -> ((line.sumOf { if (it.code >= 0x2E80) 2 else 1 } + 23) / 24).coerceAtLeast(1) }
        return rows <= 9
    }
}
