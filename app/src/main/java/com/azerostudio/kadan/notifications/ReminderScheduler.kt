package com.azerostudio.kadan.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.data.Task
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/*
 * How Kadan reminders are scheduled — read this before touching it.
 *
 * Mechanism: AlarmManager, NOT WorkManager, for due reminders. WorkManager
 * is for deferrable work; a reminder that must fire at a set time is
 * exactly what AlarmManager is for. WorkManager is therefore NOT used in
 * v1, even though it is on the classpath for a future use.
 *
 * Exact alarms (Android 12+, API 31+):
 *  - SCHEDULE_EXACT_ALARM is a special permission. canScheduleExactAlarms()
 *    must be checked, and if it is false the user must be sent to the
 *    system "Alarms & reminders" screen (ACTION_REQUEST_SCHEDULE_EXACT_ALARM).
 *  - If exact alarms are denied, scheduleDue() falls back to
 *    setAndAllowWhileIdle() — an INEXACT alarm. The app must never claim
 *    an exact reminder is set in that state; MainActivity surfaces the
 *    settings screen instead of silently accepting the fallback.
 *
 * Timezone: all times are Asia/Jakarta local time, because the locked
 * PR nudge is "weekdays 15:15 WIB". Never use UTC or the device default
 * silently here — a phone that travels would otherwise shift the nudge.
 *
 * PR nudge: a chain, not a repeating alarm. PrNudgeReceiver shows the
 * nudge and then calls schedulePrNudge() again, which computes the NEXT
 * weekday 15:15. A repeating alarm cannot skip Saturday/Sunday, so a
 * chain is the correct shape. BootReceiver also re-seeds the chain.
 *
 * Due reminders: one exact alarm per task, keyed by the task id. Cancelling
 * uses the same PendingIntent (same request code + same intent action),
 * which is why cancelDue() must mirror scheduleDue() exactly.
 *
 * MIUI / Redmi caveat (see README, and do not soften it): Xiaomi's battery
 * optimisation can kill or defer alarms for apps that are not whitelisted,
 * regardless of this code being correct. On-device testing on a Redmi
 * phone — with the app whitelisted from battery optimisation — is required
 * before anyone claims reminders "work". A VM build passing says nothing
 * about this.
 */
object ReminderScheduler {
    const val PR_NUDGE_REQUEST_CODE = 900001
    private const val ACTION_DUE = "com.azerostudio.kadan.ACTION_DUE"
    private const val ACTION_PR_NUDGE = "com.azerostudio.kadan.ACTION_PR_NUDGE"
    private const val EXTRA_TASK_ID = "task_id"
    const val ACTION_NOTE = "com.azerostudio.kadan.ACTION_NOTE_REMINDER"
    const val EXTRA_NOTE_ID = "note_id"
    // Request code knote jauh dari id tugas & PR nudge (900001).
    private const val NOTE_REQUEST_BASE = 700_000

