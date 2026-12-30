package com.azerostudio.kadan.widget

import com.azerostudio.kadan.ui.theme.*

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
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.notifications.NotificationHelper
import com.azerostudio.kadan.notifications.ReminderScheduler
import com.azerostudio.kadan.ui.KadanViewModel
import com.azerostudio.kadan.ui.StreakPreferences
import com.azerostudio.kadan.ui.computeStreak
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/*
 * Widget tambahan Kadan v1.9.7 — selain widget "Hari Ini" yang lama:
 * Streak, Pengingat Berikutnya (compact), Tugas Hari Ini (besar,
 * checkbox tap-selesai), Aksi Cepat, Knote Terakhir, Progress Hari
 * Ini. Semua data nyata dari Room/DataStore yang sama dengan app,
 * royal blue konsisten, resize bebas, refresh berkala 30 menit +
 * langsung tiap data berubah (KadanWidgets.requestUpdateAll dipanggil
 * dari KadanWidgetProvider.requestUpdate yang sudah dipakai di mana-mana).
 */
object KadanWidgets {
    val ALL: List<Class<out AppWidgetProvider>> = listOf(
        KadanWidgetProvider::class.java,
        StreakWidgetProvider::class.java,
        StreakWeekWidgetProvider::class.java,
        StreakCalendarWidgetProvider::class.java,
        NextReminderWidgetProvider::class.java,
        TodayTasksWidgetProvider::class.java,
        QuickActionsWidgetProvider::class.java,
        KnoteWidgetProvider::class.java,
        ProgressWidgetProvider::class.java,
        HeatmapWidgetProvider::class.java,
        FocusTimerWidgetProvider::class.java
    )

