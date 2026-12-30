package com.azerostudio.kadan.widget

import com.azerostudio.kadan.ui.theme.*

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.data.rollNextOccurrence
import com.azerostudio.kadan.notifications.ReminderScheduler
import com.azerostudio.kadan.ui.KadanViewModel
import com.azerostudio.kadan.ui.StreakInfo
import com.azerostudio.kadan.ui.StreakPreferences
import com.azerostudio.kadan.ui.computeStreak
import com.azerostudio.kadan.ui.theme.EmberFrozen
import com.azerostudio.kadan.ui.theme.EmberHeatArgb
import com.azerostudio.kadan.ui.theme.EmberTokens
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/*
 * Widget streak Kadan (v2.1.0, roadmap item 10):
 *  - 2x2 Streak: api + angka hari + kucing, grid kontribusi
 *    28 hari terakhir (nyala oranye = beres, biru pucat = freeze,
 *    redup = bolong, ring oranye = hari ini), tombol
 *    "Centang hari ini".
 *  - 4x2 Streak Mingguan: checklist rutinitas (tugas berulang)
 *    minggu ini Sen-Min, lingkaran hari per rutinitas, centang
 *    rutinitas yang jatuh tempo hari ini langsung dari widget.
 *  - 4x4 Streak Kalender: kalender bulan ini, tanggal beres
 *    lingkaran penuh oranye, freeze biru pucat, hari ini ring.
 *
 * Data dari ledger streak yang sama dengan kartu streak di app
 * (StreakPreferences + computeStreak), bukan angka karangan.
 * "Centang hari ini" menyelesaikan tugas jatuh tempo teratas
 * (prioritas tinggi dulu) kalau ada; kalau tidak ada tugas,
 * hari ini dicatat ke ledger sebagai check-in manual — persis
 * yang dijanjikan tombolnya. Kucing ikut keadaan streak.
 */

internal suspend fun loadStreak(context: Context): Pair<List<Task>, StreakInfo> {
    val tasks = KadanDatabase.get(context).taskDao().getAll()
    val prefs = StreakPreferences.flow(context).first()
    return tasks to computeStreak(tasks, prefs)
}

internal fun streakCatRes(info: StreakInfo): Int = when {
    info.current >= 7 -> R.drawable.kadan_pose_celebration
    info.current >= 1 -> R.drawable.kadan_pose_waving
    else -> KadanWidgets.catResForNow()
}

