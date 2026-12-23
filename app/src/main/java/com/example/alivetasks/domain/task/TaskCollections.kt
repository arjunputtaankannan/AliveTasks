package com.example.alivetasks.domain.task

import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.model.isScheduledOn
import com.example.alivetasks.util.DateUtils
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class GroupByOption { NONE, DATE, PROJECT, STATUS, PRIORITY }

data class TaskFilter(
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val status: String? = null,
    val priority: String? = null,
    val projectId: String? = null
)

/** Pure task collection rules shared by screen state holders. Dates are ISO-8601 strings. */
object TaskCollections {
    fun filterAndGroup(
        tasks: List<TaskWithRelatedNames>,
        filter: TaskFilter,
        groupBy: GroupByOption
    ): Map<String, List<TaskWithRelatedNames>> {
        val filtered = tasks.filter { item ->
            val task = item.task
            val start = DateUtils.parseUTCStringToMillis(task.dueStartDate)
            val end = DateUtils.parseUTCStringToMillis(task.dueEndDate)
            val matchesDate = when {
                filter.startDateMillis != null && filter.endDateMillis != null ->
                    (start != null && start >= filter.startDateMillis && start <= filter.endDateMillis) ||
                        (end != null && end >= filter.startDateMillis && end <= filter.endDateMillis) ||
                        (start != null && end != null && start < filter.startDateMillis && end > filter.endDateMillis)
                filter.startDateMillis != null ->
                    (start != null && start >= filter.startDateMillis) || (end != null && end >= filter.startDateMillis)
                filter.endDateMillis != null ->
                    (start != null && start <= filter.endDateMillis) || (end != null && end <= filter.endDateMillis)
                else -> true
            }
            matchesDate && (filter.status == null || task.status == filter.status) &&
                (filter.priority == null || task.priority == filter.priority) &&
                (filter.projectId == null || task.projectId == filter.projectId)
        }
        val newestFirst: (List<TaskWithRelatedNames>) -> List<TaskWithRelatedNames> =
            { entries -> entries.sortedByDescending { it.task.createdTime } }
        return when (groupBy) {
            GroupByOption.NONE -> mapOf("All Tasks" to newestFirst(filtered))
            GroupByOption.DATE -> filtered.groupBy {
                DateUtils.formatMillisToDisplayDate(DateUtils.parseUTCStringToMillis(it.task.dueStartDate))
            }.mapValues { newestFirst(it.value) }.toSortedMap(compareByDescending(::dateSortKey))
            GroupByOption.PROJECT -> filtered.groupBy { it.projectName ?: "No Project" }
                .mapValues { newestFirst(it.value) }.toSortedMap()
            GroupByOption.STATUS -> filtered.groupBy { it.task.status }
                .mapValues { newestFirst(it.value) }.toSortedMap()
            GroupByOption.PRIORITY -> filtered.groupBy { it.task.priority }
                .mapValues { newestFirst(it.value) }.toSortedMap()
        }
    }

    private fun dateSortKey(displayDate: String): Long = if (displayDate == "Not set") {
        Long.MIN_VALUE
    } else {
        val parser = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).apply { timeZone = TimeZone.getDefault() }
        try { parser.parse(displayDate)?.time ?: Long.MIN_VALUE } catch (_: ParseException) { Long.MIN_VALUE }
    }

    fun dueBefore(tasks: List<TaskWithRelatedNames>, today: String): List<TaskWithRelatedNames> =
        tasks.filter { item ->
            val start = item.task.dueStartDate
            val end = item.task.dueEndDate
            !start.isNullOrBlank() && if (!end.isNullOrBlank()) end < today else start < today
        }.sortedBy { it.task.dueStartDate }

    fun scheduledFor(tasks: List<TaskWithRelatedNames>, date: String): List<TaskWithRelatedNames> =
        tasks.filter { it.task.isScheduledOn(date) }.sortedBy { it.task.dueStartDate }

    fun upcoming(tasks: List<TaskWithRelatedNames>, today: String): List<TaskWithRelatedNames> =
        tasks.filter { !it.task.dueStartDate.isNullOrBlank() && it.task.dueStartDate!! > today }
            .sortedBy { it.task.dueStartDate }

    fun withoutDate(tasks: List<TaskWithRelatedNames>): List<TaskWithRelatedNames> =
        tasks.filter { it.task.dueStartDate.isNullOrBlank() }

    fun overdue(tasks: List<TaskWithRelatedNames>, today: String): List<TaskWithRelatedNames> =
        tasks.filter {
            it.task.status != "Done" && !it.task.dueStartDate.isNullOrBlank() && it.task.dueStartDate!! < today
        }

    fun overcrossed(tasks: List<TaskWithRelatedNames>): List<TaskWithRelatedNames> =
        tasks.filter { it.task.status != "Done" && it.task.rescheduleCount >= 3 }
            .sortedByDescending { it.task.rescheduleCount }

    fun essentialFor(tasks: List<TaskWithRelatedNames>, date: String): TaskWithRelatedNames? =
        tasks.firstOrNull {
            it.task.isScheduledOn(date) && TaskPriority.from(it.task.priority) == TaskPriority.Essential
        }
}
