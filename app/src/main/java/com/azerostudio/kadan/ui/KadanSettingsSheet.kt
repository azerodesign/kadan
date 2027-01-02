package com.azerostudio.kadan.ui
import androidx.compose.material3.TextButton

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text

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
import com.azerostudio.kadan.update.ReleaseChannel
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.azerostudio.kadan.ui.settings.SettingsGroup
import com.azerostudio.kadan.ui.settings.SettingsGroupLabel
import com.azerostudio.kadan.ui.settings.SettingsNavRow
import com.azerostudio.kadan.ui.settings.SettingsRowDivider
import com.azerostudio.kadan.ui.settings.SettingsToggleRow
import com.azerostudio.kadan.ui.theme.KadanIcons
import com.azerostudio.kadan.widget.KadanWidgetProvider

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
    onOpenFocusSettings: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenDataStructure: () -> Unit,
    onOpenStreaks: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenLicense: () -> Unit = {},
    onOpenCommunity: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onOpenFeatureDemo: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onDismiss: () -> Unit,
    tasks: List<com.azerostudio.kadan.data.Task> = emptyList(),
    reduceMotion: Boolean = false,
    onReduceMotionChange: (Boolean) -> Unit = {},
    directProfile:Boolean=false
) {
    val context = LocalContext.current
    var widgetPixelStyle by remember {
        mutableStateOf(
            context.getSharedPreferences("kadan_widget_settings", android.content.Context.MODE_PRIVATE)
                .getString("style", "glow") == "pixel"
        )
    }
    var section by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(if(directProfile)"Akun" else "") }
    val themeLabel = when (themeMode) {
        ThemeMode.SYSTEM -> "Sistem"
        ThemeMode.LIGHT -> "Ember Light"
        ThemeMode.DARK -> "Ember Dark"
        ThemeMode.MONOCHROME -> "Silver Edition"
    }
    fun back() { if(section.isEmpty() || directProfile && section=="Akun") onDismiss() else section="" }
    Dialog(onDismissRequest=::back,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
      Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal=16.dp)) {
          KadanTopBar(section.ifEmpty { "Pengaturan" },::back)
          val state = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
          state.SaveableStateProvider(section.ifBlank { "settings" }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=24.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                if(section.isEmpty()) {
                    if(com.azerostudio.kadan.ecosystem.Features.accounts)
                        ProfileShortcut { section="Akun" }
                    SettingsGroupLabel("Pengalaman")
                    SettingsGroup {
                        SettingsNavRow(KadanIcons.Eye.solid, "Tampilan", themeLabel) { section = "Tampilan" }
                        SettingsNavRow(KadanIcons.Layers.solid, "Widget", if (widgetPixelStyle) "Ember Pixel" else "Ember Glow") { section = "Widget" }
                        SettingsNavRow(KadanIcons.Flame.solid, "Personalisasi", if (reduceMotion) "Gerakan dikurangi" else "Gerakan penuh") { section = "Personalisasi" }
                        SettingsNavRow(KadanIcons.Session.solid, "Sesi Fokus", "Blokir aplikasi dan mode ketat", onClick = onOpenFocusSettings)
                        SettingsNavRow(KadanIcons.Bell.solid, "Suara & Notifikasi", "Alarm, getaran, dan izin") { section = "Suara & Notifikasi" }
                    }
                    if(com.azerostudio.kadan.ecosystem.Features.sync) {
                        SettingsGroupLabel("Ekosistem")
                        SettingsGroup {
                            SettingsNavRow(KadanIcons.Layers.solid,"Cloud Sync","Gabungkan perubahan antarperangkat"){section="Cloud Sync"}
                            SettingsNavRow(KadanIcons.Database.solid,"Backup & Restore","Cadangan dan pemulihan"){section="Backup & Restore"}
                            SettingsNavRow(R.drawable.ic_kadan_smartphone,"Perangkat terhubung","Kelola sesi"){section="Perangkat terhubung"}
                        }
                    }
                    SettingsGroupLabel("Akun & Privasi")
                    SettingsGroup {
                        if(com.azerostudio.kadan.ecosystem.Features.accounts)
                            SettingsNavRow(KadanIcons.User.solid,"Pengaturan Akun","Email dan keamanan sesi") { section="Pengaturan Akun" }
                        SettingsNavRow(KadanIcons.Eye.solid, "Privasi & Keamanan", "Persetujuan dan hapus data statistik") { section = "Privasi & Keamanan" }
                        SettingsNavRow(KadanIcons.Database.solid, "Data & Penyimpanan", "Knote dan data lokal") { section = "Data & Penyimpanan" }
                    }
                    SettingsGroupLabel("Bantuan")
                    SettingsGroup {
                        SettingsNavRow(KadanIcons.Bell.solid,"Pusat uji fitur","Simulasi tanpa mengubah data",onClick=onOpenFeatureDemo)
                        SettingsNavRow(KadanIcons.Download.solid,"Pembaruan aplikasi",BuildConfig.VERSION_NAME,onClick=onOpenUpdates)
                        SettingsNavRow(KadanIcons.Note.solid, "Panduan Kadan", "Tutorial dan orientasi awal", onClick = onOpenGuide)
                        SettingsNavRow(KadanIcons.Info.solid, "Tentang Kadan", "v${BuildConfig.VERSION_NAME}") { section = "Tentang Kadan" }
                    }
                } else {
                    SettingsGroup {
                        when(section) {
                            "Cloud Sync","Backup & Restore","Perangkat terhubung" -> if(com.azerostudio.kadan.ecosystem.Features.sync) EcosystemPage(section)
                            "Akun","Pengaturan Akun" -> IdentityPanel(tasks=tasks,admin=section=="Pengaturan Akun")
                            "Tampilan" -> ThemePicker(themeMode, onThemeModeChange, reduceMotion)
                            "Widget" -> {
                                WidgetThemePicker()
                                Text(
                                    "Gaya widget",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(start = 16.dp, top = 2.dp)
                                )
                                Text(
                                    "Glow memakai cahaya Ember lokal · Pixel memakai angka besar, glyph, dan border titik",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
                                )
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Glow","Pixel").forEachIndexed { index,label ->
                                        KadanChoice(label,widgetPixelStyle==(index==1),Modifier.weight(1f)) {
                                            widgetPixelStyle=index==1
                                            context.getSharedPreferences("kadan_widget_settings",android.content.Context.MODE_PRIVATE)
                                                .edit().putString("style",label.lowercase()).apply()
                                            KadanWidgetProvider.requestUpdate(context)
                                        }
                                    }
                                }
                                com.azerostudio.kadan.widget.WidgetGallery(widgetPixelStyle)
                                com.azerostudio.kadan.widget.WidgetOverrides()
                            }
                            "Personalisasi" -> {
                                SettingsToggleRow(icon = KadanIcons.Eye.solid, title = "Kurangi animasi",
                                    subtitle = "Persingkat transisi dan efek gerak", checked = reduceMotion,
                                    onCheckedChange = onReduceMotionChange)
                                SettingsNavRow(KadanIcons.Flame.solid, "Streaks", streakSubtitle(tasks), onClick = onOpenStreaks)
                                SettingsNavRow(KadanIcons.Bell.solid, "Pusat uji fitur", "Coba fitur tanpa mengubah data", onClick = onOpenFeatureDemo)
                            }
                            "Suara & Notifikasi" -> SoundSettings(tasks)
                            "Privasi & Keamanan" -> {
                                Text("Akun opsional memakai email dan kode verifikasi. Supabase menyimpan profil privat, peran, lencana dan preferensi sampai akun dihapus. Sesi dilindungi Android Keystore. Penghapusan akun menghapus data cloud akun itu. Tugas dan Knote lokal, tautan berbagi dan statistik tetap terpisah.", Modifier.padding(16.dp))
                                if(com.azerostudio.kadan.ecosystem.Features.sync) Text("Sinkronisasi dan cadangan bersifat pilihan. Supabase menyimpan tugas, kategori, Knote dan foto, hari aktif, tema, serta informasi perangkat terhubung. Tiga cadangan terakhir disimpan selama uji coba. Menonaktifkan sinkronisasi tidak menghapus data cloud. Data ini tidak dienkripsi secara end-to-end.", Modifier.padding(16.dp))
                                Text("Statistik bersifat sukarela. Telemetri tidak memuat judul, isi catatan atau tugas. Siapa pun dengan tautan aktif dapat membaca Knote yang dibagikan.", Modifier.padding(16.dp))
                                SettingsNavRow(KadanIcons.Chart.solid, "Statistik komunitas", "Atur persetujuan atau hapus riwayat", onClick = onOpenCommunity)
                            }
                            "Data & Penyimpanan" -> {
                                SettingsNavRow(KadanIcons.Note.solid, "Knote", "Catatan dan lampiran", onClick = onOpenNotes)
                                SettingsNavRow(KadanIcons.Database.solid, "Struktur data", "Isi database lokal", onClick = onOpenDataStructure)
                                SettingsNavRow(R.drawable.ic_kadan_smartphone, "Info device", "Spesifikasi perangkat", onClick = onOpenDeviceInfo)
                            }
                            "Tentang Kadan" -> {
                                SettingsNavRow(KadanIcons.Download.solid, "Pembaruan aplikasi", "Channel dan instalasi APK", onClick = onOpenUpdates)
                                SettingsNavRow(KadanIcons.Info.solid, "Profil Kadan", "Filosofi dan riwayat", onClick = onOpenAbout)
                                SettingsNavRow(KadanIcons.Layers.solid, "Lisensi", "MIT dan pihak ketiga", onClick = onOpenLicense)
                            }
                        }
                    }
                }
            }
        }
    }
}
    }
}

