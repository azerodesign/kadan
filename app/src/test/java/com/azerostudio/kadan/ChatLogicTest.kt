package com.azerostudio.kadan

import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ui.ChatEngine
import com.azerostudio.kadan.ui.ChatOutcome
import com.azerostudio.kadan.ui.TaskTextParser
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tes mode chat v2.2.0 + fix parser "malem". Engine murni Kotlin,
 * jadi diuji langsung tanpa emulator. Jam acuan: Rabu 2026-12-23
 * 17.00 WIB.
 */
class ChatLogicTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 23)
    private val now: LocalDateTime = today.atTime(17, 0)

    // --- Parser: bagian hari ---

    @Test
    fun `jam 8 malem adalah 20_00 bukan 08_00`() {
        val parsed = TaskTextParser.parse("update muse jam 8 malem", today, now = now)
        assertEquals(20 * 60, parsed.dueTimeMinutes)
        assertEquals("Update muse", parsed.title)
    }

    @Test
    fun `jam 8 pagi siang dan tengah malam`() {
        assertEquals(8 * 60, TaskTextParser.parse("x jam 8 pagi", today, now = now).dueTimeMinutes)
        assertEquals(12 * 60, TaskTextParser.parse("x jam 12 siang", today, now = now).dueTimeMinutes)
        assertEquals(0, TaskTextParser.parse("x jam 12 malem", today, now = now).dueTimeMinutes)
        assertEquals(20 * 60, TaskTextParser.parse("x 20.00", today, now = now).dueTimeMinutes)
        assertEquals(20 * 60, TaskTextParser.parse("x 20:00", today, now = now).dueTimeMinutes)
    }

    @Test
    fun `besok dan relatif`() {
        val besok = TaskTextParser.parse("beli susu besok jam 7 pagi", today, now = now)
        assertEquals(today.plusDays(1).toEpochDay(), besok.dueDateEpochDay)
        assertEquals(7 * 60, besok.dueTimeMinutes)
        val relatif = TaskTextParser.parse("minum obat 30 menit lagi", today, now = now)
        assertEquals(today.toEpochDay(), relatif.dueDateEpochDay)
        assertEquals(17 * 60 + 30, relatif.dueTimeMinutes)
        val sejam = TaskTextParser.parse("latihan 1 jam lagi", today, now = now)
        assertEquals(18 * 60, sejam.dueTimeMinutes)
    }

    // --- Mode chat: draft + konfirmasi ---

    @Test
    fun `contoh owner jadi draft notif jam 20`() {
        val engine = ChatEngine()
        val outcome = engine.handle(
            "ingetin gw nanti jam 8 malem update muse, notif aja", now, emptyList()
        )
        assertTrue(outcome is ChatOutcome.Confirm)
        val draft = (outcome as ChatOutcome.Confirm).draft
        assertEquals("Update muse", draft.title)
        assertEquals(today.toEpochDay(), draft.dueDateEpochDay)
        assertEquals(20 * 60, draft.dueTimeMinutes)
        assertEquals(Task.REMINDER_NOTIFIKASI, draft.reminderMode)
    }

    @Test
    fun `koreksi ganti alarm majukan dan besok`() {
        val engine = ChatEngine()
        engine.handle("ingetin gw nanti jam 8 malem update muse, notif aja", now, emptyList())

        val alarm = engine.handle("ganti alarm", now, emptyList()) as ChatOutcome.Confirm
        assertEquals(Task.REMINDER_ALARM, alarm.draft.reminderMode)
        assertEquals(20 * 60, alarm.draft.dueTimeMinutes)

        val maju = engine.handle("majukan 30 menit", now, emptyList()) as ChatOutcome.Confirm
        assertEquals(19 * 60 + 30, maju.draft.dueTimeMinutes)

        val mundur = engine.handle("mundurkan 30 menit", now, emptyList()) as ChatOutcome.Confirm
        assertEquals(20 * 60, mundur.draft.dueTimeMinutes)

        val besok = engine.handle("bukan hari ini, besok", now, emptyList()) as ChatOutcome.Confirm
        assertEquals(today.plusDays(1).toEpochDay(), besok.draft.dueDateEpochDay)
        assertEquals(20 * 60, besok.draft.dueTimeMinutes)

        // "jam 9 aja" atas draft malam = 21.00.
        val jam9 = engine.handle("jam 9 aja", now, emptyList()) as ChatOutcome.Confirm
        assertEquals(21 * 60, jam9.draft.dueTimeMinutes)

        val save = engine.handle("simpan", now, emptyList())
        assertTrue(save is ChatOutcome.Save)
        assertEquals(21 * 60, (save as ChatOutcome.Save).draft.dueTimeMinutes)
    }

    @Test
    fun `ambigu nanti malem ditanya jamnya`() {
        val engine = ChatEngine()
        val ask = engine.handle("ingetin gw nanti malem update muse", now, emptyList())
        assertTrue(ask is ChatOutcome.Ask)
        assertTrue((ask as ChatOutcome.Ask).text.contains("Jam berapa"))
        // Jawaban jam polos mewarisi "malem" dari pertanyaan.
        val confirm = engine.handle("jam 8", now, emptyList()) as ChatOutcome.Confirm
        assertEquals(20 * 60, confirm.draft.dueTimeMinutes)
        assertEquals("Update muse", confirm.draft.title)
    }

    @Test
    fun `batal membuang draft`() {
        val engine = ChatEngine()
        engine.handle("ingetin gw jam 8 malem update muse", now, emptyList())
        val cancelled = engine.handle("batal", now, emptyList())
        assertTrue(cancelled is ChatOutcome.Cancelled)
        assertEquals(null, engine.draft)
    }

    @Test
    fun `jam sudah lewat digeser besok terang terangan`() {
        val engine = ChatEngine()
        val outcome = engine.handle(
            "ingetin gw jam 8 pagi olahraga", now, emptyList()
        ) as ChatOutcome.Confirm
        assertEquals(today.plusDays(1).toEpochDay(), outcome.draft.dueDateEpochDay)
        assertEquals(8 * 60, outcome.draft.dueTimeMinutes)
        assertTrue(outcome.note?.contains("sudah lewat") == true)
    }

    @Test
    fun `tanya tugas besok dijawab dari data`() {
        val tasks = listOf(
            Task(
                id = 1, title = "PR matematika", category = "PR",
                dueDate = today.plusDays(1).toEpochDay(), dueTimeMinutes = 7 * 60
            ),
            Task(
                id = 2, title = "Sudah selesai", category = "PR",
                dueDate = today.plusDays(1).toEpochDay(), dueTimeMinutes = 9 * 60,
                isDone = true
            )
        )
        val engine = ChatEngine()
        val answer = engine.handle("besok gue ada tugas apa?", now, tasks)
        assertTrue(answer is ChatOutcome.Answer)
        val text = (answer as ChatOutcome.Answer).text
        assertTrue(text.contains("PR matematika"))
        assertTrue(text.contains("07.00"))
        assertTrue(!text.contains("Sudah selesai"))

        val empty = engine.handle("hari ini ada apa?", now, tasks) as ChatOutcome.Answer
        assertTrue(empty.text.contains("belum ada tugas"))
    }

    // --- v3.2.1: klarifikasi pagi/malam + sapaan ---

    @Test
    fun `besok jam 8 tanpa pagi malam ditanya dulu`() {
        val engine = ChatEngine()
        val ask = engine.handle("ingetin gw besok jam 8 bawa buku", now, emptyList())
        assertTrue(ask is ChatOutcome.Ask)
        assertTrue((ask as ChatOutcome.Ask).text.contains("pagi atau malam"))

        val confirm = engine.handle("pagi", now, emptyList()) as ChatOutcome.Confirm
        assertEquals("Bawa buku", confirm.draft.title)
        assertEquals(today.plusDays(1).toEpochDay(), confirm.draft.dueDateEpochDay)
        assertEquals(8 * 60, confirm.draft.dueTimeMinutes)
    }

    @Test
    fun `klarifikasi dijawab malam jadi jam 20`() {
        val engine = ChatEngine()
        engine.handle("ingetin gw besok jam 8 bawa buku", now, emptyList())
        val confirm = engine.handle("malam", now, emptyList()) as ChatOutcome.Confirm
        assertEquals(20 * 60, confirm.draft.dueTimeMinutes)
        assertEquals(today.plusDays(1).toEpochDay(), confirm.draft.dueDateEpochDay)
    }

    @Test
    fun `jam 8 malam dan format 24 jam tidak ditanya`() {
        val engine = ChatEngine()
        val explicit = engine.handle(
            "ingetin gw besok jam 8 malam bawa buku", now, emptyList()
        ) as ChatOutcome.Confirm
        assertEquals(20 * 60, explicit.draft.dueTimeMinutes)

        val engine2 = ChatEngine()
        val h24 = engine2.handle(
            "ingetin gw besok 20.00 bawa buku", now, emptyList()
        ) as ChatOutcome.Confirm
        assertEquals(20 * 60, h24.draft.dueTimeMinutes)
    }

    @Test
    fun `sapaan dijawab kontekstual dan jujur rule-based`() {
        val engine = ChatEngine()
        val halo = engine.handle("halo", now, emptyList()) as ChatOutcome.Answer
        assertTrue(halo.text.contains("selamat sore"))
        val siapa = engine.handle("kamu ai ya?", now, emptyList()) as ChatOutcome.Answer
        assertTrue(siapa.text.contains("rule-based"))
        assertTrue(siapa.text.contains("tanpa LLM"))
    }
}
