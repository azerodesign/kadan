package com.azerostudio.kadan.focus

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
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

internal fun isFocusAccessibilityEnabled(context: Context): Boolean {
    // HyperOS bisa melaporkan nama service relatif (".focus.FocusBlockService"),
    // jadi jangan bandingkan nama persis — cek paket + akhiran nama, dan
    // fallback ke Settings.Secure daftar service yang diaktifkan user.
    val byManager = context.getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any {
            val info = it.resolveInfo.serviceInfo
            info.packageName == context.packageName &&
                info.name.endsWith("FocusBlockService")
        }
    if (byManager) return true
    val enabled = android.provider.Settings.Secure.getString(
        context.contentResolver,
        android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    return enabled.split(':').any {
        it.contains(context.packageName) && it.contains("FocusBlockService")
    }
}

class FocusBlockService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val sessions by lazy { FocusSessions.get(this) }
    private val overlay by lazy { FocusOverlay(this, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) }
    private var foregroundPackage: String? = null
    private var remainingView: TextView? = null
    private var overlayAppLabel: String? = null
    private val labelCache = mutableMapOf<String, String>()
    private var observer: Job? = null
    private var excludedPackages: Set<String> = emptySet()

    override fun onServiceConnected() {
        excludedPackages = protectedPackages(this)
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
        overlay.hide()
        remainingView = null
        overlayAppLabel = null
    }

    override fun onInterrupt() {
        dismissOverlay()
    }

    override fun onDestroy() {
        dismissOverlay()
        scope.cancel()
        super.onDestroy()
    }
}
