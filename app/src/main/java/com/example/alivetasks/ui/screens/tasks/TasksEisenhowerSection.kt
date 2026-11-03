package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.TaskCardItem
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme
import java.time.LocalDate

@Composable
fun EisenhowerMatrixView(
    allTasks: List<TaskWithRelatedNames>,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onStartFocus: (TaskWithRelatedNames) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onAddNewTaskForPriority: (priority: String, isToday: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayStr = remember { LocalDate.now().toString() }
    val activeTasks = remember(allTasks) { allTasks.filter { it.task.status != UiConstants.TaskStatus.DONE } }

    // Q1: Do First (Urgent & Important)
    val q1Tasks = remember(activeTasks, todayStr) {
        activeTasks.filter {
            it.task.priority.equals("High", ignoreCase = true) &&
                    (!it.task.dueStartDate.isNullOrBlank() && it.task.dueStartDate <= todayStr)
        }
    }

    // Q2: Schedule (Important, Not Urgent)
    val q2Tasks = remember(activeTasks, todayStr) {
        activeTasks.filter {
            (it.task.priority.equals("High", ignoreCase = true) && (it.task.dueStartDate.isNullOrBlank() || it.task.dueStartDate > todayStr)) ||
                    (it.task.priority.equals("Medium", ignoreCase = true) && (it.task.dueStartDate.isNullOrBlank() || it.task.dueStartDate > todayStr))
        }
    }

    // Q3: Delegate / Quick (Urgent, Not Important)
    val q3Tasks = remember(activeTasks, todayStr) {
        activeTasks.filter {
            it.task.priority.equals("Low", ignoreCase = true) &&
                    (!it.task.dueStartDate.isNullOrBlank() && it.task.dueStartDate <= todayStr)
        }
    }

    // Q4: Backlog / Don't Do (Not Urgent, Not Important)
    val q4Tasks = remember(activeTasks, todayStr) {
        activeTasks.filter {
            it.task.priority.equals("Low", ignoreCase = true) &&
                    (it.task.dueStartDate.isNullOrBlank() || it.task.dueStartDate > todayStr)
        }
    }

    var selectedQuadrantFilter by remember { mutableStateOf<Int?>(null) }
    val colors = AppTheme.colors

    data class QuadrantMeta(val idx: Int?, val label: String, val count: Int, val accent: Color?, val icon: ImageVector? = null)
    val quadrantFilters = listOf(
        QuadrantMeta(null, "All", activeTasks.size, null, null),
        QuadrantMeta(1, "Do First", q1Tasks.size, Color(0xFFEF4444), ModernIcons.RoundedFlame),
        QuadrantMeta(2, "Schedule", q2Tasks.size, Color(0xFF6366F1), ModernIcons.RoundedCalendar),
        QuadrantMeta(3, "Delegate", q3Tasks.size, Color(0xFFF59E0B), ModernIcons.Zap),
        QuadrantMeta(4, "Backlog", q4Tasks.size, Color(0xFF64748B), ModernIcons.RoundedFolder)
    )

    Column(modifier = modifier.fillMaxSize()) {
        // Horizontal quadrant switcher bar
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(quadrantFilters) { meta ->
                val isSelected = selectedQuadrantFilter == meta.idx
                val pillBorder = if (isSelected)
                    BorderStroke(1.dp, meta.accent?.copy(alpha = 0.5f) ?: Color.Transparent)
                else
                    colors.secondaryPillBorder
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) (meta.accent?.copy(alpha = 0.2f) ?: colors.actionPillBackground) else colors.secondaryPillBackground,
                    border = pillBorder,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            selectedQuadrantFilter = if (isSelected && meta.idx != null) null else meta.idx
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (meta.icon != null) {
                            Icon(
                                imageVector = meta.icon,
                                contentDescription = null,
                                tint = if (isSelected) (meta.accent ?: colors.actionPillContent) else colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = "${meta.label} (${meta.count})",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) (meta.accent ?: colors.actionPillContent) else colors.textSecondary
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedQuadrantFilter == null || selectedQuadrantFilter == 1) {
                item {
                    EisenhowerQuadrantCard(
                        icon = ModernIcons.RoundedFlame,
                        title = "Do First",
                        subtitle = "Urgent & Important",
                        accentColor = Color(0xFFEF4444),
                        tasks = q1Tasks,
                        onStatusToggle = onStatusToggle,
                        onEditTask = onEditTask,
                        onStartFocus = onStartFocus,
                        onToggleSubtask = onToggleSubtask,
                        onAdd = { onAddNewTaskForPriority("High", true) }
                    )
                }
            }
            if (selectedQuadrantFilter == null || selectedQuadrantFilter == 2) {
                item {
                    EisenhowerQuadrantCard(
                        icon = ModernIcons.RoundedCalendar,
                        title = "Schedule",
                        subtitle = "Important, Not Urgent",
                        accentColor = MaterialTheme.colorScheme.primary,
                        tasks = q2Tasks,
                        onStatusToggle = onStatusToggle,
                        onEditTask = onEditTask,
                        onStartFocus = onStartFocus,
                        onToggleSubtask = onToggleSubtask,
                        onAdd = { onAddNewTaskForPriority("High", false) }
                    )
                }
            }
            if (selectedQuadrantFilter == null || selectedQuadrantFilter == 3) {
                item {
                    EisenhowerQuadrantCard(
                        icon = ModernIcons.Zap,
                        title = "Delegate",
                        subtitle = "Urgent, Not Important",
                        accentColor = Color(0xFFF59E0B),
                        tasks = q3Tasks,
                        onStatusToggle = onStatusToggle,
                        onEditTask = onEditTask,
                        onStartFocus = onStartFocus,
                        onToggleSubtask = onToggleSubtask,
                        onAdd = { onAddNewTaskForPriority("Low", true) }
                    )
                }
            }
            if (selectedQuadrantFilter == null || selectedQuadrantFilter == 4) {
                item {
                    EisenhowerQuadrantCard(
                        icon = ModernIcons.RoundedFolder,
                        title = "Backlog",
                        subtitle = "Not Urgent, Not Important",
                        accentColor = Color(0xFF64748B),
                        tasks = q4Tasks,
                        onStatusToggle = onStatusToggle,
                        onEditTask = onEditTask,
                        onStartFocus = onStartFocus,
                        onToggleSubtask = onToggleSubtask,
                        onAdd = { onAddNewTaskForPriority("Low", false) }
                    )
                }
            }
        }
    }
}

@Composable
fun EisenhowerQuadrantCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    tasks: List<TaskWithRelatedNames>,
    onStatusToggle: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onStartFocus: (TaskWithRelatedNames) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = colors.textMuted
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${tasks.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.cardSurfaceSubtle,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onAdd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.RoundedPlus,
                                contentDescription = "Add to quadrant",
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (tasks.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "All caught up in this quadrant",
                            fontSize = 12.sp,
                            color = colors.textMuted
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tasks.forEach { taskItem ->
                        TaskCardItem(
                            taskWithProject = taskItem,
                            onStatusToggle = onStatusToggle,
                            onClick = { onEditTask(taskItem) },
                            onStartFocus = onStartFocus,
                            onToggleSubtask = onToggleSubtask
                        )
                    }
                }
            }
        }
    }
}
