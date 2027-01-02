package com.azerostudio.kadan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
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
import com.azerostudio.kadan.ui.KadanSplashVisual
import com.azerostudio.kadan.ui.SavedReminderDialog
import com.azerostudio.kadan.ui.savedReminderInfo
import com.azerostudio.kadan.ui.KadanViewModel
import com.azerostudio.kadan.ui.StreaksScreen
import com.azerostudio.kadan.ui.notes.NotesScreen
import com.azerostudio.kadan.BuildConfig
import com.azerostudio.kadan.ui.settings.AboutKadanPage
import com.azerostudio.kadan.ui.settings.CommunityPage
import com.azerostudio.kadan.ui.settings.LicensePage
import com.azerostudio.kadan.ui.settings.SettingsGroup
import com.azerostudio.kadan.ui.settings.SettingsGroupLabel
import com.azerostudio.kadan.ui.settings.SettingsInfoRow
import com.azerostudio.kadan.ui.settings.SettingsNavRow
import com.azerostudio.kadan.ui.settings.SettingsRowDivider
import com.azerostudio.kadan.ui.settings.SettingsSubpage
import com.azerostudio.kadan.ui.settings.SettingsToggleRow
import com.azerostudio.kadan.ui.theme.KadanIcons
import com.azerostudio.kadan.ui.theme.EmberTokens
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
            override suspend fun insert(task: Task): Long = task.id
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
    @Config(qualifiers = "w320dp-h780dp")
    fun leagueTierPreviewIsNonTransactional(){
        compose.setContent {
            KadanTheme(darkTheme=true){
                com.azerostudio.kadan.ui.LeaguePreview(true)
            }
        }
        listOf("Spark","Ember","Blaze","Inferno","Nova","Eternal").forEach { name ->
            compose.onNodeWithText("Demo promosi · "+name).assertExists()
            captureLargestRoot("league-"+name+".png")
            compose.onNodeWithText("Pratinjau rank berikutnya").performClick()
        }
    }

    @Test
    fun offlineFlameTiers() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val composition = com.airbnb.lottie.LottieCompositionFactory.fromRawResSync(context, R.raw.lottie_flame)
        assertTrue("Local flame composition failed", composition.value != null && composition.value!!.duration > 0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(EmberTokens.Background)) {
                    com.azerostudio.kadan.ui.theme.StreakFlameTier.entries.chunked(2).forEach { tiers ->
                        androidx.compose.foundation.layout.Row {
                            tiers.forEach { tier ->
                                com.azerostudio.kadan.ui.EmberFlame(tier, inactive = false, reduceMotion = true)
                            }
                        }
                    }
                    com.azerostudio.kadan.ui.EmberFlame(
                        com.azerostudio.kadan.ui.theme.StreakFlameTier.SPARK, inactive = true, reduceMotion = true
                    )
                }
            }
        }
        captureLargestRoot("flame-tiers.png")
        val dir = File(System.getProperty("kadan.screenshots.dir") ?: "build/screenshots")
        val image = android.graphics.BitmapFactory.decodeFile(File(dir, "flame-tiers.png").path)
        // At mdpi, compare rendered artwork only. Glow stays below this threshold.
        val colors = mutableListOf<Pair<Int, Int>>()
        listOf(96, 100, 104, 109, 114, 120, 72).forEachIndexed { index, target ->
            val box = android.graphics.Rect()
            var green = 0
            var blue = 0
            var count = 0
            for (y in 0 until 136) for (x in 0 until 136) {
                val pixel = image.getPixel(index % 2 * 136 + x, index / 2 * 136 + y)
                if (android.graphics.Color.red(pixel) < if (index == 6) 85 else 145) continue
                box.union(x, y, x + 1, y + 1)
                green += android.graphics.Color.green(pixel)
                blue += android.graphics.Color.blue(pixel)
                count++
            }
            assertTrue("Tier $index visible pixels $box, expected $target", box.height() in target-2..target+2)
            assertTrue("Tier $index clipped: $box", box.left >= 4 && box.top >= 4 &&
                box.right <= 132 && box.bottom <= 132)
            assertTrue("Tier $index distorted: $box", box.width().toFloat() / box.height() in .69f.. .80f)
            if (index < 6) {
                val mean = green / count to blue / count
                assertTrue("Tier $index colors too close: $colors vs $mean", colors.all {
                    kotlin.math.abs(it.first - mean.first) + kotlin.math.abs(it.second - mean.second) >= 12
                })
                colors.add(mean)
            }
        }
    }

    @Test
    fun flamePreviewControls() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = false) {
                com.azerostudio.kadan.ui.settings.StreakDemoCard(reduceMotion = false)
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Tidak aktif").performClick()
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("Putar animasi streak").assertIsNotEnabled()
        for (tier in com.azerostudio.kadan.ui.theme.StreakFlameTier.entries) {
            val chip = compose.onNodeWithText("${tier.label} · ${tier.minDays}+")
            chip.performClick()
            compose.mainClock.advanceTimeBy(250)
            chip.assertIsSelected()
            compose.onNodeWithContentDescription("Api ${tier.label}").assertExists()
        }
        compose.onNodeWithText("Ulangi otomatis").performClick()
        compose.onNodeWithText("Putar animasi streak").performClick()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Hentikan animasi").performClick()
        captureLargestRoot("flame-preview-light.png")
    }

    @Test
    @Config(qualifiers = "w320dp-h780dp")
    fun streaksCompactLight() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = false) {
                StreaksScreen(tasks = emptyList(), reduceMotion = true, onBack = {})
            }
        }
        captureLargestRoot("streaks-compact-light.png")
        val dir = File(System.getProperty("kadan.screenshots.dir") ?: "build/screenshots")
        val image = android.graphics.BitmapFactory.decodeFile(File(dir, "streaks-compact-light.png").path)
        // The compact, stacked layout should center the inactive artwork within the card.
        val flame = android.graphics.Rect()
        for (y in 90 until 210) for (x in 32 until image.width - 32) {
            if (android.graphics.Color.red(image.getPixel(x, y)) < 200) flame.union(x, y, x + 1, y + 1)
        }
        assertTrue("Off-center inactive flame: $flame", kotlin.math.abs(flame.centerX() - image.width / 2) <= 2)
        assertTrue("Inactive height: $flame", flame.height() in 70..74)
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

    /** Instalasi baru, notifikasi+alarm ditolak: Lanjut terlihat tanpa scroll. */
    @Test
    fun homeSilver() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true, monochrome = true) {
                HomeScreen(
                    viewModel = fakeViewModel(),
                    onOpenExactAlarmSettings = {},
                    onOpenNotificationSettings = {},
                    exactAlarmGranted = true,
                    themeMode = ThemeMode.MONOCHROME,
                    darkTheme = true,
                    showReleaseNotes = false,
                    onThemeModeChange = {},
                    onDismissReleaseNotes = {}
                )
            }
        }
        captureLargestRoot("home-silver.png")
    }

    /** Instalasi baru, notifikasi+alarm ditolak: Lanjut terlihat tanpa scroll. */
    @Test
    fun onboardingIzinDitolak() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = false) {
                AccessOnboarding(
                    notificationsGranted = false,
                    exactAlarmGranted = false,
                    onNotifications = {},
                    onExactAlarm = {},
                    onContinue = {}
                )
            }
        }
        captureLargestRoot("onboarding-izin-ditolak.png")
    }

    /** Home kosong instalasi baru: satu tombol utama pengingat pertama. */
    @Test
    fun homeKosongPengingatPertama() {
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
        captureLargestRoot("home-kosong.png")
    }

    /** Konfirmasi simpan saat notifikasi mati + alarm tidak tepat. */
    @Test
    fun konfirmasiSimpanIzinMati() {
        compose.mainClock.autoAdvance = false
        val task = Task(
            id = 9, title = "Bawa buku", category = "PR",
            dueDate = today + 1, dueTimeMinutes = 7 * 60, createdAt = 9
        )
        compose.setContent {
            KadanTheme(darkTheme = false) {
                SavedReminderDialog(
                    info = savedReminderInfo(task, false, false, false),
                    onOpenNotificationSettings = {},
                    onOpenExactAlarmSettings = {},
                    onDismiss = {}
                )
            }
        }
        captureLargestRoot("konfirmasi-simpan-izin-mati.png")
    }

    @Test
    fun welcomePages() {
        val prefs = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("test_welcome_only", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true) {
                com.azerostudio.kadan.ui.EmberWelcome(prefs, ThemeMode.DARK, false, {}, {}, {})
            }
        }
        for (page in 1..6) {
            captureLargestRoot("welcome-$page.png")
            if (page < 6) compose.onNodeWithText("Lanjut").performClick()
        }
        compose.onNodeWithText("Mulai pakai Kadan").assertExists()
        compose.onNodeWithText("Lewati").assertExists()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun compactWelcomeReducedMotion() {
        val prefs = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("test_compact_welcome_only", android.content.Context.MODE_PRIVATE)
        prefs.edit().putInt("welcome_step", 4).commit()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = false) {
                com.azerostudio.kadan.ui.EmberWelcome(prefs, ThemeMode.LIGHT, true, {}, {}, {})
            }
        }
        captureLargestRoot("welcome-small-light.png")
        compose.onNodeWithText("Lanjut").performClick()
        compose.mainClock.advanceTimeBy(200)
        compose.onNodeWithText("Mulai pakai Kadan").assertExists()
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

    @Test
    fun knoteEditor() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true) {
                NotesScreen(
                    notes = sampleNotes,
                    onCreateNote = { _, _, onCreated -> onCreated(99) },
                    onSaveNote = { _, _, _ -> },
                    onTogglePinned = {},
                    onDeleteNote = {},
                    onUpdateNote = {},
                    onDuplicateNote = { _, _, onCreated -> onCreated(100) },
                    onBack = {},
                    openNoteTitle = "Ide proyek"
                )
            }
        }
        captureLargestRoot("knote-editor.png")
    }

    @Test
    fun soundProfiles() {
        compose.mainClock.autoAdvance=false
        compose.setContent {
            KadanTheme(darkTheme=true) {
                androidx.compose.material3.Surface { com.azerostudio.kadan.ui.SoundSettings(emptyList()) }
            }
        }
        captureLargestRoot("sound-profiles.png")
    }

    @Test
    fun visualNote() {
        compose.mainClock.autoAdvance=false
        compose.setContent {
            KadanTheme(darkTheme=true) {
                NotesScreen(notes=sampleNotes.map { it.copy(body="## Rencana akhir pekan\n**Sabtu** · *Pagi*\n- [x] Beli kopi\n- [ ] Siapkan kamera\n> Jelajahi kota\n[Catatan](https://kadan.my.id)") },
                    onCreateNote={ _,_,done -> done(99) }, onSaveNote={ _,_,_ -> }, onTogglePinned={},
                    onDeleteNote={}, onUpdateNote={}, onDuplicateNote={ _,_,done -> done(100) }, onBack={},
                    openNoteTitle="Ide proyek")
            }
        }
        compose.mainClock.advanceTimeBy(1200)
        compose.onNodeWithContentDescription("Mode Tulis").performClick()
        captureLargestRoot("visual-note.png")
    }

    @Test
    fun streaksPage() {
        compose.mainClock.autoAdvance = false
        val doneTasks = (0..9).map { offset ->
            val at = LocalDate.now().minusDays(offset.toLong())
                .atTime(10, 0).atZone(java.time.ZoneId.of("Asia/Jakarta"))
                .toInstant().toEpochMilli()
            Task(
                id = 100L + offset, title = "Selesai $offset", category = "PR",
                dueDate = today - offset, isDone = true, completedAt = at,
                createdAt = offset.toLong()
            )
        }
        compose.setContent {
            KadanTheme(darkTheme = true) {
                StreaksScreen(tasks = doneTasks, onBack = {})
            }
        }
        captureLargestRoot("streaks.png")
    }

    @Test
    fun splashDark() {
        // Bukti visual splash Compose: background #101014, logo resmi
        // Ember (kadan_logo_mark), tanpa maskot biru legacy.
        //
        // KadanSplash sendiri auto-dismiss dalam ~250ms, jadi kalau
        // di-screenshot lewat KadanSplash hasilnya kosong. Yang dirender
        // adalah KadanSplashVisual (isi visual yang sama, dipakai juga
        // oleh KadanSplash) dengan enter = 1f supaya deterministik.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true) {
                Box(Modifier.fillMaxSize().background(EmberTokens.Background)) {
                    KadanSplashVisual(enter = 1f, modifier = Modifier.fillMaxSize())
                }
            }
        }
        captureLargestRoot("splash-dark.png")
    }

    @Test
    fun aboutPage() {
        // Subpage Tentang Kadan: kartu identitas, filosofi, sejarah,
        // fitur, developer, changelog, versi build nyata dari BuildConfig.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true) {
                AboutKadanPage(onBack = {})
            }
        }
        captureLargestRoot("about.png")
    }

    @Test
    fun aboutPageLight() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = false) {
                AboutKadanPage(onBack = {})
            }
        }
        captureLargestRoot("about-light.png")
    }

    @Test
    fun licensePage() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true) {
                LicensePage(onBack = {})
            }
        }
        captureLargestRoot("license.png")
    }

    @Test
    fun communityPage() {
        // Tanpa jaringan di Robolectric: halaman harus tetap render
        // (state Loading lalu Unavailable), bukan crash atau kosong.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true) {
                CommunityPage(onBack = {})
            }
        }
        captureLargestRoot("community.png")
    }

    @Test
    fun settingsGroupedComponents() {
        // Komponen list bergaya iOS Settings di dalam tema Ember.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KadanTheme(darkTheme = true) {
                SettingsSubpage(title = "Pengaturan", onBack = {}) {
                    SettingsGroupLabel("Tampilan")
                    SettingsGroup {
                        SettingsNavRow(
                            icon = KadanIcons.Moon.solid,
                            title = "Tema",
                            subtitle = "Ikut sistem, atau pilih sendiri",
                            value = "Gelap",
                            onClick = {}
                        )
                        SettingsRowDivider()
                        SettingsToggleRow(
                            icon = KadanIcons.Eye.solid,
                            title = "Kurangi animasi",
                            subtitle = "Transisi dan efek gerak dipersingkat",
                            checked = true,
                            onCheckedChange = {}
                        )
                    }
                    SettingsGroupLabel("Tentang")
                    SettingsGroup {
                        SettingsInfoRow("Versi", BuildConfig.VERSION_NAME)
                        SettingsRowDivider()
                        SettingsInfoRow("Build", BuildConfig.VERSION_CODE.toString())
                    }
                }
            }
        }
        captureLargestRoot("settings-components.png")
    }
}
