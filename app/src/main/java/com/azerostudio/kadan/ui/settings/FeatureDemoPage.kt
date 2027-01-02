package com.azerostudio.kadan.ui.settings

import com.azerostudio.kadan.ui.theme.LocalAppearance

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import com.azerostudio.kadan.ui.EmberFlame
import com.azerostudio.kadan.ui.KadanSplash
import com.azerostudio.kadan.ui.KadanSplashVisual
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.safeDrawingPadding
import com.azerostudio.kadan.ui.theme.StreakFlameTier
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.azerostudio.kadan.R
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.focus.isFocusAccessibilityEnabled
import com.azerostudio.kadan.notifications.AlarmActivity
import com.azerostudio.kadan.ui.guide
import com.azerostudio.kadan.ui.Tour
import com.azerostudio.kadan.notifications.DynamicIslandService
import com.azerostudio.kadan.notifications.PillSample
import com.azerostudio.kadan.notifications.NotificationHelper
import com.azerostudio.kadan.notifications.ReminderScheduler
import com.azerostudio.kadan.ui.KadanLottie
import com.azerostudio.kadan.ui.theme.KadanIcons
import com.azerostudio.kadan.widget.FocusTimerWidgetProvider
import com.azerostudio.kadan.widget.KadanWidgetProvider
import com.azerostudio.kadan.widget.ProgressWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DEMO_ALARM_REQUEST = 981_104
private const val DEMO_NOTIFICATION_ID = -1
private const val DEMO_FOCUS_SECONDS = 10 * 60

