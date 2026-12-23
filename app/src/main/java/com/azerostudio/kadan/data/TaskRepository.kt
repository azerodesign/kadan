package com.azerostudio.kadan.data

import kotlinx.coroutines.flow.Flow

/*
 * Thin repository over TaskDao. It owns no scheduling: callers
 * (KadanViewModel) schedule/cancel alarms AFTER a successful database
 * write, so the database is never left claiming a reminder that was not
 * scheduled, and an alarm is never scheduled for a task that failed to save.
 */
class TaskRepository(private val dao: TaskDao) {
    fun observeAll(): Flow<List<Task>> = dao.observeAll()

    suspend fun getAll(): List<Task> = dao.getAll()

    suspend fun getById(id: Long): Task? = dao.getById(id)

    suspend fun add(task: Task): Long = dao.insert(task)

    suspend fun update(task: Task) = dao.update(task)

    suspend fun delete(task: Task) = dao.delete(task)

    suspend fun rollNext(completed: Task, todayEpochDay: Long, onCreated: (Task) -> Unit) =
        rollNextOccurrence(dao, completed, todayEpochDay, onCreated)
}

/*
 * Auto-roll v1.7.0, dipakai semua jalur "tugas selesai" (centang di
 * daftar, selesai sesi fokus, widget, notifikasi fokus) supaya tidak
 * ada jalur yang lupa melahirkan kemunculan berikutnya.
 *
 * Basis tanggal = max(jatuh tempo, hari ini): tugas telat yang baru
 * dicentang tidak melahirkan kemunculan yang juga sudah telat, tugas
 * yang diselesaikan lebih awal tetap bergeser dari jadwal aslinya.
 * Pemanggil wajib memastikan ini hanya jalan pada transisi
 * belum -> selesai, supaya tidak menggandakan.
 */
suspend fun rollNextOccurrence(
    dao: TaskDao,
    completed: Task,
    todayEpochDay: Long,
    onCreated: (Task) -> Unit
) {
    val base = maxOf(completed.dueDate, todayEpochDay)
    val nextDate = nextOccurrenceEpochDay(completed.recurrence, base) ?: return
    // Anti-duplikat (v2.0.10): batal-centang lalu centang lagi (atau
    // dua jalur selesai yang balapan) tidak boleh melahirkan kemunculan
    // kembar. Kalau kemunculan berikutnya sudah ada dan masih terbuka,
    // pakai yang itu saja — onCreated tetap dipanggil supaya alarmnya
    // dipastikan terjadwal.
    val existing = dao.findOpenOccurrence(completed.title, completed.recurrence, nextDate)
    if (existing != null) {
        onCreated(existing)
        return
    }
    val next = completed.copy(
        id = 0,
        dueDate = nextDate,
        isDone = false,
        completedAt = 0L,
        createdAt = System.currentTimeMillis()
    )
    val newId = dao.insert(next)
    onCreated(next.copy(id = newId))
}

/*
 * Tanggal kemunculan berikutnya (v1.9.12) — semua opsi chip Ulangi
 * berfungsi nyata di sini, bukan pajangan:
 *  harian +1, tiap 2/3 hari +2/+3, mingguan +7, bulanan +1 bulan
 *  kalender (LocalDate.plusMonths, mis. 31 Jan -> 28 Feb), hari-kerja
 *  = hari Sen-Jum berikutnya (Jumat -> Senin, Sabtu/Minggu -> Senin).
 * Null = sekali / nilai tidak dikenal, tidak ada kemunculan baru.
 */
internal fun nextOccurrenceEpochDay(recurrence: String, baseEpochDay: Long): Long? {
    val base = java.time.LocalDate.ofEpochDay(baseEpochDay)
    return when (recurrence) {
        Task.RECURRENCE_HARIAN -> baseEpochDay + 1
        Task.RECURRENCE_2_HARI -> baseEpochDay + 2
        Task.RECURRENCE_3_HARI -> baseEpochDay + 3
        Task.RECURRENCE_MINGGUAN -> baseEpochDay + 7
        Task.RECURRENCE_BULANAN -> base.plusMonths(1).toEpochDay()
        Task.RECURRENCE_HARI_KERJA -> {
            var next = base.plusDays(1)
            while (next.dayOfWeek == java.time.DayOfWeek.SATURDAY ||
                next.dayOfWeek == java.time.DayOfWeek.SUNDAY
            ) {
                next = next.plusDays(1)
            }
            next.toEpochDay()
        }
        else -> null
    }
}
