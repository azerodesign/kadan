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

internal fun isFocusAccessibilityEnabled(context: Context): Boolean =
    context.getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo.serviceInfo.name == FocusBlockService::class.java.name }

class FocusBlockService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val sessions by lazy { FocusSessions.get(this) }
    private val overlay by lazy { FocusOverlay(this, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) }
    private var foregroundPackage: String? = null
    private var remainingView: TextView? = null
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
                    val remaining = session.secondsRemaining()
                    if (remaining == 0) {
                        sessions.completeQuietMode(session)
                        foregroundPackage = null
                        dismissOverlay()
                        break
                    }
                    remainingView?.text = "${countdownLabel(remaining)} lagi"
                    delay((session.endsAtMillis - System.currentTimeMillis()).coerceIn(1L, 250L))
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return
        if ((sessions.session.value?.secondsRemaining() ?: 0) == 0) return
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
        if (seconds == 0 || packageName == null ||
            packageName in excludedPackages || packageName !in sessions.blocked.value
        ) {
            dismissOverlay()
            return
        }
        if (remainingView != null) return
        remainingView = overlay.show(
            heading = "Sesi fokus masih berjalan",
            detail = "${countdownLabel(seconds)} lagi",
            fullScreen = true,
            actions = listOf("Kembali ke sesi" to {
                startActivity(focusActivityIntent(this))
                dismissOverlay()
            })
        )
    }

    private fun dismissOverlay() {
        overlay.hide()
        remainingView = null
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
