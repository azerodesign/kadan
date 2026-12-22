package com.azerostudio.kadan.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.azerostudio.kadan.MainActivity
import com.azerostudio.kadan.focus.focusActivityIntent

/*
 * All Kadan notifications go through here, on one channel.
 * One channel (not one per feature) keeps the settings surface simple for
 * a personal app: the user either wants Kadan reminders or does not.
 * Importance HIGH is deliberate: a due reminder that arrives silently in
 * the notification shade has already failed at its one job.
 *
 * Small icon: ic_stat_kadan (v1.5.2), the K mark as a status-bar alpha
 * mask — recognisable at a glance, unlike the old platform info icon.
 */
object NotificationHelper {
    const val CHANNEL_ID = "kadan_reminders"
    private const val FOCUS_FINISHED_CHANNEL_ID = "kadan_focus_finished"
    internal const val FOCUS_FINISHED_ID = 921_106
    const val EXTRA_OPEN_CAPTURE = "kadan_open_capture"
    const val EXTRA_OPEN_FOCUS = "kadan_open_focus"
    const val EXTRA_TASK_ID = "kadan_task_id"
    const val EXTRA_OPEN_NOTES = "kadan_open_notes"

    // Royal blue v1.6.0 (sama dengan primary di ui/theme/Color.kt).
    private const val ROYAL_BLUE = 0xFF1D44C8.toInt()

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pengingat Kadan",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pengingat tugas dan nudge capture PR Kadan."
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
        manager.createNotificationChannel(
            NotificationChannel(
                FOCUS_FINISHED_CHANNEL_ID,
                "Sesi fokus selesai",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Bunyi saat timer sesi fokus Kadan selesai."
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
        )
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showDueReminder(context: Context, taskId: Long, title: String, categoryLabel: String) {
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_FOCUS, true)
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            context,
            taskId.toInt(),
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.azerostudio.kadan.R.drawable.ic_stat_kadan)
            .setColor(ROYAL_BLUE)
            .setContentTitle(title)
            .setContentText("Jatuh tempo hari ini · $categoryLabel")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(taskId.toInt(), notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently.
        }
    }

    internal fun showFocusFinished(context: Context, taskId: Long?) {
        if (!hasNotificationPermission(context)) return
        val opening = PendingIntent.getActivity(
            context,
            FOCUS_FINISHED_ID,
            focusActivityIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, FOCUS_FINISHED_CHANNEL_ID)
            .setSmallIcon(com.azerostudio.kadan.R.drawable.ic_stat_kadan)
            .setColor(ROYAL_BLUE)
            .setContentTitle("Sesi fokus selesai")
            .setContentText(
                if (taskId != null) "Tugas selesai sesi. Tandai jika sudah beres."
                else "Aplikasi pilihan bisa dibuka lagi"
            )
            .setContentIntent(opening)
            .setAutoCancel(true)
        if (taskId != null) {
            val complete = PendingIntent.getBroadcast(
                context,
                taskId.toInt(),
                Intent(context, FocusTaskCompleteReceiver::class.java)
                    .putExtra(EXTRA_TASK_ID, taskId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Tandai tugas selesai", complete)
        }
        try {
            NotificationManagerCompat.from(context).notify(FOCUS_FINISHED_ID, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently.
        }
    }

    /** Aksesibilitas Fokus dimatikan di tengah sesi: sesi batal + tercatat. */
    internal fun showFocusTampered(context: Context, tamperCount: Int) {
        if (!hasNotificationPermission(context)) return
        val opening = PendingIntent.getActivity(
            context, FOCUS_FINISHED_ID + 1, focusActivityIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, FOCUS_FINISHED_CHANNEL_ID)
            .setSmallIcon(com.azerostudio.kadan.R.drawable.ic_stat_kadan)
            .setColor(ROYAL_BLUE)
            .setContentTitle("Aksesibilitas dimatikan — sesi tetap jalan")
            .setContentText(
                "Aksesibilitas Fokus Kadan dimatikan di tengah sesi (kejadian ke-$tamperCount). " +
                    "Sesi tetap berjalan dan dijaga penjaga cadangan."
            )
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "Aksesibilitas Fokus Kadan dimatikan di tengah sesi (kejadian ke-$tamperCount). " +
                    "Sesi tidak batal: penjaga cadangan mengambil alih selama izin " +
                    "Akses penggunaan + overlay aktif. Nyalakan lagi aksesibilitasnya " +
                    "di Kadan supaya blokir kembali penuh."
            ))
            .setContentIntent(opening)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context)
                .notify(FOCUS_FINISHED_ID + 1, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showPrNudge(context: Context) {
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(EXTRA_OPEN_CAPTURE, true)
            // Pre-select the PR category in the capture sheet.
            putExtra("kadan_capture_category", "PR")
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            context,
            ReminderScheduler.PR_NUDGE_REQUEST_CODE,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.azerostudio.kadan.R.drawable.ic_stat_kadan)
            .setColor(ROYAL_BLUE)
            .setContentTitle("Hari ini ada PR apa?")
            .setContentText("Catat PR hari ini sebelum keburu lupa — cuma butuh 10 detik.")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(
                ReminderScheduler.PR_NUDGE_REQUEST_CODE,
                notification
            )
        } catch (_: SecurityException) {
            // Permission revoked concurrently.
        }
    }
}
