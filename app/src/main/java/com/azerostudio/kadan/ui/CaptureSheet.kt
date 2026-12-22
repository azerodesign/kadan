package com.azerostudio.kadan.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Category
import com.azerostudio.kadan.data.CustomCategory
import com.azerostudio.kadan.data.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Capture sheet — the reminder-first flow.
 * Target: title + category + date completable in under ~10 seconds.
 * That is why the sheet opens with a category already selected (PR by
 * default, or the category passed by the PR nudge), the date defaults to
 * today, and time is optional — a user who only sets a date still gets a
 * morning reminder for that day (see ReminderScheduler).
 *
 * v1.7.0 (ROADMAP): quick chip jam di JADWAL ("1 jam lagi", "Nanti
 * malam", "Besok pagi") supaya tidak usah buka picker; chip prioritas
 * Rendah/Sedang/Tinggi; chip Ulangi Sekali/Harian/Mingguan (auto-roll
 * saat selesai); kategori custom + pilih ikon; hint "isi judul dulu"
 * saat Simpan masih abu-abu; catatan bisa link Knote pakai [[Judul]].
 *
 * Material 3 notes:
 *  - ModalBottomSheet (not a persistent sheet, not a dialog) for capture.
 *  - DatePickerDialog exists in M3 Compose. TimePickerDialog does NOT
 *    exist in the M3 Compose API — the TimePicker is wrapped in an
 *    AlertDialog here, which is the documented workaround.
 *  - Save = filled Button (high emphasis, final action).
 *    Cancel = TextButton (low emphasis). Delete (edit mode only) =
 *    TextButton in the error role, with confirmation handled by the
 *    caller's Snackbar Undo — deleting from the sheet is recoverable,
 *    so no extra confirmation dialog is stacked on top.
 *  - DatePicker selectedDateMillis is UTC milliseconds. Converting it
 *    with epochDay = millis / 86_400_000 is the standard way to get the
 *    calendar day the user actually picked, without a timezone shift.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureSheet(
    initialCategoryLabel: String,
    editingTask: Task?,
    customCategories: List<CustomCategory> = emptyList(),
    onAddCategory: (label: String, icon: String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        categoryLabel: String,
        notes: String,
        dueDateEpochDay: Long,
        dueTimeMinutes: Int?,
        priority: Int,
        recurrence: String
    ) -> Unit,
    onDelete: () -> Unit
) {
    val zone = KadanViewModel.ZONE
    var title by remember { mutableStateOf(editingTask?.title ?: "") }
    var notes by remember { mutableStateOf(editingTask?.notes ?: "") }
    var categoryLabel by remember { mutableStateOf(initialCategoryLabel) }
    var dueDateEpochDay by remember {
        mutableStateOf(editingTask?.dueDate ?: LocalDate.now(zone).toEpochDay())
    }
    var dueTimeMinutes by remember { mutableIntStateOf(editingTask?.dueTimeMinutes ?: -1) }
    var priority by remember { mutableIntStateOf(editingTask?.priority ?: Task.PRIORITY_SEDANG) }
    var recurrence by remember {
        mutableStateOf(
            editingTask?.recurrence
                ?: if (initialCategoryLabel == Category.RUTINITAS.label) {
                    Task.RECURRENCE_HARIAN
                } else {
                    Task.RECURRENCE_NONE
                }
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showAddCategory by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_kadan_checklist), null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(if (editingTask != null) "Ubah tugas" else "Tambah tugas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("Atur rencana kecilmu hari ini", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Apa yang harus dilakukan?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            )

            Text("KATEGORI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (category in Category.entries) {
                    FilterChip(
                        modifier = Modifier.heightIn(min = 36.dp),
                        selected = categoryLabel == category.label,
                        onClick = {
                            categoryLabel = category.label
                            if (category == Category.RUTINITAS &&
                                recurrence == Task.RECURRENCE_NONE
                            ) {
                                recurrence = Task.RECURRENCE_HARIAN
                            }
                        },
                        label = { Text(category.label) }
                    )
                }
                for (custom in customCategories) {
                    FilterChip(
                        modifier = Modifier.heightIn(min = 36.dp),
                        selected = categoryLabel == custom.label,
                        onClick = { categoryLabel = custom.label },
                        label = { Text(custom.label) },
                        leadingIcon = {
                            Icon(
                                painterResource(categoryIconRes(custom.icon)),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
                AssistChip(
                    modifier = Modifier.heightIn(min = 36.dp),
                    onClick = { showAddCategory = true },
                    label = { Text("Kategori") },
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_dashboard_add),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }

            Text("PRIORITAS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriorityChip("Rendah", Task.PRIORITY_RENDAH, priority) { priority = it }
                PriorityChip("Sedang", Task.PRIORITY_SEDANG, priority) { priority = it }
                PriorityChip("Tinggi", Task.PRIORITY_TINGGI, priority) { priority = it }
            }

            Text("JADWAL", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            // Quick chip jam: set tanggal+jam sekali ketuk, tanpa picker.
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    modifier = Modifier.heightIn(min = 36.dp),
                    onClick = {
                        val target = LocalDateTime.now(zone).plusHours(1)
                        dueDateEpochDay = target.toLocalDate().toEpochDay()
                        dueTimeMinutes = target.hour * 60 + target.minute
                    },
                    label = { Text("1 jam lagi") }
                )
                AssistChip(
                    modifier = Modifier.heightIn(min = 36.dp),
                    onClick = {
                        val now = LocalDateTime.now(zone)
                        // Nanti malam = 19.00; kalau sudah lewat, besok malam.
                        val target = if (now.hour < 19) now.toLocalDate() else now.toLocalDate().plusDays(1)
                        dueDateEpochDay = target.toEpochDay()
                        dueTimeMinutes = 19 * 60
                    },
                    label = { Text("Nanti malam") }
                )
                AssistChip(
                    modifier = Modifier.heightIn(min = 36.dp),
                    onClick = {
                        dueDateEpochDay = LocalDate.now(zone).plusDays(1).toEpochDay()
                        dueTimeMinutes = 7 * 60
                    },
                    label = { Text("Besok pagi") }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_dashboard_calendar_today), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text("Tanggal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(LocalDate.ofEpochDay(dueDateEpochDay).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID"))), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Card(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_dashboard_timer), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text("Pengingat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (dueTimeMinutes >= 0) "%02d:%02d".format(dueTimeMinutes / 60, dueTimeMinutes % 60) else "Tambah jam", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (dueTimeMinutes >= 0) TextButton(onClick = { dueTimeMinutes = -1 }) { Text("Hapus jam pengingat") }

            Text("ULANGI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    modifier = Modifier.heightIn(min = 36.dp),
                    selected = recurrence == Task.RECURRENCE_NONE,
                    onClick = { recurrence = Task.RECURRENCE_NONE },
                    label = { Text("Sekali") }
                )
                FilterChip(
                    modifier = Modifier.heightIn(min = 36.dp),
                    selected = recurrence == Task.RECURRENCE_HARIAN,
                    onClick = { recurrence = Task.RECURRENCE_HARIAN },
                    label = { Text("Harian") }
                )
                FilterChip(
                    modifier = Modifier.heightIn(min = 36.dp),
                    selected = recurrence == Task.RECURRENCE_MINGGUAN,
                    onClick = { recurrence = Task.RECURRENCE_MINGGUAN },
                    label = { Text("Mingguan") }
                )
            }
            if (recurrence.isNotEmpty()) {
                Text(
                    "Selesai dicentang, kemunculan berikutnya dibuat otomatis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan (opsional)") },
                supportingText = { Text("Link ke Knote pakai [[Judul Knote]]") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(18.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingTask != null) {
                    TextButton(
                        onClick = onDelete
                    ) {
                        Text(
                            "Hapus",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text("Batal")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (title.isBlank()) {
                        Text(
                            "isi judul dulu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            onSave(
                                title.trim(),
                                categoryLabel,
                                notes.trim(),
                                dueDateEpochDay,
                                if (dueTimeMinutes >= 0) dueTimeMinutes else null,
                                priority,
                                recurrence
                            )
                        }
                    ) {
                        Text("Simpan")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showAddCategory) {
        AddCategoryDialog(
            onDismiss = { showAddCategory = false },
            onConfirm = { label, icon ->
                onAddCategory(label, icon)
                categoryLabel = label
                showAddCategory = false
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDateEpochDay * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dueDateEpochDay = millis / 86_400_000L
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState, showModeToggle = false)
        }
    }

    if (showTimePicker) {
        val initialHour = if (dueTimeMinutes >= 0) dueTimeMinutes / 60 else 15
        val initialMinute = if (dueTimeMinutes >= 0) dueTimeMinutes % 60 else 15
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih jam") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        dueTimeMinutes = timePickerState.hour * 60 + timePickerState.minute
                        showTimePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }
}

/*
 * Chip prioritas dengan warna beda per level (role tema saja, tidak ada
 * literal warna di luar ui/theme/Color.kt): Tinggi = errorContainer,
 * Sedang = primaryContainer, Rendah = surfaceContainerHighest.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriorityChip(label: String, value: Int, selected: Int, onSelect: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (value) {
        Task.PRIORITY_TINGGI -> scheme.errorContainer to scheme.onErrorContainer
        Task.PRIORITY_RENDAH -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
        else -> scheme.primaryContainer to scheme.onPrimaryContainer
    }
    FilterChip(
        modifier = Modifier.heightIn(min = 36.dp),
        selected = selected == value,
        onClick = { onSelect(value) },
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = container,
            selectedLabelColor = content
        )
    )
}

/* Dialog kategori custom: nama + pilih ikon dari drawable yang sudah ada. */
@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onConfirm: (label: String, icon: String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf(CategoryIconOptions.first().key) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kategori baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nama kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                Text(
                    "Pilih ikon",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                // Grid sederhana 5 kolom dari daftar ikon yang ada.
                CategoryIconOptions.chunked(5).forEach { rowOptions ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowOptions.forEach { option ->
                            val isSelected = icon == option.key
                            Card(
                                onClick = { icon = option.key },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                )
                            ) {
                                Box(
                                    Modifier.size(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painterResource(option.res),
                                        contentDescription = option.label,
                                        modifier = Modifier.size(23.dp),
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (label.isBlank()) {
                    Text(
                        "isi nama dulu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    enabled = label.isNotBlank(),
                    onClick = { onConfirm(label.trim(), icon) }
                ) { Text("Tambah") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
