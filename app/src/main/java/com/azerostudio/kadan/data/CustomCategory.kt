package com.azerostudio.kadan.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/*
 * Kategori buatan user (v1.7.0) — di luar lima kategori bawaan
 * (Category). Tugas tetap menyimpan kategori sebagai teks label, jadi
 * kategori custom cukup baris label + nama ikon; tugas lama tidak
 * perlu migrasi apa pun untuk mengenal kategori baru.
 *
 *  label: teks yang tampil di chip/filter dan tersimpan di tasks.category.
 *    Unik secara praktik: ViewModel menolak label yang sudah ada
 *    (bawaan maupun custom, case-insensitive).
 *  icon: nama kunci ikon, dipetakan ke drawable yang sudah ada di
 *    ui/CategoryIcons.kt. Nama (bukan resource id) yang disimpan supaya
 *    database tetap stabil walau resource diurut ulang antar-build.
 */
@Entity(tableName = "custom_categories")
data class CustomCategory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val icon: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface CustomCategoryDao {
    @Query("SELECT * FROM custom_categories ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<CustomCategory>>

    @Insert
    suspend fun insert(category: CustomCategory): Long
}

/* Thin repository, same shape as TaskRepository/NoteRepository. */
class CustomCategoryRepository(private val dao: CustomCategoryDao) {
    fun observeAll(): Flow<List<CustomCategory>> = dao.observeAll()

    suspend fun add(category: CustomCategory): Long = dao.insert(category)
}
