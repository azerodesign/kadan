package com.azerostudio.kadan.ui

import com.azerostudio.kadan.data.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/*
 * Konfirmasi sesudah simpan pengingat (form + Chat memakai teks yang
 * sama). Isinya jujur soal hasil penjadwalan yang diketahui aplikasi:
 * tanggal + jam WIB pengingat benar-benar bunyi (jam tugas dikurangi
 * offset, tanpa jam = 08.00 WIB seperti ReminderScheduler), mode yang
 * efektif (izin layar penuh mati = turun jadi notifikasi), dan dampak
 * izin yang mati + satu jalan ke pengaturan yang relevan.
 *
 * Murni Kotlin + java.time supaya bisa diuji unit test tanpa Android.
 */

internal enum class SaveConfirmationAction {
    NONE, NOTIFICATIONS, EXACT_ALARM, FULL_SCREEN
}

internal data class SaveConfirmation(
    val message: String,
    /** False bila pengingat belum siap muncul apa adanya (izin mati / jam lewat). */
    val ready: Boolean = true,
    val action: SaveConfirmationAction = SaveConfirmationAction.NONE,
    val actionLabel: String? = null
)

internal fun buildSaveConfirmation(
    title: String,
    dueDateEpochDay: Long,
    dueTimeMinutes: Int?,
    reminderOffsetMinutes: Int,
    reminderMode: Int,
    notificationsGranted: Boolean,
    exactAlarmGranted: Boolean,
    fullScreenGranted: Boolean,
    now: LocalDateTime
): SaveConfirmation {
    val dueTime = dueTimeMinutes?.let { LocalTime.of(it / 60, it % 60) }
        ?: LocalTime.of(8, 0)
    val reminderAt = LocalDateTime.of(LocalDate.ofEpochDay(dueDateEpochDay), dueTime)
        .minusMinutes(reminderOffsetMinutes.toLong())
    val dateLabel = ChatEngine.formatDate(reminderAt.toLocalDate(), now.toLocalDate())
    val timeLabel = "%02d.%02d".format(reminderAt.hour, reminderAt.minute)
    val offsetNote = if (reminderOffsetMinutes > 0) {
        " (${reminderOffsetMinutes} menit sebelum jam tugas)"
    } else {
        ""
    }

    // Mode efektif: yang benar-benar akan dialami pengguna, bukan
    // sekadar pilihan di form. Layar penuh mati menurunkan mode teks
    // jadi notifikasi; alarm tetap bunyi lewat notifikasi.
    val effectiveMode = when (reminderMode) {
        Task.REMINDER_TEKS ->
            if (fullScreenGranted) "Pengingat layar penuh"
            else "Notifikasi (izin layar penuh mati, jadi tidak tampil layar penuh)"
        Task.REMINDER_ALARM ->
            if (fullScreenGranted) "Alarm suara"
            else "Alarm suara lewat notifikasi (layar alarm tidak otomatis muncul)"
        else -> "Notifikasi"
    }

    val base = "Tersimpan: \"$title\" — $dateLabel, jam $timeLabel WIB$offsetNote. " +
        "Mode pengingat: $effectiveMode."

    if (!reminderAt.isAfter(now)) {
        return SaveConfirmation(
            ready = false,
            message = "$base Tapi jam pengingatnya sudah lewat, jadi tidak akan bunyi. " +
                "Ubah tanggal atau jamnya supaya Kadan bisa mengingatkan."
        )
    }
    if (!notificationsGranted) {
        val exactNote = if (!exactAlarmGranted) {
            " Alarm tepat waktu juga mati, jadi kalaupun notifikasi dinyalakan " +
                "pengingatnya bisa muncul terlambat."
        } else {
            ""
        }
        return SaveConfirmation(
            message = "$base Tapi notifikasi Kadan mati, jadi pengingat ini " +
                "tidak akan tampil.$exactNote Aktifkan notifikasi supaya " +
                "pengingatnya benar-benar muncul.",
            ready = false,
            action = SaveConfirmationAction.NOTIFICATIONS,
            actionLabel = "Aktifkan notifikasi"
        )
    }
    if (!exactAlarmGranted) {
        return SaveConfirmation(
            message = "$base Tapi alarm tepat waktu mati, jadi pengingat bisa " +
                "muncul terlambat dari jam $timeLabel WIB. Aktifkan alarm tepat " +
                "waktu supaya bunyi pas jamnya.",
            ready = false,
            action = SaveConfirmationAction.EXACT_ALARM,
            actionLabel = "Aktifkan alarm tepat waktu"
        )
    }
    if (!fullScreenGranted && reminderMode != Task.REMINDER_NOTIFIKASI) {
        return SaveConfirmation(
            message = "$base Izinkan tampil layar penuh kalau mau " +
                if (reminderMode == Task.REMINDER_TEKS) {
                    "pengingatnya tampil layar penuh."
                } else {
                    "layar alarmnya muncul otomatis."
                },
            action = SaveConfirmationAction.FULL_SCREEN,
            actionLabel = "Izinkan layar penuh"
        )
    }
    return SaveConfirmation(base)
}
