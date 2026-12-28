package com.azerostudio.kadan.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/*
 * One Kadan note (v1.6.0) — Obsidian-style markdown note, local only.
 *
 *  title: the note's identity for wikilinks. [[Judul]] in another note's
 *    body resolves to the note whose title matches case-insensitively,
 *    so the editor refuses a second note with the same title (the same
 *    rule Obsidian applies to file names in one folder).
 *  body: raw markdown as typed. Rendering (heading/bold/italic/list/
 *    checkbox/wikilink) happens in ui/notes/Markdown.kt + NotesScreen;
 *    the database never stores rendered HTML, so the text stays portable.
 *  pinned: pinned notes sort first in the list.
 *  createdAt/updatedAt: epoch millis. updatedAt drives list order and
 *    the "diubah ..." label; it is bumped on every save.
 */
@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String = "",
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // v2.0.0 Knote richer (MIGRATION_5_6, semua ber-default):
    // colorIndex -1 = otomatis dari hash, 0..5 palet royal KnoteAccents.
    val colorIndex: Int = -1,
    // label = folder/koleksi tunggal per knote ("" = tanpa label).
    val label: String = "",
    // icon = kunci ikon cover ("" = note); lihat NotesScreen.
    val icon: String = "",
    val archived: Boolean = false,
    // trashedAt 0 = tidak di sampah; >0 = epoch masuk sampah.
    val trashedAt: Long = 0,
    // reminderAt 0 = tanpa pengingat; >0 = epoch notifikasi.
    val reminderAt: Long = 0,
    // imagePath = nama file gambar di filesDir/knote_images ("" = tidak ada).
    val imagePath: String = "",
    // v3.2.2 (MIGRATION_7_8): lampiran gambar banyak, entri
    // "namaFile" atau "namaFile:half" dipisah koma. imagePath
    // dipertahankan = lampiran pertama (thumbnail lama/widget).
    val attachments: String = ""
)

/** Satu lampiran gambar Knote (v3.2.2). half = tampil setengah lebar. */
data class NoteAttachment(val fileName: String, val half: Boolean = false)

fun encodeAttachments(list: List<NoteAttachment>): String =
    list.joinToString(",") { if (it.half) "${it.fileName}:half" else it.fileName }

fun parseAttachments(raw: String): List<NoteAttachment> =
    raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.map { entry ->
        if (entry.endsWith(":half")) {
            NoteAttachment(entry.removeSuffix(":half"), half = true)
        } else {
            NoteAttachment(entry)
        }
    }.filter { it.fileName.isNotBlank() }

/** Lampiran efektif: kolom baru menang; imagePath lama = lampiran pertama. */
fun Note.attachmentList(): List<NoteAttachment> {
    val parsed = parseAttachments(attachments)
    return when {
        parsed.isNotEmpty() -> parsed
        imagePath.isNotBlank() -> listOf(NoteAttachment(imagePath))
        else -> emptyList()
    }
}
