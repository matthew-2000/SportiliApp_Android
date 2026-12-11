package com.matthew.sportiliapp.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.matthew.sportiliapp.ui.theme.DownloadIcon
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.pm.PackageInfoCompat
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

/**
 * Optional "update recommended" notice. Never blocks the app.
 *
 * The trainer sets `appConfig/android/latestVersionCode` (a number) from the Firebase console
 * after a release. Older app versions do not read this node, so it changes nothing for them.
 */
object UpdateNotice {
    const val LATEST_VERSION_PATH = "appConfig/android/latestVersionCode"
    private const val PREFS = "update_notice"
    private const val DISMISSED_KEY = "dismissedVersionCode"

    /** Show only when a newer build exists and the user has not already postponed that build. */
    fun shouldRecommend(installed: Long, latest: Long?, dismissed: Long): Boolean =
        latest != null && latest > installed && latest > dismissed

    fun parseLatest(value: Any?): Long? = when (value) {
        is Number -> value.toLong()
        is String -> value.trim().toLongOrNull()
        else -> null
    }?.takeIf { it > 0 }

    fun installedVersionCode(context: Context): Long = try {
        PackageInfoCompat.getLongVersionCode(
            context.packageManager.getPackageInfo(context.packageName, 0)
        )
    } catch (_: Exception) {
        Long.MAX_VALUE // unknown: never nag
    }

    fun dismissed(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(DISMISSED_KEY, 0)

    fun dismiss(context: Context, latest: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(DISMISSED_KEY, latest).apply()
    }

    fun openStore(context: Context) {
        val id = context.packageName
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$id"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(market)
        } catch (_: ActivityNotFoundException) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$id"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

/** A newer build than the installed one; [name] comes from the optional `latestVersionName` node. */
data class AvailableUpdate(val code: Long, val name: String?)

/** Loaded once per launch; read by the Home banner and the Impostazioni "Versione" row. */
object UpdateState {
    val available = mutableStateOf<AvailableUpdate?>(null)
    val bannerVisible = mutableStateOf(false)
}

/** Reads `appConfig/android` once per launch. Older app versions do not read it; never blocks. */
@Composable
fun LoadUpdateNotice() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val node = try {
            FirebaseDatabase.getInstance().getReference("appConfig/android").get().await()
        } catch (_: Exception) {
            null // offline or missing node: stay silent
        } ?: return@LaunchedEffect
        val parsed = UpdateNotice.parseLatest(node.child("latestVersionCode").value) ?: return@LaunchedEffect
        val installed = UpdateNotice.installedVersionCode(context)
        if (parsed <= installed) return@LaunchedEffect
        val name = (node.child("latestVersionName").value as? String)?.trim()?.takeIf { it.isNotEmpty() }
        UpdateState.available.value = AvailableUpdate(parsed, name)
        UpdateState.bannerVisible.value = UpdateNotice.shouldRecommend(installed, parsed, UpdateNotice.dismissed(context))
    }
}

/** Inline banner at the top of Home while an update is pending and not postponed. */
@Composable
fun UpdateNoticeHost(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val pending = UpdateState.available.value ?: return
    if (!UpdateState.bannerVisible.value) return
    val later = { UpdateNotice.dismiss(context, pending.code); UpdateState.bannerVisible.value = false }
    UpdateBanner(modifier = modifier, versionName = pending.name, onUpdate = { UpdateNotice.openStore(context) }, onLater = later)
}

@Composable
fun UpdateBanner(modifier: Modifier = Modifier, versionName: String? = null, onUpdate: () -> Unit, onLater: () -> Unit) {
    val colors = MaterialTheme.sportiliStatusColors
    Surface(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(18.dp),
        color = colors.infoContainer,
        contentColor = colors.onInfoContainer
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(DownloadIcon, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(if (versionName != null) "SportiliApp $versionName è disponibile." else "Una nuova versione di SportiliApp è disponibile.")
                    }
                    append(" Puoi continuare a usare questa versione.")
                },
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onUpdate, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("Aggiorna", fontWeight = FontWeight.Bold, color = colors.onInfoContainer)
            }
            IconButton(onClick = onLater, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Chiudi", modifier = Modifier.size(18.dp))
            }
        }
    }
}
