package com.azerostudio.kadan.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.rollNextOccurrence
import com.azerostudio.kadan.ui.KadanViewModel
import com.azerostudio.kadan.ui.StreakPreferences
import java.time.LocalDate
import com.azerostudio.kadan.widget.KadanWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FocusTaskCompleteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId < 1L) return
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
                    KadanWidgetProvider.requestUpdate(context)
                }
                context.getSystemService(android.app.NotificationManager::class.java)
                    .cancel(NotificationHelper.FOCUS_FINISHED_ID)
            } finally {
                pending.finish()
            }
        }
    }
}
