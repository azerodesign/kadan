package com.azerostudio.kadan.ui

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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DashboardPalette = staticCompositionLocalOf { LightDashboardColors }
private val Jakarta = FontFamily(
    Font(R.font.jakarta_medium, FontWeight.Medium),
    Font(R.font.jakarta_bold, FontWeight.Bold),
    Font(R.font.jakarta_extra_bold, FontWeight.ExtraBold)
)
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
    todayTasks: List<Task>,
    nextTask: Task?,
    visibleTasks: List<Task>,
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
    onOpenNotes: () -> Unit,
    onOpenChat: () -> Unit = {},
    onOpenEmber: (() -> Unit)? = null,
    notes: List<Note>,
    onCreateNote: () -> Unit,
    onAddTask: () -> Unit,
    customCategories: List<CustomCategory> = emptyList(),
    totalTaskCount: Int = visibleTasks.size,
    onOpenNoteLink: (String) -> Unit = {},
    onOpenTask: (Task) -> Unit,
    onToggleTask: (Task) -> Unit,
    onFocusTask: (Task) -> Unit,
    onOpenFocus: () -> Unit,
    allTasks: List<Task> = todayTasks,
    reduceMotion: Boolean = false
) {
    val colors = if (darkTheme) DarkDashboardColors else LightDashboardColors
    var showCompleted by rememberSaveable { mutableStateOf(false) }
    val (completed, active) = remember(visibleTasks) { visibleTasks.partition { it.isDone } }

    CompositionLocalProvider(DashboardPalette provides colors) {
        Box(Modifier.fillMaxSize().background(colors.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
            ) {
                AnimatedContent(
                    targetState = page,
                    // v3.2.0 swipe navigation: geser kiri/kanan pindah
                    // tab Home <-> Semua tugas <-> Kalender. Ambang
                    // 140px supaya scroll vertikal & tap tidak ikut
                    // berpindah; back behavior tidak berubah (tetap
                    // ditangani HomeScreen). Knote/Fokus bukan tab
                    // halaman, jadi tidak ikut swipe.
                    modifier = Modifier.weight(1f).pointerInput(page) {
                        var dragTotal = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dragTotal = 0f },
                            onDragEnd = {
                                val pages = DashboardPage.entries
                                val next = when {
                                    dragTotal < -140f -> pages.getOrNull(page.ordinal + 1)
                                    dragTotal > 140f -> pages.getOrNull(page.ordinal - 1)
                                    else -> null
                                }
                                if (next != null) onChangePage(next)
                            },
                            onHorizontalDrag = { change, amount ->
                                dragTotal += amount
                                if (kotlin.math.abs(dragTotal) > 24f) change.consume()
                            }
                        )
                    },
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        pageEnterTransition(forward, reduceMotion) togetherWith
                            pageExitTransition(forward, reduceMotion)
                    },
                    label = "dashboardPage"
                ) { currentPage ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 8.dp)
                    ) {
                        item {
                            DashboardHeader(onOpenSettings, onOpenNotes, onOpenChat)
                            if (onOpenEmber != null) {
                                TextButton(onClick = onOpenEmber) {
                                    Text("Pratinjau Ember (eksperimen)")
                                }
                            }
                        }
                        when (currentPage) {
                            DashboardPage.Home -> {
                                item {
                                    TodaySummary(today, todayTasks.count { it.isDone }, todayTasks.size, reduceMotion)
                                }
                                // Pengingat berikutnya di atas streak:
                                // yang paling perlu dilihat pengguna baru.
                                item {
                                    BentoGrid(
                                        todayTasks = todayTasks,
                                        allTasks = allTasks,
                                        notes = notes,
                                        nextTask = nextTask,
                                        onOpenNotes = onOpenNotes,
                                        onOpenFocus = onOpenFocus,
                                        onFocusTask = onFocusTask
                                    )
                                }
                                item {
                                    ReminderCard(
                                        nextTask, today, onFocusTask, onAddTask, reduceMotion,
                                        showAddAction = totalTaskCount > 0
                                    )
                                }
                                if (todayTasks.isNotEmpty()) {
                                    item {
                                        TimelineSection(todayTasks, onOpenTask)
                                    }
                                }
                                if (totalTaskCount > 0) {
                                    item {
                                        Box(Modifier.padding(top = 8.dp)) {
                                            StreakCard(allTasks, reduceMotion)
                                        }
                                    }
                                }
                            }
                            DashboardPage.Tasks -> Unit
                            DashboardPage.Calendar -> {
                                item {
                                    TextButton(onClick = onChooseDate) {
                                        DashboardText(calendarDate.format(DashboardDate), 16, FontWeight.Bold, colors.accent)
                                        DashboardIcon(R.drawable.ic_dashboard_keyboard_arrow_down, colors.accent)
                                    }
                                }
                            }
                        }

                        item {
                            TaskSectionHeader(currentPage, selectedCategory, customCategories, onChooseCategory)
                        }
                        if (active.isEmpty()) {
                            item {
                                EmptyTasksCard(
                                    // Home benar-benar kosong (belum pernah
                                    // ada tugas): ilustrasi kucing + CTA
                                    // "Tambah tugas pertama" di tengah.
                                    firstTask = currentPage == DashboardPage.Home &&
                                        totalTaskCount == 0,
                                    shape = if (completed.isEmpty()) PanelShape else PanelTop,
                                    onAddTask = onAddTask
                                )
                            }
                        }
                        dashboardTaskRows(
                            active, completed.isEmpty(), isOverdue, onOpenTask, onToggleTask,
                            showDueDate = currentPage == DashboardPage.Tasks,
                            onFocusTask = onFocusTask.takeIf { currentPage == DashboardPage.Tasks },
                            onOpenNoteLink = onOpenNoteLink,
                            reduceMotion = reduceMotion
                        )
                        if (completed.isNotEmpty()) {
                            item {
                                CompletedToggle(completed.size, showCompleted, { showCompleted = !showCompleted }, reduceMotion)
                            }
                            if (showCompleted) {
                                dashboardTaskRows(
                                    completed, true, isOverdue, onOpenTask, onToggleTask,
                                    startGroup = false,
                                    showDueDate = currentPage == DashboardPage.Tasks,
                                    onOpenNoteLink = onOpenNoteLink,
                                    reduceMotion = reduceMotion
                                )
                            }
                        }
                        // Banner kecil hanya kalau pengingat berisiko
                        // (notifikasi/alarm mati) — aksesibilitas mati
                        // tidak pernah memunculkan banner di Home.
                        if (!exactAlarmGranted || !notificationsGranted) {
                            item {
                                Surface(
                                    shape = PanelShape,
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                                ) {
                                    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                                        Text(
                                            "Pengingat mungkin tidak tepat waktu",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            when {
                                                !notificationsGranted && !exactAlarmGranted ->
                                                    "Notifikasi dan alarm tepat belum aktif."
                                                !notificationsGranted -> "Notifikasi belum aktif."
                                                else -> "Izin alarm tepat belum aktif."
                                            },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Row {
                                            if (!notificationsGranted) {
                                                TextButton(onClick = onOpenNotificationSettings) { Text("Aktifkan notifikasi") }
                                            }
                                            if (!exactAlarmGranted) {
                                                TextButton(onClick = onOpenExactAlarmSettings) { Text("Aktifkan alarm") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DashboardNavigation(page, onChangePage, onAddTask, onOpenFocus, onOpenNotes, reduceMotion)
            }
        }
    }
}

@Composable
private fun DashboardHeader(onOpenSettings: () -> Unit, onOpenNotes: () -> Unit, onOpenChat: () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 3.dp, end = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            // v3.2.0: maskot resmi hasil import aset (imp_f699629f),
            // latar gelap bawaannya dipotong lingkaran agar menyatu
            // dengan header terang maupun gelap.
            Image(
                painter = painterResource(R.drawable.kadan_mascot_primary),
                contentDescription = "Maskot Kadan",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(40.dp).clip(CircleShape)
            )
        }
        DashboardText("Kadan", 21, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        // Mode chat (v2.2.0): bikin pengingat pakai bahasa santai.
        IconButton(onClick = onOpenChat) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                DashboardIcon(
                    R.drawable.ic_kadan_chat,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    "Mode chat",
                    Modifier.size(21.dp)
                )
            }
        }
        IconButton(onClick = onOpenNotes) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                DashboardIcon(
                    R.drawable.ic_kadan_note,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    "Knote",
                    Modifier.size(21.dp)
                )
            }
        }
        IconButton(onClick = onOpenSettings) {
            DashboardIcon(
                R.drawable.ic_dashboard_settings,
                DashboardPalette.current.ink,
                "Pengaturan",
                Modifier.size(22.dp)
            )
        }
    }
}


