package com.matthew.sportiliapp.scheda
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import com.matthew.sportiliapp.ui.theme.pageTopBarColors
import com.matthew.sportiliapp.model.ActiveWorkout
import com.matthew.sportiliapp.model.workoutExercises
import com.matthew.sportiliapp.model.workoutRepetitions
import com.matthew.sportiliapp.nativefeatures.CurrentWorkoutStore
import com.matthew.sportiliapp.nativefeatures.WorkoutNotification
import com.matthew.sportiliapp.openTab
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.matthew.sportiliapp.model.ExerciseDataKey
import com.matthew.sportiliapp.model.UserExerciseData
import com.matthew.sportiliapp.model.WorkoutWeightSession
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import com.matthew.sportiliapp.model.Esercizio
import com.matthew.sportiliapp.model.Giorno
import com.matthew.sportiliapp.model.GruppoMuscolare
import com.matthew.sportiliapp.model.SchedaViewModel
import com.matthew.sportiliapp.ui.theme.SportiliAppTheme
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiornoScreen(navController: NavHostController, giornoId: String, viewModel: SchedaViewModel) {
    val scheda by viewModel.scheda.observeAsState()
    val isLoading by viewModel.isLoading.observeAsState(true)
    val giorno = scheda?.giorni?.get(giornoId)
    val exerciseData by viewModel.userExerciseData.observeAsState(initial = emptyMap())
    val allSessions by viewModel.weightSessions.observeAsState(initial = emptyMap())
    val doneToday = remember(giorno, exerciseData, allSessions) {
        // Exercise ids repeat across groups (esercizio1, esercizio2…): key by group and exercise.
        giorno?.gruppiMuscolari?.entries?.flatMap { (groupId, group) ->
            group.esercizi.entries
                .filter { (_, e) -> isLoggedToday(e.name, viewModel::exerciseKeyFromName, exerciseData, allSessions) }
                .map { (exerciseId, _) -> "$groupId/$exerciseId" }
        }?.toSet().orEmpty()
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val code = viewModel.getCurrentUserCode().orEmpty()
    val exercises = remember(giorno) { giorno?.let(::workoutExercises).orEmpty() }
    val running by CurrentWorkoutStore.value.collectAsState()
    val workoutScope = scheda?.let { ActiveWorkout.scope(code, it, giornoId) }
    // The trainer may have changed the day since the start: count the exercises as they are now.
    val active = running?.takeIf { it.scope == workoutScope }?.copy(exercises = exercises)
    var confirmsFinish by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var confirmsReplace by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        WorkoutNotification.sync(context)
    }
    val start = {
        if (workoutScope != null && giorno != null) {
            CurrentWorkoutStore.start(context, ActiveWorkout(workoutScope, giorno.name, exercises, System.currentTimeMillis()))
            if (Build.VERSION.SDK_INT >= 33) notifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val finish = {
        if (CurrentWorkoutStore.finish(context, active?.id) != null) scope.launch {
            val result = snackbar.showSnackbar("Allenamento salvato nei Progressi", actionLabel = "Vedi", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) navController.openTab("progressi")
        }
        Unit
    }
    var showTimer by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }

    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            // Kept while it slides away, after the workout is gone.
            var shown by remember { androidx.compose.runtime.mutableStateOf(active) }
            if (active != null) shown = active
            AnimatedVisibility(visible = active != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                shown?.let { workout ->
                    ActiveWorkoutBar(workout) { if (workout.isFinished) finish() else confirmsFinish = true }
                }
            }
        },
        topBar = {
            TopAppBar(
                colors = pageTopBarColors(),
                scrollBehavior = scroll,
                title = {
                    Column {
                        Text(text = giorno?.name ?: "Giorno", maxLines = 2, overflow = TextOverflow.Ellipsis)
                        giorno?.let { daySummary(it) }?.let { summary ->
                            Text(
                                summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    IconButton(onClick = { showTimer = true }) {
                        Icon(com.matthew.sportiliapp.ui.theme.TimerIcon, contentDescription = "Timer di recupero",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        },
        content = { padding ->
            if (giorno != null) {
                val groups = giorno.gruppiMuscolari.entries.toList()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
                ) {
                    item(key = "header") {
                        val current by androidx.compose.runtime.remember {
                            androidx.compose.runtime.derivedStateOf { (listState.firstVisibleItemIndex - 1).coerceAtLeast(0) }
                        }
                        DayHeader(
                            startCard = if (active == null) {
                                {
                                    WorkoutStartCard(
                                        runningElsewhere = running?.name,
                                        enabled = code.isNotEmpty() && exercises.isNotEmpty(),
                                        onStart = { if (running == null) start() else confirmsReplace = true }
                                    )
                                }
                            } else null,
                            groups = groups.map { it.value.nome to it.value.esercizi.size },
                            selected = current,
                            onGroup = { index -> scope.launch { listState.animateScrollToItem(index + 1) } }
                        )
                    }
                    items(groups, key = { it.key }) { (gruppoId, gruppo) ->
                        GruppoSection(gruppo = gruppo, navController, gruppoId, giornoId, doneToday, tracking = { exerciseId, esercizio ->
                            active?.exercises?.firstOrNull { it.key == "$gruppoId/$exerciseId" }?.let { exercise ->
                                SetTracking(exercise, workoutRepetitions(esercizio.serie), active) { checks ->
                                    CurrentWorkoutStore.toggle(context, active.id, checks, exercises)
                                }
                            }
                        })
                    }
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
                            Text("Caricamento esercizi...")
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Text(
                                text = "Questo giorno non è disponibile al momento.",
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(onClick = { navController.popBackStack() }) {
                                Text("Torna alla scheda")
                            }
                        }
                    }
                }
            }
        }
    )
    if (confirmsFinish) active?.let {
        FinishWorkoutDialog(it, onDismiss = { confirmsFinish = false }, onConfirm = { confirmsFinish = false; finish() })
    }
    if (confirmsReplace) running?.let {
        ReplaceWorkoutDialog(it, onDismiss = { confirmsReplace = false }, onConfirm = { confirmsReplace = false; start() })
    }
    if (showTimer) {
        ModalBottomSheet(
            onDismissRequest = { showTimer = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) { TimerSheet(riposo = "90") }
    }
}

internal fun daySummary(giorno: Giorno): String {
    val groups = giorno.gruppiMuscolari.size
    val exercises = giorno.gruppiMuscolari.values.sumOf { it.esercizi.size }
    val groupLabel = if (groups == 1) "1 gruppo" else "$groups gruppi"
    val exerciseLabel = if (exercises == 1) "1 esercizio" else "$exercises esercizi"
    return "$groupLabel · $exerciseLabel"
}

@Composable
internal fun GruppoSection(gruppo: GruppoMuscolare, navController: NavHostController, gruppoId: String, giornoId: String, doneToday: Set<String> = emptySet(),
    tracking: (String, Esercizio) -> SetTracking? = { _, _ -> null }) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).semantics(mergeDescendants = true) { heading() },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = gruppo.nome,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }
        gruppo.esercizi.forEach { (esercizioId, esercizio) ->
            key(esercizioId) {
                EsercizioRow(esercizio = esercizio, weightsSaved = "$gruppoId/$esercizioId" in doneToday,
                    tracking = tracking(esercizioId, esercizio)) {
                    // Passa solo gli ID nella route
                    navController.navigate("esercizio/$giornoId/$gruppoId/$esercizioId")
                }
            }
        }
    }
}

/** Compact row: picture, name, prescription and rest as pills. A superset is a tinted box with one row per part. */
@Composable
internal fun EsercizioRow(esercizio: Esercizio, weightsSaved: Boolean = false, tracking: SetTracking? = null, onClick: () -> Unit) {
    val parts = exerciseNameParts(esercizio.name)
    if (parts.size > 1) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Superset · ${parts.size} esercizi di fila",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.sportiliStatusColors.onWarningContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).semantics { heading() }
                )
                parts.forEachIndexed { index, part ->
                    val serie = partSerie(esercizio.serie, parts.size, index) ?: if (index == 0) esercizio.serie else ""
                    val rest = if (index == parts.lastIndex) restLabel(esercizio.riposo) else "—"
                    ExerciseRowCard(part, serie, rest, weightsSaved && index == 0, onClick = onClick)
                }
                // The parts are done one after the other: one set of buttons for all of them.
                tracking?.let {
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = exerciseBorder(it.isDone)) {
                        SetTracker(it)
                    }
                }
            }
        }
    } else {
        ExerciseRowCard(esercizio.name, esercizio.serie, restLabel(esercizio.riposo), weightsSaved, tracking, onClick)
    }
}

