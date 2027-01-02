package com.example.alivetasks.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.model.isOverdueOn
import com.example.alivetasks.data.model.isScheduledOn
import com.example.alivetasks.ui.home.tasks.dayTaskOrder
import com.example.alivetasks.ui.home.tasks.queueComparator
import com.example.alivetasks.ui.library.CollectionFilter
import com.example.alivetasks.ui.library.CollectionSection
import com.example.alivetasks.ui.library.TaskGroup
import com.example.alivetasks.ui.library.taskCollectionSections
import com.example.alivetasks.ui.common.shortDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class HomeDayContent(
    val rows: List<TaskWithRelatedNames>,
    val pending: List<TaskWithRelatedNames>,
    val completed: List<TaskWithRelatedNames>,
    val overdue: List<TaskWithRelatedNames>,
    val waiting: List<TaskWithRelatedNames>,
    val essentialId: String?
) {
    // Pin the Essential scheduled for the displayed day, even when planning ahead.
    val pinnedEssentialId = rows.firstOrNull {
        TaskPriority.from(it.task.priority) == TaskPriority.Essential
    }?.task?.id
}

internal fun Task.canReorderOnHome(pinnedId: String?): Boolean = status != "Done" && id != pinnedId

internal fun homeTaskRows(
    completed: List<TaskWithRelatedNames>,
    pending: List<TaskWithRelatedNames>,
    pinnedId: String?,
    previewOrder: List<String>? = null
): List<TaskWithRelatedNames> {
    val open = if (previewOrder == null) pending else pending.sortedWith(dayTaskOrder(previewOrder))
    return (completed + open).pinHomeEssential(pinnedId)
}

internal data class HomeTaskView(
    val sections: List<CollectionSection<TaskWithRelatedNames>>,
    val labels: List<String>,
    val dateLabel: String?
)

// The unfiltered day list ends with the task rows. Summary and toolbar heights and
// the number of items before the tasks can change independently of task order.
internal fun firstOpenHomeTaskIndex(entries: List<TaskWithRelatedNames>, itemCount: Int): Int? {
    val firstOpen = entries.indexOfFirst { it.task.status != "Done" }
    if (firstOpen < 0 || itemCount < entries.size) return null
    return itemCount - entries.size + firstOpen
}

internal fun List<TaskWithRelatedNames>.pinHomeEssential(essentialId: String?): List<TaskWithRelatedNames> {
    if (essentialId == null) return this
    val index = indexOfFirst { it.task.id == essentialId }
    if (index <= 0) return this
    return listOf(this[index]) + subList(0, index) + subList(index + 1, size)
}

internal fun homeTaskView(
    tasks: List<TaskWithRelatedNames>, dayEntries: List<TaskWithRelatedNames>,
    filters: CollectionFilter, selectedDay: LocalDate, rangeEnd: LocalDate?, today: LocalDate, plan: DayPlan,
    essentialId: String?
): HomeTaskView? {
    val status = filters.selection
    val sort = filters.homeSort
    val group = filters.taskGroup
    val dateLabel = rangeEnd?.let { "${shortDate(selectedDay.toString())} – ${shortDate(it.toString())}" }
    if (status == "All" && sort == null && group == TaskGroup.None && dateLabel == null) return null

    val entries = if (rangeEnd == null) dayEntries else {
        val zone = ZoneId.systemDefault()
        val from = selectedDay.toString()
        val through = rangeEnd.toString()
        tasks.filter { entry ->
            val task = entry.task
            val start = task.dueStartDate
            (!start.isNullOrBlank() && start <= through && (task.dueEndDate ?: start) >= from) ||
                (task.status == "Done" &&
                    (task.completedAt ?: plan.completedAt(task.id).takeIf { it > 0 })?.let { completedAt ->
                        Instant.ofEpochMilli(completedAt).atZone(zone).toLocalDate() in selectedDay..rangeEnd
                    } == true)
        }.sortedWith(compareBy<TaskWithRelatedNames> { it.task.dueStartDate ?: "9999" }
            .then(dayTaskOrder(plan.order)))
    }
    val matches = when (status) {
        "Open" -> entries.filter { it.task.status != "Done" }
        "Closed" -> entries.filter { it.task.status == "Done" }
        else -> entries
    }
    val sorted = if (sort == null) matches else matches.sortedWith(queueComparator(sort))
    val pinnedId = essentialId.takeIf { today in selectedDay..(rangeEnd ?: selectedDay) }
    val pinned = sorted.firstOrNull { it.task.id == pinnedId }
    val sections = if (pinned != null && group != TaskGroup.None) {
        listOf(CollectionSection("home-essential", null, listOf(pinned))) +
            taskCollectionSections(sorted.filterNot { it.task.id == pinnedId }, group, today)
    } else {
        taskCollectionSections(sorted.pinHomeEssential(pinnedId), group, today)
    }
    val labels = listOfNotNull(status.takeUnless { it == "All" }, sort?.label,
        group.label.takeUnless { group == TaskGroup.None }, dateLabel)
    return HomeTaskView(sections, labels, dateLabel)
}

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
    val pending = remember(dayRows) { dayRows.filter { it.task.status != "Done" } }
    val selectedEssential = remember(tasks, today) {
        val date = today.toString()
        tasks.firstOrNull {
            it.task.deletedAt == null && it.task.isScheduledOn(date) &&
                TaskPriority.from(it.task.priority) ==
                TaskPriority.Essential
        }?.task?.id
    }
    val overdue = remember(tasks, today) { tasks.filter { it.task.isOverdueOn(today.toString()) } }
    val waiting = remember(backlog) { backlog.filter { it.task.status != "Done" } }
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
    return remember(dayRows, pending, completed, overdue, waiting, selectedEssential) {
        HomeDayContent(dayRows, pending, completed, overdue, waiting, selectedEssential)
    }
}
