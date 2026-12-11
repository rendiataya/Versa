package com.metrolist.shared.state

/** Versa share links, served by GitHub Pages of the Versa repo (docs/s, docs/p) on Versa's own domain. */
object VersaLinks {
    const val HOST = "versa.rendiataya.my.id"

    /** Links shared before the domain (GitHub Pages default host, under /Versa). */
    const val OLD_HOST = "rendiataya.github.io"

    fun song(videoId: String): String = "https://$HOST/s/?v=$videoId"

    fun playlist(playlistId: String): String = "https://$HOST/p/?list=$playlistId"
}
