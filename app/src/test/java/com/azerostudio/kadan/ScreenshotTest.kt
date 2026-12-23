package com.azerostudio.kadan

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createComposeRule
import com.azerostudio.kadan.data.CustomCategory
import com.azerostudio.kadan.data.CustomCategoryDao
import com.azerostudio.kadan.data.CustomCategoryRepository
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.data.NoteDao
import com.azerostudio.kadan.data.NoteRepository
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.data.TaskDao
import com.azerostudio.kadan.data.TaskRepository
import com.azerostudio.kadan.ui.AccessOnboarding
import com.azerostudio.kadan.ui.HomeScreen
import com.azerostudio.kadan.ui.KadanViewModel
import com.azerostudio.kadan.ui.notes.NotesScreen
import com.azerostudio.kadan.ui.theme.KadanTheme
import com.azerostudio.kadan.ui.theme.ThemeMode
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshot test dasar (test harness 2026-12-23): render layar
 * utama + Knote di JVM via Robolectric native graphics, simpan PNG
 * ke app/build/screenshots (di-upload sebagai artefak CI).
 *
 * Ini BUKAN golden/pixel-diff test — tujuannya bukti visual tiap
 * push + jaring pengaman kalau layar crash saat render. Data
 * contoh tetap (fake DAO), bukan database asli.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today: Long = LocalDate.now().toEpochDay()

    private val sampleTasks = listOf(
        Task(
            id = 1, title = "PR matematika bab 4", category = "PR",
            dueDate = today, dueTimeMinutes = 19 * 60,
            priority = Task.PRIORITY_TINGGI, createdAt = 1
        ),
        Task(
            id = 2, title = "Beli susu dan telur", category = "Belanja",
            dueDate = today, dueTimeMinutes = 16 * 60 + 30, createdAt = 2
        ),
        Task(
            id = 3, title = "Hafalan hadits 1", category = "Ibadah",
            dueDate = today + 1, recurrence = Task.RECURRENCE_HARIAN,
            isRecurring = true, createdAt = 3
        )
    )

    private val sampleNotes = listOf(
        Note(
            id = 1, title = "Ide proyek", pinned = true,
            body = "# Ide proyek\n\n- [ ] harness tes\n- [x] screenshot CI\n",
            createdAt = 1, updatedAt = 3
        ),
        Note(
            id = 2, title = "Belanja minggu ini",
            body = "- susu\n- telur\n- kopi\n",
            createdAt = 2, updatedAt = 2
        )
    )

    private fun fakeViewModel(tasks: List<Task> = sampleTasks): KadanViewModel {
        val taskDao = object : TaskDao {
            override fun observeAll(): Flow<List<Task>> = flowOf(tasks)
            override suspend fun getAll(): List<Task> = tasks
            override suspend fun findOpenOccurrence(
                title: String, recurrence: String, dueDate: Long
            ): Task? = null
            override suspend fun getById(id: Long): Task? =
                tasks.firstOrNull { it.id == id }
            override suspend fun insert(task: Task): Long = 99L
            override suspend fun update(task: Task) {}
            override suspend fun delete(task: Task) {}
        }
        val noteDao = object : NoteDao {
            override fun observeAll(): Flow<List<Note>> = flowOf(sampleNotes)
            override suspend fun getAll(): List<Note> = sampleNotes
            override suspend fun getById(id: Long): Note? =
                sampleNotes.firstOrNull { it.id == id }
            override suspend fun findByTitle(title: String): Note? =
                sampleNotes.firstOrNull { it.title.equals(title, ignoreCase = true) }
            override suspend fun search(query: String): List<Note> = sampleNotes
            override suspend fun count(): Int = sampleNotes.size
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

    /** Tangkap root semantics terbesar (dialog Knote punya root sendiri). */
    private fun captureLargestRoot(name: String) {
        compose.mainClock.advanceTimeBy(1_000)
        val roots: List<SemanticsNode> =
            compose.onAllNodes(isRoot(), useUnmergedTree = true)
                .fetchSemanticsNodes()
        assertTrue("tidak ada root semantics untuk $name", roots.isNotEmpty())
        val biggest = roots.maxByOrNull {
            it.boundsInRoot.width * it.boundsInRoot.height
        }!!
        val dir = File(
            System.getProperty("kadan.screenshots.dir") ?: "build/screenshots"
        )
        dir.mkdirs()
        val out = File(dir, name)
        // Roborazzi menggambar view langsung (native graphics), tidak
        // menunggu idle seperti captureToImage — animasi tak-berujung
        // Kadan bikin captureToImage ComposeTimeoutException di CI.
        compose
            .onNode(SemanticsMatcher("largestRoot") { it.id == biggest.id },
                useUnmergedTree = true)
            .captureRoboImage(out)
        println("SCREENSHOT $name ${out.length()} bytes -> ${out.absolutePath}")
        assertTrue("screenshot $name terlalu kecil: ${out.length()} bytes",
            out.length() > 10_000)
    }

    @Test
    fun homeLight() {
        // Animasi tak-berujung (kucing, countdown) bikin waitForIdle
        // tidak pernah idle — bekukan jam, majukan manual secukupnya.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = false) {
                HomeScreen(
                    viewModel = fakeViewModel(),
                    onOpenExactAlarmSettings = {},
                    onOpenNotificationSettings = {},
                    exactAlarmGranted = true,
                    themeMode = ThemeMode.LIGHT,
                    darkTheme = false,
                    showReleaseNotes = false,
                    onThemeModeChange = {},
                    onDismissReleaseNotes = {}
                )
            }
        }
        captureLargestRoot("home-light.png")
    }

    @Test
    fun homeDark() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true) {
                HomeScreen(
                    viewModel = fakeViewModel(),
                    onOpenExactAlarmSettings = {},
                    onOpenNotificationSettings = {},
                    exactAlarmGranted = true,
                    themeMode = ThemeMode.DARK,
                    darkTheme = true,
                    showReleaseNotes = false,
                    onThemeModeChange = {},
                    onDismissReleaseNotes = {}
                )
            }
        }
        captureLargestRoot("home-dark.png")
    }

    @Test
    fun knoteList() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = false) {
                NotesScreen(
                    notes = sampleNotes,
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
        captureLargestRoot("knote-list.png")
    }

    /** Onboarding instalasi baru: Lanjut terlihat tanpa scroll,
     *  aksesibilitas/overlay tidak diminta di sini. */
    @Test
    fun onboardingFirstInstall() {
        compose.mainClock.autoAdvance = false
        var continued = false
        compose.setContent {
            KadanTheme(darkTheme = false) {
                AccessOnboarding(
                    notificationsGranted = false,
                    exactAlarmGranted = false,
                    onNotifications = {},
                    onExactAlarm = {},
                    onContinue = { continued = true }
                )
            }
        }
        compose.onNodeWithText("Lanjut").assertIsDisplayed()
        compose.onNodeWithText("Notifikasi").assertIsDisplayed()
        compose.onNodeWithText("Alarm tepat waktu").assertIsDisplayed()
        compose.onAllNodesWithText("Aksesibilitas Kadan").assertCountEquals(0)
        compose.onAllNodesWithText("Tampil di atas aplikasi lain").assertCountEquals(0)
        captureLargestRoot("onboarding-first-install.png")
        compose.onNodeWithText("Lanjut").performClick()
        assertTrue("Lanjut harus bisa ditekan walau izin mati", continued)
    }

    /** Home kosong: pengingat berikutnya di atas streak, satu tombol
     *  utama tambah pengingat pertama. */
    @Test
    fun homeEmptyFirstReminder() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = false) {
                HomeScreen(
                    viewModel = fakeViewModel(emptyList()),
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
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Pengingat berikutnya").assertIsDisplayed()
        compose.onAllNodesWithText("Tambah pengingat pertama").assertCountEquals(1)
        val reminderY = compose.onNodeWithText("Pengingat berikutnya")
            .fetchSemanticsNode().boundsInRoot.top
        val streakY = compose.onNodeWithText("0 hari streak")
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            "Pengingat berikutnya ($reminderY) harus di atas streak ($streakY)",
            reminderY < streakY
        )
        captureLargestRoot("home-empty-first-reminder.png")
    }
}
