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
    val imagePath: String = ""
)
