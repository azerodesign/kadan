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
    val stepDays = when (completed.recurrence) {
        Task.RECURRENCE_HARIAN -> 1L
        Task.RECURRENCE_MINGGUAN -> 7L
        else -> return
    }
    val next = completed.copy(
        id = 0,
        dueDate = maxOf(completed.dueDate, todayEpochDay) + stepDays,
        isDone = false,
        createdAt = System.currentTimeMillis()
    )
    val newId = dao.insert(next)
    onCreated(next.copy(id = newId))
}
