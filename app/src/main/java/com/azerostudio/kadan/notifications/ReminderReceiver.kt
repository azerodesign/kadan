package com.azerostudio.kadan.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/*
 * Fires when a due-task alarm goes off.
 * It re-checks the database before showing anything: if the task was
 * deleted or marked done between scheduling and firing, no stale
 * notification is shown. That check is why this receiver uses goAsync()
 * with a coroutine instead of blocking the main thread.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("task_id", -1L)
        if (taskId == -1L) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = KadanDatabase.get(context).taskDao().getById(taskId)
                if (task != null && !task.isDone) {
                    if (task.reminderMode == Task.REMINDER_TEKS) {
                        // Mode teks (v2.0.3): layar teks penuh tanpa
                        // suara alarm. Overlay fokus tidak ditumpuk.
                        NotificationHelper.showTextReminder(
                            context, taskId, task.title, task.category, task.notes
                        )
                    } else if (task.reminderMode == Task.REMINDER_ALARM) {
                        // Mode alarm suara: layar alarm penuh + bunyi
                        // berulang (AlarmActivity). Overlay fokus tidak
                        // ditumpuk di atas layar alarm.
                        NotificationHelper.showAlarmReminder(
                            context, taskId, task.title, task.category
                        )
                    } else {
                        // Mode Notifikasi saja (fix v2.0.12): HANYA
                        // notifikasi HP. Overlay layar fokus TIDAK
                        // dimunculkan di mode ini -- itu bedanya dari
                        // Mode teks (layar penuh senyap) dan Alarm
                        // suara (layar penuh + bunyi).
                        NotificationHelper.showDueReminder(
                            context, taskId, task.title, task.category
                        )
                        // Dynamic Island pill (v2.1.0): lapisan
                        // melayang di atas notifikasi biasa, hanya
                        // kalau izin overlay aktif. Mode teks/alarm
                        // tidak ditumpuk (sudah layar penuh).
                        DynamicIslandService.show(context, task)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
