package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Versa button icons: one family drawn on a 24-unit grid with a 1.75 rounded stroke. "Filled"
 * variants fill their closed shapes (selected tabs, the play button, a liked heart); line
 * variants are outline only. Tinting works as usual because everything is a single colour.
 */
internal object VersaLineIcons {
    // Shapes that may be filled; open strokes (search, shuffle, arrows…) never fill.
    private val shapes =
        mapOf(
            "home" to "M4 10.5L12 4l8 6.5V19a1.5 1.5 0 0 1-1.5 1.5H15v-6H9v6H5.5A1.5 1.5 0 0 1 4 19z",
            "library" to
                "M5.5 4h1A1.5 1.5 0 0 1 8 5.5v13A1.5 1.5 0 0 1 6.5 20h-1A1.5 1.5 0 0 1 4 18.5v-13A1.5 1.5 0 0 1 5.5 4z" +
                "M11.5 4h1A1.5 1.5 0 0 1 14 5.5v13a1.5 1.5 0 0 1-1.5 1.5h-1a1.5 1.5 0 0 1-1.5-1.5v-13A1.5 1.5 0 0 1 11.5 4z" +
                "M15.7 5.9l2-.5a1.4 1.4 0 0 1 1.7 1l2.8 11.6a1.4 1.4 0 0 1-1 1.7l-2 .5a1.4 1.4 0 0 1-1.7-1L14.7 7.6a1.4 1.4 0 0 1 1-1.7z",
            "person" to "M16 8.5a4 4 0 1 1-8 0a4 4 0 1 1 8 0zM4.5 20a7.5 7.5 0 0 1 15 0z",
            "play" to "M8 5.5v13a1 1 0 0 0 1.5.86l10.4-6.5a1 1 0 0 0 0-1.72L9.5 4.64A1 1 0 0 0 8 5.5z",
            "pause" to
                "M7.9 5h1.2a1.4 1.4 0 0 1 1.4 1.4v11.2a1.4 1.4 0 0 1-1.4 1.4H7.9a1.4 1.4 0 0 1-1.4-1.4V6.4A1.4 1.4 0 0 1 7.9 5z" +
                "M14.9 5h1.2a1.4 1.4 0 0 1 1.4 1.4v11.2a1.4 1.4 0 0 1-1.4 1.4h-1.2a1.4 1.4 0 0 1-1.4-1.4V6.4A1.4 1.4 0 0 1 14.9 5z",
            "next" to "M5 6.2v11.6a.9.9 0 0 0 1.4.74l8.4-5.8a.9.9 0 0 0 0-1.48L6.4 5.46A.9.9 0 0 0 5 6.2zM18.3 5v14",
            "prev" to "M19 6.2v11.6a.9.9 0 0 1-1.4.74l-8.4-5.8a.9.9 0 0 1 0-1.48l8.4-5.8A.9.9 0 0 1 19 6.2zM5.7 5v14",
            "heart" to "M12 20s-7.5-4.6-7.5-10A4.2 4.2 0 0 1 12 7.3A4.2 4.2 0 0 1 19.5 10C19.5 15.4 12 20 12 20z",
            "lyrics" to "M5 5.5h11a3 3 0 0 1 3 3v6a3 3 0 0 1-3 3h-6l-4 3v-3H5zM8.5 10h7M8.5 13.5h4.5",
            "moreH" to "M7.2 12a1.7 1.7 0 1 1-3.4 0a1.7 1.7 0 1 1 3.4 0zM13.7 12a1.7 1.7 0 1 1-3.4 0a1.7 1.7 0 1 1 3.4 0zM20.2 12a1.7 1.7 0 1 1-3.4 0a1.7 1.7 0 1 1 3.4 0z",
            "moreV" to "M13.7 5.5a1.7 1.7 0 1 1-3.4 0a1.7 1.7 0 1 1 3.4 0zM13.7 12a1.7 1.7 0 1 1-3.4 0a1.7 1.7 0 1 1 3.4 0zM13.7 18.5a1.7 1.7 0 1 1-3.4 0a1.7 1.7 0 1 1 3.4 0z",
        )
    private val lines =
        mapOf(
            "mic" to "M12 3.5a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0v-5a3 3 0 0 1 3-3zM5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21",
            "lock" to "M7.5 11V8a4.5 4.5 0 0 1 9 0v3M6.5 11h11a1 1 0 0 1 1 1v7a1 1 0 0 1-1 1h-11a1 1 0 0 1-1-1v-7a1 1 0 0 1 1-1z",
            "search" to "M17.5 11a6.5 6.5 0 1 1-13 0a6.5 6.5 0 1 1 13 0zM16 16l4 4",
            "shuffle" to "M4 7h3.5c4.5 0 4.5 10 9 10H20M20 17l-2.5-2.5M20 17l-2.5 2.5M4 17h3.5c1.6 0 2.6-1.3 3.4-3M20 7h-3.5c-1.6 0-2.6 1.3-3.4 3M20 7l-2.5-2.5M20 7l-2.5 2.5",
            "repeat" to "M5 12V9.5A2.5 2.5 0 0 1 7.5 7H19M19 7l-2.5-2.5M19 7l-2.5 2.5M19 12v2.5a2.5 2.5 0 0 1-2.5 2.5H5M5 17l2.5 2.5M5 17l2.5-2.5",
            "repeatOne" to "M5 12V9.5A2.5 2.5 0 0 1 7.5 7H19M19 7l-2.5-2.5M19 7l-2.5 2.5M19 12v2.5a2.5 2.5 0 0 1-2.5 2.5H5M5 17l2.5 2.5M5 17l2.5-2.5M11.2 10.4l1.1-.7v4.6",
            "download" to "M12 4v11M12 15l-4.5-4.5M12 15l4.5-4.5M5 19.5h14",
            "settings" to "M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0zM12 3.5v2.2M12 18.3v2.2M3.5 12h2.2M18.3 12h2.2M6 6l1.6 1.6M16.4 16.4L18 18M6 18l1.6-1.6M16.4 7.6L18 6",
            "history" to "M4.2 12a7.8 7.8 0 1 0 2.3-5.5M4 4v3.8h3.8M12 8v4.3l2.9 1.9",
            "close" to "M6.5 6.5l11 11M17.5 6.5l-11 11",
            "add" to "M12 5v14M5 12h14",
            "check" to "M5 12.5l4.5 4.5L19 7.5",
            "chevronRight" to "M9.5 6l6 6-6 6",
            "chevronDown" to "M6 9.5l6 6 6-6",
            "delete" to "M5 7h14M9.5 7V5.5A1.5 1.5 0 0 1 11 4h2a1.5 1.5 0 0 1 1.5 1.5V7M7 7l.8 11.5A1.6 1.6 0 0 0 9.4 20h5.2a1.6 1.6 0 0 0 1.6-1.5L17 7M10.2 10.5v6M13.8 10.5v6",
            "share" to "M18.5 7.5a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0zM10.5 12a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0zM18.5 16.5a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0zM10.3 10.8l3.4-2.1M10.3 13.2l3.4 2.1",
            "radio" to "M13.6 12a1.6 1.6 0 1 1-3.2 0a1.6 1.6 0 1 1 3.2 0zM8.3 8.3a5.2 5.2 0 0 0 0 7.4M15.7 8.3a5.2 5.2 0 0 1 0 7.4M5.5 5.5a9.2 9.2 0 0 0 0 13M18.5 5.5a9.2 9.2 0 0 1 0 13",
            "playlistAdd" to "M4.5 6.5h11M4.5 11h11M4.5 15.5h6.5M17.5 13.5v6M14.5 16.5h6",
            "volume" to "M4.5 9.5h3l4.5-4v13l-4.5-4h-3zM15.5 9a4 4 0 0 1 0 6M18 6.5a7.5 7.5 0 0 1 0 11",
            "timer" to "M19.5 14.2A7.8 7.8 0 1 1 9.8 4.5a6.3 6.3 0 0 0 9.7 9.7z",
            "album" to "M20 12a8 8 0 1 1-16 0a8 8 0 1 1 16 0zM14 12a2 2 0 1 1-4 0a2 2 0 1 1 4 0z",
            "info" to "M20 12a8 8 0 1 1-16 0a8 8 0 1 1 16 0zM12 11v5M12 8h.01",
            "equalizer" to "M6 20v-6M6 10V4M12 20v-9M12 7V4M18 20v-4M18 12V4M4 14h4M10 7h4M16 12h4",
            "speed" to "M4 17a8 8 0 1 1 16 0M12 17l4-5",
            "groups" to "M12.5 8.5a3 3 0 1 1-6 0a3 3 0 1 1 6 0zM3.5 19a6 6 0 0 1 12 0M15.5 5.8a3 3 0 0 1 0 5.4M17.5 14a6 6 0 0 1 3 5",
            "dislike" to "M7.5 4.5v9M7.5 13.5l3.5 6a2 2 0 0 0 2.4-2.3l-.7-3.2h5a2 2 0 0 0 2-2.3l-1-5.5a2 2 0 0 0-2-1.7H7.5M4.5 4.5h3v9h-3z",
            "block" to "M20 12a8 8 0 1 1-16 0a8 8 0 1 1 16 0zM6.4 6.4l11.2 11.2",
            "downloaded" to "M20 12a8 8 0 1 1-16 0a8 8 0 1 1 16 0zM8.5 12.3l2.4 2.4 4.6-4.9",
            "queue" to "M4.5 6.5h11M4.5 11h11M4.5 15.5h6M17 18.5a2 2 0 1 1-4 0a2 2 0 1 1 4 0zM17 18.5V10l3 1",
            "tune" to "M4 7h11M19 7h1M4 17h3M11 17h9M19 7a2 2 0 1 1-4 0a2 2 0 1 1 4 0zM11 17a2 2 0 1 1-4 0a2 2 0 1 1 4 0z",
            "stats" to "M4 19.5h16M4 15l4.5-4.5 3.5 3 7-7M15 6.5h4v4",
            "link" to "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1",
            "prism" to "M12 4l7.5 13.5h-15zM3 11.5h6M15 14l6-2.5M15.5 16l5.5 1",
            "palette" to "M12 4a8 8 0 0 0 0 16c1.2 0 1.8-.8 1.8-1.7 0-1.4-1.3-1.6-1.3-2.8 0-.9.7-1.5 1.6-1.5H16a4 4 0 0 0 4-4C20 6.9 16.4 4 12 4zM8 11.5h.01M10 8h.01M14.5 8h.01",
            "headphones" to "M4.5 16v-3.5a7.5 7.5 0 0 1 15 0V16M4.5 15h2a1.5 1.5 0 0 1 1.5 1.5v2A1.5 1.5 0 0 1 6.5 20h-.5a1.5 1.5 0 0 1-1.5-1.5zM19.5 15h-2a1.5 1.5 0 0 0-1.5 1.5v2a1.5 1.5 0 0 0 1.5 1.5h.5a1.5 1.5 0 0 0 1.5-1.5z",
            "language" to "M20 12a8 8 0 1 1-16 0a8 8 0 1 1 16 0zM4 12h16M12 4c2.2 2.3 3.2 5 3.2 8s-1 5.7-3.2 8c-2.2-2.3-3.2-5-3.2-8s1-5.7 3.2-8z",
            "translate" to "M4 6h9M8.5 4v2M6 6c.5 3 2.5 5.5 5.5 7M11 6c-.8 3.5-3 6-6.5 7.5M13 20l3.5-8 3.5 8M14.2 17.5h4.6",
            "shield" to "M12 3.8l7 2.7v5c0 4.4-3 7.6-7 8.9-4-1.3-7-4.5-7-8.9v-5zM9 12l2.2 2.2L15.2 10",
            "storage" to "M5 6.5c0-1.4 3.1-2.5 7-2.5s7 1.1 7 2.5-3.1 2.5-7 2.5-7-1.1-7-2.5zM5 6.5v11c0 1.4 3.1 2.5 7 2.5s7-1.1 7-2.5v-11M5 12c0 1.4 3.1 2.5 7 2.5s7-1.1 7-2.5",
            "backup" to "M7.5 18.5H7a4 4 0 0 1-.6-8A5.5 5.5 0 0 1 17 9a3.8 3.8 0 0 1 .5 7.5M12 20v-7M12 13l-3 3M12 13l3 3",
            "account" to "M20 12a8 8 0 1 1-16 0a8 8 0 1 1 16 0zM14.8 10a2.8 2.8 0 1 1-5.6 0a2.8 2.8 0 1 1 5.6 0zM7 17.8a6.5 6.5 0 0 1 10 0",
            "update" to "M19.5 12a7.5 7.5 0 0 1-13.2 4.9M4.5 12a7.5 7.5 0 0 1 13.2-4.9M18 3.8v3.6h-3.6M6 20.2v-3.6h3.6",
            "eye" to "M3.5 12S6.5 6 12 6s8.5 6 8.5 6-3 6-8.5 6-8.5-6-8.5-6zM14.5 12a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0z",
            "eyeOff" to "M9.9 6.3A8 8 0 0 1 12 6c5.5 0 8.5 6 8.5 6a14 14 0 0 1-2.3 3M6.4 7.5C4.5 9 3.5 12 3.5 12s3 6 8.5 6a7.8 7.8 0 0 0 3.7-.9M4.5 4.5l15 15M10.2 10.3a2.5 2.5 0 0 0 3.5 3.5",
            "image" to "M6 5h12a1.5 1.5 0 0 1 1.5 1.5v11A1.5 1.5 0 0 1 18 19H6a1.5 1.5 0 0 1-1.5-1.5v-11A1.5 1.5 0 0 1 6 5zM4.5 16l4.5-4.5 4 4 2.5-2.5 4 4M16.5 9h.01",
            "note" to "M9 17.5a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0zM9 17.5V6l10-2v11M19 15a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0z",
            "replay" to "M4.5 12a7.5 7.5 0 1 0 2.2-5.3M4.5 4v3.5H8M10.5 9.5v5l4-2.5z",
            "copy" to "M9 9h9a1.5 1.5 0 0 1 1.5 1.5v8A1.5 1.5 0 0 1 18 20H9a1.5 1.5 0 0 1-1.5-1.5v-8A1.5 1.5 0 0 1 9 9zM15.5 9V6a1.5 1.5 0 0 0-1.5-1.5H6A1.5 1.5 0 0 0 4.5 6v8A1.5 1.5 0 0 0 6 15.5h1.5",
            "warning" to "M12 4.5l8.5 14.5h-17zM12 10v4M12 16.5h.01",
            "tree" to "M5 4.5h5v4H5zM14 10h5v4h-5zM14 16.5h5v4h-5zM7.5 8.5V18.5H14M7.5 12H14",
            "addLink" to "M10 14a4 4 0 0 0 5.7 0l1.5-1.5M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1M18 3.5v5M15.5 6h5",
            "discover" to "M12 4l1.8 5.2L19 11l-5.2 1.8L12 18l-1.8-5.2L5 11l5.2-1.8zM18 16l.7 1.8 1.8.7-1.8.7L18 21l-.7-1.8-1.8-.7 1.8-.7z",
        )

