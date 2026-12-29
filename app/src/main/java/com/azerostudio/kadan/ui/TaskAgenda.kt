package com.azerostudio.kadan.ui

import com.azerostudio.kadan.data.Task

internal fun orderTasks(tasks: List<Task>, priorityFirst: Boolean = false): List<Task> {
    val chronological = compareBy<Task> { it.dueDate }
        .thenBy { it.dueTimeMinutes ?: Int.MAX_VALUE }
        .thenByDescending { it.priority }.thenBy { it.id }
    val order = if (priorityFirst) compareByDescending<Task> { it.priority }.then(chronological)
        else chronological
    return tasks.distinctBy { it.id }.sortedWith(compareBy<Task> { it.isDone }.then(order))
}

internal class TaskAgenda(tasks: List<Task>, day: Long, overdue: (Task) -> Boolean) {
    private val ordered = orderTasks(tasks)
    val scheduledToday = ordered.filter { it.dueDate == day }
    val late = ordered.filter { !it.isDone && overdue(it) }
    val today = scheduledToday.filterNot(overdue)
    val upcoming = ordered.filter { !it.isDone && it.dueDate > day }
    val next = today.firstOrNull { !it.isDone } ?: upcoming.firstOrNull()
    val remainingToday = today.filterNot { it.id == next?.id }
    val remainingUpcoming = upcoming.filterNot { it.id == next?.id }
}
