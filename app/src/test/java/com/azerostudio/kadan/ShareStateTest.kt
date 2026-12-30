package com.azerostudio.kadan

import android.content.Context
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.ui.notes.sharePayload
import com.azerostudio.kadan.ui.notes.shareLinkOf
import com.azerostudio.kadan.ui.notes.validShareReply
import org.json.JSONObject
import androidx.test.core.app.ApplicationProvider
import com.azerostudio.kadan.ui.notes.stageShare
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShareStateTest {
    @Test fun onlyConfirmedCanonicalLinksAndExplicitImages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val token = "c".repeat(32)
        val url = "https://kadan.my.id/note/$token"
        assertEquals(url, shareLinkOf(token))
        assertTrue(validShareReply("PUT", token, """{"ok":true,"noteUrl":"$url"}"""))
        assertFalse(validShareReply("PUT", token, """{"ok":true,"noteUrl":"$url/other"}"""))
        val note = Note(title = "Test", body = "**Teks**", imagePath = "../private")
        val plain = JSONObject(String(sharePayload(context, note, false)))
        assertEquals("**Teks**", plain.getString("body"))
        assertFalse(plain.has("images"))
        assertTrue(runCatching { sharePayload(context, note, true) }.isFailure)
        assertTrue(runCatching { sharePayload(context, note.copy(body = "x".repeat(400001)), false) }.isFailure)
    }

    @Test fun legacyImageIsReencodedOnlyAfterConsentAndNeedsAcknowledgement() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = java.io.File(context.filesDir, "knote_images").apply { mkdirs() }
        val file = java.io.File(root, "fixture.jpg")
        val picture = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)
        file.outputStream().use { picture.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, it) }
        val note = Note(title = "Test", imagePath = file.name)
        val json = JSONObject(String(sharePayload(context, note, true)))
        assertEquals(1, json.getJSONArray("images").length())
        assertFalse(json.toString().contains(file.name))
        assertTrue(file.isFile)
        val reply = JSONObject().put("ok", true).put("noteUrl", shareLinkOf("token"))
        assertFalse(validShareReply("PUT", "token", reply.toString(), 1))
        assertTrue(validShareReply("PUT", "token", reply.put("imageCount", 1).toString(), 1))
    }

    @Test fun pendingRotationRetainsRevocationTokenWithoutClaimingSuccess() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("sharing-test", Context.MODE_PRIVATE)
        prefs.edit().putString("token_5", "old").putBoolean("published_5", true)
            .putString("token_6", "unrelated").commit()
        // Updating an already confirmed link must not lose its status.
        assertTrue(stageShare(prefs, 5, "old", "owner"))
        assertTrue(prefs.getBoolean("published_5", false))
        // DELETE acknowledged, then PUT timed out. A retry reuses the same token.
        repeat(2) { assertTrue(stageShare(prefs, 5, "new", "owner")) }
        val recovered = context.getSharedPreferences("sharing-test", Context.MODE_PRIVATE)
        assertEquals("new", recovered.getString("token_5", null))
        assertFalse(recovered.getBoolean("published_5", true))
        assertEquals("owner", recovered.getString("owner_secret", null))
        assertEquals("unrelated", recovered.getString("token_6", null))
    }

    @Test fun expiryIsExplicitAndCannotBeInThePast() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val note = Note(id = 42, title = "Demo", body = "Demo")
        val until = System.currentTimeMillis() + 86400000L
        assertEquals(until, JSONObject(String(sharePayload(ctx, note, false, until))).getLong("expiresAt"))
        assertFalse(JSONObject(String(sharePayload(ctx, note, false))).has("expiresAt"))
        assertTrue(runCatching { sharePayload(ctx, note, false, 1L) }.isFailure)
    }
}