    private val ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val packageUri = android.net.Uri.fromParts("package", context.packageName, null)
        // Some OEMs omit the special-access activity. Keep the task saved
        // and offer app settings rather than crashing the confirmation UI.
        for (action in listOf(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                              Settings.ACTION_APPLICATION_DETAILS_SETTINGS)) {
            try {
                context.startActivity(Intent(action, packageUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: android.content.ActivityNotFoundException) {
                continue
            } catch (_: SecurityException) {
                continue
            }
        }
    }

    private fun alarmManager(context: Context): AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun dueIntent(context: Context, task: Task): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DUE
            putExtra(EXTRA_TASK_ID, task.id)
        }
        return PendingIntent.getBroadcast(
            context,
            task.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun prNudgeIntent(context: Context): PendingIntent {
        val intent = Intent(context, PrNudgeReceiver::class.java).apply {
            action = ACTION_PR_NUDGE
        }
        return PendingIntent.getBroadcast(
            context,
            PR_NUDGE_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Jam tugasnya sendiri (tanpa offset pengingat). */
    internal fun taskDueTime(task: Task): LocalDateTime {
        // A date-only task is announced at 08:00 WIB.
        val time = task.dueTimeMinutes?.let { LocalTime.of(it / 60, it % 60) }
            ?: LocalTime.of(8, 0)
        return LocalDateTime.of(LocalDate.ofEpochDay(task.dueDate), time)
    }

    /**
     * Kapan pengingat benar-benar bunyi: jam tugas dikurangi
     * reminderOffsetMinutes (v2.1.0, "ingatkan 1 jam sebelumnya").
     * Offset 0 = perilaku lama persis.
     */
    internal fun dueReminderTime(task: Task): LocalDateTime =
        taskDueTime(task).minusMinutes(task.reminderOffsetMinutes.toLong())

    /**
     * Schedules the due reminder for [task].
     * @return true if an exact alarm was set, false if it fell back to
     * inexact scheduling (exact alarms denied) or if nothing was scheduled
     * (task done, or due time already past — overdue tasks are shown in
     * the list, not re-notified for a past moment).
     */
    fun scheduleDue(context: Context, task: Task): Boolean {
        if (task.isDone) return false
        val trigger = dueReminderTime(task).atZone(ZONE)
        if (trigger.isBefore(ZonedDateTime.now(ZONE))) return false
        return scheduleAlarm(context, trigger, dueIntent(context, task))
    }

    fun cancelDue(context: Context, taskId: Long) {
        // Mirror scheduleDue's PendingIntent exactly, then cancel it.
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DUE
        }
        val pending = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager(context).cancel(pending)
    }

    /**
     * Snoozes the reminder for [task] by [minutes] minutes from now.
     */
    fun snooze(context: Context, task: Task, minutes: Int = 10): Boolean {
        if (task.isDone) return false
        val trigger = ZonedDateTime.now(ZONE).plusMinutes(minutes.toLong())
        return scheduleAlarm(context, trigger, dueIntent(context, task))
    }

    /**
     * Schedules the next weekday (Mon–Fri) 15:15 WIB PR capture nudge.
     * If today is a weekday and 15:15 has not passed, that is today;
     * otherwise it is the next weekday. Saturday/Sunday are skipped.
     */
    fun schedulePrNudge(context: Context) {
        var date = LocalDate.now(ZONE)
        var candidate = ZonedDateTime.of(date, LocalTime.of(15, 15), ZONE)
        while (candidate.dayOfWeek == DayOfWeek.SATURDAY ||
            candidate.dayOfWeek == DayOfWeek.SUNDAY ||
            candidate.isBefore(ZonedDateTime.now(ZONE))
        ) {
            date = date.plusDays(1)
            candidate = ZonedDateTime.of(date, LocalTime.of(15, 15), ZONE)
        }
        scheduleAlarm(context, candidate, prNudgeIntent(context))
    }

    private fun noteIntent(context: Context, noteId: Long): PendingIntent {
        val intent = Intent(context, NoteReminderReceiver::class.java).apply {
            action = ACTION_NOTE
            putExtra(EXTRA_NOTE_ID, noteId)
        }
        return PendingIntent.getBroadcast(
            context,
            NOTE_REQUEST_BASE + (noteId % 100_000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** v2.0.0 pengingat knote: jadwalkan ulang dari reminderAt, atau
     *  batalkan kalau 0/lewat/diarsip/disampah. Dipanggil tiap update. */
    fun scheduleNoteReminder(context: Context, note: Note): Boolean {
        val pending = noteIntent(context, note.id)
        if (note.reminderAt <= System.currentTimeMillis() ||
            note.archived || note.trashedAt != 0L
        ) {
            alarmManager(context).cancel(pending)
            return false
        }
        val trigger = java.time.Instant.ofEpochMilli(note.reminderAt).atZone(ZONE)
        return scheduleAlarm(context, trigger, pending)
    }

    fun cancelNoteReminder(context: Context, noteId: Long) {
        alarmManager(context).cancel(noteIntent(context, noteId))
    }

    private fun scheduleAlarm(context: Context, trigger: ZonedDateTime, action: PendingIntent): Boolean {
        val manager = alarmManager(context)
        val millis = trigger.toInstant().toEpochMilli()
        if (canScheduleExactAlarms(context)) {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, action)
                return true
            } catch (_: SecurityException) {
                // The grant can change after the capability check.
            }
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, action)
        return false
    }
}
