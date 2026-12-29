package com.azerostudio.kadan

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Harness launch + screenshot layar utama di JVM (Robolectric native
 * graphics + Roborazzi). PNG ditulis ke app/build/screenshots/ dan
 * di-upload CI sebagai artefak. Mode record (bukan golden-verify):
 * render font bisa beda antar-mesin, yang dikunci di sini adalah
 * "MainActivity hidup, Home tampil, screenshot tidak kosong".
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun mainActivityLaunchesToHomeAndScreenshotIsNotBlank() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Lewati onboarding sekali-jalan + kartu catatan rilis supaya
        // yang ter-screenshot layar utama beneran, sama seperti user
        // lama membuka aplikasi.
        context.getSharedPreferences("kadan_access_setup", Context.MODE_PRIVATE)
            .edit().putBoolean("complete", true).commit()
        context.getSharedPreferences("kadan_release_notes", Context.MODE_PRIVATE)
            .edit().putString("seen_version", BuildConfig.VERSION_NAME).commit()

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(scenario.state.isAtLeast(Lifecycle.State.RESUMED))

            // Fresh install shows one empty state and no phantom reminder.
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("Belum ada tugas")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onRoot().assertIsDisplayed()
            assertTrue(composeRule.onAllNodesWithText("Tugas berikutnya").fetchSemanticsNodes().isEmpty())

            // Animasi infinite (pulse api streak) bikin waitForIdle
            // tidak pernah idle; bekukan clock lalu majukan manual.
            composeRule.mainClock.autoAdvance = false
            composeRule.mainClock.advanceTimeBy(600)

            val out = File(System.getProperty("kadan.screenshots.dir", "build/screenshots"), "home-main-activity.png")
            out.parentFile?.mkdirs()
            composeRule.onRoot().captureRoboImage(out)
            assertTrue("screenshot tidak tertulis: ${out.absolutePath}", out.exists())
            assertTrue("screenshot mencurigakan kecil: ${out.length()} byte", out.length() > 10_000)

            // Piksel tidak seragam = bukan layar kosong/putih polos.
            // Dibaca dari file PNG-nya langsung: captureToImage
            // menggantung karena mainClock dibekukan di atas.
            val bitmap = BitmapFactory.decodeFile(out.absolutePath)
            assertTrue("PNG tidak bisa dibaca", bitmap != null)
            val colors = HashSet<Int>()
            var x = 0
            while (x < bitmap.width) {
                var y = 0
                while (y < bitmap.height) {
                    colors.add(bitmap.getPixel(x, y))
                    y += 37
                }
                x += 37
            }
            assertTrue("screenshot terlihat kosong (${colors.size} warna)", colors.size > 8)
        }
    }
}
