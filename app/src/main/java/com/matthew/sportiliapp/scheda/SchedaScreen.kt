package com.matthew.sportiliapp.scheda

import android.widget.Toast
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.matthew.sportiliapp.model.Giorno
import com.matthew.sportiliapp.model.GruppoMuscolare
import com.matthew.sportiliapp.model.Scheda
import com.matthew.sportiliapp.model.SchedaChangeRequestSchedule
import com.matthew.sportiliapp.model.SchedaViewModel
import com.matthew.sportiliapp.model.WorkoutIssueReport
import com.matthew.sportiliapp.model.ActiveWorkout
import com.matthew.sportiliapp.nativefeatures.CurrentWorkoutStore
import com.matthew.sportiliapp.nativefeatures.WorkoutSurface
import androidx.compose.runtime.collectAsState
import com.matthew.sportiliapp.newadmin.di.ManualInjection
import com.matthew.sportiliapp.ui.theme.SportiliAppTheme
import kotlinx.coroutines.launch
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.matthew.sportiliapp.ui.theme.RefreshLineIcon
import com.matthew.sportiliapp.update.UpdateNoticeHost
import com.matthew.sportiliapp.update.UpdateState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchedaScreen(navController: NavHostController, viewModel: SchedaViewModel) {
    val context = LocalContext.current
    val loadError by viewModel.loadError.observeAsState()
    val scheda by viewModel.scheda.observeAsState()
    val nomeUtente by viewModel.name.observeAsState()
    val isLoading by viewModel.isLoading.observeAsState(true)
    val isOfflineMode by viewModel.isOfflineMode.observeAsState(false)
    val userCode = viewModel.getCurrentUserCode().orEmpty()
    val activeWorkout by CurrentWorkoutStore.value.collectAsState()

    var isCodeVisible by rememberSaveable { mutableStateOf(false) }
    var isRequesting by remember { mutableStateOf(false) }
    var requestError by remember { mutableStateOf<String?>(null) }
    var showOutsideWindowConfirmation by remember { mutableStateOf(false) }
    // Read again each time the overview is composed: returning from a day re-enters composition.
    var lastOpenedDayId by remember { mutableStateOf(WorkoutSurface.lastDayId(context)) }
    val coroutineScope = rememberCoroutineScope()

    fun sendWorkoutChangeRequest() {
        // Recheck after confirmation: the card may have refreshed in the meantime.
        val current = scheda ?: return
        if (isRequesting || current.cambioRichiesto || current.isSchedaValida()) return
        isRequesting = true
        requestError = null
        viewModel.inviaRichiestaCambioScheda(
            onSuccess = { isRequesting = false },
            onError = {
                isRequesting = false
                requestError = "Non riusciamo a inviare la richiesta. Controlla la connessione e riprova."
            }
        )
    }

    Scaffold(
        // The shell around the tabs already leaves room for the system bars.
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
    ) { padding ->
        val refreshing = isLoading && scheda != null
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.padding(padding)
        ) {
        SchedaOverviewContent(
            modifier = Modifier,
            userName = nomeUtente,
            scheda = scheda,
            isLoading = isLoading,
            isOffline = isOfflineMode,
            errorMessage = loadError,
            userCode = userCode,
            isCodeVisible = isCodeVisible,
            isRequesting = isRequesting,
            requestError = requestError,
            onToggleCodeVisibility = { isCodeVisible = !isCodeVisible },
            onRetry = viewModel::refresh,
            lastOpenedDayId = lastOpenedDayId,
            activeWorkout = activeWorkout,
            onOpenDay = { id ->
                scheda?.giorni?.get(id)?.let { WorkoutSurface.save(context, id, it, scheda) }
                lastOpenedDayId = id
                navController.navigate("giorno/$id")
            },
            onRequestNewWorkout = {
                if (!isRequesting) {
                    if (SchedaChangeRequestSchedule.isWithinWindow()) {
                        sendWorkoutChangeRequest()
                    } else {
                        showOutsideWindowConfirmation = true
                    }
                }
            }
        )
        }
    }

    if (showOutsideWindowConfirmation) {
        AlertDialog(
            onDismissRequest = { showOutsideWindowConfirmation = false },
            title = { Text("Richiesta fuori orario") },
            text = { Text(SchedaChangeRequestSchedule.outsideWindowMessage) },
            confirmButton = {
                TextButton(onClick = {
                    showOutsideWindowConfirmation = false
                    sendWorkoutChangeRequest()
                }) { Text("Invia comunque") }
            },
            dismissButton = {
                TextButton(onClick = { showOutsideWindowConfirmation = false }) { Text("Annulla") }
            }
        )
    }
}