/** Prescription of one part of a superset ("4x10 + 4x12"); null when the parts don't match the exercises. */
internal fun partSerie(serie: String, parts: Int, index: Int): String? =
    serie.split("+").map { it.trim() }.filter { it.isNotEmpty() }.takeIf { it.size == parts }?.get(index)

/** Green once every set is ticked. */
@Composable
private fun exerciseBorder(done: Boolean) =
    if (done) BorderStroke(1.5.dp, MaterialTheme.sportiliStatusColors.onSuccessContainer.copy(alpha = 0.55f))
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

/** The top opens the exercise; the sets below, shown while training, are separate targets. */
@Composable
private fun ExerciseRowCard(name: String, serie: String, rest: String?, weightsSaved: Boolean, tracking: SetTracking? = null, onClick: () -> Unit) {
    val largeText = LocalDensity.current.fontScale >= 1.3f
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = exerciseBorder(tracking?.isDone == true)
    ) {
        Column {
            Row(
                modifier = Modifier.clickable(role = Role.Button, onClick = onClick)
                    .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (largeText) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExerciseThumbnail(name, size = 72.dp)
                        ExerciseRowText(name, serie, rest, weightsSaved)
                    }
                } else {
                    ExerciseThumbnail(name, size = 56.dp)
                    Column(Modifier.weight(1f)) { ExerciseRowText(name, serie, rest, weightsSaved) }
                }
                Icon(
                    com.matthew.sportiliapp.ui.theme.ChevronRightIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp)
                )
            }
            tracking?.let { SetTracker(it) }
        }
    }
}