private fun streakSubtitle(tasks: List<com.azerostudio.kadan.data.Task>): String =
    "${tasks.count { it.isDone }} tugas selesai tercatat di perangkat ini"

/** Header identitas: logo resmi Ember + versi, ketuk untuk detail. */
@Composable
private fun SettingsIdentityHeader(onOpenAbout: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onOpenAbout,
        interactionSource = interaction,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().pressScale(interaction, false, 0.99f)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            DownsampledImage(
                resId = R.drawable.kadan_logo_app,
                contentDescription = null,
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                targetPx = 180
            )
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(
                    "Kadan",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Pengingat tugas & Knote",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "v${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Icon(
                painterResource(KadanIcons.ChevronRight.solid),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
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
    ) { Column(Modifier.fillMaxWidth()) { content() } }
}

private enum class UpdateUiPhase { IDLE, CHECKING, DOWNLOADING, VERIFYING, READY, FAILED }

/**
 * Kartu update (v1.5.9): prosesnya selalu kelihatan — memeriksa,
 * mengunduh (bar + persen + MB + kecepatan + sisa waktu), memverifikasi,
 * siap install, atau gagal dengan tombol coba lagi. Tombol tidak pernah
 * abu-abu diam tanpa penjelasan; saat download tombolnya jadi Batalkan.
 */
@Composable
internal fun UpdateSection(channel: ReleaseChannel = ReleaseChannel.STABLE) {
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
                when (val r = UpdateChecker.check(context, channel)) {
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

    LaunchedEffect(channel) { startCheck() }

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
    available?.notes?.takeIf { it.isNotBlank() }?.let { notes ->
        Text(
            notes.take(8_000),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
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
                onClick = {
                    val apk = readyApk
                    val info = available
                    if (apk == null || !apk.isFile || info == null) startCheck()
                    else if (job?.isActive != true) job = scope.launch {
                        try { UpdateChecker.install(context, apk, info) }
                        catch (e: CancellationException) { throw e }
                        catch (_: Exception) {
                            phase = UpdateUiPhase.FAILED
                            status = "Tidak bisa membuka APK. Unduh ulang atau buka rilis resmi."
                        }
                    }
                },
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text("Buka installer alternatif")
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
    if (phase == UpdateUiPhase.FAILED || phase == UpdateUiPhase.READY) {
        TextButton(onClick = {
            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("https://github.com/azerodesign/kadan/releases"))) }
                .onFailure { status = "Browser tidak tersedia." }
        }) { Text("Buka rilis resmi di browser") }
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
