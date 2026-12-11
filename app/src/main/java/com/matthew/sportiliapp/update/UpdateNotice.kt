package com.matthew.sportiliapp.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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

/** Reads the latest version once per launch and shows a small dismissible card when useful. Never blocks. */
@Composable
fun UpdateNoticeHost(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var latest by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        val remote = try {
            FirebaseDatabase.getInstance().getReference(UpdateNotice.LATEST_VERSION_PATH).get().await().value
        } catch (_: Exception) {
            null // offline or missing node: stay silent
        }
        val parsed = UpdateNotice.parseLatest(remote)
        if (UpdateNotice.shouldRecommend(
                UpdateNotice.installedVersionCode(context), parsed, UpdateNotice.dismissed(context)
            )
        ) latest = parsed
    }

    val pending = latest ?: return
    val later = { UpdateNotice.dismiss(context, pending); latest = null }
    UpdateBanner(modifier = modifier, onUpdate = { later(); UpdateNotice.openStore(context) }, onLater = later)
}

@Composable
fun UpdateBanner(modifier: Modifier = Modifier, onUpdate: () -> Unit, onLater: () -> Unit) {
    val colors = MaterialTheme.sportiliStatusColors
    Surface(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(18.dp),
        color = colors.infoContainer,
        contentColor = colors.onInfoContainer,
        shadowElevation = 4.dp
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Aggiornamento disponibile", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Puoi continuare a usare questa versione.", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onUpdate) { Text("Aggiorna", fontWeight = FontWeight.Bold, color = colors.onInfoContainer) }
            IconButton(onClick = onLater) { Icon(Icons.Filled.Close, contentDescription = "Più tardi") }
        }
    }
}
