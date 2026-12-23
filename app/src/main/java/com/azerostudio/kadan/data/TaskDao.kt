package com.azerostudio.kadan.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    // v2.0.10: tugas tanpa jam diurutkan sebagai 08.00 (jam pengingat
    // default-nya), bukan NULL yang di SQLite selalu paling depan.
    // Prioritas tetap di atas jam: yang Tinggi nongol duluan di harinya.
    @Query("SELECT * FROM tasks ORDER BY dueDate ASC, priority DESC, COALESCE(dueTimeMinutes, 480) ASC, createdAt ASC")
    fun observeAll(): Flow<List<Task>>

    @Query("SELECT * FROM tasks ORDER BY dueDate ASC, priority DESC, COALESCE(dueTimeMinutes, 480) ASC, createdAt ASC")
    suspend fun getAll(): List<Task>

    // Kemunculan berikutnya yang masih terbuka (v2.0.10 anti-duplikat
    // auto-roll): judul + ulangi + tanggal jatuh tempo yang sama.
    @Query(
        "SELECT * FROM tasks WHERE isDone = 0 AND title = :title " +
            "AND recurrence = :recurrence AND dueDate = :dueDate LIMIT 1"
    )
    suspend fun findOpenOccurrence(title: String, recurrence: String, dueDate: Long): Task?

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Task?

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)
}
