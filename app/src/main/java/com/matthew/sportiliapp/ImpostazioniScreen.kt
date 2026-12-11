package com.matthew.sportiliapp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.matthew.sportiliapp.ui.theme.BrandAccent
import com.matthew.sportiliapp.ui.theme.CopyIcon
import com.matthew.sportiliapp.ui.theme.FlagIcon
import com.matthew.sportiliapp.ui.theme.OnBrandAccent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.google.firebase.auth.FirebaseAuth
import com.matthew.sportiliapp.ui.theme.SportiliAppTheme
import com.matthew.sportiliapp.ui.theme.ChevronRightIcon
import com.matthew.sportiliapp.ui.theme.DownloadIcon
import com.matthew.sportiliapp.ui.theme.LinkIcon
import com.matthew.sportiliapp.ui.theme.LogoutIcon
import com.matthew.sportiliapp.ui.theme.PhoneLineIcon
import com.matthew.sportiliapp.ui.theme.PinIcon
import com.matthew.sportiliapp.ui.theme.RefreshLineIcon
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
import kotlinx.coroutines.launch

private data class ExternalLinkItem(
    val label: String,
    val url: String
)

private val settingsLinks = listOf(
    ExternalLinkItem("Instagram", "https://www.instagram.com/sportiliacentrofitness"),
    ExternalLinkItem("Facebook", "https://www.facebook.com/centrofitness.sportilia"),
    ExternalLinkItem("TikTok", "https://www.tiktok.com/@palestrasportilia"),
    ExternalLinkItem("Sito web", "https://www.palestrasportilia.it")
)

@Composable
fun ImpostazioniScreen(
    navController: NavHostController,
    userName: String? = null,
    userCode: String? = null,
    workoutUntil: String? = null,
    onReportProblem: (() -> Unit)? = null,
    newWorkoutStatus: String? = null,
    onRequestNewWorkout: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val (versionName, buildNumber) = appVersionInfo(context)
    val update = com.matthew.sportiliapp.update.UpdateState.available.value
    ImpostazioniContent(
        versionName = versionName,
        buildNumber = buildNumber,
        userName = userName,
        userCode = userCode,
        workoutUntil = workoutUntil,
        onReportProblem = onReportProblem,
        newWorkoutStatus = newWorkoutStatus,
        onRequestNewWorkout = onRequestNewWorkout,
        availableUpdate = update?.let { it.name ?: "nuova versione" },
        onUpdate = { com.matthew.sportiliapp.update.UpdateNotice.openStore(context) },
        onOpenLink = { url -> openExternalLink(context, url) },
        onLogout = {
            com.matthew.sportiliapp.nativefeatures.WorkoutSurface.clear(context)
            FirebaseAuth.getInstance().signOut()
            resetSharedPref(context)
            navController.navigate("login") {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ImpostazioniContent(
    versionName: String,
    buildNumber: String,
    onOpenLink: (String) -> Boolean,
    onLogout: () -> Unit,
    userName: String? = null,
    userCode: String? = null,
    workoutUntil: String? = null,
    onReportProblem: (() -> Unit)? = null,
    newWorkoutStatus: String? = null,
    onRequestNewWorkout: (() -> Unit)? = null,
    availableUpdate: String? = null,
    onUpdate: () -> Unit = {}
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val open: (String, String) -> Unit = { url, label ->
        if (!onOpenLink(url)) coroutineScope.launch {
            snackbarHostState.showSnackbar("Impossibile aprire $label. Riprova più tardi.")
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(text = "Impostazioni", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) },
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!userName.isNullOrBlank() || !userCode.isNullOrBlank()) {
                item {
                    ProfileCard(userName, userCode, workoutUntil, onCopy = { code ->
                        clipboard.setText(AnnotatedString(code))
                        coroutineScope.launch { snackbarHostState.showSnackbar("Codice copiato") }
                    })
                }
            }

            item {
                SettingsSection(title = "Palestra Sportilia") {
                    SettingsRow(PinIcon, "Via Valle, 22", "Monteforte Irpino (AV) · Apri in Mappe", trailing = LinkIcon,
                        onClick = { open("geo:0,0?q=" + Uri.encode("Via Valle 22, 83024 Monteforte Irpino AV"), "Mappe") })
                    SettingsDivider()
                    SettingsRow(PhoneLineIcon, "338 7731977", "Chiama la reception",
                        onClick = { open("tel:3387731977", "il telefono") })
                    SettingsDivider()
                    FlowRow(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        settingsLinks.forEach { link ->
                            Surface(
                                onClick = { open(link.url, link.label) },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.heightIn(min = 36.dp).semantics { contentDescription = "${link.label}. Apre fuori dall’app" }
                            ) {
                                Text(link.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                    }
                }
            }

            if (onReportProblem != null || newWorkoutStatus != null) {
                item {
                    SettingsSection(title = "Scheda") {
                        if (onReportProblem != null) {
                            SettingsRow(FlagIcon, "Segnala un problema", "Un esercizio o un peso non torna", onClick = onReportProblem)
                        }
                        if (onReportProblem != null && newWorkoutStatus != null) SettingsDivider()
                        if (newWorkoutStatus != null) {
                            SettingsRow(RefreshLineIcon, "Richiedi nuova scheda", newWorkoutStatus, trailing = null,
                                onClick = onRequestNewWorkout)
                        }
                    }
                }
            }

            item {
                SettingsSection(title = "App") {
                    SettingsRow(
                        DownloadIcon, "Versione $versionName",
                        if (availableUpdate != null) "È disponibile la $availableUpdate: aggiorna quando vuoi" else "Build $buildNumber",
                        trailing = if (availableUpdate != null) ChevronRightIcon else null,
                        onClick = if (availableUpdate != null) onUpdate else null
                    )
                    SettingsDivider()
                    SettingsRow(LogoutIcon, "Esci", null, trailing = null, danger = true, onClick = { showLogoutDialog = true })
                }
            }

            item {
                Text(
                    "Realizzata con cura da Matteo Ercolino",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showLogoutDialog = false
                            onLogout()
                        },
                        modifier = Modifier.semantics {
                            contentDescription = "Conferma uscita"
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Esci")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutDialog = false }) {
                        Text("Annulla")
                    }
                },
                title = { Text("Uscire dall’account?") },
                text = { Text("Per accedere di nuovo dovrai inserire il tuo codice.") }
            )
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() }
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) { Column(Modifier.fillMaxWidth()) { content() } }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(Modifier.padding(start = 64.dp), color = MaterialTheme.colorScheme.surfaceContainer)
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    trailing: ImageVector? = ChevronRightIcon,
    danger: Boolean = false,
    onClick: (() -> Unit)?
) {
    val color = if (danger) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(
                if (danger) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp),
                tint = if (danger) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = color)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        trailing?.let { Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp)) }
    }
}