internal fun checkTodayIntent(context: Context, requestCode: Int): PendingIntent {
    val intent = Intent(context, StreakWidgetProvider::class.java).apply {
        action = StreakWidgetProvider.ACTION_CHECK_TODAY
        data = Uri.parse("kadan://widget/streak/check-today")
    }
    return PendingIntent.getBroadcast(
        context, requestCode, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/** 2x2: grid kontribusi 28 hari + centang hari ini. */
class StreakWidgetProvider : KadanBaseWidget() {
    override val styleRootId = R.id.wstreak_root

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_CHECK_TODAY) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    checkToday(context)
                    KadanWidgets.requestUpdateAll(context)
                } catch (_: Exception) {
                    // Widget tetap tampil; jangan crash proses.
                } finally {
                    pending.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    override suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_streak)
        views.setOnClickPendingIntent(
            R.id.wstreak_head, KadanWidgets.activityIntent(context, 741_001)
        )
        views.setOnClickPendingIntent(
            R.id.wstreak_check, checkTodayIntent(context, 741_002)
        )
        try {
            val (_, info) = loadStreak(context)
            val today = LocalDate.now(KadanViewModel.ZONE)
            val height = (context as? WidgetContext)?.height ?: 160
            val milestone = StreakFlameTier.next(info.current)?.minDays
            views.setViewVisibility(R.id.wstreak_head, if(height < 144) android.view.View.GONE else android.view.View.VISIBLE)
            views.setViewVisibility(R.id.wstreak_grid, if(height < 112) android.view.View.GONE else android.view.View.VISIBLE)
            views.setTextViewText(R.id.wstreak_days, "${info.current}")
            views.setViewVisibility(R.id.wstreak_cat, if(height < 210) android.view.View.GONE else android.view.View.VISIBLE)
            views.setViewVisibility(R.id.wstreak_detail, if(height < 165) android.view.View.GONE else android.view.View.VISIBLE)
            views.setTextViewText(
                R.id.wstreak_label,
                if (height < 165 && milestone != null) "hari · target $milestone" else "hari streak"
            )
            views.setTextViewText(
                R.id.wstreak_detail,
                (milestone?.let { "Target $it · " } ?: "") + "Rekor ${info.best} · Freeze ${info.freezeStock}" +
                    if (info.todayRecorded) " · hari ini beres" else ""
            )
            views.setTextViewText(
                R.id.wstreak_check,
                if (info.todayRecorded) "✓ Hari ini sudah beres"
                else "✓ Centang hari ini"
            )
            views.setArt(context, R.id.wstreak_cat, streakCatRes(info))
            views.setImageViewResource(R.id.widget_streak_part_1, if (KadanWidgets.pixelStyle(context)) R.drawable.widget_pixel_flame else R.drawable.fa_flame_solid)
            // Grid 7x4: 27 hari lalu .. hari ini.
            views.removeAllViews(R.id.wstreak_grid)
            for (row in (if(height < 185) 3 else if(height < 230) 2 else 0) until 4) {
                val rowViews = RemoteViews(
                    context.packageName, R.layout.widget_streak_row
                )
                for (col in 0 until 7) {
                    val date = today.minusDays((27 - (row * 7 + col)).toLong())
                    val epoch = date.toEpochDay()
                    val cell = RemoteViews(
                        context.packageName, R.layout.widget_streak_cell
                    )
                    cell.setInt(
                        R.id.wcell, "setBackgroundResource",
                        when {
                            epoch in info.doneDays -> context.appearance(true).shape(R.drawable.widget_cell_done)
                            epoch in info.frozenDaySet ->
                                context.appearance(true).shape(R.drawable.widget_cell_frozen)
                            date == today -> context.appearance(true).shape(R.drawable.widget_cell_today)
                            else -> context.appearance(true).shape(R.drawable.widget_cell_missed)
                        }
                    )
                    rowViews.addView(R.id.wrow, cell)
                }
                views.addView(R.id.wstreak_grid, rowViews)
            }
        } catch (_: Exception) {
            views.setTextViewText(R.id.wstreak_days, "–")
            views.setTextViewText(R.id.wstreak_detail, "Buka Kadan buat lihat streak")
        }
        return views
    }

    companion object {
        const val ACTION_CHECK_TODAY =
            "com.azerostudio.kadan.action.WIDGET_STREAK_CHECK_TODAY"

        /**
         * Centang hari ini dari widget: selesaikan tugas jatuh
         * tempo teratas (tanggal, prioritas tinggi, jam) supaya
         * streak tercatat dari tugas nyata; kalau tidak ada tugas
         * terbuka yang jatuh tempo, catat check-in manual ke
         * ledger. Hari yang sudah tercatat tidak diutak-atik.
         */
        internal suspend fun checkToday(context: Context) {
            val dao = KadanDatabase.get(context).taskDao()
            val today = LocalDate.now(KadanViewModel.ZONE)
            val prefs = StreakPreferences.flow(context).first()
            val tasks = dao.getAll()
            if (computeStreak(tasks, prefs, today).todayRecorded) return
            val top = tasks
                .filter { !it.isDone && it.dueDate <= today.toEpochDay() }
                .sortedWith(
                    compareBy<Task> { it.dueDate }
                        .thenByDescending { it.priority }
                        .thenBy { it.dueTimeMinutes ?: 480 }
                )
                .firstOrNull()
            if (top == null) {
                StreakPreferences.recordCompletion(context)
                return
            }
            dao.update(
                top.copy(isDone = true, completedAt = System.currentTimeMillis())
            )
            StreakPreferences.recordCompletion(context)
            ReminderScheduler.cancelDue(context, top.id)
            rollNextOccurrence(dao, top, today.toEpochDay()) { next ->
                ReminderScheduler.scheduleDue(context, next)
            }
        }
    }
}