/** Safe, opt-in smoke tests that call the shipping Android components. */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
internal fun FeatureDemoPage(onBack: () -> Unit, reduceMotion: Boolean) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionRefresh by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permissionRefresh++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val sessions = remember(context) { FocusSessions.get(context) }
    val activeSession by sessions.session.collectAsState()
    val blockedPackages by sessions.blocked.collectAsState()
    val notificationAllowed = remember(permissionRefresh) { notificationAccess(context) }
    val exactAlarmAllowed = remember(permissionRefresh) { ReminderScheduler.canScheduleExactAlarms(context) }
    val fullscreenAllowed = remember(permissionRefresh) { NotificationHelper.canUseFullScreenIntent(context) }
    val overlayAllowed = remember(permissionRefresh) { Settings.canDrawOverlays(context) }
    val accessibilityAllowed = remember(permissionRefresh) { isFocusAccessibilityEnabled(context) }

    var alarmResult by remember { mutableStateOf("Belum diuji") }
    var notificationResult by remember { mutableStateOf("Belum diuji") }
    var sample by remember { mutableStateOf(PillSample.REMINDER) }
    var islandResult by remember { mutableStateOf("Belum diuji") }
    var fullscreenResult by remember { mutableStateOf("Belum diuji") }
    var focusResult by remember { mutableStateOf("Belum diuji") }
    var blockerResult by remember { mutableStateOf("Belum diuji") }
    var soundResult by remember { mutableStateOf("Belum diuji") }
    var vibrationResult by remember { mutableStateOf("Belum diuji") }
    var previewSplash by remember { mutableStateOf(false) }
    var splashResult by remember { mutableStateOf("Belum diuji") }
    var sound by remember { mutableStateOf<Ringtone?>(null) }
    var vibration by remember { mutableStateOf<Vibrator?>(null) }
    var demoFocusEndAt by remember { mutableStateOf<Long?>(null) }
    var previewViews by remember { mutableStateOf<android.widget.RemoteViews?>(null) }
    var previewVersion by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    fun stopDemoFocus() {
        val expectedEnd = demoFocusEndAt ?: return
        val current = sessions.session.value
        if (current != null && current.isDemo && current.taskId == null && current.totalSeconds == DEMO_FOCUS_SECONDS &&
            (current.endsAtMillis == expectedEnd || current.isPaused)
        ) {
            sessions.clear(current)
        }
        demoFocusEndAt = null
    }

    LaunchedEffect(demoFocusEndAt) {
        val end = demoFocusEndAt ?: return@LaunchedEffect
        delay((end - System.currentTimeMillis()).coerceAtLeast(0L))
        stopDemoFocus()
        focusResult = "Sesi demo selesai."
        blockerResult = "Sesi demo selesai."
    }

    DisposableEffect(context) {
        onDispose {
            sound?.stop()
            vibration?.cancel()
            cancelDemoAlarm(context)
            NotificationManagerCompat.from(context).cancel(DEMO_NOTIFICATION_ID)
            DynamicIslandService.stopDemo(context)
            stopDemoFocus()
        }
    }

    LaunchedEffect(previewVersion) {
        previewViews = runCatching {
            ProgressWidgetProvider().previewViews(context)
        }.getOrNull()
    }

    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        .safeDrawingPadding().verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Column(Modifier.padding(start = 12.dp)) {
                Text("Pusat uji fitur", style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                Text("Demo lokal · tidak menyimpan task", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(
            Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DemoCard(
                title = "Alarm",
                description = "Alarm berbunyi dalam lima detik.",
                permission = if (exactAlarmAllowed) "Alarm tepat: diizinkan" else "Alarm tepat: belum diizinkan · waktu bisa bergeser",
                result = alarmResult,
                troubleshooting = if (exactAlarmAllowed) "Jika tidak muncul, cek pembatasan aktivitas latar belakang HyperOS." else "Aktifkan Alarm & pengingat di Pengaturan Android untuk waktu yang tepat.",
                action = "Uji alarm",
                onAction = {
                    alarmResult = scheduleDemoAlarm(context, exactAlarmAllowed)
                },
                stopAction = "Hentikan alarm demo",
                onStop = {
                    cancelDemoAlarm(context)
                    NotificationManagerCompat.from(context).cancel(DEMO_NOTIFICATION_ID)
                    alarmResult = "Alarm demo dibatalkan. Jika layar alarm sedang terbuka, tekan Selesai di layar itu."
                }
            )
            DemoCard(
                title = "Notification",
                description = "Kirim satu pengingat sementara.",
                permission = if (notificationAllowed) "Notifikasi: diizinkan" else "Notifikasi: diblokir",
                result = notificationResult,
                troubleshooting = "Aktifkan notifikasi Kadan dan kanal Pengingat Kadan. Demo tidak membuka tugas.",
                action = "Kirim notifikasi",
                onAction = {
                    if (!notificationAccess(context)) {
                        notificationResult = "Gagal: izin notifikasi tidak aktif. Buka pengaturan notifikasi Kadan."
                    } else {
                        NotificationHelper.showDueReminder(context, DEMO_NOTIFICATION_ID.toLong(), "Demo pengingat Kadan", "Pusat uji")
                        notificationResult = "Permintaan terkirim; periksa panel notifikasi."
                    }
                },
                stopAction = "Hapus pengingat sementara",
                onStop = {
                    NotificationManagerCompat.from(context).cancel(DEMO_NOTIFICATION_ID)
                    notificationResult = "Notifikasi demo dihapus."
                },
                settingsAction = if (notificationAllowed) null else "Pengaturan notifikasi",
                onSettings = { openNotificationSettings(context) }
            )
            DemoCard(
                title = "Dynamic Island",
                description = "Lihat pengingat mengambang di atas aplikasi.",
                permission = if (overlayAllowed) "Tampil di atas aplikasi lain: diizinkan" else "Tampil di atas aplikasi lain: belum diizinkan",
                result = islandResult,
                troubleshooting = "Jika overlay tidak terlihat, izinkan tampil di atas aplikasi lain dan cek pembatasan background HyperOS.",
                action = "Tampilkan pill demo",
                onAction = {
                    islandResult = if (DynamicIslandService.showDemo(context,sample)) "Pill diminta; tutup lewat × atau tombol stop di halaman ini." else "Gagal: overlay belum diizinkan atau pill reminder lain sedang aktif."
                },
                stopAction = "Tutup pill demo",
                onStop = {
                    DynamicIslandService.stopDemo(context)
                    islandResult = "Permintaan tutup dikirim."
                },
                settingsAction = if (overlayAllowed) null else "Izin overlay",
                onSettings = { openOverlaySettings(context) }
            )
            Text("Pilih tampilan pill, lalu tekan Tampilkan pill demo. Tutup demo sebelumnya untuk mengganti.")
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                PillSample.entries.forEach { variant ->
                    FilterChip(sample==variant,{sample=variant},{Text(variant.label)})
                }
            }
            DemoCard(
                title = "Fullscreen Reminder",
                description = "Coba pengingat layar penuh atau notifikasi jika layar penuh dibatasi.",
                permission = "Notifikasi ${if (notificationAllowed) "aktif" else "mati"} · layar penuh ${if (fullscreenAllowed) "diizinkan" else "diblokir"}",
                result = fullscreenResult,
                troubleshooting = if (fullscreenAllowed) "Jika hanya notifikasi yang muncul, cek izin notifikasi dan kebijakan layar penuh perangkat." else "Aktifkan notifikasi. Android dapat membatasi layar penuh; tap notifikasi untuk membuka alarm.",
                action = "Uji layar pengingat",
                onAction = {
                    if (!notificationAccess(context)) {
                        fullscreenResult = "Gagal: notifikasi Kadan diblokir."
                    } else {
                        NotificationHelper.showAlarmReminder(context, DEMO_NOTIFICATION_ID.toLong(), "Demo layar pengingat", "Pusat uji")
                        fullscreenResult = "Permintaan alarm dikirim. Tekan Selesai pada layar alarm; notifikasi demo dapat dihapus di sini."
                    }
                },
                stopAction = "Hapus notifikasi demo",
                onStop = {
                    NotificationManagerCompat.from(context).cancel(DEMO_NOTIFICATION_ID)
                    fullscreenResult = "Notifikasi demo dihapus. Tutup layar alarm dengan Selesai jika masih terbuka."
                },
                settingsAction = if (notificationAllowed && fullscreenAllowed) null else "Pengaturan notifikasi",
                onSettings = { openNotificationSettings(context) }
            )
            DemoCard(
                title = "Focus Session",
                description = "Coba fokus selama sepuluh menit tanpa tugas.",
                permission = activeSession?.let { "Sesi aktif/dijeda: ${it.totalSeconds / 60} menit" }
                    ?: "Sesi fokus: siap",
                result = focusResult,
                troubleshooting = "Selesaikan sesi pribadi terlebih dahulu. Demo tidak mengubah mode senyap.",
                action = if (demoFocusEndAt == null) "Mulai sesi demo" else "Sesi demo aktif",
                actionEnabled = demoFocusEndAt == null,
                onAction = {
                    if (activeSession != null) {
                        focusResult = "Tidak dijalankan: sesi fokus lain sedang aktif."
                    } else {
                        demoFocusEndAt = sessions.startDemo(DEMO_FOCUS_SECONDS)?.endsAtMillis
                        focusResult = if (demoFocusEndAt != null) "Sesi demo berjalan tanpa mengubah statistik." else "Gagal memulai sesi."
                    }
                },
                stopAction = if (demoFocusEndAt == null) null else "Hentikan sesi demo",
                onStop = {
                    stopDemoFocus()
                    focusResult = "Sesi demo dihentikan."
                }
            )
            DemoCard(
                title = "App Blocking",
                description = "Uji pemblokiran aplikasi pilihanmu selama fokus.",
                permission = if (accessibilityAllowed) "Aksesibilitas Fokus aktif · ${blockedPackages.size} aplikasi dipilih" else "Aksesibilitas Fokus belum aktif",
                result = blockerResult,
                troubleshooting = "Perangkat harus mengizinkan Accessibility Kadan. Pada HyperOS, aktifkan juga izin aksesibilitas di pengaturan keamanan.",
                action = "Uji app blocking",
                actionEnabled = demoFocusEndAt == null,
                onAction = {
                    if (!accessibilityAllowed) {
                        blockerResult = "Tidak dijalankan: aksesibilitas belum aktif."
                    } else if (blockedPackages.isEmpty()) {
                        blockerResult = "Tidak ada aplikasi pada daftar blokir; tambahkan melalui Pengaturan Fokus lalu coba lagi."
                    } else if (activeSession != null) {
                        blockerResult = "Tidak dijalankan: sesi fokus lain sedang aktif."
                    } else {
                        demoFocusEndAt = sessions.startDemo(DEMO_FOCUS_SECONDS)?.endsAtMillis
                        blockerResult = if (demoFocusEndAt != null) "Service Fokus aktif dan memakai daftar blokir yang sudah ada. Hentikan demo untuk memulihkan akses." else "Service Fokus gagal dimulai."
                    }
                },
                stopAction = if (demoFocusEndAt == null) null else "Hentikan sesi blocking demo",
                onStop = {
                    stopDemoFocus()
                    blockerResult = "Sesi blocking demo dihentikan."
                },
                settingsAction = if (accessibilityAllowed) null else "Pengaturan aksesibilitas",
                onSettings = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            )
            DemoCard(
                title = "Sound",
                description = "Dengarkan nada notifikasi perangkat.",
                permission = "Audio perangkat · tidak perlu izin aplikasi",
                result = soundResult,
                troubleshooting = "Cek volume notifikasi, mode senyap, dan Do Not Disturb.",
                action = if (sound == null) "Uji suara" else "Suara sedang diputar",
                onAction = {
                    val tone = RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                    if (tone == null) soundResult = "Gagal: ringtone notifikasi perangkat tidak tersedia."
                    else {
                        sound = tone
                        tone.play()
                        soundResult = "Ringtone sistem diputar; berhenti otomatis setelah tiga detik."
                        scope.launch {
                            delay(3_000)
                            tone.stop()
                            if (sound === tone) sound = null
                        }
                    }
                },
                stopAction = if (sound == null) null else "Stop suara",
                onStop = { sound?.stop(); sound = null; soundResult = "Suara dihentikan." }
            )
            DemoCard(
                title = "Vibration",
                description = "Rasakan getaran singkat.",
                permission = "Vibrator perangkat · tidak perlu izin aplikasi",
                result = vibrationResult,
                troubleshooting = "Periksa setelan getar perangkat dan mode senyap. Emulator bisa tidak memiliki vibrator.",
                action = if (vibration == null) "Uji getar" else "Getar sedang berjalan",
                onAction = {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }
                    vibration = device
                    if (!device.hasVibrator()) vibrationResult = "Gagal: perangkat tidak menyediakan vibrator."
                    else {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            device.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 220, 120, 220), -1))
                        } else {
                            @Suppress("DEPRECATION")
                            device.vibrate(longArrayOf(0, 220, 120, 220), -1)
                        }
                        vibrationResult = "Pola getar diminta; berhenti otomatis setelah satu detik."
                        scope.launch { delay(1_000); device.cancel(); if (vibration === device) vibration = null }
                    }
                },
                stopAction = if (vibration == null) null else "Stop getar",
                onStop = { vibration?.cancel(); vibration = null; vibrationResult = "Getar dihentikan." }
            )
            StreakDemoCard(reduceMotion)
            DemoCard(
                title = "Splash Screen",
                description = "Simulasi menggunakan transisi asli. Untuk uji awal dari proses baru, tutup Kadan dari info aplikasi lalu buka dari ikon.",
                permission = "Tanpa izin tambahan",
                result = splashResult,
                troubleshooting = "Simpan pekerjaan dan akhiri sesi fokus dahulu. Setelah paksa berhenti, segera buka kembali agar pengingat aktif.",
                action = "Pratinjau transisi",
                onAction = { previewSplash = true },
                settingsAction = "Uji mulai ulang lewat info aplikasi",
                onSettings = {
                    splashResult = "Mulai ulang harus dilakukan dari Android."
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + context.packageName)))
                },
                extra = {
                    KadanSplashVisual(
                        enter = 1f,
                        showBottomBrand = false,
                        modifier = Modifier.fillMaxWidth()
                            .background(LocalAppearance.current.Background)
                            .padding(vertical = 16.dp)
                    )
                }
            )
            DemoCard(
                title = "Widget preview",
                description = "Lihat tampilan widget dengan progresmu saat ini.",
                permission = "Preview lokal · data perangkat ini",
                result = if (previewViews == null) "Preview belum siap" else "Preview menggunakan data lokal saat ini",
                troubleshooting = "Jika kosong/gagal, buka Kadan sekali, lalu segarkan pratinjau. Untuk menaruhnya, tambahkan widget Kadan dari launcher.",
                action = "Segarkan preview",
                onAction = { previewVersion++ },
                extra = {
                    val current = previewViews
                    if (current != null) {
                        AndroidView(
                            modifier = Modifier.fillMaxWidth().height(250.dp).padding(top = 8.dp),
                            factory = { FrameLayout(it) },
                            update = { host ->
                                host.removeAllViews()
                                runCatching {
                                    val child = current.apply(context, host)
                                    host.addView(child, FrameLayout.LayoutParams(
                                        FrameLayout.LayoutParams.MATCH_PARENT,
                                        FrameLayout.LayoutParams.MATCH_PARENT
                                    ))
                                }
                            }
                        )
                    } else {
                        Text("Pratinjau belum siap.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { KadanWidgetProvider.requestUpdate(context) }) {
                        Text("Refresh widget launcher")
                    }
                }
            )
            com.azerostudio.kadan.experience.CompanionPreview(reduceMotion)
            if(com.azerostudio.kadan.ecosystem.Features.league)com.azerostudio.kadan.ui.LeaguePreview(reduceMotion)
        }
    }
    if (previewSplash) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { previewSplash = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            KadanSplash(reduceMotion) {
                previewSplash = false
                splashResult = if (reduceMotion) "Transisi dilewati sesuai pengaturan." else "Simulasi selesai."
            }
        }
    }

}

