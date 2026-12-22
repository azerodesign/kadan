package com.azerostudio.kadan.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.azerostudio.kadan.update.UpdateChecker
import com.azerostudio.kadan.update.AvailableUpdate
import com.azerostudio.kadan.update.UpdateResult
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.BuildConfig
import androidx.compose.material3.ExperimentalMaterial3Api
import com.azerostudio.kadan.R
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KadanSettingsSheet(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    sessions: FocusSessions,
    exactAlarmGranted: Boolean,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenDeviceInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_dashboard_settings),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text("Pengaturan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Text("Atur tampilan dan sesi fokus", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_kadan_dark_mode),
                            contentDescription = null,
                            modifier = Modifier.size(34.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(Modifier.padding(start = 12.dp)) {
                            Text("Tampilan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Pilih tema untuk Kadan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val label = when (mode) {
                                ThemeMode.SYSTEM -> "Sistem"
                                ThemeMode.LIGHT -> "Terang"
                                ThemeMode.DARK -> "Gelap"
                            }
                            FilterChip(
                                modifier = Modifier.heightIn(min = 44.dp),
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            FocusSettings(
                sessions = sessions,
                exactAlarmGranted = exactAlarmGranted,
                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                onOpenNotificationSettings = onOpenNotificationSettings
            )

            Card(
                onClick = onOpenDeviceInfo,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_kadan_smartphone), null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("Info device", fontWeight = FontWeight.Bold)
                        Text("Lihat spesifikasi perangkat ini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(painterResource(R.drawable.kadan_cat_launcher), null, Modifier.size(44.dp))
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("Kadan", fontWeight = FontWeight.Bold)
                        Text("Versi ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val context = LocalContext.current
                        val scope = rememberCoroutineScope()
                        var status by remember { mutableStateOf<String?>(null) }
                        var available by remember { mutableStateOf<AvailableUpdate?>(null) }
                        var busy by remember { mutableStateOf(false) }
                        var progress by remember { mutableStateOf<Float?>(null) }
                        if (status != null) {
                            Text(status!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
                        }
                        if (busy && progress != null) {
                            LinearProgressIndicator(
                                progress = { progress!! },
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                            )
                        } else if (busy) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                            )
                        }
                        Button(
                            enabled = !busy,
                            modifier = Modifier.padding(top = 10.dp),
                            onClick = {
                                val info = available
                                busy = true
                                scope.launch {
                                    if (info != null) {
                                        progress = 0f
                                        status = "Download v${info.version}… 0%"
                                        val err = UpdateChecker.downloadAndInstall(context, info) { fraction, done, total ->
                                            progress = if (fraction >= 0f) fraction else null
                                            val mb = done / 1048576.0
                                            status = if (total > 0) {
                                                "Download v${info.version}… ${(fraction * 100).toInt()}% (${"%.1f".format(mb)} / ${"%.1f".format(total / 1048576.0)} MB)"
                                            } else {
                                                "Download v${info.version}… ${"%.1f".format(mb)} MB"
                                            }
                                        }
                                        progress = null
                                        status = err ?: "Installer dibuka, ikuti langkahnya"
                                    } else {
                                        status = "Cek update…"
                                        when (val r = UpdateChecker.check()) {
                                            is UpdateResult.Available -> {
                                                available = r.info
                                                status = "Ada v${r.info.version}, tekan lagi buat download + install"
                                            }
                                            UpdateResult.UpToDate -> status = "Sudah versi terbaru"
                                            is UpdateResult.Failed -> status = "Gagal cek: ${r.message}"
                                        }
                                    }
                                    busy = false
                                }
                            }
                        ) {
                            Text(if (available != null) "Update ke v${available!!.version}" else "Cek update")
                        }
                    }
                }
            }
        }
    }
}
