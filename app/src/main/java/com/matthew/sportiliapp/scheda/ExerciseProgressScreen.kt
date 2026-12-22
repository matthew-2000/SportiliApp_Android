package com.matthew.sportiliapp.scheda

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.matthew.sportiliapp.ui.theme.pageTopBarColors
import com.matthew.sportiliapp.model.SchedaViewModel
import com.matthew.sportiliapp.model.WorkoutWeightSession
import com.matthew.sportiliapp.progressi.weightRecords
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Single weights and sets together, newest first. */
internal fun weightHistory(singles: List<WeightLogRecord>, sessions: List<WorkoutWeightSession>): List<WeightHistoryEntry> =
    (singles.map { WeightHistoryEntry(single = it) } + sessions.map { WeightHistoryEntry(session = it) })
        .sortedWith(compareByDescending<WeightHistoryEntry> { it.timestamp }.thenByDescending { it.id })

/**
 * Chart and full history of one exercise, with editing. Opened from the exercise and from the Progressi tab.
 * [sessionKey] finds the weights per set, [exerciseKey] the single ones, which may be under a legacy key.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseProgressScreen(
    name: String,
    sessionKey: String,
    exerciseKey: String,
    viewModel: SchedaViewModel,
    actions: ExerciseDetailActions,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val userExerciseData by viewModel.userExerciseData.observeAsState(initial = emptyMap())
    val allSessions by viewModel.weightSessions.observeAsState(initial = emptyMap())
    val sortedLogs = remember(userExerciseData, exerciseKey) { weightRecords(userExerciseData[exerciseKey]) }
    val sessions = allSessions[sessionKey].orEmpty()
    val history = remember(sortedLogs, sessions) { weightHistory(sortedLogs, sessions) }
    val best = bestWeight(sessions, sortedLogs)

    var historyAction by remember { mutableStateOf<WeightHistoryEntry?>(null) }
    var sessionEditor by remember { mutableStateOf<WeightSessionEditorContext?>(null) }
    var pendingSessionDeletion by remember { mutableStateOf<WorkoutWeightSession?>(null) }
    var pendingDeletionRecord by remember { mutableStateOf<WeightLogRecord?>(null) }
    var editedWeight by remember { mutableStateOf<WeightLogRecord?>(null) }
    var weightInput by remember { mutableStateOf("") }
    var weightInputError by remember { mutableStateOf<String?>(null) }
    var isWeightSaving by remember { mutableStateOf(false) }
    var alertMessage by remember { mutableStateOf<String?>(null) }
    val sheetDateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val summaryDateFormatter = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = pageTopBarColors(),
                expandedHeight = (64 * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp,
                title = {
                    Column {
                        Text("Progressi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(name, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { ProgressChartCard(sessions, sortedLogs) } }
            item {
                OutlinedCard {
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Storico", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Tocca per modificare", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (history.isEmpty()) {
                        Text("Nessun peso registrato.", style = MaterialTheme.typography.bodyMedium)
                    }
                    history.forEachIndexed { index, entry ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        val session = entry.session
                        val value = session?.sets?.maxOf { it.weight } ?: entry.single!!.weight
                        val older = history.drop(index + 1).firstOrNull()
                        val olderValue = older?.let { it.session?.sets?.maxOf { s -> s.weight } ?: it.single?.weight }
                        HistoryRow(
                            timestamp = entry.timestamp,
                            title = "${formatWeight(value)} kg",
                            detail = session?.let { s -> s.sets.joinToString(" · ") { it.reps.toString() } + " rip." } ?: "Peso singolo",
                            delta = olderValue?.let { value - it },
                            isRecord = best != null && value >= best && history.count { h ->
                                (h.session?.sets?.maxOf { it.weight } ?: h.single?.weight) == best } == 1,
                            onClick = { historyAction = entry }
                        )
                    }
                }
            }
        }
    }

    sessionEditor?.let { editor ->
        key(editor.id) {
            WeightSessionEditor(editor, sessions, onDismiss = { sessionEditor = null },
                onSave = { session, success, failure -> viewModel.saveWeightSession(editor.key, session, success, failure) })
        }
    }

    editedWeight?.let { record ->
        val currentSaving by rememberUpdatedState(isWeightSaving)
        val weightSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true,
            confirmValueChange = { !currentSaving || it != SheetValue.Hidden })
        val close = { editedWeight = null; weightInput = ""; weightInputError = null }
        key(isWeightSaving) {
            ModalBottomSheet(
                onDismissRequest = { if (!isWeightSaving) close() },
                properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !isWeightSaving),
                sheetState = weightSheetState
            ) {
                WeightEntrySheet(
                    title = "Modifica peso",
                    weightInput = weightInput,
                    canManage = true,
                    isSaving = isWeightSaving,
                    errorMessage = weightInputError,
                    onWeightChange = { weightInput = it; weightInputError = null },
                    dateLabel = "Data della registrazione",
                    dateValue = sheetDateFormatter.format(Date(record.timestamp)),
                    onCancel = close,
                    onConfirm = {
                        if (isWeightSaving) return@WeightEntrySheet
                        val parsed = parsedWeightInput(weightInput)
                        if (parsed == null) {
                            weightInputError = "Inserisci un numero maggiore di zero."
                            return@WeightEntrySheet
                        }
                        weightInputError = null
                        isWeightSaving = true
                        actions.updateWeight(exerciseKey, record.id, parsed, {
                            isWeightSaving = false
                            Toast.makeText(context, "Peso aggiornato", Toast.LENGTH_SHORT).show()
                            close()
                        }, { err ->
                            isWeightSaving = false
                            weightInputError = err
                        })
                    }
                )
            }
        }
    }

    historyAction?.let { entry ->
        val session = entry.session
        AlertDialog(
            onDismissRequest = { historyAction = null },
            title = { Text(sessionDate(entry.timestamp)) },
            text = {
                Text(session?.sets?.joinToString("\n") { "${it.reps} rip. × ${formatWeight(it.weight)} kg" }
                    ?: "Peso singolo: ${formatWeight(entry.single!!.weight)} kg")
            },
            confirmButton = {
                TextButton(onClick = {
                    historyAction = null
                    if (session != null) {
                        sessionEditor = WeightSessionEditorContext(sessionKey, name, emptyList(), session)
                    } else {
                        editedWeight = entry.single
                        weightInput = editingString(entry.single!!.weight)
                    }
                }) { Text("Modifica") }
            },
            dismissButton = {
                TextButton(onClick = {
                    historyAction = null
                    if (session != null) { pendingSessionDeletion = session } else { pendingDeletionRecord = entry.single }
                }) { Text("Elimina", color = MaterialTheme.colorScheme.error) }
            }
        )
    }

    pendingSessionDeletion?.let { session ->
        AlertDialog(
            onDismissRequest = { pendingSessionDeletion = null },
            title = { Text("Eliminare questa registrazione di pesi?") },
            text = { Text(sessionDate(session.timestamp)) },
            confirmButton = {
                Button(onClick = {
                    pendingSessionDeletion = null
                    viewModel.deleteWeightSession(sessionKey, session.id,
                        { Toast.makeText(context, "Pesi eliminati", Toast.LENGTH_SHORT).show() },
                        { message -> alertMessage = message })
                }) { Text("Elimina pesi") }
            },
            dismissButton = { TextButton(onClick = { pendingSessionDeletion = null }) { Text("Annulla") } }
        )
    }

    pendingDeletionRecord?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingDeletionRecord = null },
            title = { Text("Elimina peso") },
            text = {
                Text(
                    "Vuoi eliminare il peso registrato il ${
                        summaryDateFormatter.format(Date(record.timestamp))
                    }?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (exerciseKey.isEmpty()) {
                            Toast.makeText(context, "Impossibile identificare l'esercizio", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.deleteWeightEntry(
                                exerciseKey,
                                record.id,
                                onSuccess = {
                                    Toast.makeText(context, "Peso eliminato", Toast.LENGTH_SHORT).show()
                                    pendingDeletionRecord = null
                                },
                                onFailure = { err ->
                                    if (err.contains("Connessione internet assente")) {
                                        alertMessage = err
                                    } else {
                                        Toast.makeText(context, "Errore: $err", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }
                ) { Text("Elimina") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletionRecord = null }) {
                    Text("Annulla")
                }
            }
        )
    }

    alertMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { alertMessage = null },
            title = { Text("Connessione assente") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { alertMessage = null }) { Text("OK") }
            }
        )
    }
}
