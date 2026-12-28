package com.azerostudio.kadan.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.BuildConfig
import com.azerostudio.kadan.R
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.ui.theme.ThemeMode
import com.azerostudio.kadan.ui.theme.pressScale
import com.azerostudio.kadan.update.AvailableUpdate
import com.azerostudio.kadan.update.DownloadOutcome
import com.azerostudio.kadan.update.DownloadPhase
import com.azerostudio.kadan.update.DownloadProgress
import com.azerostudio.kadan.update.UpdateChecker
import com.azerostudio.kadan.update.UpdateResult
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/*
 * Pengaturan (v1.9.0): kartu Tentang Kadan + Cek update PALING ATAS
 * sheet, lalu streak, lalu section rapi Tampilan / Fokus / Data.
 * Ikon chip konsisten (primaryContainer 40dp), spacing seragam,
 * entrance stagger fade+rise per section (mati saat kurangi animasi).
 * Sheet memakai spring bawaan ModalBottomSheet M3.
 */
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
    onOpenEmber: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenDataStructure: () -> Unit,
    onOpenStreaks: () -> Unit = {},
    onDismiss: () -> Unit,
    tasks: List<com.azerostudio.kadan.data.Task> = emptyList(),
    reduceMotion: Boolean = false,
    onReduceMotionChange: (Boolean) -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1) TENTANG — paling atas: About Kadan + versi + cek update.
            SettingsEntrance(0, reduceMotion) { AboutKadanCard() }

            SettingsEntrance(1, reduceMotion) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingsIconChip(R.drawable.ic_dashboard_settings, 38)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("Pengaturan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text("Tampilan, fokus, dan data Kadan", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // v3.2.2: statistik streak besar pindah ke halaman
            // Streaks; di Settings cukup baris ringkas satu angka
            // (sumber sama: computeStreak + ledger).
            SettingsEntrance(2, reduceMotion) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val prefs by androidx.compose.runtime.remember(context) {
                    StreakPreferences.flow(context)
                }.collectAsState(initial = StreakPrefs())
                val info = androidx.compose.runtime.remember(tasks, prefs) {
                    computeStreak(tasks, prefs)
                }
                SettingsNavRow(
                    icon = R.drawable.ic_kadan_flame,
                    title = "Streaks · ${info.current} hari",
                    subtitle = "Heatmap aktivitas, milestone, dan freeze",
                    reduceMotion = reduceMotion,
                    onClick = onOpenStreaks
                )
            }

            // 2) TAMPILAN
            SettingsEntrance(3, reduceMotion) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionHeader("Tampilan", "Tema dan gerak antarmuka")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SettingsIconChip(R.drawable.ic_kadan_dark_mode, 36)
                                Column(Modifier.padding(start = 12.dp)) {
                                    Text("Tema", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                                        modifier = Modifier.heightIn(min = 38.dp),
                                        selected = themeMode == mode,
                                        onClick = { onThemeModeChange(mode) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            HorizontalDivider(
                                Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Row(
                                Modifier.fillMaxWidth()
                                    .toggleable(value = reduceMotion, role = Role.Switch) {
                                        onReduceMotionChange(it)
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsIconChip(R.drawable.ic_kadan_visibility, 36)
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text("Kurangi animasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Transisi dan efek gerak dipersingkat",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = reduceMotion, onCheckedChange = null)
                            }
                        }
                    }
                }
            }

            // 3) FOKUS
            SettingsEntrance(4, reduceMotion) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionHeader("Fokus", "Aplikasi yang dijeda dan akses Kadan")
                    FocusSettings(
                        sessions = sessions,
                        exactAlarmGranted = exactAlarmGranted,
                        onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                        onOpenNotificationSettings = onOpenNotificationSettings
                    )
                }
            }

            // 4) DATA
            SettingsEntrance(5, reduceMotion) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionHeader("Data", "Catatan, database lokal, dan perangkat")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column {
                            SettingsNavRow(
                                R.drawable.ic_kadan_note, "Knote",
                                "Knote markdown + wikilink [[…]] ala Obsidian",
                                reduceMotion, onOpenNotes
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            SettingsNavRow(
                                R.drawable.ic_kadan_database, "Struktur data",
                                "Isi database lokal, transparan apa adanya",
                                reduceMotion, onOpenDataStructure
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            SettingsNavRow(
                                R.drawable.ic_kadan_checklist, "Pratinjau Kadan Ember",
                                "Lihat daftar tugas dalam tampilan baru",
                                reduceMotion, onOpenEmber
                            )
                            SettingsNavRow(
                                R.drawable.ic_kadan_smartphone, "Info device",
                                "Lihat spesifikasi perangkat ini",
                                reduceMotion, onOpenDeviceInfo
                            )
                        }
                    }
                    Text(
                        "Kadan v${BuildConfig.VERSION_NAME} · data tersimpan lokal di perangkat ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
    }
}