    /** [filled] fills closed shapes (dots always fill so they stay visible). */
    fun icon(
        key: String,
        filled: Boolean,
        name: String = key,
    ): ImageVector {
        val shape = shapes[key]
        val data = shape ?: lines.getValue(key)
        val fill = shape != null && (filled || key == "moreH" || key == "moreV")
        return ImageVector
            .Builder(
                name = "Versa.$name",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                addPath(
                    pathData = PathParser().parsePathString(data).toNodes(),
                    fill = if (fill) SolidColor(Color.Black) else null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.75f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }.build()
    }
}

/** Public Versa line icons for menus that need shapes beyond the centrally mapped MetrolistIcons. */
object VersaIcons {
    val Radio by lazy { VersaLineIcons.icon("radio", false) }
    val PlaylistAdd by lazy { VersaLineIcons.icon("playlistAdd", false) }
    val Share by lazy { VersaLineIcons.icon("share", false) }
    val Download by lazy { VersaLineIcons.icon("download", false) }
    val Downloaded by lazy { VersaLineIcons.icon("downloaded", false) }
    val Volume by lazy { VersaLineIcons.icon("volume", false) }
    val Timer by lazy { VersaLineIcons.icon("timer", false) }
    val Person by lazy { VersaLineIcons.icon("person", false) }
    val Album by lazy { VersaLineIcons.icon("album", false) }
    val Info by lazy { VersaLineIcons.icon("info", false) }
    val Equalizer by lazy { VersaLineIcons.icon("equalizer", false) }
    val Speed by lazy { VersaLineIcons.icon("speed", false) }
    val Groups by lazy { VersaLineIcons.icon("groups", false) }
    val Dislike by lazy { VersaLineIcons.icon("dislike", false) }
    val Block by lazy { VersaLineIcons.icon("block", false) }
    val Queue by lazy { VersaLineIcons.icon("queue", false) }
    val Tune by lazy { VersaLineIcons.icon("tune", false) }
    val Heart by lazy { VersaLineIcons.icon("heart", false) }
    val HeartFilled by lazy { VersaLineIcons.icon("heart", true) }
}

/** Settings / Profile icons (design "Versa icons — one line, everywhere"). */
object VersaSettingsIcons {
    val History by lazy { VersaLineIcons.icon("history", false) }
    val Stats by lazy { VersaLineIcons.icon("stats", false) }
    val Link by lazy { VersaLineIcons.icon("link", false) }
    val Prism by lazy { VersaLineIcons.icon("prism", false) }
    val Settings by lazy { VersaLineIcons.icon("settings", false) }
    val Info by lazy { VersaLineIcons.icon("info", false) }
    val Palette by lazy { VersaLineIcons.icon("palette", false) }
    val Play by lazy { VersaLineIcons.icon("play", false) }
    val Headphones by lazy { VersaLineIcons.icon("headphones", false) }
    val Lyrics by lazy { VersaLineIcons.icon("lyrics", false) }
    val Language by lazy { VersaLineIcons.icon("language", false) }
    val Translate by lazy { VersaLineIcons.icon("translate", false) }
    val Discover by lazy { VersaLineIcons.icon("discover", false) }
    val Shield by lazy { VersaLineIcons.icon("shield", false) }
    val Storage by lazy { VersaLineIcons.icon("storage", false) }
    val Backup by lazy { VersaLineIcons.icon("backup", false) }
    val Download by lazy { VersaLineIcons.icon("download", false) }
    val Groups by lazy { VersaLineIcons.icon("groups", false) }
    val Account by lazy { VersaLineIcons.icon("account", false) }
    val Update by lazy { VersaLineIcons.icon("update", false) }
    val Tune by lazy { VersaLineIcons.icon("tune", false) }
    val Speed by lazy { VersaLineIcons.icon("speed", false) }
    val Eye by lazy { VersaLineIcons.icon("eye", false) }
    val EyeOff by lazy { VersaLineIcons.icon("eyeOff", false) }
    val Block by lazy { VersaLineIcons.icon("block", false) }
    val Image by lazy { VersaLineIcons.icon("image", false) }
    val Music by lazy { VersaLineIcons.icon("note", false) }
    val Replay by lazy { VersaLineIcons.icon("replay", false) }
    val Copy by lazy { VersaLineIcons.icon("copy", false) }
    val AddLink by lazy { VersaLineIcons.icon("addLink", false) }
    val Tree by lazy { VersaLineIcons.icon("tree", false) }
    val Warning by lazy { VersaLineIcons.icon("warning", false) }
    val Delete by lazy { VersaLineIcons.icon("delete", false) }
}
