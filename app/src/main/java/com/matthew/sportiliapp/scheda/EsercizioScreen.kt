package com.matthew.sportiliapp.scheda

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import com.matthew.sportiliapp.ui.theme.pageTopBarColors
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.matthew.sportiliapp.model.ExerciseDataKey
import com.matthew.sportiliapp.model.workoutRepetitions
import com.matthew.sportiliapp.progressi.weightRecords
import androidx.compose.runtime.saveable.rememberSaveable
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
    val giornoForTitle = scheda?.giorni?.get(giornoId)
    val groupForTitle = giornoForTitle?.gruppiMuscolari?.get(gruppoMuscolareId)
    val topBarTitle = esercizio?.name.orEmpty()

    // Note (synced with current key)
    var noteInput by remember { mutableStateOf("") }

    // UI states
    var sessionEditor by remember { mutableStateOf<WeightSessionEditorContext?>(null) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var isImageFullScreen by remember { mutableStateOf(false) }
    var isNoteSaving by remember { mutableStateOf(false) }
    var noteError by remember { mutableStateOf<String?>(null) }
    var confirmsDiscard by remember { mutableStateOf(false) }
    var lastSyncedNote by remember { mutableStateOf("") }
    var lastSyncedKey by remember { mutableStateOf("") }

    val summaryDateFormatter = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }

    LaunchedEffect(currentPartName) { sessionEditor = null }

    LaunchedEffect(exerciseKey, currentData?.noteUtente) {
        val remote = currentData?.noteUtente ?: ""
        if (exerciseKey != lastSyncedKey || noteInput == lastSyncedNote || noteInput == remote) {
            noteInput = remote
            lastSyncedNote = remote
            lastSyncedKey = exerciseKey
        }
    }

    val sortedLogs = remember(currentData) { weightRecords(currentData) }
    val sessions = allSessions[sessionKey].orEmpty()
    val currentSerie = esercizio?.serie.orEmpty().let { serie ->
        if (exerciseParts.size > 1) partSerie(serie, exerciseParts.size, selectedPartIndex) ?: serie else serie
    }
    val prescribedReps = workoutRepetitions(currentSerie)
    val savedNote = currentData?.noteUtente ?: ""
    val isNoteDirty = noteInput != savedNote
    val closeNotes = {
        if (!isNoteSaving) {
            if (isNoteDirty) confirmsDiscard = true
            else showNotesSheet = false
        }
    }
    var showProgress by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showProgress) { showProgress = false }
    val maxPoints = remember(sessions, sortedLogs) { progressPoints(sessions, sortedLogs, ProgressMetric.MAX) }
    val lastMax = maxPoints.lastOrNull()?.value

    if (showProgress && canManageData) {
        ExerciseProgressScreen(currentPartName, sessionKey, exerciseKey, viewModel, writes, onBack = { showProgress = false })
        return
    }

    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = pageTopBarColors(),
                scrollBehavior = scroll,
                title = {
                    Column {
                        Text(text = topBarTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        giornoForTitle?.name?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                }
            )
        },
        bottomBar = {
            if (esercizio != null) {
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
                                Icon(com.matthew.sportiliapp.ui.theme.TimerIcon, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(restLabel(esercizio.riposo) ?: "Recupero", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { sessionEditor = WeightSessionEditorContext(sessionKey, currentPartName, prescribedReps) },
                                enabled = canManageData,
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Registra peso", fontWeight = FontWeight.Bold)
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
                            subtitle = null, chip = listOfNotNull(groupForTitle?.nome, giornoForTitle?.name).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null }, onTap = { isImageFullScreen = true })
                    }
                } else {
                    item {
                        ExerciseHeroHeader(imageUrl = imageUrl, title = currentPartName,
                            subtitle = null, chip = listOfNotNull(groupForTitle?.nome, giornoForTitle?.name).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null }, onTap = { isImageFullScreen = true })
                    }
                    item { ExerciseTitleBlock(title = currentPartName, subtitle = null) }
                }
                item { PrescriptionTiles(serie = currentSerie, riposo = ex.riposo, lastMax = lastMax) }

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
                    PersonalNoteCard(
                        note = savedNote,
                        isDirty = isNoteDirty,
                        enabled = canManageData,
                        onEdit = { noteError = null; showNotesSheet = true }
                    )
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
                    TimerSheet(riposo = ex.riposo ?: "", exerciseName = ex.name, serie = ex.serie)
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
                        single = SingleWeightEntry(sortedLogs.lastOrNull()?.weight) { weight, success, failure ->
                            writes.addWeight(exerciseKey, weight, { _, _ ->
                                Toast.makeText(context, "Peso salvato", Toast.LENGTH_SHORT).show()
                                success()
                            }, failure)
                        },
                        onSave = { session, success, failure -> viewModel.saveWeightSession(editor.key, session, success, failure) })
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
}
