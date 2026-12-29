package com.azerostudio.kadan.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.azerostudio.kadan.MainActivity
import com.azerostudio.kadan.R
// Note: R is imported explicitly because this class lives in the
// .widget subpackage, not the app root package.
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.data.rollNextOccurrence
import com.azerostudio.kadan.notifications.NotificationHelper
import com.azerostudio.kadan.notifications.ReminderScheduler
import com.azerostudio.kadan.ui.KadanViewModel
import com.azerostudio.kadan.ui.StreakPreferences
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/*
 * Kadan home widget v1.6.0 — royal blue, reminder-first.
 *
 * Shows, from the real database (never invented numbers):
 *  - header counts: due today / overdue / unfinished, plus the date
 *  - the next reminder (earliest future due time; if none, the most
 *    overdue unfinished task, labelled TELAT so it is never disguised)
 *  - up to 4 unfinished tasks due today, each with a check button that
 *    marks it done right from the widget (DB write + alarm cancel +
 *    widget refresh), and a "+N lagi" line when there are more
 *  - quick actions: "+ Tugas" opens CaptureSheet (same intent as the
 *    PR nudge), "Knote" opens the Knote screen, "Buka" opens the app
 *
 * Refresh: every 30 min by the system (updatePeriodMillis, the
 * platform minimum) AND immediately whenever task data changes —
 * MainActivity already calls requestUpdate() after save/remove, and
 * the widget's own complete action refreshes itself. Resize is free
 * (horizontal|vertical); the layout is plain RemoteViews so it
 * stretches instead of clipping.
 *
 * If the database read fails, the widget says so and still offers the
 * buttons — it must never display counts it did not actually read.
 */
class KadanWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val views = buildViews(context)
                for (id in appWidgetIds) {
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_COMPLETE_TASK) {
            val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
            if (taskId == -1L) return
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = KadanDatabase.get(context).taskDao()
                    val task = dao.getById(taskId)
                    if (task != null && !task.isDone) {
                        dao.update(
                            task.copy(isDone = true, completedAt = System.currentTimeMillis())
                        )
                        StreakPreferences.recordCompletion(context)
                        ReminderScheduler.cancelDue(context, taskId)
                        // Auto-roll v1.7.0 untuk tugas berulang.
                        rollNextOccurrence(
                            dao, task, LocalDate.now(KadanViewModel.ZONE).toEpochDay()
                        ) { next -> ReminderScheduler.scheduleDue(context, next) }
                    }
                    refreshAll(context)
                } finally {
                    pending.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    private suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_kadan)
        KadanWidgets.applyWidgetStyle(context, views, R.id.widget_root)
        wireStaticButtons(context, views)
        try {
            val tasks = KadanDatabase.get(context).taskDao().getAll()
            val zone = KadanViewModel.ZONE
            val today = LocalDate.now(zone)
            val todayEpoch = today.toEpochDay()
            val now = LocalDateTime.now(zone)

            val unfinished = tasks.filter { !it.isDone }
            val dueToday = unfinished.filter { it.dueDate == todayEpoch }
            val overdue = unfinished.count { it.dueDate < todayEpoch }

            views.setImageViewResource(
                R.id.widget_cat,
                when {
                    overdue > 0 -> R.drawable.kadan_mascot_expression_focus
                    unfinished.isEmpty() -> R.drawable.kadan_mascot_success
                    else -> KadanWidgets.catResForNow()
                }
            )
            views.setTextViewText(R.id.widget_date, today.format(DATE_FORMAT))
            views.setTextViewText(
                R.id.widget_counts,
                "${dueToday.size} hari ini · $overdue telat · ${unfinished.size} belum selesai"
            )

            // Next reminder: earliest future due time wins. If there is
            // none, show the oldest overdue task and label it TELAT.
            val nextFuture = unfinished
                .map { it to ReminderScheduler.dueReminderTime(it) }
                .filter { (_, time) -> !time.isBefore(now.withSecond(0).withNano(0)) }
                .minByOrNull { (_, time) -> time }
            val nextOverdue = unfinished
                .map { it to ReminderScheduler.dueReminderTime(it) }
                .filter { (_, time) -> time.isBefore(now.withSecond(0).withNano(0)) }
                .minByOrNull { (_, time) -> time }
            val next = nextFuture ?: nextOverdue
            if (next == null) {
                views.setTextViewText(R.id.widget_next_label, "PENGINGAT BERIKUTNYA")
                views.setTextViewText(R.id.widget_next, "Belum ada pengingat")
                views.setTextViewText(R.id.widget_next_detail, "Semua tugas beres. Santai.")
            } else {
                val (task, time) = next
                views.setTextViewText(
                    R.id.widget_next_label,
                    if (nextFuture != null) "PENGINGAT BERIKUTNYA" else "TELAT — SEGERA KERJAKAN"
                )
                views.setTextViewText(R.id.widget_next, task.title)
                views.setTextViewText(
                    R.id.widget_next_detail,
                    nextDetail(time, today, task)
                )
            }

            // Today's tasks (v2.0.10): prioritas Tinggi duluan seperti
            // daftar utama, lalu jam terawal (tanpa jam = 08.00, jam
            // pengingat default-nya).
            val todaySorted = dueToday.sortedWith(
                compareByDescending<Task> { it.priority }
                    .thenBy { it.dueTimeMinutes ?: 480 }
                    .thenBy { it.createdAt }
            )
            val rowIds = listOf(
                R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3, R.id.widget_row_4
            )
            val checkIds = listOf(
                R.id.widget_check_1, R.id.widget_check_2, R.id.widget_check_3, R.id.widget_check_4
            )
            val taskIds = listOf(
                R.id.widget_task_1, R.id.widget_task_2, R.id.widget_task_3, R.id.widget_task_4
            )
            val timeIds = listOf(
                R.id.widget_time_1, R.id.widget_time_2, R.id.widget_time_3, R.id.widget_time_4
            )
            rowIds.indices.forEach { index ->
                val task = todaySorted.getOrNull(index)
                if (task == null) {
                    views.setViewVisibility(rowIds[index], View.GONE)
                } else {
                    views.setViewVisibility(rowIds[index], View.VISIBLE)
                    views.setTextViewText(taskIds[index], task.title)
                    views.setTextViewText(
                        timeIds[index],
                        task.dueTimeMinutes?.let {
                            LocalTime.of(it / 60, it % 60).format(TIME_FORMAT)
                        } ?: ""
                    )
                    views.setOnClickPendingIntent(
                        checkIds[index],
                        completePendingIntent(context, task)
                    )
                    views.setOnClickPendingIntent(
                        taskIds[index],
                        openAppPendingIntent(context, REQUEST_OPEN)
                    )
                }
            }
            views.setViewVisibility(
                R.id.widget_empty,
                if (todaySorted.isEmpty()) View.VISIBLE else View.GONE
            )
            val remaining = todaySorted.size - rowIds.size
            if (remaining > 0) {
                views.setViewVisibility(R.id.widget_more, View.VISIBLE)
                views.setTextViewText(R.id.widget_more, "+$remaining tugas lagi hari ini")
            } else {
                views.setViewVisibility(R.id.widget_more, View.GONE)
            }
        } catch (_: Exception) {
            // Fallback, not invented data: say so, keep the buttons working.
            views.setTextViewText(R.id.widget_date, "")
            views.setTextViewText(R.id.widget_counts, "Buka Kadan untuk melihat tugas hari ini")
            views.setTextViewText(R.id.widget_next_label, "PENGINGAT BERIKUTNYA")
            views.setTextViewText(R.id.widget_next, "Tidak bisa membaca data")
            views.setTextViewText(R.id.widget_next_detail, "")
            listOf(
                R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3, R.id.widget_row_4
            ).forEach { views.setViewVisibility(it, View.GONE) }
            views.setViewVisibility(R.id.widget_empty, View.GONE)
            views.setViewVisibility(R.id.widget_more, View.GONE)
        }
        return views
    }

    private fun nextDetail(time: LocalDateTime, today: LocalDate, task: Task): String {
        val day = when (time.toLocalDate()) {
            today -> "Hari ini"
            today.plusDays(1) -> "Besok"
            else -> time.format(DAY_FORMAT)
        }
        return "$day · ${time.format(TIME_FORMAT)} WIB · ${task.category}"
    }

    private fun wireStaticButtons(context: Context, views: RemoteViews) {
        // Quick add: straight into the capture sheet, PR pre-selected.
        val captureIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(NotificationHelper.EXTRA_OPEN_CAPTURE, true)
            putExtra("kadan_capture_category", "PR")
        }
        views.setOnClickPendingIntent(
            R.id.widget_add,
            PendingIntent.getActivity(
                context, REQUEST_CAPTURE, captureIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        // Note: straight into the notes screen.
        val notesIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(NotificationHelper.EXTRA_OPEN_NOTES, true)
        }
        views.setOnClickPendingIntent(
            R.id.widget_note,
            PendingIntent.getActivity(
                context, REQUEST_NOTES, notesIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_open,
            openAppPendingIntent(context, REQUEST_OPEN)
        )
        views.setOnClickPendingIntent(
            R.id.widget_title,
            openAppPendingIntent(context, REQUEST_OPEN)
        )
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun completePendingIntent(context: Context, task: Task): PendingIntent {
        val intent = Intent(context, KadanWidgetProvider::class.java).apply {
            action = ACTION_COMPLETE_TASK
            // Extras are not part of PendingIntent identity, so the task
            // id also goes in the data URI to keep each check distinct.
            data = Uri.parse("kadan://widget/complete/${task.id}")
            putExtra(EXTRA_TASK_ID, task.id)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_COMPLETE_BASE + (task.id % 100_000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_COMPLETE_TASK = "com.azerostudio.kadan.action.WIDGET_COMPLETE_TASK"
        private const val EXTRA_TASK_ID = "kadan_widget_task_id"
        private const val REQUEST_CAPTURE = 710_001
        private const val REQUEST_NOTES = 710_002
        private const val REQUEST_OPEN = 710_003
        private const val REQUEST_COMPLETE_BASE = 720_000

        private val INDONESIAN: Locale = Locale.forLanguageTag("id-ID")
        private val DATE_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEE, d MMM", INDONESIAN)
        private val DAY_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEEE, d MMM", INDONESIAN)
        private val TIME_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("HH.mm", INDONESIAN)

        fun requestUpdate(context: Context) {
            // Semua widget (lama + tambahan v1.9.7) ikut refresh tiap
            // data berubah; pemanggil lama tidak perlu berubah.
            KadanWidgets.requestUpdateAll(context)
        }

        private suspend fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, KadanWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                val views = KadanWidgetProvider().buildViews(context)
                for (id in ids) manager.updateAppWidget(id, views)
            }
            KadanWidgets.requestUpdateAll(context)
        }
    }
}