@Composable
private fun ExerciseRowText(name: String, serie: String, rest: String?, weightsSaved: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), fontWeight = FontWeight.Bold)
        PrescriptionChips(serie, rest, weightsSaved)
    }
}

/** Start card, while the day is not being trained, and quick jumps to each muscle group. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayHeader(startCard: (@Composable () -> Unit)?, groups: List<Pair<String, Int>>, selected: Int, onGroup: (Int) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        startCard?.invoke()
        if (groups.size > 1) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                groups.forEachIndexed { index, (name, count) ->
                    val on = index == selected
                    Surface(
                        onClick = { onGroup(index) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface,
                        contentColor = if (on) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Text("$name · $count", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
        }
    }
}

/** True when any part of the exercise has a weight saved today, single or per set. */
internal fun isLoggedToday(
    name: String,
    keyFor: (String) -> String,
    data: Map<String, UserExerciseData>,
    sessions: Map<String, List<WorkoutWeightSession>>,
    now: Long = System.currentTimeMillis()
): Boolean {
    fun sameDay(ts: Long): Boolean {
        val a = java.util.Calendar.getInstance().apply { timeInMillis = ts }
        val b = java.util.Calendar.getInstance().apply { timeInMillis = now }
        return a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR) &&
            a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR)
    }
    return exerciseNameParts(name).any { part ->
        val logs = data[keyFor(part)]?.weightLogs?.values.orEmpty()
        logs.any { entry -> entry.timestamp?.let(::sameDay) == true } ||
            sessions[ExerciseDataKey.canonical(part)].orEmpty().any { sameDay(it.timestamp) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrescriptionChips(serie: String, rest: String?, weightsSaved: Boolean = false) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (serie.isNotBlank()) {
            PrescriptionChip(serie, MaterialTheme.sportiliStatusColors.warningContainer, MaterialTheme.sportiliStatusColors.onWarningContainer)
        }
        rest?.takeIf { it.isNotBlank() }?.let {
            PrescriptionChip(it, MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.onSurfaceVariant,
                description = if (it == "—") "Nessun recupero" else "Recupero $it")
        }
        if (weightsSaved) SavedWeightsChip()
    }
}

@Composable
private fun PrescriptionChip(text: String, container: Color, content: Color, description: String? = null) {
    Text(
        text,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
        fontWeight = FontWeight.SemiBold,
        color = content
    )
}

@Composable
private fun SupersetPart(part: String, index: Int, count: Int, largeText: Boolean) {
    if (largeText) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ExercisePartLabel(part, index, count)
            ExerciseThumbnail(part, size = 56.dp)
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ExerciseThumbnail(part, size = 44.dp)
            Column(Modifier.weight(1f)) { ExercisePartLabel(part, index, count) }
        }
    }
}

/** Presentation only: the selected names still go through the existing key resolver. */
internal fun exerciseNameParts(name: String): List<String> = name.split("+")
    .map { it.trim() }.filter { it.isNotEmpty() }
    .ifEmpty { listOf(name.trim()).filter { it.isNotEmpty() } }

@Composable
private fun ExercisePartLabel(part: String, index: Int, count: Int) {
    Text("Parte ${index + 1} di $count", style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(part, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun ExerciseThumbnail(name: String, size: Dp = 64.dp) {
    val imageUrl = exerciseImageUrl(name)
    // A recycled list cell must not retain the previous exercise's painter.
    key(imageUrl) {
        val painter = rememberAsyncImagePainter(model = imageUrl)
        Box(Modifier.size(size).clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Image(painter, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
            when (painter.state) {
                is AsyncImagePainter.State.Success -> Unit
                is AsyncImagePainter.State.Error -> Icon(com.matthew.sportiliapp.ui.theme.ImagePlaceholderIcon,
                    contentDescription = "Immagine non disponibile", tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(22.dp))
                else -> CircularProgressIndicator(Modifier.size(24.dp))
            }
        }
    }
}

internal fun exerciseImageUrl(name: String): String =
    "https://firebasestorage.googleapis.com/v0/b/sportiliapp.appspot.com/o/$name.png?alt=media&token=cd00fa34-6a1f-4fa7-afa5-d80a1ef5cdaa"

@Preview(name = "Giorno nome lungo", showBackground = true, widthDp = 360)
@Preview(
    name = "Giorno superset dark font grande",
    showBackground = true,
    widthDp = 360,
    fontScale = 1.6f,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ExerciseRowPreview() {
    SportiliAppTheme {
        EsercizioRow(
            esercizio = Esercizio(
                name = "Distensioni su panca inclinata + Croci ai cavi dal basso",
                serie = "4 × 8 + 3 × 12",
                riposo = "1' 30\""
            ),
            onClick = {}
        )
    }
}
