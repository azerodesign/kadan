package com.azerostudio.kadan.data

import kotlinx.coroutines.flow.Flow

/*
 * Thin repository over NoteDao, same shape as TaskRepository.
 * Wikilink/backlink/graph computation lives in ui/notes/Markdown.kt
 * (pure functions over the note list) — the repository only persists.
 */
class NoteRepository(private val dao: NoteDao) {
    fun observeAll(): Flow<List<Note>> = dao.observeAll()

    suspend fun getAll(): List<Note> = dao.getAll()

    suspend fun getById(id: Long): Note? = dao.getById(id)

    suspend fun findByTitle(title: String): Note? = dao.findByTitle(title)

    suspend fun search(query: String): List<Note> = dao.search(query)

    suspend fun add(note: Note): Long = dao.insert(note)

    suspend fun update(note: Note) = dao.update(note)

    suspend fun delete(note: Note) = dao.delete(note)
}
