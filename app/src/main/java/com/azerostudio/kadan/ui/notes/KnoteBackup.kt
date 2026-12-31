package com.azerostudio.kadan.ui.notes

import android.content.Context
import com.azerostudio.kadan.data.*
import com.azerostudio.kadan.data.attachmentList
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject

/**
 * Backup/restore Knote v3.2.2: satu file ZIP berisi notes.json +
 * images/<nama file lampiran>. Offline penuh lewat Storage Access
 * Framework (user memilih lokasi file). Restore tidak menghapus
 * knote yang tidak ada di backup (lihat KadanViewModel.importNotes).
 */
internal object KnoteBackup {

    fun write(context: Context, notes: List<Note>, output: OutputStream) {
        val imageDir = File(context.filesDir, "knote_images")
        ZipOutputStream(output.buffered()).use { zip ->
            val array = JSONArray()
            for (note in notes) {
                array.put(
                    JSONObject()
                        .put("title", note.title)
                        .put("body", note.body)
                        .put("pinned", note.pinned)
                        .put("createdAt", note.createdAt)
                        .put("updatedAt", note.updatedAt)
                        .put("colorIndex", note.colorIndex)
                        .put("label", note.label)
                        .put("icon", note.icon)
                        .put("archived", note.archived)
                        .put("trashedAt", note.trashedAt)
                        .put("reminderAt", note.reminderAt)
                        .put("imagePath", note.imagePath)
                        .put("attachments", note.attachments)
                )
            }
            val json = JSONObject()
                .put("app", "kadan-knote-backup")
                .put("version", 1)
                .put("notes", array)
                .toString(2)
            zip.putNextEntry(ZipEntry("notes.json"))
            zip.write(json.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            val written = mutableSetOf<String>()
            for (note in notes) {
                for (attachment in note.attachmentList()) {
                    val name = File(attachment.fileName).name
                    if (name.isBlank() || !written.add(name)) continue
                    val file = File(imageDir, name)
                    if (!file.exists()) continue
                    zip.putNextEntry(ZipEntry("images/$name"))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    /** Baca ZIP backup, ekstrak gambar, kembalikan daftar knote. */
    fun read(context: Context, input: InputStream): List<Note> {
        val imageDir = File(context.filesDir, "knote_images").apply { mkdirs() }
        val remapped=mutableMapOf<String,String>()
        var jsonText: String? = null
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                when {
                    entry.name == "notes.json" ->
                        jsonText = zip.readBytes().toString(Charsets.UTF_8)
                    entry.name.startsWith("images/") && !entry.isDirectory -> {
                        // Hanya basename: cegah path traversal dari ZIP asing.
                        val name = File(entry.name).name
                        if (name.isNotBlank()) {
                            require(name!="." && name!=".." && ':' !in name && ',' !in name)
                            val output=File(imageDir,name)
                            val staged=File.createTempFile("restore_",".tmp",imageDir)
                            try {
                                staged.outputStream().use { stream ->
                                    val buffer=ByteArray(32768)
                                    var size=0L
                                    while(true) {
                                        val count=zip.read(buffer)
                                        if(count<0) break
                                        size+=count
                                        require(size<=64L*1024*1024)
                                        stream.write(buffer,0,count)
                                    }
                                }
                                fun hash(file:File):ByteArray {
                                    val digest=java.security.MessageDigest.getInstance("SHA-256")
                                    file.inputStream().use { stream ->
                                        val buffer=ByteArray(32768)
                                        while(true) {
                                            val count=stream.read(buffer)
                                            if(count<0) break
                                            digest.update(buffer,0,count)
                                        }
                                    }
                                    return digest.digest()
                                }
                                if(!output.exists()) check(staged.renameTo(output))
                                else if(!hash(staged).contentEquals(hash(output))) {
                                    val unique=File(imageDir,"restore_${java.util.UUID.randomUUID()}.${output.extension}")
                                    check(staged.renameTo(unique))
                                    remapped[name]=unique.name
                                }
                            } finally { staged.delete() }
                        }
                    }
                    else -> Unit
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val root = JSONObject(jsonText ?: error("notes.json tidak ditemukan di backup"))
        val array = root.optJSONArray("notes") ?: JSONArray()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val restored=Note(
                title = item.optString("title", "Knote"),
                body = item.optString("body", ""),
                pinned = item.optBoolean("pinned", false),
                createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = item.optLong("updatedAt", System.currentTimeMillis()),
                colorIndex = item.optInt("colorIndex", -1),
                label = item.optString("label", ""),
                icon = item.optString("icon", ""),
                archived = item.optBoolean("archived", false),
                trashedAt = item.optLong("trashedAt", 0),
                reminderAt = item.optLong("reminderAt", 0),
                imagePath = File(item.optString("imagePath", "")).name,
                attachments = item.optString("attachments", "")
            )
            if(remapped.isEmpty()) restored else restored.copy(
                imagePath=remapped[restored.imagePath] ?: restored.imagePath,
                attachments=encodeAttachments(parseAttachments(restored.attachments).map {
                    it.copy(fileName=remapped[it.fileName] ?: it.fileName)
                })
            )
        }
    }
}
