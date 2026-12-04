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
