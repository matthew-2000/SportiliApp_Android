package com.matthew.sportiliapp.avvisi
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.viewmodel.compose.viewModel
import com.matthew.sportiliapp.ui.theme.pageTopBarColors
import com.matthew.sportiliapp.model.Avviso
import com.matthew.sportiliapp.newadmin.di.ManualInjection
import com.matthew.sportiliapp.ui.theme.SportiliAppTheme
import com.matthew.sportiliapp.ui.theme.SportiliSpacing
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvvisiScreen(
    viewModel: AlertsFeedViewModel = viewModel(
        factory = AlertsFeedViewModelFactory(ManualInjection.getAlertsUseCase)
    ),
    onAlertsShown: (List<Avviso>) -> Unit = {},
    seenAtOpen: Set<String> = emptySet()
) {
    val state by viewModel.uiState.collectAsState()
    val shown = state
    LaunchedEffect(shown) {
        if (shown is AlertsFeedUiState.Success) onAlertsShown(shown.alerts)
    }

    AvvisiContent(state = state, onRetry = viewModel::retry, seenIds = seenAtOpen)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AvvisiContent(
    state: AlertsFeedUiState,
    onRetry: () -> Unit,
    seenIds: Set<String>? = null
) {
    val newCount = (state as? AlertsFeedUiState.Success)?.alerts
        ?.count { !it.isExpired() && seenIds != null && it.id !in seenIds } ?: 0
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Avvisi", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }) },
                    colors = pageTopBarColors(), windowInsets = WindowInsets(0, 0, 0, 0))
                if (newCount > 0) Text(if (newCount == 1) "1 nuovo" else "$newCount nuovi",
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    ) { padding ->
        when (val uiState = state) {
            AlertsFeedUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Caricamento avvisi...")
                }
            }

            is AlertsFeedUiState.Error -> {
                ErrorScreen(
                    padding = padding,
                    onRetry = onRetry
                )
            }

            is AlertsFeedUiState.Success -> {
                val alerts = uiState.alerts
                if (alerts.isEmpty()) {
                    EmptyAlertsScreen(padding)
                } else {
                    val orderedAlerts = alerts.sortedWith(
                        compareByDescending<Avviso> { !it.isExpired() }
                            .thenByDescending { it.urgencyWeight() }
                            .thenBy { it.scadenza ?: Long.MAX_VALUE }
                    )
                    val activeAlerts = orderedAlerts.filterNot { it.isExpired() }
                    val expiredAlerts = orderedAlerts.filter { it.isExpired() }

                    var showExpired by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(horizontal = SportiliSpacing.standard),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        if (activeAlerts.isEmpty()) {
                            item {
                                Text("Nessun avviso in corso.", style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp))
                            }
                        }
                        items(activeAlerts, key = { it.id }) { alert ->
                            AlertCardClean(alert, isNew = seenIds != null && alert.id !in seenIds)
                        }
                        if (expiredAlerts.isNotEmpty()) {
                            item(key = "expired-toggle") {
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        .clickable(role = Role.Button) { showExpired = !showExpired }
                                        .semantics { stateDescription = if (showExpired) "Aperti" else "Chiusi" }
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Avvisi scaduti (${expiredAlerts.size})", style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f).semantics { heading() })
                                    Icon(com.matthew.sportiliapp.ui.theme.ChevronDownIcon, contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp).rotate(if (showExpired) 180f else 0f))
                                }
                            }
                            if (showExpired) items(expiredAlerts, key = { it.id }) { alert -> AlertCardClean(alert) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorScreen(
    padding: PaddingValues,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(SportiliSpacing.standard),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Errore durante il caricamento degli avvisi",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Controlla la connessione e riprova.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text("Riprova")
        }
    }
}

@Composable
fun EmptyAlertsScreen(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.Info,
            contentDescription = "Informazioni",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Nessun avviso",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AlertsSectionTitle(title: String, count: Int, color: Color) {
    Text(
        text = "$title ($count)",
        style = MaterialTheme.typography.titleSmall,
        color = color,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp).semantics { heading() }
    )
}

