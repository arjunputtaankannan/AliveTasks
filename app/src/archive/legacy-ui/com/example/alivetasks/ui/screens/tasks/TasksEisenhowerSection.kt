package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import java.time.LocalDate

private data class TaskQuadrant(
    val id: Int?,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector,
    val tasks: List<TaskWithRelatedNames>,
    val addPriority: String,
    val addForToday: Boolean
)

@Composable
fun EisenhowerMatrixView(
    allTasks: List<TaskWithRelatedNames>,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onStartFocus: (TaskWithRelatedNames) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddNewTaskForPriority: (priority: String, isToday: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now().toString() }
    val quadrants = remember(allTasks, today) {
        val active = allTasks.filterNot { it.task.status.equals(UiConstants.TaskStatus.DONE, ignoreCase = true) }
        val urgent: (TaskWithRelatedNames) -> Boolean = { item ->
            val deadline = item.task.dueEndDate?.takeIf(String::isNotBlank) ?: item.task.dueStartDate
            !deadline.isNullOrBlank() && deadline <= today
        }
        val low: (TaskWithRelatedNames) -> Boolean = { item ->
            item.task.priority.equals("Low", true) || item.task.priority.equals("Nice to Do", true)
        }
        val important: (TaskWithRelatedNames) -> Boolean = { item -> !low(item) }
        val doFirst = active.filter { urgent(it) && important(it) }
        val schedule = active.filter { !urgent(it) && important(it) }
        val delegate = active.filter { urgent(it) && low(it) }
        val backlog = active.filter { !urgent(it) && low(it) }
        listOf(
            TaskQuadrant(1, "Do First", "Urgent and important", NotesTokens.HealthBehind, ModernIcons.RoundedFlame, doFirst, "High", true),
            TaskQuadrant(2, "Schedule", "Important, not urgent", NotesTokens.AccentPurple, ModernIcons.RoundedCalendar, schedule, "High", false),
            TaskQuadrant(3, "Delegate", "Urgent, lower priority", NotesTokens.PriorityMedium, ModernIcons.Zap, delegate, "Low", true),
            TaskQuadrant(4, "Backlog", "Not urgent, lower priority", NotesTokens.TextTertiary, ModernIcons.RoundedFolder, backlog, "Low", false)
        )
    }
    val activeCount = remember(allTasks) { allTasks.count { !it.task.status.equals(UiConstants.TaskStatus.DONE, ignoreCase = true) } }
    var selectedQuadrant by rememberSaveable { mutableStateOf<Int?>(null) }
    val filters = listOf<Pair<Int?, String>>(null to "All $activeCount") + quadrants.map { it.id to "${it.title} ${it.tasks.size}" }

    Column(modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = NotesTokens.Space7, bottom = NotesTokens.Space6),
            horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(filters) { (id, label) ->
                val selected = selectedQuadrant == id
                val accent = quadrants.firstOrNull { it.id == id }?.accent ?: NotesTokens.TextPrimary
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(NotesTokens.Space16)).clickable { selectedQuadrant = id },
                    shape = RoundedCornerShape(NotesTokens.Space16),
                    color = if (selected) accent.copy(alpha = .16f) else NotesTokens.Surface,
                    border = BorderStroke(1.dp, if (selected) accent.copy(alpha = .35f) else NotesTokens.Hairline)
                ) {
                    Text(
                        label,
                        modifier = Modifier.padding(horizontal = NotesTokens.Space11, vertical = NotesTokens.Space7),
                        color = if (selected) accent else NotesTokens.TextSecondary,
                        fontSize = NotesTokens.Type10,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = NotesTokens.Space3, bottom = NotesTokens.Space104),
            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space8)
        ) {
            items(quadrants.filter { selectedQuadrant == null || it.id == selectedQuadrant }, key = { "quadrant_${it.id}" }) { quadrant ->
                TaskQuadrantCard(
                    quadrant = quadrant,
                    onStatusToggle = onStatusToggle,
                    onEditTask = onEditTask,
                    onStartFocus = onStartFocus,
                    onToggleSubtask = onToggleSubtask,
                    onDeleteTask = onDeleteTask,
                    onAdd = { onAddNewTaskForPriority(quadrant.addPriority, quadrant.addForToday) }
                )
            }
        }
    }
}

@Composable
private fun TaskQuadrantCard(
    quadrant: TaskQuadrant,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onStartFocus: (TaskWithRelatedNames) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAdd: () -> Unit
) {
    val shape = RoundedCornerShape(NotesTokens.CardRadius)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = NotesTokens.Surface,
        border = BorderStroke(1.dp, quadrant.accent.copy(alpha = .24f))
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = NotesTokens.Space12, vertical = NotesTokens.Space10),
            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space7)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space9)) {
                Surface(Modifier.size(NotesTokens.Space32), color = quadrant.accent.copy(alpha = .13f), shape = RoundedCornerShape(NotesTokens.Space10)) {
                    Box(contentAlignment = Alignment.Center) { Icon(quadrant.icon, null, tint = quadrant.accent, modifier = Modifier.size(NotesTokens.Space16)) }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space1)) {
                    Text(quadrant.title, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type13, fontWeight = FontWeight.Bold)
                    Text(quadrant.subtitle, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10)
                }
                Surface(
                    shape = RoundedCornerShape(NotesTokens.Space8),
                    color = quadrant.accent.copy(alpha = .12f)
                ) {
                    Text("${quadrant.tasks.size}", color = quadrant.accent, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = NotesTokens.Space7, vertical = NotesTokens.Space4))
                }
                Surface(
                    Modifier.size(NotesTokens.Space30).clip(RoundedCornerShape(NotesTokens.Space9)).clickable(onClickLabel = "Add task to ${quadrant.title}", onClick = onAdd),
                    color = quadrant.accent.copy(alpha = .12f),
                    shape = RoundedCornerShape(NotesTokens.Space9)
                ) {
                    Box(contentAlignment = Alignment.Center) { Icon(ModernIcons.RoundedPlus, "Add task", tint = quadrant.accent, modifier = Modifier.size(NotesTokens.Space16)) }
                }
            }

            if (quadrant.tasks.isEmpty()) {
                Text(
                    "No tasks in this group",
                    color = NotesTokens.TextTertiary,
                    fontSize = NotesTokens.Type11,
                    modifier = Modifier.fillMaxWidth().padding(start = NotesTokens.Space40, top = NotesTokens.Space3, bottom = NotesTokens.Space3)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(NotesTokens.Space5)) {
                    quadrant.tasks.forEach { item ->
                        TasksTabCard(
                            item = item,
                            onStatusToggle = onStatusToggle,
                            onOpen = { onEditTask(item) },
                            onStartFocus = onStartFocus,
                            onToggleSubtask = onToggleSubtask,
                            onDelete = onDeleteTask
                        )
                    }
                }
            }
        }
    }
}
