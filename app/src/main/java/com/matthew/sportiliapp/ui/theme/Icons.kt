package com.matthew.sportiliapp.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Dumbbell for the Scheda tab; drawn here to avoid the large extended icon library. */
val DumbbellIcon: ImageVector = ImageVector.Builder("Dumbbell", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
        moveTo(6.5f, 6.5f); lineTo(6.5f, 17.5f)
        moveTo(17.5f, 6.5f); lineTo(17.5f, 17.5f)
        moveTo(3.5f, 9.5f); lineTo(3.5f, 14.5f)
        moveTo(20.5f, 9.5f); lineTo(20.5f, 14.5f)
        moveTo(6.5f, 12f); lineTo(17.5f, 12f)
    }
}.build()

/** Plain minus for steppers (not in the core icon set). */
val MinusIcon: ImageVector = ImageVector.Builder("Minus", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
        moveTo(5f, 12f); lineTo(19f, 12f)
    }
}.build()

/** Two overlapping sheets, for "Copia". */
val CopyIcon: ImageVector = ImageVector.Builder("Copy", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
        moveTo(9f, 9f); lineTo(20f, 9f); lineTo(20f, 20f); lineTo(9f, 20f); close()
        moveTo(15f, 9f); lineTo(15f, 4f); lineTo(4f, 4f); lineTo(4f, 15f); lineTo(9f, 15f)
    }
}.build()

/** Flag, for "Segnala un problema". */
val FlagIcon: ImageVector = ImageVector.Builder("Flag", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
        moveTo(5f, 21f); lineTo(5f, 4f); lineTo(17f, 4f); lineTo(15f, 8f); lineTo(17f, 12f); lineTo(5f, 12f)
    }
}.build()

/** Pause bars for the rest timer. */
val PauseIcon: ImageVector = ImageVector.Builder("Pause", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round) {
        moveTo(8f, 5f); lineTo(8f, 19f)
        moveTo(16f, 5f); lineTo(16f, 19f)
    }
}.build()

/** Builds a 24dp stroke icon from SVG path data, matching the proposal's line icons. */
private fun strokeIcon(name: String, vararg paths: String, width: Float = 2f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        paths.forEach {
            addPath(
                pathData = addPathNodes(it),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
    }.build()

val DownloadIcon: ImageVector = strokeIcon("Download", "M12 4v11M7 10l5 5 5-5M5 20h14")
val KeyIcon: ImageVector = strokeIcon("Key", "M4 15a4 4 0 1 0 8 0a4 4 0 1 0 -8 0", "M11 12l8-8M16 7l3 3")
val RefreshLineIcon: ImageVector = strokeIcon("Refresh", "M20 12a8 8 0 1 1-2.3-5.7M20 4v4h-4")
val TimerIcon: ImageVector = strokeIcon("Timer", "M4 13a8 8 0 1 0 16 0a8 8 0 1 0 -16 0", "M12 9v4l2.5 2M10 2h4")
val ImagePlaceholderIcon: ImageVector = strokeIcon("Image", "M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2z", "M3 16l5-5 4 4 3-3 6 6", width = 1.6f)
val NoteIcon: ImageVector = strokeIcon("Note", "M4 5h16v11H9l-5 4z")
val EditLineIcon: ImageVector = strokeIcon("Edit", "M4 20h4L19 9l-4-4L4 16z")
val PinIcon: ImageVector = strokeIcon("Pin", "M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11z", "M9.5 10a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0")
val PhoneLineIcon: ImageVector = strokeIcon("Phone", "M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z")
val LinkIcon: ImageVector = strokeIcon("Link", "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1")
val LogoutIcon: ImageVector = strokeIcon("Logout", "M15 4h4v16h-4M10 8l-4 4 4 4M6 12h10")
val ChevronRightIcon: ImageVector = strokeIcon("ChevronRight", "M9 5l7 7-7 7")
val ChevronDownIcon: ImageVector = strokeIcon("ChevronDown", "M6 9l6 6 6-6")
val BellLineIcon: ImageVector = strokeIcon("Bell", "M6 16V11a6 6 0 0 1 12 0v5l2 2H4z", "M10 20a2 2 0 0 0 4 0")
val PlayIcon: ImageVector = strokeIcon("Play", "M8 5v14l11-7z")
val CheckLineIcon: ImageVector = strokeIcon("Check", "M5 12.5l4.5 4.5L19 7.5", width = 2.6f)

/** Rising line, for Progressi. */
val TrendIcon: ImageVector = strokeIcon("Trend", "M4 4v16h16", "M8 15l4-5 3 3 5-7", "M16 6h4v4")
val TrophyIcon: ImageVector = strokeIcon("Trophy", "M8 4h8v6a4 4 0 0 1-8 0z", "M8 6H4.5a3.5 3.5 0 0 0 3.7 4", "M16 6h3.5a3.5 3.5 0 0 1-3.7 4", "M12 14v4M8.5 20h7M10 18h4")
/** Half-filled circle: a workout completed in part. */
val HalfCircleIcon: ImageVector = ImageVector.Builder("HalfCircle", 24.dp, 24.dp, 24f, 24f).apply {
    addPath(addPathNodes("M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0-16z"), stroke = SolidColor(Color.Black), strokeLineWidth = 2.4f)
    addPath(addPathNodes("M12 4a8 8 0 0 0 0 16z"), fill = SolidColor(Color.Black))
}.build()
