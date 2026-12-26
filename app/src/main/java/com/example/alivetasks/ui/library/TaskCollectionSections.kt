package com.example.alivetasks.ui.library

import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.common.priorityGroupRank
import com.example.alivetasks.ui.common.shortDate
import com.example.alivetasks.ui.common.taskPriorityText
import com.example.alivetasks.util.parseLocalDateOrNull
import java.time.LocalDate

internal fun taskCollectionSections(
    matches: List<TaskWithRelatedNames>, group: TaskGroup, today: LocalDate
): List<CollectionSection<TaskWithRelatedNames>> = when (group) {
    TaskGroup.Date -> matches.groupBy { it.task.dueStartDate.orEmpty() }
        .toSortedMap(compareBy<String> { it.isBlank() }.thenBy { it })
        .map { (date, entries) ->
            val label = when {
                date.isBlank() -> "Unscheduled"
                date.substringBefore('-') == today.year.toString() -> shortDate(date)
                else -> date.parseLocalDateOrNull()?.format(CollectionGroupDateFormat) ?: date
            }
            CollectionSection(date, label, entries)
        }
    TaskGroup.Project -> matches.groupBy { it.task.projectId to it.projectName }
        .entries.sortedBy { it.key.second.orEmpty().lowercase() }
        .map { (project, entries) ->
            CollectionSection(project.first.orEmpty(), project.second ?: if (project.first == null) "Personal" else "Project", entries)
        }
    TaskGroup.Priority -> matches.groupBy { taskPriorityText(it.task.priority) }
        .entries.sortedBy { priorityGroupRank(it.key) }
        .map { (priority, entries) ->
            CollectionSection(priority, priority, entries)
        }
    TaskGroup.Status -> matches.groupBy { it.task.status }
        .entries.sortedBy { (status, _) -> status == "Done" }
        .map { (status, entries) -> CollectionSection(status, status, entries) }
    TaskGroup.None -> listOf(CollectionSection("all", null, matches))
}