    fun requestUpdateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        for (cls in ALL) {
            val ids = manager.getAppWidgetIds(ComponentName(context, cls))
            if (ids.isNotEmpty()) {
                context.sendBroadcast(
                    Intent(context, cls).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                )
            }
        }
    }

    internal fun pixelStyle(context: Context): Boolean =
        context.getSharedPreferences("kadan_widget_settings", Context.MODE_PRIVATE)
            .getString("style", "glow") == "pixel"

    internal fun applyWidgetStyle(context: Context, views: RemoteViews, rootId: Int) {
        val pixel = pixelStyle(context)
        val palette = context.appearance(true)
        views.applyPalette(palette)
        views.setInt(rootId, "setBackgroundResource", palette.shape(if (pixel) {
            R.drawable.widget_bg_pixel
        } else R.drawable.widget_bg))
        if (pixel) {
            when (rootId) {
                R.id.wfocus_root -> views.setViewVisibility(R.id.wfocus_pixel, View.VISIBLE)
                R.id.wstreak_root -> views.setArt(context, R.id.wstreak_cat, R.drawable.widget_pixel_flame)
                R.id.wtoday_root -> views.setArt(context, R.id.wtoday_cat, R.drawable.widget_pixel_tasks)
            }
            val (labelId, label) = when (rootId) {
                R.id.widget_root -> R.id.widget_title to "KADAN"
                R.id.wtoday_root -> R.id.wtoday_title to "HARI INI"
                R.id.wstreak_root -> R.id.wstreak_head to "STREAK"
                R.id.wsweek_root -> R.id.wsweek_title to "RUTINITAS"
                R.id.wprog_root -> R.id.wprog_label to "PROGRES"
                R.id.wact_root -> R.id.wact_head to "AKSI CEPAT"
                R.id.wfocus_root -> R.id.wfocus_label to "FOKUS"
                else -> 0 to ""
            }
            if (labelId != 0) views.setTextViewText(labelId, label)
        }
    }

    internal fun activityIntent(
        context: Context, requestCode: Int, extra: String? = null,
        category: String? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            if (extra != null) putExtra(extra, true)
            if (category != null) putExtra("kadan_capture_category", category)
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun completeIntent(context: Context, task: Task): PendingIntent {
        val intent = Intent(context, KadanWidgetProvider::class.java).apply {
            action = KadanWidgetProvider.ACTION_COMPLETE_TASK
            data = Uri.parse("kadan://widget/complete/${task.id}")
            putExtra("kadan_widget_task_id", task.id)
        }
        return PendingIntent.getBroadcast(
            context, 730_000 + (task.id % 100_000).toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")
    internal val TIME_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH.mm", ID_LOCALE)
    internal val DAY_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, d MMM", ID_LOCALE)

    internal fun nextTask(tasks: List<Task>): Pair<Task, LocalDateTime>? {
        val now = LocalDateTime.now(KadanViewModel.ZONE).withSecond(0).withNano(0)
        val unfinished = tasks.filter { !it.isDone }
            .map { it to ReminderScheduler.dueReminderTime(it) }
        return unfinished.filter { (_, t) -> !t.isBefore(now) }
            .minByOrNull { (_, t) -> t }
            ?: unfinished.filter { (_, t) -> t.isBefore(now) }
                .minByOrNull { (_, t) -> t }
    }

    /*
     * Kucing Kadan di widget (v2.0.13): ekspresi mengikuti
     * keadaan nyata + jam, bukan stiker tetap. Malam = ngantuk,
     * ada yang telat = fokus, semua beres = selebrasi, selain
     * itu berganti tiap hari. Resource vector yang sama dengan
     * varian di ui/KadanCat.kt.
     */
    internal fun catResForNow(): Int {
        val now = LocalDateTime.now(KadanViewModel.ZONE)
        if (now.hour >= 22 || now.hour < 5) return R.drawable.kadan_pose_sleeping
        val rotation = listOf(
            R.drawable.kadan_pose_waving,
            R.drawable.kadan_pose_laptop,
            R.drawable.kadan_pose_thinking,
            R.drawable.kadan_pose_resting,
            R.drawable.kadan_pose_celebration,
            R.drawable.kadan_pose_reading,
            R.drawable.kadan_pose_celebration
        )
        return rotation[(now.toLocalDate().toEpochDay() % rotation.size).toInt()]
    }

    internal fun catResForSeed(seed: Long): Int {
        val all = listOf(
            R.drawable.kadan_pose_waving,
            R.drawable.kadan_pose_laptop,
            R.drawable.kadan_pose_sleeping,
            R.drawable.kadan_pose_focus,
            R.drawable.kadan_pose_celebration,
            R.drawable.kadan_pose_thinking,
            R.drawable.kadan_pose_celebration,
            R.drawable.kadan_pose_resting,
            R.drawable.kadan_pose_reading
        )
        return all[(((seed % all.size) + all.size) % all.size).toInt()]
    }

    internal fun nextDetail(time: LocalDateTime, task: Task): String {
        val today = LocalDate.now(KadanViewModel.ZONE)
        val day = when (time.toLocalDate()) {
            today -> "Hari ini"
            today.plusDays(1) -> "Besok"
            else -> time.format(DAY_FORMAT)
        }
        return "$day · ${time.format(TIME_FORMAT)} WIB · ${task.category}"
    }
}

abstract class KadanBaseWidget : AppWidgetProvider() {
    protected abstract suspend fun buildViews(context: Context): RemoteViews

    protected open val styleRootId: Int = View.NO_ID

    internal suspend fun previewViews(context: Context): RemoteViews = buildViews(context).also {
        if (styleRootId != View.NO_ID) KadanWidgets.applyWidgetStyle(context, it, styleRootId)
    }

    override fun onUpdate(
        context: Context, manager: AppWidgetManager, ids: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val views = buildViews(context)
                if (styleRootId != View.NO_ID) {
                    KadanWidgets.applyWidgetStyle(context, views, styleRootId)
                }
                for (id in ids) manager.updateAppWidget(id, views)
            } catch (_: Exception) {
                // Widget lama tetap tampil; jangan crash proses.
            } finally {
                pending.finish()
            }
        }
    }
}