@Composable
fun AlertCardClean(alert: Avviso, isNew: Boolean = false) {
    val weight = alert.urgencyWeight()
    val isExpired = alert.isExpired()
    val status = MaterialTheme.sportiliStatusColors
    val (pillLabel, pillContainer, pillContent) = when {
        isExpired -> Triple("Concluso", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        weight == 3 -> Triple("Importante", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        weight == 2 -> Triple("Da sapere", status.warningContainer, status.onWarningContainer)
        else -> Triple("Info", status.infoContainer, status.onInfoContainer)
    }
    val date = alert.scadenza?.let { deadline ->
        Instant.ofEpochMilli(deadline).atZone(ZoneId.systemDefault()).toLocalDate().format(alertDateFormatter)
    }
    val description = buildString {
        append(alert.titolo)
        append(". ")
        append(alert.descrizione.trim().trimEnd('.'))
        append(". ")
        append(if (isExpired) "Avviso scaduto. " else "Avviso attivo. ")
        alert.urgenza?.takeIf { it.isNotBlank() }?.let {
            append(if (weight == 0) "Senza priorità. " else "Priorità $it. ")
        }
        date?.let { append(if (isExpired) "Scaduto il $it." else "Fino al $it.") }
        if (isNew) append(" Nuovo.")
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isExpired) 0.72f else 1f)
            .semantics(mergeDescendants = true) { contentDescription = description },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(SportiliSpacing.standard),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pillLabel,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(pillContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = pillContent
                )
                Spacer(Modifier.weight(1f))
                if (isNew) {
                    androidx.compose.foundation.layout.Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .background(com.matthew.sportiliapp.ui.theme.BrandAccent))
                    Spacer(Modifier.width(8.dp))
                }
                date?.let {
                    Text(
                        text = if (isExpired) "Scaduto il $it" else "Fino al $it",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = alert.titolo,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = alert.descrizione,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val alertDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)

private val previewAlerts = listOf(
    Avviso(
        id = "urgent",
        titolo = "Chiusura straordinaria della sala pesi",
        descrizione = "La sala pesi chiude alle 19:00 per manutenzione.",
        urgenza = "alta",
        scadenza = System.currentTimeMillis() + 86_400_000L
    ),
    Avviso(
        id = "course",
        titolo = "Nuovo orario corso mobility",
        descrizione = "Da lunedì il corso inizierà alle 18:30.",
        urgenza = "media",
        scadenza = System.currentTimeMillis() + 604_800_000L
    ),
    Avviso(
        id = "expired",
        titolo = "Orario festivo",
        descrizione = "Comunicazione non più attiva.",
        urgenza = "bassa",
        scadenza = System.currentTimeMillis() - 86_400_000L
    )
)

@Preview(name = "Avvisi", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun AvvisiPreview() {
    SportiliAppTheme {
        AvvisiContent(AlertsFeedUiState.Success(previewAlerts), onRetry = {})
    }
}

@Preview(name = "Avvisi dark", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun AvvisiDarkPreview() {
    SportiliAppTheme(isDarkTheme = true) {
        AvvisiContent(AlertsFeedUiState.Success(previewAlerts), onRetry = {})
    }
}

@Preview(
    name = "Avvisi font grandi",
    showBackground = true,
    widthDp = 360,
    heightDp = 760,
    fontScale = 1.6f
)
@Composable
private fun AvvisiLargeFontPreview() {
    SportiliAppTheme {
        AvvisiContent(AlertsFeedUiState.Success(previewAlerts), onRetry = {})
    }
}

@Preview(name = "Avvisi vuoti", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun AvvisiEmptyPreview() {
    SportiliAppTheme {
        AvvisiContent(AlertsFeedUiState.Success(emptyList()), onRetry = {})
    }
}

@Preview(name = "Errore avvisi", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun AvvisiErrorPreview() {
    SportiliAppTheme {
        AvvisiContent(
            state = AlertsFeedUiState.Error(IllegalStateException("Permission denied")),
            onRetry = {}
        )
    }
}
