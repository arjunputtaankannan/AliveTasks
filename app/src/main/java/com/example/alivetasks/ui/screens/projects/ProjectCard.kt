package com.example.alivetasks.ui.screens.projects

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.model.formatSchedule
import com.example.alivetasks.ui.NoteCardItem
import com.example.alivetasks.ui.TaskCardItem
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.theme.AppTheme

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
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val project = projectWithStats.project
    val progress = if (projectWithStats.totalTasks > 0) {
        projectWithStats.completedTasks.toFloat() / projectWithStats.totalTasks
    } else 0f

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        label = "projectExpandChevronRotation"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClickProject() },
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = colors.cardBorder,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.cardSurfaceSubtle,
                        border = colors.cardBorder,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ProjectIcons.getIcon(project.iconName, project.name, project.description),
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.5.sp
                        ),
                        color = colors.textPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onEdit() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.PenNib,
                                contentDescription = "Edit Project",
                                tint = colors.circleButtonTint,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onDelete() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.Trash,
                                contentDescription = "Delete Project",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.circleButtonBackground,
                        border = colors.circleButtonBorder,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onToggleExpand() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ModernIcons.ChevronRight,
                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                tint = colors.circleButtonTint,
                                modifier = Modifier
                                    .size(15.dp)
                                    .graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                    }
                }
            }

            if (!project.description.isNullOrBlank()) {
                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
            }

            val scheduleStr = project.formatSchedule()
            if (scheduleStr != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.cardSurfaceSubtle,
                    border = colors.cardBorder,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Clock,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = scheduleStr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = colors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Text(
                        text = "${projectWithStats.completedTasks}/${projectWithStats.totalTasks} tasks done",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.cardSurfaceSubtle
                ) {
                    Text(
                        text = "${projectWithStats.totalNotes} notes",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = colors.actionPillBackground,
                trackColor = colors.cardSurfaceSubtle,
                drawStopIndicator = {}
            )

            // Expanded content: Tasks & Notes
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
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
                            TaskCardItem(
                                taskWithProject = taskWithProject,
                                onStatusToggle = onTaskStatusChange,
                                onClick = { onEditTask(taskWithProject) },
                                onStartFocus = onStartFocus,
                                onToggleSubtask = onToggleSubtask
                            )
                        }
                    }

                    // Project Notes section
                    Spacer(modifier = Modifier.height(6.dp))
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
}
