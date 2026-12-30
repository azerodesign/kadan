package com.azerostudio.kadan.ui

import com.azerostudio.kadan.ui.theme.LocalAppearance

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.azerostudio.kadan.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.notifications.ReminderScheduler
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Konfirmasi sesudah simpan (v2.3.0): satu jalur untuk form dan Chat.
 * Isinya hasil penjadwalan yang benar-benar diketahui aplikasi —
 * tanggal, jam WIB (jam pengingat efektif, sesudah offset), mode
 * efektif, dan dampak izin yang mati. Tidak pernah mengklaim
 * "tepat waktu" kalau alarmnya tidak tepat / waktunya sudah lewat.
 */

/** Label mode pengingat yang dibedakan dari input "Tulis satu kalimat". */
internal fun reminderModeLabel(mode: Int): String = when (mode) {
    Task.REMINDER_ALARM -> "Alarm suara"
    Task.REMINDER_TEKS -> "Pengingat layar penuh"
    else -> "Notifikasi saja"
}

internal data class SavedReminderInfo(
    val task: Task,
    val notificationsGranted: Boolean,
    val exactAlarmGranted: Boolean,
    /** Hasil ReminderScheduler.scheduleDue: true hanya kalau alarm tepat terpasang. */
    val exactScheduled: Boolean,
    val reminderTime: LocalDateTime,
    val alreadyPast: Boolean
) {
    val needsNotificationSettings: Boolean get() = !notificationsGranted
    val needsExactAlarmSettings: Boolean get() = !exactAlarmGranted && !alreadyPast

    /** Mode yang benar-benar akan dialami pengguna, bukan yang dipilih. */
    val effectiveModeLabel: String
        get() = when {
            alreadyPast -> "Tidak dijadwalkan (waktunya sudah lewat)"
            !notificationsGranted -> "Tidak muncul sebagai notifikasi"
            else -> reminderModeLabel(task.reminderMode)
        }

    fun summaryText(today: LocalDate): String {
        val date = reminderTime.toLocalDate().format(
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
        )
        val relative = when (reminderTime.toLocalDate()) {
            today -> " (hari ini)"
            today.plusDays(1) -> " (besok)"
            else -> ""
        }
        val time = "%02d.%02d WIB".format(reminderTime.hour, reminderTime.minute)
        return "\"${task.title}\" — $date$relative, jam $time. Mode efektif: $effectiveModeLabel."
    }

    /** Dampak izin mati, atau null kalau semuanya siap. */
    fun warningText(): String? {
        val parts = mutableListOf<String>()
        if (alreadyPast) {
            parts += "Jam pengingatnya sudah lewat, jadi tidak ada alarm yang dipasang. " +
                "Ubah jamnya kalau masih mau diingatkan."
        }
        if (!notificationsGranted) {
            parts += "Notifikasi Kadan mati: pengingat ini tidak akan muncul di layar " +
                "saat jamnya tiba, walau tugasnya tersimpan. Aktifkan notifikasi supaya muncul."
        }
        if (!exactAlarmGranted && !alreadyPast) {
            parts += "Alarm tepat waktu belum diizinkan: pengingat dipasang sebagai alarm " +
                "tidak tepat, jadi bisa muncul terlambat beberapa menit. " +
                "Aktifkan \"Alarm & pengingat\" supaya tepat waktu."
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString("\n\n")
    }
}

internal fun savedReminderInfo(
    task: Task,
    notificationsGranted: Boolean,
    exactAlarmGranted: Boolean,
    exactScheduled: Boolean,
    now: LocalDateTime = LocalDateTime.now(KadanViewModel.ZONE)
): SavedReminderInfo {
    val reminderTime = ReminderScheduler.dueReminderTime(task)
    return SavedReminderInfo(
        task = task,
        notificationsGranted = notificationsGranted,
        exactAlarmGranted = exactAlarmGranted,
        exactScheduled = exactScheduled,
        reminderTime = reminderTime,
        alreadyPast = task.isDone || reminderTime.isBefore(now)
    )
}

/** Dialog konfirmasi jalur form; Chat memakai teks yang sama di bubble. */
@Composable
internal fun SavedReminderDialog(
    info: SavedReminderInfo,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val today = LocalDate.now(KadanViewModel.ZONE)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (info.warningText() == null) "Pengingat siap" else "Tersimpan, tapi belum siap muncul",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    colorFilter = LocalAppearance.current.artFilter,
                    painter = painterResource(
                        if (info.warningText() == null) R.drawable.kadan_pose_celebration
                        else R.drawable.kadan_pose_thinking
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(72.dp)
                )
                Text(info.summaryText(today), style = MaterialTheme.typography.bodyLarge)
                info.warningText()?.let { warning ->
                    Text(
                        warning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (info.needsNotificationSettings || info.needsExactAlarmSettings) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (info.needsNotificationSettings) {
                            TextButton(
                                onClick = onOpenNotificationSettings,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Aktifkan notifikasi") }
                        }
                        if (info.needsExactAlarmSettings) {
                            TextButton(
                                onClick = onOpenExactAlarmSettings,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Aktifkan alarm tepat") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Oke", fontSize = 15.sp) }
        }
    )
}
