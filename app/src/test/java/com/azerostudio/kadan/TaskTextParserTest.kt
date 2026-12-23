package com.azerostudio.kadan

import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ui.TaskTextParser
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test ringan pertama Kadan (test harness 2026-12-23).
 * TaskTextParser murni Kotlin + java.time, jadi diuji langsung
 * tanpa Robolectric/emulator. Contoh kalimat diambil dari
 * dokumentasi parser itu sendiri.
 */
class TaskTextParserTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 23)

    @Test
    fun `besok jam 7 malam prioritas tinggi`() {
        val parsed = TaskTextParser.parse(
            "PR matematika besok jam 7 malam prioritas tinggi", today
        )
        assertEquals(today.plusDays(1).toEpochDay(), parsed.dueDateEpochDay)
        assertEquals(19 * 60, parsed.dueTimeMinutes)
        assertEquals(Task.PRIORITY_TINGGI, parsed.priority)
        assertTrue(parsed.title.contains("matematika", ignoreCase = true))
    }

    @Test
    fun `hari ini jam titik kategori eksplisit`() {
        val parsed = TaskTextParser.parse(
            "Beli susu hari ini jam 16.30 kategori belanja", today
        )
        assertEquals(today.toEpochDay(), parsed.dueDateEpochDay)
        assertEquals(16 * 60 + 30, parsed.dueTimeMinutes)
        assertTrue(parsed.title.contains("susu", ignoreCase = true))
    }

    @Test
    fun `tiap hari jadi ulangi harian`() {
        val parsed = TaskTextParser.parse("Olahraga lari tiap hari jam 5 pagi", today)
        assertEquals(Task.RECURRENCE_HARIAN, parsed.recurrence)
        assertEquals(5 * 60, parsed.dueTimeMinutes)
    }

    @Test
    fun `tanpa petunjuk tanggal dan jam tetap null`() {
        val parsed = TaskTextParser.parse("Baca buku", today)
        assertNull(parsed.dueDateEpochDay)
        assertNull(parsed.dueTimeMinutes)
        assertEquals("Baca buku", parsed.title)
    }

    @Test
    fun `jam lewat menit judul bersih`() {
        val parsed = TaskTextParser.parse(
            "Rapat jam 2 siang lewat 2 menit", today
        )
        assertEquals(14 * 60 + 2, parsed.dueTimeMinutes)
        assertEquals("Rapat", parsed.title)
    }

    @Test
    fun `jam kurang menit`() {
        val parsed = TaskTextParser.parse(
            "PR matematika besok jam 7 malam kurang 10 menit", today
        )
        assertEquals(18 * 60 + 50, parsed.dueTimeMinutes)
        assertEquals("PR matematika", parsed.title)
    }

    @Test
    fun `ingatkan sebelumnya jadi offset`() {
        val parsed = TaskTextParser.parse(
            "Meeting client lusa jam 10.00 ingatkan 1 jam sebelumnya",
            today
        )
        assertEquals(10 * 60, parsed.dueTimeMinutes)
        assertEquals(60, parsed.reminderOffsetMinutes)
        assertEquals("Meeting client", parsed.title)
    }

    @Test
    fun `jam pengingat mutlak jadi offset`() {
        val parsed = TaskTextParser.parse(
            "Hari ini ada pertemuan di jam 7 pagi dan tolong " +
                "reminder saya jam 6 pagi agar bisa bersiap",
            today
        )
        assertEquals(7 * 60, parsed.dueTimeMinutes)
        assertEquals(60, parsed.reminderOffsetMinutes)
        assertEquals("Pertemuan", parsed.title)
    }
}