/**
 * Kartu Knote di halaman depan (v1.6.1): fitur utama, bukan terkubur di
 * Pengaturan. Ikon di chip primaryContainer + onPrimaryContainer (palet
 * tema), akses langsung ke daftar knote dan editor knote baru, plus
 * judul knote terakhir (urutan DAO: disematkan dulu, lalu terbaru).
 */
@Composable
private fun KnoteCard(allNotes: List<Note>, onOpenNotes: () -> Unit, onCreateNote: () -> Unit) {
    // v2.0.0: arsip & sampah tidak tampil di kartu depan.
    val notes = allNotes.filter { !it.archived && it.trashedAt == 0L }
    val colors = DashboardPalette.current
    Surface(
        shape = RoundedCornerShape(19.dp),
        color = colors.panel,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    DashboardIcon(
                        R.drawable.ic_kadan_note,
                        MaterialTheme.colorScheme.onPrimaryContainer,
                        "Knote",
                        Modifier.size(27.dp)
                    )
                }
                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                    DashboardText("Knote", 18, FontWeight.ExtraBold)
                    DashboardText(
                        if (notes.isEmpty()) {
                            "Knote markdown + wikilink [[…]] ala Obsidian"
                        } else {
                            "${notes.size} knote tersimpan"
                        },
                        14, color = colors.muted
                    )
                }
                DashboardIcon(
                    R.drawable.ic_kadan_graph,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            if (notes.isEmpty()) {
                DashboardText(
                    "Belum ada knote. Tulis yang pertama, hubungkan pakai [[Judul Knote]].",
                    14, color = colors.muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
            } else {
                notes.take(2).forEach { note ->
                    Row(
                        Modifier.fillMaxWidth().padding(top = 9.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.background)
                            .clickable(role = Role.Button, onClick = onOpenNotes)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (note.pinned) {
                            DashboardIcon(
                                R.drawable.ic_kadan_pin,
                                MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(Modifier.size(7.dp))
                        }
                        DashboardText(
                            note.title, 15, FontWeight.Bold,
                            modifier = Modifier.weight(1f), maxLines = 1
                        )
                        DashboardIcon(
                            R.drawable.ic_dashboard_chevron_right, colors.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Surface(
                    onClick = onOpenNotes,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        DashboardText(
                            "Buka Knote", 14, FontWeight.ExtraBold,
                            MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Box(
                    Modifier.weight(1f).heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(listOf(DashboardOcean, DashboardDeepOcean)))
                        .clickable(role = Role.Button, onClick = onCreateNote),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DashboardIcon(R.drawable.ic_dashboard_add, DashboardIce, modifier = Modifier.size(19.dp))
                        DashboardText("Knote baru", 14, FontWeight.ExtraBold, DashboardIce)
                    }
                }
            }
        }
    }
}

@Composable
private fun TodaySummary(today: LocalDate, completed: Int, total: Int, reduceMotion: Boolean = false) {
    val colors = DashboardPalette.current
    val progress = if (total == 0) 0f else completed.toFloat() / total
    val animatedProgress = animateFloatAsState(
        targetValue = progress,
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.85f, stiffness = 400f),
        label = "todayProgress"
    )
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 5.dp, top = 2.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1.6f)) {
            DashboardText("Hari ini", 26, FontWeight.ExtraBold)
            DashboardText(today.format(DashboardDate), 13, color = colors.muted)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            DashboardText("$completed/$total selesai", 14, FontWeight.Bold)
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.progressTrack)
                    .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) }
            ) {
                // Lebar bar lewat scaleX fase layer (v2.0.4), bukan
                // fillMaxWidth(fraction) yang memicu layout tiap frame.
                Box(
                    Modifier.fillMaxWidth().height(6.dp)
                        .graphicsLayer {
                            scaleX = animatedProgress.value.coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(DashboardOcean, DashboardDeepOcean)))
                )
            }
        }
    }
}

