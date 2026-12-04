package com.metrolist.shared.state

import com.metrolist.shared.model.LyricsEntry
import kotlinx.coroutines.flow.MutableStateFlow

/** Player actions the lyric island can trigger from outside the app. */
interface FloatingLyricsControls {
    fun togglePlayPause()

    fun next()

    fun previous()

    fun seekTo(positionMs: Long)

    fun toggleLike()
}

/** Hands the current song's lyrics, playback position and controls to the lyric island. */
object FloatingLyricsBridge {
    val lyrics = MutableStateFlow<List<LyricsEntry>>(emptyList())
    val isPlaying = MutableStateFlow(false)

    // Song shown in the island.
    val title = MutableStateFlow("")
    val artist = MutableStateFlow("")
    val artwork = MutableStateFlow<String?>(null)
    val durationMs = MutableStateFlow(0L)
    val isLiked = MutableStateFlow(false)

    var positionProvider: () -> Long = { 0L }
    var controls: FloatingLyricsControls? = null

    // Versa: the user's lyric offset for the current song (ms), same as the player uses.
    var lyricsOffsetProvider: () -> Long = { 0L }

    /** Lyric time: exactly the clock the player's lyrics use (live position + auto / user offset). */
    fun lyricClock(): Long {
        val p = positionProvider()
        return p + (com.metrolist.shared.playback.VersaVocal.autoOffset(p) ?: lyricsOffsetProvider())
    }

    private fun currentIndex(): Int {
        val entries = lyrics.value
        if (entries.isEmpty()) return -1
        val position = lyricClock()
        return entries.indexOfLast { it.time <= position && it.text.isSung() }
    }

    /** Text of the line being sung now, or null between lines / without synced lyrics. */
    fun currentLine(): String? = currentIndex().takeIf { it >= 0 }?.let { lyrics.value[it].text }

    /** The line after the current one, for the expanded island. */
    fun nextLine(): String? {
        val entries = lyrics.value
        val from = currentIndex() + 1
        return entries.drop(from.coerceAtLeast(0)).firstOrNull { it.text.isSung() }?.text
    }
}

/** Real words, not an empty line or a bare "♪" instrumental marker. */
private fun String.isSung(): Boolean = any { it.isLetterOrDigit() }
