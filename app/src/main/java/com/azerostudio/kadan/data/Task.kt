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
 *  recurrence (v1.7.0, diperluas v1.9.12): "" = sekali, "harian",
 *    "hari-kerja" (Sen-Jum), "2-hari", "3-hari", "mingguan",
 *    "bulanan". Saat tugas berulang diselesaikan, kemunculan
 *    berikutnya dibuat otomatis (data/TaskRepository.rollNextOccurrence).
 *  reminderMode (v1.9.12, mode teks v2.0.3): 0 = notifikasi biasa
 *    (default, tidak mengagetkan), 1 = alarm suara (layar alarm penuh
 *    + bunyi alarm berulang sampai Selesai/Tunda), 2 = mode teks
 *    (layar teks penuh judul+catatan, tanpa suara alarm). Opt-in per
 *    tugas di sheet Tambah tugas; tugas lama otomatis 0 lewat migrasi
 *    DB 4->5. Mode teks memakai kolom yang sama, jadi tidak perlu
 *    migrasi DB baru dan pilihan lama tidak berubah.
 *  reminderOffsetMinutes (v2.1.0): menit sebelum jam tugas
 *    pengingat bunyi; 0 = tepat waktu. Tugas lama 0 lewat migrasi
 *    DB 6->7, jadi jadwal lama tidak bergeser.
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
    @ColumnInfo(defaultValue = "0") val completedAt: Long = 0L,
    // defaultValue harus sama persis dengan DEFAULT di MIGRATION_4_5.
    @ColumnInfo(defaultValue = "0") val reminderMode: Int = REMINDER_NOTIFIKASI,
    // v2.1.0: pengingat bunyi sekian menit SEBELUM jam tugas
    // ("ingatkan 1 jam sebelumnya" di mode teks, atau chip di form).
    // 0 = tepat di jam tugas (perilaku lama). defaultValue sama
    // persis dengan DEFAULT di MIGRATION_6_7.
    @ColumnInfo(defaultValue = "0") val reminderOffsetMinutes: Int = 0
) {
    companion object {
        const val PRIORITY_RENDAH = 0
        const val PRIORITY_SEDANG = 1
        const val PRIORITY_TINGGI = 2

        const val RECURRENCE_NONE = ""
        const val RECURRENCE_HARIAN = "harian"
        const val RECURRENCE_HARI_KERJA = "hari-kerja"
        const val RECURRENCE_2_HARI = "2-hari"
        const val RECURRENCE_3_HARI = "3-hari"
        const val RECURRENCE_MINGGUAN = "mingguan"
        const val RECURRENCE_BULANAN = "bulanan"

        const val REMINDER_NOTIFIKASI = 0
        const val REMINDER_ALARM = 1
        const val REMINDER_TEKS = 2

        /** Label chip Ulangi, urutan tampil di sheet Tambah tugas. */
        val RECURRENCE_OPTIONS: List<Pair<String, String>> = listOf(
            RECURRENCE_NONE to "Sekali",
            RECURRENCE_HARIAN to "Harian",
            RECURRENCE_HARI_KERJA to "Hari kerja",
            RECURRENCE_2_HARI to "Tiap 2 hari",
            RECURRENCE_3_HARI to "Tiap 3 hari",
            RECURRENCE_MINGGUAN to "Mingguan",
            RECURRENCE_BULANAN to "Bulanan"
        )

        fun recurrenceLabel(recurrence: String): String? = when (recurrence) {
            RECURRENCE_HARIAN -> "Ulangi harian"
            RECURRENCE_HARI_KERJA -> "Ulangi hari kerja"
            RECURRENCE_2_HARI -> "Ulangi tiap 2 hari"
            RECURRENCE_3_HARI -> "Ulangi tiap 3 hari"
            RECURRENCE_MINGGUAN -> "Ulangi mingguan"
            RECURRENCE_BULANAN -> "Ulangi bulanan"
            else -> null
        }

        fun priorityLabel(priority: Int): String = when (priority) {
            PRIORITY_RENDAH -> "Rendah"
            PRIORITY_TINGGI -> "Tinggi"
            else -> "Sedang"
        }
    }
}
