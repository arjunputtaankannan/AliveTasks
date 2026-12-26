package com.example.alivetasks.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.model.isOverdueOn
import com.example.alivetasks.data.model.isScheduledOn
import com.example.alivetasks.ui.home.tasks.dayTaskOrder
import java.time.LocalDate

internal data class HomeDayContent(
    val rows: List<TaskWithRelatedNames>,
    val pending: List<TaskWithRelatedNames>,
    val completed: List<TaskWithRelatedNames>,
    val overdue: List<TaskWithRelatedNames>,
    val waiting: List<TaskWithRelatedNames>,
    val essentialId: String?
)

@Composable
internal fun rememberHomeDayContent(
    tasks: List<TaskWithRelatedNames>,
    backlog: List<TaskWithRelatedNames>,
    selectedDay: LocalDate,
    today: LocalDate,
    plan: DayPlan
): HomeDayContent {
    val dayRows = remember(tasks, selectedDay, plan.order) {
        val dayText = selectedDay.toString()
        tasks.filter { item ->
            val start = item.task.dueStartDate
            val end = item.task.dueEndDate ?: start
            !start.isNullOrBlank() && start <= dayText && !end.isNullOrBlank() && dayText <= end
        }.sortedWith(dayTaskOrder(plan.order))
    }
    val pending = dayRows.filter { it.task.status != "Done" }
    val selectedEssential = remember(tasks, today) {
        val date = today.toString()
        tasks.firstOrNull {
            it.task.deletedAt == null && it.task.isScheduledOn(date) &&
                TaskPriority.from(it.task.priority) ==
                TaskPriority.Essential
        }?.task?.id
    }
    val overdue = remember(tasks, today) { tasks.filter { it.task.isOverdueOn(today.toString()) } }
    val waiting = backlog.filter { it.task.status != "Done" }
    val completed = remember(tasks, dayRows, selectedDay) {
        val scheduled = dayRows.mapTo(mutableSetOf()) { it.task.id }
        tasks.filter { item ->
            val task = item.task
            if (task.status != "Done") return@filter false
            // Keep scheduled tasks in this day's Done Trail when completed on a different day.
            task.id in scheduled ||
                (task.completedAt ?: plan.completedAt(task.id).takeIf { it > 0 })?.let { completedAt ->
                    java.time.Instant.ofEpochMilli(completedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == selectedDay
                } == true
        }.sortedBy { it.task.completedAt ?: plan.completedAt(it.task.id) }
    }
    return HomeDayContent(dayRows, pending, completed, overdue, waiting, selectedEssential)
}