@Composable
private fun ReminderCard(task: Task?, today: LocalDate, onFocusTask: (Task) -> Unit, onAddTask: () -> Unit, reduceMotion: Boolean = false, showAddAction: Boolean = true) {
    // Compact v1.9.5: min 118dp -> 84dp (dari 146dp sebelum v1.9.4).
    // Tombol pindah ke kanan sejajar teks, bukan baris sendiri di bawah.
    val ctaInteraction = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    LuminousCard(Modifier.fillMaxWidth().heightIn(min = 84.dp)) {
        DashboardIcon(
            R.drawable.ic_dashboard_schedule,
            colors.primary.copy(alpha = 0.12f),
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 20.dp, y = 20.dp).size(84.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                DashboardText("Pengingat berikutnya", 12, FontWeight.ExtraBold, colors.onSurface)
                DashboardText(
                    task?.title ?: "Belum ada pengingat",
                    19,
                    FontWeight.ExtraBold,
                    colors.onSurface,
                    maxLines = 1
                )
                if (task != null) {
                    val reminderTime = ReminderScheduler.dueReminderTime(task)
                    val reminderDetails = listOfNotNull(
                        reminderTime.toLocalDate().takeUnless { it == today }?.format(DashboardDate),
                        reminderTime.format(DashboardTime) + " WIB",
                        task.category
                    ).joinToString(" · ")
                    DashboardText(reminderDetails, 13, color = colors.onSurface, maxLines = 1)
                } else {
                    DashboardText("Tambah tugas, Kadan yang ingatkan", 13, color = colors.onSurface, maxLines = 1)
                }
            }
            if (task != null || showAddAction) Surface(
                onClick = { if (task != null) onFocusTask(task) else onAddTask() },
                interactionSource = ctaInteraction,
                modifier = Modifier.heightIn(min = 40.dp).pressScale(ctaInteraction, reduceMotion, 0.95f),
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
                        if (task != null) R.drawable.ic_dashboard_play_arrow else R.drawable.ic_dashboard_add,
                        colors.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    DashboardText(
                        if (task != null) "Fokus" else "Tambah",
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
private fun EmptyTasksCard(firstTask: Boolean, shape: RoundedCornerShape, onAddTask: () -> Unit) {
    val colors = DashboardPalette.current
    Surface(shape = shape, color = colors.panel, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(
                    if (firstTask) R.drawable.kadan_mascot_empty_state
                    else R.drawable.kadan_mascot_success
                ),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(if (firstTask) 96.dp else 64.dp)
                    .clip(RoundedCornerShape(20.dp))
            )
            DashboardText(
                if (firstTask) "Belum ada tugas" else "Tidak ada tugas aktif.",
                if (firstTask) 17 else 15,
                FontWeight.ExtraBold
            )
            if (firstTask) {
                DashboardText(
                    "Pasang pengingat pertamamu, Kadan yang ingatkan pas jamnya.",
                    14, color = colors.muted
                )
            }
            Box(
                Modifier.padding(top = 4.dp).heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(DashboardOcean, DashboardDeepOcean)))
                    .clickable(role = Role.Button, onClick = onAddTask)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    DashboardIcon(R.drawable.ic_dashboard_add, DashboardIce, modifier = Modifier.size(19.dp))
                    DashboardText(
                        if (firstTask) "Tambah pengingat pertama" else "Tambah pengingat",
                        14, FontWeight.ExtraBold, DashboardIce
                    )
                }
            }
        }
    }
}


