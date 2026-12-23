package com.azerostudio.kadan

import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ui.SaveConfirmationAction
import com.azerostudio.kadan.ui.buildSaveConfirmation
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Konfirmasi sesudah simpan: tanggal + jam WIB + mode efektif, dan
 * dampak izin mati. Ini teks yang sama untuk form dan Chat.
 */
class SaveConfirmationTest {

    // Rabu 23 Des 2026, 10.00 WIB.
    private val now: LocalDateTime = LocalDateTime.of(2026, 12, 23, 10, 0)
    private val tomorrow: Long = LocalDate.of(2026, 12, 24).toEpochDay()

    private fun confirm(
        dueTimeMinutes: Int? = 19 * 60,
        offset: Int = 0,
        mode: Int = Task.REMINDER_NOTIFIKASI,
        notifications: Boolean = true,
        exact: Boolean = true,
        fullScreen: Boolean = true,
        dueDate: Long = tomorrow
    ) = buildSaveConfirmation(
        title = "Bawa buku",
        dueDateEpochDay = dueDate,
        dueTimeMinutes = dueTimeMinutes,
        reminderOffsetMinutes = offset,
        reminderMode = mode,
        notificationsGranted = notifications,
        exactAlarmGranted = exact,
        fullScreenGranted = fullScreen,
        now = now
    )

    @Test
    fun siapMuncul_tanggalJamWibMode() {
        val c = confirm()
        assertTrue(c.ready)
        assertEquals(SaveConfirmationAction.NONE, c.action)
        assertTrue(c.message.contains("Kamis, 24 Des 2026 (besok)"))
        assertTrue(c.message.contains("jam 19.00 WIB"))
        assertTrue(c.message.contains("Mode pengingat: Notifikasi."))
    }

    @Test
    fun tanpaJam_default0800DanOffsetDihitung() {
        val c = confirm(dueTimeMinutes = null, offset = 30)
        assertTrue(c.message.contains("jam 07.30 WIB"))
        assertTrue(c.message.contains("30 menit sebelum jam tugas"))
    }

    @Test
    fun notifikasiMati_dampakDanAksiPengaturan() {
        val c = confirm(notifications = false)
        assertFalse(c.ready)
        assertEquals(SaveConfirmationAction.NOTIFICATIONS, c.action)
        assertEquals("Aktifkan notifikasi", c.actionLabel)
        assertTrue(c.message.contains("tidak akan tampil"))
    }

    @Test
    fun alarmTepatMati_bisaTelatDanAksiPengaturan() {
        val c = confirm(exact = false)
        assertFalse(c.ready)
        assertEquals(SaveConfirmationAction.EXACT_ALARM, c.action)
        assertTrue(c.message.contains("bisa muncul terlambat dari jam 19.00 WIB"))
    }

    @Test
    fun keduanyaMati_notifikasiDuluTapiExactDisebut() {
        val c = confirm(notifications = false, exact = false)
        assertEquals(SaveConfirmationAction.NOTIFICATIONS, c.action)
        assertTrue(c.message.contains("tidak akan tampil"))
        assertTrue(c.message.contains("Alarm tepat waktu juga mati"))
    }

    @Test
    fun layarPenuhTanpaIzin_turunJadiNotifikasi() {
        val c = confirm(mode = Task.REMINDER_TEKS, fullScreen = false)
        assertTrue(c.message.contains("Pengingat layar penuh").not())
        assertTrue(c.message.contains("Notifikasi (izin layar penuh mati"))
        assertEquals(SaveConfirmationAction.FULL_SCREEN, c.action)
    }

    @Test
    fun layarPenuhBerizin_modeEfektifLayarPenuh() {
        val c = confirm(mode = Task.REMINDER_TEKS)
        assertTrue(c.ready)
        assertTrue(c.message.contains("Mode pengingat: Pengingat layar penuh."))
    }

    @Test
    fun alarmTanpaLayarPenuh_tetapBunyiLewatNotifikasi() {
        val c = confirm(mode = Task.REMINDER_ALARM, fullScreen = false)
        assertTrue(c.message.contains("Alarm suara lewat notifikasi"))
        assertEquals(SaveConfirmationAction.FULL_SCREEN, c.action)
    }

    @Test
    fun jamSudahLewat_tidakAkanBunyi() {
        val c = confirm(
            dueDate = LocalDate.of(2026, 12, 23).toEpochDay(),
            dueTimeMinutes = 9 * 60
        )
        assertFalse(c.ready)
        assertEquals(SaveConfirmationAction.NONE, c.action)
        assertTrue(c.message.contains("sudah lewat, jadi tidak akan bunyi"))
    }
}
