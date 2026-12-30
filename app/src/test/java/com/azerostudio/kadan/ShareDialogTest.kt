package com.azerostudio.kadan

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.ui.notes.NotesScreen
import com.azerostudio.kadan.ui.theme.KadanTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h740dp")
class ShareDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test fun publicImagesRequireConsent() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true) {
                NotesScreen(
                    notes = listOf(Note(id = 1, title = "Rencana belajar", body = "Bab pertama", imagePath = "fixture.jpg")),
                    onCreateNote = { _, _, onCreated -> onCreated(99) },
                    onSaveNote = { _, _, _ -> },
                    onTogglePinned = {},
                    onDeleteNote = {},
                    onUpdateNote = {},
                    onDuplicateNote = { _, _, onCreated -> onCreated(100) },
                    onBack = {}
                )
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Rencana belajar").performTouchInput { longClick() }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Link bagikan…").performClick()
        compose.mainClock.advanceTimeBy(1000)
        val toggle = compose.onNodeWithContentDescription("Sertakan gambar")
        toggle.assertIsOff()
        val dir = File(System.getProperty("kadan.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        compose.onNode(isDialog()).captureRoboImage(File(dir, "knote-sharing.png"))
        toggle.performClick()
        compose.mainClock.advanceTimeBy(500)
        toggle.assertIsOn()
    }
}
