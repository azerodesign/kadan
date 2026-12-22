package com.azerostudio.kadan.focus

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.util.Log
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal fun protectedPackages(context: Context): Set<String> {
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val launchers = context.packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        .map { it.activityInfo.packageName }
    return launchers.toSet() + setOf(context.packageName, "android", "com.android.settings", "com.android.systemui")
}

/**
 * Status jujur layanan Fokus Kadan. Tiga keadaan yang beda jauh:
 * - RUNNING: toggle nyala DAN service benar-benar terikat/berjalan
 *   (ada di daftar AccessibilityManager). Hanya ini yang berarti aktif.
 * - ENABLED_NOT_RUNNING: toggle nyala di Settings.Secure tapi service
 *   tidak berjalan — inilah yang HyperOS tampilkan sebagai
 *   "Layanan ini tidak berfungsi". Biasanya setelah update/reinstall APK
 *   (binding lama basi) atau service crash; obatnya toggle mati-nyala.
 * - OFF: toggle mati.
 * Deteksi lama menggabungkan dua daftar pertama jadi satu boolean,
 * jadi UI bilang "Aktif" padahal sistem bilang tidak berfungsi.
 */
internal enum class FocusAccessibilityStatus { RUNNING, ENABLED_NOT_RUNNING, OFF }

internal fun focusAccessibilityStatus(context: Context): FocusAccessibilityStatus {
    val running = runCatching {
        context.getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any {
                val info = it.resolveInfo.serviceInfo
                info.packageName == context.packageName &&
                    info.name.endsWith("FocusBlockService")
            }
    }.getOrDefault(false)
    if (running) return FocusAccessibilityStatus.RUNNING
    val enabled = runCatching {
        android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
    }.getOrNull() ?: return FocusAccessibilityStatus.OFF
    val listed = enabled.split(':').any { entry ->
        // HyperOS bisa menulis nama relatif (".focus.FocusBlockService"),
        // jadi parse sebagai ComponentName dan bandingkan paket + kelas.
        val component = ComponentName.unflattenFromString(entry.trim())
        if (component != null) {
            component.packageName == context.packageName &&
                component.className.endsWith("FocusBlockService")
        } else {
            entry.contains(context.packageName) && entry.contains("FocusBlockService")
        }
    }
    return if (listed) FocusAccessibilityStatus.ENABLED_NOT_RUNNING
    else FocusAccessibilityStatus.OFF
}

internal fun isFocusAccessibilityEnabled(context: Context): Boolean =
    focusAccessibilityStatus(context) == FocusAccessibilityStatus.RUNNING

/**
 * Paket sistem yang ikut dijeda HANYA selama sesi + mode ketat:
 * Pengaturan, installer paket (dialog uninstall), pengelola izin,
 * dan pusat keamanan OEM. Tanpa ini jalan bypass termudah adalah
 * buka Pengaturan -> force-stop / uninstall / matikan aksesibilitas
 * di tengah sesi. Di luar sesi paket-paket ini tidak disentuh.
 */
internal fun strictPackages(context: Context): Set<String> {
    val known = setOf(
        "com.android.settings",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.miui.securitycenter",
        "com.miui.packageinstaller",
        "com.samsung.android.packageinstaller"
    )
    val installed = known.filter { pkg ->
        runCatching { context.packageManager.getApplicationInfo(pkg, 0) }.isSuccess
    }.toMutableSet()
    runCatching {
        context.packageManager.resolveActivity(
            Intent(android.provider.Settings.ACTION_SETTINGS), 0
        )?.activityInfo?.packageName
    }.getOrNull()?.let { installed += it }
    installed.remove(context.packageName)
    return installed
}

/** Paket yang benar-benar dijeda sekarang: pilihan user + (mode ketat ? sistem : kosong). */
internal fun effectiveBlockedPackages(context: Context, sessions: FocusSessions): Set<String> {
    val chosen = sessions.blocked.value - context.packageName
    return if (sessions.strictMode.value) chosen + strictPackages(context) else chosen
}

internal fun appLabelOf(context: Context, packageName: String): String =
    runCatching {
        context.packageManager.getApplicationLabel(
            context.packageManager.getApplicationInfo(packageName, 0)
        ).toString()
    }.getOrDefault(packageName)

