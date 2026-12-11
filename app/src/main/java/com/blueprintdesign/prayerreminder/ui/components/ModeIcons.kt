package com.blueprintdesign.prayerreminder.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp
import com.blueprintdesign.prayerreminder.domain.model.ReminderMode

/** Simple, custom mode glyphs on a 24×24 grid: bell, vibrate, bell + vibrate, bell-off. */
object ModeIcons {
    private const val BELL =
        "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.9,2 2,2zM18,16v-5c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5" +
            "s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"
    private const val PHONE =
        "M16.5,3h-9C6.67,3 6,3.67 6,4.5v15c0,0.83 0.67,1.5 1.5,1.5h9c0.83,0 1.5,-0.67 1.5,-1.5v-15c0,-0.83 -0.67,-1.5 -1.5,-1.5z" +
            "M16,19H8V5h8v14z"
    private const val WAVES = "M0.5,9h1.6v6H0.5zM3.2,7h1.6v10H3.2zM19.2,7h1.6v10h-1.6zM21.9,9h1.6v6h-1.6z"
    private const val SLASH = "M3.3,4.7l1.4,-1.4l16,16l-1.4,1.4z"

    private fun icon(name: String, build: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(build).build()

    private fun ImageVector.Builder.fill(pathData: String) =
        addPath(addPathNodes(pathData), fill = SolidColor(Color.Black))

    val Bell: ImageVector = icon("ModeBell") { fill(BELL) }

    val Vibrate: ImageVector = icon("ModeVibrate") {
        fill(PHONE)
        fill(WAVES)
    }

    val BellVibrate: ImageVector = icon("ModeBellVibrate") {
        group(scaleX = 0.72f, scaleY = 0.72f, pivotX = 12f, pivotY = 12f) { fill(BELL) }
        fill(WAVES)
    }

    val BellOff: ImageVector = icon("ModeBellOff") {
        group(scaleX = 0.86f, scaleY = 0.86f, pivotX = 12f, pivotY = 12f) { fill(BELL) }
        fill(SLASH)
    }

    fun forMode(mode: ReminderMode): ImageVector = when (mode) {
        ReminderMode.RING_VIBRATE -> BellVibrate
        ReminderMode.RING -> Bell
        ReminderMode.VIBRATE -> Vibrate
        ReminderMode.SILENT -> BellOff
    }
}
