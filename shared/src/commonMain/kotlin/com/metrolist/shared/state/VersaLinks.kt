package com.metrolist.shared.state

/** Versa share links, served by the GitHub Pages site rendiataya.github.io (opens the app when installed). */
object VersaLinks {
    const val HOST = "rendiataya.github.io"

    fun song(videoId: String): String = "https://$HOST/s/?v=$videoId"

    fun playlist(playlistId: String): String = "https://$HOST/p/?list=$playlistId"
}
