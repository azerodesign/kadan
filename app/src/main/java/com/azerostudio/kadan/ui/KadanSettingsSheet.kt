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
import androidx.compose.material3.OutlinedButton
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.azerostudio.kadan.update.UpdateChecker
import com.azerostudio.kadan.update.AvailableUpdate
import com.azerostudio.kadan.update.UpdateResult
import com.azerostudio.kadan.update.DownloadOutcome
import com.azerostudio.kadan.update.DownloadPhase
import com.azerostudio.kadan.update.DownloadProgress
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
    onOpenNotes: () -> Unit,
    onOpenDataStructure: () -> Unit,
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
                onClick = onOpenNotes,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_kadan_note), null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("Knote", fontWeight = FontWeight.Bold)
                        Text("Fitur utama: markdown + wikilink [[…]] ala Obsidian", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            Card(
                onClick = onOpenDataStructure,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_kadan_database), null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("Struktur data", fontWeight = FontWeight.Bold)
                        Text("Isi database lokal, transparan apa adanya", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
            }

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
                        UpdateSection()
                    }
                }
            }
        }
    }
}


private enum class UpdateUiPhase { IDLE, CHECKING, DOWNLOADING, VERIFYING, READY, FAILED }

/**
 * Kartu update (v1.5.9): prosesnya selalu kelihatan — memeriksa,
 * mengunduh (bar + persen + MB + kecepatan + sisa waktu), memverifikasi,
 * siap install, atau gagal dengan tombol coba lagi. Tombol tidak pernah
 * abu-abu diam tanpa penjelasan; saat download tombolnya jadi Batalkan.
 */