/** Report sheet with its own state; opened from Impostazioni. "Dove" goes at the start of the message text. */
@Composable
internal fun ReportProblemFlow(viewModel: SchedaViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val nomeUtente by viewModel.name.observeAsState()
    val scheda by viewModel.scheda.observeAsState()
    val places = remember(scheda) { reportPlaces(scheda) }
    val lastDay = remember { WorkoutSurface.lastDayId(context) }
    var place by remember(places) {
        mutableStateOf(scheda?.giorni?.get(lastDay)?.name?.takeIf { it in places } ?: places.first())
    }
    var reportMessage by remember { mutableStateOf("") }
    var isSubmittingReport by remember { mutableStateOf(false) }
    var reportError by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val submitReportUseCase = remember { ManualInjection.submitWorkoutIssueReportUseCase }
    ReportProblemSheet(
        places = places,
        place = place,
        onPlaceChange = { place = it },
        message = reportMessage,
        onMessageChange = {
            reportMessage = it.take(REPORT_MAX_LENGTH)
            if (!reportError.isNullOrEmpty()) reportError = null
        },
        isSubmitting = isSubmittingReport,
        errorMessage = reportError,
        onDismiss = { if (!isSubmittingReport) onClose() },
        onSubmit = {
            val trimmed = reportMessage.trim()
            if (trimmed.isEmpty()) {
                reportError = "Scrivi cosa non va"
                return@ReportProblemSheet
            }
            val code = viewModel.getCurrentUserCode()
            if (code.isNullOrBlank()) {
                reportError = "Codice utente non disponibile. Effettua di nuovo l'accesso."
                return@ReportProblemSheet
            }
            isSubmittingReport = true
            coroutineScope.launch {
                val result = submitReportUseCase(
                    WorkoutIssueReport(userCode = code, userName = nomeUtente.orEmpty(), message = reportText(place, trimmed))
                )
                isSubmittingReport = false
                if (result.isSuccess) {
                    Toast.makeText(context, "Segnalazione inviata", Toast.LENGTH_SHORT).show()
                    onClose()
                } else {
                    reportError = "Invio non riuscito. Controlla la connessione e riprova."
                }
            }
        }
    )
}

internal const val REPORT_MAX_LENGTH = 500
internal const val REPORT_GENERAL = "Scheda in generale"

/** "Scheda in generale", then each day and each of its exercises ("Giorno A · Panca piana"). */
internal fun reportPlaces(scheda: Scheda?): List<String> = buildList {
    add(REPORT_GENERAL)
    scheda?.giorni?.values?.forEach { day ->
        add(day.name)
        day.gruppiMuscolari.values.forEach { group -> group.esercizi.values.forEach { add("${day.name} · ${it.name}") } }
    }
}.distinct()