@Composable
private fun ProfileCard(name: String?, code: String?, workoutUntil: String?, onCopy: (String) -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val container = if (dark) MaterialTheme.colorScheme.surfaceContainerHigh else Color(0xFF211A15)
    val onContainer = if (dark) MaterialTheme.colorScheme.onSurface else Color.White
    val muted = if (dark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFD8C3B3)
    val initials = name.orEmpty().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }
    Surface(shape = RoundedCornerShape(24.dp), color = container, contentColor = onContainer) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(BrandAccent), contentAlignment = Alignment.Center) {
                    if (initials.isNotBlank()) Text(initials, color = OnBrandAccent, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge)
                    else Icon(Icons.Default.Person, contentDescription = null, tint = OnBrandAccent)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name?.takeIf { it.isNotBlank() } ?: "Il tuo profilo", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                        fontWeight = FontWeight.Bold)
                    workoutUntil?.let { Text("Scheda fino al $it", style = MaterialTheme.typography.bodySmall, color = muted) }
                }
            }
            if (!code.isNullOrBlank()) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF3C3027))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                        Text("Il tuo codice", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD8C3B3))
                        Text(code, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            fontWeight = FontWeight.Bold, letterSpacing = 3.4.sp, color = Color.White)
                    }
                    Surface(
                        onClick = { onCopy(code) },
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFFDEA5),
                        contentColor = Color(0xFF351F08),
                        modifier = Modifier.heightIn(min = 36.dp).semantics { contentDescription = "Copia codice" }
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(CopyIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copia", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun openExternalLink(context: Context, url: String): Boolean = runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    if (intent.resolveActivity(context.packageManager) == null) {
        return@runCatching false
    }
    context.startActivity(intent)
    true
}.getOrDefault(false)

@Suppress("DEPRECATION")
private fun appVersionInfo(context: Context): Pair<String, String> {
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
    val buildNumber = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageInfo.longVersionCode
    } else {
        packageInfo.versionCode.toLong()
    }
    return packageInfo.versionName.orEmpty() to buildNumber.toString()
}

fun resetSharedPref(context: Context) {
    val sharedPreferences = context.getSharedPreferences("shared", Context.MODE_PRIVATE)
    sharedPreferences.edit().clear().apply()
}

@Preview(name = "Impostazioni", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun ImpostazioniPreview() {
    SportiliAppTheme {
        ImpostazioniContent(
            versionName = "1.3.5",
            buildNumber = "31",
            onOpenLink = { true },
            onLogout = {}
        )
    }
}

@Preview(name = "Impostazioni dark", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun ImpostazioniDarkPreview() {
    SportiliAppTheme(isDarkTheme = true) {
        ImpostazioniContent(
            versionName = "1.3.5",
            buildNumber = "31",
            onOpenLink = { true },
            onLogout = {}
        )
    }
}

@Preview(
    name = "Impostazioni font grandi",
    showBackground = true,
    widthDp = 360,
    heightDp = 760,
    fontScale = 1.6f
)
@Composable
private fun ImpostazioniLargeFontPreview() {
    SportiliAppTheme {
        ImpostazioniContent(
            versionName = "1.3.5",
            buildNumber = "31",
            onOpenLink = { false },
            onLogout = {}
        )
    }
}
