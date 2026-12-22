package com.matthew.sportiliapp.scheda

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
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

/** Lets the editor also save one weight for the whole exercise. */
internal class SingleWeightEntry(val lastWeight: Double?, val onSave: (Double, () -> Unit, (String) -> Unit) -> Unit)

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
    single: SingleWeightEntry? = null,
    onSave: (WorkoutWeightSession, () -> Unit, (String) -> Unit) -> Unit
) {
    val offersSingle = single != null && context.session == null
    var isSingle by remember(context.id) { mutableStateOf(offersSingle) }
    var singleWeight by remember(context.id) { mutableStateOf("") }
    val initial = remember(context.id) {
        context.session?.sets?.map { WeightSetDraft(it.reps.toString(), preciseWeight(it.weight)) }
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
    val isDirty = rows != initial || singleWeight.isNotBlank()
    val close = {
        if (!saving) {
            if (isDirty) confirmsDiscard = true else onDismiss()
        }
    }
    val currentDirty by rememberUpdatedState(isDirty)
    val currentSaving by rememberUpdatedState(saving)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { value ->
        if (value == SheetValue.Hidden && (currentSaving || currentDirty)) {
            if (!currentSaving) confirmsDiscard = true
            false
        } else true
    })
    val save: () -> Unit = {
        if (saving) Unit
        else if (isSingle && single != null) {
            val weight = parsedWeightInput(singleWeight)
            if (weight == null) error = "Inserisci un numero maggiore di zero."
            else {
                error = null
                saving = true
                single.onSave(weight, { saving = false; onDismiss() }, { saving = false; error = it })
            }
        } else {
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
                Text(if (context.session != null) "Modifica pesi" else if (offersSingle) "Registra peso" else "Registra pesi",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp), fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp))
                Text(
                    listOfNotNull(context.name, prescriptionLabel(context.reps), "i kg salgono o scendono di 2,5".takeIf { !isSingle }).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (offersSingle) SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    listOf("Peso singolo", "Pesi per serie").forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = isSingle == (index == 0), enabled = !saving,
                            onClick = { isSingle = index == 0; error = null },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.sportiliStatusColors.warningContainer,
                                activeContentColor = MaterialTheme.sportiliStatusColors.onWarningContainer)
                        ) { Text(label, fontWeight = FontWeight.SemiBold) }
                    }
                }
                if (isSingle && single != null) SingleWeightFields(
                    value = singleWeight, lastWeight = single.lastWeight, error = error, enabled = !saving,
                    onValue = { singleWeight = it; error = null }, onDone = save
                )
                if (isSingle) Spacer(Modifier.height(4.dp))
                if (!isSingle && context.session == null && previous != null) {
                    FilledTonalButton(
                        onClick = {
                            rows = rows.mapIndexed { index, row -> row.copy(weight = preciseWeight(previous.sets[index].weight)) }
                            error = null
                        },
                        enabled = !saving,
                        modifier = Modifier.heightIn(min = 40.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.sportiliStatusColors.warningContainer,
                            contentColor = MaterialTheme.sportiliStatusColors.onWarningContainer)
                    ) {
                        Icon(com.matthew.sportiliapp.ui.theme.CopyIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Usa i pesi dell’ultima volta", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                if (!isSingle) rows.forEachIndexed { index, row ->
                    val last = reference?.sets?.getOrNull(index)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Serie ${index + 1}", style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                if (last != null) Text("Ultima volta: ${last.reps} × ${sessionWeight(last.weight)}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                // Only sets added here can be removed; the card's own sets stay.
                                if (rows.size > 1 && index >= context.reps.size.coerceAtLeast(1)) {
                                    IconButton(onClick = { rows = rows.filterIndexed { i, _ -> i != index } }, enabled = !saving,
                                        modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.Close, contentDescription = "Rimuovi serie ${index + 1}", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            val repsStepper = @Composable { labelled: Boolean ->
                                StepperField(
                                    value = row.reps, unit = "rip.", description = "Ripetizioni serie ${index + 1}",
                                    keyboard = KeyboardType.Number, enabled = !saving, width = 48.dp,
                                    onMinus = { rows = rows.update(index) { it.copy(reps = steppedReps(it.reps, -1)) } },
                                    onPlus = { rows = rows.update(index) { it.copy(reps = steppedReps(it.reps, 1)) } },
                                    onValue = { v -> rows = rows.update(index) { it.copy(reps = v) } }
                                )
                            }
                            val weightStepper = @Composable { labelled: Boolean ->
                                StepperField(
                                    value = row.weight, unit = "kg", description = "Peso (kg) serie ${index + 1}",
                                    keyboard = KeyboardType.Decimal, enabled = !saving, width = 72.dp,
                                    onMinus = { rows = rows.update(index) { it.copy(weight = steppedWeight(it.weight, last?.weight, -WEIGHT_STEP)) } },
                                    onPlus = { rows = rows.update(index) { it.copy(weight = steppedWeight(it.weight, last?.weight, WEIGHT_STEP)) } },
                                    onValue = { v -> rows = rows.update(index) { it.copy(weight = v) } }
                                )
                            }
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                // Side by side as in the design; one per line when they don't fit (small phones, large text).
                                val fits = maxWidth >= 300.dp && LocalDensity.current.fontScale < 1.3f
                                if (fits) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically) {
                                        repsStepper(false); weightStepper(false)
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Text("Ripetizioni", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                            repsStepper(true)
                                        }
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Text("Peso", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                            weightStepper(true)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (!isSingle && rows.size < 20) {
                    TextButton(onClick = { rows = rows + (rows.lastOrNull()?.copy() ?: WeightSetDraft()) }, enabled = !saving,
                        modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Aggiungi serie")
                    }
                }
                error?.takeIf { !isSingle }?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (saving) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(Modifier.size(20.dp)); Text(if (isSingle) "Salvataggio peso…" else "Salvataggio pesi…")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = close, enabled = !saving, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Annulla") }
                Button(onClick = save, enabled = !saving, modifier = Modifier.weight(2f).heightIn(min = 52.dp)) {
                    Text(if (isSingle) "Salva" else "Salva pesi", fontWeight = FontWeight.Bold)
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

/** One weight for the whole exercise: typed, or moved by one step from the last one. */
@Composable
private fun SingleWeightFields(
    value: String, lastWeight: Double?, error: String?, enabled: Boolean, onValue: (String) -> Unit, onDone: () -> Unit
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val muted = IconButtonDefaults.filledIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface)
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // The top padding lines the buttons up with the text field, below its floating label.
        FilledIconButton(onClick = { onValue(steppedWeight(value, lastWeight, -WEIGHT_STEP)) }, enabled = enabled, colors = muted,
            modifier = Modifier.padding(top = 12.dp).size(48.dp)) {
            Icon(com.matthew.sportiliapp.ui.theme.MinusIcon, contentDescription = "Togli 2,5 kg")
        }
        OutlinedTextField(
            value = value, onValueChange = onValue, label = { Text("Peso (kg)") }, singleLine = true, enabled = enabled,
            isError = error != null, supportingText = { Text(error ?: "Ad esempio 47,5.") },
            textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.weight(1f).focusRequester(focus)
        )
        FilledIconButton(onClick = { onValue(steppedWeight(value, lastWeight, WEIGHT_STEP)) }, enabled = enabled, colors = muted,
            modifier = Modifier.padding(top = 12.dp).size(48.dp)) {
            Icon(Icons.Filled.Add, contentDescription = "Aggiungi 2,5 kg")
        }
    }
    lastWeight?.let { last ->
        AssistChip(onClick = { onValue(preciseWeight(last)) }, enabled = enabled,
            label = { Text("Usa ultimo peso · ${sessionWeight(last)} kg") },
            leadingIcon = { Icon(com.matthew.sportiliapp.ui.theme.CopyIcon, contentDescription = null, modifier = Modifier.size(18.dp)) })
    }
}

private fun <T> List<T>.update(index: Int, change: (T) -> T): List<T> = mapIndexed { i, item -> if (i == index) change(item) else item }

@Composable
private fun StepperField(
    value: String, unit: String, description: String, keyboard: KeyboardType, enabled: Boolean, width: Dp,
    onMinus: () -> Unit, onPlus: () -> Unit, onValue: (String) -> Unit
) {
    val muted = MaterialTheme.colorScheme.surfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        FilledIconButton(onClick = onMinus, enabled = enabled, modifier = Modifier.size(40.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = muted, contentColor = MaterialTheme.colorScheme.onSurface)) {
            Icon(com.matthew.sportiliapp.ui.theme.MinusIcon, contentDescription = "Meno ${description.lowercase()}", modifier = Modifier.size(18.dp))
        }
        Row(Modifier.width(width), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
            BasicTextField(
                value = value, onValueChange = onValue, singleLine = true, enabled = enabled,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                modifier = Modifier.weight(1f, fill = false).widthIn(min = 12.dp).semantics { contentDescription = description }
            )
            Text(" $unit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.padding(bottom = 2.dp))
        }
        FilledIconButton(onClick = onPlus, enabled = enabled, modifier = Modifier.size(40.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = muted, contentColor = MaterialTheme.colorScheme.onSurface)) {
            Icon(Icons.Filled.Add, contentDescription = "Più ${description.lowercase()}", modifier = Modifier.size(18.dp))
        }
    }
}

/** "4 × 8" when every set has the same reps, "8-8-6" otherwise. */
internal fun prescriptionLabel(reps: List<Int>): String? = when {
    reps.isEmpty() -> null
    reps.distinct().size == 1 -> "${reps.size} × ${reps.first()}"
    else -> reps.joinToString("-")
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
