package com.matthew.sportiliapp.scheda

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import com.matthew.sportiliapp.model.ActiveWorkout
import com.matthew.sportiliapp.model.WorkoutExercise
import com.matthew.sportiliapp.nativefeatures.workoutSummary
import com.matthew.sportiliapp.ui.theme.BrandAccent
import com.matthew.sportiliapp.ui.theme.CheckLineIcon
import com.matthew.sportiliapp.ui.theme.OnBrandAccent
import com.matthew.sportiliapp.ui.theme.heroColors
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors

/** Sets of one exercise while the workout is running. Null everywhere else. */
internal data class SetTracking(
    val exercise: WorkoutExercise,
    /** Prescribed repetitions, one per check; empty for free-form prescriptions. */
    val reps: List<Int>,
    val workout: ActiveWorkout,
    val onToggle: (List<String>) -> Unit
) {
    val isDone get() = workout.isComplete(exercise)
}

/** Top of a day that is not being trained yet. [runningElsewhere] names the workout already in progress. */
@Composable
internal fun WorkoutStartCard(runningElsewhere: String?, enabled: Boolean, onStart: () -> Unit) {
    val hero = MaterialTheme.heroColors
    Surface(shape = MaterialTheme.shapes.large, color = hero.container, contentColor = hero.content) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Pronto ad allenarti?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() })
            Text(
                if (runningElsewhere == null) "Spunta le serie mentre ti alleni: ritrovi i progressi anche nella notifica e nel widget."
                else "Hai già un allenamento in corso: $runningElsewhere.",
                style = MaterialTheme.typography.bodyMedium, color = hero.muted
            )
            Button(
                onClick = onStart, enabled = enabled,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandAccent, contentColor = OnBrandAccent,
                    disabledContainerColor = hero.muted.copy(alpha = 0.2f), disabledContentColor = hero.muted)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (runningElsewhere == null) "Inizia allenamento" else "Inizia questo allenamento", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** One round button per set plus "Tutte"; a single "Fatto" when the prescription has no sets. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetTracker(tracking: SetTracking) {
    val (exercise, reps, workout, onToggle) = tracking
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (exercise.hasSets) exercise.checks.forEachIndexed { index, check ->
                val count = reps.getOrNull(index)
                SetButton(
                    label = "${count ?: (index + 1)}",
                    description = "${exercise.name}, serie ${index + 1}" + count?.let { ", $it ripetizioni" }.orEmpty(),
                    done = check in workout.checked,
                    onToggle = { onToggle(listOf(check)) }
                )
            }
            val done = tracking.isDone
            val view = LocalView.current
            val colors = MaterialTheme.sportiliStatusColors
            FilterChip(
                selected = done,
                onClick = {
                    ViewCompat.performHapticFeedback(view,
                        if (done) HapticFeedbackConstantsCompat.TOGGLE_OFF else HapticFeedbackConstantsCompat.TOGGLE_ON)
                    onToggle(exercise.checks)
                },
                label = { Text(if (exercise.hasSets) "Tutte" else "Fatto") },
                leadingIcon = if (done) {
                    { Icon(CheckLineIcon, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                } else null,
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.successContainer, selectedLabelColor = colors.onSuccessContainer,
                    selectedLeadingIconColor = colors.onSuccessContainer),
                modifier = Modifier.semantics {
                    contentDescription = exercise.name + if (exercise.hasSets) ", tutte le serie" else ", fatto"
                }
            )
        }
    }
}

@Composable
private fun SetButton(label: String, description: String, done: Boolean, onToggle: () -> Unit) {
    val view = LocalView.current
    val colors = MaterialTheme.sportiliStatusColors
    val container by animateColorAsState(if (done) colors.onSuccessContainer else MaterialTheme.colorScheme.surface, label = "set")
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(container)
            .border(1.5.dp, if (done) container else MaterialTheme.colorScheme.outline, CircleShape)
            .toggleable(value = done, role = Role.Checkbox) {
                ViewCompat.performHapticFeedback(view,
                    if (it) HapticFeedbackConstantsCompat.TOGGLE_ON else HapticFeedbackConstantsCompat.TOGGLE_OFF)
                onToggle()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        if (done) Icon(CheckLineIcon, contentDescription = null, tint = colors.successContainer, modifier = Modifier.size(22.dp))
        else Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            modifier = Modifier.clearAndSetSemantics {})
    }
}

/** Stays at the bottom of the day while its workout is running. */
@Composable
internal fun ActiveWorkoutBar(workout: ActiveWorkout, onFinish: () -> Unit) {
    val progress by animateFloatAsState(workout.completed.toFloat() / workout.total.coerceAtLeast(1), label = "workout")
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(46.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(46.dp), color = BrandAccent,
                        trackColor = MaterialTheme.colorScheme.outlineVariant, strokeWidth = 4.dp)
                    Text("${workout.completed}/${workout.total}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(if (workout.isFinished) "Allenamento completato" else "Allenamento in corso",
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(workoutSummary(workout), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (workout.isFinished) Button(onClick = onFinish) { Text("Concludi", fontWeight = FontWeight.Bold) }
            else FilledTonalButton(onClick = onFinish, colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.sportiliStatusColors.warningContainer,
                contentColor = MaterialTheme.sportiliStatusColors.onWarningContainer)) { Text("Termina", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
internal fun FinishWorkoutDialog(workout: ActiveWorkout, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val nothingDone = workout.completed == 0 && workout.completedSets == 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Terminare l’allenamento?") },
        text = {
            Text(if (nothingDone) "Non hai spuntato nessuna serie: l’allenamento non verrà salvato."
                else "Lo ritrovi nello storico della tab Progressi. I pesi salvati restano dove sono.")
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Termina") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Continua ad allenarti") } }
    )
}

@Composable
internal fun ReplaceWorkoutDialog(running: ActiveWorkout, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sostituire l’allenamento in corso?") },
        text = { Text("“${running.name}” verrà terminato. Se hai spuntato delle serie lo ritrovi nello storico.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Inizia questo") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } }
    )
}

/** Weights already saved today for this exercise. */
@Composable
internal fun SavedWeightsChip() {
    val colors = MaterialTheme.sportiliStatusColors
    Row(
        Modifier.clip(CircleShape).background(colors.successContainer).padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Pesi registrati oggi" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(CheckLineIcon, contentDescription = null, tint = colors.onSuccessContainer, modifier = Modifier.size(14.dp))
        Text("Pesi salvati", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
            color = colors.onSuccessContainer, modifier = Modifier.clearAndSetSemantics {})
    }
}
