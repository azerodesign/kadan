package com.azerostudio.kadan.focus

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.azerostudio.kadan.data.Task

class ReminderOverlayService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val overlay by lazy { FocusOverlay(this, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY) }
    private val dismiss = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val taskId = intent?.getLongExtra("task_id", -1L) ?: -1L
        val title = intent?.getStringExtra("task_title")
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Overlay pengingat Kadan", NotificationManager.IMPORTANCE_LOW))
        val notice = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(com.azerostudio.kadan.R.drawable.ic_stat_kadan)
            .setContentTitle("Pengingat Kadan")
            .setContentText(title)
            .build()
        startForeground(FOREGROUND_ID, notice)
        if (taskId < 1L || title.isNullOrBlank() || !Settings.canDrawOverlays(this)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val sessions = FocusSessions.get(this)
        val active = (sessions.session.value?.secondsRemaining() ?: 0) > 0
        val openSession = {
            startActivity(focusActivityIntent(this))
            stopSelf()
        }
        val actions = if (active) {
            listOf("Kembali ke sesi" to openSession)
        } else {
            FocusDurations.map { seconds ->
                durationLabel(seconds) to {
                    sessions.start(taskId, seconds)
                    openSession()
                }
            }
        }
        val view = overlay.show(
            heading = "Kerjakan $title sekarang!",
            detail = if (active) "Sesi fokus masih berjalan" else "Pilih durasi fokus",
            fullScreen = false,
            actions = actions + ("Tutup" to { stopSelf() })
        )
        handler.removeCallbacks(dismiss)
        if (view == null) stopSelf(startId) else handler.postDelayed(dismiss, 60_000L)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(dismiss)
        overlay.hide()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "kadan_reminder_overlay"
        private const val FOREGROUND_ID = 921_105

        internal fun show(context: Context, task: Task) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, ReminderOverlayService::class.java).apply {
                putExtra("task_id", task.id)
                putExtra("task_title", task.title)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: IllegalStateException) {
                // Inexact alarms may lack a background-start exemption.
            } catch (_: SecurityException) {
                // Keep the normal notification if overlay access was revoked.
            }
        }
    }
}
