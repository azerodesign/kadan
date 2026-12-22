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

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "Fokus Kadan terhubung")
        // Konfigurasi programatik sebagai sabuk pengaman di samping
        // res/xml/kadan_focus_accessibility.xml: event jendela saja,
        // tanpa membaca isi layar. flagRetrieveInteractiveWindows wajib
        // supaya TYPE_WINDOWS_CHANGED benar-benar dikirim sistem.
        runCatching {
            serviceInfo = (serviceInfo ?: AccessibilityServiceInfo()).apply {
                eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                    AccessibilityEvent.TYPE_WINDOWS_CHANGED
                feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
                flags = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                notificationTimeout = 0L
            }
        }.onFailure { Log.e(TAG, "Gagal memasang serviceInfo", it) }
        excludedPackages = runCatching { protectedPackages(this) }
            .getOrDefault(setOf(packageName, "android", "com.android.settings", "com.android.systemui"))
        observer?.cancel()
        observer = scope.launch {
            sessions.session.combine(sessions.blocked) { session, _ -> session }.collectLatest { session ->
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
                    delay((live.endsAtMillis - System.currentTimeMillis()).coerceIn(1L, 250L))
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
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return
        val live = sessions.session.value
        if (live == null || live.isPaused || live.secondsRemaining() == 0) {
            // Paused = aplikasi dibuka sementara; layar kunci turun.
            if (live?.isPaused == true) dismissOverlay()
            return
        }
        val packageName = event.packageName?.toString() ?: return
        // Showing our accessibility overlay can itself produce a windows-changed
        // event attributed to Kadan. Keep tracking the app that caused the block.
        if (packageName == this.packageName && remainingView != null) return
        foregroundPackage = packageName
        refreshOverlay()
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
            packageName in excludedPackages || packageName !in sessions.blocked.value
        ) {
            dismissOverlay()
            return
        }
        if (remainingView != null) return
        val label = appLabel(packageName)
        overlayAppLabel = label
        remainingView = overlay.show(
            heading = "Waktunya belum selesai",
            detail = lockedDetail(label, seconds),
            fullScreen = true,
            blockedAppPackage = packageName,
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

    private fun lockedDetail(label: String, seconds: Int): String {
        val wait = if (seconds >= 60) {
            val minutes = (seconds + 59) / 60
            "$minutes menit lagi"
        } else {
            "$seconds detik lagi"
        }
        return "$label terkunci $wait"
    }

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
    }
}
