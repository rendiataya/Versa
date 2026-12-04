package com.metrolist.shared.playback

import com.metrolist.shared.settings.Settings

/**
 * Versa vocal awareness. The Android player measures, from the audio it actually plays, how much
 * every 20 ms sounds like a singing voice (centre-panned energy in the voice band) and hands it
 * to the lyrics through this source.
 */
interface VersaVocalSource {
    /**
     * Called every frame by the lyric clock with the real player position (ms); ties freshly played
     * audio to song time and returns the lyric correction in ms that lines the lyrics up with the
     * detected vocals, or null while it is not confident (then the user offset applies).
     */
    fun onFrame(positionMs: Long): Long?

    /** Milliseconds between [fromMs] and [toMs] (song time) that sounded like singing, or null without data. */
    fun singingMsBetween(
        fromMs: Long,
        toMs: Long,
    ): Long?
}

object VersaVocal {
    @kotlin.concurrent.Volatile
    var source: VersaVocalSource? = null

    /** Off by default only when the user turns it off in the lyrics menu. */
    val enabled: Boolean get() = Settings.shared.versaVocalSync

    fun autoOffset(positionMs: Long): Long? = if (enabled) source?.onFrame(positionMs) else null

    fun singingMsBetween(
        fromMs: Long,
        toMs: Long,
    ): Long? = if (enabled) source?.singingMsBetween(fromMs, toMs) else null
}
