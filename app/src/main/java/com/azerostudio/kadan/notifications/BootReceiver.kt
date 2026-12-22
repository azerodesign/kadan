package com.azerostudio.kadan.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.widget.KadanWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/*
 * Alarms do not survive a reboot. After BOOT_COMPLETED this receiver
 * re-schedules every not-done task's due reminder and re-seeds the
 * weekday PR nudge chain. Without this, a single reboot would silently
 * delete every reminder — the worst failure mode for a reminder app.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> Unit
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED ->
                if (!ReminderScheduler.canScheduleExactAlarms(context)) return
            else -> return
        }
        FocusSessions.get(context).restoreEndAlarm()
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val tasks = KadanDatabase.get(context).taskDao().getAll()
                for (task in tasks) {
                    ReminderScheduler.scheduleDue(context, task)
                }
                // v2.0.0: pengingat knote juga hidup lagi habis reboot.
                for (note in KadanDatabase.get(context).noteDao().getAll()) {
                    ReminderScheduler.scheduleNoteReminder(context, note)
                }
                ReminderScheduler.schedulePrNudge(context)
                KadanWidgetProvider.requestUpdate(context)
            } finally {
                pending.finish()
            }
        }
    }
}
