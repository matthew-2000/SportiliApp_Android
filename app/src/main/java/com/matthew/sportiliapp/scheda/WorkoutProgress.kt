package com.matthew.sportiliapp.scheda

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.filled.PlayArrow
import com.matthew.sportiliapp.ui.theme.OnBrandAccent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matthew.sportiliapp.model.Giorno
import com.matthew.sportiliapp.model.Scheda
import com.matthew.sportiliapp.model.SchedaChangeRequestSchedule
import com.matthew.sportiliapp.ui.theme.BrandAccent
import com.matthew.sportiliapp.ui.theme.heroColors
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
import com.matthew.sportiliapp.model.ActiveWorkout
import com.matthew.sportiliapp.nativefeatures.workoutSummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Where the user is inside the card's weeks; only derived from the card's own dates. */
internal data class WorkoutProgress(
    val currentWeek: Int,
    val totalWeeks: Int,
    /** 0..1 of the whole card, for the progress bar. */
    val fraction: Float,
    val start: Date,
    val end: Date
)

internal fun workoutStartDate(scheda: Scheda): Date? = try {
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.ROOT).parse(scheda.dataInizio)
} catch (_: Exception) {
    null
}

internal fun workoutProgress(scheda: Scheda, now: Date = Date()): WorkoutProgress? {
    if (scheda.durata <= 0) return null
    val start = workoutStartDate(scheda) ?: return null
    val end = Calendar.getInstance().apply {
        time = start
        add(Calendar.WEEK_OF_YEAR, scheda.durata)
    }.time
    val total = (end.time - start.time).toDouble()
    val elapsed = (now.time - start.time).coerceIn(0L, end.time - start.time)
    val week = (TimeUnit.MILLISECONDS.toDays(elapsed) / 7 + 1).toInt().coerceIn(1, scheda.durata)
    return WorkoutProgress(
        currentWeek = week,
        totalWeeks = scheda.durata,
        fraction = if (total <= 0.0) 1f else (elapsed / total).toFloat(),
        start = start,
        end = end
    )
}

/** The day after the last one opened, in card order; the first day when nothing matches. */
internal fun nextDayKey(dayKeys: List<String>, lastOpenedKey: String?): String? {
    if (dayKeys.isEmpty()) return null
    val index = dayKeys.indexOf(lastOpenedKey)
    return if (index < 0) dayKeys.first() else dayKeys[(index + 1) % dayKeys.size]
}

internal fun formatDateRange(start: Date, end: Date, locale: Locale = Locale.ITALIAN): String {
    val format = SimpleDateFormat("d MMM", locale)
    return "${format.format(start)} – ${format.format(end)}"
}

private data class StatusPill(val label: String, val container: Color, val content: Color)

@Composable
private fun statusPill(status: WorkoutStatus): StatusPill {
    val colors = MaterialTheme.sportiliStatusColors
    return when (status) {
        WorkoutStatus.Active -> StatusPill("Attiva", colors.successContainer, colors.onSuccessContainer)
        WorkoutStatus.Expiring -> StatusPill("In scadenza", colors.warningContainer, colors.onWarningContainer)
        WorkoutStatus.Expired -> StatusPill(
            "Terminata",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        WorkoutStatus.Requested -> StatusPill("Richiesta inviata", colors.infoContainer, colors.onInfoContainer)
    }
}

/** Dark hero card: next workout, week of the program and the main action. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun WorkoutProgressCard(
    scheda: Scheda,
    status: WorkoutStatus,
    nextDay: Pair<String, Giorno>?,
    isRequesting: Boolean,
    requestError: String?,
    onOpenDay: (String) -> Unit,
    onRequestNewWorkout: () -> Unit,
    /** Workout in progress on [nextDay], if any. */
    active: ActiveWorkout? = null
) {
    val progress = workoutProgress(scheda)
    val isRunning = status == WorkoutStatus.Active || status == WorkoutStatus.Expiring
    val (container, onContainer, muted, label) = MaterialTheme.heroColors
    val running = active?.takeIf { isRunning && nextDay != null }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = container,
        contentColor = onContainer
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // The week moves to its own line when large text leaves no room for both.
            androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    when {
                        running != null -> if (running.isFinished) "Allenamento completato" else "Allenamento in corso"
                        isRunning && nextDay != null -> "Prossimo allenamento"
                        status == WorkoutStatus.Requested -> "Richiesta inviata"
                        status == WorkoutStatus.Expired -> "Scheda terminata"
                        else -> "La tua scheda"
                    },
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = label,
                    modifier = Modifier.padding(vertical = 4.dp).semantics { heading() }
                )
                if (progress != null && isRunning) {
                    Text(
                        (if (status == WorkoutStatus.Expiring) "In scadenza · " else "") +
                            "Settimana ${progress.currentWeek} di ${progress.totalWeeks}",
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(if (status == WorkoutStatus.Expiring) MaterialTheme.sportiliStatusColors.warningContainer else Color(0xFF3C3027))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (status == WorkoutStatus.Expiring) MaterialTheme.sportiliStatusColors.onWarningContainer else Color(0xFFFFDEA5),
                        maxLines = 1,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (isRunning && nextDay != null) {
                val day = nextDay.second
                val count = day.gruppiMuscolari.values.sumOf { it.esercizi.size }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(day.name, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp), fontWeight = FontWeight.Bold)
                    Text(
                        running?.let(::workoutSummary)
                            ?: listOf(getGruppiString(day), if (count == 1) "1 esercizio" else "$count esercizi")
                                .filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium, color = muted, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (running != null) {
                LinearProgressIndicator(
                    progress = { running.completed.toFloat() / running.total.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = BrandAccent,
                    trackColor = muted.copy(alpha = 0.28f),
                    drawStopIndicator = {}
                )
            } else if (progress != null) {
                WeekSegments(progress, finished = status == WorkoutStatus.Expired || status == WorkoutStatus.Requested,
                    track = muted.copy(alpha = 0.28f))
            }

            if (status == WorkoutStatus.Expired) {
                Text("Chiedi al trainer una nuova scheda.", style = MaterialTheme.typography.bodyMedium, color = muted)
            }
            if (status == WorkoutStatus.Requested) {
                Text(SchedaChangeRequestSchedule.sentMessage, style = MaterialTheme.typography.bodyMedium, color = muted)
            }

            if (isRunning && nextDay != null) {
                NextWorkoutButton(nextDay.second.name, resume = running != null) { onOpenDay(nextDay.first) }
            }
            if (status == WorkoutStatus.Expired) {
                Button(
                    onClick = onRequestNewWorkout,
                    enabled = !isRequesting,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandAccent, contentColor = OnBrandAccent)
                ) {
                    if (isRequesting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = OnBrandAccent)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isRequesting) "Invio in corso…" else "Richiedi nuova scheda", fontWeight = FontWeight.Bold)
                }
            }
            if (!requestError.isNullOrBlank()) {
                Text(
                    requestError,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    // The card is dark in both themes.
                    color = Color(0xFFFFB4AB)
                )
            }
        }
    }
}

