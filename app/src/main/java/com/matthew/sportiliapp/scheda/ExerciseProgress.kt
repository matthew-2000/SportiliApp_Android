package com.matthew.sportiliapp.scheda

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matthew.sportiliapp.model.WorkoutWeightSession
import com.matthew.sportiliapp.ui.theme.BrandAccent
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

// ---------------------------------------------------------------------------
// Pure data: everything is derived on the phone from weightSessions + weightLogs.
// ---------------------------------------------------------------------------

internal enum class ProgressMetric(val label: String, val caption: String) {
    MAX("Massimo", "Peso più alto usato in ogni allenamento"),
    VOLUME("Volume", "Ripetizioni × kg di tutte le serie, per allenamento"),
    SINGLE("Singoli", "Pesi registrati senza le serie")
}

internal enum class ProgressRange(val label: String, val days: Int?) {
    MONTH("1 mese", 31), QUARTER("3 mesi", 92), ALL("Tutto", null)
}

internal data class ProgressPoint(val timestamp: Long, val value: Double)

internal fun progressPoints(
    sessions: List<WorkoutWeightSession>,
    singles: List<WeightLogRecord>,
    metric: ProgressMetric
): List<ProgressPoint> {
    val fromSessions = when (metric) {
        ProgressMetric.MAX -> sessions.map { s -> ProgressPoint(s.timestamp, s.sets.maxOf { it.weight }) }
        ProgressMetric.VOLUME -> sessions.map { s -> ProgressPoint(s.timestamp, s.sets.sumOf { it.reps * it.weight }) }
        ProgressMetric.SINGLE -> emptyList()
    }
    val fromSingles = when (metric) {
        ProgressMetric.MAX, ProgressMetric.SINGLE -> singles.map { ProgressPoint(it.timestamp, it.weight) }
        ProgressMetric.VOLUME -> emptyList()
    }
    return (fromSessions + fromSingles).filter { it.value.isFinite() }.sortedBy { it.timestamp }
}

internal fun ProgressRange.filter(points: List<ProgressPoint>, now: Long = System.currentTimeMillis()): List<ProgressPoint> {
    val d = days ?: return points
    val from = now - d * 24L * 60 * 60 * 1000
    return points.filter { it.timestamp >= from }
}

/** Metrics that have data, in display order. */
internal fun availableMetrics(sessions: List<WorkoutWeightSession>, singles: List<WeightLogRecord>): List<ProgressMetric> =
    ProgressMetric.entries.filter { progressPoints(sessions, singles, it).isNotEmpty() }

internal data class ProgressStats(val record: Double, val change: Double?, val count: Int)

internal fun progressStats(points: List<ProgressPoint>): ProgressStats? {
    if (points.isEmpty()) return null
    val change = if (points.size > 1) points.last().value - points.first().value else null
    return ProgressStats(points.maxOf { it.value }, change, points.size)
}

internal data class LastTimeRow(val index: Int, val reps: Int, val weight: Double, val delta: Double?)

/** Latest session, set by set, compared with the previous session that had the same number of sets. */
internal fun lastTimeRows(sessions: List<WorkoutWeightSession>): Pair<WorkoutWeightSession, List<LastTimeRow>>? {
    val sorted = sessions.sortedBy { it.timestamp }
    val latest = sorted.lastOrNull() ?: return null
    val previous = sorted.dropLast(1).lastOrNull { it.sets.size == latest.sets.size }
    return latest to latest.sets.mapIndexed { i, set ->
        LastTimeRow(i + 1, set.reps, set.weight, previous?.sets?.get(i)?.weight?.let { set.weight - it })
    }
}

/** Highest weight ever used, from sessions and single entries. */
internal fun bestWeight(sessions: List<WorkoutWeightSession>, singles: List<WeightLogRecord>): Double? =
    progressPoints(sessions, singles, ProgressMetric.MAX).maxOfOrNull { it.value }

