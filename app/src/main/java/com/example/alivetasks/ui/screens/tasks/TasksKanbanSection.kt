package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme
import java.time.LocalDate

@Composable
fun KanbanContentView(
    allTasks: List<TaskWithRelatedNames>,
    onStatusChange: (taskId: String, newStatus: String) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddNewTaskInStatus: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val notStartedTasks = remember(allTasks) {
        allTasks.filter { it.task.status == UiConstants.TaskStatus.NOT_STARTED || (it.task.status != UiConstants.TaskStatus.IN_PROGRESS && it.task.status != UiConstants.TaskStatus.DONE) }
    }
    val inProgressTasks = remember(allTasks) {
        allTasks.filter { it.task.status == UiConstants.TaskStatus.IN_PROGRESS }
    }
    val completedTasks = remember(allTasks) {
        allTasks.filter { it.task.status == UiConstants.TaskStatus.DONE }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .horizontalScroll(rememberScrollState())
            .padding(top = 4.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Column 1: Not started
        KanbanColumn(
            title = "Not started",
            badgeColor = MaterialTheme.colorScheme.surfaceVariant,
            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
            tasks = notStartedTasks,
            onAddTask = { onAddNewTaskInStatus("Not started") },
            onMoveTask = onStatusChange,
            onEditTask = onEditTask
        )

        // Column 2: In progress
        KanbanColumn(
            title = "In progress",
            badgeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            textColor = MaterialTheme.colorScheme.primary,
            tasks = inProgressTasks,
            onAddTask = { onAddNewTaskInStatus("In progress") },
            onMoveTask = onStatusChange,
            onEditTask = onEditTask
        )

        // Column 3: Completed
        KanbanColumn(
            title = "Completed",
            badgeColor = Color(0xFF10B981).copy(alpha = 0.18f),
            textColor = Color(0xFF10B981),
            tasks = completedTasks,
            onAddTask = { onAddNewTaskInStatus("Done") },
            onMoveTask = onStatusChange,
            onEditTask = onEditTask
        )
    }
}

@Composable
fun KanbanColumn(
    title: String,
    badgeColor: Color,
    textColor: Color,
    tasks: List<TaskWithRelatedNames>,
    onAddTask: () -> Unit,
    onMoveTask: (taskId: String, newStatus: String) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier
            .width(280.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
        border = colors.cardBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            // Column Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor
                        )
                        Text(
                            text = "${tasks.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor.copy(alpha = 0.7f)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colors.cardSurfaceSubtle,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAddTask)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ModernIcons.RoundedPlus,
                            contentDescription = "Add task to $title",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Task cards list
            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tasks",
                        fontSize = 12.sp,
                        color = colors.textMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(tasks, key = { it.task.id }) { taskWithProject ->
                        KanbanTaskCard(
                            taskWithProject = taskWithProject,
                            currentColumn = title,
                            onMoveTask = onMoveTask,
                            onClick = { onEditTask(taskWithProject) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KanbanTaskCard(
    taskWithProject: TaskWithRelatedNames,
    currentColumn: String,
    onMoveTask: (taskId: String, newStatus: String) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val task = taskWithProject.task
    val isDone = currentColumn == "Completed" || task.status == UiConstants.TaskStatus.DONE
    val todayStr = remember { LocalDate.now().toString() }
    val isOverdue = !isDone && !task.dueStartDate.isNullOrBlank() && task.dueStartDate < todayStr

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = colors.cardBorder,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Task Title
            Text(
                text = task.taskName,
                fontSize = 13.sp,
                fontWeight = if (isDone) FontWeight.Normal else FontWeight.SemiBold,
                color = if (isDone) colors.textMuted else colors.textPrimary,
                textDecoration = if (isDone) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Chips: Priority, Due Date, Project, Subtasks
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Priority Chip
                val (prioColor, prioBg) = when (task.priority.lowercase()) {
                    "high" -> Pair(Color(0xFFEF4444), Color(0xFFEF4444).copy(alpha = 0.15f))
                    "medium" -> Pair(Color(0xFFF59E0B), Color(0xFFF59E0B).copy(alpha = 0.15f))
                    else -> Pair(Color(0xFF3B82F6), Color(0xFF3B82F6).copy(alpha = 0.15f))
                }
                Surface(
                    shape = CircleShape,
                    color = prioBg
                ) {
                    Text(
                        text = task.priority,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = prioColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                // Due Date Chip
                if (!task.dueStartDate.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = if (isOverdue) Color(0xFFEF4444).copy(alpha = 0.12f) else colors.cardSurfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedCalendar,
                                contentDescription = null,
                                tint = if (isOverdue) Color(0xFFEF4444) else colors.textMuted,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = task.dueStartDate,
                                fontSize = 10.sp,
                                color = if (isOverdue) Color(0xFFEF4444) else colors.textSecondary
                            )
                        }
                    }
                }

                // Project Chip
                if (!taskWithProject.projectName.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = colors.cardSurfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedFolder,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = taskWithProject.projectName,
                                fontSize = 10.sp,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Recurrence Chip
                val repeatLabel = com.example.alivetasks.util.RecurrenceHelper.getShortLabel(task.recurrenceRule)
                if (repeatLabel != null) {
                    Surface(
                        shape = CircleShape,
                        color = colors.cardSurfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedRepeat,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = repeatLabel,
                                fontSize = 10.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                // Subtasks indicator
                if (task.totalSubtasksCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = colors.cardSurfaceSubtle
                    ) {
                        Text(
                            text = "${task.completedSubtasksCount}/${task.totalSubtasksCount} subtasks",
                            fontSize = 10.sp,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Quick Move Transition Buttons
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (currentColumn) {
                    "Not started" -> {
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMoveTask(task.id, "In progress") }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text("Start", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                Icon(ModernIcons.ChevronRight, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(11.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.actionPillBackground,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMoveTask(task.id, UiConstants.TaskStatus.DONE) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(ModernIcons.Check, contentDescription = null, tint = colors.actionPillContent, modifier = Modifier.size(11.dp))
                                Text("Done", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.actionPillContent)
                            }
                        }
                    }
                    "In progress" -> {
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMoveTask(task.id, UiConstants.TaskStatus.NOT_STARTED) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(ModernIcons.ChevronLeft, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(11.dp))
                                Text("To Do", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.actionPillBackground,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMoveTask(task.id, UiConstants.TaskStatus.DONE) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(ModernIcons.Check, contentDescription = null, tint = colors.actionPillContent, modifier = Modifier.size(11.dp))
                                Text("Done", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.actionPillContent)
                            }
                        }
                    }
                    "Completed" -> {
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMoveTask(task.id, "In progress") }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(ModernIcons.ChevronLeft, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(11.dp))
                                Text("Reopen", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