@Composable
private fun WeekSegments(progress: WorkoutProgress, finished: Boolean, track: Color = MaterialTheme.colorScheme.surfaceVariant) {
    val description = "Settimana ${progress.currentWeek} di ${progress.totalWeeks}"
    if (progress.totalWeeks > 12) {
        LinearProgressIndicator(
            progress = { if (finished) 1f else progress.fraction },
            modifier = Modifier.fillMaxWidth().height(8.dp).semantics { contentDescription = description },
            color = BrandAccent,
            trackColor = track
        )
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val filled = if (finished) progress.totalWeeks.toFloat() else progress.fraction * progress.totalWeeks
        repeat(progress.totalWeeks) { index ->
            val amount = (filled - index).coerceIn(0f, 1f)
            Box(
                Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(track)
            ) {
                if (amount > 0f) {
                    Box(
                        Modifier
                            .fillMaxWidth(amount)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BrandAccent)
                    )
                }
            }
        }
    }
}

@Composable
private fun NextWorkoutButton(dayName: String, resume: Boolean, onOpen: () -> Unit) {
    Surface(
        onClick = onOpen,
        // One spoken label; also keeps the day name unique for text lookups in the day list below.
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).clearAndSetSemantics {
            contentDescription = (if (resume) "Continua allenamento: " else "Prossimo allenamento: ") + dayName
            role = Role.Button
            onClick { onOpen(); true }
        },
        shape = RoundedCornerShape(26.dp),
        color = BrandAccent,
        contentColor = OnBrandAccent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (resume) "Continua allenamento" else "Apri giornata", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

/** One day of the card: position badge, name, muscle groups and exercise count. */
@Composable
internal fun DayCard(position: Int, giorno: Giorno, isLastOpened: Boolean, onClick: () -> Unit) {
    val groups = getGruppiString(giorno)
    val count = giorno.gruppiMuscolari.values.sumOf { it.esercizi.size }
    val countLabel = if (count == 1) "1 esercizio" else "$count esercizi"
    val details = listOf(groups, countLabel).filter { it.isNotBlank() }.joinToString(" · ")
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append(giorno.name)
                    append(". $details")
                    if (isLastOpened) append(". Ultimo aperto")
                }
            },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isLastOpened) MaterialTheme.sportiliStatusColors.warningContainer else MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    dayLetter(position),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(giorno.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (isLastOpened) {
                    Text(
                        "Ultimo aperto",
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.sportiliStatusColors.warningContainer)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.sportiliStatusColors.onWarningContainer,
                        maxLines = 1
                    )
                }
                }
                Text(
                    details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline
            )
        }
    }
}

/** A, B, C… for the first 26 days, then the number. */
internal fun dayLetter(position: Int): String =
    if (position in 1..26) ('A' + (position - 1)).toString() else "$position"
