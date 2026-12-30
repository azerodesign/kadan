package com.azerostudio.kadan.ui.notes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.data.attachmentList
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

// Only invoked on IO. Re-encode a bounded preview so filenames, paths and
// original metadata never become part of a public document.
internal fun sharePayload(context: Context, note: Note, includeImages: Boolean, expiresAt: Long? = null): ByteArray {
    val payload = JSONObject().put("title", note.title).put("body", note.body)
        .put("updatedAt", note.updatedAt)
    if (expiresAt != null) {
        require(expiresAt > System.currentTimeMillis())
        payload.put("expiresAt", expiresAt)
    }
    require(note.body.length <= 400000)
    if (includeImages) {
        val files = note.attachmentList()
        require(files.size in 1..4)
        val images = JSONArray()
        val root = File(context.filesDir, "knote_images").canonicalFile
        var budget = 390000 - note.body.length
        for (attachment in files) {
            val file = File(root, attachment.fileName).canonicalFile
            require(file.parentFile == root && file.isFile && file.length() in 1..12_000_000L)
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, options)
            require(options.outWidth in 1..16000 && options.outHeight in 1..16000)
            while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize.coerceAtLeast(1) > 800) {
                options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
            }
            options.inJustDecodeBounds = false
            val bitmap = requireNotNull(BitmapFactory.decodeFile(file.path, options))
            val out = ByteArrayOutputStream()
            try {
                require(bitmap.compress(Bitmap.CompressFormat.JPEG, 72, out))
            } finally {
                bitmap.recycle()
            }
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            budget -= encoded.length
            require(budget >= 0)
            images.put(encoded)
        }
        payload.put("images", images)
    }
    return payload.toString().toByteArray(Charsets.UTF_8).also { require(it.size <= 512 * 1024) }
}