/** Pengingat berikutnya, compact 2x1. */
class NextReminderWidgetProvider : KadanBaseWidget() {
    override val styleRootId = R.id.wnext_root
    override suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_next)
        views.setOnClickPendingIntent(
            R.id.wnext_root, KadanWidgets.activityIntent(context, 742_001)
        )
        views.setOnClickPendingIntent(
            R.id.wnext_add,
            KadanWidgets.activityIntent(
                context, 742_002, NotificationHelper.EXTRA_OPEN_CAPTURE, "PR"
            )
        )
        try {
            val tasks = KadanDatabase.get(context).taskDao().getAll()
            val next = KadanWidgets.nextTask(tasks)
            views.setArt(context,
                R.id.wnext_cat,
                when {
                    next == null -> R.drawable.kadan_pose_celebration
                    next.second.isBefore(
                        LocalDateTime.now(KadanViewModel.ZONE)
                    ) -> R.drawable.kadan_pose_focus
                    else -> KadanWidgets.catResForNow()
                }
            )
            if (next == null) {
                views.setTextViewText(R.id.wnext_title, "Belum ada pengingat")
                views.setTextViewText(R.id.wnext_detail, "Semua tugas beres. Santai.")
            } else {
                val (task, time) = next
                val overdue = time.isBefore(
                    LocalDateTime.now(KadanViewModel.ZONE).withSecond(0).withNano(0)
                )
                views.setTextViewText(
                    R.id.wnext_label,
                    if (overdue) "TELAT — SEGERA KERJAKAN" else "PENGINGAT BERIKUTNYA"
                )
                views.setTextViewText(R.id.wnext_title, task.title)
                views.setTextViewText(
                    R.id.wnext_detail, KadanWidgets.nextDetail(time, task)
                )
            }
        } catch (_: Exception) {
            views.setTextViewText(R.id.wnext_title, "Tidak bisa membaca data")
        }
        return views
    }
}

