package com.azerostudio.kadan.focus

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import com.azerostudio.kadan.MainActivity
import com.azerostudio.kadan.notifications.NotificationHelper
import com.azerostudio.kadan.notifications.ReminderScheduler
import com.azerostudio.kadan.widget.KadanWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class FocusSession(
    val taskId: Long?,
    val endsAtMillis: Long,
    // Total planned length, for the progress ring. 0 = unknown (session
    // started by an older build that did not persist it).
    val totalSeconds: Int = 0,
    // Non-null while paused: the frozen remainder. endsAtMillis is stale
    // then and must not be read until resume() recomputes it.
    val pausedRemainingSeconds: Int? = null,
    val isDemo: Boolean = false
) {
    val isPaused: Boolean get() = pausedRemainingSeconds != null

    fun secondsRemaining(now: Long = System.currentTimeMillis()): Int =
        pausedRemainingSeconds
            ?: ((endsAtMillis - now).coerceAtLeast(0L) + 999L).div(1_000L).toInt()
}

internal val FocusDurations = listOf(10, 20, 30).map { it * 60 }

internal fun durationLabel(seconds: Int): String =
    if (seconds < 60) "$seconds detik" else "${seconds / 60} menit"

internal fun countdownLabel(seconds: Int): String =
    "%02d:%02d".format(seconds / 60, seconds % 60)