/** About four round ticks covering [min, max]. */
internal fun niceTicks(min: Double, max: Double): List<Double> {
    val lo0 = if (max - min < 1e-9) min - 2.5 else min
    val hi0 = if (max - min < 1e-9) max + 2.5 else max
    val raw = (hi0 - lo0) / 3.0
    val steps = listOf(1.0, 2.0, 2.5, 5.0, 10.0, 20.0, 25.0, 50.0, 100.0, 200.0, 250.0, 500.0, 1000.0, 2000.0, 2500.0, 5000.0)
    val step = steps.firstOrNull { it >= raw } ?: (ceil(raw / 1000.0) * 1000.0)
    val lo = floor(lo0 / step) * step
    val hi = ceil(hi0 / step) * step
    val ticks = mutableListOf<Double>()
    var v = lo
    while (v <= hi + 1e-9) { ticks += v; v += step }
    return ticks
}

internal fun signedKg(delta: Double): String = when {
    abs(delta) < 0.05 -> "="
    delta > 0 -> "+${formatWeight(delta)}"
    else -> "−${formatWeight(abs(delta))}"
}

internal fun metricValue(metric: ProgressMetric, value: Double): String =
    if (metric == ProgressMetric.VOLUME) "${formatWeight(Math.round(value).toDouble())} kg" else "${formatWeight(value)} kg"

private val shortDate = SimpleDateFormat("d MMM", Locale.ITALIAN)
internal fun shortDateLabel(ts: Long): String = shortDate.format(Date(ts))

// ---------------------------------------------------------------------------
// Chart: real time axis, kg labels, tap to select a point.
// ---------------------------------------------------------------------------

@Composable
internal fun TimeProgressChart(
    points: List<ProgressPoint>,
    metric: ProgressMetric,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    selected: Int? = null,
    onSelect: (Int) -> Unit = {}
) {
    val measurer = rememberTextMeasurer()
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    val surface = MaterialTheme.colorScheme.surface
    val ink = MaterialTheme.colorScheme.onSurface
    val tooltipBg = MaterialTheme.colorScheme.inverseSurface
    val tooltipFg = MaterialTheme.colorScheme.inverseOnSurface
    val labelStyle = TextStyle(fontSize = 11.sp, color = label)
    val summary = remember(points, metric) {
        val s = progressStats(points)
        if (s == null) "Grafico senza dati" else buildString {
            append("Grafico ${metric.label.lowercase()}: ${points.size} allenamenti dal ${shortDateLabel(points.first().timestamp)} al ${shortDateLabel(points.last().timestamp)}. ")
            append("Ultimo ${metricValue(metric, points.last().value)}, record ${metricValue(metric, s.record)}.")
        }
    }
    if (points.isEmpty()) return
    val t0 = points.first().timestamp
    val t1 = points.last().timestamp
    val ticks = remember(points) { niceTicks(points.minOf { it.value }, points.maxOf { it.value }) }
    val active = selected ?: if (compact) null else points.lastIndex

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (compact) 120.dp else 220.dp)
            .semantics { contentDescription = summary }
            .pointerInput(points) {
                if (!compact) detectTapGestures { pos ->
                    val left = 40.dp.toPx(); val right = 12.dp.toPx()
                    val w = size.width - left - right
                    val idx = points.indices.minByOrNull { i ->
                        val x = if (t1 == t0) left + w / 2 else left + w * ((points[i].timestamp - t0).toFloat() / (t1 - t0))
                        abs(x - pos.x)
                    }
                    if (idx != null) onSelect(idx)
                }
            }
    ) {
        val left = if (compact) 4.dp.toPx() else 40.dp.toPx()
        val right = if (compact) 4.dp.toPx() else 12.dp.toPx()
        val top = if (compact) 8.dp.toPx() else 34.dp.toPx()
        val bottom = 22.dp.toPx()
        val w = size.width - left - right
        val h = size.height - top - bottom
        val yMin = ticks.first(); val yMax = ticks.last()
        fun x(ts: Long) = if (t1 == t0) left + w / 2 else left + w * ((ts - t0).toFloat() / (t1 - t0))
        fun y(v: Double) = top + h * (1f - ((v - yMin) / (yMax - yMin)).toFloat())

        ticks.forEach { v ->
            drawLine(grid, Offset(left, y(v)), Offset(left + w, y(v)), strokeWidth = 1f)
            if (!compact) {
                val txt = measurer.measure(formatWeight(v), labelStyle)
                drawText(txt, topLeft = Offset(left - 6.dp.toPx() - txt.size.width, y(v) - txt.size.height / 2))
            }
        }
        // Date labels: months for long spans, start/end otherwise.
        val cal = Calendar.getInstance().apply { timeInMillis = t0; set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); add(Calendar.MONTH, 1) }
        val monthFmt = SimpleDateFormat("MMM", Locale.ITALIAN)
        val dateLabels = mutableListOf<Pair<Long, String>>()
        if (t1 - t0 > 45L * 24 * 60 * 60 * 1000) {
            while (cal.timeInMillis <= t1) { dateLabels += cal.timeInMillis to monthFmt.format(cal.time); cal.add(Calendar.MONTH, 1) }
        } else {
            dateLabels += t0 to shortDateLabel(t0)
            if (t1 != t0) dateLabels += t1 to shortDateLabel(t1)
        }
        dateLabels.forEach { (ts, text) ->
            val txt = measurer.measure(text, labelStyle)
            val px = (x(ts) - if (ts == t1 && t1 != t0) txt.size.width.toFloat() else 0f).coerceIn(0f, size.width - txt.size.width)
            drawText(txt, topLeft = Offset(px, size.height - txt.size.height))
        }

        val path = Path(); val area = Path()
        points.forEachIndexed { i, p ->
            if (i == 0) { path.moveTo(x(p.timestamp), y(p.value)); area.moveTo(x(p.timestamp), top + h) }
            else path.lineTo(x(p.timestamp), y(p.value))
            area.lineTo(x(p.timestamp), y(p.value))
        }
        area.lineTo(x(t1), top + h); area.close()
        drawPath(area, BrandAccent.copy(alpha = 0.14f))
        drawPath(path, line, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        points.forEachIndexed { i, p ->
            val c = Offset(x(p.timestamp), y(p.value))
            if (i == active) {
                drawCircle(BrandAccent, 6.dp.toPx(), c); drawCircle(ink, 6.dp.toPx(), c, style = Stroke(2.dp.toPx()))
            } else {
                drawCircle(surface, 3.5.dp.toPx(), c); drawCircle(line, 3.5.dp.toPx(), c, style = Stroke(2.dp.toPx()))
            }
        }
        if (active != null && active in points.indices) {
            val p = points[active]
            val cx = x(p.timestamp)
            drawLine(ink, Offset(cx, top - 4.dp.toPx()), Offset(cx, top + h), strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
            val txt = measurer.measure("${shortDateLabel(p.timestamp)} · ${metricValue(metric, p.value)}",
                TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tooltipFg))
            val pad = 8.dp.toPx()
            val bw = txt.size.width + pad * 2; val bh = txt.size.height + pad
            val bx = (cx - bw / 2).coerceIn(0f, size.width - bw)
            drawRoundRect(tooltipBg, Offset(bx, 0f), Size(bw, bh), CornerRadius(8.dp.toPx()))
            drawText(txt, topLeft = Offset(bx + pad, pad / 2))
        }
    }
}