/**
 * Bento ringkasan Home (v3.2.0): empat tile dari data yang sudah ada —
 * progres hari ini, streak, Knote, fokus berikutnya. Tile Knote/Fokus
 * bisa diketuk ke layar existing; tidak ada data/fitur baru.
 */
@Composable
private fun BentoGrid(
    todayTasks: List<Task>,
    allTasks: List<Task>,
    notes: List<Note>,
    nextTask: Task?,
    onOpenNotes: () -> Unit,
    onOpenFocus: () -> Unit,
    onFocusTask: (Task) -> Unit
) {
    val colors = DashboardPalette.current
    val done = todayTasks.count { it.isDone }
    val pct = if (todayTasks.isEmpty()) 0 else done * 100 / todayTasks.size
    // Streak ringkas dari hari selesai tercatat (ledger lengkap tetap
    // di StreakCard di bawah).
    val doneDays = remember(allTasks) { streakDays(allTasks) }
    val streak = remember(doneDays) {
        var count = 0
        var cursor = LocalDate.now().toEpochDay()
        if (cursor !in doneDays) cursor--
        while (cursor in doneDays) { count++; cursor-- }
        count
    }
    val knoteCount = notes.count { !it.archived && it.trashedAt == 0L }
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BentoTile(Modifier.weight(1.25f), "PROGRES HARI INI", "$pct%", "$done dari ${todayTasks.size} tugas selesai")
            BentoTile(Modifier.weight(1f), "STREAK", "$streak hari", if (streak > 0) "Pertahankan apinya" else "Selesaikan 1 tugas hari ini")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BentoTile(
                Modifier.weight(1f), "KNOTE", "$knoteCount knote",
                notes.firstOrNull { !it.archived && it.trashedAt == 0L }?.title ?: "Tulis catatan pertamamu",
                onClick = onOpenNotes
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.panel,
                modifier = Modifier.weight(1.25f).clickable(role = Role.Button) {
                    if (nextTask != null) onFocusTask(nextTask) else onOpenFocus()
                }
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.kadan_mascot_expression_focus),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(44.dp).clip(CircleShape)
                    )
                    Column(Modifier.weight(1f)) {
                        DashboardText("FOKUS", 11, FontWeight.ExtraBold, colors.accent)
                        DashboardText(nextTask?.title ?: "Mulai sesi fokus", 15, FontWeight.ExtraBold, maxLines = 1)
                        DashboardText(
                            nextTask?.dueTimeMinutes?.let {
                                LocalTime.of(it / 60, it % 60).format(DashboardTime) + " WIB"
                            } ?: "Tanpa distraksi",
                            12, color = colors.muted, maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoTile(
    modifier: Modifier,
    label: String,
    value: String,
    caption: String,
    onClick: (() -> Unit)? = null
) {
    val colors = DashboardPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.panel,
        modifier = if (onClick != null) {
            modifier.clickable(role = Role.Button, onClick = onClick)
        } else modifier
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            DashboardText(label, 11, FontWeight.ExtraBold, colors.accent)
            DashboardText(value, 20, FontWeight.ExtraBold, maxLines = 1)
            DashboardText(caption, 12, color = colors.muted, maxLines = 1)
        }
    }
}

