package com.metrolist.android.spotifyimport

/** Versa: set before opening the import screen from Profile so it jumps straight into Spotify. */
object VersaSpotifyLaunch {
    @Volatile var pending: Boolean = false
}