// ---------------------------------------------------------------------------
// Cards used by the exercise screen.
// ---------------------------------------------------------------------------

@Composable
internal fun DeltaPill(delta: Double?, withUnit: Boolean = false, suffix: String = "") {
    if (delta == null) return
    val up = delta > 0.05
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (up) MaterialTheme.sportiliStatusColors.successContainer else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (up) MaterialTheme.sportiliStatusColors.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(signedKg(delta) + (if (withUnit && abs(delta) >= 0.05) " kg" else "") + suffix, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
    }
}

@Composable
internal fun OutlinedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() } }
}

@Composable
internal fun LastTimeCard(session: WorkoutWeightSession, rows: List<LastTimeRow>) {
    OutlinedCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Ultima volta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() })
            Text(SimpleDateFormat("EEE d MMM", Locale.ITALIAN).format(Date(session.timestamp)).replaceFirstChar { it.titlecase(Locale.ITALIAN) },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        rows.forEach { row ->
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 36.dp).semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Serie ${row.index}", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(64.dp))
                Text("${row.reps} rip.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text("${formatWeight(row.weight)} kg", style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                DeltaPill(row.delta)
            }
        }
    }
}

@Composable
internal fun ProgressPreviewCard(points: List<ProgressPoint>, onOpen: () -> Unit) {
    // Same default as the Progressi screen: the last three months when they hold a trend.
    val recent = remember(points) { ProgressRange.QUARTER.filter(points) }
    val shown = if (recent.size > 1 || recent.size == points.size) recent else points
    val stats = progressStats(shown) ?: return
    OutlinedCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Progressi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() })
                Text("Peso massimo · " + if (shown === recent) "ultimi 3 mesi" else "dall’inizio",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            stats.change?.let { if (abs(it) >= 0.05) DeltaPill(it, withUnit = true) }
        }
        if (shown.size > 1) TimeProgressChart(shown, ProgressMetric.MAX, compact = true)
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tutti i pesi e lo storico", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, container: Color, content: Color, modifier: Modifier) {
    Surface(modifier = modifier.semantics(mergeDescendants = true) {}, shape = RoundedCornerShape(16.dp), color = container, contentColor = content) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp), fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ProgressChartCard(sessions: List<WorkoutWeightSession>, singles: List<WeightLogRecord>) {
    val metrics = remember(sessions, singles) { availableMetrics(sessions, singles) }
    var metric by remember(metrics) { mutableStateOf(metrics.firstOrNull() ?: ProgressMetric.MAX) }
    var range by remember { mutableStateOf(ProgressRange.QUARTER) }
    var selected by remember(metric, range) { mutableStateOf<Int?>(null) }
    val all = remember(sessions, singles, metric) { progressPoints(sessions, singles, metric) }
    val points = remember(all, range) { range.filter(all) }
    val stats = progressStats(points)
    val since = points.firstOrNull()?.let { SimpleDateFormat("MMMM", Locale.ITALIAN).format(Date(it.timestamp)) }

    if (stats != null) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stack = maxWidth < 320.dp || LocalDensity.current.fontScale >= 1.3f
            val tiles: @Composable (Modifier) -> Unit = { tileModifier ->
                StatTile("Record", metricValue(metric, stats.record), MaterialTheme.sportiliStatusColors.warningContainer,
                    MaterialTheme.sportiliStatusColors.onWarningContainer, tileModifier)
                StatTile(since?.let { "Da $it" } ?: "Dall’inizio", stats.change?.let { "${signedKg(it).replace("=", "±0")} kg" } ?: "—",
                    MaterialTheme.sportiliStatusColors.successContainer, MaterialTheme.sportiliStatusColors.onSuccessContainer, tileModifier)
                StatTile("Allenamenti", stats.count.toString(), MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.onSurfaceVariant, tileModifier)
            }
            if (stack) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { tiles(Modifier.fillMaxWidth()) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { tiles(Modifier.weight(1f)) }
            }
        }
    }
    OutlinedCard {
        if (metrics.size > 1) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                metrics.forEachIndexed { i, m ->
                    SegmentedButton(selected = m == metric, onClick = { metric = m },
                        shape = SegmentedButtonDefaults.itemShape(i, metrics.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.sportiliStatusColors.warningContainer,
                            activeContentColor = MaterialTheme.sportiliStatusColors.onWarningContainer)
                    ) { Text(m.label, maxLines = 1, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
        Text(metric.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (points.isEmpty()) {
            Text("Nessun dato in questo periodo.", style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 24.dp))
        } else {
            TimeProgressChart(points, metric, selected = selected, onSelect = { selected = it })
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ProgressRange.entries.forEach { r -> RangePill(r.label, r == range) { range = r } }
        }
    }
}

@Composable
internal fun HistoryRow(
    timestamp: Long,
    title: String,
    detail: String,
    delta: Double?,
    isRecord: Boolean,
    onClick: () -> Unit
) {
    val day = SimpleDateFormat("d", Locale.ITALIAN).format(Date(timestamp))
    val month = SimpleDateFormat("MMM", Locale.ITALIAN).format(Date(timestamp))
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(day, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(month, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (isRecord) Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.sportiliStatusColors.warningContainer,
                    contentColor = MaterialTheme.sportiliStatusColors.onWarningContainer) {
                    Text("Record", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DeltaPill(delta)
        Spacer(Modifier.size(0.dp))
    }
}

@Composable
private fun RangePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 32.dp).semantics { this.selected = selected },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.sportiliStatusColors.warningContainer else Color.Transparent,
        contentColor = if (selected) MaterialTheme.sportiliStatusColors.onWarningContainer else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
    }
}
