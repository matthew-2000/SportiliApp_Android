package com.matthew.sportiliapp.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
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
