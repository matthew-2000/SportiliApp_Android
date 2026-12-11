package com.matthew.sportiliapp.scheda

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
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

// Stopwatch symbol drawn locally: the base icon set has no Timer, no dependency upgrade needed.
internal val RecoveryTimerIcon = ImageVector.Builder("RecoveryTimer", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
        moveTo(9f, 1f); lineTo(15f, 1f)
        moveTo(12f, 1f); lineTo(12f, 5f)
        moveTo(18f, 6f); lineTo(20f, 4f)
        moveTo(20f, 13f)
        curveTo(20f, 17.42f, 16.42f, 21f, 12f, 21f)
        curveTo(7.58f, 21f, 4f, 17.42f, 4f, 13f)
        curveTo(4f, 8.58f, 7.58f, 5f, 12f, 5f)
        curveTo(16.42f, 5f, 20f, 8.58f, 20f, 13f)
        moveTo(12f, 9f); lineTo(12f, 13f); lineTo(15f, 15f)
    }
}.build()

internal data class WeightLogRecord(
    val id: String,
    val weight: Double,
    val timestamp: Long
)

internal sealed class WeightDialogMode {
    object Hidden : WeightDialogMode()
    object Create : WeightDialogMode()
    data class Edit(val record: WeightLogRecord) : WeightDialogMode()
}

internal data class WeightHistoryEntry(val single: WeightLogRecord? = null, val session: WorkoutWeightSession? = null) {
    val id get() = single?.let { "single_${it.id}" } ?: "session_${session!!.id}"
    val timestamp get() = single?.timestamp ?: session!!.timestamp
}

internal data class WeightProgressSummaryData(
    val latest: Double,
    val change: Double?,
    val minimum: Double,
    val maximum: Double
)

/** UI callbacks preserve the existing model paths and payloads; fixtures can supply local writes. */
class ExerciseDetailActions(
    val addWeight: (String, Double, (String, WeightLogEntry) -> Unit, (String) -> Unit) -> Unit,
    val updateWeight: (String, String, Double, (WeightLogEntry) -> Unit, (String) -> Unit) -> Unit,
    val updateNote: (String, String?, () -> Unit, (String) -> Unit) -> Unit
) {
    constructor(model: SchedaViewModel) : this(model::addWeightEntry, model::updateWeightEntry, model::updateUserNote)
}

internal fun parsedWeightInput(input: String): Double? {
    val normalized = input.trim()
    if (!Regex("""^[0-9]+([.,][0-9]+)?$""").matches(normalized)) return null
    return normalized.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
}

internal fun recentWeightSamples(entries: List<WeightLogEntry>): List<WeightLogEntry> =
    entries.filter { it.weight?.isFinite() == true && it.timestamp != null }
        .sortedBy { it.timestamp }.takeLast(10)
