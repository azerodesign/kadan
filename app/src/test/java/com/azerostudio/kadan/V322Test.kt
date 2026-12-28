package com.azerostudio.kadan

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.data.NoteAttachment
import com.azerostudio.kadan.data.attachmentList
import com.azerostudio.kadan.data.encodeAttachments
import com.azerostudio.kadan.data.parseAttachments
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ui.MilestoneState
import com.azerostudio.kadan.ui.StreakPrefs
import com.azerostudio.kadan.ui.StreakZone
import com.azerostudio.kadan.ui.activityCounts
import com.azerostudio.kadan.ui.heatLevel
import com.azerostudio.kadan.ui.heatmapWeeks
import com.azerostudio.kadan.ui.milestoneState
import com.azerostudio.kadan.ui.notes.KnoteBackup
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Tes v3.2.2: heatmap data asli, milestone, lampiran, backup, migrasi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V322Test {

    private val today: LocalDate = LocalDate.of(2026, 12, 28) // Senin

    private fun taskCompletedOn(date: LocalDate, id: Long): Task {
        val at = date.atTime(10, 0).atZone(StreakZone).toInstant().toEpochMilli()
        return Task(
            id = id, title = "tugas $id", category = "PR",
            dueDate = date.toEpochDay(), isDone = true, completedAt = at
        )
    }

    @Test
    fun heatmapWeeksAreMondayColumnsEndingThisWeek() {
        val weeks = heatmapWeeks(today, 12)
        assertEquals(12, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        assertTrue(weeks.all { it.first().dayOfWeek == DayOfWeek.MONDAY })
        assertEquals(today, weeks.last().first())
        assertEquals(today.plusDays(6), weeks.last().last())
        assertEquals(53, heatmapWeeks(today, 53).size)
    }

    @Test
    fun activityCountsUseRealCompletionsAndLedgerFloor() {
        val tasks = listOf(
            taskCompletedOn(today, 1),
            taskCompletedOn(today, 2),
            taskCompletedOn(today.minusDays(1), 3)
        )
        val prefs = StreakPrefs(
            ledgerDays = setOf(today.toEpochDay(), today.minusDays(5).toEpochDay())
        )
        val counts = activityCounts(tasks, prefs)
        assertEquals(2, counts[today.toEpochDay()])
        assertEquals(1, counts[today.minusDays(1).toEpochDay()])
        // Hari ledger tanpa tugas tersisa: minimal 1, tidak dikarang.
        assertEquals(1, counts[today.minusDays(5).toEpochDay()])
        assertEquals(0, heatLevel(0))
        assertEquals(1, heatLevel(1))
        assertEquals(2, heatLevel(2))
        assertEquals(3, heatLevel(4))
        assertEquals(4, heatLevel(9))
    }

    @Test
    fun milestoneStates() {
        assertEquals(MilestoneState.ACHIEVED, milestoneState(7, current = 9, best = 9))
        assertEquals(MilestoneState.CURRENT, milestoneState(14, current = 9, best = 9))
        assertEquals(MilestoneState.LOCKED, milestoneState(30, current = 9, best = 9))
        // Rekor lama tetap pencapaian walau streak sekarang putus.
        assertEquals(MilestoneState.ACHIEVED, milestoneState(30, current = 0, best = 41))
    }

    @Test
    fun attachmentsRoundTripAndLegacyImagePath() {
        val list = listOf(
            NoteAttachment("a.jpg"),
            NoteAttachment("b.jpg", half = true)
        )
        assertEquals(list, parseAttachments(encodeAttachments(list)))
        val legacy = Note(title = "lama", imagePath = "cover.jpg")
        assertEquals(listOf(NoteAttachment("cover.jpg")), legacy.attachmentList())
        val migrated = legacy.copy(attachments = "x.jpg,y.jpg:half")
        assertEquals(2, migrated.attachmentList().size)
        assertTrue(migrated.attachmentList()[1].half)
    }

    @Test
    fun knoteBackupRoundTripWithImages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(context.filesDir, "knote_images").apply { mkdirs() }
        File(dir, "lampiran-test.jpg").writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        val notes = listOf(
            Note(
                id = 7, title = "Catatan backup", body = "isi **penting** #tag",
                pinned = true, label = "Pribadi",
                imagePath = "lampiran-test.jpg",
                attachments = "lampiran-test.jpg"
            ),
            Note(id = 8, title = "Tanpa gambar", body = "polos")
        )
        val out = ByteArrayOutputStream()
        KnoteBackup.write(context, notes, out)
        File(dir, "lampiran-test.jpg").delete()
        val restored = KnoteBackup.read(
            context, ByteArrayInputStream(out.toByteArray())
        )
        assertEquals(2, restored.size)
        assertEquals("Catatan backup", restored[0].title)
        assertEquals("isi **penting** #tag", restored[0].body)
        assertEquals("lampiran-test.jpg", restored[0].attachments)
        assertTrue(File(dir, "lampiran-test.jpg").exists())
        assertEquals(
            listOf<Byte>(1, 2, 3, 4, 5),
            File(dir, "lampiran-test.jpg").readBytes().toList()
        )
    }

    @Test
    fun migration7to8AddsAttachmentsKeepingRows() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "title TEXT NOT NULL, body TEXT NOT NULL, pinned INTEGER NOT NULL, " +
                            "createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, " +
                            "colorIndex INTEGER NOT NULL, label TEXT NOT NULL, icon TEXT NOT NULL, " +
                            "archived INTEGER NOT NULL, trashedAt INTEGER NOT NULL, " +
                            "reminderAt INTEGER NOT NULL, imagePath TEXT NOT NULL)"
                    )
                    db.execSQL(
                        "INSERT INTO notes VALUES (1, 'Knote lama', 'isi', 1, 1, 2, " +
                            "-1, '', '', 0, 0, 0, 'cover.jpg')"
                    )
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int
                ) = Unit
            })
            .build()
        val db = FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
        KadanDatabase.MIGRATION_7_8.migrate(db)
        db.query("SELECT title, imagePath, attachments FROM notes").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Knote lama", cursor.getString(0))
            assertEquals("cover.jpg", cursor.getString(1))
            assertEquals("", cursor.getString(2))
        }
        db.close()
    }
}