/** The trainer reads the place first; the stored format is unchanged (one message string). */
internal fun reportText(place: String, message: String): String =
    if (place == REPORT_GENERAL) message else "Dove: $place\n$message"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportProblemSheet(
    places: List<String>,
    place: String,
    onPlaceChange: (String) -> Unit,
    message: String,
    onMessageChange: (String) -> Unit,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Segnala un problema", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp).semantics { heading() })
            Text("Il trainer la riceve con il tuo nome e il tuo codice.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { if (!isSubmitting) expanded = it }) {
                OutlinedTextField(
                    value = place, onValueChange = {}, readOnly = true, singleLine = true,
                    label = { Text("Dove") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    places.forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = { onPlaceChange(option); expanded = false })
                    }
                }
            }
            OutlinedTextField(
                value = message,
                onValueChange = onMessageChange,
                label = { Text("Cosa non va") },
                isError = !errorMessage.isNullOrBlank(),
                supportingText = {
                    Row(Modifier.fillMaxWidth()) {
                        Text(errorMessage.orEmpty(), modifier = Modifier.weight(1f))
                        Text("${message.length} / $REPORT_MAX_LENGTH")
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp),
                minLines = 4
            )
            Button(
                onClick = { if (!isSubmitting) onSubmit() },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Invio in corso…", fontWeight = FontWeight.Bold)
                } else Text("Invia al trainer", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun SchedaOverviewContent(
    modifier: Modifier = Modifier,
    userName: String?,
    scheda: Scheda?,
    isLoading: Boolean,
    isOffline: Boolean,
    errorMessage: String?,
    userCode: String,
    isCodeVisible: Boolean,
    isRequesting: Boolean,
    requestError: String?,
    onToggleCodeVisibility: () -> Unit,
    onRetry: () -> Unit,
    onOpenDay: (String) -> Unit,
    onRequestNewWorkout: () -> Unit,
    lastOpenedDayId: String? = null,
    activeWorkout: ActiveWorkout? = null
) {
    when {
        isLoading && scheda == null -> LoadingState(modifier)
        errorMessage != null && (scheda == null || scheda.giorni.isEmpty()) -> MessageState(
            modifier = modifier,
            title = "Non riusciamo a caricare la scheda",
            message = "Controlla la connessione e riprova.",
            icon = Icons.Filled.Warning,
            onRetry = onRetry
        )
        scheda == null || scheda.giorni.isEmpty() -> EmptyState(
            modifier = modifier,
            isOffline = isOffline,
            userCode = userCode,
            isCodeVisible = isCodeVisible,
            onToggleCodeVisibility = onToggleCodeVisibility,
            onRetry = onRetry
        )
        else -> WorkoutOverview(
            modifier = modifier,
            userName = userName,
            scheda = scheda,
            isOffline = isOffline,
            errorMessage = errorMessage,
            userCode = userCode,
            isCodeVisible = isCodeVisible,
            isRequesting = isRequesting,
            requestError = requestError,
            onToggleCodeVisibility = onToggleCodeVisibility,
            onRetry = onRetry,
            onOpenDay = onOpenDay,
            onRequestNewWorkout = onRequestNewWorkout,
            lastOpenedDayId = lastOpenedDayId,
            activeWorkout = activeWorkout
        )
    }
}

@Composable
private fun WorkoutOverview(
    modifier: Modifier,
    userName: String?,
    scheda: Scheda,
    isOffline: Boolean,
    errorMessage: String?,
    userCode: String,
    isCodeVisible: Boolean,
    isRequesting: Boolean,
    requestError: String?,
    onToggleCodeVisibility: () -> Unit,
    onRetry: () -> Unit,
    onOpenDay: (String) -> Unit,
    onRequestNewWorkout: () -> Unit,
    lastOpenedDayId: String?,
    activeWorkout: ActiveWorkout?
) {
    val days = scheda.giorni.entries.toList()
    val status = workoutStatus(scheda)
    val nextKey = activeWorkout?.dayId?.takeIf(scheda.giorni::containsKey) ?: nextDayKey(days.map { it.key }, lastOpenedDayId)
    val nextDay = days.firstOrNull { it.key == nextKey }?.let { it.key to it.value }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(Modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = SimpleDateFormat("EEEE d MMMM", Locale.ITALIAN).format(Date())
                        .replaceFirstChar { it.titlecase(Locale.ITALIAN) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (userName.isNullOrBlank()) "La tua scheda" else "Ciao $userName",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
            }
        }
        if (UpdateState.available.value != null && UpdateState.bannerVisible.value) {
            item { UpdateNoticeHost() }
        }
        if (isOffline) {
            item { OfflineBanner() }
        } else if (errorMessage != null) {
            item { InlineError(onRetry) }
        }
        item {
            WorkoutProgressCard(
                scheda = scheda,
                status = status,
                nextDay = nextDay,
                isRequesting = isRequesting,
                requestError = requestError,
                onOpenDay = onOpenDay,
                onRequestNewWorkout = onRequestNewWorkout,
                active = activeWorkout?.takeIf { it.dayId == nextKey }
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "I tuoi giorni",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = if (days.size == 1) "1 giorno" else "${days.size} giorni",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                days.forEachIndexed { index, (key, day) ->
                    DayCard(position = index + 1, giorno = day, isLastOpened = key == lastOpenedDayId) { onOpenDay(key) }
                }
            }
        }
        if (status == WorkoutStatus.Active || status == WorkoutStatus.Expiring) {
            workoutEndDate(scheda)?.let { end -> item { WorkoutExpiryNote(end) } }
        }
    }
}

/** "Scheda fino al … Potrai chiederne una nuova dal …": the last valid day and the day requests open. */
@Composable
private fun WorkoutExpiryNote(end: Date) {
    val format = SimpleDateFormat("d MMM", Locale.ITALIAN)
    val lastDay = Calendar.getInstance().apply { time = end; add(Calendar.DAY_OF_YEAR, -1) }.time
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(RefreshLineIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(
                buildAnnotatedString {
                    append("Scheda fino al ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) {
                        append(format.format(lastDay))
                    }
                    append(". Potrai chiederne una nuova dal ${format.format(end)}.")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal enum class WorkoutStatus { Active, Expiring, Expired, Requested }

internal fun workoutStatus(scheda: Scheda, now: Date = Date()): WorkoutStatus {
    if (scheda.cambioRichiesto) return WorkoutStatus.Requested
    val endDate = workoutEndDate(scheda) ?: return WorkoutStatus.Expired
    if (!now.before(endDate)) return WorkoutStatus.Expired
    val warningStart = Calendar.getInstance().apply {
        time = endDate
        add(Calendar.DAY_OF_YEAR, -7)
    }.time
    return if (!now.before(warningStart)) WorkoutStatus.Expiring else WorkoutStatus.Active
}

@Composable
private fun LoadingState(modifier: Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.semantics { contentDescription = "Caricamento scheda" }
        ) {
            CircularProgressIndicator()
            Text("Caricamento scheda…", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun MessageState(
    modifier: Modifier,
    title: String,
    message: String,
    icon: ImageVector,
    onRetry: () -> Unit
) {
    Box(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(32.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text("Riprova") }
            }
        }
    }
}

@Composable
private fun EmptyState(
    modifier: Modifier,
    isOffline: Boolean,
    userCode: String,
    isCodeVisible: Boolean,
    onToggleCodeVisibility: () -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    if (isOffline) Icons.Filled.Warning else Icons.Filled.Info,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    if (isOffline) "Sei offline" else "Nessuna scheda disponibile",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    if (isOffline) "Connettiti per caricare la scheda."
                    else "Non c’è una scheda per il tuo codice. Contatta il trainer per verificarla.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text("Riprova") }
            }
        }
        UserCodeCard(userCode, isCodeVisible, onToggleCodeVisibility)
    }
}

@Composable
private fun OfflineBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Filled.Info, contentDescription = null)
            Text("Sei offline. Stai vedendo l’ultima scheda ricevuta.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun InlineError(onRetry: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Warning, contentDescription = null)
                Text("Scheda non aggiornata. Stai vedendo l’ultima versione ricevuta.",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
            TextButton(onClick = onRetry) { Text("Riprova") }
        }
    }
}

