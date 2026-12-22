package com.azerostudio.kadan.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Category
import com.azerostudio.kadan.data.CustomCategory
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.notifications.NotificationHelper
import com.azerostudio.kadan.notifications.ReminderScheduler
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
 * Rendah/Sedang/Tinggi; chip Ulangi (auto-roll saat selesai);
 * kategori custom + pilih ikon; hint "isi judul dulu" saat Simpan
 * masih abu-abu; catatan bisa link Knote pakai [[Judul]].
 *
 * v1.9.12: kategori bawaan diperbanyak (Client, Pribadi, Kesehatan,
 * Ibadah, Belanja, Lainnya) masing-masing ikon vektor + aksen; Ulangi
 * jadi Sekali/Harian/Hari kerja/Tiap 2 hari/Tiap 3 hari/Mingguan/
 * Bulanan (semua nyata di rollNextOccurrence); section PENGINGAT
 * dengan jam yang jelas (pilih/ganti/hapus) + mode Notifikasi saja /
 * Mode teks / Alarm suara (opt-in, default notifikasi; mode teks =
 * layar teks penuh senyap, v2.0.3). Status izin alarm tepat & layar
 * penuh ditampilkan jujur di sheet saat mode teks/alarm dipilih.
 * Edit tugas menampilkan mode tersimpan (reminderMode dari tugas).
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
        recurrence: String,
        reminderMode: Int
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
    var reminderMode by remember {
        mutableIntStateOf(editingTask?.reminderMode ?: Task.REMINDER_NOTIFIKASI)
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
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_kadan_checklist), null, Modifier.size(27.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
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
                    val selected = categoryLabel == category.label
                    FilterChip(
                        modifier = Modifier.heightIn(min = 38.dp),
                        selected = selected,
                        onClick = {
                            categoryLabel = category.label
                            if (category == Category.RUTINITAS &&
                                recurrence == Task.RECURRENCE_NONE
                            ) {
                                recurrence = Task.RECURRENCE_HARIAN
                            }
                        },
                        label = { Text(category.label) },
                        leadingIcon = {
                            Icon(
                                painterResource(builtinCategoryIconRes(category.label)),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    builtinCategoryAccent(category.label)
                                }
                            )
                        }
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
                        Icon(painterResource(if (reminderMode == Task.REMINDER_ALARM) R.drawable.ic_kadan_alarm else R.drawable.ic_dashboard_timer), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text("Jam pengingat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (dueTimeMinutes >= 0) "%02d.%02d WIB".format(dueTimeMinutes / 60, dueTimeMinutes % 60) else "Tambah jam", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Text(
                if (dueTimeMinutes >= 0) {
                    "Pengingat bunyi jam %02d.%02d WIB di tanggal terpilih. Ketuk kartu jam untuk ganti.".format(dueTimeMinutes / 60, dueTimeMinutes % 60)
                } else {
                    "Belum ada jam: pengingat muncul jam 08.00 WIB di tanggal terpilih. Ketuk kartu jam untuk set jam sendiri."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (dueTimeMinutes >= 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        modifier = Modifier.heightIn(min = 36.dp),
                        onClick = { showTimePicker = true },
                        label = { Text("Ganti jam") },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_dashboard_timer), null, Modifier.size(18.dp)) }
                    )
                    AssistChip(
                        modifier = Modifier.heightIn(min = 36.dp),
                        onClick = { dueTimeMinutes = -1 },
                        label = { Text("Hapus jam") },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_kadan_close), null, Modifier.size(18.dp)) }
                    )
                }
            }

            Text("MODE PENGINGAT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    modifier = Modifier.heightIn(min = 38.dp),
                    selected = reminderMode == Task.REMINDER_NOTIFIKASI,
                    onClick = { reminderMode = Task.REMINDER_NOTIFIKASI },
                    label = { Text("Notifikasi saja") },
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_kadan_notifications),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                FilterChip(
                    modifier = Modifier.heightIn(min = 38.dp),
                    selected = reminderMode == Task.REMINDER_TEKS,
                    onClick = {
                        reminderMode = Task.REMINDER_TEKS
                        // Mode teks butuh jam yang jelas juga: langsung
                        // buka picker kalau jam belum diset.
                        if (dueTimeMinutes < 0) showTimePicker = true
                    },
                    label = { Text("Mode teks") },
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_kadan_text),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                FilterChip(
                    modifier = Modifier.heightIn(min = 38.dp),
                    selected = reminderMode == Task.REMINDER_ALARM,
                    onClick = {
                        reminderMode = Task.REMINDER_ALARM
                        // Alarm butuh jam yang jelas: langsung buka picker
                        // kalau jam belum diset.
                        if (dueTimeMinutes < 0) showTimePicker = true
                    },
                    label = { Text("Alarm suara") },
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_kadan_alarm),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
            if (reminderMode != Task.REMINDER_NOTIFIKASI) {
                val context = LocalContext.current
                Text(
                    if (reminderMode == Task.REMINDER_TEKS) {
                        "Saat jamnya tiba, pengingat tampil sebagai teks layar penuh (judul besar + catatan) tanpa suara alarm, dengan tombol Selesai dan Tunda (5/10 menit)."
                    } else {
                        "Saat jamnya tiba, layar alarm tampil dan bunyi alarm berulang sampai kamu tekan Selesai atau Tunda (5/10 menit)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!ReminderScheduler.canScheduleExactAlarms(context)) {
                    Text(
                        "Izin alarm tepat waktu belum aktif — pengingat bisa telat. Aktifkan dulu ya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    AssistChip(
                        modifier = Modifier.heightIn(min = 36.dp),
                        onClick = { ReminderScheduler.openExactAlarmSettings(context) },
                        label = { Text("Buka pengaturan alarm") },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_kadan_alarm), null, Modifier.size(18.dp)) }
                    )
                }
                if (!NotificationHelper.canUseFullScreenIntent(context)) {
                    Text(
                        if (reminderMode == Task.REMINDER_TEKS) {
                            "Izin tampil layar penuh belum aktif — pengingat teks muncul sebagai notifikasi, ketuk notifikasinya untuk membuka layar teks."
                        } else {
                            "Izin tampil layar penuh belum aktif — alarm tetap bunyi lewat notifikasi, tapi layar alarm tidak otomatis muncul."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    AssistChip(
                        modifier = Modifier.heightIn(min = 36.dp),
                        onClick = {
                            if (Build.VERSION.SDK_INT >= 34) {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                        Uri.parse("package:" + context.packageName)
                                    )
                                )
                            }
                        },
                        label = { Text("Izinkan layar penuh") },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_kadan_visibility), null, Modifier.size(18.dp)) }
                    )
                }
            }

            Text("ULANGI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for ((value, label) in Task.RECURRENCE_OPTIONS) {
                    FilterChip(
                        modifier = Modifier.heightIn(min = 38.dp),
                        selected = recurrence == value,
                        onClick = { recurrence = value },
                        label = { Text(label) },
                        leadingIcon = if (value.isNotEmpty()) {
                            {
                                Icon(
                                    painterResource(R.drawable.ic_cat_repeat),
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
            if (recurrence.isNotEmpty()) {
                Text(
                    when (recurrence) {
                        Task.RECURRENCE_HARI_KERJA ->
                            "Selesai dicentang, kemunculan berikutnya hari kerja (Sen-Jum) berikutnya."
                        Task.RECURRENCE_BULANAN ->
                            "Selesai dicentang, kemunculan berikutnya 1 bulan kalender kemudian."
                        else ->
                            "Selesai dicentang, kemunculan berikutnya dibuat otomatis."
                    },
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
                                recurrence,
                                reminderMode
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
            title = { Text("Pilih jam pengingat") },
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
        modifier = Modifier.heightIn(min = 38.dp),
        selected = selected == value,
        onClick = { onSelect(value) },
        label = { Text(label) },
        leadingIcon = {
            Icon(
                painterResource(R.drawable.ic_kadan_flag),
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = if (selected == value) content else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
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
