package com.azerostudio.kadan.widget

import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.azerostudio.kadan.R
import com.azerostudio.kadan.ui.theme.Appearance
import com.azerostudio.kadan.ui.theme.appearance

internal fun Appearance.shape(id: Int): Int {
    if (!mono && !light) return id
    return when (id) {
        R.drawable.widget_bg -> if (mono) R.drawable.silver_widget_bg else R.drawable.light_widget_bg
        R.drawable.widget_bg_pixel -> if (mono) R.drawable.silver_widget_bg_pixel else R.drawable.light_widget_bg_pixel
        R.drawable.widget_button_bg -> if (mono) R.drawable.silver_widget_button_bg else R.drawable.light_widget_button_bg
        R.drawable.widget_button_ghost_bg -> if (mono) R.drawable.silver_widget_button_ghost_bg else R.drawable.light_widget_button_ghost_bg
        R.drawable.widget_card_bg -> if (mono) R.drawable.silver_widget_card_bg else R.drawable.light_widget_card_bg
        R.drawable.widget_cell_done -> if (mono) R.drawable.silver_widget_cell_done else R.drawable.light_widget_cell_done
        R.drawable.widget_cell_frozen -> if (mono) R.drawable.silver_widget_cell_frozen else R.drawable.light_widget_cell_frozen
        R.drawable.widget_cell_missed -> if (mono) R.drawable.silver_widget_cell_missed else R.drawable.light_widget_cell_missed
        R.drawable.widget_cell_today -> if (mono) R.drawable.silver_widget_cell_today else R.drawable.light_widget_cell_today
        R.drawable.widget_check_bg -> if (mono) R.drawable.silver_widget_check_bg else R.drawable.light_widget_check_bg
        R.drawable.widget_dot_done -> if (mono) R.drawable.silver_widget_dot_done else R.drawable.light_widget_dot_done
        R.drawable.widget_dot_frozen -> if (mono) R.drawable.silver_widget_dot_frozen else R.drawable.light_widget_dot_frozen
        R.drawable.widget_dot_missed -> if (mono) R.drawable.silver_widget_dot_missed else R.drawable.light_widget_dot_missed
        R.drawable.widget_dot_today -> if (mono) R.drawable.silver_widget_dot_today else R.drawable.light_widget_dot_today
        else -> id
    }
}

