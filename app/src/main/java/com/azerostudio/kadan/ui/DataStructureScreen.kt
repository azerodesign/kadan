package com.azerostudio.kadan.ui

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.DatabaseInspector
import com.azerostudio.kadan.data.DatabaseSnapshot
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.TableInfo

/*
 * Struktur data (v1.6.0) — isi database Kadan, transparan apa adanya.
 *
 * Semua yang ditampilkan dibaca langsung dari file database Room saat
 * layar dibuka / Perbarui ditekan (DatabaseInspector: sqlite_master,
 * PRAGMA table_info, COUNT(*), SELECT sampel, ukuran file asli).
 * Tidak ada angka dummy: kalau bacaan gagal, layar bilang gagal.
 * Layar ini read-only — tidak ada tombol ubah/hapus data di sini.
 */
@Composable
internal fun DataStructureScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<DatabaseSnapshot?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var expandedTable by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshTick) {
        loading = true
        error = null
        try {
            val db = KadanDatabase.get(context)
            snapshot = DatabaseInspector.inspect(context, db)
        } catch (e: Exception) {
            error = e.message ?: e.javaClass.simpleName
        } finally {
            loading = false
        }
    }

    BackHandler { onBack() }

    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_kadan_arrow_back),
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 2.dp)) {
                        Text(
                            "Struktur data",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Isi database lokal Kadan, apa adanya",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { refreshTick++ }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_kadan_database),
                            contentDescription = "Perbarui",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                when {
                    loading && snapshot == null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 24.dp)
                        ) {
                            CircularProgressIndicator(Modifier.size(28.dp))
                            Spacer(Modifier.width(14.dp))
                            Text("Membaca database…", fontWeight = FontWeight.Bold)
                        }
                    }

                    error != null && snapshot == null -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Gagal membaca database", fontWeight = FontWeight.ExtraBold)
                                Text(error ?: "Kesalahan tidak diketahui")
                                Button(onClick = { refreshTick++ }) { Text("Coba lagi") }
                            }
                        }
                    }

                    snapshot != null -> {
                        val snap = snapshot!!
                        DatabaseSummaryCard(snap)
                        DatabaseDiagram(snap)
                        if (loading) {
                            Text(
                                "Memperbarui…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "Tabel (${snap.tables.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        snap.tables.forEach { table ->
                            TableCard(
                                table = table,
                                expanded = expandedTable == table.name,
                                onToggle = {
                                    expandedTable =
                                        if (expandedTable == table.name) null else table.name
                                }
                            )
                        }
                        if (snap.indexes.isNotEmpty()) {
                            Text(
                                "Index (${snap.indexes.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            snap.indexes.forEach { index ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                ) {
                                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                        Text(index.name, fontWeight = FontWeight.ExtraBold)
                                        Text(
                                            "di tabel ${index.tableName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        index.createSql?.let { sql ->
                                            MonoText(sql, Modifier.padding(top = 6.dp))
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            "Dibaca langsung dari sqlite_master + PRAGMA table_info. " +
                                "Layar ini hanya membaca — tidak mengubah data apa pun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DatabaseSummaryCard(snap: DatabaseSnapshot) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(54.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_kadan_database),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text(
                        snap.databaseName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Room database · versi skema ${snap.userVersion}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryChip("${snap.tables.size} tabel")
                SummaryChip("${snap.totalRows} record")
                SummaryChip(Formatter.formatFileSize(context, snap.totalFileBytes))
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SummaryRow(
                    "File database",
                    "${Formatter.formatFileSize(context, snap.fileSizeBytes)} " +
                        "(${snap.fileSizeBytes} byte)"
                )
                SummaryRow(
                    "File WAL",
                    "${Formatter.formatFileSize(context, snap.walSizeBytes)} " +
                        "(${snap.walSizeBytes} byte)"
                )
                SummaryRow(
                    "File SHM",
                    "${Formatter.formatFileSize(context, snap.shmSizeBytes)} " +
                        "(${snap.shmSizeBytes} byte)"
                )
                SummaryRow(
                    "Halaman SQLite",
                    "${snap.pageCount} × ${Formatter.formatFileSize(context, snap.pageSizeBytes)}"
                )
            }
        }
    }
}

@Composable
private fun SummaryChip(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            modifier = Modifier.weight(1f)
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TableCard(table: TableInfo, expanded: Boolean, onToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .clickable { onToggle() }
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_kadan_layers),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        table.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        "${table.rowCount} record · ${table.columns.size} kolom",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        "${table.rowCount}",
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Icon(
                    painterResource(R.drawable.ic_dashboard_keyboard_arrow_down),
                    contentDescription = if (expanded) "Tutup" else "Buka",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp).padding(start = 6.dp)
                        .rotate(if (expanded) 180f else 0f)
                )
            }

            if (expanded) {
                Column(
                    Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        "Kolom",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    table.columns.forEach { column ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    column.name,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    buildString {
                                        append(column.type)
                                        if (column.primaryKeyPosition > 0) append(" · PRIMARY KEY")
                                        if (column.notNull) append(" · NOT NULL")
                                        column.defaultValue?.let { append(" · default $it") }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    table.createSql?.let { sql ->
                        Text(
                            "Skema (CREATE TABLE)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        MonoText(sql)
                    }

                    Text(
                        "Record (${table.sampleRows.size} dari ${table.rowCount} ditampilkan)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (table.sampleRows.isEmpty()) {
                        Text(
                            "Tabel ini kosong.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        table.sampleRows.forEachIndexed { index, row ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Text(
                                        "#${index + 1}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    row.forEach { (column, value) ->
                                        Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                                            Text(
                                                column,
                                                fontFamily = FontFamily.Monospace,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.width(110.dp)
                                            )
                                            Text(
                                                value,
                                                fontFamily = FontFamily.Monospace,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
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
}

@Composable
private fun MonoText(text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp)
        )
    }
}

@Composable
private fun DatabaseDiagram(snap: DatabaseSnapshot) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Diagram struktur", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text("Satu file database lokal, isinya tabel-tabel ini:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary).padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(snap.databaseName, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.ExtraBold)
            }
            snap.tables.forEach { table ->
                Text("│", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("├─▶ ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Text(table.name, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "${table.rowCount} record · ${table.columns.size} kolom: " +
                                    table.columns.joinToString(", ") { it.name },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
