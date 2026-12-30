package com.azerostudio.kadan

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.azerostudio.kadan.ui.notes.stageShare
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShareStateTest {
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
}
