package com.matthew.sportiliapp

import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Context
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.matthew.sportiliapp.ui.theme.BrandAccent
import com.matthew.sportiliapp.ui.theme.DumbbellIcon
import com.matthew.sportiliapp.ui.theme.KeyIcon
import com.matthew.sportiliapp.ui.theme.OnBrandAccent
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import com.matthew.sportiliapp.newadmin.utils.AdminAccessValidator
import com.matthew.sportiliapp.ui.theme.SportiliAppTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val LOGIN_TAG = "LoginScreen"
private const val LOGIN_GENERIC_ERROR =
    "Non riusciamo a verificare il codice. Controlla la connessione e riprova."

@Composable
fun LoginScreen(navController: NavHostController) {
    var code by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }
    var showCodeInfo by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    fun submit() {
        if (isSubmitting) return
        if (code.isBlank()) {
            codeError = "Inserisci il codice di accesso."
            return
        }

        codeError = null
        focusManager.clearFocus()
        keyboardController?.hide()
        coroutineScope.launch {
            isSubmitting = true
            try {
                register(
                    codice = code,
                    navController = navController,
                    context = context,
                    onError = { message -> codeError = message }
                )
            } catch (exception: Exception) {
                Log.e(LOGIN_TAG, "Unexpected login failure", exception)
                codeError = LOGIN_GENERIC_ERROR
            } finally {
                isSubmitting = false
            }
        }
    }

    LoginContent(
        code = code,
        codeError = codeError,
        isSubmitting = isSubmitting,
        onCodeChange = {
            code = it
            if (codeError != null) codeError = null
        },
        onSubmit = ::submit,
        onShowCodeInfo = { showCodeInfo = true }
    )

    if (showCodeInfo) {
        AlertDialog(
            onDismissRequest = { showCodeInfo = false },
            title = { Text("Codice di accesso") },
            text = {
                Text("Il codice viene fornito dal tuo trainer. Contattalo se non lo hai ancora ricevuto.")
            },
            confirmButton = {
                TextButton(onClick = { showCodeInfo = false }) {
                    Text("Ho capito")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LoginContent(
    code: String,
    codeError: String?,
    isSubmitting: Boolean,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onShowCodeInfo: () -> Unit
) {
    var codeFocused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val compact = codeFocused || maxHeight < 600.dp || LocalDensity.current.fontScale >= 1.3f
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = 24.dp, end = 24.dp, top = if (compact) 16.dp else 56.dp, bottom = 24.dp)
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(28.dp)) {
                    Box(
                        Modifier.size(if (compact) 48.dp else 72.dp).clip(RoundedCornerShape(if (compact) 15.dp else 22.dp))
                            .background(BrandAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(DumbbellIcon, contentDescription = null, tint = OnBrandAccent,
                            modifier = Modifier.size(if (compact) 28.dp else 40.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Allenati con la tua scheda",
                            style = if (compact) MaterialTheme.typography.headlineSmall
                            else MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, lineHeight = 37.sp),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (!compact) Text(
                            "Inserisci il codice che ti ha dato il trainer di Palestra Sportilia.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Codice di accesso", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clearAndSetSemantics { })
                        OutlinedTextField(
                            value = code,
                            onValueChange = onCodeChange,
                            leadingIcon = { Icon(KeyIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            isError = codeError != null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                            singleLine = true,
                            enabled = !isSubmitting,
                            textStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 6.7.sp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)
                                .onFocusChanged { codeFocused = it.isFocused }
                                .semantics { contentDescription = "Codice di accesso" },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.primary,
                                cursorColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        if (codeError != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                                Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error)
                                Text(codeError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f))
                            }
                        } else Text("Lo trovi nel messaggio del trainer.", style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.weight(1f).heightIn(min = 24.dp))
                Button(
                    onClick = onSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    shape = RoundedCornerShape(28.dp),
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isSubmitting) "Accesso in corso…" else "Accedi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onShowCodeInfo,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Non hai il codice?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private suspend fun register(
    codice: String,
    context: Context,
    navController: NavHostController,
    onError: (String) -> Unit
) {
    try {
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) {
            auth.signInAnonymously().await()
        }

        val db = FirebaseDatabase.getInstance().getReference("users")
        val normalizedCode = codice.trim()
        val userSnapshot = db.child(normalizedCode).get().await()

        val isAdmin = AdminAccessValidator.isAdminCode(normalizedCode)
        if (isAdmin) {
            salvaCodeInSharedPreferences(context, "")
            AdminAccessValidator.saveAdminSession(context, normalizedCode)
        } else {
            AdminAccessValidator.clearAdminSession(context)
        }

        if (isAdmin) {
            navController.navigate("admin") {
                popUpTo("login") { inclusive = true }
                launchSingleTop = true
            }
        } else if (userSnapshot.exists()) {
            val userName = userSnapshot.child("nome").getValue(String::class.java)
            val profileUpdates = userProfileChangeRequest {
                displayName = userName
            }
            auth.currentUser?.updateProfile(profileUpdates)?.await()
            salvaCodeInSharedPreferences(context, code = normalizedCode)
            navController.navigate("content") {
                popUpTo("login") { inclusive = true }
                launchSingleTop = true
            }
        } else {
            onError("Il codice non è valido. Controllalo e riprova.")
        }
    } catch (exception: Exception) {
        Log.e(LOGIN_TAG, "Login registration failed", exception)
        onError(LOGIN_GENERIC_ERROR)
    }
}

fun salvaCodeInSharedPreferences(context: Context, code: String) {
    val sharedPreferences = context.getSharedPreferences("shared", Context.MODE_PRIVATE)
    val editor = sharedPreferences.edit()
    editor.putString("code", code)
    editor.apply()
}

@Preview(name = "Login light", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun LoginLightPreview() {
    SportiliAppTheme(isDarkTheme = false) {
        LoginContent(
            code = "",
            codeError = null,
            isSubmitting = false,
            onCodeChange = {},
            onSubmit = {},
            onShowCodeInfo = {}
        )
    }
}

@Preview(
    name = "Login dark",
    showBackground = true,
    widthDp = 360,
    heightDp = 640,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun LoginDarkPreview() {
    SportiliAppTheme(isDarkTheme = true) {
        LoginContent(
            code = "SPORTILI24",
            codeError = null,
            isSubmitting = false,
            onCodeChange = {},
            onSubmit = {},
            onShowCodeInfo = {}
        )
    }
}

@Preview(
    name = "Login font grande ed errore",
    showBackground = true,
    widthDp = 320,
    heightDp = 640,
    fontScale = 1.6f
)
@Composable
private fun LoginLargeFontPreview() {
    SportiliAppTheme(isDarkTheme = false) {
        LoginContent(
            code = "",
            codeError = "Inserisci il codice di accesso.",
            isSubmitting = false,
            onCodeChange = {},
            onSubmit = {},
            onShowCodeInfo = {}
        )
    }
}
