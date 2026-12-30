package com.azerostudio.kadan.ui

import com.azerostudio.kadan.ui.theme.LocalAppearance

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.focus.FocusDurations
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.focus.durationLabel
import com.azerostudio.kadan.notifications.ReminderScheduler
import com.azerostudio.kadan.ui.notes.NotesScreen
import com.azerostudio.kadan.ui.settings.AboutKadanPage
import com.azerostudio.kadan.ui.settings.CommunityPage
import com.azerostudio.kadan.ui.settings.FocusSettingsPage
import com.azerostudio.kadan.ui.settings.LicensePage
import com.azerostudio.kadan.ui.settings.FeatureDemoPage
import com.azerostudio.kadan.ui.settings.UpdatePage
import com.azerostudio.kadan.ui.theme.ThemeMode
import com.azerostudio.kadan.ui.theme.ThemePreferences
import com.azerostudio.kadan.ui.theme.screenEnterTransition
import com.azerostudio.kadan.ui.theme.screenExitTransition
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.azerostudio.kadan.ui.theme.KadanIcons

// v3.2.1: 5 halaman pager Home/Tasks/Calendar/Knote/Session.
internal enum class DashboardPage { Home, Tasks, Calendar, Knote, Session }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: KadanViewModel,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    exactAlarmGranted: Boolean,
    notificationsGranted: Boolean = true,
    accessibilityGranted: Boolean = true,
    onOpenAccessibilitySettings: () -> Unit = {},
    themeMode: ThemeMode,
    darkTheme: Boolean,
    showReleaseNotes: Boolean,
    updatePageRequest: Int = 0,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDismissReleaseNotes: () -> Unit
) {
    val tasks by viewModel.tasks.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val captureRequest by viewModel.captureRequest.collectAsState()
    val editingTask by viewModel.editingTask.collectAsState()
    val pendingDeleted by viewModel.pendingDeleted.collectAsState()
    val focusSessionTask by viewModel.focusSessionTask.collectAsState()
    val focusScreenRequested by viewModel.focusScreenRequested.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val notesRequested by viewModel.notesRequested.collectAsState()
    val streaksRequested by viewModel.streaksRequested.collectAsState()
    val customCategories by viewModel.customCategories.collectAsState()
    val noteTitleRequest by viewModel.noteTitleRequest.collectAsState()
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val reduceMotion by ThemePreferences.reduceMotionFlow(context)
        .collectAsState(initial = false)
    val sessions = remember(context) { FocusSessions.get(context) }
    val session by sessions.session.collectAsState()
    val blockedApps by sessions.blocked.collectAsState()
    // State countdown TIDAK dibaca di root (v2.0.4): dulu
    // `by produceState` + pembacaan di badan HomeScreen membuat
    // seluruh pohon (dashboard + LazyColumn) me-recompose tiap
    // detik selama sesi fokus. Sekarang hanya cabang layar fokus
    // yang membaca nilainya; dialog durasi memakai derivedState
    // yang hanya berubah saat boolean-nya berubah. Tick juga
    // diselaraskan ke batas detik (1x/detik, bukan polling 500 ms).
    val secondsRemainingState = key(session) {
        produceState(session?.secondsRemaining() ?: 0) {
            val current = session ?: return@produceState
            while (true) {
                value = current.secondsRemaining()
                if (value == 0) {
                    sessions.completeQuietMode(current)
                    break
                }
                delay(1_000L - (System.currentTimeMillis() % 1_000L))
            }
        }
    }
    val view = LocalView.current
    val snackbar = remember { SnackbarHostState() }
    val dashboardState = rememberSaveableStateHolder()
    val zone = KadanViewModel.ZONE

    val now by produceState(LocalDateTime.now(zone)) {
        while (true) {
            value = LocalDateTime.now(zone)
            delay((60 - value.second) * 1_000L)
        }
    }
    val today = now.toLocalDate()
    val todayEpoch = today.toEpochDay()
    val nowMinutes = now.hour * 60 + now.minute
    // Lambda + hasil turunan di-remember (v2.0.4): dulu dibuat baru
    // tiap recompose, jadi parameter dashboard/row selalu dianggap
    // berubah dan list tugas tidak pernah bisa skip recomposition.
    val overdue: (Task) -> Boolean = remember(todayEpoch, nowMinutes) {
        { task ->
            !task.isDone && (task.dueDate < todayEpoch ||
                (task.dueDate == todayEpoch && task.dueTimeMinutes?.let { it < nowMinutes } == true))
        }
    }
    val agenda = remember(tasks, todayEpoch, overdue, selectedCategory) {
        TaskAgenda(tasks.filter { selectedCategory == null || it.category == selectedCategory }, todayEpoch, overdue)
    }
    val nextTask = agenda.next

    var page by rememberSaveable { mutableStateOf(DashboardPage.Home) }
    var calendarDay by rememberSaveable { mutableStateOf(todayEpoch) }
    // Bukan rememberSaveable (v2.0.5): dialog tidak boleh hidup lagi
    // sendiri sesudah rotasi/rekreasi activity.
    var showCalendar by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showFeatureDemo by rememberSaveable { mutableStateOf(false) }
    var showDeviceInfo by rememberSaveable { mutableStateOf(false) }
    var showChat by rememberSaveable { mutableStateOf(false) }
    var showStreaks by rememberSaveable { mutableStateOf(false) }
    var knoteEditorOpen by remember { mutableStateOf(false) }
    var celebrateTask by remember { mutableStateOf(false) }
    var notesStartNew by rememberSaveable { mutableStateOf(false) }
    var notesOpenTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var showDataStructure by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showUpdatePage by rememberSaveable { mutableStateOf(false) }
    var showLicense by rememberSaveable { mutableStateOf(false) }
    var showCommunity by rememberSaveable { mutableStateOf(false) }
    var showFocusSettings by rememberSaveable { mutableStateOf(false) }
    var showFocus by rememberSaveable { mutableStateOf(session != null) }
    var chooseDuration by rememberSaveable { mutableStateOf(false) }
    // Konfirmasi sesudah simpan (form): tanggal, jam WIB, mode efektif.
    var savedReminder by remember { mutableStateOf<SavedReminderInfo?>(null) }

    val focusVisible = showFocus || focusScreenRequested || focusSessionTask != null
    val persistedSession = session
    val focusTask = if (persistedSession != null) {
        tasks.firstOrNull { it.id == persistedSession.taskId }
    } else {
        focusSessionTask ?: nextTask ?: tasks.firstOrNull { !it.isDone }
    }
    fun closeFocus() {
        showFocus = false
        chooseDuration = false
        viewModel.closeFocusSession()
    }

    SideEffect {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }
    LaunchedEffect(updatePageRequest) {
        if (updatePageRequest > 0) showUpdatePage = true
    }
    BackHandler(enabled = showUpdatePage || showFeatureDemo || focusVisible || page != DashboardPage.Home) {
        if (showUpdatePage) showUpdatePage = false
        else if (showFeatureDemo) showFeatureDemo = false
        else if (focusVisible) closeFocus() else page = DashboardPage.Home
    }

    // Widget "Knote" button / deep link: open knote once, then consume.
    LaunchedEffect(notesRequested) {
        if (notesRequested) {
            notesStartNew = false
            notesOpenTitle = null
            page = DashboardPage.Knote
            viewModel.consumeNotesRequest()
        }
    }

    LaunchedEffect(streaksRequested) {
        if (streaksRequested) {
            showStreaks = true
            viewModel.consumeStreaksRequest()
        }
    }

    // [[Judul]] di catatan tugas: buka Knote langsung ke knote itu.
    LaunchedEffect(noteTitleRequest) {
        val title = noteTitleRequest ?: return@LaunchedEffect
        notesStartNew = false
        notesOpenTitle = title
        page = DashboardPage.Knote
        viewModel.consumeNoteTitleRequest()
    }

    LaunchedEffect(pendingDeleted) {
        val deleted = pendingDeleted ?: return@LaunchedEffect
        val result = snackbar.showSnackbar(
            message = "\"${deleted.title}\" dihapus",
            actionLabel = "Urungkan",
            withDismissAction = true
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.restoreDeleted()
        } else {
            viewModel.clearPendingDeleted()
        }
    }

    val showDurationDialog by remember(chooseDuration, persistedSession) {
        derivedStateOf {
            chooseDuration &&
                (persistedSession == null || secondsRemainingState.value == 0)
        }
    }

    val tutor = remember { Tutor(context.getSharedPreferences("kadan_tutorials", 0)) }
    val actions = rememberFirstActions(tasks, notes.isNotEmpty(), session?.isDemo == false)
    var guide by rememberSaveable { mutableStateOf(false) }
    var welcome by rememberSaveable { mutableStateOf(false) }
    var replay by remember { mutableStateOf<Tour?>(null) }
    val paused = guide || welcome || showReleaseNotes || showSettings || showCalendar || showChat ||
        showAbout || showFocusSettings || showDeviceInfo || showDataStructure || showUpdatePage ||
        showCommunity || showLicense || showDurationDialog || savedReminder != null || captureRequest != null
    val route = when {
        paused || showFeatureDemo -> null
        showStreaks -> Tour.Streak
        focusVisible -> Tour.Focus
        page == DashboardPage.Knote && knoteEditorOpen -> null
        else -> when (page) {
            DashboardPage.Home -> Tour.Home
            DashboardPage.Tasks -> Tour.Tasks
            DashboardPage.Calendar -> Tour.Calendar
            DashboardPage.Knote -> Tour.Knote
            DashboardPage.Session -> Tour.Focus
        }
    }
    LaunchedEffect(route, paused, showFeatureDemo, knoteEditorOpen) {
        tutor.dismiss()
        tutor.demoVisible = !paused && (showFeatureDemo || knoteEditorOpen)
        if (!paused) {
            delay(380)
            if (replay == Tour.Editor && !knoteEditorOpen) return@LaunchedEffect
            tutor.open(replay ?: route, replay != null)
            replay = null
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalTutor provides tutor) {
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = focusVisible,
            transitionSpec = {
                screenEnterTransition(reduceMotion) togetherWith
                    screenExitTransition(reduceMotion)
            },
            label = "focusVsDashboard"
        ) { showFocusScreen ->
        if (showFocusScreen) {
            key(focusTask?.id) {
                val secondsRemaining = secondsRemainingState.value
                FocusSessionScreen(
                    task = focusTask,
                    tasksCount = tasks.count { !it.isDone },
                    remainingSeconds = secondsRemaining,
                    sessionFinished = persistedSession != null && secondsRemaining == 0,
                    sessionPaused = persistedSession?.isPaused == true,
                    totalSeconds = persistedSession?.totalSeconds ?: 0,
                    endsAtMillis = persistedSession?.endsAtMillis ?: 0L,
                    blockedPackages = blockedApps,
                    accessibilityGranted = accessibilityGranted,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    quietModeActive = sessions.isQuietModeActive,
                    onStartFocus = { chooseDuration = true },
                    onPauseFocus = { sessions.pause() },
                    onResumeFocus = { sessions.resume() },
                    onEndFocus = {
                        persistedSession?.let(sessions::clear)
                        closeFocus()
                    },
                    onOpenTaskList = {
                        closeFocus()
                        page = DashboardPage.Tasks
                    },
                    onOpenCapture = { viewModel.openCapture() },
                    onSnooze = { minutes ->
                        focusTask?.let { viewModel.snoozeTask(it, minutes) }
                        closeFocus()
                    },
                    onCompleteTask = { task ->
                        if (persistedSession != null && secondsRemaining == 0) {
                            viewModel.completeFocusedTask(task.id) {
                                sessions.clear(persistedSession)
                                closeFocus()
                            }
                        }
                    },
                )
            }
        } else {
            dashboardState.SaveableStateProvider("dashboard") {
                KadanDashboard(
                    page = page,
                    today = today,
                    calendarDate = LocalDate.ofEpochDay(calendarDay),
                    agenda = agenda,
                    isOverdue = overdue,
                    selectedCategory = selectedCategory,
                    exactAlarmGranted = exactAlarmGranted,
                    notificationsGranted = notificationsGranted,
                    darkTheme = darkTheme,
                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    onChooseCategory = viewModel::selectCategory,
                    // v2.0.5: masuk halaman Tugas terjadwal TIDAK
                    // membuka dialog kalender. Picker hanya terbuka
                    // saat tanggalnya diketuk (onChooseDate di bawah).
                    onChangePage = { destination -> page = destination },
                    onChooseDate = { showCalendar = true },
                    onOpenSettings = { showSettings = true },
                    onOpenNotes = {
                        notesStartNew = false
                        notesOpenTitle = null
                        page = DashboardPage.Knote
                    },
                    notes = notes,
                    onOpenChat = { showChat = true },
                    onCreateNote = {
                        notesStartNew = true
                        notesOpenTitle = null
                        page = DashboardPage.Knote
                    },
                    onAddTask = { viewModel.openCapture() },
                    customCategories = customCategories,
                    totalTaskCount = tasks.size,
                    onOpenNoteLink = viewModel::requestNoteByTitle,
                    onOpenTask = viewModel::openEdit,
                    onToggleTask = { task ->
                        if (!task.isDone) celebrateTask = true
                        viewModel.toggleDone(task)
                    },
                    onFocusTask = { task ->
                        showFocus = true
                        if (session == null) {
                            viewModel.openFocusSessionForTask(task)
                            chooseDuration = true
                        }
                    },
                    onOpenFocus = { page = DashboardPage.Session },
                    allTasks = tasks,
                    reduceMotion = reduceMotion,
                    onOpenStreaks = { showStreaks = true },
                    // Editor Knote terbuka: swipe pager mati supaya
                    // gesture tidak mengganggu menulis/seleksi teks.
                    firstSteps = {
                        FirstSteps(actions) { action ->
                            when (action) {
                                0, 1 -> viewModel.openCapture()
                                2 -> page = DashboardPage.Tasks
                                3 -> page = DashboardPage.Session
                                4 -> page = DashboardPage.Knote
                            }
                        }
                    },
                    knoteEditorOpen = page == DashboardPage.Knote && knoteEditorOpen,
                    knoteContent = {
                        NotesScreen(
                            notes = notes,
                            onCreateNote = viewModel::createNote,
                            onSaveNote = viewModel::saveNote,
                            onTogglePinned = viewModel::toggleNotePinned,
                            onDeleteNote = viewModel::deleteNote,
                            onUpdateNote = viewModel::updateNote,
                            onDuplicateNote = viewModel::duplicateNote,
                            onBack = {
                                page = DashboardPage.Home
                                notesStartNew = false
                                notesOpenTitle = null
                            },
                            editorTutorial = replay == Tour.Editor,
                            startWithNewNote = notesStartNew,
                            openNoteTitle = notesOpenTitle,
                            isActivePage = page == DashboardPage.Knote,
                            onEditorOpenChange = { knoteEditorOpen = it },
                            onImportNotes = viewModel::importNotes
                        )
                    },
                    sessionContent = {
                        key(focusTask?.id) {
                            val secondsRemaining = secondsRemainingState.value
                            FocusSessionScreen(
                                task = focusTask,
                                tasksCount = tasks.count { !it.isDone },
                                remainingSeconds = secondsRemaining,
                                sessionFinished =
                                    persistedSession != null && secondsRemaining == 0,
                                sessionPaused = persistedSession?.isPaused == true,
                                totalSeconds = persistedSession?.totalSeconds ?: 0,
                                endsAtMillis = persistedSession?.endsAtMillis ?: 0L,
                                blockedPackages = blockedApps,
                                accessibilityGranted = accessibilityGranted,
                                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                                quietModeActive = sessions.isQuietModeActive,
                                onStartFocus = { chooseDuration = true },
                                onPauseFocus = { sessions.pause() },
                                onResumeFocus = { sessions.resume() },
                                onEndFocus = {
                                    persistedSession?.let(sessions::clear)
                                    closeFocus()
                                    page = DashboardPage.Home
                                },
                                onOpenTaskList = { page = DashboardPage.Tasks },
                                onOpenCapture = { viewModel.openCapture() },
                                onSnooze = { minutes ->
                                    focusTask?.let { viewModel.snoozeTask(it, minutes) }
                                    closeFocus()
                                    page = DashboardPage.Home
                                },
                                onCompleteTask = { task ->
                                    if (persistedSession != null &&
                                        secondsRemaining == 0
                                    ) {
                                        viewModel.completeFocusedTask(task.id) {
                                            sessions.clear(persistedSession)
                                            closeFocus()
                                            page = DashboardPage.Home
                                        }
                                    }
                                }
                            )
                        }
                    }
                )
            }
        }
        }

        if (celebrateTask) {
            LaunchedEffect(Unit) {
                delay(1_400)
                celebrateTask = false
            }
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    KadanLottie(
                        rawRes = com.azerostudio.kadan.R.raw.lottie_task_complete,
                        fallbackIcon = KadanIcons.Check.solid,
                        contentDescription = "Tugas selesai",
                        modifier = Modifier.height(120.dp).fillMaxWidth(0.4f),
                        reduceMotion = reduceMotion,
                        iterations = 1
                    )
                    androidx.compose.foundation.Image(
                        colorFilter = LocalAppearance.current.artFilter,
                        painter = androidx.compose.ui.res.painterResource(
                            com.azerostudio.kadan.R.drawable.kadan_pose_checklist
                        ),
                        contentDescription = null,
                        modifier = Modifier.height(84.dp).fillMaxWidth(0.3f)
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = if (focusVisible) 16.dp else 104.dp)
        )
    }

    if (showSettings) {
        KadanSettingsSheet(
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            sessions = sessions,
            tasks = tasks,
            exactAlarmGranted = exactAlarmGranted,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onOpenFocusSettings = {
                showSettings = false
                showFocusSettings = true
            },
            onOpenAbout = {
                showSettings = false
                showAbout = true
            },
            onOpenGuide = { showSettings = false; guide = true },
            onOpenFeatureDemo = {
                showSettings = false
                showFeatureDemo = true
            },
            onOpenUpdates = {
                showSettings = false
                showUpdatePage = true
            },
            onOpenLicense = {
                showSettings = false
                showLicense = true
            },
            onOpenCommunity = {
                showSettings = false
                showCommunity = true
            },
            onOpenDeviceInfo = {
                showSettings = false
                showDeviceInfo = true
            },
            onOpenNotes = {
                showSettings = false
                notesStartNew = false
                page = DashboardPage.Knote
            },
            onOpenDataStructure = {
                showSettings = false
                showDataStructure = true
            },
            onOpenStreaks = {
                showSettings = false
                showStreaks = true
            },
            onDismiss = { showSettings = false },
            reduceMotion = reduceMotion,
            onReduceMotionChange = { reduce ->
                scope.launch { ThemePreferences.setReduceMotion(context, reduce) }
            }
        )
    }

    AnimatedVisibility(
        visible = showDeviceInfo,
        enter = screenEnterTransition(reduceMotion),
        exit = screenExitTransition(reduceMotion)
    ) {
        DeviceInfoScreen(onBack = { showDeviceInfo = false })
    }

    AnimatedVisibility(
        visible = showUpdatePage,
        enter = screenEnterTransition(reduceMotion),
        exit = screenExitTransition(reduceMotion)
    ) {
        UpdatePage(onBack = { showUpdatePage = false })
    }

    AnimatedVisibility(
        visible = showFeatureDemo,
        enter = screenEnterTransition(reduceMotion),
        exit = screenExitTransition(reduceMotion)
    ) {
        FeatureDemoPage(
            reduceMotion = reduceMotion,
            onBack = { showFeatureDemo = false }
        )
    }

    AnimatedVisibility(
        visible = showChat,
        enter = screenEnterTransition(reduceMotion),
        exit = screenExitTransition(reduceMotion)
    ) {
        ChatScreen(
            tasks = tasks,
            customCategoryLabels = customCategories.map { it.label },
            notificationsGranted = notificationsGranted,
            exactAlarmGranted = exactAlarmGranted,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
            onSaveDraft = { draft, onSaved ->
                viewModel.saveTask(
                    draft.title, draft.categoryLabel, "",
                    draft.dueDateEpochDay, draft.dueTimeMinutes,
                    draft.priority, draft.recurrence,
                    draft.reminderMode, draft.reminderOffsetMinutes, null,
                    onSaved = onSaved
                )
            },
            onBack = { showChat = false }
        )
    }

    AnimatedVisibility(
        visible = showStreaks,
        enter = screenEnterTransition(reduceMotion),
        exit = screenExitTransition(reduceMotion)
    ) {
        StreaksScreen(
            tasks = tasks,
            reduceMotion = reduceMotion,
            onBack = { showStreaks = false }
        )
    }

    AnimatedVisibility(
        visible = showAbout,
        enter = screenEnterTransition(reduceMotion),
        exit = screenExitTransition(reduceMotion)
    ) {
        AboutKadanPage(onBack = { showAbout = false })
    }

    AnimatedVisibility(
        visible = showLicense,
        enter = screenEnterTransition(reduceMotion),
        exit = screenExitTransition(reduceMotion)
    ) {
        LicensePage(onBack = { showLicense = false })
    }

    AnimatedVisibility(
        visible = showCommunity,
        enter = screenEnterTransition(reduceMotion),
        exit = screenExitTransition(reduceMotion)
    ) {
        CommunityPage(onBack = { showCommunity = false })
    }

    AnimatedVisibility(
        visible = showFocusSettings,
        enter = screenEnterTransition(reduceMotion),
        exit = screenExitTransition(reduceMotion)
    ) {
        FocusSettingsPage(
            sessions = sessions,
            exactAlarmGranted = exactAlarmGranted,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onBack = { showFocusSettings = false }
        )
    }

    AnimatedVisibility(
        visible = showDataStructure,
        enter = screenEnterTransition(reduceMotion),
        exit = screenExitTransition(reduceMotion)
    ) {
        DataStructureScreen(onBack = { showDataStructure = false })
    }

    if (showDurationDialog) {
        // v2.0.12: dialog durasi dibuat proporsional + stabil --
        // lebar minimum tetap, tiap pilihan baris penuh setinggi
        // sama. Dulu tinggi/lebar dialog wrap-content mengikuti
        // tombol teks kecil, jadi layout-nya menyusut + glitch.
        AlertDialog(
            onDismissRequest = { chooseDuration = false },
            modifier = Modifier.widthIn(min = 300.dp, max = 420.dp),
            title = { Text("Pilih durasi fokus", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(min = 196.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val durations = FocusDurations + if (sessions.isDebuggable) listOf(10) else emptyList()
                    durations.forEach { seconds ->
                        Surface(
                            onClick = {
                                sessions.start(focusTask?.id, seconds)
                                chooseDuration = false
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) {
                            Box(
                                Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (seconds == 10) "10 detik (uji)" else durationLabel(seconds),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { chooseDuration = false }) { Text("Batal") }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    if (showCalendar) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(calendarDay)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showCalendar = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picker.selectedDateMillis?.let { calendarDay = Math.floorDiv(it, 86_400_000L) }
                        showCalendar = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showCalendar = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = picker, showModeToggle = false)
        }
    }

    captureRequest?.let { category ->
        CaptureSheet(
            initialCategoryLabel = category,
            initialDay = calendarDay.takeIf { page == DashboardPage.Calendar },
            editingTask = editingTask,
            customCategories = customCategories,
            onAddCategory = viewModel::addCustomCategory,
            onDismiss = viewModel::closeCapture,
            onSave = { title, categoryLabel, notes, dueDate, dueTime, priority, recurrence, reminderMode, reminderOffset ->
                viewModel.saveTask(
                    title, categoryLabel, notes, dueDate, dueTime,
                    priority, recurrence, reminderMode, reminderOffset, editingTask,
                    onSaved = { saved, exactScheduled ->
                        savedReminder = savedReminderInfo(
                            saved, notificationsGranted, exactAlarmGranted, exactScheduled
                        )
                    }
                )
            },
            onDelete = { editingTask?.let(viewModel::delete) }
        )
    }

    savedReminder?.let { info ->
        SavedReminderDialog(
            info = info,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
            onDismiss = { savedReminder = null }
        )
    }

    if (showReleaseNotes) {
        KadanUpdateCard(onDismiss = onDismissReleaseNotes)
    }
    if (!paused) Spotlight(tutor, reduceMotion)
    if (guide && !welcome) GuideCenter(tutor, { guide = false }, { welcome = true }) { selection ->
        guide = false
        replay = selection
        when (selection) {
            Tour.Home -> page = DashboardPage.Home
            Tour.Tasks -> page = DashboardPage.Tasks
            Tour.Calendar -> page = DashboardPage.Calendar
            Tour.Focus -> page = DashboardPage.Session
            Tour.Knote -> page = DashboardPage.Knote
            Tour.Editor -> page = DashboardPage.Knote
            Tour.Streak -> showStreaks = true
            Tour.Widget, Tour.Island, Tour.Access -> showFeatureDemo = true
        }
    }
    if (welcome) {
        var preview by remember { mutableStateOf(themeMode) }
        var motion by remember { mutableStateOf(reduceMotion) }
        BackHandler { welcome = false }
        com.azerostudio.kadan.ui.theme.KadanTheme(when (preview) {
            ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            ThemeMode.DARK, ThemeMode.MONOCHROME -> true
            ThemeMode.LIGHT -> false
        }, monochrome = preview == ThemeMode.MONOCHROME) {
            EmberWelcome(null, preview, motion, { preview = it }, { motion = it }) { welcome = false }
        }
    }
    }
}
