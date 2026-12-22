package com.azerostudio.kadan.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.Note
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun tagsOf(body: String): List<String> =
    Regex("#([A-Za-z0-9_\\-/]+)").findAll(body).map { it.groupValues[1] }.distinct().toList()

private fun linksOf(body: String): List<String> =
    Regex("\\[\\[([^\\]]+)\\]\\]").findAll(body).map { it.groupValues[1] }.distinct().toList()

private fun stamp(ms: Long): String =
    SimpleDateFormat("d MMM yyyy HH:mm", Locale("id", "ID")).format(Date(ms))

/** Obsidian-style vault: markdown notes with #tags and [[wiki links]]. */
@Composable
fun NotesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(context) { KadanDatabase.get(context).noteDao() }
    val notes by dao.observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Note?>(null) }
    var creating by remember { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize()) {
        if (creating || editing != null) {
            val base = editing
            var title by remember(base?.id, creating) { mutableStateOf(base?.title ?: "") }
            var body by remember(base?.id, creating) { mutableStateOf(base?.body ?: "") }
            var pinned by remember(base?.id, creating) { mutableStateOf(base?.pinned ?: false) }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { creating = false; editing = null }) { Text("‹ Vault") }
                    TextButton(onClick = { pinned = !pinned }) {
                        Text(if (pinned) "★ Terpin" else "☆ Pin")
                    }
                }
                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text("Judul note") }, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.titleLarge
                )
                OutlinedTextField(
                    value = body, onValueChange = { body = it },
                    label = { Text("Markdown — #tag dan [[link]] didukung") },
                    modifier = Modifier.fillMaxWidth().height(360.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                )
                val tags = tagsOf(body)
                val links = linksOf(body)
                if (tags.isNotEmpty()) Text("Tag: " + tags.joinToString(" ") { "#$it" },
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                if (links.isNotEmpty()) Text("Link: " + links.joinToString(", ") { "[[$it]]" },
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = title.isNotBlank(),
                    onClick = {
                        scope.launch {
                            val now = System.currentTimeMillis()
                            if (base == null) {
                                dao.insert(Note(title = title.trim(), body = body, pinned = pinned,
                                    createdAt = now, updatedAt = now))
                            } else {
                                dao.update(base.copy(title = title.trim(), body = body,
                                    pinned = pinned, updatedAt = now))
                            }
                            creating = false; editing = null
                        }
                    }
                ) { Text("Simpan note") }
                if (base != null) {
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { scope.launch { dao.delete(base); editing = null } }
                    ) { Text("Hapus note") }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(20.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onBack) { Text("‹ Kembali") }
                    Button(onClick = { creating = true }) { Text("+ Note") }
                }
                Text("Vault", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${notes.size} note · gaya Obsidian: markdown, #tag, [[link]]",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    label = { Text("Cari judul, isi, atau #tag") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                val shown = notes.filter {
                    query.isBlank() || it.title.contains(query, true) ||
                        it.body.contains(query, true)
                }
                if (shown.isEmpty()) {
                    Text("Belum ada note. Ketuk + Note buat mulai vault lu.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(shown, key = { it.id }) { note ->
                        Card(
                            onClick = { editing = note },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text((if (note.pinned) "★ " else "") + note.title,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium)
                                if (note.body.isNotBlank()) {
                                    Text(note.body.lineSequence().first { it.isNotBlank() },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2)
                                }
                                val tags = tagsOf(note.body)
                                Text(
                                    (if (tags.isNotEmpty()) tags.joinToString(" ") { "#$it" } + " · " else "") +
                                        stamp(note.updatedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class TableInfo(val name: String, val rows: Int, val columns: List<String>)

/** Struktur data: tabel Room asli, jumlah record, kolom, ukuran file DB. */
@Composable
fun DataStructureScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val info by produceState<List<TableInfo>?>(null) {
        value = withContext(Dispatchers.IO) {
            val db = KadanDatabase.get(context).openHelper.readableDatabase
            val tables = mutableListOf<TableInfo>()
            db.query("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name != 'android_metadata' ORDER BY name").use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(0)
                    var rows = 0
                    db.query("SELECT COUNT(*) FROM \"$name\"").use { rc ->
                        if (rc.moveToFirst()) rows = rc.getInt(0)
                    }
                    val cols = mutableListOf<String>()
                    db.query("PRAGMA table_info(\"$name\")").use { pc ->
                        while (pc.moveToNext()) {
                            val pk = if (pc.getInt(5) > 0) " PK" else ""
                            cols += "${pc.getString(1)} ${pc.getString(2)}$pk"
                        }
                    }
                    tables += TableInfo(name, rows, cols)
                }
            }
            tables
        }
    }
    val dbFile = remember(context) { context.getDatabasePath("kadan.db") }
    val sizeKb = remember(dbFile) { if (dbFile.exists()) dbFile.length() / 1024 else 0L }

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onBack) { Text("‹ Kembali") }
            Text("Struktur data", style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold)
            Text("Database lokal kadan.db · $sizeKb KB · Room v2 · offline, tanpa cloud",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            val tables = info
            if (tables == null) {
                Text("Membaca skema…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                tables.forEach { table ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(table.name, fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace)
                                Text("${table.rows} record",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(Modifier.height(8.dp))
                            table.columns.forEach { col ->
                                Text(col, fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Text("File: ${dbFile.absolutePath}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
