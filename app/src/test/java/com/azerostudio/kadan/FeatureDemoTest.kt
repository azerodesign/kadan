package com.azerostudio.kadan

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.ui.settings.FeatureDemoPage
import com.azerostudio.kadan.ui.theme.KadanTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h740dp")
class FeatureDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test fun exerciseDemoControlsAndLeaveFocusPreferencesIntact() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val prefs = app.getSharedPreferences("kadan_focus", Context.MODE_PRIVATE)
        prefs.edit().putInt("blocked_attempts", 9).commit()
        val before = prefs.all.toMap()
        val sessions = FocusSessions.get(app)
        compose.setContent {
            KadanTheme(darkTheme = true) { FeatureDemoPage(onBack = {}, reduceMotion = true) }
        }
        fun trigger(label: String) {
            compose.onNodeWithText(label).performScrollTo().assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.OnClick)
        }
        trigger("Uji alarm")
        trigger("Hentikan alarm demo")
        trigger("Kirim notifikasi")
        trigger("Hapus pengingat sementara")
        trigger("Tampilkan pill demo")
        trigger("Tutup pill demo")
        trigger("Uji layar pengingat")
        trigger("Hapus notifikasi demo")
        trigger("Mulai sesi demo")
        assertTrue(sessions.session.value?.isDemo == true)
        sessions.recordBlockedAttempt()
        trigger("Hentikan sesi demo")
        trigger("Uji app blocking")
        compose.onNodeWithText("aksesibilitas belum aktif", substring = true).assertExists()
        trigger("Uji suara")
        trigger("Uji getar")
        trigger("Putar animasi streak")
        trigger("Tidak aktif")
        trigger("Nyala · 7+")
        trigger("Ulangi otomatis")
        trigger("Putar animasi streak")
        trigger("Hentikan animasi")
        trigger("Pratinjau transisi")
        compose.waitForIdle()
        trigger("Segarkan preview")
        assertNull(sessions.session.value)
        assertEquals(before, prefs.all)
    }
}
