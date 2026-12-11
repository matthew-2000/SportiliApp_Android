package com.matthew.sportiliapp.scheda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
import kotlin.math.abs

/** Sets and rest side by side, large enough to read from the bench. */
@Composable
internal fun PrescriptionTiles(serie: String, riposo: String?, best: Double? = null) {
    val rest = riposo?.takeIf { it.isNotBlank() }
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PrescriptionTile(
            label = "Serie e ripetizioni",
            value = serie,
            container = MaterialTheme.sportiliStatusColors.warningContainer,
            content = MaterialTheme.sportiliStatusColors.onWarningContainer,
            modifier = Modifier.weight(if (rest != null) 1.4f else 1f)
        )
        if (rest != null) {
            PrescriptionTile(
                label = "Recupero",
                value = rest,
                container = MaterialTheme.colorScheme.surfaceVariant,
                content = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        if (best != null) {
            PrescriptionTile(
                label = "Record",
                value = "${formatWeight(best)} kg",
                container = MaterialTheme.colorScheme.surfaceVariant,
                content = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PrescriptionTile(label: String, value: String, container: Color, content: Color, modifier: Modifier) {
    Surface(
        modifier = modifier.fillMaxHeight().semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(16.dp),
        color = container,
        contentColor = content
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

/** "+2,5 kg dalla volta prima"; null when there is nothing to compare. */
internal fun weightChangeLabel(latest: Double, previous: Double?): String? {
    if (previous == null) return null
    val change = latest - previous
    if (abs(change) < 0.05) return "Come la volta prima"
    val sign = if (change > 0) "+" else "−"
    return "$sign${formatWeight(abs(change))} kg dalla volta prima"
}

@Composable
internal fun LatestWeightSummary(label: String, weight: Double, previousWeight: Double?, dateText: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${formatWeight(weight)} kg", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        weightChangeLabel(weight, previousWeight)?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelMedium,
                color = if (weight >= (previousWeight ?: weight)) {
                    MaterialTheme.sportiliStatusColors.onSuccessContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        Text(dateText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
