package com.azerostudio.kadan.focus

import android.app.AppOpsManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.azerostudio.kadan.R

/**
 * Penjaga cadangan sesi fokus.
 *
 * Service aksesibilitas adalah jalur utama, tapi ia bisa mati di
 * tengah sesi (dimatikan user, dibunuh OEM, binding basi setelah
 * update). Dulu itu berarti blokir hilang diam-diam. Service ini
 * berjalan selama sesi aktif, memantau aplikasi foreground lewat
 * UsageStats (kalau izin "Akses penggunaan" diberikan) dan
 * menampilkan layar kunci yang sama lewat overlay biasa
 * (TYPE_APPLICATION_OVERLAY) kalau aplikasi terblokir ke depan dan
 * layar kunci aksesibilitas belum tampil. Jadi ia juga menambal
 * event aksesibilitas yang terlewat saat ganti aplikasi cepat.
 *
 * Batas jujur: tanpa izin Akses penggunaan + Tampil di atas aplikasi
 * lain, penjaga ini hanya bisa memperingatkan lewat notifikasi.
 * Force-stop/uninstall tetap tidak bisa dicegah aplikasi pihak
 * ketiga mana pun.
 */
class FocusGuardService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val overlay by lazy {
        FocusOverlay(this, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    }
    private var detailView: android.widget.TextView? = null
    private var showingFor: String? = null
    private var lastForeground: String? = null
    private var leaveGraceUntil: Long = 0L
    private var warnedPackage: String? = null
    private var warnedAt: Long = 0L
    private var lastNotificationSecond: Int = -1
    private var lastForegroundAt: Long = 0L
    private var leftAt: Long = 0L
    // Cache label + detik terakhir yang digambar: tick 700 ms dulu
    // memanggil getApplicationLabel (IPC PackageManager) dan
    // menulis teks yang sama tiap tick di main thread.
    private var showingLabel: String? = null
    private var lastDrawnSecond: Int = -1
    private var usageAccessCache: Boolean? = null
    private var usageAccessCacheAt: Long = 0L
    private val launcherPackages: Set<String> by lazy {
        runCatching {
            packageManager.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                android.content.pm.PackageManager.MATCH_DEFAULT_ONLY
            ).map { it.activityInfo.packageName }.toSet()
        }.getOrDefault(emptySet())
    }

    private val tick = object : Runnable {
        override fun run() {
            runCatching { checkOnce() }
                .onFailure { Log.e(TAG, "Penjaga fokus error", it) }
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Sesi fokus Kadan", NotificationManager.IMPORTANCE_LOW)
        )
        val sessions = FocusSessions.get(this)
        val live = sessions.session.value
        if (live == null || live.isPaused || live.secondsRemaining() == 0) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        startForeground(FOREGROUND_ID, buildNotification(live.secondsRemaining()))
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    private fun checkOnce() {
        val sessions = FocusSessions.get(this)
        val live = sessions.session.value
        if (live == null || live.isPaused) {
            dismissOverlay()
            stopSelf()
            return
        }
        val seconds = live.secondsRemaining()
        if (seconds == 0) {
            dismissOverlay()
            sessions.onEndAlarm(live.endsAtMillis)
            stopSelf()
            return
        }
        // Notifikasi persisten: countdown + status jujur penjaga.
        if (seconds != lastNotificationSecond && seconds % 5 == 0) {
            lastNotificationSecond = seconds
            getSystemService(NotificationManager::class.java)
                .notify(FOREGROUND_ID, buildNotification(seconds))
        }

        val interactive = runCatching {
            getSystemService(PowerManager::class.java).isInteractive
        }.getOrDefault(true)
        if (!interactive) {
            dismissOverlay()
            return
        }
        if (System.currentTimeMillis() < leaveGraceUntil) return
        if (!hasUsageAccessCached()) {
            // Tanpa izin ini penjaga buta; notifikasi sudah bilang begitu.
            return
        }
        val foreground = foregroundPackage() ?: return
        val blockedNow = effectiveBlockedPackages(this, sessions)
        if (foreground !in blockedNow) {
            // Launcher/transient/Kadan sendiri BUKAN alasan menurunkan
            // layar kunci: service aksesibilitas memang melempar user
            // ke HOME setelah layar kunci naik, jadi foreground
            // launcher adalah keadaan normal saat terkunci. Dulu
            // penjaga menurunkan layar kuncinya sendiri di sini
            // (<=700 ms setelah HOME) — UI cuma berkedip lalu hilang,
            // persis laporan glitch di HyperOS. Hanya app biasa yang
            // diizinkan yang menurunkan layar kunci penjaga.
            if (foreground != packageName &&
                foreground !in launcherPackages &&
                foreground !in TRANSIENT_PACKAGES
            ) {
                dismissOverlay()
            }
            return
        }
        if (showingFor == foreground && overlay.isWindowStale()) {
            // Sistem mencabut jendela penjaga; bersihkan penanda
            // supaya layar kunci dibangun ulang di bawah, bukan
            // dipercaya tampil selamanya.
            dismissOverlay()
        }
        if (showingFor == foreground && overlay.hasWindow()) {
            if (seconds != lastDrawnSecond) {
                lastDrawnSecond = seconds
                val label = showingLabel ?: appLabelOf(this, foreground)
                    .also { showingLabel = it }
                detailView?.text = "$label terkunci · sisa ${countdownLabel(seconds)}"
                overlay.updateCountdown(seconds, live.totalSeconds)
            }
            return
        }
        // Layar kunci aksesibilitas sudah tampil untuk paket ini.
        if (FocusOverlay.showingPackage == foreground) return
        // User baru saja keluar lewat tombol layar kunci dan
        // UsageStats masih melaporkan app terkunci yang lama
        // (timestamp resume sebelum keluar): jangan naikkan lagi.
        // Pembukaan baru punya timestamp resume setelah leftAt.
        if (lastForegroundAt in 1..leftAt) return
        if (!Settings.canDrawOverlays(this)) {
            warnBlockedAppOpened(foreground)
            return
        }
        sessions.recordBlockedAttemptIfFresh(foreground)
        dismissOverlay()
        val label = appLabelOf(this, foreground)
        showingLabel = label
        lastDrawnSecond = seconds
        detailView = overlay.show(
            heading = "Waktunya belum selesai",
            detail = "$label terkunci · sisa ${countdownLabel(seconds)}",
            fullScreen = true,
            blockedAppPackage = foreground,
            remainingSeconds = seconds,
            totalSeconds = live.totalSeconds,
            blockedAttempts = sessions.blockedAttempts,
            actions = focusBlockActions(this) {
                leaveGraceUntil = System.currentTimeMillis() + 4_000L
                leftAt = System.currentTimeMillis()
                dismissOverlay()
            }
        )
        showingFor = if (detailView != null) foreground else null
    }

    /**
     * Aplikasi foreground terakhir menurut UsageStats. Event
     * ACTIVITY_RESUMED (nilai 1, sama dengan MOVE_TO_FOREGROUND lama)
     * paling akhir menang; hasil disimpan supaya jendela query yang
     * bergeser tidak menghilangkan keadaan terakhir.
     */
    private fun foregroundPackage(): String? {
        val stats = getSystemService(UsageStatsManager::class.java) ?: return lastForeground
        val now = System.currentTimeMillis()
        val events = runCatching { stats.queryEvents(now - QUERY_WINDOW_MS, now) }.getOrNull()
            ?: return lastForeground
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                lastForeground = event.packageName
                lastForegroundAt = event.timeStamp
            }
        }
        return lastForeground
    }

    private fun warnBlockedAppOpened(pkg: String) {
        val now = System.currentTimeMillis()
        if (warnedPackage == pkg && now - warnedAt < 30_000L) return
        warnedPackage = pkg
        warnedAt = now
        val label = appLabelOf(this, pkg)
        val notice = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_kadan)
            .setContentTitle("$label dibuka saat sesi fokus")
            .setContentText(
                "Kadan belum bisa menutupnya: aktifkan \"Tampil di atas aplikasi lain\" " +
                    "dan Aksesibilitas Kadan supaya blokir bekerja."
            )
            .setStyle(NotificationCompat.BigTextStyle())
            .setContentIntent(openSessionIntent())
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(WARNING_ID, notice)
    }

    private fun buildNotification(seconds: Int): android.app.Notification {
        val accessibilityRunning = isFocusAccessibilityEnabled(this)
        val usage = hasUsageAccess(this)
        val status = when {
            accessibilityRunning && usage -> "Blokir aktif (aksesibilitas + penjaga cadangan)"
            accessibilityRunning -> "Blokir aktif — aktifkan Akses penggunaan untuk penjaga cadangan"
            usage -> "Aksesibilitas mati — penjaga cadangan yang menjaga sesi ini"
            else -> "Aksesibilitas mati & Akses penggunaan belum aktif — blokir tidak bekerja"
        }
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_kadan)
            .setContentTitle("Sesi fokus berjalan — ${countdownLabel(seconds)} lagi")
            .setContentText(status)
            .setStyle(NotificationCompat.BigTextStyle().bigText(status))
            .setContentIntent(openSessionIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun openSessionIntent(): PendingIntent =
        PendingIntent.getActivity(
            this, 0, focusActivityIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun dismissOverlay() {
        if (showingFor == null && !overlay.isAttached()) return
        runCatching { overlay.hide() }
            .onFailure { Log.e(TAG, "Error menyembunyikan overlay penjaga", it) }
        detailView = null
        showingFor = null
        showingLabel = null
        lastDrawnSecond = -1
    }

    /** AppOps check itu IPC; hasilnya tidak berubah per 700 ms. */
    private fun hasUsageAccessCached(): Boolean {
        val now = System.currentTimeMillis()
        usageAccessCache?.let { if (now - usageAccessCacheAt < 5_000L) return it }
        val result = hasUsageAccess(this)
        usageAccessCache = result
        usageAccessCacheAt = now
        return result
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        dismissOverlay()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "KadanFocus"
        private const val CHANNEL = "kadan_focus_guard"
        private const val FOREGROUND_ID = 921_106
        private const val WARNING_ID = 921_107
        private const val TICK_MS = 700L
        // v2.0.2: dulu 15 detik — queryEvents tiap 700 ms menarik
        // semua event 15 detik terakhir lewat binder di main thread.
        // Foreground terakhir sudah disimpan di lastForeground, jadi
        // jendela 4 detik (tick 700 ms + margin) cukup.
        private const val QUERY_WINDOW_MS = 4_000L
        private val TRANSIENT_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller"
        )

        internal fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(
                    context, Intent(context, FocusGuardService::class.java)
                )
            } catch (_: IllegalStateException) {
                // Background-start ditolak sistem; sesi tetap dijaga
                // aksesibilitas, dan guard dicoba lagi saat resume/boot.
            } catch (_: SecurityException) {
                // Sama seperti di atas — jangan crash gara-gara penjaga.
            }
        }

        internal fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, FocusGuardService::class.java)) }
        }
    }
}

/** Aksi standar layar kunci penjaga cadangan. */
internal fun focusBlockActions(
    context: Context,
    onLeave: () -> Unit
): List<Pair<String, () -> Unit>> = listOf(
    "Kembali ke sesi" to {
        onLeave()
        context.startActivity(focusActivityIntent(context))
    },
    "Ke layar utama" to {
        onLeave()
        context.startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
)

/** Izin khusus "Akses penggunaan" (Usage Access) untuk penjaga cadangan. */
internal fun hasUsageAccess(context: Context): Boolean {
    val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
    val mode = runCatching {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
    }.getOrDefault(AppOpsManager.MODE_IGNORED)
    return mode == AppOpsManager.MODE_ALLOWED
}