/** Daftar tugas hari ini besar, checkbox tap = selesai dari widget. */
class TodayTasksWidgetProvider : KadanBaseWidget() {
    override val styleRootId = R.id.wtoday_root
    override suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today)
        views.setOnClickPendingIntent(
            R.id.wtoday_title, KadanWidgets.activityIntent(context, 743_001)
        )
        views.setOnClickPendingIntent(
            R.id.wtoday_add,
            KadanWidgets.activityIntent(
                context, 743_002, NotificationHelper.EXTRA_OPEN_CAPTURE, "PR"
            )
        )
        val rowIds = listOf(
            R.id.wtoday_row_1, R.id.wtoday_row_2, R.id.wtoday_row_3,
            R.id.wtoday_row_4, R.id.wtoday_row_5, R.id.wtoday_row_6
        )
        val checkIds = listOf(
            R.id.wtoday_check_1, R.id.wtoday_check_2, R.id.wtoday_check_3,
            R.id.wtoday_check_4, R.id.wtoday_check_5, R.id.wtoday_check_6
        )
        val taskIds = listOf(
            R.id.wtoday_task_1, R.id.wtoday_task_2, R.id.wtoday_task_3,
            R.id.wtoday_task_4, R.id.wtoday_task_5, R.id.wtoday_task_6
        )
        val timeIds = listOf(
            R.id.wtoday_time_1, R.id.wtoday_time_2, R.id.wtoday_time_3,
            R.id.wtoday_time_4, R.id.wtoday_time_5, R.id.wtoday_time_6
        )
        try {
            val today = LocalDate.now(KadanViewModel.ZONE)
            val tasks = KadanDatabase.get(context).taskDao().getAll()
            // v2.0.10: sama seperti daftar utama — tanggal, lalu
            // prioritas Tinggi duluan, lalu jam (tanpa jam = 08.00).
            val due = tasks.filter { !it.isDone && it.dueDate <= today.toEpochDay() }
                .sortedWith(
                    compareBy<Task> { it.dueDate }
                        .thenByDescending { it.priority }
                        .thenBy { it.dueTimeMinutes ?: 480 }
                )
            val doneToday = tasks.count {
                it.isDone && it.dueDate == today.toEpochDay()
            }
            views.setArt(context,
                R.id.wtoday_cat,
                when {
                    due.any { it.dueDate < today.toEpochDay() } ->
                        R.drawable.kadan_pose_focus
                    due.isEmpty() -> R.drawable.kadan_pose_celebration
                    else -> KadanWidgets.catResForNow()
                }
            )
            views.setTextViewText(
                R.id.wtoday_subtitle,
                "${today.format(KadanWidgets.DAY_FORMAT)} · $doneToday selesai" +
                    if (due.any { it.dueDate < today.toEpochDay() }) {
                        " · ${due.count { it.dueDate < today.toEpochDay() }} telat"
                    } else ""
            )
            // The requested 4×2 footprint keeps two actionable rows and
            // one accurate overflow count instead of clipping six rows.
            val visibleTaskCount = 2
            rowIds.indices.forEach { i ->
                val task = if (i < visibleTaskCount) due.getOrNull(i) else null
                if (task == null) {
                    views.setViewVisibility(rowIds[i], View.GONE)
                } else {
                    views.setViewVisibility(rowIds[i], View.VISIBLE)
                    views.setTextViewText(taskIds[i], task.title)
                    views.setTextViewText(
                        timeIds[i],
                        task.dueTimeMinutes?.let {
                            LocalTime.of(it / 60, it % 60)
                                .format(KadanWidgets.TIME_FORMAT)
                        } ?: ""
                    )
                    views.setOnClickPendingIntent(
                        checkIds[i], KadanWidgets.completeIntent(context, task)
                    )
                    views.setOnClickPendingIntent(
                        taskIds[i], KadanWidgets.activityIntent(context, 743_001)
                    )
                }
            }
            views.setViewVisibility(
                R.id.wtoday_empty, if (due.isEmpty()) View.VISIBLE else View.GONE
            )
            val more = due.size - visibleTaskCount
            views.setViewVisibility(
                R.id.wtoday_more, if (more > 0) View.VISIBLE else View.GONE
            )
            if (more > 0) {
                views.setTextViewText(R.id.wtoday_more, "+$more tugas lagi")
            }
        } catch (_: Exception) {
            views.setTextViewText(R.id.wtoday_subtitle, "Tidak bisa membaca data")
            rowIds.forEach { views.setViewVisibility(it, View.GONE) }
        }
        return views
    }
}

/** Aksi cepat: tambah tugas / knote / fokus. */
class QuickActionsWidgetProvider : KadanBaseWidget() {
    override val styleRootId = R.id.wact_root
    override suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_actions)
        views.setOnClickPendingIntent(
            R.id.wact_task,
            KadanWidgets.activityIntent(
                context, 744_001, NotificationHelper.EXTRA_OPEN_CAPTURE, "PR"
            )
        )
        views.setOnClickPendingIntent(
            R.id.wact_note,
            KadanWidgets.activityIntent(
                context, 744_002, NotificationHelper.EXTRA_OPEN_NOTES
            )
        )
        views.setArt(context, R.id.wact_cat, KadanWidgets.catResForNow())
        views.setOnClickPendingIntent(
            R.id.wact_focus,
            KadanWidgets.activityIntent(
                context, 744_003, NotificationHelper.EXTRA_OPEN_FOCUS
            )
        )
        return views
    }
}