internal class FocusSessions private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("kadan_focus", Context.MODE_PRIVATE)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val _session = MutableStateFlow(
        prefs.getLong("ends_at", 0L).takeIf { it > 0L }?.let { end ->
            FocusSession(
                taskId = prefs.getLong("task_id", -1L).takeIf { it > 0L },
                endsAtMillis = end,
                totalSeconds = prefs.getInt("total_seconds", 0),
                pausedRemainingSeconds = prefs.getInt("paused_remaining", -1).takeIf { it >= 0 }
            )
        }
    )
    val session = _session.asStateFlow()

    private val _blocked = MutableStateFlow(prefs.getStringSet("blocked", emptySet()).orEmpty().toSet())
    val blocked = _blocked.asStateFlow()

    private val _quietMode = MutableStateFlow(prefs.getBoolean("quiet_mode", false))
    val quietMode = _quietMode.asStateFlow()

    /**
     * Mode ketat (default ON): selama sesi berjalan, Pengaturan,
     * installer paket, dan pengelola izin ikut dijeda — jalan pintas
     * force-stop / uninstall / matikan aksesibilitas ditutup selama
     * sesi. Di luar sesi tidak ada yang diblokir. Bukan kunci mutlak:
     * aplikasi pihak ketiga tidak bisa mencegah force-stop atau
     * pencabutan aksesibilitas secara total (catatan jujur ada di
     * pengaturan Fokus).
     */
    private val _strictMode = MutableStateFlow(prefs.getBoolean("strict_mode", true))
    val strictMode = _strictMode.asStateFlow()

    val isDebuggable: Boolean
        get() = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    val isQuietModeActive: Boolean
        get() = prefs.contains("previous_dnd") &&
            notifications.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALARMS

    fun setBlocked(packageName: String, blocked: Boolean) {
        if (packageName in protectedPackages(context)) return
        val updated = if (blocked) _blocked.value + packageName else _blocked.value - packageName
        prefs.edit().putStringSet("blocked", updated).apply()
        _blocked.value = updated
    }

    fun setStrictMode(enabled: Boolean) {
        prefs.edit().putBoolean("strict_mode", enabled).apply()
        _strictMode.value = enabled
    }

    fun setQuietMode(enabled: Boolean) {
        prefs.edit().putBoolean("quiet_mode", enabled).apply()
        _quietMode.value = enabled
    }

    // Demo uses the real guard and countdown without touching persistent
    // sessions, quiet mode, end alarms or the user's block counters.
    fun startDemo(seconds: Int): FocusSession? {
        if (_session.value != null || seconds !in FocusDurations) return null
        val demo = FocusSession(null, System.currentTimeMillis() + seconds * 1000L, seconds, isDemo = true)
        _session.value = demo
        return try {
            FocusGuardService.start(context)
            demo
        } catch (_: Exception) {
            _session.value = null
            null
        }
    }

    fun start(taskId: Long?, seconds: Int) {
        if (seconds !in FocusDurations && !(isDebuggable && seconds == 10)) return
        if (_session.value?.secondsRemaining()?.let { it > 0 } == true) return
        restoreQuietMode()
        val newSession = FocusSession(
            taskId = taskId,
            endsAtMillis = System.currentTimeMillis() + seconds * 1_000L,
            totalSeconds = seconds
        )
        prefs.edit()
            .putLong("ends_at", newSession.endsAtMillis)
            .putLong("task_id", taskId ?: -1L)
            .putInt("total_seconds", seconds)
            .remove("paused_remaining")
            .putInt("blocked_attempts", 0)
            .apply()
        _session.value = newSession
        com.azerostudio.kadan.ecosystem.LeagueClient.start(context,seconds)
        notifications.cancel(NotificationHelper.FOCUS_FINISHED_ID)
        applyQuietMode()
        setEndAlarm(newSession)
        FocusGuardService.start(context)
        com.azerostudio.kadan.notifications.DynamicIslandService.showFocus(context)
        KadanWidgetProvider.requestUpdate(context)
    }

    fun clear(expected: FocusSession) {
        if (_session.value != expected) return
        if (expected.isDemo) {
            _session.value = null
            FocusGuardService.stop(context)
            return
        }
        com.azerostudio.kadan.ecosystem.LeagueClient.end(context,expected.secondsRemaining()==0)
        alarms.cancel(endIntent(expected))
        completeQuietMode(expected)
        prefs.edit()
            .remove("ends_at")
            .remove("task_id")
            .remove("total_seconds")
            .remove("paused_remaining")
            .apply()
        _session.value = null
        notifications.cancel(NotificationHelper.FOCUS_FINISHED_ID)
        FocusGuardService.stop(context)
        KadanWidgetProvider.requestUpdate(context)
    }

    /**
     * Freeze the countdown. While paused the block overlay stays down and
     * Jangan Ganggu is handed back — a pause that still locks everything
     * would be a button that does nothing the user can feel.
     */
    fun pause() {
        val current = _session.value ?: return
        if (current.isPaused || current.isDemo) return
        val remaining = current.secondsRemaining()
        if (remaining == 0) return
        alarms.cancel(endIntent(current))
        restoreQuietMode()
        prefs.edit().putInt("paused_remaining", remaining).apply()
        _session.value = current.copy(pausedRemainingSeconds = remaining)
        FocusGuardService.stop(context)
        KadanWidgetProvider.requestUpdate(context)
    }

    fun resume() {
        val current = _session.value ?: return
        val remaining = current.pausedRemainingSeconds ?: return
        val resumed = current.copy(
            endsAtMillis = System.currentTimeMillis() + remaining * 1_000L,
            pausedRemainingSeconds = null
        )
        prefs.edit()
            .putLong("ends_at", resumed.endsAtMillis)
            .remove("paused_remaining")
            .apply()
        _session.value = resumed
        applyQuietMode()
        setEndAlarm(resumed)
        FocusGuardService.start(context)
        KadanWidgetProvider.requestUpdate(context)
    }

    /** Catat percobaan membuka app terkunci; kembalikan nomor percobaan sesi ini. */
    fun recordBlockedAttempt(): Int {
        if (_session.value?.isDemo == true) return 0
        val next = prefs.getInt("blocked_attempts", 0) + 1
        prefs.edit().putInt("blocked_attempts", next).apply()
        return next
    }

    // Satu percobaan membuka app terkunci dideteksi dua service
    // (aksesibilitas + penjaga cadangan) plus polling 4x/detik.
    // Tanpa cooldown bersama, satu kali buka tercatat berkali-kali.
    private var lastAttemptPackage: String? = null
    private var lastAttemptAt: Long = 0L

    /** Catat percobaan hanya kalau ini percobaan baru (bukan deteksi ulang). */
    @Synchronized
    fun recordBlockedAttemptIfFresh(packageName: String): Boolean {
        val now = System.currentTimeMillis()
        if (packageName == lastAttemptPackage && now - lastAttemptAt < 2_500L) return false
        lastAttemptPackage = packageName
        lastAttemptAt = now
        recordBlockedAttempt()
        return true
    }

    val blockedAttempts: Int get() = if (_session.value?.isDemo == true) 0 else prefs.getInt("blocked_attempts", 0)
    val tamperCount: Int get() = prefs.getInt("tamper_count", 0)

    /**
     * Aksesibilitas dimatikan di tengah sesi aktif: Android memang
     * tidak mengizinkan app biasa mencegahnya, tapi sesi TIDAK batal —
     * ia tetap berjalan, kejadian dicatat permanen, user diperingatkan,
     * dan penjaga cadangan (UsageStats + overlay) mengambil alih
     * enforcement selama izinnya ada. Bukan diam-diam lolos, dan
     * mematikan aksesibilitas tidak lagi jadi jalan keluar sesi.
     */
    fun markAccessibilityTampered() {
        val current = _session.value ?: return
        if (current.isDemo || current.isPaused || current.secondsRemaining() == 0) return
        val count = prefs.getInt("tamper_count", 0) + 1
        prefs.edit()
            .putInt("tamper_count", count)
            .putLong("last_tamper_at", System.currentTimeMillis())
            .apply()
        FocusGuardService.start(context)
        NotificationHelper.showFocusTampered(context, count)
    }

    fun completeQuietMode(expected: FocusSession) {
        if (!expected.isDemo && _session.value == expected && expected.secondsRemaining()==0) com.azerostudio.kadan.ecosystem.LeagueClient.end(context,true)
        if (!expected.isDemo && _session.value == expected) restoreQuietMode()
    }

    fun restoreEndAlarm() {
        val current = _session.value ?: return
        if (current.isPaused || current.isDemo) return
        if (current.secondsRemaining() == 0) {
            onEndAlarm(current.endsAtMillis)
        } else {
            setEndAlarm(current)
            FocusGuardService.start(context)
        }
    }

    fun onEndAlarm(endsAtMillis: Long) {
        val current = _session.value?.takeIf { it.endsAtMillis == endsAtMillis } ?: return
        if (current.isPaused || current.isDemo) return
        if (current.secondsRemaining() > 0) {
            setEndAlarm(current)
            return
        }
        completeQuietMode(current)
        FocusGuardService.stop(context)
        NotificationHelper.showFocusFinished(context, current.taskId)
    }

    private fun endIntent(session: FocusSession): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, FocusEndReceiver::class.java).apply {
                putExtra("ends_at", session.endsAtMillis)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun setEndAlarm(session: FocusSession) {
        val alarm = endIntent(session)
        if (ReminderScheduler.canScheduleExactAlarms(context)) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, session.endsAtMillis, alarm)
                return
            } catch (_: SecurityException) {
                // The exact-alarm grant can change while this call is pending.
            }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, session.endsAtMillis, alarm)
    }

    private fun applyQuietMode() {
        if (!_quietMode.value || !notifications.isNotificationPolicyAccessGranted) return
        val previous = notifications.currentInterruptionFilter
        if (previous != NotificationManager.INTERRUPTION_FILTER_ALL) return
        prefs.edit().putInt("previous_dnd", previous).apply()
        try {
            notifications.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        } catch (_: SecurityException) {
            prefs.edit().remove("previous_dnd").apply()
        }
    }

    private fun restoreQuietMode() {
        if (!prefs.contains("previous_dnd")) return
        val previous = prefs.getInt("previous_dnd", NotificationManager.INTERRUPTION_FILTER_ALL)
        prefs.edit().remove("previous_dnd").apply()
        if (!notifications.isNotificationPolicyAccessGranted ||
            notifications.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALARMS
        ) return
        try {
            notifications.setInterruptionFilter(previous)
        } catch (_: SecurityException) {
            // The user revoked notification policy access.
        }
    }

    companion object {
        @Volatile private var instance: FocusSessions? = null

        fun get(context: Context): FocusSessions = instance ?: synchronized(this) {
            instance ?: FocusSessions(context.applicationContext).also { instance = it }
        }
    }
}

internal const val ACTION_OPEN_SESSION = "com.azerostudio.kadan.OPEN_SESSION"

internal fun focusActivityIntent(context: Context) =
    Intent(context, MainActivity::class.java).apply {
        action = ACTION_OPEN_SESSION
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

class FocusEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        FocusSessions.get(context).onEndAlarm(intent.getLongExtra("ends_at", 0L))
    }
}
