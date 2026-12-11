package com.matthew.sportiliapp.scheda

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.matthew.sportiliapp.model.WorkoutWeightSession
import com.matthew.sportiliapp.model.WorkoutWeightSet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal data class WeightSessionEditorContext(
    val key: String, val name: String, val reps: List<Int>, val session: WorkoutWeightSession? = null,
    val id: String = session?.id ?: UUID.randomUUID().toString(),
    val timestamp: Long = session?.timestamp ?: System.currentTimeMillis()
)

private data class WeightSetDraft(val reps: String = "", val weight: String = "") {
    fun value(): WorkoutWeightSet? {
        val reps = reps.toIntOrNull() ?: return null
        val weight = parsedWeightInput(weight) ?: return null
        return WorkoutWeightSet(reps, weight).takeIf { it.isValid }
    }
}

/** One step on the weight stepper. */
internal const val WEIGHT_STEP = 2.5

internal fun steppedWeight(current: String, fallback: Double?, delta: Double): String {
    val base = parsedWeightInput(current) ?: fallback ?: 0.0
    val next = (base + delta).coerceAtLeast(0.0)
    return if (next <= 0.0) "" else preciseWeight(next)
}

/** Editable value with up to two decimals (21.25 stays 21.25), no trailing zeros. */
internal fun preciseWeight(weight: Double): String {
    val text = editingString(weight)
    return if (text.contains('.') || text.contains(',')) text.trimEnd('0').trimEnd('.', ',') else text
}

