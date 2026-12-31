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
enum class PhotoWidth(val fraction:Float,val label:String) {
    SMALL(.36f,"Kecil"), MEDIUM(.55f,"Sedang"), LARGE(.8f,"Besar"), FULL(1f,"Penuh")
}
enum class PhotoAlign { START, CENTER, END }
data class NoteAttachment(val fileName:String, val half:Boolean=false,
    val width:PhotoWidth=if(half) PhotoWidth.MEDIUM else PhotoWidth.FULL,
    val align:PhotoAlign=PhotoAlign.START, val caption:String="")

fun encodeAttachments(list:List<NoteAttachment>):String = list.joinToString(",") { item ->
    if(item.caption.isEmpty() && item.align==PhotoAlign.START && item.width in listOf(PhotoWidth.FULL,PhotoWidth.MEDIUM))
        item.fileName + if(item.width==PhotoWidth.MEDIUM) ":half" else ""
    else {
        val caption=java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(item.caption.toByteArray())
        "${item.fileName}:v2:${item.width}:${item.align}:$caption"
    }
}

fun parseAttachments(raw:String):List<NoteAttachment> = raw.split(',').mapNotNull { token ->
    val entry=token.trim()
    val file=entry.substringBefore(":v2:").removeSuffix(":half")
    if(file.isBlank() || '/' in file || '\\' in file || file==".." || file==".") return@mapNotNull null
    if(":v2:" !in entry) NoteAttachment(file,entry.endsWith(":half"))
    else runCatching {
        val (width,align,caption)=entry.substringAfter(":v2:").split(':',limit=3)
        val size=PhotoWidth.valueOf(width)
        NoteAttachment(file,size==PhotoWidth.MEDIUM,size,PhotoAlign.valueOf(align),
            String(java.util.Base64.getUrlDecoder().decode(caption),Charsets.UTF_8))
    }.getOrElse { NoteAttachment(file) }
}

/** Lampiran efektif: kolom baru menang; imagePath lama = lampiran pertama. */
fun Note.attachmentList(): List<NoteAttachment> {
    val parsed = parseAttachments(attachments)
    return when {
        parsed.isNotEmpty() -> parsed
        imagePath.isNotBlank() -> listOf(NoteAttachment(imagePath))
        else -> emptyList()
    }
}
