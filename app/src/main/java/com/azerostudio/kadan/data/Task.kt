package com.azerostudio.kadan.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/*
 * One Kadan task. Offline-first, local only — no login, no sync, no cloud.
 *
 *  dueDate: epoch day (LocalDate.toEpochDay), e.g. the day a PR is due.
 *  dueTimeMinutes: minutes since midnight in Asia/Jakarta local time, or
 *    null when the user only set a date. Null time = "due that day", and
 *    the due reminder fires in the morning of that day (see
 *    ReminderScheduler) instead of at a specific minute.
 *  isRecurring: legacy flag (kategori Rutinitas). Sejak v1.7.0 auto-roll
 *    digerakkan kolom `recurrence` di bawah; isRecurring dipertahankan
 *    tersinkron (true bila recurrence tidak kosong) supaya data lama dan
 *    pembaca lama tetap konsisten.
 *  priority (v1.7.0): 0=Rendah, 1=Sedang (default), 2=Tinggi. Tinggi
 *    diurutkan duluan dalam hari yang sama (TaskDao) dan dapat badge.
 *  recurrence (v1.7.0): "" = sekali, "harian", "mingguan". Saat tugas
 *    berulang diselesaikan, kemunculan berikutnya dibuat otomatis
 *    (KadanViewModel.rollNextOccurrence).
 *  createdAt: epoch millis, for stable ordering (newest last in lists
 *    only as a tie-breaker; due date/time is the primary sort).
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val notes: String = "",
    val dueDate: Long,
    val dueTimeMinutes: Int? = null,
    val isDone: Boolean = false,
    val isRecurring: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    // defaultValue harus sama persis dengan DEFAULT di MIGRATION_2_3,
    // kalau tidak validasi skema Room menolak membuka database.
    @ColumnInfo(defaultValue = "1") val priority: Int = PRIORITY_SEDANG,
    @ColumnInfo(defaultValue = "''") val recurrence: String = RECURRENCE_NONE,
    @ColumnInfo(defaultValue = "0") val completedAt: Long = 0L
) {
    companion object {
        const val PRIORITY_RENDAH = 0
        const val PRIORITY_SEDANG = 1
        const val PRIORITY_TINGGI = 2

        const val RECURRENCE_NONE = ""
        const val RECURRENCE_HARIAN = "harian"
        const val RECURRENCE_MINGGUAN = "mingguan"

        fun priorityLabel(priority: Int): String = when (priority) {
            PRIORITY_RENDAH -> "Rendah"
            PRIORITY_TINGGI -> "Tinggi"
            else -> "Sedang"
        }
    }
}
