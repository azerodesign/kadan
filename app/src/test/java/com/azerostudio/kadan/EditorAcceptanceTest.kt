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
class EditorAcceptanceTest {
    @get:Rule val compose = createComposeRule()

    private val original=Note(id=17,title="Perjalanan",body="Bab pertama",pinned=true,
        label="Jurnal",createdAt=1234L,attachments="fixture.png:half",imagePath="fixture.png")
    private val saved=mutableListOf<Note>()

    private fun show(editor:Boolean) {
        compose.mainClock.autoAdvance=false
        compose.setContent {
            KadanTheme(darkTheme=true) {
                NotesScreen(notes=listOf(original),onCreateNote={_,_,_->error("unexpected insert")},
                    onSaveNote={_,_,_->},onTogglePinned={},onDeleteNote={},
                    onUpdateNote={saved.add(it)},onDuplicateNote={_,_,_->},onBack={},
                    openNoteTitle=if(editor) original.title else null)
            }
        }
        compose.mainClock.advanceTimeBy(1100)
    }

    private fun action(description:String) {
        compose.onNodeWithContentDescription(description).performClick()
        compose.mainClock.advanceTimeBy(300)
    }

    private fun screen(name:String) {
        compose.mainClock.advanceTimeBy(1000)
        val dir=File(System.getProperty("kadan.screenshots.dir") ?: "build/screenshots")
        dir.mkdirs()
        compose.onNode(isDialog()).captureRoboImage(File(dir,"$name.png"))
    }

    @Test fun templateSheetDoesNotCreateNote() {
        show(false)
        action("Knote baru")
        compose.onNodeWithText("Catatan kosong").assertExists()
        screen("templates")
        check(saved.isEmpty())
    }

    @Test fun formatUndoRedoAutosavePreservesMetadata() {
        show(true)
        action("Mode Tulis")
        action("Tebal")
        compose.onNodeWithContentDescription("Isi Knote").performTextInput("tebal")
        compose.mainClock.advanceTimeBy(100)
        action("Urungkan")
        compose.mainClock.advanceTimeBy(1700)
        check(saved.none { it.body!=original.body })
        action("Ulangi")
        compose.mainClock.advanceTimeBy(1700)
        val note=saved.last()
        check(note.body=="Bab pertama**tebal**")
        check(note.pinned && note.createdAt==original.createdAt && note.label==original.label)
        check(note.attachments==original.attachments && note.id==original.id)
        action("Sisipkan")
        compose.onNodeWithText("Markdown lanjutan").assertExists()
        compose.onNodeWithText("Tabel").performScrollTo().performClick()
        screen("table-editor")
        compose.onNodeWithText("Batal").performClick()
        compose.mainClock.advanceTimeBy(1500)
        check(saved.last()==note)
    }

    @Test fun settingsHierarchy() {
        org.robolectric.RuntimeEnvironment.getApplication().getSharedPreferences("kadan_widget_settings",0).edit().putString("appTheme","DARK").apply()
        compose.mainClock.autoAdvance=false
        compose.setContent {
            KadanTheme(darkTheme=true) {
                val context=androidx.compose.ui.platform.LocalContext.current
                com.azerostudio.kadan.ui.KadanSettingsSheet(
                    com.azerostudio.kadan.ui.theme.ThemeMode.DARK, {},
                    com.azerostudio.kadan.focus.FocusSessions.get(context),
                    true, {}, {}, {}, {}, {}, {}, onDismiss={}, reduceMotion=true)
            }
        }
        screen("settings")
        compose.onNodeWithText("Personalisasi").performClick()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Pusat uji fitur").assertExists()
        compose.onNodeWithContentDescription("Kembali").performClick()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Tampilan").performClick()
        screen("appearance-92")
        compose.onNodeWithText("Monokrom").assertExists()
        compose.onNodeWithContentDescription("Kembali").performClick()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Widget").performClick()
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Galeri widget").performScrollTo()
        compose.waitUntil(15000){
            compose.mainClock.advanceTimeBy(48)
            compose.onAllNodesWithContentDescription("Pratinjau widget",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Muat ulang pratinjau").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Pratinjau widget",useUnmergedTree=true).assertExists()
        compose.onNode(isDialog()).performTouchInput { swipeUp() }
        screen("widgets-92")
    }

    @Test fun companionAndCap() {
        compose.mainClock.autoAdvance=false
        compose.setContent { KadanTheme(darkTheme=true,monochrome=true) {
            com.azerostudio.kadan.experience.CompanionPreview(true)
        } }
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithText("Topi").performClick()
        compose.mainClock.advanceTimeBy(400)
        val dir=File(System.getProperty("kadan.screenshots.dir") ?: "build/screenshots")
        dir.mkdirs()
        compose.onRoot().captureRoboImage(File(dir,"companion-cap.png"))
    }

    @Test fun photoSelection() {
        val context=org.robolectric.RuntimeEnvironment.getApplication()
        val dest=File(context.filesDir,"knote_images/pose.webp")
        dest.parentFile!!.mkdirs()
        context.resources.openRawResource(R.drawable.kit_mascot_pose_working).use { dest.writeBytes(it.readBytes()) }
        compose.mainClock.autoAdvance=true
        val opened=androidx.compose.runtime.mutableStateOf(false)
        compose.setContent { KadanTheme(darkTheme=true) {
            androidx.compose.material3.Button({opened.value=true}) { androidx.compose.material3.Text("Lampiran") }
            if(opened.value) com.azerostudio.kadan.ui.notes.PhotoControls(
                com.azerostudio.kadan.data.NoteAttachment("pose.webp",caption="Ruang kerja"),{},{},{},{})
        } }
        compose.onNodeWithText("Lampiran").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithContentDescription("Gambar lampiran knote").fetchSemanticsNodes().isNotEmpty() }
        screen("photo-controls")
        compose.onNodeWithText("Keterangan").assertExists()
        val image=compose.onNodeWithContentDescription("Gambar lampiran knote").fetchSemanticsNode().boundsInRoot
        val options=compose.onNodeWithText("Kecil").fetchSemanticsNode().boundsInRoot
        check(image.height>0 && image.bottom<=options.top)
    }

    @Test fun profileHeroCompact(){
        compose.setContent {
            KadanTheme(darkTheme=true) {
                androidx.compose.material3.Surface {
                    androidx.compose.foundation.layout.Column {
                        com.azerostudio.kadan.ui.ProfileBanner(
                            com.azerostudio.kadan.experience.Mood.CALM,"Pratinjau QA","qa_preview","pose.working")
                        com.azerostudio.kadan.ui.LocalOverview(emptyList())
                    }
                }
            }
        }
        compose.onNodeWithText("@qa_preview").assertExists()
        compose.mainClock.advanceTimeBy(500)
        val dir=File(System.getProperty("kadan.screenshots.dir") ?: "build/screenshots")
        dir.mkdirs()
        compose.onRoot().captureRoboImage(File(dir,"profile-92.png"))
    }
}
