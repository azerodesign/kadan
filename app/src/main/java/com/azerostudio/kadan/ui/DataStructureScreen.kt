package com.azerostudio.kadan.ui

import com.azerostudio.kadan.ui.theme.LocalAppearance

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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
import com.azerostudio.kadan.ui.theme.KadanIcons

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
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        DataIconChip(KadanIcons.ArrowLeft.solid, "Kembali")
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
                        DataIconChip(KadanIcons.Database.solid, "Perbarui")
                    }
                }

                when {
                    loading && snapshot == null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 24.dp)
                        ) {
                            Image(
                                colorFilter = LocalAppearance.current.artFilter,
                                painter = painterResource(R.drawable.kadan_pose_laptop),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(52.dp)

                            )
                            Spacer(Modifier.width(14.dp))
                            CircularProgressIndicator(Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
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
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Gagal membaca database", fontWeight = FontWeight.ExtraBold)
                                Text(error ?: "Kesalahan tidak diketahui")
                                Button(onClick = { refreshTick++ }) { Text("Coba lagi") }
                            }
                        }
                    }

                    snapshot != null -> {
                        val snap = snapshot!!
                        DatabaseSummaryCard(snap)
                        DataDiagramCard(snap)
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


/** Ikon fitur di chip primaryContainer + onPrimaryContainer (palet tema). */
@Composable
private fun DataIconChip(icon: Int, description: String?) {
    Box(
        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * Diagram struktur data (v1.6.1) — versi visual dari daftar tabel di
 * bawahnya, dibangun dari snapshot nyata (nama tabel, kolom, tipe, PK,
 * jumlah record dibaca dari database), bukan gambar karangan:
 *  - kadan.db (Room) bercabang ke tabel entitas tasks + notes.
 *  - tasks.category = teks label kategori (enum Category), BUKAN tabel
 *    dan BUKAN foreign key.
 *  - notes berhubungan ke notes sendiri lewat wikilink [[Judul]] di
 *    body yang menunjuk title (tanpa FK).
 *  - tasks dan notes tidak punya foreign key satu sama lain.
 * Tabel sistem SQLite (sqlite_sequence, android_metadata) disebut apa
 * adanya di bawah diagram.
 */
@Composable
private fun DataDiagramCard(snap: DatabaseSnapshot) {
    val tasks = snap.tables.firstOrNull { it.name == "tasks" }
    val notesTable = snap.tables.firstOrNull { it.name == "notes" }
    val systemTables = snap.tables.filter {
        it.name != "tasks" && it.name != "notes" && it.name != "custom_categories"
    }
    val lineColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                "Diagram struktur",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Entitas dan relasinya, dari skema nyata di bawah",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
            )

            // Node database di tengah atas.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(KadanIcons.Database.solid),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(
                                snap.databaseName,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                "Room · skema v${snap.userVersion} · ${snap.totalRows} record",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Garis cabang: dari node db turun, menyebar ke dua entitas.
            Canvas(Modifier.fillMaxWidth().height(34.dp)) {
                val cx = size.width / 2f
                val leftX = size.width * 0.25f
                val rightX = size.width * 0.75f
                val midY = size.height * 0.55f
                val stroke = 2.5f
                drawLine(lineColor, Offset(cx, 0f), Offset(cx, midY), stroke, StrokeCap.Round)
                drawLine(lineColor, Offset(leftX, midY), Offset(rightX, midY), stroke, StrokeCap.Round)
                drawLine(lineColor, Offset(leftX, midY), Offset(leftX, size.height), stroke, StrokeCap.Round)
                drawLine(lineColor, Offset(rightX, midY), Offset(rightX, size.height), stroke, StrokeCap.Round)
                listOf(leftX, rightX).forEach { x ->
                    drawCircle(lineColor, radius = 4.5f, center = Offset(x, size.height - 2f))
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tasks != null) {
                    EntityBox(
                        table = tasks,
                        label = "Tugas / pengingat",
                        icon = KadanIcons.Tasks.solid,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (notesTable != null) {
                    EntityBox(
                        table = notesTable,
                        label = "Knote markdown",
                        icon = KadanIcons.Note.solid,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Relasi: digambar + dilabeli, jujur soal tidak adanya FK.
            Spacer(Modifier.height(14.dp))
            RelationRow(
                dashed = false,
                text = "notes.body  [[Judul]]  ke  notes.title",
                detail = "Wikilink Knote: knote menaut ke knote lain lewat judul " +
                    "(tanpa foreign key, dicocokkan tanpa peduli huruf besar/kecil)"
            )
            RelationRow(
                dashed = false,
                text = "tasks.category  =  teks label",
                detail = "Kategori (PR, Pekerjaan Sekolah, Pekerjaan Bisnis, Plan, " +
                    "Rutinitas, plus kategori custom dari tabel custom_categories) " +
                    "disimpan sebagai teks label di kolom ini"
            )
            RelationRow(
                dashed = true,
                text = "tasks  - - -  notes",
                detail = "Tidak ada foreign key antara tugas dan knote; " +
                    "keduanya berdiri sendiri di database yang sama"
            )
            if (systemTables.isNotEmpty()) {
                Text(
                    "Tabel sistem: " + systemTables.joinToString(", ") {
                        "${it.name} (${it.rowCount} record)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun EntityBox(table: TableInfo, label: String, icon: Int, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(
            1.5.dp,
            MaterialTheme.colorScheme.primaryContainer,
            RoundedCornerShape(16.dp)
        )
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(icon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(Modifier.padding(start = 9.dp)) {
                    Text(
                        table.name,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "$label · ${table.rowCount} record",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 9.dp)
            )
            table.columns.forEach { column ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        column.name,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (column.primaryKeyPosition > 0) {
                            FontWeight.ExtraBold
                        } else {
                            FontWeight.Bold
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (column.primaryKeyPosition > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Text(
                                "PK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        column.type,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RelationRow(dashed: Boolean, text: String, detail: String) {
    val lineColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Canvas(Modifier.width(34.dp).height(18.dp).padding(top = 2.dp)) {
            drawLine(
                color = lineColor,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round,
                pathEffect = if (dashed) {
                    PathEffect.dashPathEffect(floatArrayOf(7f, 6f))
                } else {
                    null
                }
            )
            drawCircle(lineColor, radius = 4f, center = Offset(2f, size.height / 2f))
            drawCircle(lineColor, radius = 4f, center = Offset(size.width - 2f, size.height / 2f))
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                text,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(KadanIcons.Database.solid),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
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
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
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
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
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
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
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
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                DataIconChip(KadanIcons.Layers.solid, null)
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
                    painterResource(KadanIcons.ChevronDown.solid),
                    contentDescription = if (expanded) "Tutup" else "Buka",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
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
