package com.azerostudio.kadan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import com.azerostudio.kadan.data.CustomCategory
import com.azerostudio.kadan.data.CustomCategoryDao
import com.azerostudio.kadan.data.CustomCategoryRepository
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.data.NoteDao
import com.azerostudio.kadan.data.NoteRepository
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.data.TaskDao
import com.azerostudio.kadan.data.TaskRepository
import com.azerostudio.kadan.ui.HomeScreen
import com.azerostudio.kadan.ui.KadanViewModel
import com.azerostudio.kadan.ui.theme.KadanTheme
import com.azerostudio.kadan.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Alur pengguna baru sampai simpan pertama, dengan notifikasi
 * ditolak + alarm tepat waktu mati: konfirmasi sesudah simpan harus
 * jujur ("belum siap muncul") dan menawarkan aksi ke pengaturan.
 *
 * Kelas terpisah dari ScreenshotTest dan tanpa native graphics:
 * flow ini tidak butuh render piksel, dan kombinasi native graphics
 * + animasi tak-berujung + advanceTimeBy besar pernah OOM di CI.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class FirstReminderFlowTest {

    @get:Rule
    val compose = createComposeRule()

    private fun emptyViewModel(): KadanViewModel {
        val taskDao = object : TaskDao {
            override fun observeAll(): Flow<List<Task>> = flowOf(emptyList())
            override suspend fun getAll(): List<Task> = emptyList()
            override suspend fun findOpenOccurrence(
                title: String, recurrence: String, dueDate: Long
            ): Task? = null
            override suspend fun getById(id: Long): Task? = null
            override suspend fun insert(task: Task): Long = 99L
            override suspend fun update(task: Task) {}
            override suspend fun delete(task: Task) {}
        }
        val noteDao = object : NoteDao {
            override fun observeAll(): Flow<List<Note>> = flowOf(emptyList())
            override suspend fun getAll(): List<Note> = emptyList()
            override suspend fun getById(id: Long): Note? = null
            override suspend fun findByTitle(title: String): Note? = null
            override suspend fun search(query: String): List<Note> = emptyList()
            override suspend fun count(): Int = 0
            override suspend fun insert(note: Note): Long = note.id
            override suspend fun update(note: Note) {}
            override suspend fun delete(note: Note) {}
        }
        val categoryDao = object : CustomCategoryDao {
            override fun observeAll(): Flow<List<CustomCategory>> = flowOf(emptyList())
            override suspend fun insert(category: CustomCategory): Long = 1
        }
        return KadanViewModel(
            repository = TaskRepository(taskDao),
            noteRepository = NoteRepository(noteDao),
            customCategoryRepository = CustomCategoryRepository(categoryDao)
        )
    }

    @Test
    fun firstReminderSaveWithPermissionsOff() {
        // Animasi tak-berujung Kadan: bekukan jam, majukan manual
        // sedikit sesudah tiap langkah.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = false) {
                HomeScreen(
                    viewModel = emptyViewModel(),
                    onOpenExactAlarmSettings = {},
                    onOpenNotificationSettings = {},
                    exactAlarmGranted = false,
                    notificationsGranted = false,
                    themeMode = ThemeMode.LIGHT,
                    darkTheme = false,
                    showReleaseNotes = false,
                    onThemeModeChange = {},
                    onDismissReleaseNotes = {}
                )
            }
        }
        // Aksi lewat semantics OnClick/SetText, bukan performClick:
        // performClick menunggu idle, dan animasi tak-berujung di
        // Home (kucing/streak) membuat idle tidak pernah datang —
        // di CI itu berputar sampai OOM (ShadowTrace menumpuk).
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithText("Tambah pengingat pertama")
            .performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Apa yang harus dilakukan?")
            .performSemanticsAction(SemanticsActions.SetText) {
                it(AnnotatedString("Bawa buku besok"))
            }
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithText("Simpan")
            .performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Tersimpan, tapi belum siap muncul").assertIsDisplayed()
        // Tombol aksi di dialog + banner Home di belakangnya memakai
        // label yang sama, jadi hitung minimal satu, bukan tepat satu.
        assertTrue(
            compose.onAllNodesWithText("Aktifkan notifikasi")
                .fetchSemanticsNodes().isNotEmpty()
        )
        compose.onNodeWithText("tidak akan tampil", substring = true).assertIsDisplayed()
        compose.onNodeWithText("WIB", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Mode pengingat: Notifikasi.", substring = true)
            .assertIsDisplayed()
    }
}
