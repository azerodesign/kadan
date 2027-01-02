package com.azerostudio.kadan.ui

import com.azerostudio.kadan.experience.CompanionView
import com.azerostudio.kadan.experience.Mood

import com.azerostudio.kadan.ui.theme.LocalAppearance

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Category
import com.azerostudio.kadan.data.CustomCategory
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.notifications.ReminderScheduler
import com.azerostudio.kadan.ui.theme.DarkDashboardColors
import com.azerostudio.kadan.ui.theme.DashboardDeepOcean
import com.azerostudio.kadan.ui.theme.DashboardIce
import com.azerostudio.kadan.ui.theme.DashboardNav
import com.azerostudio.kadan.ui.theme.DashboardNavInk
import com.azerostudio.kadan.ui.theme.DashboardOcean
import com.azerostudio.kadan.ui.theme.LightDashboardColors
import com.azerostudio.kadan.ui.theme.pageEnterTransition
import com.azerostudio.kadan.ui.theme.pageExitTransition
import com.azerostudio.kadan.ui.theme.pressScale
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.azerostudio.kadan.ui.theme.KadanIcons

private val SilverDashboard = com.azerostudio.kadan.ui.theme.SilverScheme.let { com.azerostudio.kadan.ui.theme.DashboardColors(it.background,it.surface,it.onSurface,it.onSurfaceVariant,it.outlineVariant,it.primary,it.surfaceContainerHigh) }
private val DashboardPalette = staticCompositionLocalOf { LightDashboardColors }
// Typography terpusat v3.2.3: Manrope UI (lihat ui/theme/Type.kt).
private val Jakarta = com.azerostudio.kadan.ui.theme.KadanFonts.Manrope
private val Indonesian = Locale.forLanguageTag("id-ID")
private val DashboardDate = DateTimeFormatter.ofPattern("EEEE, d MMMM", Indonesian)
private val DashboardTime = DateTimeFormatter.ofPattern("HH.mm", Indonesian)
private val PanelShape = RoundedCornerShape(12.dp)
private val PanelTop = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
private val PanelBottom = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)

