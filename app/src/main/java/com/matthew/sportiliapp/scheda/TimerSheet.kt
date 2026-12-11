package com.matthew.sportiliapp.scheda

import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.matthew.sportiliapp.ui.theme.BrandAccent
import com.matthew.sportiliapp.ui.theme.PauseIcon
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.matthew.sportiliapp.ui.theme.SportiliAppTheme
import kotlinx.coroutines.delay

@Composable
fun TimerSheet(riposo: String, exerciseName: String? = null, serie: String? = null) {
    val initialDuration = remember(riposo) { parseRiposo(riposo) }
    var totalTime by remember(riposo) { mutableIntStateOf(initialDuration) }
    var timeRemaining by remember(riposo) { mutableIntStateOf(initialDuration) }
    var timerIsActive by remember { mutableStateOf(false) }
    var timerPaused by remember { mutableStateOf(false) }
    var timerAnnouncement by remember { mutableStateOf("") }
    val context = LocalContext.current
    val sets = remember(serie) { parseSetCount(serie.orEmpty()) }
    var setsDone by remember(exerciseName) {
        mutableIntStateOf(exerciseName?.let { com.matthew.sportiliapp.nativefeatures.RestTimer.completedSets(context, it) } ?: 0)
    }
    val setDuration: (Int) -> Unit = { seconds ->
        totalTime = seconds
        timeRemaining = seconds
        timerIsActive = false
        timerPaused = false
    }

    val permission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { com.matthew.sportiliapp.nativefeatures.RestTimer.refresh(context) }
    LaunchedEffect(Unit) {
        while (true) {
            val end = com.matthew.sportiliapp.nativefeatures.RestTimer.deadline(context)
            val pausedLeft = com.matthew.sportiliapp.nativefeatures.RestTimer.paused(context)
            if (end > 0) {
                totalTime = com.matthew.sportiliapp.nativefeatures.RestTimer.total(context)
                val next = com.matthew.sportiliapp.nativefeatures.RestTimer.remaining(context)
                if (next != timeRemaining) timerAnnouncement = timerAnnouncementFor(next).orEmpty()
                timeRemaining = next
                timerIsActive = timeRemaining > 0
                timerPaused = false
                if (!timerIsActive) com.matthew.sportiliapp.nativefeatures.RestTimer.finish(context, end)
            } else if (pausedLeft > 0) {
                totalTime = com.matthew.sportiliapp.nativefeatures.RestTimer.total(context).coerceAtLeast(pausedLeft)
                timeRemaining = pausedLeft
                timerIsActive = false
                timerPaused = true
            } else {
                if (timerIsActive) timeRemaining = totalTime
                timerIsActive = false
            }
            delay(250)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Recupero", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp), fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() })
            timerSubtitle(exerciseName, setsDone, sets)?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!com.matthew.sportiliapp.nativefeatures.RestTimer.allowed(context)) Text("Notifiche disattivate. Abilitale nelle impostazioni per ricevere l’avviso.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        if (Build.VERSION.SDK_INT >= 31 && !context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()) {
            Text("L’avviso può arrivare in ritardo. Per maggiore precisione abilita Sveglie e promemoria.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:${context.packageName}"))) }) { Text("Imposta avviso preciso") }
        }
        val nextSetLabel: () -> String? = {
            if (sets > 0 && setsDone < sets) "Serie ${setsDone + 1} di $sets tra poco" else null
        }
        val adjust: (Int) -> Unit = { delta ->
            val next = (timeRemaining + delta).coerceIn(5, 600)
            if (timerIsActive) {
                totalTime = maxOf(totalTime, next)
                com.matthew.sportiliapp.nativefeatures.RestTimer.start(context, next, totalTime, exerciseName, nextSetLabel())
            } else {
                if (timeRemaining == totalTime) totalTime = next else totalTime = maxOf(totalTime, next)
                if (timerPaused) com.matthew.sportiliapp.nativefeatures.RestTimer.clear(context)
            }
            timeRemaining = next
        }
        if (totalTime > 0) {
            val fraction = (timeRemaining.toFloat() / totalTime.toFloat()).coerceIn(0f, 1f)
            val track = MaterialTheme.colorScheme.surfaceVariant
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(240.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Recupero rimanente ${formatClock(timeRemaining)} su ${formatRest(totalTime)}"
                        progressBarRangeInfo = ProgressBarRangeInfo(1f - fraction, 0f..1f)
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 14.dp.toPx()
                    val inset = stroke / 2 + 3.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    drawArc(BrandAccent, -90f, 360f * fraction, false, Offset(inset, inset), arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(formatClock(timeRemaining), fontSize = 56.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.5).sp)
                    Text("di ${formatRest(totalTime)}", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (timerAnnouncement.isNotEmpty()) {
                Text(
                    text = timerAnnouncement,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                OutlinedButton(onClick = { adjust(-15) }, modifier = Modifier.width(72.dp).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(0.dp)) { Text("−15″", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                if (timerIsActive) {
                    FilledIconButton(
                        onClick = {
                            com.matthew.sportiliapp.nativefeatures.RestTimer.pause(context)
                            timerIsActive = false; timerPaused = true
                        },
                        modifier = Modifier.size(72.dp)
                    ) { Icon(PauseIcon, contentDescription = "Pausa", modifier = Modifier.size(30.dp)) }
                } else {
                    FilledIconButton(
                        onClick = {
                            if (timeRemaining <= 0) timeRemaining = totalTime
                            timerAnnouncement = ""
                            if (Build.VERSION.SDK_INT >= 33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            // A new rest (not a resume) means one more set is done.
                            if (!timerPaused && exerciseName != null) {
                                setsDone = com.matthew.sportiliapp.nativefeatures.RestTimer.recordSet(context, exerciseName, sets)
                            }
                            com.matthew.sportiliapp.nativefeatures.RestTimer.start(context, timeRemaining, totalTime, exerciseName, nextSetLabel())
                            timerIsActive = true
                            timerPaused = false
                        },
                        modifier = Modifier.size(72.dp)
                    ) { Icon(Icons.Filled.PlayArrow, contentDescription = if (timerPaused) "Riprendi" else "Avvia", modifier = Modifier.size(34.dp)) }
                }
                OutlinedButton(onClick = { adjust(15) }, modifier = Modifier.width(72.dp).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(0.dp)) { Text("+15″", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            }
        } else {
            Text(
                text = "Scegli la durata del recupero.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Durata", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf(60, 90, 120, 180) + listOfNotNull(initialDuration.takeIf { it > 0 && it !in listOf(60, 90, 120, 180) }))
                    .sorted().forEach { seconds ->
                        DurationChip(
                            label = formatRest(seconds),
                            selected = totalTime == seconds,
                            onClick = { com.matthew.sportiliapp.nativefeatures.RestTimer.clear(context); setDuration(seconds) },
                            modifier = Modifier.weight(1f)
                        )
                    }
            }
        }
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(com.matthew.sportiliapp.ui.theme.BellLineIcon, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(
                    text = "Continua anche se chiudi l’app: ti avvisa una notifica.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DurationChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val status = MaterialTheme.sportiliStatusColors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp).semantics { this.selected = selected },
        shape = RoundedCornerShape(20.dp),
        color = if (selected) status.warningContainer else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) status.onWarningContainer else MaterialTheme.colorScheme.onSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/** "Panca piana · dopo la serie 2 di 4" once a set is counted; just the name before. */
internal fun timerSubtitle(exerciseName: String?, setsDone: Int, sets: Int): String? {
    val name = exerciseName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return if (sets > 0 && setsDone > 0) "$name · dopo la serie ${setsDone.coerceAtMost(sets)} di $sets" else name
}

/** Number of sets from the card's text: "4 × 8" → 4, "3x12" → 3; 0 when unknown. */
internal fun parseSetCount(serie: String): Int =
    Regex("""^\s*(\d+)\s*[×xX*]""").find(serie.substringBefore("+"))?.groupValues?.get(1)?.toIntOrNull() ?: 0

/** Rest duration as on the card: 90 → 1′30″, 60 → 1′, 45 → 45″. */
internal fun formatRest(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return when {
        m == 0 -> "$s″"
        s == 0 -> "$m′"
        else -> "$m′${"%02d".format(s)}″"
    }
}

/** Countdown: 62 → 1:02. */
internal fun formatClock(seconds: Int): String = "${seconds / 60}:${"%02d".format(seconds % 60)}"

internal fun timerAnnouncementFor(secondsRemaining: Int): String? = when (secondsRemaining) {
    10 -> "10 secondi rimanenti"
    5 -> "5 secondi rimanenti"
    0 -> "Recupero terminato"
    else -> null
}

// Funzione per parsare il tempo di riposo
fun parseRiposo(riposo: String): Int {
    val normalized = riposo.trim()
    if (normalized.isEmpty()) return 0

    val mmSsMatch = Regex("""^(\d{1,2})\s*:\s*(\d{1,2})$""").find(normalized)
    if (mmSsMatch != null) {
        val minutes = mmSsMatch.groupValues[1].toIntOrNull() ?: return 0
        val seconds = mmSsMatch.groupValues[2].toIntOrNull() ?: return 0
        return (minutes * 60) + seconds
    }

    val quoteMatch = Regex("""^(\d+)\s*'\s*(\d{1,2})?\s*"?$""").find(normalized)
    if (quoteMatch != null) {
        val minutes = quoteMatch.groupValues[1].toIntOrNull() ?: 0
        val seconds = quoteMatch.groupValues.getOrNull(2)?.toIntOrNull() ?: 0
        return (minutes * 60) + seconds
    }

    val plainSeconds = normalized.toIntOrNull()
    if (plainSeconds != null) {
        return plainSeconds
    }

    return 0
}

// Funzione per formattare il tempo in mm:ss
fun formatTime(time: Int): String {
    val minutes = time / 60
    val seconds = time % 60
    return String.format("%02d:%02d", minutes, seconds)
}

@Preview(name = "Timer di recupero", showBackground = true, widthDp = 360, heightDp = 620)
@Preview(
    name = "Timer dark font grande",
    showBackground = true,
    widthDp = 360,
    heightDp = 700,
    fontScale = 1.6f,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun TimerSheetPreview() {
    SportiliAppTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TimerSheet(riposo = "1' 30\"")
        }
    }
}
