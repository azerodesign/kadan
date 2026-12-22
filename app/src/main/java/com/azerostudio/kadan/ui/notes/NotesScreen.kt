package com.azerostudio.kadan.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * NotesScreen (v1.6.0, nama fitur Knote sejak v1.6.1) — Obsidian-style knote for Kadan.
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
        val startInPreview: Boolean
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

    fun createAndOpen(title: String) {
        onCreateNote(title, "") { id ->
            destination = NotesDestination.Editor(id, title, startInPreview = false)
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
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(
                painterResource(R.drawable.ic_kadan_arrow_back),
                contentDescription = "Kembali",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(26.dp)
            )
        }
        Column(Modifier.weight(1f).padding(start = 2.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        actions()
    }
}

@Composable
private fun NotesList(
    notes: List<Note>,
    onOpenNote: (Note) -> Unit,
    onNewNote: () -> Unit,
    onOpenGraph: () -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val visible = remember(notes, query) {
        val q = query.trim()
        if (q.isEmpty()) notes
        else notes.filter {
            it.title.contains(q, ignoreCase = true) || it.body.contains(q, ignoreCase = true)
        }
    }
    val totalLinks = remember(notes) { graphEdges(notes).size }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NotesHeader(
            title = "Knote",
            subtitle = "${notes.size} knote · $totalLinks koneksi wikilink",
            onBack = onBack
        ) {
            IconButton(onClick = onOpenGraph, modifier = Modifier.size(48.dp)) {
                Icon(
                    painterResource(R.drawable.ic_kadan_graph),
                    contentDescription = "Graph Knote",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Cari knote…") },
            leadingIcon = {
                Icon(
                    painterResource(R.drawable.ic_kadan_search),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            shape = RoundedCornerShape(16.dp)
        )

        Button(
            onClick = onNewNote,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(painterResource(R.drawable.ic_dashboard_add), null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Knote baru", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (notes.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.kadan_cat_launcher),
                        contentDescription = null,
                        modifier = Modifier.size(104.dp)
                    )
                    Text(
                        "Belum ada knote",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Tulis markdown, lalu hubungkan knote pakai [[Judul Knote]] " +
                            "seperti Obsidian. Ketuk wikilink buat pindah knote.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onNewNote,
                        modifier = Modifier.padding(top = 6.dp).heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(painterResource(R.drawable.ic_dashboard_add), null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buat knote pertama", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (visible.isEmpty()) {
            Text(
                "Tidak ada knote yang cocok dengan \"$query\".",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        visible.forEach { note ->
            val outgoing = outgoingLinksOf(notes, note).size +
                unresolvedLinksOf(notes, note).size
            val backlinks = backlinksOf(notes, note).size
            Card(
                onClick = { onOpenNote(note) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (note.pinned) {
                            Icon(
                                painterResource(R.drawable.ic_kadan_pin),
                                contentDescription = "Disematkan",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            note.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    val preview = notePreview(note.body)
                    if (preview.isNotEmpty()) {
                        Text(
                            preview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    Text(
                        buildString {
                            append(noteDateLabel(note.updatedAt))
                            if (outgoing > 0) append(" · $outgoing tautan keluar")
                            if (backlinks > 0) append(" · $backlinks backlink")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun NoteEditor(
    notes: List<Note>,
    noteId: Long?,
    initialTitle: String,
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
    var bodyValue by remember { mutableStateOf(TextFieldValue(existing?.body ?: "")) }
    var preview by remember { mutableStateOf(startInPreview && existing != null) }
    var savedOnce by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val savedTitle = existing?.title ?: initialTitle
    val savedBody = existing?.body ?: ""
    val dirty = title != savedTitle || bodyValue.text != savedBody
    val duplicateTitle = notes.any {
        it.id != editingId && noteTitleKey(it.title) == noteTitleKey(title)
    }
    val titleValid = title.isNotBlank() && !duplicateTitle

    fun save(onDone: () -> Unit = {}) {
        if (!titleValid) return
        val current = notes.firstOrNull { it.id == editingId }
        if (current != null) {
            onSaveNote(current, title, bodyValue.text)
            savedOnce = true
            onDone()
        } else {
            onCreateNote(title, bodyValue.text) { id ->
                editingId = id
                savedOnce = true
                onDone()
            }
        }
    }

    fun leave(navigate: () -> Unit) {
        // Autosave a dirty valid note; discard an untouched new note.
        if (dirty && titleValid) save(navigate) else navigate()
    }

    BackHandler { leave(onBackToList) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NotesHeader(
            title = if (preview) "Knote" else "Edit knote",
            subtitle = when {
                duplicateTitle -> "Judul sudah dipakai knote lain"
                dirty -> "Belum disimpan"
                savedOnce -> "Tersimpan"
                existing != null -> "Diubah ${noteDateLabel(existing.updatedAt)}"
                else -> "Knote baru"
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
                enabled = titleValid,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    if (preview) "Simpan" else "Simpan knote",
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

private enum class ToolbarAction { BOLD, ITALIC, HEADING, BULLET, CHECKBOX, WIKILINK, CODE, QUOTE }

@Composable
private fun MarkdownToolbar(onAction: (ToolbarAction) -> Unit) {
    val items = listOf(
        "B" to ToolbarAction.BOLD,
        "I" to ToolbarAction.ITALIC,
        "H2" to ToolbarAction.HEADING,
        "• List" to ToolbarAction.BULLET,
        "- [ ]" to ToolbarAction.CHECKBOX,
        "[[Link]]" to ToolbarAction.WIKILINK,
        "`kode`" to ToolbarAction.CODE,
        "> Quote" to ToolbarAction.QUOTE
    )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (label, action) ->
            Surface(
                onClick = { onAction(action) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.heightIn(min = 44.dp)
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
    // Most-connected first; cap the drawing so labels stay readable.
    val graphNotes = remember(notes, degree) {
        notes.sortedByDescending { degree[it.id] ?: 0 }.take(40)
    }
    val byId = remember(notes) { notes.associateBy { it.id } }
    val edgeColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.45f)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NotesHeader(
            title = "Graph Knote",
            subtitle = "${notes.size} knote · ${edges.size} koneksi wikilink",
            onBack = onBack
        )

        if (notes.isEmpty()) {
            Text(
                "Belum ada knote. Bikin knote dan hubungkan pakai [[Judul]] — " +
                    "graph-nya muncul di sini.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().height(360.dp).padding(10.dp)
                ) {
                    val centerX = maxWidth / 2
                    val centerY = maxHeight / 2
                    val radiusX = (maxWidth / 2 - 58.dp).coerceAtLeast(40.dp)
                    val radiusY = (maxHeight / 2 - 40.dp).coerceAtLeast(40.dp)
                    val positions = graphNotes.mapIndexed { index, note ->
                        val angle = if (graphNotes.size == 1) {
                            -PI / 2
                        } else {
                            2 * PI * index / graphNotes.size - PI / 2
                        }
                        val x = if (graphNotes.size == 1) centerX
                        else centerX + radiusX * cos(angle).toFloat()
                        val y = if (graphNotes.size == 1) centerY
                        else centerY + radiusY * sin(angle).toFloat()
                        note.id to (x to y)
                    }.toMap()

                    Canvas(Modifier.fillMaxSize()) {
                        edges.forEach { (from, to) ->
                            val a = positions[from] ?: return@forEach
                            val b = positions[to] ?: return@forEach
                            drawLine(
                                color = edgeColor,
                                start = Offset(a.first.toPx(), a.second.toPx()),
                                end = Offset(b.first.toPx(), b.second.toPx()),
                                strokeWidth = 2.5f
                            )
                        }
                    }

                    graphNotes.forEach { note ->
                        val (x, y) = positions[note.id] ?: return@forEach
                        val connections = degree[note.id] ?: 0
                        val dotSize = (30 + connections * 4).coerceAtMost(52).dp
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset(x = x - 55.dp, y = y - dotSize / 2)
                                .width(110.dp)
                                .clickable { onOpenNote(note) }
                        ) {
                            Box(
                                Modifier.size(dotSize)
                                    .clip(CircleShape)
                                    .background(
                                        if (connections > 0) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    note.title.trim().firstOrNull()?.uppercase() ?: "?",
                                    color = if (connections > 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                note.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 110.dp).padding(top = 3.dp)
                            )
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

            Text(
                "Daftar koneksi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            if (edges.isEmpty()) {
                Text(
                    "Belum ada koneksi. Tulis [[Judul Knote Lain]] di dalam knote " +
                        "buat menghubungkannya.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                edges.forEach { (from, to) ->
                    val fromNote = byId[from]
                    val toNote = byId[to]
                    if (fromNote != null && toNote != null) {
                        Surface(
                            onClick = { onOpenNote(fromNote) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "${fromNote.title}  →  ${toNote.title}",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