@Composable
internal fun KadanDashboard(
    page: DashboardPage,
    today: LocalDate,
    calendarDate: LocalDate,
    agenda: TaskAgenda,
    isOverdue: (Task) -> Boolean,
    selectedCategory: String?,
    exactAlarmGranted: Boolean,
    notificationsGranted: Boolean = true,
    darkTheme: Boolean,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit = {},
    onChooseCategory: (String?) -> Unit,
    onChangePage: (DashboardPage) -> Unit,
    onChooseDate: () -> Unit,
    onOpenSettings: () -> Unit,
    onProfile: () -> Unit = onOpenSettings,
    onOpenNotes: () -> Unit,
    onOpenChat: () -> Unit = {},
    notes: List<Note>,
    onCreateNote: () -> Unit,
    onAddTask: () -> Unit,
    customCategories: List<CustomCategory> = emptyList(),
    totalTaskCount: Int,
    onOpenNoteLink: (String) -> Unit = {},
    onOpenTask: (Task) -> Unit,
    onToggleTask: (Task) -> Unit,
    onFocusTask: (Task) -> Unit,
    onOpenFocus: () -> Unit,
    allTasks: List<Task> = agenda.scheduledToday,
    reduceMotion: Boolean = false,
    knoteContent: @Composable () -> Unit = {},
    sessionContent: @Composable () -> Unit = {},
    onOpenStreaks: () -> Unit = {},
    firstSteps: @Composable () -> Unit = {},
    knoteEditorOpen: Boolean = false
) {
    val colors = if (LocalAppearance.current.mono) SilverDashboard else if (darkTheme) DarkDashboardColors else LightDashboardColors
    val todayTasks = agenda.scheduledToday
    val nextTask = agenda.next
    var priorityFirst by rememberSaveable { mutableStateOf(false) }
    var showCompleted by rememberSaveable { mutableStateOf(false) }

    // v3.2.2 SATU sumber state navigasi: pagerState. Navbar membaca
    // pagerState.currentPage (sinkron real-time saat swipe), klik
    // navbar menganimasikan pager, dan `page` dari parent hanya
    // permintaan eksternal (deep link/back/widget). lastNotified
    // membedakan permintaan eksternal dari notifikasi pager sendiri
    // supaya tidak ada perpindahan ganda / route mismatch.
    // Urutan tetap: Home-Tasks-Calendar-Knote-Session (enum).
    val pagerState = rememberPagerState(initialPage = page.ordinal) {
        DashboardPage.entries.size
    }
    val pagerScope = rememberCoroutineScope()
    var lastNotified by remember { mutableStateOf(page) }
    LaunchedEffect(page) {
        if (page != lastNotified) {
            lastNotified = page
            if (pagerState.settledPage != page.ordinal) {
                if (reduceMotion) pagerState.scrollToPage(page.ordinal) else pagerState.animateScrollToPage(page.ordinal)
            }
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { settled ->
            val destination = DashboardPage.entries[settled]
            if (destination != lastNotified) {
                lastNotified = destination
                onChangePage(destination)
            }
        }
    }

    CompositionLocalProvider(DashboardPalette provides colors) {
        Box(Modifier.fillMaxSize().background(colors.background).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                    // 1 saja: halaman tetangga siap digeser tanpa
                    // meng-compose halaman jauh (dulu 2 membuat
                    // Knote ikut hidup saat masih di Calendar).
                    beyondViewportPageCount = 1,
                    userScrollEnabled = !knoteEditorOpen,
                    key = { it }
                ) { pageIndex ->
                    val currentPage = DashboardPage.entries[pageIndex]
                    when (currentPage) {
                        DashboardPage.Knote -> knoteContent()
                        DashboardPage.Session -> sessionContent()
                        else -> {
                            val pageTasks = remember(allTasks, currentPage, calendarDate, selectedCategory, priorityFirst) {
                                orderTasks(allTasks.filter {
                                    (currentPage != DashboardPage.Calendar || it.dueDate == calendarDate.toEpochDay()) &&
                                        (selectedCategory == null || it.category == selectedCategory)
                                }, priorityFirst)
                            }
                            val (completed, active) = remember(pageTasks) {
                                pageTasks.partition { it.isDone }
                            }
                            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                            val anchor = LocalTutor.current?.anchor
                            LaunchedEffect(anchor) {
                                val target = when (currentPage) {
                                    DashboardPage.Home -> "overview"
                                    DashboardPage.Tasks -> "order"
                                    else -> "date"
                                }
                                if (anchor == target) listState.scrollToItem(0)
                            }
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp
                                )
                            ) {
                                item {
                                    DashboardHeader(onOpenSettings, onOpenNotes, onOpenChat,onProfile)
                                }
                                when (currentPage) {
                                    DashboardPage.Home -> {
                                        if(com.azerostudio.kadan.ecosystem.Features.league) item { LeagueEntry(login=onProfile) }
                                        // v3.2.1 Home = 3 bagian saja:
                                        // Daily Overview, Next Task,
                                        // Daily Timeline. Bento/Knote/
                                        // streak-card besar dibuang —
                                        // tidak ada info berulang.
                                        item {
                                            Box(Modifier.guide("overview")) { DailyOverview(
                                                today = today,
                                                completed = todayTasks.count { it.isDone },
                                                total = todayTasks.size,
                                                allTasks = allTasks,
                                                onOpenStreaks = onOpenStreaks,
                                                reduceMotion = reduceMotion
                                            ) }
                                        }
                                        if (nextTask != null) item {
                                            ReminderCard(
                                                nextTask, today, onFocusTask, onOpenTask, onToggleTask, reduceMotion
                                            )
                                        }
                                        if (agenda.scheduledToday.isEmpty()) {
                                            item {
                                                Column {
                                                    Box(Modifier.height(14.dp))
                                                    EmptyTasksCard(
                                                        firstTask = totalTaskCount == 0, shape = PanelShape,
                                                        todayOnly = true
                                                    )
                                                }
                                            }
                                        }
                                        item { firstSteps() }
                                        listOf(
                                            "Terlambat" to agenda.late,
                                            "Hari ini" to agenda.remainingToday,
                                            "Mendatang" to agenda.remainingUpcoming
                                        ).forEach { (label, rows) ->
                                            if (rows.isNotEmpty()) item {
                                                TimelineSection(rows, onOpenTask, onToggleTask, label)
                                            }
                                        }
                                    }
                                    DashboardPage.Tasks -> Unit
                                    DashboardPage.Calendar -> {
                                        item {
                                            TextButton(onClick = onChooseDate, modifier = Modifier.guide("date")) {
                                                DashboardText(
                                                    calendarDate.format(DashboardDate), 16,
                                                    FontWeight.Bold, colors.accent
                                                )
                                                DashboardIcon(
                                                    KadanIcons.ChevronDown.solid,
                                                    colors.accent
                                                )
                                            }
                                        }
                                    }
                                    else -> Unit
                                }

                                if (currentPage != DashboardPage.Home) {
                                    item {
                                        TaskSectionHeader(
                                            currentPage, selectedCategory,
                                            customCategories, onChooseCategory
                                        )
                                    }
                                    item {
                                        Row((if (currentPage == DashboardPage.Tasks) Modifier.guide("order") else Modifier).fillMaxWidth(),
                                            horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                                            androidx.compose.material3.FilterChip(!priorityFirst,{ priorityFirst=false },{ Text("Terdekat") })
                                            androidx.compose.material3.FilterChip(priorityFirst,{ priorityFirst=true },{ Text("Prioritas") })
                                            DashboardText("${active.size} aktif",12,FontWeight.Medium,colors.muted)
                                        }
                                    }
                                    if (pageTasks.isEmpty()) {
                                        item {
                                            EmptyTasksCard(
                                                firstTask = false,
                                                shape = if (completed.isEmpty()) {
                                                    PanelShape
                                                } else {
                                                    PanelTop
                                                }
                                            )
                                        }
                                    }
                                    dashboardTaskRows(
                                        active, completed.isEmpty(), isOverdue,
                                        onOpenTask, onToggleTask,
                                        showDueDate = currentPage == DashboardPage.Tasks,
                                        onFocusTask = onFocusTask.takeIf {
                                            currentPage == DashboardPage.Tasks
                                        },
                                        onOpenNoteLink = onOpenNoteLink,
                                        reduceMotion = reduceMotion
                                    )
                                    if (completed.isNotEmpty()) {
                                        item {
                                            CompletedToggle(
                                                completed.size, showCompleted,
                                                { showCompleted = !showCompleted },
                                                reduceMotion
                                            )
                                        }
                                        if (showCompleted) {
                                            dashboardTaskRows(
                                                completed, true, isOverdue,
                                                onOpenTask, onToggleTask,
                                                startGroup = false,
                                                showDueDate =
                                                    currentPage == DashboardPage.Tasks,
                                                onOpenNoteLink = onOpenNoteLink,
                                                reduceMotion = reduceMotion
                                            )
                                        }
                                    }
                                }
                                if (!exactAlarmGranted || !notificationsGranted) {
                                    item {
                                        Surface(
                                            shape = PanelShape,
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            contentColor =
                                                MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.fillMaxWidth()
                                                .padding(top = 10.dp)
                                        ) {
                                            Column(
                                                Modifier.padding(
                                                    horizontal = 12.dp, vertical = 4.dp
                                                )
                                            ) {
                                                Text(
                                                    "Pengingat mungkin tidak tepat waktu",
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    when {
                                                        !notificationsGranted &&
                                                            !exactAlarmGranted ->
                                                            "Notifikasi dan alarm tepat belum aktif."
                                                        !notificationsGranted ->
                                                            "Notifikasi belum aktif."
                                                        else ->
                                                            "Izin alarm tepat belum aktif."
                                                    },
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Row {
                                                    if (!notificationsGranted) {
                                                        TextButton(
                                                            onClick = onOpenNotificationSettings
                                                        ) { Text("Aktifkan notifikasi") }
                                                    }
                                                    if (!exactAlarmGranted) {
                                                        TextButton(
                                                            onClick = onOpenExactAlarmSettings
                                                        ) { Text("Aktifkan alarm") }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!knoteEditorOpen) DashboardNavigation(
                    page = DashboardPage.entries[pagerState.currentPage],
                    onChangePage = { destination ->
                        pagerScope.launch {
                            if (reduceMotion) pagerState.scrollToPage(destination.ordinal) else pagerState.animateScrollToPage(destination.ordinal)
                        }
                    },
                    reduceMotion = reduceMotion
                )
            }
            if (!knoteEditorOpen && pagerState.currentPage <= DashboardPage.Calendar.ordinal) {
                androidx.compose.material3.FloatingActionButton(
                    onClick = onAddTask,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 84.dp).size(52.dp).guide("add"),
                    containerColor = LocalAppearance.current.Accent, contentColor = LocalAppearance.current.OnAccent
                ) {
                    DashboardIcon(KadanIcons.Plus.solid, LocalAppearance.current.OnAccent, "Tambah tugas", Modifier.size(24.dp))
                }
            }
        }
    }
}

/**
 * Daily Overview v3.2.1: greeting + tanggal + maskot Ember +
 * progres ringkas + indikator streak kecil. Streak dari
 * computeStreak + ledger (single source of truth yang sama
 * dengan StreakCard) — bug 1 vs 5 hari karena Bento dulu
 * menghitung sendiri dari completedAt saja.
 */
@Composable
private fun DailyOverview(
    today: LocalDate,
    completed: Int,
    total: Int,
    allTasks: List<Task>,
    onOpenStreaks: () -> Unit,
    reduceMotion: Boolean = false
) {
    val colors = DashboardPalette.current
    val context = LocalContext.current
    val prefs by remember(context) { StreakPreferences.flow(context) }
        .collectAsState(initial = StreakPrefs())
    val streak = remember(allTasks, prefs) { computeStreak(allTasks, prefs).current }
    val greeting = when (LocalTime.now().hour) {
        in 4..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..18 -> "Selamat sore"
        else -> "Selamat malam"
    }
    val progress = if (total == 0) 0f else completed.toFloat() / total
    val animatedProgress = animateFloatAsState(
        targetValue = progress,
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.85f, stiffness = 400f),
        label = "dailyProgress"
    )
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 5.dp, top = 6.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (total > 0) CompanionView(
            when {
                completed>=total -> Mood.TARGET
                java.time.LocalTime.now().hour in 0..5 -> Mood.SLEEPY
                else -> Mood.CALM
            },Modifier.size(62.dp),reduceMotion)
        Column(Modifier.weight(1f)) {
            DashboardText(greeting, 24, FontWeight.ExtraBold)
            DashboardText(today.format(DashboardDate), 13, color = colors.muted)
            Row(
                Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DashboardText(
                    if (total == 0) "Belum ada tugas hari ini"
                    else "$completed/$total tugas selesai",
                    13, FontWeight.Bold
                )
                Surface(
                    onClick = onOpenStreaks,
                    shape = CircleShape,
                    color = colors.panel,
                    modifier = Modifier.heightIn(min = 28.dp)
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        DashboardIcon(KadanIcons.Flame.solid, colors.accent, null, Modifier.size(13.dp))
                        DashboardText(" $streak hari ›", 12, FontWeight.ExtraBold, colors.accent)
                    }
                }
            }
            if (total > 0) {
                Box(
                    Modifier.padding(top = 8.dp).fillMaxWidth().height(6.dp)
                        .clip(CircleShape).background(colors.progressTrack)
                        .semantics {
                            progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                        }
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(6.dp)
                            .graphicsLayer {
                                scaleX = animatedProgress.value.coerceIn(0f, 1f)
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .clip(CircleShape).background(colors.accent)
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(onOpenSettings: () -> Unit, onOpenNotes: () -> Unit, onOpenChat: () -> Unit = {},onProfile:()->Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 3.dp, end = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if(com.azerostudio.kadan.ecosystem.Features.accounts) {
            IconButton(onProfile){DashboardIcon(R.drawable.kadan_logo_mark,DashboardPalette.current.ink,"Profil Kadan",Modifier.size(42.dp))}
        } else DashboardIcon(R.drawable.kadan_logo_mark,DashboardPalette.current.ink,modifier=Modifier.size(42.dp))
        DashboardText("Kadan", 21, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        // Mode chat (v2.2.0): bikin pengingat pakai bahasa santai.
        IconButton(onClick = onOpenChat) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(DashboardPalette.current.panel),
                contentAlignment = Alignment.Center
            ) {
                DashboardIcon(
                    KadanIcons.Chat.solid,
                    DashboardPalette.current.ink,
                    "Mode chat",
                    Modifier.size(21.dp)
                )
            }
        }
        IconButton(onClick = onOpenNotes) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(DashboardPalette.current.panel),
                contentAlignment = Alignment.Center
            ) {
                DashboardIcon(
                    KadanIcons.Note.solid,
                    DashboardPalette.current.ink,
                    "Knote",
                    Modifier.size(21.dp)
                )
            }
        }
        IconButton(onClick = onOpenSettings) {
            DashboardIcon(
                KadanIcons.Settings.solid,
                DashboardPalette.current.ink,
                "Pengaturan",
                Modifier.size(22.dp)
            )
        }
    }
}


@Composable
private fun ReminderCard(
    task: Task, today: LocalDate, onFocusTask: (Task) -> Unit,
    onOpenTask: (Task) -> Unit, onToggleTask: (Task) -> Unit, reduceMotion: Boolean
) {
    val ctaInteraction = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    LuminousCard(Modifier.fillMaxWidth().heightIn(min = 84.dp)) {
        DashboardIcon(
            KadanIcons.Session.solid,
            colors.onSurface.copy(alpha = 0.04f),
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 20.dp, y = 20.dp).size(84.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onToggleTask(task) }) {
                DashboardIcon(KadanIcons.CircleCheck.forState(false), colors.onSurfaceVariant,
                    "Selesaikan: " + task.title, Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f).clickable { onOpenTask(task) }) {
                DashboardText("Tugas berikutnya", 12, FontWeight.Bold, colors.onSurfaceVariant)
                DashboardText(task.title, 18, FontWeight.ExtraBold, colors.onSurface, maxLines = 2)
                val details = listOfNotNull(
                    if (task.dueDate == today.toEpochDay()) "Hari ini"
                    else LocalDate.ofEpochDay(task.dueDate).format(DashboardDate),
                    task.dueTimeMinutes?.let { LocalTime.of(it / 60, it % 60).format(DashboardTime) + " WIB" }
                )
                DashboardText(details.joinToString(" · "), 13, color = colors.onSurfaceVariant, maxLines = 2)
            }
            Surface(
                onClick = { onFocusTask(task) },
                interactionSource = ctaInteraction,
                modifier = Modifier.heightIn(min = 48.dp).pressScale(ctaInteraction, reduceMotion, 0.95f),
                color = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DashboardIcon(
                        KadanIcons.Play.solid,
                        colors.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    DashboardText(
                        "Fokus",
                        13, FontWeight.ExtraBold, colors.onPrimaryContainer, maxLines = 1
                    )
                }
            }
        }
    }
}

/*
 * Empty state daftar tugas (v1.7.0). Home yang benar-benar kosong dapat
 * ilustrasi kucing Kadan + tombol "Tambah tugas pertama" di tengah;
 * keadaan kosong lain (filter/kalender/hari ini sudah beres) cukup teks
 * + tombol tambah kecil.
 */
@Composable
private fun EmptyTasksCard(firstTask: Boolean, shape: RoundedCornerShape, todayOnly: Boolean = false) {
    val colors = DashboardPalette.current
    Surface(shape = shape, color = colors.panel, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (firstTask || todayOnly) Image(
                colorFilter = LocalAppearance.current.artFilter,
                painter = painterResource(if (firstTask) R.drawable.kadan_pose_laptop else R.drawable.kadan_pose_coffee),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (firstTask) 80.dp else 52.dp)
            )
            DashboardText(
                if (firstTask) "Belum ada tugas" else if (todayOnly) "Tidak ada tugas terjadwal hari ini" else "Tidak ada tugas aktif di daftar ini",
                if (firstTask) 17 else 15,
                FontWeight.ExtraBold
            )
            if (firstTask) {
                DashboardText(
                    "Pasang pengingat pertamamu, Kadan yang ingatkan pas jamnya.",
                    14, color = colors.muted
                )
            }

        }
    }
}


/**
 * Daily Timeline v3.2.1: tugas hari ini + yang telat, kronologis,
 * checkbox selesai langsung, ketuk baris = detail tugas.
 */
@Composable
private fun TimelineSection(
    todayTasks: List<Task>,
    onOpenTask: (Task) -> Unit,
    onToggleTask: (Task) -> Unit,
    label: String
) {
    val colors = DashboardPalette.current
    val ordered = todayTasks
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.panel,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            DashboardText(label, 16, FontWeight.ExtraBold)
            ordered.forEachIndexed { index, task ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Checkbox penyelesaian langsung di timeline.
                    Box(
                        Modifier.size(48.dp).clip(CircleShape)
                            .clickable(role = Role.Checkbox) { onToggleTask(task) }
                            .semantics {
                                contentDescription =
                                    if (task.isDone) "Tandai belum selesai: ${task.title}"
                                    else "Selesaikan: ${task.title}"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier.size(22.dp).clip(CircleShape)
                                .background(if (task.isDone) colors.accent else Color.Transparent)
                                .border(
                                    2.dp,
                                    if (task.isDone) colors.accent else colors.divider,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (task.isDone) {
                                DashboardIcon(
                                    KadanIcons.Check.solid, LocalAppearance.current.OnAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    DashboardText(
                        task.dueTimeMinutes?.let {
                            LocalTime.of(it / 60, it % 60).format(DashboardTime)
                        } ?: "--.--",
                        13, FontWeight.Bold,
                        if (task.isDone) colors.muted else colors.accent,
                        modifier = Modifier.widthIn(min = 44.dp)
                    )
                    Column(
                        Modifier.weight(1f)
                            .clickable(role = Role.Button) { onOpenTask(task) }
                            .padding(vertical = 6.dp)
                    ) {
                        DashboardText(
                            task.title, 14, FontWeight.Bold,
                            if (task.isDone) colors.muted else colors.ink, maxLines = 1
                        )
                        DashboardText(
                            listOfNotNull(
                                if (label != "Hari ini") LocalDate.ofEpochDay(task.dueDate).format(DashboardDate) else null,
                                task.category,
                                if (task.priority >= 2) "Prioritas tinggi" else null,
                                if (task.isDone) "Selesai" else null
                            ).joinToString(" · "),
                            12, color = colors.muted, maxLines = 1
                        )
                    }
                }
                if (index < ordered.lastIndex) {
                    HorizontalDivider(
                        color = colors.divider,
                        modifier = Modifier.padding(start = 84.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskSectionHeader(
    page: DashboardPage,
    selectedCategory: String?,
    customCategories: List<CustomCategory>,
    onChooseCategory: (String?) -> Unit
) {
    val colors = DashboardPalette.current
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 3.dp, top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (page == DashboardPage.Tasks) {
            Image(
                colorFilter = LocalAppearance.current.artFilter,
                painter = painterResource(R.drawable.kadan_pose_checklist),
                contentDescription = "Maskot Kadan dengan checklist",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(40.dp).padding(2.dp)
            )
        }
        DashboardText(
            text = if (page == DashboardPage.Calendar) "Tugas terjadwal" else "Daftar tugas",
            size = 19,
            weight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f)
        )
        Box(Modifier.widthIn(max = 156.dp)) {
            Box(
                Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(role = Role.Button) { menuOpen = true },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    Modifier.widthIn(min = 96.dp)
                        .border(BorderStroke(1.dp, colors.divider), RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DashboardText(selectedCategory ?: "Semua", 14, FontWeight.Bold, modifier = Modifier.weight(1f, fill = false), maxLines = 1)
                    DashboardIcon(KadanIcons.ChevronDown.solid, colors.ink, modifier = Modifier.size(19.dp))
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                (listOf(null) + Category.entries.map { it.label } + customCategories.map { it.label }).forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category ?: "Semua") },
                        onClick = {
                            onChooseCategory(category)
                            menuOpen = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.dashboardTaskRows(
    tasks: List<Task>,
    endGroup: Boolean,
    isOverdue: (Task) -> Boolean,
    onOpenTask: (Task) -> Unit,
    onToggleTask: (Task) -> Unit,
    startGroup: Boolean = true,
    showDueDate: Boolean = false,
    onFocusTask: ((Task) -> Unit)? = null,
    onOpenNoteLink: (String) -> Unit = {},
    reduceMotion: Boolean = false
) {
    itemsIndexed(tasks, key = { _, task -> task.id }) { index, task ->
        val first = startGroup && index == 0
        val last = endGroup && index == tasks.lastIndex
        val shape = when {
            first && last -> PanelShape
            first -> PanelTop
            last -> PanelBottom
            else -> RoundedCornerShape(0.dp)
        }
        val colors = DashboardPalette.current
        Column(
            Modifier.fillMaxWidth()
                .then(
                    if (reduceMotion) Modifier else Modifier.animateItem(
                        fadeInSpec = tween(durationMillis = 150),
                        placementSpec = spring(dampingRatio = 0.9f, stiffness = 800f),
                        fadeOutSpec = tween(durationMillis = 110)
                    )
                )
                .clip(shape).background(colors.panel)
        ) {
            DashboardTask(
                task,
                isOverdue(task),
                showDueDate,
                onOpen = { onOpenTask(task) },
                onToggle = { onToggleTask(task) },
                onFocus = onFocusTask?.let { focus -> { focus(task) } },
                onOpenNoteLink = onOpenNoteLink,
                reduceMotion = reduceMotion
            )
            if (!last) HorizontalDivider(Modifier.padding(horizontal = 11.dp), color = colors.divider)
        }
    }
}

@Composable
private fun DashboardTask(
    task: Task,
    overdue: Boolean,
    showDueDate: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onFocus: (() -> Unit)?,
    onOpenNoteLink: (String) -> Unit = {},
    reduceMotion: Boolean = false
) {
    val colors = DashboardPalette.current
    val checkInteraction = remember { MutableInteractionSource() }
    val checkFill by animateColorAsState(
        targetValue = if (task.isDone) colors.accent else Color.Transparent,
        animationSpec = if (reduceMotion) tween(0) else tween(140),
        label = "checkFill"
    )
    val metadata = buildAnnotatedString {
        if (overdue) {
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)) {
                append("Telat")
            }
            append(" · ")
            append(if (showDueDate) taskDetails(task, includeDate = true) else task.category)
        } else {
            append(taskDetails(task, includeDate = showDueDate))
        }
    }

    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp)
                .pressScale(checkInteraction, reduceMotion, pressedScale = 0.88f)
                .clip(CircleShape)
                .toggleable(
                    value = task.isDone, role = Role.Checkbox,
                    interactionSource = checkInteraction, indication = null,
                    onValueChange = { onToggle() }
                )
                .semantics { contentDescription = "Status tugas ${task.title}" },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.size(21.dp)
                    .clip(CircleShape)
                    .background(checkFill)
                    .border(1.6.dp, if (task.isDone) LocalAppearance.current.success else colors.muted, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AnimatedCheckMark(task.isDone, LocalAppearance.current.OnAccent)
            }
        }
        Row(
            Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onOpen)
                .padding(start = 6.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    DashboardText(task.title, 15, FontWeight.ExtraBold, maxLines = 2, modifier = Modifier.weight(1f, fill = false))
                    // Badge prioritas (v1.7.0): Tinggi menonjol, Rendah
                    // redup, Sedang (default) tanpa badge biar tidak ramai.
                    if (task.priority == Task.PRIORITY_TINGGI || task.priority == Task.PRIORITY_RENDAH) {
                        val ink = LocalAppearance.current.priority(task.priority)
                        Surface(shape=CircleShape, color=ink.copy(alpha=.1f),contentColor=ink) {
                            DashboardText(
                                Task.priorityLabel(task.priority), 11, FontWeight.ExtraBold, ink,
                                Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = metadata,
                    modifier = Modifier.padding(top = 3.dp),
                    style = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 17.sp),
                    color = colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                // [[Judul]] di catatan tugas -> chip link ke Knote.
                val noteLinks = remember(task.notes) { extractNoteLinks(task.notes) }
                if (noteLinks.isNotEmpty()) {
                    Row(
                        Modifier.padding(top = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        noteLinks.take(2).forEach { linkTitle ->
                            Surface(
                                onClick = { onOpenNoteLink(linkTitle) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    DashboardIcon(
                                        KadanIcons.Note.solid,
                                        MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    DashboardText(
                                        linkTitle, 12, FontWeight.Bold,
                                        MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
            DashboardIcon(KadanIcons.ChevronRight.solid, colors.muted, modifier = Modifier.size(17.dp))
        }
        if (onFocus != null) {
            IconButton(onClick = onFocus) {
                DashboardIcon(KadanIcons.Timer.solid, colors.accent, "Fokus pada ${task.title}")
            }
        }
    }
}

@Composable
private fun CompletedToggle(count: Int, expanded: Boolean, onToggle: () -> Unit, reduceMotion: Boolean = false) {
    val colors = DashboardPalette.current
    val chevronRotation = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.8f, stiffness = 400f),
        label = "completedChevron"
    )
    Surface(
        onClick = onToggle,
        color = colors.panel,
        shape = if (expanded) RoundedCornerShape(0.dp) else PanelBottom,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.heightIn(min = 40.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            val label = if (expanded) "Sembunyikan tugas selesai" else "Lihat $count tugas selesai"
            DashboardText(label, 14, FontWeight.ExtraBold, colors.accent)
            DashboardIcon(
                KadanIcons.ChevronDown.solid,
                colors.accent,
                modifier = Modifier.size(20.dp).graphicsLayer {
                    rotationZ = chevronRotation.value
                }
            )
        }
    }
}

@Composable
private fun DashboardNavigation(
    page: DashboardPage,
    onChangePage: (DashboardPage) -> Unit,
    reduceMotion: Boolean = false
) {
    Box(Modifier.fillMaxWidth().padding(vertical=6.dp),contentAlignment=Alignment.Center) {
        Row(
            modifier = Modifier.fillMaxWidth(.875f)
                .guide("nav").shadow(8.dp, CircleShape)
                .silverGlass(LocalAppearance.current.mono,CircleShape)
                .clip(CircleShape)
                .background(LocalAppearance.current.Elevated)
                .height(54.dp)
                .selectableGroup()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavigationItem(
                KadanIcons.Home.forState(page == DashboardPage.Home), "Home", page == DashboardPage.Home,
                Modifier.weight(1f), reduceMotion = reduceMotion
            ) { onChangePage(DashboardPage.Home) }
            NavigationItem(
                com.azerostudio.kadan.ui.theme.KadanIcons.Tasks.forState(page == DashboardPage.Tasks), "Semua tugas", page == DashboardPage.Tasks, Modifier.weight(1f), reduceMotion = reduceMotion
            ) { onChangePage(DashboardPage.Tasks) }



            NavigationItem(
                com.azerostudio.kadan.ui.theme.KadanIcons.Calendar.forState(page == DashboardPage.Calendar), "Kalender", page == DashboardPage.Calendar, Modifier.weight(1f), reduceMotion = reduceMotion
            ) { onChangePage(DashboardPage.Calendar) }
            NavigationItem(
                com.azerostudio.kadan.ui.theme.KadanIcons.Note.forState(page == DashboardPage.Knote), "Knote", page == DashboardPage.Knote,
                Modifier.weight(1f), reduceMotion = reduceMotion
            ) { onChangePage(DashboardPage.Knote) }
            NavigationItem(
                com.azerostudio.kadan.ui.theme.KadanIcons.Session.forState(page == DashboardPage.Session), "Sesi fokus",
                page == DashboardPage.Session, Modifier.weight(1f),
                reduceMotion = reduceMotion
            ) { onChangePage(DashboardPage.Session) }
        }
    }
}

@Composable
private fun NavigationItem(
    @DrawableRes icon: Int,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    reduceMotion: Boolean = false,
    onClick: () -> Unit
) {
    val highlight by animateColorAsState(
        if (selected) LocalAppearance.current.Accent else Color.Transparent,
        if (reduceMotion) tween(0) else androidx.compose.animation.core.spring(dampingRatio=.92f,stiffness=580f), label = "tab"
    )
    Box(modifier.height(52.dp).selectable(selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(36.dp).background(highlight, CircleShape), contentAlignment = Alignment.Center) {
            val opticalSize = when (icon) {
                KadanIcons.Note.solid, KadanIcons.Note.regular, KadanIcons.Tasks.solid -> 24.dp
                KadanIcons.Session.solid, KadanIcons.Session.regular -> 22.dp
                else -> 23.dp
            }
            DashboardIcon(icon, if (selected) LocalAppearance.current.OnAccent else LocalAppearance.current.TextPrimary, label, Modifier.size(opticalSize))
        }
    }
}

@Composable
private fun Mascot(modifier: Modifier) {
    // v2.0.13: kucingnya berganti ekspresi tiap hari (malam =
    // ngantuk), bukan PNG yang sama terus. Vector, jadi tidak
    // perlu downsample/cache seperti PNG 512px dulu.
    KadanCat(variant = kadanCatForNow(), modifier = modifier)
}

@Composable
private fun DashboardIcon(
    @DrawableRes icon: Int,
    tint: Color,
    description: String? = null,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Icon(painterResource(icon), contentDescription = description, tint = tint, modifier = modifier)
}

@Composable
private fun DashboardText(
    text: String,
    size: Int,
    weight: FontWeight = FontWeight.Medium,
    color: Color = DashboardPalette.current.ink,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = TextStyle(
            fontFamily = Jakarta,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = (size + if (size >= 30) 4 else 3).sp
        ),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** [[Judul]] / [[Judul|alias]] di catatan tugas -> daftar judul knote. */
private fun extractNoteLinks(notes: String): List<String> =
    Regex("\\[\\[([^\\]|]+)(?:\\|[^\\]]*)?\\]\\]")
        .findAll(notes)
        .map { it.groupValues[1].trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .toList()

private fun taskDetails(task: Task, includeDate: Boolean): String = listOfNotNull(
    if (includeDate) LocalDate.ofEpochDay(task.dueDate).format(DashboardDate) else null,
    task.dueTimeMinutes?.let { LocalTime.of(it / 60, it % 60).format(DashboardTime) + " WIB" },
    task.category,
    Task.recurrenceLabel(task.recurrence),
    when (task.reminderMode) {
        Task.REMINDER_ALARM -> "Alarm suara"
        Task.REMINDER_TEKS -> "Pengingat layar penuh"
        else -> null
    }
).joinToString(" · ")

/** Centang tugas scale-in (dipisah supaya tidak ambigu dengan RowScope). */
@Composable
private fun AnimatedCheckMark(done: Boolean, tint: Color) {
    AnimatedVisibility(
        visible = done,
        enter = fadeIn(tween(150)) + scaleIn(
            spring(dampingRatio = 0.6f, stiffness = 500f), initialScale = 0.4f
        ),
        exit = fadeOut(tween(100))
    ) {
        DashboardIcon(KadanIcons.Check.solid, tint, modifier = Modifier.size(16.dp))
    }
}
