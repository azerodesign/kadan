package com.azerostudio.kadan

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ui.StreakDayState
import com.azerostudio.kadan.ui.StreakPreferences
import com.azerostudio.kadan.ui.StreakPrefs
import com.azerostudio.kadan.ui.StreakZone
import com.azerostudio.kadan.ui.computeStreak
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Harness streak ledger (v2.0.13): hari yang sudah tercatat di ledger
 * tidak boleh hilang walau tugasnya dihapus. Ini regresi yang dulu
 * kejadian beneran, jadi dikunci di sini.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StreakLedgerTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 23)

    private fun epoch(offsetDays: Long): Long = today.plusDays(offsetDays).toEpochDay()

    private fun taskCompletedOn(offsetDays: Long): Task {
        val at = today.plusDays(offsetDays).atTime(10, 0)
            .atZone(StreakZone).toInstant().toEpochMilli()
        return Task(
            title = "tugas",
            category = "PR",
            dueDate = at,
            isDone = true,
            completedAt = at
        )
    }

    @Test
    fun ledgerDaysSurviveTaskDeletion() {
        // Semua tugas sudah dihapus, ledger masih menyimpan 3 hari.
        val prefs = StreakPrefs(ledgerDays = setOf(epoch(-2), epoch(-1), epoch(0)))
        val info = computeStreak(tasks = emptyList(), prefs = prefs, today = today)
        assertEquals(3, info.current)
        assertEquals(3, info.best)
        assertTrue(info.todayRecorded)
    }

    @Test
    fun ledgerAndTaskDaysAreUnioned() {
        val prefs = StreakPrefs(ledgerDays = setOf(epoch(-2)))
        val tasks = listOf(taskCompletedOn(-1), taskCompletedOn(0))
        val info = computeStreak(tasks = tasks, prefs = prefs, today = today)
        assertEquals(3, info.current)
        assertEquals(1, info.doneToday)
    }

    @Test
    fun todayPendingDoesNotBreakYesterdayStreak() {
        val prefs = StreakPrefs(ledgerDays = setOf(epoch(-2), epoch(-1)))
        val info = computeStreak(tasks = emptyList(), prefs = prefs, today = today)
        assertEquals(2, info.current)
        assertEquals(StreakDayState.TODAY_PENDING, info.last7.last().second)
    }

    @Test
    fun gapBreaksCurrentButKeepsBest() {
        val prefs = StreakPrefs(ledgerDays = setOf(epoch(-4), epoch(-3), epoch(-2)))
        val info = computeStreak(tasks = emptyList(), prefs = prefs, today = today)
        assertEquals(0, info.current)
        assertEquals(3, info.best)
    }

    @Test
    fun recordCompletionWritesTodayToLedgerAndSyncKeepsIt() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StreakPreferences.recordCompletion(context)
        val afterRecord = StreakPreferences.flow(context).first()
        val todayEpoch = LocalDate.now(StreakZone).toEpochDay()
        assertTrue(
            "ledger harus memuat hari ini, isinya: ${afterRecord.ledgerDays}",
            todayEpoch in afterRecord.ledgerDays
        )
        // Sync tanpa tugas sama sekali (semua tugas dihapus) tidak
        // boleh memangkas ledger.
        StreakPreferences.sync(context, emptyList())
        val afterSync = StreakPreferences.flow(context).first()
        assertTrue(todayEpoch in afterSync.ledgerDays)
        val info = computeStreak(emptyList(), afterSync)
        assertTrue("streak hari ini harus tercatat", info.todayRecorded)
        assertTrue(info.current >= 1)
    }
}
