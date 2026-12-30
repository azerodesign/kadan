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
    // Alarm suara (v1.9.12): dua channel supaya bunyi tidak dobel.
    // ALARM_CHANNEL_ID bersuara alarm (dipakai kalau layar alarm penuh
    // tidak boleh tampil), ALARM_FSI_CHANNEL_ID senyap karena bunyi
    // berulang dimainkan AlarmActivity sendiri.
    private const val ALARM_CHANNEL_ID = "kadan_alarm"
    private const val ALARM_FSI_CHANNEL_ID = "kadan_alarm_layar"
    // Mode teks (v2.0.3): channel senyap prioritas tinggi — layar teks
    // penuh lewat full-screen intent, fallback heads-up yang tap-nya
    // membuka layar teks. Tanpa suara alarm sama sekali.
    private const val TEXT_CHANNEL_ID = "kadan_teks"
    private const val FOCUS_FINISHED_CHANNEL_ID = "kadan_focus_finished"
    internal const val FOCUS_FINISHED_ID = 921_106
    const val EXTRA_OPEN_CAPTURE = "kadan_open_capture"
    const val EXTRA_OPEN_FOCUS = "kadan_open_focus"
    const val EXTRA_TASK_ID = "kadan_task_id"
    const val EXTRA_OPEN_NOTES = "kadan_open_notes"
    const val EXTRA_OPEN_STREAKS = "kadan_open_streaks"

    // Aksen Ember resmi (sama dengan EmberTokens.Accent di ui/theme/Color.kt).
    // Konstanta non-Compose karena NotificationHelper dipakai dari receiver.
    private const val EMBER = 0xFFFF7835.toInt()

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
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        manager.createNotificationChannel(
            NotificationChannel(
                ALARM_CHANNEL_ID,
                "Alarm pengingat Kadan",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Bunyi alarm untuk tugas bermode Alarm suara."
                setSound(alarmSound, alarmAttributes)
                enableVibration(true)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                ALARM_FSI_CHANNEL_ID,
                "Alarm pengingat Kadan (layar penuh)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Layar alarm penuh; bunyi dimainkan layar alarm."
                setSound(null, null)
                enableVibration(false)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                TEXT_CHANNEL_ID,
                "Pengingat teks Kadan",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Layar teks penuh untuk tugas bermode Mode teks, tanpa suara alarm."
                setSound(null, null)
                enableVibration(false)
            }
        )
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
        val builder = NotificationCompat.Builder(context, SoundProfile.channel(context,categoryLabel,CHANNEL_ID))
            .setSmallIcon(com.azerostudio.kadan.R.drawable.ic_stat_kadan)
            .setColor(EMBER)
            .setContentTitle(title)
            .setContentText("Jatuh tempo hari ini · $categoryLabel")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        addReminderActions(builder, context, taskId, withSnooze5 = false)
        val notification = builder.build()
        try {
            NotificationManagerCompat.from(context).notify(taskId.toInt(), notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently.
        }
    }

    /** v2.0.0: notifikasi pengingat knote; tap membuka daftar Knote. */
    fun showNoteReminder(context: Context, noteId: Long, title: String, preview: String) {
        if (!hasNotificationPermission(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_NOTES, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            700_000 + (noteId % 100_000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, SoundProfile.channel(context,"",CHANNEL_ID))
            .setSmallIcon(com.azerostudio.kadan.R.drawable.ic_stat_kadan)
            .setColor(EMBER)
            .setContentTitle(title)
            .setContentText(preview.ifBlank { "Pengingat knote" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        try {
            NotificationManagerCompat.from(context)
                .notify(700_000 + (noteId % 100_000).toInt(), builder.build())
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
            .setColor(EMBER)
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
            .setColor(EMBER)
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

    private fun reminderAction(
        context: Context,
        taskId: Long,
        action: String,
        requestOffset: Int
    ): PendingIntent = PendingIntent.getBroadcast(
        context,
        taskId.toInt() * 10 + requestOffset,
        Intent(context, ReminderActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_TASK_ID, taskId)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun addReminderActions(
        builder: NotificationCompat.Builder,
        context: Context,
        taskId: Long,
        withSnooze5: Boolean
    ) {
        builder.addAction(
            0, "Selesai",
            reminderAction(context, taskId, ReminderActionReceiver.ACTION_COMPLETE, 1)
        )
        if (withSnooze5) {
            builder.addAction(
                0, "Tunda 5 mnt",
                reminderAction(context, taskId, ReminderActionReceiver.ACTION_SNOOZE_5, 2)
            )
        }
        builder.addAction(
            0, "Tunda 10 mnt",
            reminderAction(context, taskId, ReminderActionReceiver.ACTION_SNOOZE_10, 3)
        )
    }

    /**
     * Boleh tampil layar alarm penuh? Android 14+ (API 34) izin
     * USE_FULL_SCREEN_INTENT tidak lagi otomatis untuk semua app;
     * user harus mengizinkan di Pengaturan. Di bawah API 34 selalu
     * boleh selama izinnya dideklarasikan di manifest.
     */
    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 34) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        return manager.canUseFullScreenIntent()
    }

    /**
     * Pengingat mode Alarm suara: notifikasi kategori alarm + layar
     * alarm penuh (AlarmActivity) yang membunyikan alarm berulang.
     * Kalau izin layar penuh belum ada, notifikasi tetap bunyi alarm
     * lewat channel bersuara dan tombol Selesai/Tunda tetap bekerja —
     * tidak pernah diam-diam jadi notifikasi senyap.
     */
    fun showAlarmReminder(context: Context, taskId: Long, title: String, categoryLabel: String) {
        if (!hasNotificationPermission(context)) return
        createChannel(context)
        val fullScreen = canUseFullScreenIntent(context)
        val alarmIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(AlarmActivity.EXTRA_TITLE, title)
            putExtra(AlarmActivity.EXTRA_CATEGORY, categoryLabel)
        }
        val fullScreenPending = PendingIntent.getActivity(
            context,
            taskId.toInt(),
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(
            context,
            if (fullScreen) ALARM_FSI_CHANNEL_ID else SoundProfile.channel(context,categoryLabel,ALARM_CHANNEL_ID,true)
        )
            .setSmallIcon(com.azerostudio.kadan.R.drawable.ic_stat_kadan)
            .setColor(EMBER)
            .setContentTitle(title)
            .setContentText("Alarm pengingat · $categoryLabel")
            .setContentIntent(fullScreenPending)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
        if (fullScreen) {
            builder.setFullScreenIntent(fullScreenPending, true)
        }
        addReminderActions(builder, context, taskId, withSnooze5 = true)
        try {
            NotificationManagerCompat.from(context).notify(taskId.toInt(), builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently.
        }
    }

    /**
     * Pengingat mode teks (v2.0.3): notifikasi senyap prioritas tinggi
     * + layar teks penuh (AlarmActivity mode teks: judul besar +
     * catatan + Selesai/Tunda, TANPA bunyi alarm dan tanpa getar).
     * Kalau izin layar penuh belum ada (Android 14+), notifikasi tetap
     * muncul heads-up dan tap-nya membuka layar teks yang sama —
     * tombol Selesai/Tunda juga tetap ada di notifikasi.
     */
    fun showTextReminder(
        context: Context,
        taskId: Long,
        title: String,
        categoryLabel: String,
        notes: String
    ) {
        if (!hasNotificationPermission(context)) return
        createChannel(context)
        val textIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(AlarmActivity.EXTRA_TITLE, title)
            putExtra(AlarmActivity.EXTRA_CATEGORY, categoryLabel)
            putExtra(AlarmActivity.EXTRA_NOTES, notes)
            putExtra(AlarmActivity.EXTRA_TEXT_MODE, true)
        }
        val pending = PendingIntent.getActivity(
            context,
            taskId.toInt(),
            textIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = notes.ifBlank { "Pengingat layar penuh · $categoryLabel" }
        val builder = NotificationCompat.Builder(context, TEXT_CHANNEL_ID)
            .setSmallIcon(com.azerostudio.kadan.R.drawable.ic_stat_kadan)
            .setColor(EMBER)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
        if (canUseFullScreenIntent(context)) {
            builder.setFullScreenIntent(pending, true)
        }
        addReminderActions(builder, context, taskId, withSnooze5 = true)
        try {
            NotificationManagerCompat.from(context).notify(taskId.toInt(), builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently.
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
        val notification = NotificationCompat.Builder(context, SoundProfile.channel(context,"PR",CHANNEL_ID))
            .setSmallIcon(com.azerostudio.kadan.R.drawable.ic_stat_kadan)
            .setColor(EMBER)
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