@Composable
private fun UpdateSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var available by remember { mutableStateOf<AvailableUpdate?>(null) }
    var phase by remember { mutableStateOf(UpdateUiPhase.IDLE) }
    var progress by remember { mutableStateOf<DownloadProgress?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var readyApk by remember { mutableStateOf<File?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun startCheck() {
        phase = UpdateUiPhase.CHECKING
        status = null
        job = scope.launch {
            try {
                when (val r = UpdateChecker.check()) {
                    is UpdateResult.Available -> {
                        available = r.info
                        phase = UpdateUiPhase.IDLE
                        val size = if (r.info.sizeBytes > 0) {
                            " (${formatMb(r.info.sizeBytes)} MB)"
                        } else ""
                        status = "Ada v${r.info.version}$size, tekan Update buat download"
                    }
                    UpdateResult.UpToDate -> {
                        phase = UpdateUiPhase.IDLE
                        status = "Sudah versi terbaru"
                    }
                    is UpdateResult.Failed -> {
                        phase = UpdateUiPhase.FAILED
                        status = "Gagal cek update: ${r.message}"
                    }
                }
            } catch (e: CancellationException) {
                phase = UpdateUiPhase.IDLE
                status = "Pemeriksaan dibatalkan"
            }
        }
    }

    fun startDownload(info: AvailableUpdate) {
        phase = UpdateUiPhase.DOWNLOADING
        progress = null
        status = null
        readyApk = null
        job = scope.launch {
            try {
                when (val outcome = UpdateChecker.downloadAndInstall(context, info) { p ->
                    progress = p
                    phase = when (p.phase) {
                        DownloadPhase.DOWNLOADING -> UpdateUiPhase.DOWNLOADING
                        DownloadPhase.VERIFYING -> UpdateUiPhase.VERIFYING
                        DownloadPhase.READY -> UpdateUiPhase.READY
                    }
                }) {
                    is DownloadOutcome.Ready -> {
                        readyApk = outcome.apk
                        phase = UpdateUiPhase.READY
                    }
                    is DownloadOutcome.Failed -> {
                        phase = UpdateUiPhase.FAILED
                        status = "Gagal download v${info.version}: ${outcome.message}"
                    }
                }
            } catch (e: CancellationException) {
                phase = UpdateUiPhase.IDLE
                progress = null
                status = "Unduhan dibatalkan"
            }
        }
    }

    val headline: String? = when (phase) {
        UpdateUiPhase.CHECKING -> "Memeriksa update…"
        UpdateUiPhase.DOWNLOADING -> {
            val info = available
            val p = progress
            when {
                info == null -> "Mengunduh update…"
                p?.percent != null ->
                    "Mengunduh v${info.version} — ${p.percent}% " +
                        "(${formatMb(p.downloadedBytes)} dari ${formatMb(p.totalBytes)} MB)"
                p != null ->
                    "Mengunduh v${info.version} — ${formatMb(p.downloadedBytes)} MB terunduh"
                else -> "Menghubungkan ke server…"
            }
        }
        UpdateUiPhase.VERIFYING -> "Memverifikasi file update…"
        UpdateUiPhase.READY -> "Siap install — installer dibuka, ikuti langkahnya"
        UpdateUiPhase.FAILED, UpdateUiPhase.IDLE -> status
    }
    if (phase == UpdateUiPhase.DOWNLOADING || phase == UpdateUiPhase.CHECKING) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 3.dp)
            Text("  Mengunduh… jangan tutup Kadan", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
    if (headline != null) {
        Text(
            headline,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = if (phase == UpdateUiPhase.FAILED) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.padding(top = 6.dp)
        )
    }

    // Baris kedua: kecepatan + estimasi sisa, biar kelihatan hidup.
    val p = progress
    if (phase == UpdateUiPhase.DOWNLOADING && p != null && p.speedBytesPerSec > 0) {
        val eta = p.etaSeconds?.let { " · sisa ±${formatEta(it)}" } ?: ""
        Text(
            "${formatSpeed(p.speedBytesPerSec)}$eta",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    val showBar = phase == UpdateUiPhase.CHECKING ||
        phase == UpdateUiPhase.DOWNLOADING ||
        phase == UpdateUiPhase.VERIFYING ||
        phase == UpdateUiPhase.READY
    if (showBar) {
        val target = when (phase) {
            UpdateUiPhase.READY, UpdateUiPhase.VERIFYING -> 1f
            else -> p?.fraction
        }
        if (target != null) {
            val animated by animateFloatAsState(
                targetValue = target,
                animationSpec = tween(durationMillis = 250),
                label = "updateProgress"
            )
            LinearProgressIndicator(
                progress = { animated },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(12.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )
        } else {
            // Total tidak diketahui: indeterminate + MB berjalan di headline.
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )
        }
    }

    when (phase) {
        UpdateUiPhase.DOWNLOADING, UpdateUiPhase.VERIFYING -> {
            OutlinedButton(
                onClick = { job?.cancel() },
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text("Batalkan unduhan")
            }
        }
        UpdateUiPhase.CHECKING -> {
            OutlinedButton(
                onClick = { job?.cancel() },
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text("Batalkan pemeriksaan")
            }
        }
        UpdateUiPhase.READY -> {
            Button(
                onClick = { readyApk?.let { UpdateChecker.install(context, it) } },
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text("Buka installer lagi")
            }
        }
        UpdateUiPhase.FAILED -> {
            Button(
                onClick = {
                    val info = available
                    if (info != null) startDownload(info) else startCheck()
                },
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text("Coba lagi")
            }
        }
        UpdateUiPhase.IDLE -> {
            Button(
                onClick = {
                    val info = available
                    if (info != null) startDownload(info) else startCheck()
                },
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text(
                    if (available != null) "Update ke v${available!!.version}"
                    else "Cek update"
                )
            }
        }
    }
}

/** "5,1" — MB satu desimal, koma ala Indonesia. */
private fun formatMb(bytes: Long): String {
    val mb = bytes / 1_000_000.0
    return String.format(java.util.Locale("id", "ID"), "%.1f", mb)
}

private fun formatSpeed(bytesPerSec: Long): String =
    if (bytesPerSec >= 1_000_000) "${formatMb(bytesPerSec)} MB/d"
    else "${bytesPerSec / 1_000} KB/d"

private fun formatEta(seconds: Long): String = when {
    seconds < 60 -> "$seconds dtk"
    seconds < 3600 -> "${seconds / 60} mnt ${seconds % 60} dtk"
    else -> "${seconds / 3600} jam ${(seconds % 3600) / 60} mnt"
}
