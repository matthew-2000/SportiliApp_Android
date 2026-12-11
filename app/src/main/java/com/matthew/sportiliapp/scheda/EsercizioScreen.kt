package com.matthew.sportiliapp.scheda

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import com.matthew.sportiliapp.model.SchedaViewModel
import com.matthew.sportiliapp.model.WeightLogEntry
import com.matthew.sportiliapp.model.WorkoutWeightSession
import com.matthew.sportiliapp.model.ExerciseDataKey
import com.matthew.sportiliapp.model.workoutRepetitions
import com.matthew.sportiliapp.ui.theme.SportiliAppTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EsercizioScreen(
    navController: NavHostController,
    giornoId: String,
    gruppoMuscolareId: String,
    esercizioId: String,
    viewModel: SchedaViewModel,
    actions: ExerciseDetailActions? = null,
) {
    val context = LocalContext.current
    val writes = remember(viewModel, actions) { actions ?: ExerciseDetailActions(viewModel) }
    val scheda by viewModel.scheda.observeAsState()
    val isLoading by viewModel.isLoading.observeAsState(true)
    val esercizio = scheda?.giorni?.get(giornoId)
        ?.gruppiMuscolari?.get(gruppoMuscolareId)?.esercizi?.get(esercizioId)

    val userExerciseData by viewModel.userExerciseData.observeAsState(initial = emptyMap())
    val allSessions by viewModel.weightSessions.observeAsState(initial = emptyMap())
    val sessionsError by viewModel.weightSessionsError.observeAsState()

    val exerciseParts = remember(esercizio) {
        esercizio?.name?.let(::exerciseNameParts) ?: emptyList()
    }

    var selectedPartIndex by remember { mutableStateOf(0) }
    LaunchedEffect(exerciseParts) {
        if (selectedPartIndex >= exerciseParts.size) selectedPartIndex = 0
    }

    val currentPartName = exerciseParts.getOrElse(selectedPartIndex) { esercizio?.name ?: "" }
    val exerciseKey = if (currentPartName.isBlank()) {
        ""
    } else {
        viewModel.exerciseKeyFromName(currentPartName)
    }
    val currentData = userExerciseData[exerciseKey]
    val sessionKey = ExerciseDataKey.canonical(currentPartName)

    val canManageData = esercizio != null && exerciseKey.isNotEmpty()
    val topBarTitle = ""

    // Logs + Note (synced with current key)
    var weightLogs by remember { mutableStateOf<List<WeightLogRecord>>(emptyList()) }
    var noteInput by remember { mutableStateOf("") }
    var dialogExerciseKey by remember { mutableStateOf(exerciseKey) }

    // UI states
    var weightDialogMode by remember { mutableStateOf<WeightDialogMode>(WeightDialogMode.Hidden) }
    var weightInput by remember { mutableStateOf("") }
    var sessionEditor by remember { mutableStateOf<WeightSessionEditorContext?>(null) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var isImageFullScreen by remember { mutableStateOf(false) }
    var pendingDeletionRecord by remember { mutableStateOf<WeightLogRecord?>(null) }
    var alertMessage by remember { mutableStateOf<String?>(null) }
    var isWeightSaving by remember { mutableStateOf(false) }
    var weightInputError by remember { mutableStateOf<String?>(null) }
    var isNoteSaving by remember { mutableStateOf(false) }
    var noteError by remember { mutableStateOf<String?>(null) }
    var confirmsDiscard by remember { mutableStateOf(false) }
    var lastSyncedNote by remember { mutableStateOf("") }
    var lastSyncedKey by remember { mutableStateOf("") }

    val sheetDateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val summaryDateFormatter = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }

    LaunchedEffect(exerciseKey) {
        // reset transients when switching exercise variation
        pendingDeletionRecord = null
        weightDialogMode = WeightDialogMode.Hidden
        weightInput = ""
        weightInputError = null
        isWeightSaving = false
        dialogExerciseKey = exerciseKey
    }
    LaunchedEffect(currentPartName) { sessionEditor = null }

    LaunchedEffect(exerciseKey, currentData?.weightLogs) {
        val logs = currentData?.weightLogs?.mapNotNull { (id, entry) ->
            val w = entry.weight
            val ts = entry.timestamp
            if (w != null && ts != null) WeightLogRecord(id, w, ts) else null
        }?.sortedBy { it.timestamp } ?: emptyList()
        weightLogs = logs
    }

    LaunchedEffect(exerciseKey, currentData?.noteUtente) {
        val remote = currentData?.noteUtente ?: ""
        if (exerciseKey != lastSyncedKey || noteInput == lastSyncedNote || noteInput == remote) {
            noteInput = remote
            lastSyncedNote = remote
            lastSyncedKey = exerciseKey
        }
    }

    val sortedLogs = remember(weightLogs) { weightLogs.sortedBy { it.timestamp } }
    val recentLogs = remember(sortedLogs) { sortedLogs.takeLast(10) }
    val sessions = allSessions[sessionKey].orEmpty()
    val history = (sortedLogs.map { WeightHistoryEntry(single = it) } + sessions.map { WeightHistoryEntry(session = it) })
        .sortedWith(compareByDescending<WeightHistoryEntry> { it.timestamp }.thenByDescending { it.id })
    val prescribedReps = if (exerciseParts.size == 1) workoutRepetitions(esercizio?.serie.orEmpty()) else emptyList()
    val savedNote = currentData?.noteUtente ?: ""
    val isNoteDirty = noteInput != savedNote
    val closeNotes = {
        if (!isNoteSaving) {
            if (isNoteDirty) confirmsDiscard = true
            else showNotesSheet = false
        }
    }
    val openWeightEntrySheet = {
        dialogExerciseKey = exerciseKey
        weightDialogMode = WeightDialogMode.Create
        weightInput = ""
        weightInputError = null
    }

    // Full-screen progress view lives here so it shares the editing dialogs below.
    var showProgress by remember { mutableStateOf(false) }
    var pendingSessionDeletion by remember { mutableStateOf<WorkoutWeightSession?>(null) }
    var historyAction by remember { mutableStateOf<WeightHistoryEntry?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    LaunchedEffect(exerciseKey) { showProgress = false }
    BackHandler(enabled = showProgress) { showProgress = false }
    val openSessionEditor: () -> Unit = { sessionEditor = WeightSessionEditorContext(sessionKey, currentPartName, prescribedReps) }
    val openPrimaryEntry: () -> Unit = { if (prescribedReps.isEmpty()) { openWeightEntrySheet() } else { openSessionEditor() } }
    val openSecondaryEntry: () -> Unit = {
        if (prescribedReps.isEmpty()) {
            sessionEditor = WeightSessionEditorContext(sessionKey, currentPartName, emptyList())
        } else {
            openWeightEntrySheet()
        }
    }
    val maxPoints = remember(sessions, sortedLogs) { progressPoints(sessions, sortedLogs, ProgressMetric.MAX) }
    val best = maxPoints.maxOfOrNull { it.value }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                expandedHeight = if (showProgress) (64 * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp
                    else TopAppBarDefaults.TopAppBarExpandedHeight,
                title = {
                    if (showProgress) Column {
                        Text("Progressi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(currentPartName, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else Text(text = topBarTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = { if (showProgress) showProgress = false else navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (esercizio != null && canManageData) {
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Altre azioni")
                            }
                            DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (prescribedReps.isEmpty()) "Registra pesi per serie" else "Registra un peso singolo") },
                                    onClick = { showMoreMenu = false; openSecondaryEntry() })
                                if (!showProgress && history.isNotEmpty()) DropdownMenuItem(
                                    text = { Text("Tutti i pesi e lo storico") },
                                    onClick = { showMoreMenu = false; showProgress = true })
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (esercizio != null && !showProgress) {
                Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showTimerSheet = true },
                                modifier = Modifier.heightIn(min = 52.dp).semantics { contentDescription = "Apri timer di recupero" },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.sportiliStatusColors.warningContainer,
                                    contentColor = MaterialTheme.sportiliStatusColors.onWarningContainer)
                            ) {
                                Icon(RecoveryTimerIcon, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(esercizio.riposo?.takeIf { it.isNotBlank() } ?: "Recupero", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = openPrimaryEntry,
                                enabled = canManageData,
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (prescribedReps.isEmpty()) "Registra peso" else "Registra pesi", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->

        if (esercizio != null) {
            val ex = esercizio

            val imageUrl = exerciseImageUrl(currentPartName)

            if (showProgress) {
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
                                    onClick = { if (canManageData) { historyAction = entry } }
                                )
                            }
                        }
                    }
                }
            } else
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Single exercise: picture first, then name. Superset: pick the part, then its picture.
                if (exerciseParts.size > 1) {
                    item {
                        Text("Superset · ${exerciseParts.size} parti",
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Seleziona una parte per vedere i suoi pesi e le sue note.", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp))
                        ExerciseVariationPicker(parts = exerciseParts, selectedIndex = selectedPartIndex,
                            onSelected = { selectedPartIndex = it })
                    }
                    item {
                        ExerciseHeroHeader(imageUrl = imageUrl, title = currentPartName,
                            subtitle = null, onTap = { isImageFullScreen = true })
                    }
                } else {
                    item {
                        ExerciseHeroHeader(imageUrl = imageUrl, title = currentPartName,
                            subtitle = null, onTap = { isImageFullScreen = true })
                    }
                    item { ExerciseTitleBlock(title = currentPartName, subtitle = null) }
                }
                item { PrescriptionTiles(serie = ex.serie, riposo = ex.riposo, best = best) }

                item {
                    val last = remember(sessions) { lastTimeRows(sessions) }
                    val latestSingle = sortedLogs.lastOrNull()
                    when {
                        last != null && (latestSingle == null || last.first.timestamp >= latestSingle.timestamp) ->
                            LastTimeCard(last.first, last.second)
                        latestSingle != null -> OutlinedCard {
                            LatestWeightSummary(
                                label = if (sessions.isEmpty()) "Ultimo peso" else "Ultimo peso singolo",
                                weight = latestSingle.weight,
                                previousWeight = sortedLogs.getOrNull(sortedLogs.size - 2)?.weight,
                                dateText = summaryDateFormatter.format(Date(latestSingle.timestamp))
                            )
                        }
                        else -> OutlinedCard {
                            EmptyStateCard(
                                title = "Nessun peso registrato",
                                message = "Registra i pesi di oggi con il pulsante in basso."
                            )
                        }
                    }
                    sessionsError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = viewModel::retryWeightSessions) { Text("Riprova") }
                    }
                }

                if (maxPoints.isNotEmpty()) {
                    item { ProgressPreviewCard(maxPoints, onOpen = { showProgress = true }) }
                }

                ex.notePT?.takeIf { it.isNotBlank() }?.let { note ->
                    item { OutlinedCard { CoachNotesRow(text = note) } }
                }

                item {
                    OutlinedCard {
                        Text("Note personali", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        var expanded by remember(exerciseKey, savedNote) { mutableStateOf(false) }
                        Column {
                            if (savedNote.isBlank()) {
                                Text(
                                    text = "Nessuna nota salvata.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = savedNote,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = if (expanded) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = { expanded = !expanded }) {
                                    Text(if (expanded) "Riduci nota" else "Mostra tutta la nota")
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            NotesPreviewRow(
                                isDirty = isNoteDirty,
                                enabled = canManageData,
                                onTap = { noteError = null; showNotesSheet = true }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }

            if (isImageFullScreen) {
                FullScreenImageDialog(
                    imageUrl = imageUrl,
                    exerciseName = currentPartName,
                    onClose = { isImageFullScreen = false }
                )
            }

            if (showTimerSheet) {
                val timerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showTimerSheet = false },
                    sheetState = timerSheetState
                ) {
                    // TimerSheet è già presente nel progetto
                    TimerSheet(riposo = ex.riposo ?: "", exerciseName = ex.name)
                }
            }

            if (showNotesSheet) {
                val currentSaving by rememberUpdatedState(isNoteSaving)
                val currentDirty by rememberUpdatedState(isNoteDirty)
                val currentCloseNotes by rememberUpdatedState(closeNotes)
                val notesSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true,
                    confirmValueChange = {
                        if (it == SheetValue.Hidden && (currentSaving || currentDirty)) {
                            if (!currentSaving) confirmsDiscard = true
                            false
                        } else true
                    })
                key(isNoteSaving) {
                    ModalBottomSheet(
                        onDismissRequest = { currentCloseNotes() },
                        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !isNoteSaving),
                        sheetState = notesSheetState
                    ) {
                        NotesEditorSheet(
                            title = "Note personali",
                            text = noteInput,
                            savedText = savedNote,
                            canManage = canManageData,
                            isDirty = isNoteDirty,
                            isSaving = isNoteSaving,
                            errorMessage = noteError,
                            onTextChange = { noteInput = it; noteError = null },
                            onClose = closeNotes,
                            onSave = {
                                if (isNoteSaving) return@NotesEditorSheet
                                noteError = null
                                val sanitized = noteInput.trim()
                                isNoteSaving = true
                                writes.updateNote(
                                    exerciseKey,
                                    sanitized.takeIf { it.isNotEmpty() },
                                    {
                                        noteInput = sanitized
                                        lastSyncedNote = sanitized
                                        lastSyncedKey = exerciseKey
                                        isNoteSaving = false
                                        Toast.makeText(context, "Nota salvata", Toast.LENGTH_SHORT).show()
                                        showNotesSheet = false
                                    },
                                    { err ->
                                        isNoteSaving = false
                                        noteError = err
                                    }
                                )
                            },
                            onDelete = {
                                if (isNoteSaving) return@NotesEditorSheet
                                noteError = null
                                isNoteSaving = true
                                writes.updateNote(
                                    exerciseKey,
                                    null,
                                    {
                                        noteInput = ""
                                        lastSyncedNote = ""
                                        lastSyncedKey = exerciseKey
                                        isNoteSaving = false
                                        Toast.makeText(context, "Nota rimossa", Toast.LENGTH_SHORT).show()
                                        showNotesSheet = false
                                    },
                                    { err ->
                                        isNoteSaving = false
                                        noteError = err
                                    }
                                )
                            }
                        )
                    }

                }
            }

            sessionEditor?.let { editor ->
                key(editor.id) {
                    WeightSessionEditor(editor, allSessions[editor.key].orEmpty(),
                        onDismiss = { sessionEditor = null },
                        onSave = { session, success, failure -> viewModel.saveWeightSession(editor.key, session, success, failure) })
                }
            }

            if (weightDialogMode != WeightDialogMode.Hidden) {
                val currentSaving by rememberUpdatedState(isWeightSaving)
                val weightSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true,
                    confirmValueChange = { !currentSaving || it != SheetValue.Hidden })

                val sheetTitle = when (weightDialogMode) {
                    WeightDialogMode.Create -> "Registra peso"
                    is WeightDialogMode.Edit -> "Modifica peso"
                    WeightDialogMode.Hidden -> ""
                }

                val dateLabel = when (weightDialogMode) {
                    is WeightDialogMode.Edit -> "Data della registrazione"
                    WeightDialogMode.Create -> "Data"
                    WeightDialogMode.Hidden -> "Data"
                }

                val dateValue = when (val mode = weightDialogMode) {
                    is WeightDialogMode.Edit -> sheetDateFormatter.format(Date(mode.record.timestamp))
                    WeightDialogMode.Create -> sheetDateFormatter.format(Date())
                    WeightDialogMode.Hidden -> sheetDateFormatter.format(Date())
                }

                key(isWeightSaving) {
                    ModalBottomSheet(
                        onDismissRequest = {
                            if (!isWeightSaving) {
                                weightDialogMode = WeightDialogMode.Hidden
                                weightInput = ""
                                weightInputError = null
                            }
                        },
                        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !isWeightSaving),
                        sheetState = weightSheetState
                    ) {
                        WeightEntrySheet(
                            title = sheetTitle,
                            weightInput = weightInput,
                            canManage = canManageData,
                            isSaving = isWeightSaving,
                            errorMessage = weightInputError,
                            onWeightChange = {
                                weightInput = it
                                weightInputError = null
                            },
                            dateLabel = dateLabel,
                            dateValue = dateValue,
                            lastWeight = if (weightDialogMode == WeightDialogMode.Create) sortedLogs.lastOrNull()?.weight else null,
                            onCancel = {
                                weightDialogMode = WeightDialogMode.Hidden
                                weightInput = ""
                                weightInputError = null
                            },
                            onConfirm = {
                                if (isWeightSaving) return@WeightEntrySheet
                                val parsed = parsedWeightInput(weightInput)
                                if (parsed == null) {
                                    weightInputError = "Inserisci un numero maggiore di zero."
                                    return@WeightEntrySheet
                                }
                                if (dialogExerciseKey.isEmpty()) {
                                    weightInputError = "Impossibile identificare l'esercizio."
                                    return@WeightEntrySheet
                                }
                                weightInputError = null
                                isWeightSaving = true

                                when (val mode = weightDialogMode) {
                                    WeightDialogMode.Create -> {
                                        writes.addWeight(
                                            dialogExerciseKey,
                                            parsed,
                                            { _, entry ->
                                                val w = entry.weight
                                                val ts = entry.timestamp
                                                if (w != null && ts != null) {
                                                    isWeightSaving = false
                                                    Toast.makeText(context, "Peso salvato", Toast.LENGTH_SHORT).show()
                                                    weightDialogMode = WeightDialogMode.Hidden
                                                    weightInput = ""
                                                } else {
                                                    isWeightSaving = false
                                                    weightInputError = "Errore nel salvataggio del peso. Riprova."
                                                }
                                            },
                                            { err ->
                                                isWeightSaving = false
                                                weightInputError = err
                                            }
                                        )
                                    }

                                    is WeightDialogMode.Edit -> {
                                        val record = mode.record
                                        writes.updateWeight(
                                            dialogExerciseKey,
                                            record.id,
                                            parsed,
                                            { entry ->
                                                val w = entry.weight
                                                val ts = entry.timestamp
                                                if (w != null && ts != null) {
                                                    isWeightSaving = false
                                                    Toast.makeText(context, "Peso aggiornato", Toast.LENGTH_SHORT).show()
                                                    weightDialogMode = WeightDialogMode.Hidden
                                                    weightInput = ""
                                                } else {
                                                    isWeightSaving = false
                                                    weightInputError = "Errore nell'aggiornamento del peso. Riprova."
                                                }
                                            },
                                            { err ->
                                                isWeightSaving = false
                                                weightInputError = err
                                            }
                                        )
                                    }

                                    WeightDialogMode.Hidden -> Unit
                                }
                            }
                        )
                    }

                }
            }

            if (confirmsDiscard) {
                AlertDialog(onDismissRequest = { confirmsDiscard = false },
                    title = { Text("Scartare le modifiche alla nota?") },
                    text = { Text("La bozza non è stata salvata.") },
                    confirmButton = { TextButton(onClick = {
                        noteInput = savedNote; lastSyncedNote = savedNote; lastSyncedKey = exerciseKey
                        noteError = null; confirmsDiscard = false; showNotesSheet = false
                    }) { Text("Scarta modifiche") } },
                    dismissButton = { TextButton(onClick = { confirmsDiscard = false }) { Text("Continua a modificare") } })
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
                                sessionEditor = WeightSessionEditorContext(sessionKey, currentPartName, emptyList(), session)
                            } else {
                                val record = entry.single!!
                                dialogExerciseKey = exerciseKey
                                weightDialogMode = WeightDialogMode.Edit(record)
                                weightInput = editingString(record.weight)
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
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Caricamento esercizio...")
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Text(
                            text = "Questo esercizio non è disponibile.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        OutlinedButton(onClick = { navController.popBackStack() }) {
                            Text("Torna indietro")
                        }
                    }
                }
            }
        }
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