// RemoteViews may be reapplied to the previous layout. Always reset colors
// and backgrounds, even when switching back to Ember Dark.
internal fun RemoteViews.applyPalette(p: Appearance) {
    fun text(color: Int, vararg ids: Int) = ids.forEach { setTextColor(it, color) }
    fun background(drawable: Int, vararg ids: Int) = ids.forEach { setInt(it, "setBackgroundResource", p.shape(drawable)) }
    when (layoutId) {
        R.layout.widget_actions -> {
            text(p.AccentSoft.toArgb(), R.id.wact_head)
            background(R.drawable.widget_button_bg, R.id.wact_task)
            setInt(R.id.widget_actions_part_1, "setColorFilter", p.OnAccent.toArgb())
            setInt(R.id.widget_actions_part_3, "setColorFilter", p.Accent.toArgb())
            setInt(R.id.widget_actions_part_5, "setColorFilter", p.Accent.toArgb())
            text(p.OnAccent.toArgb(), R.id.widget_actions_part_2)
            text(p.TextPrimary.toArgb(), R.id.widget_actions_part_4, R.id.widget_actions_part_6)
            background(R.drawable.widget_button_ghost_bg, R.id.wact_note, R.id.wact_focus)
        }
        R.layout.widget_focus_timer -> {
            setInt(R.id.wfocus_pixel, "setColorFilter", p.Accent.toArgb())
            text(p.AccentSoft.toArgb(), R.id.wfocus_label)
            text(p.TextSecondary.toArgb(), R.id.wfocus_status)
        }
        R.layout.widget_heatmap -> {
            setInt(R.id.widget_heatmap_part_1, "setColorFilter", p.Accent.toArgb())
            text(p.TextPrimary.toArgb(), R.id.wheat_streak)
            text(p.TextSecondary.toArgb(), R.id.wheat_today)
        }
        R.layout.widget_kadan -> {
            text(p.TextPrimary.toArgb(), R.id.widget_title, R.id.widget_next, R.id.widget_task_1, R.id.widget_task_2, R.id.widget_task_3, R.id.widget_task_4, R.id.widget_note, R.id.widget_open)
            text(p.AccentSoft.toArgb(), R.id.widget_date, R.id.widget_next_label, R.id.widget_kadan_part_2, R.id.widget_time_1, R.id.widget_time_2, R.id.widget_time_3, R.id.widget_time_4, R.id.widget_more)
            text(p.TextSecondary.toArgb(), R.id.widget_counts, R.id.widget_next_detail, R.id.widget_empty)
            background(R.drawable.widget_card_bg, R.id.widget_kadan_part_1)
            background(R.drawable.widget_check_bg, R.id.widget_check_1, R.id.widget_check_2, R.id.widget_check_3, R.id.widget_check_4)
            setInt(R.id.widget_check_1, "setColorFilter", p.Accent.toArgb())
            setInt(R.id.widget_check_2, "setColorFilter", p.Accent.toArgb())
            setInt(R.id.widget_check_3, "setColorFilter", p.Accent.toArgb())
            setInt(R.id.widget_check_4, "setColorFilter", p.Accent.toArgb())
            text(p.OnAccent.toArgb(), R.id.widget_add)
            background(R.drawable.widget_button_bg, R.id.widget_add)
            background(R.drawable.widget_button_ghost_bg, R.id.widget_note, R.id.widget_open)
        }
        R.layout.widget_knote -> {
            text(p.AccentSoft.toArgb(), R.id.wknote_meta)
            text(p.TextPrimary.toArgb(), R.id.wknote_title)
            text(p.TextSecondary.toArgb(), R.id.wknote_body)
        }
        R.layout.widget_next -> {
            text(p.AccentSoft.toArgb(), R.id.wnext_label)
            text(p.TextPrimary.toArgb(), R.id.wnext_title)
            text(p.TextSecondary.toArgb(), R.id.wnext_detail)
            text(p.OnAccent.toArgb(), R.id.wnext_add)
            background(R.drawable.widget_button_bg, R.id.wnext_add)
        }
        R.layout.widget_progress -> {
            text(p.AccentSoft.toArgb(), R.id.wprog_label, R.id.wprog_streak)
            text(p.TextPrimary.toArgb(), R.id.wprog_pct, R.id.wprog_total, R.id.wprog_done, R.id.wprog_notes)
            text(p.TextSecondary.toArgb(), R.id.wprog_detail, R.id.widget_progress_part_1, R.id.widget_progress_part_2, R.id.widget_progress_part_3, R.id.widget_progress_part_4)
        }
        R.layout.widget_streak -> {
            text(p.AccentSoft.toArgb(), R.id.wstreak_head)
            setInt(R.id.widget_streak_part_1, "setColorFilter", p.Accent.toArgb())
            text(p.TextPrimary.toArgb(), R.id.wstreak_days, R.id.wstreak_label)
            text(p.TextSecondary.toArgb(), R.id.wstreak_detail)
            text(p.OnAccent.toArgb(), R.id.wstreak_check)
            background(R.drawable.widget_button_bg, R.id.wstreak_check)
        }
        R.layout.widget_streak_cal_cell -> {
            text(p.TextPrimary.toArgb(), R.id.wcalcell)
        }
        R.layout.widget_streak_calendar -> {
            text(p.TextPrimary.toArgb(), R.id.wscal_month, R.id.wscal_days)
            text(p.TextSecondary.toArgb(), R.id.wscal_detail)
            setInt(R.id.widget_streak_calendar_part_1, "setColorFilter", p.Accent.toArgb())
            text(p.AccentSoft.toArgb(), R.id.widget_streak_calendar_part_2)
            text(p.OnAccent.toArgb(), R.id.wscal_check)
            background(R.drawable.widget_button_bg, R.id.wscal_check)
        }
        R.layout.widget_streak_dot -> {
            text(p.OnAccent.toArgb(), R.id.wdot)
        }
        R.layout.widget_streak_week -> {
            text(p.TextPrimary.toArgb(), R.id.wsweek_title, R.id.wsweek_days)
            setInt(R.id.widget_streak_week_part_1, "setColorFilter", p.Accent.toArgb())
            text(p.TextSecondary.toArgb(), R.id.wsweek_empty)
        }
        R.layout.widget_streak_week_row -> {
            background(R.drawable.widget_check_bg, R.id.wsweek_check)
            setInt(R.id.wsweek_check, "setColorFilter", p.Accent.toArgb())
            text(p.TextPrimary.toArgb(), R.id.wsweek_name)
        }
        R.layout.widget_today -> {
            text(p.TextPrimary.toArgb(), R.id.wtoday_title, R.id.wtoday_task_1, R.id.wtoday_task_2, R.id.wtoday_task_3, R.id.wtoday_task_4, R.id.wtoday_task_5, R.id.wtoday_task_6)
            background(R.drawable.widget_button_bg, R.id.wtoday_add)
            text(p.OnAccent.toArgb(), R.id.wtoday_add)
            text(p.TextSecondary.toArgb(), R.id.wtoday_subtitle, R.id.wtoday_empty)
            background(R.drawable.widget_check_bg, R.id.wtoday_check_1, R.id.wtoday_check_2, R.id.wtoday_check_3, R.id.wtoday_check_4, R.id.wtoday_check_5, R.id.wtoday_check_6)
            setInt(R.id.wtoday_check_1, "setColorFilter", p.Accent.toArgb())
            setInt(R.id.wtoday_check_2, "setColorFilter", p.Accent.toArgb())
            setInt(R.id.wtoday_check_3, "setColorFilter", p.Accent.toArgb())
            setInt(R.id.wtoday_check_4, "setColorFilter", p.Accent.toArgb())
            setInt(R.id.wtoday_check_5, "setColorFilter", p.Accent.toArgb())
            setInt(R.id.wtoday_check_6, "setColorFilter", p.Accent.toArgb())
            text(p.AccentSoft.toArgb(), R.id.wtoday_time_1, R.id.wtoday_time_2, R.id.wtoday_time_3, R.id.wtoday_time_4, R.id.wtoday_time_5, R.id.wtoday_time_6, R.id.wtoday_more)
        }
    }
}

// RemoteViews has no ColorMatrix action. Rasterize only the small mascot,
// preserving tonal detail and alpha instead of tinting its entire silhouette.
internal fun RemoteViews.setArt(context: android.content.Context, id: Int, resource: Int) {
    if (!context.appearance(true).mono) {
        setImageViewResource(id, resource)
        return
    }
    val drawable = context.getDrawable(resource)?.mutate() ?: return
    val edge = 128
    val scale = edge.toFloat() / maxOf(drawable.intrinsicWidth, drawable.intrinsicHeight, 1)
    val w = (drawable.intrinsicWidth * scale).toInt().coerceAtLeast(1)
    val h = (drawable.intrinsicHeight * scale).toInt().coerceAtLeast(1)
    val bitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, w, h)
    drawable.colorFilter = android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix().apply { setSaturation(0f) })
    drawable.draw(android.graphics.Canvas(bitmap))
    setImageViewBitmap(id, bitmap)
}
