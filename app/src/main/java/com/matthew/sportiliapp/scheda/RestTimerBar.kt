package com.matthew.sportiliapp.scheda

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.matthew.sportiliapp.nativefeatures.RestTimer
import com.matthew.sportiliapp.ui.theme.BrandAccent
import com.matthew.sportiliapp.ui.theme.TimerIcon
import kotlinx.coroutines.delay

/** What the bar shows: [deadline] is 0 when nothing runs, [paused] the seconds left when paused. */
internal data class RestBarState(val deadline: Long = 0, val total: Int = 0, val paused: Int = 0, val exercise: String? = null) {
    val isActive get() = deadline > 0 || paused > 0
    /** True when [next] replaces a rest that ran out, not one stopped by hand. */
    fun endedBy(next: RestBarState, now: Long) = deadline in 1..(now + 500) && !next.isActive

    companion object {
        fun read(c: Context) = RestBarState(RestTimer.deadline(c), RestTimer.total(c), RestTimer.paused(c), RestTimer.exerciseName(c))
    }
}

/** The running rest above the navigation bar, from every tab. Tapping it opens the full timer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RestTimerBar() {
    val context = LocalContext.current
    var state by remember { mutableStateOf(RestBarState.read(context)) }
    var ended by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(RestTimer.remaining(context)) }
    var showSheet by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val stop = RestTimer.observe(context) {
            val next = RestBarState.read(context)
            if (state.endedBy(next, System.currentTimeMillis())) ended = true
            if (next.isActive) ended = false
            state = next
        }
        onDispose(stop)
    }
    LaunchedEffect(state.deadline) {
        val end = state.deadline
        while (end > 0) {
            seconds = RestTimer.remaining(context)
            if (seconds <= 0) { RestTimer.finish(context, end); break }
            delay(250)
        }
    }
    LaunchedEffect(ended) { if (ended) { delay(8_000); ended = false } }

    AnimatedVisibility(visible = state.isActive || ended, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        RestTimerBarContent(
            state = state, seconds = if (state.paused > 0) state.paused else seconds, ended = ended,
            onOpen = { showSheet = true },
            onClose = { if (ended) ended = false else RestTimer.clear(context) }
        )
    }
    if (showSheet) ModalBottomSheet(
        onDismissRequest = { showSheet = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) { TimerSheet(riposo = "", exerciseName = state.exercise) }
}

@Composable
internal fun RestTimerBarContent(state: RestBarState, seconds: Int, ended: Boolean, onOpen: () -> Unit, onClose: () -> Unit) {
    val title = when {
        ended -> "Recupero terminato"
        state.paused > 0 -> "Recupero in pausa"
        else -> "Recupero"
    }
    Surface(onClick = onOpen, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column {
            if (!ended) LinearProgressIndicator(
                progress = { (seconds.toFloat() / state.total.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = BrandAccent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {}
            )
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(TimerIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).semantics { if (ended) liveRegion = LiveRegionMode.Polite }) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    state.exercise?.takeIf { !ended }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (!ended) Text(
                    formatClock(seconds), style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { contentDescription = "$seconds secondi rimanenti" }
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = if (ended) "Chiudi avviso" else "Interrompi recupero")
                }
            }
        }
    }
}