/**
 * Timeline hari ini (v3.2.0): tugas hari ini urut jam, titik + garis
 * Ember, ketuk baris membuka editor tugas yang sama seperti daftar.
 */
@Composable
private fun TimelineSection(todayTasks: List<Task>, onOpenTask: (Task) -> Unit) {
    val colors = DashboardPalette.current
    val ordered = remember(todayTasks) {
        todayTasks.sortedWith(
            compareBy<Task> { it.dueTimeMinutes ?: Int.MAX_VALUE }
                .thenByDescending { it.priority }
        ).take(5)
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.panel,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            DashboardText("Timeline hari ini", 16, FontWeight.ExtraBold)
            ordered.forEachIndexed { index, task ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable(role = Role.Button) { onOpenTask(task) }
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    DashboardText(
                        task.dueTimeMinutes?.let {
                            LocalTime.of(it / 60, it % 60).format(DashboardTime)
                        } ?: "--.--",
                        13, FontWeight.Bold,
                        if (task.isDone) colors.muted else colors.accent,
                        modifier = Modifier.widthIn(min = 44.dp)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(10.dp).clip(CircleShape)
                                .background(if (task.isDone) colors.muted else colors.accent)
                        )
                        if (index < ordered.lastIndex) {
                            Box(Modifier.size(width = 2.dp, height = 26.dp).background(colors.divider))
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        DashboardText(
                            task.title, 14, FontWeight.Bold,
                            if (task.isDone) colors.muted else colors.ink, maxLines = 1
                        )
                        DashboardText(
                            listOfNotNull(
                                task.category,
                                if (task.isDone) "Selesai" else null
                            ).joinToString(" · "),
                            12, color = colors.muted, maxLines = 1
                        )
                    }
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
                    DashboardIcon(R.drawable.ic_dashboard_keyboard_arrow_down, colors.ink, modifier = Modifier.size(19.dp))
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
                    .border(1.6.dp, if (task.isDone) colors.accent else colors.muted, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AnimatedCheckMark(task.isDone, DashboardIce)
            }
        }
        Row(
            Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onOpen)
                .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    DashboardText(task.title, 15, FontWeight.ExtraBold, maxLines = 2, modifier = Modifier.weight(1f, fill = false))
                    // Badge prioritas (v1.7.0): Tinggi menonjol, Rendah
                    // redup, Sedang (default) tanpa badge biar tidak ramai.
                    if (task.priority == Task.PRIORITY_TINGGI || task.priority == Task.PRIORITY_RENDAH) {
                        val high = task.priority == Task.PRIORITY_TINGGI
                        Surface(
                            shape = CircleShape,
                            color = if (high) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = if (high) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            DashboardText(
                                Task.priorityLabel(task.priority), 11, FontWeight.ExtraBold,
                                if (high) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = metadata,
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
                                        R.drawable.ic_kadan_note,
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
            DashboardIcon(R.drawable.ic_dashboard_chevron_right, colors.muted, modifier = Modifier.size(17.dp))
        }
        if (onFocus != null) {
            IconButton(onClick = onFocus) {
                DashboardIcon(R.drawable.ic_dashboard_timer, colors.accent, "Fokus pada ${task.title}")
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
                R.drawable.ic_dashboard_keyboard_arrow_down,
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
    onAddTask: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenNotes: () -> Unit,
    reduceMotion: Boolean = false
) {
    Box(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)
                .shadow(12.dp, CircleShape)
                .clip(CircleShape)
                .background(DashboardNav)
                .heightIn(min = 56.dp)
                .selectableGroup()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Bobot diatur ulang (v1.7.0): pill aktif "Home" dapat ruang
            // lebih lebar (dulu label kepotong "Ho..."), dan spacer tengah
            // dilebarkan supaya FAB + tidak nabrak ikon kalender.
            NavigationItem(
                kadanCatForNow().resId, "Home", page == DashboardPage.Home,
                Modifier.weight(1.9f), showLabel = true, isMascot = true, reduceMotion = reduceMotion
            ) { onChangePage(DashboardPage.Home) }
            NavigationItem(
                R.drawable.ic_kadan_checklist, "Semua tugas", page == DashboardPage.Tasks, Modifier.weight(0.75f), reduceMotion = reduceMotion
            ) { onChangePage(DashboardPage.Tasks) }

            Box(Modifier.weight(1.3f))

            NavigationItem(
                R.drawable.ic_dashboard_calendar_today, "Kalender", page == DashboardPage.Calendar, Modifier.weight(0.85f), reduceMotion = reduceMotion
            ) { onChangePage(DashboardPage.Calendar) }
            NavigationItem(
                R.drawable.ic_kadan_note, "Knote", false, Modifier.weight(0.85f), showLabel = true, reduceMotion = reduceMotion, onClick = onOpenNotes
            )
            NavigationItem(
                R.drawable.ic_dashboard_timer, "Sesi fokus", false, Modifier.weight(0.85f), reduceMotion = reduceMotion, onClick = onOpenFocus
            )
        }
        AddTaskAction(onAddTask, Modifier.align(Alignment.TopCenter), reduceMotion)
    }
}

@Composable
private fun NavigationItem(
    @DrawableRes icon: Int,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    showLabel: Boolean = false,
    isMascot: Boolean = false,
    reduceMotion: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pillColor by animateColorAsState(
        targetValue = if (selected) DashboardIce else Color.Transparent,
        animationSpec = if (reduceMotion) tween(0) else tween(150),
        label = "navPill"
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .heightIn(min = 44.dp)
                .pressScale(interaction, reduceMotion, pressedScale = 0.94f)
                .clip(CircleShape)
                .selectable(
                    selected = selected, role = Role.Tab,
                    interactionSource = interaction, indication = null,
                    onClick = onClick
                )
                .semantics { if (!showLabel || !selected) contentDescription = label }
                .padding(vertical = 2.dp)
                .clip(CircleShape)
                .background(pillColor)
                .padding(horizontal = if (showLabel && selected) 8.dp else 7.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMascot) {
                // Logo kucing transparan (tanpa latar biru kotak).
                Image(
                    painter = painterResource(icon),
                    contentDescription = if (!showLabel || !selected) label else null,
                    modifier = Modifier.size(if (showLabel && selected) 22.dp else 28.dp)
                )
            } else {
                DashboardIcon(
                    icon,
                    if (selected) DashboardNavInk else DashboardIce,
                    if (!showLabel || !selected) label else null,
                    Modifier.size(22.dp)
                )
            }
            AnimatedVisibility(
                visible = showLabel && selected,
                enter = if (reduceMotion) fadeIn(tween(0))
                else fadeIn(tween(140)) + expandHorizontally(spring(dampingRatio = 0.9f, stiffness = 800f)),
                exit = fadeOut(tween(100)) + shrinkHorizontally(tween(130))
            ) {
                DashboardText(label, 12, FontWeight.ExtraBold, DashboardNavInk, maxLines = 1)
            }
        }
    }
}

@Composable
private fun AddTaskAction(onAddTask: () -> Unit, modifier: Modifier = Modifier, reduceMotion: Boolean = false) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier.height(84.dp).widthIn(min = 64.dp)
            .pressScale(interaction, reduceMotion, pressedScale = 0.92f)
            .clip(RoundedCornerShape(8.dp))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onAddTask)
            .semantics { contentDescription = "Tambah tugas" },
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            Modifier.size(48.dp).shadow(6.dp, CircleShape).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(DashboardOcean, DashboardDeepOcean))),
            contentAlignment = Alignment.Center
        ) {
            DashboardIcon(
                R.drawable.ic_dashboard_add,
                DashboardIce,
                modifier = Modifier.size(28.dp)
            )
        }
        // Label di dalam chip sewarna pill navigasi, sepenuhnya di
        // dalam batas kontainer nav (dulu teksnya menyeberang keluar
        // tepi bawah pill).
        Box(
            Modifier.align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(999.dp))
                .background(DashboardNav)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            DashboardText("Tambah", 11, FontWeight.ExtraBold, DashboardIce)
        }
        Box(
            Modifier.align(Alignment.TopEnd).size(18.dp).shadow(2.dp, CircleShape)
                .background(DashboardIce, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            DashboardIcon(R.drawable.ic_dashboard_add, DashboardNavInk, modifier = Modifier.size(14.dp))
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
        DashboardIcon(R.drawable.ic_dashboard_check, tint, modifier = Modifier.size(16.dp))
    }
}