@Composable
private fun UserCodeCard(code: String, isCodeVisible: Boolean, onToggleCodeVisibility: () -> Unit) {
    val hasCode = code.isNotBlank()
    val shownCode = when {
        !hasCode -> "Codice non disponibile"
        isCodeVisible -> code
        else -> "••••••"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Il tuo codice", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(shownCode, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onToggleCodeVisibility, enabled = hasCode) {
                Text(if (isCodeVisible) "Nascondi" else "Mostra")
            }
        }
    }
}

internal fun workoutEndDate(scheda: Scheda): Date? {
    val start = try {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.ROOT).parse(scheda.dataInizio)
    } catch (_: Exception) {
        null
    } ?: return null
    return Calendar.getInstance().apply {
        time = start
        add(Calendar.WEEK_OF_YEAR, scheda.durata)
    }.time
}

internal fun formatWorkoutDate(value: String, locale: Locale = Locale.ITALIAN): String {
    val date = try {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.ROOT).parse(value)
    } catch (_: Exception) {
        null
    } ?: return "Data non disponibile"
    return SimpleDateFormat("d MMM yyyy", locale).format(date)
}

fun getGruppiString(giorno: Giorno): String = giorno.gruppiMuscolari.values.joinToString(", ") { it.nome }

private val previewDay = Giorno(
    name = "Giorno A · Spinta",
    gruppiMuscolari = linkedMapOf(
        "0" to GruppoMuscolare("Petto"),
        "1" to GruppoMuscolare("Spalle"),
        "2" to GruppoMuscolare("Tricipiti")
    )
)

