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
