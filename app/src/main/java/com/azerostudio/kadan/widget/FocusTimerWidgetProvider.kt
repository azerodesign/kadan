package com.azerostudio.kadan.widget

import android.app.PendingIntent
import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import com.azerostudio.kadan.R
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.focus.countdownLabel
import com.azerostudio.kadan.focus.focusActivityIntent

/** A real session glance sourced from the same persisted focus service state. */
class FocusTimerWidgetProvider : KadanBaseWidget() {
    override val styleRootId = R.id.wfocus_root

    override suspend fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_focus_timer)
        views.setOnClickPendingIntent(
            R.id.wfocus_root,
            PendingIntent.getActivity(
                context,
                749_001,
                focusActivityIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        val session = FocusSessions.get(context).session.value
        val remaining = session?.secondsRemaining() ?: 0
        if (session == null || remaining <= 0) {
            views.setTextViewText(R.id.wfocus_label, "⌛ FOKUS SIAP")
            views.setTextViewText(R.id.wfocus_timer, "⌛ 00:00")
            views.setTextViewText(R.id.wfocus_status, "Buka Fokus untuk memilih durasi")
        } else {
            val icon = if (KadanWidgets.pixelStyle(context)) "⌛ " else ""
            views.setTextViewText(R.id.wfocus_label, "SESI FOKUS BERJALAN")
            views.setChronometer(
                R.id.wfocus_timer,
                SystemClock.elapsedRealtime() + remaining * 1_000L,
                if (KadanWidgets.pixelStyle(context)) "⌛ %s" else "%s",
                !session.isPaused
            )
            views.setChronometerCountDown(R.id.wfocus_timer, true)
            if (session.isPaused) {
                views.setTextViewText(R.id.wfocus_timer, "$icon${countdownLabel(remaining)}")
            }
            views.setTextViewText(
                R.id.wfocus_status,
                if (session.isPaused) "Dijeda · ketuk untuk kembali ke Fokus"
                else "Berjalan · data sesi tersimpan di perangkat"
            )
        }
        if (KadanWidgets.pixelStyle(context)) {
            views.setTextViewText(R.id.wfocus_label, "PIXEL // FOCUS")
        }
        return views
    }
}
