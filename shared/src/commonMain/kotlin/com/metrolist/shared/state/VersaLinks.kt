package com.metrolist.shared.state

/** Versa share links, served by GitHub Pages of the Versa repo (docs/s, docs/p); the page hands off to the app. */
object VersaLinks {
    const val HOST = "rendiataya.github.io"

    fun song(videoId: String): String = "https://$HOST/Versa/s/?v=$videoId"

    fun playlist(playlistId: String): String = "https://$HOST/Versa/p/?list=$playlistId"
}
