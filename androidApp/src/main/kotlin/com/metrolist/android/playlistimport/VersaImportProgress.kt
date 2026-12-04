package com.metrolist.android.playlistimport

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import kotlinx.coroutines.flow.MutableStateFlow

/** Versa: live import progress for the bottom glass card (the notification still shows too). */
object VersaImportProgress {
    data class State(
        val requestId: String,
        val title: String,
        val status: String,
        val current: Int,
        val total: Int?,
    )

    val state = MutableStateFlow<State?>(null)

    /** Time of the last scroll anywhere in the app; the card shrinks while the user scrolls. */
    val lastScrollAt = MutableStateFlow(0L)

    val scrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (state.value != null && available.y != 0f) lastScrollAt.value = System.currentTimeMillis()
                return Offset.Zero
            }
        }
}
