package com.example.alivetasks.ui.screens.projects

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.NoteCardItem
import com.example.alivetasks.ui.LongPressActionMenu
import com.example.alivetasks.ui.LongPressMenuAction
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.screens.tasks.TasksTabCard
import com.example.alivetasks.ui.theme.AppTheme
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProjectCard(
    projectWithStats: ProjectWithStats,
    isExpanded: Boolean,
    tasks: List<TaskWithRelatedNames>,
    notes: List<NoteWithRelatedNames>,
    onClickProject: () -> Unit,
    onOpenNote: (NoteWithRelatedNames) -> Unit,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddTask: () -> Unit,
    onAddNote: () -> Unit,
    onStartFocus: ((TaskWithRelatedNames) -> Unit)? = null,
    onToggleSubtask: ((taskId: String, subtaskId: String) -> Unit)? = null,
    todayDateStr: String = remember { LocalDate.now().toString() },
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    var showContextMenu by remember { mutableStateOf(false) }
    val project = projectWithStats.project
    val progress = if (projectWithStats.totalTasks > 0) {
        projectWithStats.completedTasks.toFloat() / projectWithStats.totalTasks.toFloat()
    } else 0f

    val today = remember { LocalDate.now() }

    val health = remember(projectWithStats, tasks, todayDateStr) {
        ProjectProductivityHelper.computeHealth(projectWithStats, tasks, todayDateStr)
    }

    val priority = remember(project.priority, tasks) {
        ProjectProductivityHelper.computeEffectivePriority(tasks, project.priority)
    }

    val overdueTasksCount = remember(tasks, todayDateStr) {
        tasks.count {
            it.task.status != UiConstants.TaskStatus.DONE &&
            !it.task.dueStartDate.isNullOrBlank() &&
            it.task.dueStartDate < todayDateStr
        }
    }

    val relativeTargetStr = remember(project.endDate, today) {
        ProjectProductivityHelper.formatRelativeTargetDate(project.endDate, today)
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        label = "projectExpandChevronRotation"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(onClick = onClickProject, onLongClick = { showContextMenu = true }),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = if (health == ProjectHealth.AT_RISK) {
            BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f))
        } else {
            colors.cardBorder
        },
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Row: Project Icon + Title/Details + Circular Progress Ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left & Center Column: Icon + Name + Highlights
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    val priorityColor = when {
                        priority.equals("High", ignoreCase = true) || priority.equals("Must Do", ignoreCase = true) -> Color(0xFFEF4444)
                        priority.equals("Medium", ignoreCase = true) || priority.equals("Should Do", ignoreCase = true) -> Color(0xFFF59E0B)
                        priority.equals("Low", ignoreCase = true) || priority.equals("Nice to Do", ignoreCase = true) -> Color(0xFF10B981)
                        else -> colors.textMuted
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.cardSurfaceSubtle,
                        border = colors.cardBorder,
                        modifier = Modifier
                            .size(42.dp)
                            .padding(top = 2.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ProjectIcons.getIcon(project.iconName, project.name, project.description),
                                contentDescription = null,
                                tint = priorityColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.5.sp,
                                letterSpacing = (-0.3).sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (!project.description.isNullOrBlank()) {
                            Text(
                                text = project.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        // Highlights Row: Health Badge + Target Countdown
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Health Status Highlight: At Risk is Red, Done is Green, On Track is Blue
                            when (health) {
                                ProjectHealth.BEHIND, ProjectHealth.AT_RISK -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (colors.isDark) Color(0xFF2C1E20) else Color(0xFFFEF2F2),
                                        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFFEF4444).copy(alpha = 0.35f) else Color(0xFFFCA5A5).copy(alpha = 0.65f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFFEF4444),
                                                modifier = Modifier.size(5.dp)
                                            ) {}
                                            Text(
                                                text = "At Risk",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp
                                                ),
                                                color = if (colors.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
                                            )
                                        }
                                    }
                                }
                                ProjectHealth.COMPLETED -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF10B981).copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.30f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.Check,
                                                contentDescription = null,
                                                tint = Color(0xFF10B981),
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = "Done",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp
                                                ),
                                                color = Color(0xFF10B981)
                                            )
                                        }
                                    }
                                }
                                ProjectHealth.ON_TRACK -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF3B82F6).copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF3B82F6).copy(alpha = 0.28f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFF3B82F6),
                                                modifier = Modifier.size(5.dp)
                                            ) {}
                                            Text(
                                                text = "On Track",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp
                                                ),
                                                color = Color(0xFF3B82F6)
                                            )
                                        }
                                    }
                                }
                                ProjectHealth.PAUSED -> Unit
                            }

                            // Target Countdown
                            if (relativeTargetStr != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.cardSurfaceSubtle,
                                    border = colors.cardBorder
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.Clock,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = relativeTargetStr,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 10.sp
                                            ),
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Right: Circular Progress Ring (Replacing the old line bar!)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(44.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { progress },
                        strokeWidth = 3.5.dp,
                        color = when (health) {
                            ProjectHealth.AT_RISK -> Color(0xFFEF4444)
                            ProjectHealth.COMPLETED -> Color(0xFF10B981)
                            else -> colors.actionPillBackground
                        },
                        trackColor = colors.cardSurfaceSubtle,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp
                        ),
                        color = colors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Actions & Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Task & Note counts + Overdue Alert
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.cardSurfaceSubtle
                    ) {
                        Text(
                            text = "${projectWithStats.completedTasks}/${projectWithStats.totalTasks} tasks",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            ),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    if (overdueTasksCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFEF4444).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.30f))
                        ) {
                            Text(
                                text = "$overdueTasksCount overdue",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                ),
                                color = Color(0xFFEF4444),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (projectWithStats.totalNotes > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.cardSurfaceSubtle
                        ) {
                            Text(
                                text = "${projectWithStats.totalNotes} notes",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Action buttons: Edit, Delete (muted tint, NOT red!), Expand
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable { onEdit() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.PenNib,
                                contentDescription = "Edit Project",
                                tint = colors.circleButtonTint,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // Delete button: sleek modern redesign with refined icon & balanced sizing
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onDelete() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.Trash,
                                contentDescription = "Delete Project",
                                tint = colors.circleButtonTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable { onToggleExpand() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.ChevronRight,
                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                tint = colors.circleButtonTint,
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                    }
                }
            }

            // Expanded content: Tasks & Notes with At-Risk task highlighting
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = colors.cardSurfaceSubtle, thickness = 1.dp)

                    // Project Tasks section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TASKS (${tasks.size})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = colors.textPrimary
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAddTask() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(ModernIcons.RoundedPlus, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(12.dp))
                                Text("Add Task", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                            }
                        }
                    }

                    if (tasks.isEmpty()) {
                        Text(
                            text = "No tasks in this project yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        tasks.forEach { taskWithProject ->
                            val task = taskWithProject.task
                            val isTaskOverdue = task.status != UiConstants.TaskStatus.DONE &&
                                    !task.dueStartDate.isNullOrBlank() &&
                                    task.dueStartDate < todayDateStr

                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (isTaskOverdue) {
                                    val overdueBg = if (colors.isDark) Color(0xFF2C1E20) else Color(0xFFFEF2F2)
                                    val overdueBorderColor = if (colors.isDark) Color(0xFFEF4444).copy(alpha = 0.35f) else Color(0xFFFCA5A5).copy(alpha = 0.65f)
                                    val overdueTextColor = if (colors.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = overdueBg,
                                        border = BorderStroke(1.dp, overdueBorderColor),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFFEF4444).copy(alpha = 0.16f),
                                                modifier = Modifier.size(18.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = ModernIcons.Zap,
                                                        contentDescription = null,
                                                        tint = Color(0xFFEF4444),
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "Task Overdue • Due ${task.dueStartDate ?: "past"}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = overdueTextColor
                                            )
                                        }
                                    }
                                }

                                TasksTabCard(
                                    item = taskWithProject,
                                    onStatusToggle = onTaskStatusChange,
                                    onOpen = { onEditTask(taskWithProject) },
                                    onStartFocus = onStartFocus,
                                    onToggleSubtask = onToggleSubtask,
                                    onDelete = null
                                )
                            }
                        }
                    }

                    // Project Notes section
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NOTES (${notes.size})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = colors.textPrimary
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAddNote() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(ModernIcons.RoundedPlus, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(12.dp))
                                Text("Add Note", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                            }
                        }
                    }

                    if (notes.isEmpty()) {
                        Text(
                            text = "No notes linked to this project",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        notes.forEach { noteWithRelated ->
                            NoteCardItem(
                                noteWithRelated = noteWithRelated,
                                onTogglePin = { _, _ -> },
                                onClick = { onOpenNote(noteWithRelated) }
                            )
                        }
                    }
                }
            }
        }
    }
    LongPressActionMenu(
        expanded = showContextMenu,
        onDismiss = { showContextMenu = false },
        actions = listOf(
            LongPressMenuAction("Edit") { showContextMenu = false; onEdit() },
            LongPressMenuAction("Delete", destructive = true) { showContextMenu = false; onDelete() }
        )
    )
}
