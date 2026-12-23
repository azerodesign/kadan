package com.azerostudio.kadan.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.core.app.NotificationManagerCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.azerostudio.kadan.focus.FocusBlockService
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.focus.protectedPackages
import com.azerostudio.kadan.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.produceState

@Composable
internal fun FocusSettings(
    sessions: FocusSessions,
    exactAlarmGranted: Boolean,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val blocked by sessions.blocked.collectAsState()
    val quiet by sessions.quietMode.collectAsState()
    val strict by sessions.strictMode.collectAsState()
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
    val accessibilityStatus = remember(refresh) {
        com.azerostudio.kadan.focus.focusAccessibilityStatus(context)
    }
    val quietGranted = remember(refresh) {
        context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
    }
    val usageGranted = remember(refresh) {
        com.azerostudio.kadan.focus.hasUsageAccess(context)
    }

    Text("Sesi fokus", style = MaterialTheme.typography.titleLarge)
    Text("Pilih aplikasi yang ingin dijeda dan kelola akses Kadan.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Card(onClick = { chooseApps = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_kadan_focus), null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Aplikasi yang dijeda", style = MaterialTheme.typography.titleMedium)
                Text(if (blocked.isEmpty()) "Belum ada aplikasi dipilih" else "${blocked.size} aplikasi dipilih", style = MaterialTheme.typography.bodySmall)
            }
            Text("Pilih", color = MaterialTheme.colorScheme.primary)
        }
    }
    val accessibilityRunning =
        accessibilityStatus == com.azerostudio.kadan.focus.FocusAccessibilityStatus.RUNNING
    if (blocked.isNotEmpty() && (!accessibilityRunning || !overlayGranted)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    "Supaya blokirnya bekerja",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "Kamu memilih aplikasi untuk diblokir saat Fokus. Blokir itu butuh " +
                        "Aksesibilitas Kadan (mengenali aplikasi yang dibuka, nama paket " +
                        "saja) dan Tampil di atas aplikasi lain (menutupi aplikasi " +
                        "pilihan). Tanpa keduanya sesi tetap jalan, tapi aplikasi " +
                        "pilihan tidak terblokir. Di Xiaomi/HyperOS, kalau aksesibilitas " +
                        "ditolak setelan terbatas: Info aplikasi Kadan → menu tiga titik " +
                        "→ Izinkan setelan terbatas, lalu aktifkan Fokus Kadan lagi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Row {
                    if (!accessibilityRunning) {
                        TextButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }) { Text("Atur aksesibilitas") }
                    }
                    if (!overlayGranted) {
                        TextButton(onClick = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }) { Text("Atur tampil di atas") }
                    }
                }
                if (!accessibilityRunning) {
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    }) { Text("Info aplikasi Kadan") }
                }
            }
        }
    }
    Text("AKSES APLIKASI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    PermissionCard("Notifikasi", NotificationManagerCompat.from(context).areNotificationsEnabled(), R.drawable.ic_kadan_notifications, onClick = onOpenNotificationSettings)
    PermissionCard("Tampil di atas aplikasi lain", overlayGranted, R.drawable.ic_kadan_layers, onClick = {
        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
    })
    // Status jujur 3 keadaan: berjalan / toggle nyala tapi tidak berjalan
    // ("Layanan ini tidak berfungsi" di HyperOS) / mati. Jangan pernah
    // bilang "Aktif" hanya karena toggle-nya nyala.
    PermissionCard(
        "Aksesibilitas Kadan",
        accessibilityStatus == com.azerostudio.kadan.focus.FocusAccessibilityStatus.RUNNING,
        R.drawable.ic_kadan_accessibility,
        statusText = when (accessibilityStatus) {
            com.azerostudio.kadan.focus.FocusAccessibilityStatus.RUNNING ->
                "Aktif & berjalan"
            com.azerostudio.kadan.focus.FocusAccessibilityStatus.ENABLED_NOT_RUNNING ->
                "Toggle nyala, tapi layanan tidak berjalan — matikan lalu nyalakan lagi"
            com.azerostudio.kadan.focus.FocusAccessibilityStatus.OFF ->
                "Ketuk untuk mengatur"
        }
    ) {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }
    if (accessibilityStatus == com.azerostudio.kadan.focus.FocusAccessibilityStatus.ENABLED_NOT_RUNNING) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    "Fokus Kadan tidak berfungsi?",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    "Di HyperOS ini sering terjadi setelah update APK: toggle masih nyala, " +
                        "tapi layanan lama sudah tidak terikat. Perbaikannya: buka Aksesibilitas " +
                        "> Fokus Kadan, matikan toggle-nya, tunggu sebentar, lalu nyalakan lagi. " +
                        "Kalau muncul penolakan setelan terbatas, buka Info aplikasi Kadan, tekan " +
                        "menu tiga titik, pilih Izinkan setelan terbatas, lalu ulangi toggle-nya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Row {
                    TextButton(onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }) { Text("Buka Aksesibilitas") }
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    }) { Text("Info aplikasi") }
                }
            }
        }
    }
    if (android.os.Build.VERSION.SDK_INT >= 31) PermissionCard("Alarm & pengingat", exactAlarmGranted, R.drawable.ic_kadan_alarm, onClick = onOpenExactAlarmSettings)
    PermissionCard("Akses Jangan Ganggu", quietGranted, R.drawable.ic_kadan_dark_mode, onClick = {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    })
    PermissionCard(
        "Akses penggunaan (penjaga cadangan)",
        usageGranted,
        R.drawable.ic_kadan_layers,
        statusText = if (usageGranted) {
            "Aktif — sesi tetap dijaga walau aksesibilitas mati"
        } else {
            "Ketuk untuk mengatur — cadangan kalau aksesibilitas mati"
        }
    ) {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }
    Text("Kadan hanya mendeteksi nama paket aplikasi untuk menjalankan blokir fokus.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        Modifier.fillMaxWidth().toggleable(value = strict, role = Role.Switch) {
            sessions.setStrictMode(it)
        }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Mode ketat")
            Text(
                "Selama sesi berjalan, Pengaturan & installer ikut dijeda — " +
                    "jalan pintas force-stop/uninstall ditutup. Di luar sesi bebas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = strict, onCheckedChange = null)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("Batas yang jujur", style = MaterialTheme.typography.titleSmall)
            Text(
                "Kadan aplikasi pihak ketiga, jadi tidak ada blokir yang mutlak: " +
                    "force-stop, uninstall, dan mematikan aksesibilitas dari Pengaturan " +
                    "tidak bisa dicegah total oleh aplikasi mana pun. Mode ketat + " +
                    "penjaga cadangan menutup jalan pintas yang umum selama sesi, " +
                    "tapi kalau kamu benar-benar niat keluar, selalu ada jalannya — " +
                    "itu memang hak pemilik HP.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
private fun PermissionCard(
    label: String,
    granted: Boolean,
    icon: Int,
    statusText: String? = null,
    onClick: () -> Unit
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(icon), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(statusText ?: (if (granted) "Aktif" else "Belum aktif"), style = MaterialTheme.typography.bodySmall, color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Icon(
                    painterResource(R.drawable.ic_dashboard_check),
                    contentDescription = "Aktif",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text("Atur", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
        }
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
            Column {
                Text(
                    "Aplikasi terpilih dijeda selama sesi Fokus. Blokirnya butuh " +
                        "Aksesibilitas Kadan + Tampil di atas aplikasi lain — " +
                        "Kadan minta keduanya sesudah kamu memilih, bukan di awal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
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
                            Modifier.fillMaxWidth().heightIn(min = 44.dp)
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
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Selesai") } }
    )
}
