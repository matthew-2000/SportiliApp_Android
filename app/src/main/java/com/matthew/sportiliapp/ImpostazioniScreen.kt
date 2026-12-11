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
    onReportProblem: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val (versionName, buildNumber) = appVersionInfo(context)
    ImpostazioniContent(
        versionName = versionName,
        buildNumber = buildNumber,
        userName = userName,
        userCode = userCode,
        workoutUntil = workoutUntil,
        onReportProblem = onReportProblem,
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
    onReportProblem: (() -> Unit)? = null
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
                    SettingsRow(Icons.Default.Place, "Via Valle, 22", "83024 Monteforte Irpino (Avellino) · Apri in Mappe",
                        onClick = { open("geo:0,0?q=" + Uri.encode("Via Valle 22, 83024 Monteforte Irpino AV"), "Mappe") })
                    HorizontalDivider(Modifier.padding(start = 64.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                    SettingsRow(Icons.Default.Phone, "338 7731977", "Chiama la reception",
                        onClick = { open("tel:3387731977", "il telefono") })
                    HorizontalDivider(Modifier.padding(start = 64.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                    FlowRow(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        settingsLinks.forEach { link ->
                            AssistChip(
                                onClick = { open(link.url, link.label) },
                                label = { Text(link.label) },
                                modifier = Modifier.semantics { contentDescription = "${link.label}. Apre fuori dall’app" }
                            )
                        }
                    }
                }
            }

            if (onReportProblem != null) {
                item {
                    SettingsSection(title = "Scheda") {
                        SettingsRow(FlagIcon, "Segnala un problema", "Un esercizio o un peso non torna", onClick = onReportProblem)
                    }
                }
            }

            item {
                SettingsSection(title = "App") {
                    ListItem(
                        headlineContent = { Text("Versione") },
                        supportingContent = { Text(versionName) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    ListItem(
                        headlineContent = { Text("Build") },
                        supportingContent = { Text(buildNumber) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    ListItem(
                        headlineContent = { Text("Esci") },
                        supportingContent = { Text("Per accedere di nuovo servirà il tuo codice.") },
                        leadingContent = {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        },
                        colors = ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                            headlineColor = MaterialTheme.colorScheme.error,
                            leadingIconColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.clickable { showLogoutDialog = true }
                    )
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
private fun SettingsRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun ProfileCard(name: String?, code: String?, workoutUntil: String?, onCopy: (String) -> Unit) {
    var visible by remember { mutableStateOf(false) }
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
                Column {
                    Text(name?.takeIf { it.isNotBlank() } ?: "Il tuo profilo", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold)
                    workoutUntil?.let { Text("Scheda fino al $it", style = MaterialTheme.typography.bodySmall, color = muted) }
                }
            }
            if (!code.isNullOrBlank()) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(muted.copy(alpha = 0.16f))
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Il tuo codice", style = MaterialTheme.typography.bodySmall, color = muted)
                        Text(if (visible) code else "••••••", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    }
                    TextButton(onClick = { visible = !visible }) { Text(if (visible) "Nascondi" else "Mostra", color = onContainer) }
                    FilledTonalButton(onClick = { onCopy(code) }) {
                        Icon(CopyIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copia")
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