/** 4x2: checklist rutinitas minggu ini. */
class StreakWeekWidgetProvider : KadanBaseWidget() {
    override val styleRootId = R.id.wsweek_root
    override suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_streak_week)
        views.setOnClickPendingIntent(
            R.id.wsweek_title, KadanWidgets.activityIntent(context, 747_001)
        )
        try {
            val (tasks, info) = loadStreak(context)
            val today = LocalDate.now(KadanViewModel.ZONE)
            val monday = today.with(DayOfWeek.MONDAY)
            views.setTextViewText(R.id.wsweek_days, "${info.current} hari")
            views.setArt(context, R.id.wsweek_cat, streakCatRes(info))

            // Rutinitas = tugas berulang; satu baris per judul,
            // kemunculan terbuka terdekat yang mewakili.
            val routines = tasks.filter { it.recurrence.isNotEmpty() }
                .groupBy { it.title.lowercase() to it.recurrence }
                .values
                .map { group ->
                    group.filter { !it.isDone }
                        .minByOrNull { it.dueDate }
                        ?: group.maxByOrNull { it.dueDate }!!
                }
                .sortedWith(
                    compareByDescending<Task> { it.priority }
                        .thenBy { it.dueDate }
                )
                .take(3)

            views.removeAllViews(R.id.wsweek_rows)
            if (routines.isEmpty()) {
                views.setViewVisibility(R.id.wsweek_empty, View.VISIBLE)
                views.setTextViewText(
                    R.id.wsweek_empty,
                    "Belum ada rutinitas. Bikin tugas dengan Ulangi " +
                        "harian/mingguan, checklist-nya muncul di sini. " +
                        "Streak sekarang ${info.current} hari."
                )
            } else {
                views.setViewVisibility(R.id.wsweek_empty, View.GONE)
                for (routine in routines) {
                    val row = RemoteViews(
                        context.packageName, R.layout.widget_streak_week_row
                    ).apply { applyPalette(context.appearance(true)) }
                    row.setTextViewText(R.id.wsweek_name, routine.title)
                    val dueToday = !routine.isDone &&
                        routine.dueDate <= today.toEpochDay()
                    row.setOnClickPendingIntent(
                        R.id.wsweek_check,
                        if (dueToday) {
                            KadanWidgets.completeIntent(context, routine)
                        } else {
                            KadanWidgets.activityIntent(context, 747_001)
                        }
                    )
                    row.setInt(
                        R.id.wsweek_check, "setColorFilter",
                        if (dueToday) context.appearance(true).Accent.toArgb()
                        else context.appearance(true).AccentSoft.toArgb()
                    )
                    // Lingkaran Sen-Min: penuh = rutinitas ini
                    // selesai hari itu, ring oranye = hari ini,
                    // redup = belum/bukan jadwalnya.
                    val doneDays = tasks.filter {
                        it.title.equals(routine.title, ignoreCase = true) &&
                            it.recurrence == routine.recurrence &&
                            it.completedAt > 0
                    }.map {
                        Instant.ofEpochMilli(it.completedAt)
                            .atZone(KadanViewModel.ZONE).toLocalDate()
                    }.toSet()
                    for (offset in 0 until 7) {
                        val date = monday.plusDays(offset.toLong())
                        val dot = RemoteViews(
                            context.packageName, R.layout.widget_streak_dot
                        )
                        dot.setInt(
                            R.id.wdot, "setBackgroundResource",
                            when {
                                date in doneDays -> context.appearance(true).shape(R.drawable.widget_dot_done)
                                date == today -> context.appearance(true).shape(R.drawable.widget_dot_today)
                                else -> context.appearance(true).shape(R.drawable.widget_dot_missed)
                            }
                        )
                        if (date in doneDays) {
                            dot.setTextViewText(R.id.wdot, "✓")
                        }
                        row.addView(R.id.wsweek_dots, dot)
                    }
                    views.addView(R.id.wsweek_rows, row)
                }
            }
        } catch (_: Exception) {
            views.setViewVisibility(R.id.wsweek_empty, View.VISIBLE)
            views.setTextViewText(
                R.id.wsweek_empty, "Tidak bisa membaca data streak"
            )
        }
        return views
    }
}

