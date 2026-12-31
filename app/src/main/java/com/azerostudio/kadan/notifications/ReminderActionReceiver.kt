package com.azerostudio.kadan.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.rollNextOccurrence
import com.azerostudio.kadan.ui.KadanViewModel
import com.azerostudio.kadan.ui.StreakPreferences
import com.azerostudio.kadan.widget.KadanWidgetProvider
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/*
 * Tombol aksi di notifikasi pengingat (v1.9.12): Selesai / Tunda.
 * Dipakai notifikasi biasa maupun notifikasi alarm (kalau layar alarm
 * penuh tidak tampil, mis. izin full-screen intent belum diberikan di
 * Android 14+, tombol ini yang menghentikan bunyi alarm channel).
 * Selesai menandai tugas selesai + auto-roll; Tunda menjadwalkan
 * ulang alarm tugas yang sama beberapa menit dari sekarang.
 */
class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId < 1L) return
        val action = intent.action
        context.getSystemService(NotificationManager::class.java)?.cancel(taskId.toInt())
        @Suppress("DEPRECATION")
        val receipt=intent.getParcelableExtra<android.os.ResultReceiver>("completionReceipt")
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            var completed=false
            try {
                val dao = KadanDatabase.get(context).taskDao()
                val task = dao.getById(taskId) ?: return@launch
                if (task.isDone) return@launch
                when (action) {
                    ACTION_COMPLETE -> {
                        dao.update(
                            task.copy(
                                isDone = true,
                                completedAt = System.currentTimeMillis()
                            )
                        )
                        completed=true
                        StreakPreferences.recordCompletion(context)
                        ReminderScheduler.cancelDue(context, taskId)
                        rollNextOccurrence(
                            dao, task, LocalDate.now(KadanViewModel.ZONE).toEpochDay()
                        ) { next -> ReminderScheduler.scheduleDue(context, next) }
                        KadanWidgetProvider.requestUpdate(context)
                    }
                    ACTION_SNOOZE_5 -> ReminderScheduler.snooze(context, task, 5)
                    ACTION_SNOOZE_10 -> ReminderScheduler.snooze(context, task, 10)
                }
            } finally {
                pending.finish()
                receipt?.send(if(completed)1 else 0,null)
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE = "com.azerostudio.kadan.ACTION_REMINDER_COMPLETE"
        const val ACTION_SNOOZE_5 = "com.azerostudio.kadan.ACTION_REMINDER_SNOOZE_5"
        const val ACTION_SNOOZE_10 = "com.azerostudio.kadan.ACTION_REMINDER_SNOOZE_10"
    }
}