/** Local preview only. No task repository or streak preferences are read or written. */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
internal fun StreakDemoCard(reduceMotion: Boolean) {
    var streakResult by remember { mutableStateOf("Belum diuji") }
    var playStreak by remember { mutableStateOf(false) }
    var selectedTier by remember { mutableStateOf(StreakFlameTier.SPARK) }
    var inactive by remember { mutableStateOf(false) }
    var loop by remember { mutableStateOf(true) }
    var replay by remember { mutableIntStateOf(0) }

    fun play() {
        playStreak = true
        replay++
        streakResult = when {
            reduceMotion -> "Pratinjau diam · Kurangi Animasi aktif."
            loop -> "Putar berulang · ${selectedTier.label}"
            else -> "Putar sekali · ${selectedTier.label}"
        }
    }

    DemoCard(
        title = "Streak animation",
        description = "Pilih tingkatan untuk melihat api tanpa mengubah streak.",
        permission = "Tersedia offline · tanpa izin tambahan",
        result = streakResult,
        troubleshooting = "Jika api diam, pilih tingkatan aktif dan cek Kurangi Animasi.",
        action = "Putar animasi streak",
        actionEnabled = !inactive && !reduceMotion,
        onAction = { play() },
        stopAction = "Hentikan animasi",
        onStop = { playStreak = false; streakResult = "Pratinjau diam." },
        extra = {
            Box(Modifier.fillMaxWidth().height(152.dp), contentAlignment = Alignment.Center) {
                EmberFlame(selectedTier, inactive, reduceMotion, playStreak, loop, replay)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(inactive, {
                    inactive = true
                    playStreak = false
                    streakResult = "Api tidak aktif."
                }, { Text("Tidak aktif") })
                StreakFlameTier.entries.forEach { tier ->
                    FilterChip(!inactive && tier == selectedTier, {
                        inactive = false
                        selectedTier = tier
                        play()
                    }, { Text("${tier.label} · ${tier.minDays}+") })
                }
            }
            FilterChip(loop, {
                loop = !loop
                if (playStreak) play()
            }, { Text("Ulangi otomatis") }, enabled = !inactive && !reduceMotion)
        }
    )
}