class FocusBlockService : AccessibilityService() {
    // Exception tak tertangkap di coroutine Main = proses crash = service
    // mati dan HyperOS menandai "tidak berfungsi" sampai toggle diulang.
    // Handler ini menelan + mencatatnya supaya service tetap hidup.
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate +
            CoroutineExceptionHandler { _, error ->
                if (error !is CancellationException) {
                    Log.e(TAG, "Observer fokus error, service tetap jalan", error)
                }
            }
    )
    private val sessions by lazy { FocusSessions.get(this) }
    private val overlay by lazy { FocusOverlay(this, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) }
    private var foregroundPackage: String? = null
    private var remainingView: TextView? = null
    private var overlayAppLabel: String? = null
    private val labelCache = mutableMapOf<String, String>()
    private var observer: Job? = null
    private var excludedPackages: Set<String> = emptySet()
    private var launcherPackages: Set<String> = emptySet()
    private var lastContentEventAt = 0L
    private var lastHomeAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "Fokus Kadan terhubung")
        // Konfigurasi programatik sebagai sabuk pengaman di samping
        // res/xml/kadan_focus_accessibility.xml: event jendela saja,
        // tanpa membaca isi layar. flagRetrieveInteractiveWindows wajib
        // supaya TYPE_WINDOWS_CHANGED benar-benar dikirim sistem.
        runCatching {
            serviceInfo = (serviceInfo ?: AccessibilityServiceInfo()).apply {
                // Content-changed ikut didengar (hanya nama paketnya,
                // isi layar tidak dibaca) supaya split-screen/floating
                // window app terkunci tetap ketahuan walau fokus
                // jendelanya di app lain.
                eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                    AccessibilityEvent.TYPE_WINDOWS_CHANGED or
                    AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
                flags = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                notificationTimeout = 0L
            }
        }.onFailure { Log.e(TAG, "Gagal memasang serviceInfo", it) }
        excludedPackages = runCatching { protectedPackages(this) }
            .getOrDefault(setOf(packageName, "android", "com.android.settings", "com.android.systemui"))
        launcherPackages = runCatching {
            packageManager.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                PackageManager.MATCH_DEFAULT_ONLY
            ).map { it.activityInfo.packageName }.toSet()
        }.getOrDefault(emptySet())
        // Sesi yang masih jalan setelah restart HP / service baru
        // terhubung: langsung periksa jendela yang sedang tampil,
        // jangan menunggu event berikutnya.
        scanWindows()
        observer?.cancel()
        observer = scope.launch {
            sessions.session
                .combine(sessions.blocked) { session, _ -> session }
                .combine(sessions.strictMode) { session, _ -> session }
                .collectLatest { session ->
                refreshOverlay()
                if (session == null) return@collectLatest
                while (true) {
                    // Session object identity changes on pause/resume and
                    // collectLatest restarts this loop with the new one;
                    // reading the live value also covers a pause that
                    // lands between ticks.
                    val live = sessions.session.value
                    if (live == null || live.isPaused) {
                        dismissOverlay()
                        delay(500L)
                        continue
                    }
                    val remaining = live.secondsRemaining()
                    if (remaining == 0) {
                        sessions.completeQuietMode(live)
                        foregroundPackage = null
                        dismissOverlay()
                        break
                    }
                    overlayAppLabel?.let { label ->
                        remainingView?.text = lockedDetail(label, remaining)
                    }
                    if (remainingView != null) {
                        overlay.updateCountdown(remaining, live.totalSeconds)
                    }
                    // Polling cadangan ~4x/detik: event bisa hilang
                    // (ganti app cepat, floating window, deep link
                    // notifikasi), daftar jendela interaktif tidak.
                    scanWindows()
                    delay(250L)
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        // Satu event aneh tidak boleh membunuh proses/service.
        runCatching { handleAccessibilityEvent(event) }
            .onFailure { Log.e(TAG, "Error menangani event aksesibilitas", it) }
    }

    private fun handleAccessibilityEvent(event: AccessibilityEvent) {
        val live = sessions.session.value
        if (live == null || live.isPaused || live.secondsRemaining() == 0) {
            if (live?.isPaused == true) dismissOverlay()
            return
        }
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> Unit
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                // Event ini banjir; cukup periksa paketnya berkala.
                val now = System.currentTimeMillis()
                if (now - lastContentEventAt < 200L) return
                lastContentEventAt = now
            }
            else -> return
        }
        val packageName = event.packageName?.toString() ?: return
        onForegroundPackage(packageName)
    }

    /**
     * Satu pintu keputusan enforcement, dipakai event + polling.
     * Aturan ketatnya:
     * - App terkunci terdeteksi (termasuk split/floating/deep link):
     *   layar kunci naik SEKETIKA dan user dilempar ke home, jadi app
     *   terkunci tidak sempat dipakai walau overlay gagal tampil.
     * - Permukaan transien sistem (recents, shade notifikasi, dialog
     *   izin, launcher saat overlay naik) TIDAK menurunkan overlay —
     *   dulu di sinilah bypass-nya: tekan recents/shade, overlay
     *   turun, app terkunci kelihatan lagi.
     * - Overlay hanya turun kalau app biasa yang diizinkan (atau
     *   Settings/Kadan) benar-benar jadi foreground, atau user
     *   menekan tombol di layar kunci.
     */
    private fun onForegroundPackage(packageName: String) {
        val live = sessions.session.value
        if (live == null || live.isPaused || live.secondsRemaining() == 0) return
        if (packageName == this.packageName) return // overlay/activity sendiri
        val blocked = effectiveBlockedPackages(this, sessions)
        when {
            packageName in blocked &&
                (packageName !in excludedPackages || packageName in strictPackages(this)) -> {
                val alreadyUp = remainingView != null && foregroundPackage == packageName
                foregroundPackage = packageName
                if (!alreadyUp) {
                    sessions.recordBlockedAttempt()
                    refreshOverlay()
                    goHome()
                } else {
                    refreshOverlay()
                }
            }
            packageName in TRANSIENT_PACKAGES -> Unit // overlay tetap naik
            packageName in launcherPackages -> {
                // Home ditekan saat overlay naik: overlay tetap
                // menutupi launcher. Tanpa overlay, tidak ada urusan.
                if (remainingView == null) foregroundPackage = packageName
            }
            else -> {
                foregroundPackage = packageName
                dismissOverlay()
            }
        }
    }

    /** Polling cadangan: periksa semua jendela interaktif yang tampil. */
    private fun scanWindows() {
        val live = sessions.session.value
        if (live == null || live.isPaused || live.secondsRemaining() == 0) return
        val blocked = effectiveBlockedPackages(this, sessions)
        if (blocked.isEmpty()) return
        val visible = runCatching {
            windows.orEmpty().mapNotNull { window ->
                runCatching { window.root?.packageName?.toString() }.getOrNull()
            }
        }.getOrDefault(emptyList())
        val hit = visible.firstOrNull {
            it in blocked && (it !in excludedPackages || it in strictPackages(this))
        }
        if (hit != null) onForegroundPackage(hit)
    }

    private fun goHome() {
        val now = System.currentTimeMillis()
        if (now - lastHomeAt < 600L) return
        lastHomeAt = now
        runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }
    }

    private fun refreshOverlay() {
        runCatching { refreshOverlayInternal() }
            .onFailure { Log.e(TAG, "Error memperbarui overlay fokus", it) }
    }

    private fun refreshOverlayInternal() {
        val active = sessions.session.value
        val seconds = active?.secondsRemaining() ?: 0
        val packageName = foregroundPackage
        if (active == null || active.isPaused || seconds == 0 || packageName == null ||
            packageName !in effectiveBlockedPackages(this, sessions)
        ) {
            // Jangan turunkan overlay yang sudah naik hanya karena
            // foreground sesaat pindah ke permukaan sistem/launcher.
            if (remainingView == null) dismissOverlay()
            return
        }
        if (remainingView != null && overlay.isAttached() &&
            FocusOverlay.showingPackage == packageName
        ) return
        // Penjaga cadangan sedang menampilkan layar kunci yang sama.
        if (remainingView == null && FocusOverlay.showingPackage == packageName) return
        val label = appLabel(packageName)
        overlayAppLabel = label
        remainingView = overlay.show(
            heading = "Waktunya belum selesai",
            detail = lockedDetail(label, seconds),
            fullScreen = true,
            blockedAppPackage = packageName,
            remainingSeconds = seconds,
            totalSeconds = active.totalSeconds,
            blockedAttempts = sessions.blockedAttempts,
            actions = listOf(
                "Kembali ke sesi" to {
                    startActivity(focusActivityIntent(this))
                    dismissOverlay()
                },
                // Jalan keluar kecil yang jujur: ke beranda, bukan
                // diam-diam membuka aplikasi yang terkunci. Membuka
                // aplikasi itu lagi tetap memunculkan layar kunci.
                "Ke layar utama" to {
                    foregroundPackage = null
                    dismissOverlay()
                    startActivity(
                        Intent(Intent.ACTION_MAIN)
                            .addCategory(Intent.CATEGORY_HOME)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            )
        )
        if (remainingView == null) overlayAppLabel = null
    }

    private fun appLabel(packageName: String): String =
        labelCache.getOrPut(packageName) {
            runCatching {
                packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(packageName, 0)
                ).toString()
            }.getOrDefault(packageName)
        }

private fun lockedDetail(label: String, seconds: Int): String =
        "$label terkunci · sisa ${countdownLabel(seconds)}"

    private fun dismissOverlay() {
        runCatching { overlay.hide() }
            .onFailure { Log.e(TAG, "Error menyembunyikan overlay fokus", it) }
        remainingView = null
        overlayAppLabel = null
    }

    override fun onInterrupt() {
        dismissOverlay()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        Log.i(TAG, "Fokus Kadan dilepas sistem (onUnbind)")
        // Dimatikan di tengah sesi aktif = sesi batal + tercatat +
        // notifikasi peringatan (lihat FocusSessions).
        runCatching { sessions.markAccessibilityTampered() }
        dismissOverlay()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        dismissOverlay()
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "KadanFocus"

        // Permukaan sistem sesaat: recents/shade (systemui), dialog
        // izin & installer. Kemunculannya tidak boleh menurunkan
        // layar kunci.
        val TRANSIENT_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller"
        )
    }
}