/** Knote pinned/terakhir diubah + jumlah knote. */
class KnoteWidgetProvider : KadanBaseWidget() {
    override val styleRootId = R.id.wknote_root
    override suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_knote)
        views.setOnClickPendingIntent(
            R.id.wknote_root,
            KadanWidgets.activityIntent(
                context, 745_001, NotificationHelper.EXTRA_OPEN_NOTES
            )
        )
        try {
            val notes = KadanDatabase.get(context).noteDao().getAll()
            val note = notes.firstOrNull()
            views.setArt(context,
                R.id.wknote_cat,
                if (note == null) {
                    R.drawable.kadan_pose_thinking
                } else {
                    KadanWidgets.catResForSeed(note.id)
                }
            )
            if (note == null) {
                views.setTextViewText(R.id.wknote_title, "Belum ada knote")
                views.setTextViewText(
                    R.id.wknote_body, "Tap buat bikin knote pertamamu."
                )
                views.setTextViewText(R.id.wknote_meta, "KNOTE")
            } else {
                views.setTextViewText(
                    R.id.wknote_meta,
                    (if (note.pinned) "KNOTE PINNED" else "KNOTE TERAKHIR") +
                        " · ${notes.size} knote"
                )
                views.setTextViewText(R.id.wknote_title, note.title)
                val snippet = note.body
                    .replace(Regex("[#>*`_\\[\\]]"), "")
                    .replace(Regex("\\s+"), " ").trim()
                views.setTextViewText(
                    R.id.wknote_body,
                    snippet.ifEmpty { "(knote kosong)" }.take(140)
                )
            }
        } catch (_: Exception) {
            views.setTextViewText(R.id.wknote_title, "Tidak bisa membaca data")
        }
        return views
    }
}

/** Progress hari ini: bar + persen + sisa tugas. */
class ProgressWidgetProvider : KadanBaseWidget() {
    override val styleRootId = R.id.wprog_root
    override suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_progress)
        views.setOnClickPendingIntent(
            R.id.wprog_root, KadanWidgets.activityIntent(context, 746_001)
        )
        try {
            val today = LocalDate.now(KadanViewModel.ZONE).toEpochDay()
            val allTasks = KadanDatabase.get(context).taskDao().getAll()
            val tasks = allTasks.filter { it.dueDate == today }
            val done = tasks.count { it.isDone }
            val total = tasks.size
            val pct = if (total == 0) 0 else done * 100 / total
            val streak = computeStreak(allTasks, StreakPreferences.flow(context).first())
            val noteCount = KadanDatabase.get(context).noteDao().getAll().size
            views.setArt(context,
                R.id.wprog_cat,
                when {
                    total > 0 && done == total ->
                        R.drawable.kadan_pose_celebration
                    total > 0 && done == 0 -> R.drawable.kadan_pose_focus
                    else -> KadanWidgets.catResForNow()
                }
            )
            views.setTextViewText(R.id.wprog_pct, "$pct%")
            views.setProgressBar(R.id.wprog_bar, 100, pct, false)
            views.setTextViewText(R.id.wprog_total, total.toString())
            views.setTextViewText(R.id.wprog_done, done.toString())
            views.setTextViewText(R.id.wprog_streak, streak.current.toString())
            views.setTextViewText(R.id.wprog_notes, noteCount.toString())
            views.setTextViewText(
                R.id.wprog_detail,
                when {
                    total == 0 -> "Tidak ada tugas hari ini. Santai."
                    done == total -> "Semua $total tugas hari ini selesai."
                    else -> "$done dari $total tugas selesai · " +
                        "sisa ${total - done}"
                }
            )
        } catch (_: Exception) {
            views.setTextViewText(R.id.wprog_detail, "Tidak bisa membaca data")
            views.setTextViewText(R.id.wprog_total, "—")
            views.setTextViewText(R.id.wprog_done, "—")
            views.setTextViewText(R.id.wprog_streak, "—")
            views.setTextViewText(R.id.wprog_notes, "—")
        }
        return views
    }
}
