package com.azerostudio.kadan

import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ui.reminderModeLabel
import com.azerostudio.kadan.ui.savedReminderInfo
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Konfirmasi sesudah simpan (v2.3.0): tanggal, jam WIB, mode efektif,
 * dan dampak izin mati — termasuk instalasi baru yang menolak
 * notifikasi / alarm tepat waktu. Murni JVM, tanpa Android.
 */
class SavedReminderTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 24)
    private val now: LocalDateTime = today.atTime(9, 0)

    private fun task(
        mode: Int = Task.REMINDER_NOTIFIKASI,
        date: LocalDate = today.plusDays(1),
        minutes: Int? = 7 * 60,
        offset: Int = 0
    ) = Task(
        id = 1, title = "Bawa buku", category = "PR",
        dueDate = date.toEpochDay(), dueTimeMinutes = minutes,
        reminderMode = mode, reminderOffsetMinutes = offset, createdAt = 1
    )

    @Test
    fun siapMuncul_tanggalJamWibDanModeEfektif() {
        val info = savedReminderInfo(task(), true, true, true, now)
        val text = info.summaryText(today)
        assertTrue(text.contains("25 Desember 2026"))
        assertTrue(text.contains("(besok)"))
        assertTrue(text.contains("jam 07.00 WIB"))
        assertTrue(text.contains("Mode efektif: Notifikasi saja"))
        assertNull(info.warningText())
        assertFalse(info.needsNotificationSettings)
        assertFalse(info.needsExactAlarmSettings)
    }

    @Test
    fun notifikasiDitolak_dampakDanAksiPengaturan() {
        val info = savedReminderInfo(task(), false, true, true, now)
        assertEquals("Tidak muncul sebagai notifikasi", info.effectiveModeLabel)
        assertTrue(info.warningText()!!.contains("tidak akan muncul"))
        assertTrue(info.needsNotificationSettings)
    }

    @Test
    fun alarmTidakTepat_dijelaskanBisaTelat() {
        val info = savedReminderInfo(task(), true, false, false, now)
        assertTrue(info.warningText()!!.contains("tidak tepat"))
        assertTrue(info.warningText()!!.contains("terlambat"))
        assertTrue(info.needsExactAlarmSettings)
    }

    @Test
    fun keduanyaMati_keduaDampakMuncul() {
        val info = savedReminderInfo(task(), false, false, false, now)
        val warning = info.warningText()!!
        assertTrue(warning.contains("Notifikasi Kadan mati"))
        assertTrue(warning.contains("Alarm tepat waktu belum diizinkan"))
    }

    @Test
    fun waktuSudahLewat_tidakDiklaimTerjadwal() {
        val info = savedReminderInfo(
            task(date = today, minutes = 8 * 60), true, true, false, now
        )
        assertTrue(info.alreadyPast)
        assertTrue(info.effectiveModeLabel.contains("sudah lewat"))
        assertTrue(info.warningText()!!.contains("tidak ada alarm"))
    }

    @Test
    fun offset_jamEfektifSesudahOffset() {
        val info = savedReminderInfo(task(offset = 60), true, true, true, now)
        assertTrue(info.summaryText(today).contains("jam 06.00 WIB"))
    }

    @Test
    fun labelMode_dibedakanDariInputSatuKalimat() {
        assertEquals("Pengingat layar penuh", reminderModeLabel(Task.REMINDER_TEKS))
        assertEquals("Alarm suara", reminderModeLabel(Task.REMINDER_ALARM))
        assertEquals("Notifikasi saja", reminderModeLabel(Task.REMINDER_NOTIFIKASI))
    }
}
