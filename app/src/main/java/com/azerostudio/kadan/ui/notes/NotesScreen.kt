package com.azerostudio.kadan.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.ui.theme.DashboardDeepOcean
import com.azerostudio.kadan.ui.theme.DashboardIce
import com.azerostudio.kadan.ui.theme.DashboardOcean
import com.azerostudio.kadan.ui.theme.HeroEnterTransition
import com.azerostudio.kadan.ui.theme.KnoteAccents
import com.azerostudio.kadan.ui.theme.statEnterTransition
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * NotesScreen (v1.6.0, nama fitur Knote sejak v1.6.1; redesign fluid
 * v1.8.0: masonry + hero + filter/sort + FAB + autosave) — Obsidian-style knote.
 *
 * Three destinations in one full-screen dialog (same pattern as
 * DeviceInfoScreen): list (+ search), editor/preview, graph.
 *  - Markdown subset renders in preview (see Markdown.kt); the editor
 *    is plain text with a small insert toolbar, like Obsidian source mode.
 *  - [[Wikilink]] in preview is tappable: existing note opens, missing
 *    note is created on the spot (Obsidian behaviour) and opened.
 *  - Backlinks + outgoing links are computed from real bodies.
 *  - Graph: nodes on a circle, edges from wikilinks, tap node to open;
 *    the same connections are also listed as text under the graph.
 *  - Leaving the editor autosaves a dirty, valid note (Obsidian-like);
 *    an untouched brand-new note is discarded instead of saved empty.
 */

private sealed interface NotesDestination {
    data object List : NotesDestination
    data object Graph : NotesDestination
    data class Editor(
        val noteId: Long?,
        val initialTitle: String,
        val startInPreview: Boolean,
        val initialBody: String = ""
    ) : NotesDestination
}

private val NoteDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy · HH.mm", Locale.forLanguageTag("id-ID"))
private val NoteZone: ZoneId = ZoneId.of("Asia/Jakarta")

