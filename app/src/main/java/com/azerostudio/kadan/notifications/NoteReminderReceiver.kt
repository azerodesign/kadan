package com.azerostudio.kadan.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.azerostudio.kadan.data.KadanDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/*
 * v2.0.0 — pengingat knote jatuh tempo.
 * Cek ulang database sebelum menampilkan apa pun (knote bisa saja
 * diarsip/disampah/diganti pengingatnya setelah alarm dijadwalkan),
 * lalu reminderAt dikosongkan supaya tidak bunyi dua kali dan chip
 * pengingat di editor jujur (sudah lewat = tidak ada pengingat aktif).
 */
class NoteReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getLongExtra(ReminderScheduler.EXTRA_NOTE_ID, -1L)
        if (noteId == -1L) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = KadanDatabase.get(context).noteDao()
                val note = dao.getById(noteId)
                if (note != null && !note.archived && note.trashedAt == 0L &&
                    note.reminderAt != 0L &&
                    note.reminderAt <= System.currentTimeMillis() + 60_000
                ) {
                    val preview = note.body
                        .replace(Regex("""(?m)^\s{0,3}#{1,6}\s+"""), "")
                        .replace("**", "").replace("`", "")
                        .replace(Regex("""\s+"""), " ").trim().take(180)
                    NotificationHelper.showNoteReminder(
                        context, note.id, note.title, preview
                    )
                    dao.update(note.copy(reminderAt = 0))
                }
            } finally {
                pending.finish()
            }
        }
    }
}
