package com.azerostudio.kadan.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.azerostudio.kadan.focus.FocusBlockService
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.focus.protectedPackages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.produceState

@Composable
internal fun FocusSettings(
    sessions: FocusSessions,
    exactAlarmGranted: Boolean,
    onOpenExactAlarmSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val blocked by sessions.blocked.collectAsState()
    val quiet by sessions.quietMode.collectAsState()
    var chooseApps by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val overlayGranted = remember(refresh) { Settings.canDrawOverlays(context) }
    val accessibilityGranted = remember(refresh) {
        context.getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.name == FocusBlockService::class.java.name }
    }
    val quietGranted = remember(refresh) {
        context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
    }

    Text("Sesi fokus", style = MaterialTheme.typography.titleMedium)
    TextButton(onClick = { chooseApps = true }) {
        Text("Aplikasi yang diblokir saat fokus (${blocked.size})")
    }
    Text(
        "Aksesibilitas memakai nama paket. Isi layar tidak dibaca.",
        style = MaterialTheme.typography.bodySmall
    )
    PermissionButton("Tampil di atas aplikasi lain", overlayGranted) {
        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
    }
    PermissionButton("Aksesibilitas Kadan", accessibilityGranted) {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }
    if (android.os.Build.VERSION.SDK_INT >= 31) {
        PermissionButton("Alarm & pengingat", exactAlarmGranted, onOpenExactAlarmSettings)
    }
    PermissionButton("Akses Jangan Ganggu", quietGranted) {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    }
    Row(
        Modifier.fillMaxWidth().toggleable(value = quiet, role = Role.Switch, enabled = quietGranted) {
            sessions.setQuietMode(it)
        }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Jangan Ganggu saat fokus", modifier = Modifier.weight(1f))
        Switch(checked = quiet && quietGranted, onCheckedChange = null, enabled = quietGranted)
    }

    if (chooseApps) {
        BlockedAppsDialog(blocked, sessions::setBlocked) { chooseApps = false }
    }
}

@Composable
private fun PermissionButton(label: String, granted: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text("$label · ${if (granted) "Aktif" else "Atur akses"}")
    }
}

private data class AppChoice(val packageName: String, val label: String)

private fun launchableApps(context: Context): List<AppChoice> {
    val excluded = protectedPackages(context)
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val pm = context.packageManager
    return pm.queryIntentActivities(launcher, PackageManager.MATCH_ALL)
        .filter { it.activityInfo.packageName !in excluded }
        .distinctBy { it.activityInfo.packageName }
        .map { AppChoice(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .sortedBy { it.label.lowercase() }
}

@Composable
private fun BlockedAppsDialog(
    blocked: Set<String>,
    onChange: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val apps by produceState<List<AppChoice>?>(null, context) {
        value = withContext(Dispatchers.IO) { launchableApps(context) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aplikasi yang diblokir") },
        text = {
            val choices = apps
            if (choices == null) {
                Text("Memuat aplikasi…")
            } else if (choices.isEmpty()) {
                Text("Tidak ada aplikasi yang bisa dipilih.")
            } else {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(choices, key = { it.packageName }) { app ->
                        val checked = app.packageName in blocked
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(value = checked, role = Role.Checkbox) { onChange(app.packageName, it) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Column(Modifier.padding(start = 10.dp, top = 6.dp, bottom = 6.dp)) {
                                Text(app.label)
                                Text(app.packageName, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Selesai") } }
    )
}