/** 4x4: kalender streak bulan ini. */
class StreakCalendarWidgetProvider : KadanBaseWidget() {
    override val styleRootId = R.id.wscal_root
    override suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(
            context.packageName, R.layout.widget_streak_calendar
        )
        views.setOnClickPendingIntent(
            R.id.wscal_month, KadanWidgets.activityIntent(context, 748_001)
        )
        views.setOnClickPendingIntent(
            R.id.wscal_check, checkTodayIntent(context, 748_002)
        )
        try {
            val (_, info) = loadStreak(context)
            val today = LocalDate.now(KadanViewModel.ZONE)
            val month = YearMonth.from(today)
            views.setTextViewText(
                R.id.wscal_month,
                month.format(
                    DateTimeFormatter.ofPattern(
                        "MMMM yyyy", KadanWidgets.ID_LOCALE
                    )
                ).replaceFirstChar { it.uppercaseChar() }
            )
            views.setTextViewText(R.id.wscal_days, "${info.current}")
            val doneThisMonth = info.doneDays.count {
                YearMonth.from(LocalDate.ofEpochDay(it)) == month
            }
            views.setTextViewText(
                R.id.wscal_detail,
                "$doneThisMonth hari beres bulan ini · rekor ${info.best} hari"
            )
            views.setTextViewText(
                R.id.wscal_check,
                if (info.todayRecorded) "✓ Hari ini sudah beres"
                else "✓ Centang hari ini"
            )
            views.setArt(context, R.id.wscal_cat, streakCatRes(info))

            views.removeAllViews(R.id.wscal_grid)
            val first = month.atDay(1)
            val lead = first.dayOfWeek.value - 1 // Senin = 0
            val cells = lead + month.lengthOfMonth()
            val rows = (cells + 6) / 7
            for (row in 0 until rows) {
                val rowViews = RemoteViews(
                    context.packageName, R.layout.widget_streak_row
                )
                for (col in 0 until 7) {
                    val dayNumber = row * 7 + col - lead + 1
                    val cell = RemoteViews(
                        context.packageName, R.layout.widget_streak_cal_cell
                    )
                    if (dayNumber in 1..month.lengthOfMonth()) {
                        val date = month.atDay(dayNumber)
                        val epoch = date.toEpochDay()
                        cell.setTextViewText(R.id.wcalcell, "$dayNumber")
                        cell.setInt(
                            R.id.wcalcell, "setBackgroundResource",
                            when {
                                epoch in info.doneDays ->
                                    context.appearance(true).shape(R.drawable.widget_dot_done)
                                epoch in info.frozenDaySet ->
                                    context.appearance(true).shape(R.drawable.widget_dot_frozen)
                                date == today -> context.appearance(true).shape(R.drawable.widget_dot_today)
                                else -> 0
                            }
                        )
                        cell.setTextColor(
                            R.id.wcalcell,
                            when {
                                epoch in info.doneDays ||
                                    epoch in info.frozenDaySet ->
                                    context.appearance(true).OnAccent.toArgb()
                                date == today -> context.appearance(true).Accent.toArgb()
                                date.isAfter(today) -> context.appearance(true).AccentSoft.toArgb()
                                else -> context.appearance(true).TextPrimary.toArgb()
                            }
                        )
                    }
                    rowViews.addView(R.id.wrow, cell)
                }
                views.addView(R.id.wscal_grid, rowViews)
            }
        } catch (_: Exception) {
            views.setTextViewText(
                R.id.wscal_detail, "Tidak bisa membaca data streak"
            )
        }
        return views
    }
}