internal fun steppedReps(current: String, delta: Int): String =
    ((current.toIntOrNull() ?: 0) + delta).coerceIn(1, 1000).toString()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeightSessionEditor(
    context: WeightSessionEditorContext,
    sessions: List<WorkoutWeightSession>,
    onDismiss: () -> Unit,
    onSave: (WorkoutWeightSession, () -> Unit, (String) -> Unit) -> Unit
) {
    val initial = remember(context.id) {
        context.session?.sets?.map { WeightSetDraft(it.reps.toString(), it.weight.toString()) }
            ?: context.reps.map { WeightSetDraft(reps = it.toString()) }.ifEmpty { listOf(WeightSetDraft()) }
    }
    var rows by remember(context.id) { mutableStateOf(initial) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmsDiscard by remember { mutableStateOf(false) }
    val reps = rows.mapNotNull { it.reps.toIntOrNull() }
    val previous = sessions.lastOrNull { it.id != context.id && reps.size == rows.size && it.matches(reps) }
    // Shown next to each set: the last session with the same number of sets, even if reps changed.
    val reference = previous ?: sessions.filter { it.id != context.id && it.sets.size == rows.size }.maxByOrNull { it.timestamp }
    val close = {
        if (!saving) {
            if (rows != initial) confirmsDiscard = true else onDismiss()
        }
    }
    val currentDirty by rememberUpdatedState(rows != initial)
    val currentSaving by rememberUpdatedState(saving)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { value ->
        if (value == SheetValue.Hidden && (currentSaving || currentDirty)) {
            if (!currentSaving) confirmsDiscard = true
            false
        } else true
    })
    val save = {
        if (!saving) {
            val sets = rows.mapNotNull { it.value() }
            if (sets.size != rows.size) {
                error = "Controlla ripetizioni e pesi di tutte le serie."
            } else {
                error = null
                saving = true
                onSave(WorkoutWeightSession(context.id, context.timestamp, sets), {
                    saving = false
                    onDismiss()
                }, { saving = false; error = it })
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = sheetState,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !saving)
    ) {
        Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (context.session == null) "Registra pesi" else "Modifica pesi",
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${context.name} · i kg salgono o scendono di 2,5. Puoi anche scriverli.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (context.session == null) {
                    if (previous != null) {
                        FilledTonalButton(onClick = {
                            rows = rows.mapIndexed { index, row -> row.copy(weight = previous.sets[index].weight.toString()) }
                            error = null
                        }, enabled = !saving) { Text("Usa gli ultimi pesi") }
                        Text("Dall’allenamento del ${sessionDate(previous.timestamp)}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                rows.forEachIndexed { index, row ->
                    val last = reference?.sets?.getOrNull(index)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Serie ${index + 1}", style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                if (last != null) Text("Ultima volta: ${last.reps} × ${sessionWeight(last.weight)} kg",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (rows.size > 1) {
                                    IconButton(onClick = { rows = rows.filterIndexed { i, _ -> i != index } }, enabled = !saving) {
                                        Icon(Icons.Filled.Close, contentDescription = "Rimuovi serie ${index + 1}")
                                    }
                                }
                            }
                            // One stepper per line: two side by side don't fit a 360 dp phone.
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Ripetizioni", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                StepperField(
                                    value = row.reps, unit = "rip.", description = "Ripetizioni serie ${index + 1}",
                                    keyboard = KeyboardType.Number, enabled = !saving, width = 80.dp,
                                    onMinus = { rows = rows.update(index) { it.copy(reps = steppedReps(it.reps, -1)) } },
                                    onPlus = { rows = rows.update(index) { it.copy(reps = steppedReps(it.reps, 1)) } },
                                    onValue = { v -> rows = rows.update(index) { it.copy(reps = v) } }
                                )
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Peso", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                StepperField(
                                    value = row.weight, unit = "kg", description = "Peso (kg) serie ${index + 1}",
                                    keyboard = KeyboardType.Decimal, enabled = !saving, width = 80.dp,
                                    onMinus = { rows = rows.update(index) { it.copy(weight = steppedWeight(it.weight, last?.weight, -WEIGHT_STEP)) } },
                                    onPlus = { rows = rows.update(index) { it.copy(weight = steppedWeight(it.weight, last?.weight, WEIGHT_STEP)) } },
                                    onValue = { v -> rows = rows.update(index) { it.copy(weight = v) } }
                                )
                            }
                        }
                    }
                }
                if (rows.size < 20) {
                    TextButton(onClick = { rows = rows + (rows.lastOrNull()?.copy() ?: WeightSetDraft()) }, enabled = !saving,
                        modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Aggiungi serie")
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (saving) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(Modifier.size(20.dp)); Text("Salvataggio pesi…")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = close, enabled = !saving, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Annulla") }
                Button(onClick = save, enabled = !saving, modifier = Modifier.weight(2f).heightIn(min = 52.dp)) {
                    Text("Salva pesi", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (confirmsDiscard) {
        AlertDialog(onDismissRequest = { confirmsDiscard = false }, title = { Text("Scartare i pesi inseriti?") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Scarta modifiche") } },
            dismissButton = { TextButton(onClick = { confirmsDiscard = false }) { Text("Continua a modificare") } })
    }
}

private fun <T> List<T>.update(index: Int, change: (T) -> T): List<T> = mapIndexed { i, item -> if (i == index) change(item) else item }

@Composable
private fun StepperField(
    value: String, unit: String, description: String, keyboard: KeyboardType, enabled: Boolean, width: Dp,
    onMinus: () -> Unit, onPlus: () -> Unit, onValue: (String) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        FilledTonalIconButton(onClick = onMinus, enabled = enabled) {
            Icon(com.matthew.sportiliapp.ui.theme.MinusIcon, contentDescription = "Meno ${description.lowercase()}")
        }
        OutlinedTextField(
            value = value, onValueChange = onValue, singleLine = true, enabled = enabled,
            suffix = { Text(unit, style = MaterialTheme.typography.labelSmall) },
            textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            modifier = Modifier.width(width + 32.dp).semantics { contentDescription = description }
        )
        FilledTonalIconButton(onClick = onPlus, enabled = enabled) {
            Icon(Icons.Filled.Add, contentDescription = "Più ${description.lowercase()}")
        }
    }
}

internal fun sessionDate(timestamp: Long): String = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.ITALIAN).format(Date(timestamp))
internal fun sessionWeight(weight: Double) = java.text.NumberFormat.getNumberInstance(Locale.ITALIAN).apply {
    maximumFractionDigits = 2
}.format(weight)

@Composable
internal fun WeightSessionHistoryCard(
    session: WorkoutWeightSession, previous: WorkoutWeightSession?,
    onEdit: () -> Unit,
    onDelete: (() -> Unit, (String) -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var confirmsDelete by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(sessionDate(session.timestamp), style = MaterialTheme.typography.titleSmall)
            Text(session.sets.joinToString(" · ") { "${it.reps} × ${sessionWeight(it.weight)} kg" })
            TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Chiudi dettagli" else "Dettagli serie") }
            if (expanded) {
                session.sets.forEachIndexed { index, set ->
                    Text("Serie ${index + 1}: ${set.reps} rip. × ${sessionWeight(set.weight)} kg")
                    previous?.let {
                        Text("Precedente: ${sessionWeight(it.sets[index].weight)} kg · ${sessionDate(it.timestamp)}",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                TextButton(onClick = onEdit, enabled = !deleting) { Text("Modifica pesi") }
                TextButton(onClick = { confirmsDelete = true }, enabled = !deleting) { Text("Elimina pesi") }
                if (deleting) CircularProgressIndicator()
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    if (confirmsDelete) {
        AlertDialog(onDismissRequest = { confirmsDelete = false },
            title = { Text("Eliminare questa registrazione di pesi?") },
            confirmButton = { TextButton(onClick = {
                confirmsDelete = false
                if (!deleting) {
                    deleting = true
                    error = null
                    onDelete({ deleting = false }, { deleting = false; error = it })
                }
            }) { Text("Elimina pesi") } },
            dismissButton = { TextButton(onClick = { confirmsDelete = false }) { Text("Annulla") } })
    }
}