private fun noteDateLabel(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(NoteZone).format(NoteDateFormat)

private fun uniqueNewNoteTitle(notes: List<Note>): String {
    val taken = notes.map { noteTitleKey(it.title) }.toSet()
    if (noteTitleKey("Knote baru") !in taken) return "Knote baru"
    var n = 2
    while (noteTitleKey("Knote baru $n") in taken) n++
    return "Knote baru $n"
}

@Composable
internal fun NotesScreen(
    notes: List<Note>,
    onCreateNote: (title: String, body: String, onCreated: (Long) -> Unit) -> Unit,
    onSaveNote: (note: Note, title: String, body: String) -> Unit,
    onTogglePinned: (Note) -> Unit,
    onDeleteNote: (Note) -> Unit,
    onBack: () -> Unit,
    startWithNewNote: Boolean = false,
    openNoteTitle: String? = null
) {

    // Kartu Knote di halaman depan bisa langsung masuk editor knote baru;
    // [[Judul]] dari catatan tugas langsung membuka knote itu kalau ada
    // (tidak ada -> daftar). Deklarasi harus sebelum openNote/createAndOpen:
    // fungsi lokal tidak bisa mereferensi variabel lokal yang belum
    // dideklarasikan (error compile v1.6.1).
    var destination by remember {
        val linked = openNoteTitle?.let { title ->
            notes.firstOrNull { it.title.equals(title.trim(), ignoreCase = true) }
        }
        mutableStateOf<NotesDestination>(
            when {
                linked != null ->
                    NotesDestination.Editor(linked.id, linked.title, startInPreview = true)
                startWithNewNote ->
                    NotesDestination.Editor(null, uniqueNewNoteTitle(notes), false)
                else -> NotesDestination.List
            }
        )
    }

    fun openNote(note: Note) {
        destination = NotesDestination.Editor(note.id, note.title, startInPreview = true)
    }

    fun createAndOpen(title: String, body: String = "") {
        onCreateNote(title, body) { id ->
            destination = NotesDestination.Editor(
                id, title, startInPreview = false, initialBody = body
            )
        }
    }

    fun uniqueNewTitle(): String = uniqueNewNoteTitle(notes)

    BackHandler {
        when (destination) {
            NotesDestination.List -> onBack()
            else -> destination = NotesDestination.List
        }
    }

    Dialog(
        onDismissRequest = {
            if (destination == NotesDestination.List) onBack()
            else destination = NotesDestination.List
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (val dest = destination) {
                NotesDestination.List -> NotesList(
                    notes = notes,
                    onOpenNote = ::openNote,
                    onNewNote = {
                        destination = NotesDestination.Editor(null, uniqueNewTitle(), false)
                    },
                    onNewFromTemplate = { title, body -> createAndOpen(title, body) },
                    onTogglePinned = onTogglePinned,
                    onDeleteNote = onDeleteNote,
                    onOpenGraph = { destination = NotesDestination.Graph },
                    onBack = onBack
                )

                NotesDestination.Graph -> NotesGraph(
                    notes = notes,
                    onOpenNote = ::openNote,
                    onBack = { destination = NotesDestination.List }
                )

                is NotesDestination.Editor -> key(dest.noteId, dest.initialTitle) {
                    NoteEditor(
                        notes = notes,
                        noteId = dest.noteId,
                        initialTitle = dest.initialTitle,
                        initialBody = dest.initialBody,
                        startInPreview = dest.startInPreview,
                        onCreateNote = onCreateNote,
                        onSaveNote = onSaveNote,
                        onTogglePinned = onTogglePinned,
                        onDeleteNote = { note ->
                            onDeleteNote(note)
                            destination = NotesDestination.List
                        },
                        onOpenNote = ::openNote,
                        onCreateAndOpen = ::createAndOpen,
                        onBackToList = { destination = NotesDestination.List }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotesHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
            Icon(
                painterResource(R.drawable.ic_kadan_arrow_back),
                contentDescription = "Kembali",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(Modifier.weight(1f).padding(start = 2.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        actions()
    }
}

/*
 * Knote list (v1.8.0 fluid redesign) — masonry 2 kolom, bukan daftar kaku:
 *  - Kartu staggered dengan tinggi bervariasi (preview 3-7 baris),
 *    entrance stagger (fade+rise per indeks), press scale spring.
 *  - Aksen gradient royal per knote (dari #tag pertama / hash judul),
 *    chip #tag dari body, chip wikilink, progress checkbox, waktu
 *    relatif ("baru saja", "5 mnt lalu") + jumlah kata.
 *  - Header hero gradient + maskot kucing + chip statistik, pencarian
 *    dengan tombol clear animasi, chip filter (Semua/Disematkan/#tag),
 *    toggle urutan (Terbaru/Judul), seksi Disematkan selalu di atas.
 *  - FAB extended "+ Knote baru" yang menyusut jadi ikon saat scroll,
 *    menggantikan tombol full-width lama.
 *  - Long-press kartu: sematkan/lepas + hapus (konfirmasi).
 *  - Empty state: maskot + CTA + chip template Jurnal/Ide/PR yang
 *    membuat knote terisi template lalu langsung membuka editor.
 */

private sealed interface KnoteFilter {
    data object All : KnoteFilter
    data object Pinned : KnoteFilter
    data class Tag(val name: String) : KnoteFilter
}

private enum class KnoteSort { RECENT, TITLE }

private fun relativeTimeLabel(epochMillis: Long, now: Long): String {
    val diff = (now - epochMillis).coerceAtLeast(0)
    val minutes = diff / 60_000
    val hours = diff / 3_600_000
    val days = diff / 86_400_000
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "$minutes mnt lalu"
        hours < 24 -> "$hours jam lalu"
        days == 1L -> "kemarin"
        days < 7 -> "$days hari lalu"
        else -> noteDateLabel(epochMillis)
    }
}

private fun knoteAccent(note: Note): Pair<Color, Color> {
    val seed = extractTags(note.body).firstOrNull() ?: note.title.lowercase()
    return KnoteAccents[seed.hashCode().mod(KnoteAccents.size)]
}

private fun uniqueTitle(base: String, notes: List<Note>): String {
    val taken = notes.map { noteTitleKey(it.title) }.toSet()
    if (noteTitleKey(base) !in taken) return base
    var n = 2
    while (noteTitleKey("$base $n") in taken) n++
    return "$base $n"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotesList(
    notes: List<Note>,
    onOpenNote: (Note) -> Unit,
    onNewNote: () -> Unit,
    onNewFromTemplate: (title: String, body: String) -> Unit,
    onTogglePinned: (Note) -> Unit,
    onDeleteNote: (Note) -> Unit,
    onOpenGraph: () -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<KnoteFilter>(KnoteFilter.All) }
    var sort by remember { mutableStateOf(KnoteSort.RECENT) }
    var deleteCandidate by remember { mutableStateOf<Note?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
        }
    }

    val totalLinks = remember(notes) { graphEdges(notes).size }
    val pinnedCount = remember(notes) { notes.count { it.pinned } }
    val allTags = remember(notes) {
        notes.flatMap { extractTags(it.body) }
            .groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }
    }
    // Filter tag yang sudah tidak ada (knote dihapus/diedit) balik ke Semua.
    LaunchedEffect(allTags) {
        val current = filter
        if (current is KnoteFilter.Tag && current.name !in allTags) {
            filter = KnoteFilter.All
        }
    }

    val sections: List<Pair<String?, List<Note>>> = remember(notes, query, filter, sort) {
        val q = query.trim()
        val filtered = notes.filter { note ->
            val matchesFilter = when (val f = filter) {
                KnoteFilter.All -> true
                KnoteFilter.Pinned -> note.pinned
                is KnoteFilter.Tag -> f.name in extractTags(note.body)
            }
            val matchesQuery = q.isEmpty() ||
                note.title.contains(q, ignoreCase = true) ||
                note.body.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
        fun sorted(list: List<Note>): List<Note> = when (sort) {
            KnoteSort.RECENT -> list.sortedByDescending { it.updatedAt }
            KnoteSort.TITLE -> list.sortedBy { it.title.lowercase() }
        }
        if (filter == KnoteFilter.All) {
            val pinned = sorted(filtered.filter { it.pinned })
            val rest = sorted(filtered.filter { !it.pinned })
            buildList {
                if (pinned.isNotEmpty()) add("Disematkan" to pinned)
                if (rest.isNotEmpty()) {
                    add((if (pinned.isEmpty()) null else "Semua knote") to rest)
                }
            }
        } else {
            if (filtered.isEmpty()) emptyList() else listOf(null to sorted(filtered))
        }
    }
    val visibleCount = sections.sumOf { it.second.size }

    val gridState = rememberLazyStaggeredGridState()
    val fabExpanded by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex == 0 &&
                gridState.firstVisibleItemScrollOffset < 60
        }
    }
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 10.dp
        ) {
            item(span = StaggeredGridItemSpan.FullLine) {
                AnimatedVisibility(visible = entered, enter = HeroEnterTransition) {
                    KnoteHeroHeader(
                        noteCount = notes.size,
                        pinnedCount = pinnedCount,
                        linkCount = totalLinks,
                        tagCount = allTags.size,
                        onBack = onBack,
                        onOpenGraph = onOpenGraph
                    )
                }
            }

            item(span = StaggeredGridItemSpan.FullLine) {
                AnimatedVisibility(visible = entered, enter = statEnterTransition(80)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Cari knote, isi, atau #tag…") },
                        leadingIcon = {
                            Icon(
                                painterResource(R.drawable.ic_kadan_search),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            AnimatedVisibility(
                                visible = query.isNotEmpty(),
                                enter = fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.6f),
                                exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.6f)
                            ) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        painterResource(R.drawable.ic_kadan_close),
                                        contentDescription = "Hapus pencarian",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }

            item(span = StaggeredGridItemSpan.FullLine) {
                AnimatedVisibility(visible = entered, enter = statEnterTransition(140)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier.weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KnoteFilterChip(
                                label = "Semua",
                                selected = filter == KnoteFilter.All
                            ) { filter = KnoteFilter.All }
                            KnoteFilterChip(
                                label = "Disematkan",
                                selected = filter == KnoteFilter.Pinned
                            ) { filter = KnoteFilter.Pinned }
                            allTags.forEach { tag ->
                                KnoteFilterChip(
                                    label = "#$tag",
                                    selected = filter == KnoteFilter.Tag(tag)
                                ) { filter = KnoteFilter.Tag(tag) }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        KnoteFilterChip(
                            label = if (sort == KnoteSort.RECENT) "Terbaru" else "A–Z Judul",
                            selected = false,
                            icon = if (sort == KnoteSort.RECENT) {
                                R.drawable.ic_kadan_arrow_down
                            } else {
                                null
                            }
                        ) {
                            sort = if (sort == KnoteSort.RECENT) {
                                KnoteSort.TITLE
                            } else {
                                KnoteSort.RECENT
                            }
                        }
                    }
                }
            }

            if (notes.isEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    KnoteEmptyState(
                        onNewNote = onNewNote,
                        onTemplate = { title, body -> onNewFromTemplate(title, body) },
                        notes = notes
                    )
                }
            } else if (visibleCount == 0) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.kadan_cat_launcher),
                            contentDescription = null,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            "Tidak ada knote yang cocok",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            when {
                                query.isNotBlank() -> "Tidak ada hasil buat \"$query\"."
                                filter == KnoteFilter.Pinned ->
                                    "Belum ada knote yang disematkan. Long-press kartu buat menyematkan."
                                else -> "Coba filter lain."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (query.isNotBlank() || filter != KnoteFilter.All) {
                            TextButton(onClick = {
                                query = ""
                                filter = KnoteFilter.All
                            }) { Text("Reset pencarian & filter") }
                        }
                    }
                }
            }

            sections.forEach { (sectionTitle, sectionNotes) ->
                if (sectionTitle != null) {
                    item(
                        key = "section-$sectionTitle",
                        span = StaggeredGridItemSpan.FullLine
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            if (sectionTitle == "Disematkan") {
                                Icon(
                                    painterResource(R.drawable.ic_kadan_pin),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                sectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${sectionNotes.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                items(sectionNotes, key = { it.id }) { note ->
                    val indexInSection = sectionNotes.indexOf(note)
                    KnoteCard(
                        note = note,
                        entranceIndex = indexInSection,
                        now = now,
                        linkCount = outgoingLinksOf(notes, note).size +
                            unresolvedLinksOf(notes, note).size,
                        onOpen = { onOpenNote(note) },
                        onTagTap = { tag -> filter = KnoteFilter.Tag(tag) },
                        onTogglePinned = { onTogglePinned(note) },
                        onDelete = { deleteCandidate = note }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onNewNote,
            expanded = fabExpanded,
            icon = {
                Icon(painterResource(R.drawable.ic_dashboard_add), null, Modifier.size(20.dp))
            },
            text = { Text("Knote baru", fontWeight = FontWeight.ExtraBold) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 18.dp)
        )
    }

    deleteCandidate?.let { note ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Hapus knote ini?") },
            text = {
                Text(
                    "\"${note.title}\" akan dihapus permanen dari database lokal. " +
                        "Wikilink ke knote ini jadi tidak terhubung."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteCandidate = null
                    onDeleteNote(note)
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun KnoteHeroHeader(
    noteCount: Int,
    pinnedCount: Int,
    linkCount: Int,
    tagCount: Int,
    onBack: () -> Unit,
    onOpenGraph: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(listOf(DashboardOcean, DashboardDeepOcean))
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_kadan_arrow_back),
                        contentDescription = "Kembali",
                        tint = DashboardIce,
                        modifier = Modifier.size(25.dp)
                    )
                }
                Image(
                    painter = painterResource(R.drawable.kadan_cat_launcher),
                    contentDescription = null,
                    modifier = Modifier.size(46.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Knote",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = DashboardIce
                    )
                    Text(
                        "Catatan markdown yang saling terhubung",
                        style = MaterialTheme.typography.bodySmall,
                        color = DashboardIce.copy(alpha = 0.82f)
                    )
                }
                IconButton(onClick = onOpenGraph, modifier = Modifier.size(40.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_kadan_graph),
                        contentDescription = "Graph Knote",
                        tint = DashboardIce,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KnoteStatChip("$noteCount knote")
            KnoteStatChip("$pinnedCount disematkan")
            KnoteStatChip("$linkCount wikilink")
            KnoteStatChip("$tagCount #tag")
        }
    }
}

@Composable
private fun KnoteStatChip(label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun KnoteFilterChip(label: String, selected: Boolean, icon: Int? = null, onClick: () -> Unit) {
    val container by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(220),
        label = "filterChipContainer"
    )
    val content by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(220),
        label = "filterChipContent"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = container,
        modifier = Modifier.heightIn(min = 36.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = content,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KnoteCard(
    note: Note,
    entranceIndex: Int,
    now: Long,
    linkCount: Int,
    onOpen: () -> Unit,
    onTagTap: (String) -> Unit,
    onTogglePinned: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = remember(note.id, note.title, note.body) { knoteAccent(note) }
    val tags = remember(note.body) { extractTags(note.body) }
    val preview = remember(note.body) { notePreview(note.body, maxChars = 320) }
    val words = remember(note.body) { wordCount(note.body) }
    val (doneChecks, totalChecks) = remember(note.body) { checkboxCounts(note.body) }

    var shown by remember(note.id) { mutableStateOf(false) }
    LaunchedEffect(note.id) {
        delay((entranceIndex % 12) * 45L)
        shown = true
    }
    val entrance by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(200),
        label = "knoteEntrance"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "knotePressScale"
    )
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
                .graphicsLayer {
                    alpha = entrance
                    translationY = (1f - entrance) * 36f
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onOpen,
                    onLongClick = { menuOpen = true }
                )
        ) {
            Column {
                Box(
                    Modifier.fillMaxWidth().height(7.dp)
                        .background(
                            Brush.horizontalGradient(listOf(accent.first, accent.second))
                        )
                )
                Column(
                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            note.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (note.pinned) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                painterResource(R.drawable.ic_kadan_pin),
                                contentDescription = "Disematkan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (preview.isNotEmpty()) {
                        Text(
                            preview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = when {
                                preview.length < 70 -> 3
                                preview.length < 170 -> 5
                                else -> 7
                            },
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (totalChecks > 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { doneChecks.toFloat() / totalChecks },
                                modifier = Modifier.fillMaxWidth().height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            Text(
                                "$doneChecks/$totalChecks selesai",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (tags.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tags.take(2).forEach { tag ->
                                Surface(
                                    onClick = { onTagTap(tag) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        "#$tag",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        modifier = Modifier.padding(
                                            horizontal = 9.dp, vertical = 4.dp
                                        )
                                    )
                                }
                            }
                            if (tags.size > 2) {
                                Text(
                                    "+${tags.size - 2}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${relativeTimeLabel(note.updatedAt, now)} · $words kata",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        if (linkCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_kadan_note),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        "$linkCount",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (note.pinned) "Lepas sematan" else "Sematkan") },
                leadingIcon = {
                    Icon(
                        painterResource(R.drawable.ic_kadan_pin),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    menuOpen = false
                    onTogglePinned()
                }
            )
            DropdownMenuItem(
                text = { Text("Buka knote") },
                leadingIcon = {
                    Icon(
                        painterResource(R.drawable.ic_kadan_note),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    menuOpen = false
                    onOpen()
                }
            )
            DropdownMenuItem(
                text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(
                        painterResource(R.drawable.ic_kadan_delete),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    menuOpen = false
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun KnoteEmptyState(
    notes: List<Note>,
    onNewNote: () -> Unit,
    onTemplate: (title: String, body: String) -> Unit
) {
    val todayLabel = remember {
        Instant.now().atZone(NoteZone)
            .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(132.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            )
                        )
                )
                Image(
                    painter = painterResource(R.drawable.kadan_cat_launcher),
                    contentDescription = null,
                    modifier = Modifier.size(112.dp)
                )
            }
            Text(
                "Belum ada knote",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Tulis markdown, kasih #tag, lalu hubungkan knote pakai " +
                    "[[Judul Knote]] seperti Obsidian.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onNewNote,
                modifier = Modifier.padding(top = 4.dp).heightIn(min = 50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(painterResource(R.drawable.ic_dashboard_add), null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buat knote pertama", fontWeight = FontWeight.Bold)
            }
            Text(
                "atau mulai dari template:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KnoteFilterChip(label = "Jurnal", selected = false) {
                    onTemplate(
                        uniqueTitle("Jurnal $todayLabel", notes),
                        "# Jurnal $todayLabel\n\n## Hari ini\n- \n\n" +
                            "## Besok\n- [ ] \n\n#jurnal\n"
                    )
                }
                KnoteFilterChip(label = "Ide", selected = false) {
                    onTemplate(
                        uniqueTitle("Ide baru", notes),
                        "# Ide\n\n## Masalah\n\n## Solusi\n\n" +
                            "## Langkah pertama\n- [ ] \n\n#ide\n"
                    )
                }
                KnoteFilterChip(label = "PR", selected = false) {
                    onTemplate(
                        uniqueTitle("PR $todayLabel", notes),
                        "# PR $todayLabel\n\n- [ ] \n- [ ] \n\n#pr #sekolah\n"
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteEditor(
    notes: List<Note>,
    noteId: Long?,
    initialTitle: String,
    initialBody: String = "",
    startInPreview: Boolean,
    onCreateNote: (title: String, body: String, onCreated: (Long) -> Unit) -> Unit,
    onSaveNote: (note: Note, title: String, body: String) -> Unit,
    onTogglePinned: (Note) -> Unit,
    onDeleteNote: (Note) -> Unit,
    onOpenNote: (Note) -> Unit,
    onCreateAndOpen: (String) -> Unit,
    onBackToList: () -> Unit
) {
    val existing = notes.firstOrNull { it.id == noteId }
    var editingId by remember { mutableStateOf(noteId) }
    var title by remember { mutableStateOf(existing?.title ?: initialTitle) }
    var bodyValue by remember { mutableStateOf(TextFieldValue(existing?.body ?: initialBody)) }
    var preview by remember { mutableStateOf(startInPreview && existing != null) }
    var savedOnce by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Snapshot terakhir yang benar-benar tersimpan (autosave knote baru
    // membuat note di DB tapi `existing` tetap null di sesi editor ini,
    // jadi dirty harus dibandingkan ke snapshot ini, bukan cuma existing).
    var lastSaved by remember { mutableStateOf<Pair<String, String>?>(null) }
    val savedTitle = lastSaved?.first ?: existing?.title ?: initialTitle
    val savedBody = lastSaved?.second ?: existing?.body ?: initialBody
    val dirty = title != savedTitle || bodyValue.text != savedBody
    val duplicateTitle = notes.any {
        it.id != editingId && noteTitleKey(it.title) == noteTitleKey(title)
    }
    val titleValid = title.isNotBlank() && !duplicateTitle

    fun save(onDone: () -> Unit = {}) {
        if (!titleValid) return
        val snapshot = title to bodyValue.text
        val current = notes.firstOrNull { it.id == editingId }
        if (current != null) {
            onSaveNote(current, snapshot.first, snapshot.second)
            lastSaved = snapshot
            savedOnce = true
            onDone()
        } else {
            onCreateNote(snapshot.first, snapshot.second) { id ->
                editingId = id
                lastSaved = snapshot
                savedOnce = true
                onDone()
            }
        }
    }

    fun leave(navigate: () -> Unit) {
        // Autosave a dirty valid note; discard an untouched new note.
        if (dirty && titleValid) save(navigate) else navigate()
    }

    // Autosave v1.8.0: debounce 1,2 dtk setelah berhenti mengetik.
    // Knote baru yang belum disentuh (body kosong) tidak dibuat diam-diam;
    // judul duplikat memblokir autosave sama seperti tombol Simpan.
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(title, bodyValue.text) {
        if (!dirty || !titleValid) return@LaunchedEffect
        if (editingId == null && bodyValue.text.isBlank()) return@LaunchedEffect
        delay(1_200)
        saving = true
        save { saving = false }
    }
    val liveWords = remember(bodyValue.text) { wordCount(bodyValue.text) }
    val liveTags = remember(bodyValue.text) { extractTags(bodyValue.text) }

    BackHandler { leave(onBackToList) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NotesHeader(
            title = if (preview) "Knote" else "Edit knote",
            subtitle = when {
                duplicateTitle -> "Judul sudah dipakai knote lain"
                preview && existing != null ->
                    "Diubah ${relativeTimeLabel(existing.updatedAt, System.currentTimeMillis())}" +
                        " · $liveWords kata"
                else -> "$liveWords kata · ${bodyValue.text.length} karakter"
            },
            onBack = { leave(onBackToList) }
        ) {
            if (existing != null) {
                IconButton(onClick = { onTogglePinned(existing) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_kadan_pin),
                        contentDescription = if (existing.pinned) "Lepas sematan" else "Sematkan",
                        tint = if (existing.pinned) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            IconButton(onClick = { preview = !preview }, modifier = Modifier.size(48.dp)) {
                Icon(
                    painterResource(
                        if (preview) R.drawable.ic_kadan_note else R.drawable.ic_kadan_visibility
                    ),
                    contentDescription = if (preview) "Edit" else "Pratinjau",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        if (!preview) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val statusColor by animateColorAsState(
                    targetValue = when {
                        duplicateTitle -> MaterialTheme.colorScheme.error
                        saving -> MaterialTheme.colorScheme.primary
                        dirty -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    },
                    animationSpec = tween(220),
                    label = "autosaveDot"
                )
                Box(
                    Modifier.size(9.dp).clip(CircleShape).background(statusColor)
                )
                Text(
                    when {
                        duplicateTitle -> "Judul duplikat — belum bisa disimpan"
                        saving -> "Menyimpan…"
                        dirty -> "Belum disimpan · autosave aktif"
                        savedOnce || existing != null -> "Tersimpan otomatis"
                        else -> "Knote baru"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (preview) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    title.ifBlank { "(tanpa judul)" },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                if (liveTags.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        liveTags.take(5).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    "#$tag",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                if (bodyValue.text.isBlank()) {
                    Text(
                        "Knote ini masih kosong. Ketuk ikon pensil buat menulis.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    MarkdownBody(
                        body = bodyValue.text,
                        notes = notes,
                        onWikiLink = { target ->
                            val resolved = resolveWikiLink(notes, target)
                            if (resolved != null) {
                                if (resolved.id != editingId) leave { onOpenNote(resolved) }
                            } else {
                                leave { onCreateAndOpen(target) }
                            }
                        },
                        onToggleCheckbox = { index ->
                            bodyValue = bodyValue.copy(
                                text = toggleCheckboxAt(bodyValue.text, index)
                            )
                            // Checkbox tap is a real edit: persist right away.
                            val current = notes.firstOrNull { it.id == editingId }
                            if (current != null && titleValid) {
                                onSaveNote(current, title, bodyValue.text)
                            }
                        }
                    )
                }

                val current = notes.firstOrNull { it.id == editingId }
                if (current != null) {
                    val outgoing = outgoingLinksOf(notes, current)
                    val unresolved = unresolvedLinksOf(notes, current)
                    val backlinks = backlinksOf(notes, current)
                    if (outgoing.isNotEmpty() || unresolved.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            "Tautan keluar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        outgoing.forEach { linked ->
                            LinkRow(linked.title, exists = true) {
                                leave { onOpenNote(linked) }
                            }
                        }
                        unresolved.forEach { target ->
                            LinkRow("$target (belum ada — ketuk buat bikin)", exists = false) {
                                leave { onCreateAndOpen(target) }
                            }
                        }
                    }
                    if (backlinks.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            "Backlinks — knote yang menaut ke sini",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        backlinks.forEach { linked ->
                            LinkRow(linked.title, exists = true) {
                                leave { onOpenNote(linked) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        } else {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Judul") },
                isError = duplicateTitle,
                supportingText = if (duplicateTitle) {
                    { Text("Judul ini sudah dipakai — wikilink [[…]] butuh judul unik.") }
                } else {
                    null
                },
                shape = RoundedCornerShape(16.dp)
            )

            MarkdownToolbar { action ->
                bodyValue = applyToolbarAction(bodyValue, action)
            }

            OutlinedTextField(
                value = bodyValue,
                onValueChange = { bodyValue = it },
                modifier = Modifier.fillMaxWidth().weight(1f),
                placeholder = {
                    Text(
                        "Tulis markdown di sini…\n\n# Judul\n**tebal** *miring*\n" +
                            "- [ ] tugas\nHubungkan: [[Judul Knote Lain]]"
                    )
                },
                shape = RoundedCornerShape(16.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (existing != null) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_kadan_delete),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            }
            Button(
                onClick = { save() },
                enabled = titleValid && dirty,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    when {
                        saving -> "Menyimpan…"
                        dirty -> "Simpan sekarang"
                        else -> "Tersimpan"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus knote ini?") },
            text = {
                Text(
                    "\"${existing.title}\" akan dihapus permanen dari database lokal. " +
                        "Wikilink ke knote ini jadi tidak terhubung."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDeleteNote(existing)
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun LinkRow(label: String, exists: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_kadan_note),
                contentDescription = null,
                tint = if (exists) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                label,
                fontWeight = FontWeight.Bold,
                color = if (exists) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

private enum class ToolbarAction { BOLD, ITALIC, HEADING, BULLET, CHECKBOX, WIKILINK, TAG, CODE, QUOTE }

@Composable
private fun MarkdownToolbar(onAction: (ToolbarAction) -> Unit) {
    val items = listOf(
        "B" to ToolbarAction.BOLD,
        "I" to ToolbarAction.ITALIC,
        "H2" to ToolbarAction.HEADING,
        "• List" to ToolbarAction.BULLET,
        "- [ ]" to ToolbarAction.CHECKBOX,
        "[[Link]]" to ToolbarAction.WIKILINK,
        "#tag" to ToolbarAction.TAG,
        "`kode`" to ToolbarAction.CODE,
        "> Quote" to ToolbarAction.QUOTE
    )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (label, action) ->
            key(action) {
                val chipInteraction = remember { MutableInteractionSource() }
                val chipPressed by chipInteraction.collectIsPressedAsState()
                val chipScale by animateFloatAsState(
                    targetValue = if (chipPressed) 0.92f else 1f,
                    animationSpec = spring(
                        dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium
                    ),
                    label = "toolbarChipScale"
                )
                Surface(
                    onClick = { onAction(action) },
                    interactionSource = chipInteraction,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.heightIn(min = 44.dp)
                        .graphicsLayer { scaleX = chipScale; scaleY = chipScale }
                ) {
                    Box(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

/** Insert/wrap markdown at the cursor (or around the selection). */
private fun applyToolbarAction(value: TextFieldValue, action: ToolbarAction): TextFieldValue {
    val text = value.text
    val selection = value.selection
    val selected = if (selection.collapsed) "" else text.substring(selection.min, selection.max)

    fun wrapPair(open: String, close: String, placeholder: String): TextFieldValue {
        val inner = selected.ifEmpty { placeholder }
        val replacement = "$open$inner$close"
        val newText = text.replaceRange(selection.min, selection.max, replacement)
        val cursor = if (selected.isEmpty()) {
            selection.min + open.length + inner.length
        } else {
            selection.min + replacement.length
        }
        return TextFieldValue(newText, TextRange(cursor))
    }

    fun wrap(marker: String, placeholder: String): TextFieldValue =
        wrapPair(marker, marker, placeholder)

    fun linePrefix(prefix: String, placeholder: String): TextFieldValue {
        val lineStart = text.lastIndexOf('\n', (selection.min - 1).coerceAtLeast(0)) + 1
        val atLineStart = selection.min == lineStart
        val insert = if (atLineStart) prefix else "\n$prefix"
        val body = if (selected.isEmpty() && atLineStart &&
            (lineStart >= text.length || text[lineStart] == '\n')
        ) placeholder else ""
        val newText = text.replaceRange(selection.min, selection.max, insert + selected + body)
        val cursor = selection.min + insert.length + selected.length + body.length
        return TextFieldValue(newText, TextRange(cursor))
    }

    return when (action) {
        ToolbarAction.BOLD -> wrap("**", "tebal")
        ToolbarAction.ITALIC -> wrap("*", "miring")
        ToolbarAction.CODE -> wrap("`", "kode")
        ToolbarAction.WIKILINK -> wrapPair("[[", "]]", "Judul Knote")
        ToolbarAction.TAG -> {
            val needsSpace = selection.min > 0 &&
                !text[selection.min - 1].isWhitespace()
            val insert = (if (needsSpace) " " else "") + "#" +
                selected.ifEmpty { "tag" } + " "
            val newText = text.replaceRange(selection.min, selection.max, insert)
            TextFieldValue(newText, TextRange(selection.min + insert.length - 1))
        }
        ToolbarAction.HEADING -> linePrefix("## ", "Judul")
        ToolbarAction.BULLET -> linePrefix("- ", "poin")
        ToolbarAction.CHECKBOX -> linePrefix("- [ ] ", "tugas")
        ToolbarAction.QUOTE -> linePrefix("> ", "kutipan")
    }
}

/** Flip the [index]-th "- [ ]" / "- [x]" in [body] (preview tap). */
private fun toggleCheckboxAt(body: String, index: Int): String {
    val regex = Regex("""(?m)^(\s*[-*]\s+)\[( |x|X)]""")
    var seen = -1
    return regex.replace(body) { match ->
        seen++
        if (seen == index) {
            val flipped = if (match.groupValues[2].lowercase() == "x") " " else "x"
            "${match.groupValues[1]}[$flipped]"
        } else {
            match.value
        }
    }
}

@Composable
private fun MarkdownBody(
    body: String,
    notes: List<Note>,
    onWikiLink: (String) -> Unit,
    onToggleCheckbox: (Int) -> Unit
) {
    val blocks = remember(body) { parseMarkdown(body) }
    // Ordinal of each checkbox block among all checkboxes, so a preview
    // tap can flip the matching "- [ ]" line in the raw markdown.
    val checkboxOrdinals = remember(blocks) {
        var next = 0
        blocks.map { block ->
            if (block is MdBlock.Bullet && block.checked != null) next++ else -1
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        blocks.forEachIndexed { blockIndex, block ->
            when (block) {
                is MdBlock.Heading -> InlineMarkdown(
                    text = block.text,
                    style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineSmall
                        2 -> MaterialTheme.typography.titleLarge
                        else -> MaterialTheme.typography.titleMedium
                    },
                    fontWeight = FontWeight.ExtraBold,
                    notes = notes,
                    onWikiLink = onWikiLink
                )

                is MdBlock.Paragraph -> InlineMarkdown(
                    text = block.text,
                    style = MaterialTheme.typography.bodyLarge,
                    notes = notes,
                    onWikiLink = onWikiLink
                )

                is MdBlock.Bullet -> {
                    if (block.checked != null) {
                        val index = checkboxOrdinals[blockIndex]
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleCheckbox(index) }
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                Modifier.size(22.dp)
                                    .border(
                                        1.6.dp,
                                        if (block.checked) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        RoundedCornerShape(6.dp)
                                    )
                                    .background(
                                        if (block.checked) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            Color.Transparent
                                        },
                                        RoundedCornerShape(6.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (block.checked) {
                                    Icon(
                                        painterResource(R.drawable.ic_dashboard_check),
                                        contentDescription = "Selesai",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            InlineMarkdown(
                                text = block.text,
                                style = MaterialTheme.typography.bodyLarge,
                                strikethrough = block.checked,
                                notes = notes,
                                onWikiLink = onWikiLink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "•",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.width(22.dp)
                            )
                            InlineMarkdown(
                                text = block.text,
                                style = MaterialTheme.typography.bodyLarge,
                                notes = notes,
                                onWikiLink = onWikiLink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is MdBlock.Numbered -> Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "${block.number}.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.width(28.dp)
                    )
                    InlineMarkdown(
                        text = block.text,
                        style = MaterialTheme.typography.bodyLarge,
                        notes = notes,
                        onWikiLink = onWikiLink,
                        modifier = Modifier.weight(1f)
                    )
                }

                is MdBlock.Quote -> Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Box(
                        Modifier.width(3.dp).heightIn(min = 24.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    InlineMarkdown(
                        text = block.text,
                        style = MaterialTheme.typography.bodyLarge,
                        fontStyle = FontStyle.Italic,
                        notes = notes,
                        onWikiLink = onWikiLink,
                        modifier = Modifier.weight(1f)
                    )
                }

                is MdBlock.Code -> Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        block.text,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                MdBlock.Divider -> HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun InlineMarkdown(
    text: String,
    style: TextStyle,
    notes: List<Note>,
    onWikiLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    strikethrough: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val unresolvedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val codeBackground = MaterialTheme.colorScheme.surfaceContainerHighest
    val annotated: AnnotatedString = remember(text, notes, primary, unresolvedColor, strikethrough) {
        buildAnnotatedString {
            val wrap: () -> Unit = {
                parseInline(text).forEach { segment ->
                    when (segment) {
                        is MdSegment.Text -> append(segment.text)
                        is MdSegment.Bold -> withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
                            append(segment.text)
                        }
                        is MdSegment.Italic -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(segment.text)
                        }
                        is MdSegment.Code -> withStyle(
                            SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)
                        ) { append(segment.text) }
                        is MdSegment.WikiLink -> {
                            val exists = resolveWikiLink(notes, segment.target) != null
                            pushStringAnnotation("wikilink", segment.target)
                            withStyle(
                                SpanStyle(
                                    color = if (exists) primary else unresolvedColor,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) { append(segment.label) }
                            pop()
                        }
                    }
                }
            }
            if (strikethrough) {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { wrap() }
            } else {
                wrap()
            }
        }
    }

    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = annotated,
        style = style,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        onTextLayout = { layout = it },
        modifier = modifier.pointerInput(annotated) {
            detectTapGestures { position ->
                val result = layout ?: return@detectTapGestures
                val offset = result.getOffsetForPosition(position)
                annotated.getStringAnnotations("wikilink", offset, offset)
                    .firstOrNull()?.let { onWikiLink(it.item) }
            }
        }
    )
}

@Composable
private fun NotesGraph(
    notes: List<Note>,
    onOpenNote: (Note) -> Unit,
    onBack: () -> Unit
) {
    val edges = remember(notes) { graphEdges(notes) }
    val degree = remember(notes, edges) {
        val map = mutableMapOf<Long, Int>()
        edges.forEach { (from, to) ->
            map[from] = (map[from] ?: 0) + 1
            map[to] = (map[to] ?: 0) + 1
        }
        map
    }
    val graphNotes = remember(notes, degree) {
        notes.sortedByDescending { degree[it.id] ?: 0 }.take(40)
    }
    val byId = remember(notes) { notes.associateBy { it.id } }
    val density = androidx.compose.ui.platform.LocalDensity.current

    // Interaksi graph: node bisa diseret, kanvas bisa di-pinch zoom +
    // pan, tap node memilih (highlight koneksi), tap lagi membuka.
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var dragOffsets by remember { mutableStateOf<Map<Long, Offset>>(emptyMap()) }
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val neighbors = remember(selectedId, edges) {
        val sel = selectedId ?: return@remember emptySet<Long>()
        edges.flatMap { (a, b) ->
            when (sel) { a -> listOf(b); b -> listOf(a); else -> emptyList() }
        }.toSet()
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NotesHeader(
            title = "Graph Knote",
            subtitle = "${notes.size} knote · ${edges.size} koneksi wikilink",
            onBack = onBack
        )

        if (notes.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Graph masih kosong",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Bikin dua knote, lalu hubungkan dengan menulis " +
                            "[[Judul Knote Lain]] di dalam isinya. Node dan " +
                            "garis koneksinya muncul di sini.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            // Tinggi kartu proporsional jumlah node — 2 knote tidak
            // butuh kartu raksasa yang hampa.
            val cardHeight = when {
                graphNotes.size <= 2 -> 208.dp
                graphNotes.size <= 4 -> 248.dp
                graphNotes.size <= 8 -> 300.dp
                else -> 360.dp
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().height(cardHeight)
                ) {
                    val widthDp = maxWidth.value
                    val heightDp = maxHeight.value
                    // Layout adaptif (satuan dp, relatif titik tengah):
                    // sedikit node = cluster rapat di tengah; banyak
                    // node = lingkaran awal lalu relaksasi force-directed
                    // deterministik (tolak antar-node + pegas wikilink +
                    // gravitasi tengah), jadi yang terhubung berkumpul.
                    val basePositions = remember(graphNotes, edges, widthDp, heightDp) {
                        val n = graphNotes.size
                        val pts = MutableList(n) { i ->
                            when {
                                n == 1 -> Offset.Zero
                                n == 2 -> Offset(if (i == 0) -64f else 64f, 0f)
                                else -> {
                                    val spread = when {
                                        n <= 4 -> 78f
                                        n <= 8 -> minOf(widthDp, heightDp) * 0.34f
                                        else -> minOf(widthDp, heightDp) * 0.40f
                                    }
                                    val angle = 2 * PI * i / n - PI / 2
                                    Offset(
                                        (spread * cos(angle)).toFloat(),
                                        (spread * sin(angle)).toFloat()
                                    )
                                }
                            }
                        }
                        if (n > 4) {
                            val indexOf = graphNotes.withIndex()
                                .associate { (i, note) -> note.id to i }
                            val links = edges.mapNotNull { (a, b) ->
                                val ia = indexOf[a]; val ib = indexOf[b]
                                if (ia != null && ib != null) ia to ib else null
                            }
                            val maxX = widthDp / 2 - 52f
                            val maxY = heightDp / 2 - 44f
                            repeat(90) {
                                val force = MutableList(n) { Offset.Zero }
                                for (i in 0 until n) {
                                    for (j in i + 1 until n) {
                                        var dx = pts[i].x - pts[j].x
                                        var dy = pts[i].y - pts[j].y
                                        var distSq = dx * dx + dy * dy
                                        if (distSq < 1f) { dx = (i - j).toFloat(); dy = 1f; distSq = dx * dx + 1f }
                                        val repulse = 5200f / distSq
                                        val dist = kotlin.math.sqrt(distSq)
                                        val fx = dx / dist * repulse
                                        val fy = dy / dist * repulse
                                        force[i] += Offset(fx, fy)
                                        force[j] -= Offset(fx, fy)
                                    }
                                }
                                links.forEach { (a, b) ->
                                    val dx = pts[b].x - pts[a].x
                                    val dy = pts[b].y - pts[a].y
                                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                                        .coerceAtLeast(1f)
                                    val pull = (dist - 108f) * 0.045f
                                    val fx = dx / dist * pull
                                    val fy = dy / dist * pull
                                    force[a] += Offset(fx, fy)
                                    force[b] -= Offset(fx, fy)
                                }
                                for (i in 0 until n) {
                                    val gravity = Offset(-pts[i].x, -pts[i].y) * 0.012f
                                    val moved = pts[i] + (force[i] + gravity)
                                        .let { Offset(it.x.coerceIn(-9f, 9f), it.y.coerceIn(-9f, 9f)) }
                                    pts[i] = Offset(
                                        moved.x.coerceIn(-maxX, maxX),
                                        moved.y.coerceIn(-maxY, maxY)
                                    )
                                }
                            }
                        }
                        graphNotes.mapIndexed { i, note -> note.id to pts[i] }.toMap()
                    }
                    fun finalPos(id: Long): Offset {
                        val base = basePositions[id] ?: Offset.Zero
                        val drag = dragOffsets[id] ?: Offset.Zero
                        return (base + drag) * scale + pan
                    }

                    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.13f)
                    val edgeColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.40f)
                    val edgeDim = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f)
                    val edgeHot = MaterialTheme.colorScheme.primary
                    Box(
                        Modifier.fillMaxSize().pointerInput(Unit) {
                            detectTransformGestures { _, panChange, zoom, _ ->
                                scale = (scale * zoom).coerceIn(0.55f, 2.6f)
                                pan += panChange / density.density
                            }
                        }
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val step = 26.dp.toPx()
                            var gx = step / 2
                            while (gx < size.width) {
                                var gy = step / 2
                                while (gy < size.height) {
                                    drawCircle(dotColor, radius = 1.5f, center = Offset(gx, gy))
                                    gy += step
                                }
                                gx += step
                            }
                            val cx = size.width / 2
                            val cy = size.height / 2
                            edges.forEach { (from, to) ->
                                if (from !in basePositions || to !in basePositions) return@forEach
                                val a = finalPos(from)
                                val b = finalPos(to)
                                val hot = selectedId != null &&
                                    (from == selectedId || to == selectedId)
                                drawLine(
                                    color = when {
                                        hot -> edgeHot
                                        selectedId != null -> edgeDim
                                        else -> edgeColor
                                    },
                                    start = Offset(cx + a.x.dp.toPx(), cy + a.y.dp.toPx()),
                                    end = Offset(cx + b.x.dp.toPx(), cy + b.y.dp.toPx()),
                                    strokeWidth = if (hot) 4.5f else 2.5f
                                )
                            }
                            // 0 koneksi: garis putus-putus penghubung
                            // bayangan antar dua node pertama, biar hint
                            // wikilink-nya kebayang, bukan kartu melompong.
                            if (edges.isEmpty() && graphNotes.size >= 2) {
                                val a = finalPos(graphNotes[0].id)
                                val b = finalPos(graphNotes[1].id)
                                drawLine(
                                    color = edgeDim,
                                    start = Offset(cx + a.x.dp.toPx(), cy + a.y.dp.toPx()),
                                    end = Offset(cx + b.x.dp.toPx(), cy + b.y.dp.toPx()),
                                    strokeWidth = 2.5f,
                                    pathEffect = androidx.compose.ui.graphics.PathEffect
                                        .dashPathEffect(floatArrayOf(10f, 10f))
                                )
                            }
                        }

                        graphNotes.forEach { note ->
                            val pos = finalPos(note.id)
                            val connections = degree[note.id] ?: 0
                            val isSelected = note.id == selectedId
                            val isNeighbor = note.id in neighbors
                            val dimmed = selectedId != null && !isSelected && !isNeighbor
                            val dotSize = (32 + connections * 5).coerceAtMost(56).dp
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .offset(
                                        x = (widthDp / 2).dp + pos.x.dp - 55.dp,
                                        y = (heightDp / 2).dp + pos.y.dp - dotSize / 2
                                    )
                                    .width(110.dp)
                                    .clickable {
                                        if (isSelected) onOpenNote(note)
                                        else selectedId = note.id
                                    }
                                    .pointerInput(note.id) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val delta = dragAmount / density.density / scale
                                            dragOffsets = dragOffsets +
                                                (note.id to ((dragOffsets[note.id] ?: Offset.Zero) + delta))
                                        }
                                    }
                            ) {
                                Box(
                                    Modifier.size(dotSize)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                connections > 0 ->
                                                    MaterialTheme.colorScheme.primaryContainer
                                                else ->
                                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                            }.copy(alpha = if (dimmed) 0.45f else 1f)
                                        )
                                        .border(
                                            width = if (isSelected || isNeighbor) 2.5.dp else 1.dp,
                                            color = if (isSelected || isNeighbor) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        note.title.trim().firstOrNull()?.uppercase() ?: "?",
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            connections > 0 ->
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    note.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                        .copy(alpha = if (dimmed) 0.45f else 1f),
                                    modifier = Modifier.widthIn(max = 110.dp)
                                        .padding(top = 3.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            MaterialTheme.colorScheme.surface
                                                .copy(alpha = 0.72f)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }

                        if (scale != 1f || pan != Offset.Zero || dragOffsets.isNotEmpty()) {
                            Surface(
                                onClick = {
                                    scale = 1f; pan = Offset.Zero
                                    dragOffsets = emptyMap()
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    "Reset posisi",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp, vertical = 6.dp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Text(
                "Seret node buat mindahin · cubit buat zoom · tap node " +
                    "buat lihat koneksinya, tap lagi buat buka knote-nya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val selected = selectedId?.let { byId[it] }
            if (selected != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                selected.title,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${degree[selected.id] ?: 0} koneksi wikilink",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Button(onClick = { onOpenNote(selected) }) {
                            Text("Buka Knote")
                        }
                    }
                }
            }

            if (notes.size > graphNotes.size) {
                Text(
                    "Menampilkan ${graphNotes.size} knote paling terhubung dari ${notes.size} knote.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (edges.isEmpty()) {
                // Empty state 0 koneksi: contoh konkret pakai judul
                // knote asli user, bukan teks generik doang.
                val example = graphNotes.getOrNull(1)?.title ?: "Judul Knote Lain"
                val host = graphNotes.getOrNull(0)?.title
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Belum ada koneksi wikilink",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            if (host != null) {
                                "Buka knote \"$host\", lalu tulis ini di isinya " +
                                    "buat menghubungkannya:"
                            } else {
                                "Tulis ini di dalam sebuah knote buat " +
                                    "menghubungkannya ke knote lain:"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                "[[$example]]",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(
                                    horizontal = 12.dp, vertical = 8.dp
                                )
                            )
                        }
                        Text(
                            "Garis putus-putus di graph nunjukin koneksi " +
                                "yang bakal terbentuk.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    "Daftar koneksi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                edges.forEach { (from, to) ->
                    val fromNote = byId[from]
                    val toNote = byId[to]
                    if (fromNote != null && toNote != null) {
                        val hot = selectedId != null &&
                            (from == selectedId || to == selectedId)
                        Surface(
                            onClick = { onOpenNote(fromNote) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (hot) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "${fromNote.title}  ke  ${toNote.title}",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(
                                    horizontal = 14.dp, vertical = 11.dp
                                )
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