private fun previewWorkout(expired: Boolean, requested: Boolean = false) = Scheda(
    dataInizio = if (expired) "2020-01-01T08:00:00+0100" else "2099-01-01T08:00:00+0100",
    durata = 6,
    giorni = linkedMapOf(
        "giorno-a" to previewDay,
        "giorno-b" to previewDay.copy(name = "Giorno B · Trazione")
    ),
    cambioRichiesto = requested
)

@Composable
private fun WorkoutPreview(scheda: Scheda?, error: String? = null, dark: Boolean = false) {
    SportiliAppTheme(isDarkTheme = dark) {
        Surface {
            SchedaOverviewContent(
                userName = "Matteo", scheda = scheda, isLoading = false, isOffline = false,
                errorMessage = error, userCode = "AB12CD", isCodeVisible = false,
                isRequesting = false, requestError = null, onToggleCodeVisibility = {},
                onRetry = {}, onOpenDay = {}, onRequestNewWorkout = {}
            )
        }
    }
}

@Preview(name = "Scheda attiva", showBackground = true, widthDp = 360, heightDp = 760)
@Composable private fun ActiveWorkoutPreview() = WorkoutPreview(previewWorkout(expired = false))

@Preview(
    name = "Scheda attiva font 1,6x",
    showBackground = true,
    widthDp = 360,
    heightDp = 760,
    fontScale = 1.6f
)
@Composable private fun ActiveWorkoutLargeFontPreview() = WorkoutPreview(previewWorkout(expired = false))

@Preview(name = "Scheda terminata", showBackground = true, widthDp = 360, heightDp = 760)
@Composable private fun ExpiredWorkoutPreview() = WorkoutPreview(previewWorkout(expired = true))

@Preview(name = "Richiesta inviata dark", showBackground = true, widthDp = 360, heightDp = 760)
@Composable private fun RequestedWorkoutPreview() = WorkoutPreview(previewWorkout(expired = true, requested = true), dark = true)

@Preview(name = "Scheda vuota", showBackground = true, widthDp = 360, heightDp = 760)
@Composable private fun EmptyWorkoutPreview() = WorkoutPreview(null)

@Preview(name = "Errore scheda", showBackground = true, widthDp = 360, heightDp = 760)
@Composable private fun ErrorWorkoutPreview() = WorkoutPreview(null, error = "errore")

@Preview(name = "Scheda offline", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun OfflineWorkoutPreview() {
    SportiliAppTheme {
        Surface {
            SchedaOverviewContent(
                userName = "Matteo", scheda = previewWorkout(expired = false), isLoading = false,
                isOffline = true, errorMessage = null, userCode = "AB12CD", isCodeVisible = false,
                isRequesting = false, requestError = null, onToggleCodeVisibility = {},
                onRetry = {}, onOpenDay = {}, onRequestNewWorkout = {}
            )
        }
    }
}
