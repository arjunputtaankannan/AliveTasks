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
    val trimmedQuery = query.trim()
    val matches = tasks.asSequence().filter { entry ->
        (project == null || entry.task.projectId.orEmpty() == project) &&
            (priority == null || entry.task.priority == priority) &&
            (entry.task.taskName.contains(trimmedQuery, ignoreCase = true) ||
                entry.task.taskDescription.orEmpty().contains(trimmedQuery, ignoreCase = true) ||
                (entry.projectName ?: "Personal").contains(trimmedQuery, ignoreCase = true))
    }.sortedWith(when (sort) {
        QueueSort.Oldest -> byAge
        QueueSort.Newest -> byAge.reversed()
        QueueSort.Priority -> compareBy<TaskWithRelatedNames> {
            priorities.indexOf(it.task.priority).let { rank -> if (rank < 0) priorities.size else rank }
        }.then(byAge)
        QueueSort.Title -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.task.taskName }
    }).toList()
    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading(if (overdue) "Overdue" else "Inbox")
            Caption(if (overdue) "Open tasks past their scheduled date." else "Captured work waiting for a date.")
            LibrarySearch(query, search, if (overdue) "Search overdue tasks" else "Search Inbox")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                QueueMenu("Sort", QueueSort.entries.map { it to it.label }, sort, changeSort, Modifier.weight(1f))
                QueueMenu(if (project == null) "All projects" else "Project ✓",
                    listOf(null to "All projects") + projects.toList().sortedBy { it.second }, project, changeProject, Modifier.weight(1.35f))
                QueueMenu(priority ?: "Priority", listOf(null to "All priorities") + priorities.map { it to it },
                    priority, changePriority, Modifier.weight(1f))
            }
            Caption("${matches.size} of ${tasks.size} tasks")
        }
    }
    if (matches.isEmpty()) item {
        Caption(if (tasks.isEmpty()) {
            if (overdue) "You’re caught up." else "Nothing waiting for a date."
        } else "No tasks match your search or filters.")
    }
    itemsIndexed(matches, key = { _, task -> task.task.id }, contentType = { _, _ -> "queue-task" }) { index, entry ->
        val task = entry.task
        val captured = Instant.ofEpochMilli(task.createdTime).atZone(ZoneId.systemDefault()).toLocalDate()
        val due = runCatching { LocalDate.parse(task.dueEndDate ?: task.dueStartDate) }.getOrNull()
        val ageDate = if (overdue) due else captured
        val days = ageDate?.let { java.time.temporal.ChronoUnit.DAYS.between(it, today).coerceAtLeast(0) }
        val age = days?.let { if (overdue) "${it}d overdue" else if (it == 0L) "Added today" else "${it}d waiting" }
        val details = if (overdue) "Due ${due?.format(date) ?: "—"}" else "Captured ${captured.format(date)}"
        Surface(color = if (index == 0) Tile else Paper, shape = RoundedCornerShape(12.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Caption(details)
                    age?.let {
                        Surface(color = if (index == 0) Paper else Tile, shape = RoundedCornerShape(12.dp)) {
                            Text(it, Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = if (overdue) MaterialTheme.colorScheme.error else Accent,
                                fontFamily = PlexMonoFamily, fontSize = 11.sp)
                        }
                    }
                }
                Text(task.taskName, Modifier.appHapticClickable { visit("Task/${task.id}") },
                    color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp)
                Caption(listOfNotNull(entry.projectName ?: "Personal", task.priority, estimate(task.id)?.let { "${it}m" }).joinToString(" · "))
                val pickDate = LocalThemedDatePicker.current
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Command("Today", primary = true) { schedule(entry, today) }
                    Command("Choose date ↗") { pickDate(today) { schedule(entry, it) } }
                    Command("Assign ↗") { visit("Schedule/${task.id}") }
                }
            }
        }
        if (index != 0) HorizontalDivider(color = Tile)
    }
}

@Composable
private fun <T> QueueMenu(label: String, options: List<Pair<T, String>>, selection: T, select: (T) -> Unit, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Surface(
            Modifier.fillMaxWidth().appHapticClickable { open = true },
            color = Tile, shape = RoundedCornerShape(8.dp)
        ) {
            Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 3.dp),
                contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text("$label ▾", color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
        ThreadDropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Paper) {
            options.forEach { (value, name) ->
                DropdownMenuItem(
                    text = { Text(name, color = Ink, fontFamily = ManropeFamily) },
                    trailingIcon = if (value == selection) ({ CompletionTick(tint = Ink) }) else null,
                    onClick = { select(value); open = false }
                )
            }
        }
    }
}
