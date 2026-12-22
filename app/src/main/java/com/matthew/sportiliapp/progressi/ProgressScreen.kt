package com.matthew.sportiliapp.progressi

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.matthew.sportiliapp.ui.theme.pageTopBarColors
import com.matthew.sportiliapp.model.SchedaViewModel
import com.matthew.sportiliapp.model.WorkoutHistoryEntry
import com.matthew.sportiliapp.nativefeatures.ExerciseNameCache
import com.matthew.sportiliapp.nativefeatures.WorkoutHistoryStore
import com.matthew.sportiliapp.scheda.DeltaPill
import com.matthew.sportiliapp.scheda.ProgressPoint
import com.matthew.sportiliapp.scheda.formatWeight
import com.matthew.sportiliapp.ui.theme.BrandAccent
import com.matthew.sportiliapp.ui.theme.CheckLineIcon
import com.matthew.sportiliapp.ui.theme.ChevronRightIcon
import com.matthew.sportiliapp.ui.theme.HalfCircleIcon
import com.matthew.sportiliapp.ui.theme.TrendIcon
import com.matthew.sportiliapp.ui.theme.TrophyIcon
import com.matthew.sportiliapp.ui.theme.heroColors
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Progressi tab: month summary, new records, every exercise with weights, last workouts. */
@Composable
internal fun ProgressScreen(viewModel: SchedaViewModel, onOpenExercise: (key: String) -> Unit, onOpenHistory: () -> Unit) {
    val context = LocalContext.current
    val sessions by viewModel.weightSessions.observeAsState(emptyMap())
    val data by viewModel.userExerciseData.observeAsState(emptyMap())
    val loaded by viewModel.weightsLoaded.observeAsState(false)
    val offline by viewModel.isOfflineMode.observeAsState(false)
    val error by viewModel.weightSessionsError.observeAsState()
    val trends = remember(sessions, data) { exerciseTrends(sessions, data, ExerciseNameCache.names(context)) }
    ProgressContent(
        trends = trends,
        history = ownHistory(viewModel),
        isLoading = !loaded && !offline,
        errorMessage = error,
        now = System.currentTimeMillis(),
        onRetry = viewModel::retryWeightSessions,
        onOpenExercise = { onOpenExercise(it.key) },
        onOpenHistory = onOpenHistory
    )
}

