package com.azerostudio.kadan

import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ui.TaskAgenda
import com.azerostudio.kadan.ui.orderTasks
import org.junit.Assert.*
import org.junit.Test

class TaskAgendaTest {
    private fun task(id: Long, day: Long, minute: Int? = null) =
        Task(id, "Task $id", "Work", dueDate = day, dueTimeMinutes = minute)
    private fun agenda(vararg tasks: Task) = TaskAgenda(tasks.toList(), 10) {
        !it.isDone && (it.dueDate < 10 || it.dueDate == 10L && (it.dueTimeMinutes ?: 1440) < 600)
    }

    @Test fun futureOnlyDoesNotFillTodayOrRepeatNextCard() {
        val first = task(2, 11, 840)
        val agenda = agenda(task(1, 16), first, first, task(3, 11, 720).copy(isDone = true))
        assertTrue(agenda.scheduledToday.isEmpty())
        assertEquals(first, agenda.next)
        assertEquals(listOf(1L), agenda.remainingUpcoming.map { it.id })
    }

    @Test fun pastAndRecurringRemainSeparateFromTodaysNext() {
        val next = task(5, 10, 600).copy(isRecurring = true)
        val a = agenda(task(3, 10), task(2, 10, 599), task(4, 10, 601), task(1, 9), next)
        assertEquals(listOf(1L,2L), a.late.map { it.id })
        assertEquals(4, a.scheduledToday.size)
        assertEquals(next, a.next)
        assertEquals(listOf(4L,3L), a.remainingToday.map { it.id })
        assertNull(agenda(task(1,9), task(2,10).copy(isDone = true)).next)
    }

    @Test fun priorityIsExplicitAndCompletedStayLast() {
        val items = listOf(task(1, 12).copy(priority = 2), task(2, 11), task(3, 8).copy(isDone = true))
        assertEquals(listOf(2L,1L,3L), orderTasks(items).map { it.id })
        assertEquals(listOf(1L,2L,3L), orderTasks(items,true).map { it.id })
    }
}