/**
 * Widget heatmap kontribusi 4x2 (v3.2.2, resize bebas): streak
 * aktif + api statis + heatmap 22 minggu data asli (bitmap Canvas,
 * skala warna Ember spec) + ringkasan hari ini. Ketuk membuka
 * halaman Streaks. Refresh: updatePeriod 30 menit (ganti hari
 * tertangkap) + requestUpdateAll tiap tugas selesai/berubah.
 */
class HeatmapWidgetProvider : KadanBaseWidget() {
    override val styleRootId = R.id.wheat_root
    override suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_heatmap)
        views.setOnClickPendingIntent(
            R.id.wheat_root,
            KadanWidgets.activityIntent(
                context, 741_101,
                com.azerostudio.kadan.notifications.NotificationHelper.EXTRA_OPEN_STREAKS
            )
        )
        try {
            val tasks = KadanDatabase.get(context).taskDao().getAll()
            val prefs = StreakPreferences.flow(context).first()
            val info = computeStreak(tasks, prefs)
            val counts = com.azerostudio.kadan.ui.activityCounts(tasks, prefs)
            val today = LocalDate.now(KadanViewModel.ZONE)
            views.setTextViewText(R.id.wheat_streak, "${info.current} hari streak")
            views.setTextViewText(
                R.id.wheat_today,
                when {
                    info.doneToday > 0 -> "Hari ini ${info.doneToday} tugas selesai"
                    info.todayRecorded -> "Hari ini sudah tercatat"
                    info.current > 0 -> "Selesaikan 1 tugas hari ini"
                    else -> "Mulai streak hari ini"
                }
            )
            views.setImageViewBitmap(
                R.id.wheat_map,
                drawHeatmapBitmap(context, today, counts, info.frozenDaySet)
            )
        } catch (_: Exception) {
            views.setTextViewText(R.id.wheat_today, "Data belum bisa dibaca")
        }
        return views
    }

    private fun drawHeatmapBitmap(
        context: Context,
        today: LocalDate,
        counts: Map<Long, Int>,
        frozenDays: Set<Long>
    ): android.graphics.Bitmap {
        val weeks = com.azerostudio.kadan.ui.heatmapWeeks(today, 22)
        val cell = 22
        val gap = 5
        val width = weeks.size * (cell + gap) - gap
        val height = 7 * (cell + gap) - gap
        val bitmap = android.graphics.Bitmap.createBitmap(
            width, height, android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val palette = context.appearance(true)
        val colors = palette.heat.map { it.toArgb() }
        val rect = android.graphics.RectF()
        weeks.forEachIndexed { weekIndex, week ->
            week.forEachIndexed { dayIndex, date ->
                val epoch = date.toEpochDay()
                val count = counts[epoch] ?: 0
                paint.style = android.graphics.Paint.Style.FILL
                paint.color = when {
                    date.isAfter(today) -> 0x00000000
                    epoch in frozenDays && count == 0 -> if (palette.mono) android.graphics.Color.GRAY else EmberFrozen.toArgb()
                    else -> colors[com.azerostudio.kadan.ui.heatLevel(count)]
                }
                val left = weekIndex * (cell + gap).toFloat()
                val top = dayIndex * (cell + gap).toFloat()
                rect.set(left, top, left + cell, top + cell)
                canvas.drawRoundRect(rect, 5f, 5f, paint)
                if (date == today) {
                    paint.style = android.graphics.Paint.Style.STROKE
                    paint.strokeWidth = 2.5f
                    paint.color = context.appearance(true).Accent.toArgb()
                    canvas.drawRoundRect(rect, 5f, 5f, paint)
                }
            }
        }
        return bitmap
    }
}
