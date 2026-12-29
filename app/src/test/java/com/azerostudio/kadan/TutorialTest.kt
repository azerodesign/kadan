package com.azerostudio.kadan

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ui.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TutorialTest {
    @Test fun historyNotRoutesDeterminesChecklist() {
        val task = Task(title = "Tes", category = "Kadan", dueDate = 0L)
        assertEquals(0, firstActionBits(emptyList(), false, false, false))
        assertEquals(1, firstActionBits(listOf(task), false, false, false))
        assertEquals(5, firstActionBits(emptyList(), false, true, false))
        assertEquals(3, firstActionBits(listOf(task.copy(dueTimeMinutes = 0)), false, false, false))
        assertEquals(31, firstActionBits(listOf(task.copy(isDone = true, dueTimeMinutes = 720)), true, false, true))
    }

    @Test fun completionSkipAndReplayAreIndependent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("kadan_tutorials", 0)
        Tour.entries.forEach { tour ->
            val tutor = Tutor(prefs)
            tutor.open(tour)
            assertEquals(tour, tutor.tour)
            tutor.dismiss("skip")
            tutor.open(tour)
            assertNull(tutor.tour)
            tutor.open(tour, replay = true)
            tutor.move(1)
            tutor.move(-1)
            assertEquals(0, tutor.index)
            tour.steps.forEach { step ->
                assertEquals(step.anchor, tutor.anchor)
                tutor.move(1)
            }
            assertNull(tutor.tour)
            assertEquals("done", prefs.getString(tour.name, null))
            val restarted = Tutor(prefs)
            restarted.open(tour)
            assertNull(restarted.tour)
        }
    }
}
