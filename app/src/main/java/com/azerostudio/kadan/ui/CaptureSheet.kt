package com.azerostudio.kadan.ui

import com.azerostudio.kadan.ui.theme.LocalAppearance

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.azerostudio.kadan.ui.theme.KadanIcons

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
 * v2.0.14: contoh mode teks jadi chip kecil geser samping (bukan
 * 4 baris penuh); di mode Teks form kategori/prioritas/jadwal/
 * ulangi dilipat default karena sudah dibaca otomatis dari teks,
 * dibuka lewat "Ubah detail" untuk koreksi manual.
 *
 * v2.0.4: mode teks Tambah tugas. Switch Biasa|Teks di atas form;
 * mode Teks = satu baris bahasa natural ("PR matematika besok jam
 * 7 malam prioritas tinggi") yang dibaca TaskTextParser jadi
 * judul/tanggal/jam/prioritas/kategori/ulangi, ditampilkan sebagai
 * chip pratinjau, dan mengisi form detail di bawahnya — jadi hasil
 * bacaan tetap bisa diubah manual sebelum Simpan. Mode terakhir
 * diingat (SharedPreferences kadan_capture_ui).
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
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CaptureSheet(
    initialCategoryLabel: String,
    initialDay: Long? = null,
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
        reminderMode: Int,
        reminderOffsetMinutes: Int
    ) -> Unit,
    onDelete: () -> Unit
) {
    val zone = KadanViewModel.ZONE
    var title by remember { mutableStateOf(editingTask?.title ?: "") }
    var notes by remember { mutableStateOf(editingTask?.notes ?: "") }
    var categoryLabel by remember { mutableStateOf(initialCategoryLabel) }
    var dueDateEpochDay by remember {
        mutableStateOf(editingTask?.dueDate ?: initialDay ?: LocalDate.now(zone).toEpochDay())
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
    // v2.1.0: ingatkan X menit sebelum jam tugas (0 = tepat waktu).
    var reminderOffsetMinutes by remember {
        mutableIntStateOf(editingTask?.reminderOffsetMinutes ?: 0)
    }
    // Mode teks (v2.0.4): hanya untuk tugas baru; edit tugas tetap
    // form Biasa supaya field tersimpan tidak ditafsir ulang.
    val captureContext = LocalContext.current
    val capturePrefs = remember(captureContext) {
        captureContext.getSharedPreferences("kadan_capture_ui", android.content.Context.MODE_PRIVATE)
    }
    var textMode by remember {
        mutableStateOf(editingTask == null && capturePrefs.getBoolean("text_mode", false))
    }
    var textInput by remember { mutableStateOf("") }
    val parsedText = remember(textInput, customCategories) {
        TaskTextParser.parse(
            textInput,
            LocalDate.now(zone),
            customCategoryLabels = customCategories.map { it.label },
            now = LocalDateTime.now(zone)
        )
    }
    // Hasil bacaan mengisi form detail di bawah. Jalan hanya saat
    // teks berubah, jadi koreksi manual lewat chip/picker sesudah
    // selesai mengetik tidak ditimpa.
    LaunchedEffect(parsedText) {
        if (textMode && textInput.isNotBlank()) {
            title = parsedText.title
            parsedText.dueDateEpochDay?.let { dueDateEpochDay = it }
            parsedText.dueTimeMinutes?.let { dueTimeMinutes = it }
            parsedText.priority?.let { priority = it }
            parsedText.categoryLabel?.let { categoryLabel = it }
            parsedText.recurrence?.let { recurrence = it }
            parsedText.reminderOffsetMinutes?.let {
                reminderOffsetMinutes = it
            }
            parsedText.reminderMode?.let { reminderMode = it }
        }
    }
    fun setTextMode(enabled: Boolean) {
        if (enabled && textInput.isBlank() && title.isNotBlank()) {
            textInput = title
        }
        // Fallback mode Biasa (v2.1.0): teks asli tidak hilang.
        // Kalau parser tidak menemukan judul, teks mentahnya yang
        // jadi judul di form biasa, bukan kolom kosong.
        if (!enabled && title.isBlank() && textInput.isNotBlank()) {
            title = textInput.trim()
        }
        textMode = enabled
        capturePrefs.edit().putBoolean("text_mode", enabled).apply()
    }
    // v2.0.14: di mode Teks, kategori/prioritas/jadwal/ulangi sudah
    // dibaca otomatis dari teks, jadi form detailnya dilipat default
    // (tidak dobel). Ketuk "Ubah detail" untuk koreksi manual.
    // v3.2.0 Minimal Editor: tugas baru dibuka ringkas (judul +
    // ringkasan jadwal), detail dilipat; edit tugas tetap terbuka
    // penuh supaya nilai tersimpan langsung terlihat.
    var showDetail by remember { mutableStateOf(editingTask != null) }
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
                Image(
                    colorFilter = LocalAppearance.current.artFilter,
                    painter = painterResource(R.drawable.kadan_pose_writing),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(46.dp)
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text(if (editingTask != null) "Ubah tugas" else "Tambah tugas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("Tulis judulnya, sisanya opsional", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (editingTask == null) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !textMode,
                        onClick = { setTextMode(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(
                                painterResource(KadanIcons.Tasks.solid),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                        },
                        label = { Text("Biasa") }
                    )
                    SegmentedButton(
                        selected = textMode,
                        onClick = { setTextMode(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                painterResource(KadanIcons.Text.solid),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                        },
                        label = { Text("Tulis satu kalimat") }
                    )
                }
            }

            if (textMode && editingTask == null) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text("Tulis satu kalimat") },
                    placeholder = { Text("Ingetin bawa buku besok jam 7") },
                    supportingText = {
                        Text("Tulis kayak ngobrol: besok jam 2 siang lewat 15 menit, ingatkan 1 jam sebelumnya — semua dibaca otomatis")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                )
                if (textInput.isBlank()) {
                    // v2.0.14: contoh jadi satu baris chip kecil yang
                    // bisa digeser samping, bukan 4 baris penuh yang
                    // makan sepertiga layar.
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Contoh:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        for (example in TEXT_MODE_EXAMPLES) {
                            Surface(
                                onClick = { textInput = example },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painterResource(KadanIcons.Text.solid),
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        example,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        modifier = Modifier.padding(start = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Pratinjau hasil bacaan = nilai efektif yang
                    // akan disimpan; detail di bawah bisa diubah.
                    Text(
                        "HASIL BACAAN",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        ParsedChip(
                            KadanIcons.Tasks.solid,
                            title.ifBlank { "Judul belum kebaca" }
                        )
                        ParsedChip(
                            KadanIcons.Calendar.solid,
                            LocalDate.ofEpochDay(dueDateEpochDay).format(
                                DateTimeFormatter.ofPattern("EEE, d MMM", Locale("id", "ID"))
                            )
                        )
                        ParsedChip(
                            KadanIcons.Timer.solid,
                            if (dueTimeMinutes >= 0) {
                                "%02d.%02d WIB".format(dueTimeMinutes / 60, dueTimeMinutes % 60)
                            } else {
                                "Tanpa jam · 08.00"
                            }
                        )
                        ParsedChip(
                            builtinCategoryIconRes(categoryLabel),
                            categoryLabel
                        )
                        ParsedChip(
                            KadanIcons.Flag.solid,
                            "Prioritas " + Task.priorityLabel(priority).lowercase()
                        )
                        Task.recurrenceLabel(recurrence)?.let { label ->
                            ParsedChip(R.drawable.ic_cat_repeat, label)
                        }
                        if (reminderOffsetMinutes > 0) {
                            ParsedChip(
                                KadanIcons.Bell.solid,
                                "Diingatkan " + offsetLabel(reminderOffsetMinutes) +
                                    " sebelumnya"
                            )
                        }
                    }
                    // Mode chat (v2.1.2): Kadan membalas kayak asisten,
                    // draft bisa dikoreksi nyambung lewat chip tanpa
                    // ngulang dari nol. Ambigu (tanpa jam) = nanya.
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                if (dueTimeMinutes < 0) {
                                    "Siap, \"" + title.ifBlank { "tugasnya" } +
                                        "\" — tapi jam berapa? Ketuk salah satu, atau tulis jamnya di teks."
                                } else {
                                    "Siap, " + LocalDate.ofEpochDay(dueDateEpochDay).format(
                                        DateTimeFormatter.ofPattern("EEE, d MMM", Locale("id", "ID"))
                                    ) + " " + "%02d.%02d WIB".format(dueTimeMinutes / 60, dueTimeMinutes % 60) +
                                        " — " + title.ifBlank { "tugas" } + ", mode " +
                                        reminderModeLabel(reminderMode).lowercase() +
                                        ". Simpan, atau koreksi dulu?"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                if (dueTimeMinutes < 0) {
                                    for ((label, mins) in listOf(
                                        "07.00 pagi" to 420, "12.00 siang" to 720,
                                        "19.00 malam" to 1140, "20.00 malam" to 1200
                                    )) {
                                        Surface(
                                            onClick = { dueTimeMinutes = mins },
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(label, Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                                style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                } else {
                                    val todayEpoch = LocalDate.now(zone).toEpochDay()
                                    Surface(
                                        onClick = {
                                            dueDateEpochDay =
                                                if (dueDateEpochDay == todayEpoch) todayEpoch + 1 else todayEpoch
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            if (dueDateEpochDay == todayEpoch) "Geser besok" else "Hari ini aja",
                                            Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    Surface(
                                        onClick = { dueTimeMinutes = (dueTimeMinutes + 30).coerceAtMost(1439) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text("Mundur 30 mnt", Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                            style = MaterialTheme.typography.labelMedium)
                                    }
                                    Surface(
                                        onClick = { dueTimeMinutes = (dueTimeMinutes - 30).coerceAtLeast(0) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text("Majukan 30 mnt", Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                            style = MaterialTheme.typography.labelMedium)
                                    }
                                    Surface(
                                        onClick = {
                                            reminderMode =
                                                if (reminderMode == Task.REMINDER_ALARM) Task.REMINDER_NOTIFIKASI
                                                else Task.REMINDER_ALARM
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            if (reminderMode == Task.REMINDER_ALARM) "Ganti notif aja" else "Ganti alarm",
                                            Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        "Ada yang meleset? Ketuk Ubah detail di bawah untuk koreksi manual, baru Simpan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val titleFocus = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    if (editingTask == null) runCatching { titleFocus.requestFocus() }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Apa yang harus dilakukan?") },
                    placeholder = { Text("Mis. PR matematika bab 4") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
                    shape = RoundedCornerShape(18.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    // Ringkasan efektif yang akan disimpan walau detail
                    // dilipat — tidak ada nilai tersembunyi.
                    categoryLabel + " · " +
                        LocalDate.ofEpochDay(dueDateEpochDay).format(
                            DateTimeFormatter.ofPattern("EEE, d MMM", Locale("id", "ID"))
                        ) + " · " +
                        if (dueTimeMinutes >= 0) {
                            "%02d.%02d WIB".format(dueTimeMinutes / 60, dueTimeMinutes % 60)
                        } else "08.00 WIB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { showDetail = !showDetail }) {
                    Text(if (showDetail) "Sembunyikan detail" else "Detail")
                }
            }
            if (showDetail) {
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
                                    if (LocalAppearance.current.mono) MaterialTheme.colorScheme.primary else builtinCategoryAccent(category.label)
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
                            painterResource(KadanIcons.Plus.solid),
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
            // v2.0.10: FilterChip dengan status terpilih + jam hasil di
            // label, jadi kelihatan chip mana yang aktif dan jam berapa
            // yang bakal kepakai. Label malam jujur: lewat jam 19.00
            // tulisannya "Besok malam", bukan "Nanti malam".
            val quickNow = LocalDateTime.now(zone)
            val oneHourTarget = quickNow.plusHours(1)
            val nightDate = if (quickNow.hour < 19) quickNow.toLocalDate()
                else quickNow.toLocalDate().plusDays(1)
            val tomorrowDate = quickNow.toLocalDate().plusDays(1)
            fun quickLabel(name: String, minutes: Int) =
                "%s \u00b7 %02d.%02d".format(name, minutes / 60, minutes % 60)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    modifier = Modifier.heightIn(min = 36.dp),
                    selected = dueDateEpochDay == oneHourTarget.toLocalDate().toEpochDay() &&
                        dueTimeMinutes == oneHourTarget.hour * 60 + oneHourTarget.minute,
                    onClick = {
                        dueDateEpochDay = oneHourTarget.toLocalDate().toEpochDay()
                        dueTimeMinutes = oneHourTarget.hour * 60 + oneHourTarget.minute
                    },
                    label = {
                        Text(quickLabel("1 jam lagi", oneHourTarget.hour * 60 + oneHourTarget.minute))
                    }
                )
                FilterChip(
                    modifier = Modifier.heightIn(min = 36.dp),
                    selected = dueDateEpochDay == nightDate.toEpochDay() &&
                        dueTimeMinutes == 19 * 60,
                    onClick = {
                        dueDateEpochDay = nightDate.toEpochDay()
                        dueTimeMinutes = 19 * 60
                    },
                    label = {
                        Text(
                            quickLabel(
                                if (nightDate == quickNow.toLocalDate()) "Nanti malam" else "Besok malam",
                                19 * 60
                            )
                        )
                    }
                )
                FilterChip(
                    modifier = Modifier.heightIn(min = 36.dp),
                    selected = dueDateEpochDay == tomorrowDate.toEpochDay() &&
                        dueTimeMinutes == 7 * 60,
                    onClick = {
                        dueDateEpochDay = tomorrowDate.toEpochDay()
                        dueTimeMinutes = 7 * 60
                    },
                    label = { Text(quickLabel("Besok pagi", 7 * 60)) }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(KadanIcons.Calendar.solid), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text("Tanggal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(LocalDate.ofEpochDay(dueDateEpochDay).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID"))), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Card(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(if (reminderMode == Task.REMINDER_ALARM) KadanIcons.Bell.solid else KadanIcons.Timer.solid), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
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
                        leadingIcon = { Icon(painterResource(KadanIcons.Timer.solid), null, Modifier.size(18.dp)) }
                    )
                    AssistChip(
                        modifier = Modifier.heightIn(min = 36.dp),
                        onClick = { dueTimeMinutes = -1 },
                        label = { Text("Hapus jam") },
                        leadingIcon = { Icon(painterResource(KadanIcons.Close.solid), null, Modifier.size(18.dp)) }
                    )
                }
            }

            }
            if (showDetail) {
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
                            painterResource(KadanIcons.Bell.solid),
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
                    label = { Text("Pengingat layar penuh") },
                    leadingIcon = {
                        Icon(
                            painterResource(KadanIcons.Text.solid),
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
                            painterResource(KadanIcons.Bell.solid),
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
                        leadingIcon = { Icon(painterResource(KadanIcons.Bell.solid), null, Modifier.size(18.dp)) }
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
                        leadingIcon = { Icon(painterResource(KadanIcons.Eye.solid), null, Modifier.size(18.dp)) }
                    )
                }
            }
            }

            if (showDetail) {
            Text("INGATKAN SEBELUMNYA", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (offset in listOf(0, 5, 15, 30, 60)) {
                    FilterChip(
                        modifier = Modifier.heightIn(min = 38.dp),
                        selected = reminderOffsetMinutes == offset,
                        onClick = { reminderOffsetMinutes = offset },
                        label = {
                            Text(
                                if (offset == 0) "Tepat waktu"
                                else offsetLabel(offset) + " sebelumnya"
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painterResource(KadanIcons.Bell.solid),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    )
                }
            }
            if (reminderOffsetMinutes > 0 && dueTimeMinutes >= 0) {
                val remindAt = ((dueTimeMinutes - reminderOffsetMinutes) % 1440 + 1440) % 1440
                Text(
                    "Pengingat bunyi jam %02d.%02d WIB, %s sebelum jam tugas.".format(
                        remindAt / 60, remindAt % 60,
                        offsetLabel(reminderOffsetMinutes)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan (opsional)") },
                supportingText = { Text("Link ke Knote pakai [[Judul Knote]]") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 1,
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
                            if (textMode) "tulis satu kalimat dulu" else "isi judul dulu",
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
                                reminderMode,
                                reminderOffsetMinutes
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
                painterResource(KadanIcons.Flag.solid),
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

/* Contoh mode teks: ketuk untuk mengisi, hasil bacaannya langsung
 * kelihatan sebagai chip. Contoh sengaja menutup semua field. */
private val TEXT_MODE_EXAMPLES = listOf(
    "PR matematika besok jam 7 malam prioritas tinggi",
    "Pertemuan besok jam 7 pagi ingatkan 1 jam sebelumnya",
    "Rapat jam 2 siang lewat 15 menit",
    "Olahraga lari tiap hari setengah 6 pagi",
    "Beli kopi 30 menit lagi"
)

/* Label offset pengingat: 60 -> "1 jam", 90 -> "1 jam 30 menit". */
private fun offsetLabel(minutes: Int): String = when {
    minutes < 60 -> "$minutes menit"
    minutes % 60 == 0 -> "${minutes / 60} jam"
    else -> "${minutes / 60} jam ${minutes % 60} menit"
}

/* Chip pratinjau mode teks: ikon vektor + nilai efektif. */
@Composable
private fun ParsedChip(iconRes: Int, label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}