@Composable
internal fun ownHistory(viewModel: SchedaViewModel): List<WorkoutHistoryEntry> {
    val entries by WorkoutHistoryStore.entries.collectAsState()
    val owner = viewModel.getCurrentUserCode()
    return remember(entries, owner) { entries.filter { it.owner == owner } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProgressContent(
    trends: List<ExerciseTrend>,
    history: List<WorkoutHistoryEntry>,
    isLoading: Boolean,
    errorMessage: String?,
    now: Long,
    onRetry: () -> Unit,
    onOpenExercise: (ExerciseTrend) -> Unit,
    onOpenHistory: () -> Unit
) {
    val today = localDate(now)
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = pageTopBarColors(),
                title = { Text("Progressi", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scroll
            )
        }
    ) { padding ->
        when {
            trends.isEmpty() && history.isEmpty() && isLoading ->
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            trends.isEmpty() && history.isEmpty() -> ProgressEmptyState(errorMessage, onRetry, Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "month") { MonthSummaryCard(today, progressSummary(trends, history, today)) }
                errorMessage?.let { message -> item(key = "error") { ErrorCard(message, onRetry) } }

                val records = recentRecords(trends, now)
                if (records.isNotEmpty()) {
                    item(key = "records") { SectionTitle("Nuovi record", "ultimi 30 giorni") }
                    items(records, key = { "record-${it.first.key}" }) { (trend, record) ->
                        RecordRow(trend, record, today) { onOpenExercise(trend) }
                    }
                }
                if (trends.isNotEmpty()) {
                    item(key = "exercises") { SectionTitle("Esercizi", "${trends.size} con pesi") }
                    items(trends, key = { "trend-${it.key}" }) { trend -> TrendRow(trend, today) { onOpenExercise(trend) } }
                }
                item(key = "history") { SectionTitle("Storico allenamenti", "su questo telefono") }
                if (history.isEmpty()) {
                    item(key = "history-empty") {
                        Text(
                            "Avvia un allenamento da una giornata della scheda e spunta le serie: quando lo termini lo trovi qui.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
                items(history.take(RECENT_WORKOUTS), key = { "workout-${it.id}" }) { WorkoutHistoryRow(it) }
                if (history.size > RECENT_WORKOUTS) {
                    item(key = "history-all") {
                        TextButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth()) {
                            Text("Vedi tutti gli allenamenti (${history.size})")
                        }
                    }
                }
            }
        }
    }
}

private const val RECENT_WORKOUTS = 5

/** Every finished workout, by month. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkoutHistoryScreen(entries: List<WorkoutHistoryEntry>, onBack: () -> Unit) {
    val months = remember(entries) { entries.groupBy { YearMonth.from(localDate(it.endedAt)) }.toSortedMap(reverseOrder()) }
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = pageTopBarColors(),
                title = { Text("Allenamenti") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scroll,
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            months.forEach { (month, workouts) ->
                item(key = month.toString()) {
                    SectionTitle(
                        month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.ITALIAN)).capitalized(),
                        if (workouts.size == 1) "1 allenamento" else "${workouts.size} allenamenti"
                    )
                }
                items(workouts, key = { it.id }) { WorkoutHistoryRow(it) }
            }
        }
    }
}

private fun String.capitalized() = replaceFirstChar { it.titlecase(Locale.ITALIAN) }

@Composable
private fun SectionTitle(title: String, detail: String) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 14.dp).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Dark card like the Home one: what happened this month. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthSummaryCard(today: LocalDate, summary: ProgressSummary) {
    val hero = MaterialTheme.heroColors
    Surface(shape = MaterialTheme.shapes.large, color = hero.container, contentColor = hero.content) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(today.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.ITALIAN).capitalized(),
                style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            val stats: @Composable (Modifier) -> Unit = { modifier ->
                MonthStat(summary.trainingDaysThisMonth, if (summary.trainingDaysThisMonth == 1) "giorno di allenamento" else "giorni di allenamento",
                    hero.content, hero.muted, modifier)
                MonthStat(summary.weekStreak, if (summary.weekStreak == 1) "settimana di fila" else "settimane di fila",
                    if (summary.weekStreak > 1) BrandAccent else hero.content, hero.muted, modifier)
                MonthStat(summary.workoutsThisMonth, if (summary.workoutsThisMonth == 1) "allenamento concluso" else "allenamenti conclusi",
                    hero.content, hero.muted, modifier)
            }
            if (LocalDensity.current.fontScale >= 1.3f) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { stats(Modifier.fillMaxWidth()) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { stats(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun MonthStat(value: Int, label: String, color: Color, muted: Color, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text("$value", style = MaterialTheme.typography.displaySmall, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = muted)
    }
}

@Composable
private fun ProgressRowCard(onClick: (() -> Unit)?, content: @Composable RowScope.() -> Unit) {
    val shape = MaterialTheme.shapes.medium
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val row = @Composable {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
    if (onClick == null) {
        Surface(shape = shape, color = MaterialTheme.colorScheme.surface, border = border,
            modifier = Modifier.semantics(mergeDescendants = true) {}) { row() }
    } else {
        Surface(onClick = onClick, shape = shape, color = MaterialTheme.colorScheme.surface, border = border) { row() }
    }
}

@Composable
private fun RecordRow(trend: ExerciseTrend, record: NewRecord, today: LocalDate, onClick: () -> Unit) {
    ProgressRowCard(onClick) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.sportiliStatusColors.warningContainer),
            contentAlignment = Alignment.Center) {
            Icon(TrophyIcon, contentDescription = "Nuovo record", tint = MaterialTheme.sportiliStatusColors.onWarningContainer,
                modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(trend.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("${formatWeight(record.point.value)} kg · ${relativeDayLabel(localDate(record.point.timestamp), today)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DeltaPill(record.point.value - record.previousBest, withUnit = true)
    }
}

@Composable
private fun TrendRow(trend: ExerciseTrend, today: LocalDate, onClick: () -> Unit) {
    ProgressRowCard(onClick) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(trend.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Ultimo ${formatWeight(trend.last.value)} kg · ${relativeDayLabel(localDate(trend.last.timestamp), today)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            trend.change?.takeIf { kotlin.math.abs(it) >= 0.05 }?.let { DeltaPill(it, withUnit = true, suffix = " dall’inizio") }
        }
        if (trend.points.size > 1) Sparkline(trend.points, Modifier.size(width = 84.dp, height = 40.dp))
        Icon(ChevronRightIcon, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(20.dp))
    }
}

/** Decorative: the row already says last weight and change. */
@Composable
private fun Sparkline(points: List<ProgressPoint>, modifier: Modifier) {
    val dot = MaterialTheme.colorScheme.surface
    Canvas(modifier) {
        val inset = 5.dp.toPx()
        val low = points.minOf { it.value }
        val span = (points.maxOf { it.value } - low).takeIf { it > 0 }
        fun position(index: Int): Offset {
            val x = inset + (size.width - inset * 2) * index / points.lastIndex
            val level = span?.let { ((points[index].value - low) / it).toFloat() } ?: 0.5f
            return Offset(x, size.height - inset - (size.height - inset * 2) * level)
        }
        val line = Path().apply {
            points.indices.forEach { i -> position(i).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(position(points.lastIndex).x, size.height); lineTo(position(0).x, size.height); close()
        }
        drawPath(area, BrandAccent.copy(alpha = 0.15f))
        drawPath(line, BrandAccent, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(dot, 5.dp.toPx(), position(points.lastIndex))
        drawCircle(BrandAccent, 3.5.dp.toPx(), position(points.lastIndex))
    }
}

@Composable
private fun WorkoutHistoryRow(entry: WorkoutHistoryEntry) {
    val date = localDate(entry.endedAt)
    ProgressRowCard(onClick = null) {
        Column(
            Modifier.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant)
                .widthIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("%02d".format(Locale.ITALIAN, date.dayOfMonth), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(date.format(DateTimeFormatter.ofPattern("MMM", Locale.ITALIAN)), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(entry.dayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(historyDetails(entry), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val colors = MaterialTheme.sportiliStatusColors
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(if (entry.isComplete) colors.successContainer else colors.warningContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(if (entry.isComplete) CheckLineIcon else HalfCircleIcon,
                contentDescription = if (entry.isComplete) "Completato" else "Completato in parte",
                tint = if (entry.isComplete) colors.onSuccessContainer else colors.onWarningContainer, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onRetry) { Text("Riprova") }
        }
    }
}

@Composable
private fun ProgressEmptyState(error: String?, onRetry: () -> Unit, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Box(Modifier.size(84.dp).clip(CircleShape).background(MaterialTheme.sportiliStatusColors.warningContainer), contentAlignment = Alignment.Center) {
            Icon(TrendIcon, contentDescription = null, tint = MaterialTheme.sportiliStatusColors.onWarningContainer, modifier = Modifier.size(38.dp))
        }
        Text("Ancora nessun progresso", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text("Registra i pesi dagli esercizi della scheda, oppure avvia un allenamento e spunta le serie: qui vedrai record, andamento e storico.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        error?.let { ErrorCard(it, onRetry) }
    }
}
