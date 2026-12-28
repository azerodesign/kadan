package com.azerostudio.kadan.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.azerostudio.kadan.data.Category
import com.azerostudio.kadan.data.CustomCategory
import com.azerostudio.kadan.data.CustomCategoryRepository
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.data.NoteRepository
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.data.TaskRepository
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/*
 * KadanViewModel — the only place HomeScreen gets data from.
 * Scheduling is NOT done here in the abstract: MainActivity / the caller
 * passes a scheduler lambda so the ViewModel stays testable without an
 * Android Context, while the real app wires it to ReminderScheduler.
 * In practice MainActivity constructs this ViewModel with
 * onTaskSaved = { task -> ReminderScheduler.scheduleDue(context, task) }
 * and onTaskRemoved = { id -> ReminderScheduler.cancelDue(context, id) }.
 */
class KadanViewModel(
    private val repository: TaskRepository,
    private val noteRepository: NoteRepository,
    private val customCategoryRepository: CustomCategoryRepository,
    // Mengembalikan true hanya kalau alarm tepat terpasang (konfirmasi simpan jujur).
    private val onTaskSaved: (Task) -> Boolean = { true },
    private val onTaskRemoved: (Long) -> Unit = {},
    private val onTaskSnoozed: (Task, Int) -> Unit = { _, _ -> },
    // v2.0.0: pengingat knote dijadwalkan/dibatalkan di MainActivity
    // (butuh Context), ViewModel tetap tanpa Android Context.
    private val onNoteReminderChanged: (Note) -> Unit = {},
    // v2.0.13: catat hari ke ledger streak saat tugas selesai
    // (butuh Context, di-wire di MainActivity).
    private val onTaskCompleted: () -> Unit = {}
) : ViewModel() {

    val tasks: StateFlow<List<Task>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // v1.6.0 notes (Obsidian-style). Pinned first, then most recently
    // edited — the ordering is in NoteDao, this just exposes the flow.
    val notes: StateFlow<List<Note>> = noteRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // v1.7.0 kategori custom buatan user (label + ikon pilihan).
    val customCategories: StateFlow<List<CustomCategory>> =
        customCategoryRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Tambah kategori custom; label duplikat (bawaan/custom) ditolak diam-diam. */
    fun addCustomCategory(label: String, icon: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        val taken = Category.entries.map { it.label } +
            customCategories.value.map { it.label }
        if (taken.any { it.equals(clean, ignoreCase = true) }) return
        viewModelScope.launch {
            customCategoryRepository.add(CustomCategory(label = clean, icon = icon))
        }
    }

    // v1.7.0: [[Judul]] di catatan tugas diketuk -> HomeScreen membuka
    // Knote langsung ke knote itu (kalau ada).
    private val _noteTitleRequest = MutableStateFlow<String?>(null)
    val noteTitleRequest = _noteTitleRequest.asStateFlow()

    fun requestNoteByTitle(title: String) {
        _noteTitleRequest.value = title
    }

    fun consumeNoteTitleRequest() {
        _noteTitleRequest.value = null
    }

    // Widget "Knote" button / deep link asks HomeScreen to open notes.
    private val _notesRequested = MutableStateFlow(false)
    val notesRequested = _notesRequested.asStateFlow()

    fun requestNotes() {
        _notesRequested.value = true
    }

    fun consumeNotesRequest() {
        _notesRequested.value = false
    }

    // v3.2.2: widget heatmap / indikator Home membuka halaman Streaks.
    private val _streaksRequested = MutableStateFlow(false)
    val streaksRequested = _streaksRequested.asStateFlow()

    fun requestStreaks() {
        _streaksRequested.value = true
    }

    fun consumeStreaksRequest() {
        _streaksRequested.value = false
    }

    /**
     * Restore backup Knote (v3.2.2): judul sama = perbarui knote itu
     * (id dipertahankan), judul baru = knote baru. Tidak menghapus
     * knote yang tidak ada di backup.
     */
    fun importNotes(imported: List<Note>, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            var count = 0
            for (note in imported) {
                val existing = noteRepository.findByTitle(note.title)
                if (existing != null) {
                    noteRepository.update(
                        note.copy(id = existing.id, createdAt = existing.createdAt)
                    )
                    onNoteReminderChanged(note.copy(id = existing.id))
                } else {
                    val id = noteRepository.add(note.copy(id = 0))
                    onNoteReminderChanged(note.copy(id = id))
                }
                count++
            }
            onDone(count)
        }
    }

    /** Creates a note, returns its id via [onCreated] (for wikilink-create). */
    fun createNote(title: String, body: String = "", onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val id = noteRepository.add(
                Note(title = title.trim(), body = body, createdAt = now, updatedAt = now)
            )
            onCreated(id)
        }
    }

    fun saveNote(note: Note, title: String, body: String) {
        viewModelScope.launch {
            noteRepository.update(
                note.copy(
                    title = title.trim(),
                    body = body,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleNotePinned(note: Note) {
        viewModelScope.launch {
            noteRepository.update(note.copy(pinned = !note.pinned))
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            noteRepository.delete(note)
            onNoteReminderChanged(note.copy(reminderAt = 0))
        }
    }

    /** v2.0.0: update generik knote (warna/label/cover/arsip/sampah/
     *  pengingat/gambar/pin). updatedAt TIDAK dibump di sini kecuali
     *  pemanggil mengisinya — arsip/sampah bukan edit isi. */
    fun updateNote(note: Note) {
        viewModelScope.launch {
            noteRepository.update(note)
            onNoteReminderChanged(note)
        }
    }

    /** v2.0.0: duplikat knote dengan judul unik dari UI; salinan
     *  mulai bersih (tidak disematkan/diarsip/disampah, tanpa
     *  pengingat), warna/label/ikon/gambar ikut tersalin. */
    fun duplicateNote(note: Note, newTitle: String, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val id = noteRepository.add(
                note.copy(
                    id = 0, title = newTitle.trim(), pinned = false,
                    createdAt = now, updatedAt = now,
                    archived = false, trashedAt = 0, reminderAt = 0
                )
            )
            onCreated(id)
        }
    }

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    // Non-null = capture sheet is open, with this category pre-selected.
    private val _captureRequest = MutableStateFlow<String?>(null)
    val captureRequest: StateFlow<String?> = _captureRequest.asStateFlow()

    // Non-null = the task being edited (null = creating a new task).
    private val _editingTask = MutableStateFlow<Task?>(null)
    val editingTask: StateFlow<Task?> = _editingTask.asStateFlow()

    private val _pendingDeleted = MutableStateFlow<Task?>(null)
    val pendingDeleted: StateFlow<Task?> = _pendingDeleted.asStateFlow()

    // Non-null = the task active in Focus Session Screen
    private val _focusSessionTask = MutableStateFlow<Task?>(null)
    val focusSessionTask: StateFlow<Task?> = _focusSessionTask.asStateFlow()

    private val _focusScreenRequested = MutableStateFlow(false)
    val focusScreenRequested = _focusScreenRequested.asStateFlow()

    fun requestFocusScreen() {
        _focusScreenRequested.value = true
    }

    fun openFocusSession(taskId: Long) {
        viewModelScope.launch {
            val task = repository.getById(taskId) ?: tasks.value.firstOrNull { it.id == taskId }
            if (task != null) {
                _focusSessionTask.value = task
            }
        }
    }

    fun openFocusSessionForTask(task: Task) {
        _focusSessionTask.value = task
    }

    fun closeFocusSession() {
        _focusScreenRequested.value = false
        _focusSessionTask.value = null
    }

    fun snoozeTask(task: Task, minutes: Int = 10) {
        onTaskSnoozed(task, minutes)
        closeFocusSession()
    }

    fun selectCategory(label: String?) {
        _selectedCategory.value = label
    }

    fun openCapture(categoryLabel: String = Category.PR.label) {
        _editingTask.value = null
        _captureRequest.value = categoryLabel
    }

    fun openEdit(task: Task) {
        _editingTask.value = task
        _captureRequest.value = task.category
    }

    fun closeCapture() {
        _captureRequest.value = null
        _editingTask.value = null
    }

    fun saveTask(
        title: String,
        categoryLabel: String,
        notes: String,
        dueDateEpochDay: Long,
        dueTimeMinutes: Int?,
        priority: Int = Task.PRIORITY_SEDANG,
        recurrence: String = Task.RECURRENCE_NONE,
        reminderMode: Int = Task.REMINDER_NOTIFIKASI,
        reminderOffsetMinutes: Int = 0,
        existing: Task? = null,
        onSaved: ((Task, Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val task = if (existing != null) {
                existing.copy(
                    title = title,
                    category = categoryLabel,
                    notes = notes,
                    dueDate = dueDateEpochDay,
                    dueTimeMinutes = dueTimeMinutes,
                    isRecurring = recurrence.isNotEmpty(),
                    priority = priority,
                    recurrence = recurrence,
                    reminderMode = reminderMode,
                    reminderOffsetMinutes = reminderOffsetMinutes
                )
            } else {
                Task(
                    title = title,
                    category = categoryLabel,
                    notes = notes,
                    dueDate = dueDateEpochDay,
                    dueTimeMinutes = dueTimeMinutes,
                    isRecurring = recurrence.isNotEmpty(),
                    priority = priority,
                    recurrence = recurrence,
                    reminderMode = reminderMode,
                    reminderOffsetMinutes = reminderOffsetMinutes
                )
            }
            val id = if (existing != null) {
                repository.update(task)
                task.id
            } else {
                repository.add(task)
            }
            val saved = task.copy(id = id)
            val exactScheduled = onTaskSaved(saved)
            closeCapture()
            onSaved?.invoke(saved, exactScheduled)
        }
    }

    fun toggleDone(task: Task) {
        viewModelScope.launch {
            val updated = task.copy(isDone = !task.isDone, completedAt = if (!task.isDone) System.currentTimeMillis() else 0L)
            repository.update(updated)
            if (updated.isDone) {
                onTaskCompleted()
                onTaskRemoved(task.id)
                rollNextOccurrence(task)
            } else {
                onTaskSaved(updated)
            }
        }
    }

    // Auto-roll v1.7.0 (logika bersama di data/TaskRepository.kt).
    private suspend fun rollNextOccurrence(completed: Task) {
        repository.rollNext(completed, todayEpochDay()) { onTaskSaved(it) }
    }

    fun completeFocusedTask(taskId: Long, onComplete: () -> Unit) {
        viewModelScope.launch {
            val task = repository.getById(taskId)
            if (task != null && !task.isDone) {
                repository.update(task.copy(isDone = true, completedAt = System.currentTimeMillis()))
                onTaskCompleted()
                onTaskRemoved(task.id)
                rollNextOccurrence(task)
            }
            onComplete()
        }
    }

    fun delete(task: Task) {
        viewModelScope.launch {
            repository.delete(task)
            onTaskRemoved(task.id)
            _pendingDeleted.value = task
            closeCapture()
        }
    }

    fun restoreDeleted() {
        val task = _pendingDeleted.value ?: return
        viewModelScope.launch {
            // Re-insert as a new row (new id) so its alarm can be scheduled
            // cleanly; the old id's alarm was already cancelled on delete.
            val restored = task.copy(id = 0)
            val newId = repository.add(restored)
            onTaskSaved(restored.copy(id = newId))
            _pendingDeleted.value = null
        }
    }

    fun clearPendingDeleted() {
        _pendingDeleted.value = null
    }

    companion object {
        val ZONE: ZoneId = ZoneId.of("Asia/Jakarta")
        fun todayEpochDay(): Long = LocalDate.now(ZONE).toEpochDay()
    }
}
