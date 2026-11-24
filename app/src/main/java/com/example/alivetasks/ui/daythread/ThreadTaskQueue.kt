package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.TaskWithRelatedNames
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal enum class QueueSort(val label: String) {
    Oldest("Oldest first"), Newest("Newest first"), Priority("Priority"), Title("Title A–Z")
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.taskQueue(
    overdue: Boolean,
    tasks: List<TaskWithRelatedNames>,
    query: String,
    search: (String) -> Unit,
    sort: QueueSort,
    changeSort: (QueueSort) -> Unit,
    project: String?,
    changeProject: (String?) -> Unit,
    priority: String?,
    changePriority: (String?) -> Unit,
    estimate: (String) -> Int?,
    visit: (String) -> Unit,
    today: LocalDate,
    schedule: (TaskWithRelatedNames, LocalDate) -> Unit
) {
    val priorities = listOf("High", "Medium", "Low")
    val projects = tasks.associate { (it.task.projectId ?: "") to (it.projectName ?: "Personal") }
    val date = DateTimeFormatter.ofPattern("dd MMM yyyy")
    val byAge = compareBy<TaskWithRelatedNames> {
        if (overdue) it.task.dueEndDate ?: it.task.dueStartDate.orEmpty() else ""
    }.thenBy { it.task.createdTime }
    val matches = tasks.filter { entry ->
        (project == null || entry.task.projectId.orEmpty() == project) &&
            (priority == null || entry.task.priority == priority) &&
            listOf(entry.task.taskName, entry.task.taskDescription.orEmpty(), entry.projectName ?: "Personal")
                .any { it.contains(query.trim(), ignoreCase = true) }
    }.sortedWith(when (sort) {
        QueueSort.Oldest -> byAge
        QueueSort.Newest -> byAge.reversed()
        QueueSort.Priority -> compareBy<TaskWithRelatedNames> {
            priorities.indexOf(it.task.priority).let { rank -> if (rank < 0) priorities.size else rank }
        }.then(byAge)
        QueueSort.Title -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.task.taskName }
    })
    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading(if (overdue) "Overdue" else "Waiting Room")
            Caption(if (overdue) "Open tasks past their scheduled date." else "Captured work waiting for a date.")
            LibrarySearch(query, search, if (overdue) "Search overdue tasks" else "Search Waiting Room")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                QueueMenu("Sort · ${sort.label}", QueueSort.entries.map { it to it.label }, sort, changeSort)
                QueueMenu(project?.let { projects[it] ?: "Project" } ?: "All projects",
                    listOf(null to "All projects") + projects.toList().sortedBy { it.second }, project, changeProject)
                QueueMenu(priority ?: "All priorities", listOf(null to "All priorities") + priorities.map { it to it },
                    priority, changePriority)
            }
            Caption("${matches.size} of ${tasks.size} tasks")
        }
    }
    if (matches.isEmpty()) item {
        Caption(if (tasks.isEmpty()) {
            if (overdue) "You’re caught up." else "Nothing waiting for a date."
        } else "No tasks match your search or filters.")
    }
    itemsIndexed(matches, key = { _, task -> task.task.id }) { index, entry ->
        val task = entry.task
        val details = if (overdue) {
            val due = task.dueEndDate ?: task.dueStartDate
            "Due ${runCatching { LocalDate.parse(due).format(date) }.getOrNull() ?: due.orEmpty()}"
        } else {
            "Captured ${Instant.ofEpochMilli(task.createdTime).atZone(ZoneId.systemDefault()).format(date)}"
        }
        Surface(color = if (index == 0) Tile else Paper, shape = RoundedCornerShape(12.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Caption(details)
                Text(task.taskName, Modifier.appHapticClickable { visit("Task/${task.id}") },
                    color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp)
                Caption(listOfNotNull(entry.projectName ?: "Personal", task.priority, estimate(task.id)?.let { "${it}m" }).joinToString(" · "))
                if (index == 0) {
                    val pickDate = LocalThemedDatePicker.current
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Command("Today", primary = true) { schedule(entry, today) }
                        Command("Choose date ↗") { pickDate(today) { schedule(entry, it) } }
                        Command("Assign ↗") { visit("Schedule/${task.id}") }
                    }
                } else {
                    Command("Schedule or assign ↗") { visit("Schedule/${task.id}") }
                }
            }
        }
        if (index != 0) HorizontalDivider(color = Tile)
    }
}

@Composable
private fun <T> QueueMenu(label: String, options: List<Pair<T, String>>, selection: T, select: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Command("$label ▾") { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Paper) {
            options.forEach { (value, name) ->
                DropdownMenuItem(
                    text = { Text(if (value == selection) "✓ $name" else name, color = Ink, fontFamily = ManropeFamily) },
                    onClick = { select(value); open = false }
                )
            }
        }
    }
}