@Composable
private fun DemoCard(
    title: String,
    description: String,
    permission: String,
    result: String,
    troubleshooting: String,
    action: String,
    onAction: () -> Unit,
    actionEnabled: Boolean = true,
    stopAction: String? = null,
    onStop: () -> Unit = {},
    settingsAction: String? = null,
    onSettings: () -> Unit = {},
    extra: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val anchor = when (title) {
                "Dynamic Island" -> Modifier.guide("island", Tour.Island)
                "Widget preview" -> Modifier.guide("widget", Tour.Widget)
                "Alarm" -> Modifier.guide("alarm", Tour.Access)
                else -> Modifier
            }
            Text(title, modifier = anchor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodyMedium)
            Text(permission, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Status: $result", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Jika gagal: $troubleshooting", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            extra?.invoke()
            Button(onClick = onAction, enabled = actionEnabled, modifier = Modifier.fillMaxWidth()) {
                Text(action)
            }
            if (stopAction != null) {
                OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth()) {
                    Text(stopAction)
                }
            }
            if (settingsAction != null) {
                OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                    Text(settingsAction)
                }
            }
        }
    }
}

private fun scheduleDemoAlarm(context: Context, exactAllowed: Boolean): String = try {
    val intent = Intent(context, AlarmActivity::class.java).apply {
        data = Uri.parse("kadan://feature-demo/alarm")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        putExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        putExtra(AlarmActivity.EXTRA_TITLE, "Demo alarm Kadan")
        putExtra(AlarmActivity.EXTRA_CATEGORY, "Pusat uji · bukan task")
    }
    val pending = PendingIntent.getActivity(
        context, DEMO_ALARM_REQUEST, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val alarms = context.getSystemService(AlarmManager::class.java)
    val trigger = System.currentTimeMillis() + 5_000L
    if (exactAllowed) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    "Alarm ${if (exactAllowed) "tepat" else "inexact"} dijadwalkan lima detik ke depan."
} catch (e: SecurityException) {
    "Gagal menjadwalkan alarm: ${e.message ?: "izin sistem ditolak"}"
}

private fun cancelDemoAlarm(context: Context) {
    val intent = Intent(context, AlarmActivity::class.java).apply {
        data = Uri.parse("kadan://feature-demo/alarm")
    }
    val pending = PendingIntent.getActivity(
        context, DEMO_ALARM_REQUEST, intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    context.getSystemService(AlarmManager::class.java).cancel(pending)
    pending.cancel()
}

private fun notificationAccess(context: Context): Boolean =
    (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED) &&
        NotificationManagerCompat.from(context).areNotificationsEnabled()

private fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

private fun openOverlaySettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