/** Kartu Tentang Kadan: identitas + versi + status/tombol update. */
@Composable
private fun AboutKadanCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DownsampledImage(
                    resId = R.drawable.kadan_brand_logo,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                    targetPx = 160
                )
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(
                        "Kadan",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Pengingat tugas & sesi fokus",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            UpdateSection()
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String, subtitle: String) {
    Column(Modifier.padding(start = 4.dp)) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: Int,
    title: String,
    subtitle: String,
    reduceMotion: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().pressScale(interaction, reduceMotion, 0.985f)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIconChip(icon, 36)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                painterResource(R.drawable.ic_dashboard_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Entrance stagger per section; langsung tampil saat reduce-motion. */
@Composable
private fun SettingsEntrance(index: Int, reduceMotion: Boolean, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) fadeIn(tween(0)) else
            fadeIn(tween(170, delayMillis = index * 25)) +
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 400f),
                    initialOffsetY = { it / 8 }
                )
    ) { content() }
}

/** Ikon fitur di chip primaryContainer (royal tema), ikon onPrimaryContainer. */
@Composable
private fun SettingsIconChip(icon: Int, chipSize: Int) {
    Box(
        Modifier.size(chipSize.dp).clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon), null,
            Modifier.size((chipSize * 0.58f).dp),
            tint = MaterialTheme.colorScheme.onPrimaryContainer
        )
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
        // Bar langsung muncul di 0% sejak tombol ditekan (v1.6.1), tidak
        // menunggu koneksi/redirect GitHub selesai dulu.
        progress = DownloadProgress(
            DownloadPhase.DOWNLOADING, 0L,
            if (info.sizeBytes > 0) info.sizeBytes else -1L, 0L, null
        )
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
    if (headline != null) {
        Text(
            headline,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = if (phase == UpdateUiPhase.FAILED) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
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
                animationSpec = tween(durationMillis = 350),
                label = "updateProgress"
            )
            // Persen besar yang ikut bergerak + bar tebal ber-shimmer,
            // biar animasinya benar-benar kelihatan (v1.6.1).
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pulse = rememberInfiniteTransition(label = "updatePulse")
                val pulseAlpha = pulse.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 550, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "updatePulseAlpha"
                )
                Box(
                    Modifier.size(11.dp).graphicsLayer {
                        // Fase layer (v2.0.4): pulse tidak lagi
                        // me-recompose baris progres tiap frame.
                        alpha = if (phase == UpdateUiPhase.READY) 1f else pulseAlpha.value
                    }.clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer)
                )
                Text(
                    "${(animated * 100).toInt()}%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(start = 10.dp)
                )
                val pNow = progress
                if (pNow != null && pNow.totalBytes > 0) {
                    Text(
                        "${formatMb(pNow.downloadedBytes)} dari ${formatMb(pNow.totalBytes)} MB",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
            }
            val shimmer = rememberInfiniteTransition(label = "updateShimmer")
            val shimmerFraction by shimmer.animateFloat(
                initialValue = -0.4f,
                targetValue = 1.4f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1100, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "updateShimmerFraction"
            )
            BoxWithConstraints(
                Modifier.fillMaxWidth().padding(top = 8.dp).height(14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                val barWidthPx = constraints.maxWidth
                Box(
                    Modifier.fillMaxWidth(animated.coerceIn(0.02f, 1f)).height(14.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        )
                ) {
                    // Sapuan cahaya yang jalan terus di atas isian bar.
                    Box(
                        Modifier.fillMaxWidth(0.35f).height(14.dp)
                            .offset {
                                IntOffset(
                                    x = (shimmerFraction * barWidthPx).toInt(),
                                    y = 0
                                )
                            }
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                    )
                                )
                            )
                    )
                }
            }
        } else {
            // Total tidak diketahui: indeterminate + MB berjalan di headline.
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(10.dp),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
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
