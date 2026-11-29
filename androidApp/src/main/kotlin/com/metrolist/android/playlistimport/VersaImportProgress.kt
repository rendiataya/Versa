package com.metrolist.android.playlistimport

import kotlinx.coroutines.flow.MutableStateFlow

/** Versa: live import progress for the in-app glass card (the notification still shows too). */
object VersaImportProgress {
    data class State(
        val title: String,
        val status: String,
        val current: Int,
        val total: Int?,
    )

    val state = MutableStateFlow<State?>(null)
}
