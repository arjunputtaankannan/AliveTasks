package com.example.alivetasks.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.NoteCardItem
import com.example.alivetasks.ui.TaskCardItem

val PROJECT_COLORS = listOf(
    Pair("Indigo", "#3F51B5"),
    Pair("Emerald", "#00897B"),
    Pair("Amber", "#FF8F00"),
    Pair("Crimson", "#E53935"),
    Pair("Purple", "#8E24AA"),
    Pair("Cyan", "#00ACC1")
)

@Composable
fun ProjectsScreen(
    mainViewModel: MainViewModel,
    projectsWithStats: List<ProjectWithStats>,
    allTasks: List<TaskWithRelatedNames>,
    allNotes: List<NoteWithRelatedNames>,
    onTaskStatusChange: (taskId: String, isDone: Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddNewTaskForProject: (projectId: String) -> Unit,
    onAddNewNoteForProject: (projectId: String) -> Unit,
    initialAddProject: Boolean = false,
    onAddProjectHandled: () -> Unit = {}
) {
    var showProjectDialog by remember { mutableStateOf(false) }
    var projectToEdit by remember { mutableStateOf<Project?>(null) }
    var expandedProjectId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialAddProject) {
        if (initialAddProject) {
            projectToEdit = null
            showProjectDialog = true
            onAddProjectHandled()
        }
    }

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Projects & Hub",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Organize tasks and notes by project",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                FilledTonalButton(
                    onClick = {
                        projectToEdit = null
                        showProjectDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            if (projectsWithStats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                        Text(
                            text = "No projects created yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = "Tap + to create your first project",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(projectsWithStats, key = { it.project.id }) { item ->
                        val isExpanded = expandedProjectId == item.project.id
                        val projectTasks = remember(allTasks, item.project.id) {
                            allTasks.filter { it.task.projectId == item.project.id }
                        }
                        val projectNotes = remember(allNotes, item.project.id) {
                            allNotes.filter { it.note.projectId == item.project.id }
                        }

                        ProjectCard(
                            projectWithStats = item,
                            isExpanded = isExpanded,
                            tasks = projectTasks,
                            notes = projectNotes,
                            onToggleExpand = {
                                expandedProjectId = if (isExpanded) null else item.project.id
                            },
                            onEdit = {
                                projectToEdit = item.project
                                showProjectDialog = true
                            },
                            onDelete = {
                                mainViewModel.deleteProject(item.project.id)
                            },
                            onTaskStatusChange = onTaskStatusChange,
                            onEditTask = onEditTask,
                            onAddTask = { onAddNewTaskForProject(item.project.id) },
                            onAddNote = { onAddNewNoteForProject(item.project.id) },
                            onStartFocus = { mainViewModel.setActiveFocusTask(it) },
                            onToggleSubtask = { tId, sId -> mainViewModel.toggleSubtaskCompletion(tId, sId) }
                        )
                    }
                }
            }
        }
    }

    if (showProjectDialog) {
        ProjectDialog(
            projectToEdit = projectToEdit,
            onDismiss = { showProjectDialog = false },
            onSave = { name, description, colorHex ->
                if (projectToEdit == null) {
                    mainViewModel.createProject(name, description, colorHex)
                } else {
                    mainViewModel.updateProject(
                        projectToEdit!!.copy(
                            name = name,
                            description = description,
                            colorHex = colorHex
                        )
                    )
                }
                showProjectDialog = false
            }
        )
    }
}

@Composable
fun ProjectCard(
    projectWithStats: ProjectWithStats,
    isExpanded: Boolean,
    tasks: List<TaskWithRelatedNames>,
    notes: List<NoteWithRelatedNames>,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTaskStatusChange: (String, Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onAddTask: () -> Unit,
    onAddNote: () -> Unit,
    onStartFocus: ((TaskWithRelatedNames) -> Unit)? = null,
    onToggleSubtask: ((taskId: String, subtaskId: String) -> Unit)? = null
) {
    val project = projectWithStats.project
    val progress = if (projectWithStats.totalTasks > 0) {
        projectWithStats.completedTasks.toFloat() / projectWithStats.totalTasks
    } else 0f

    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = remember(project.colorHex, primaryColor) {
        if (project.colorHex != null) {
            try { Color(android.graphics.Color.parseColor(project.colorHex)) } catch (e: Exception) { primaryColor }
        } else primaryColor
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleExpand() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Project", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Project", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onToggleExpand, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand"
                        )
                    }
                }
            }

            if (!project.description.isNullOrBlank()) {
                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
            }

            // Stats and progress
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${projectWithStats.completedTasks}/${projectWithStats.totalTasks} tasks done",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = "${projectWithStats.totalNotes} notes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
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
                    HorizontalDivider()

                    // Project Tasks section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TASKS (${tasks.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = onAddTask) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Task", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (tasks.isEmpty()) {
                        Text(
                            text = "No tasks in this project yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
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
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = onAddNote) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Note", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (notes.isEmpty()) {
                        Text(
                            text = "No notes linked to this project",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        notes.forEach { noteWithRelated ->
                            NoteCardItem(
                                noteWithRelated = noteWithRelated,
                                onTogglePin = { _, _ -> },
                                onClick = {}
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectDialog(
    projectToEdit: Project?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String?, colorHex: String?) -> Unit
) {
    var name by remember { mutableStateOf(projectToEdit?.name ?: "") }
    var description by remember { mutableStateOf(projectToEdit?.description ?: "") }
    var selectedColorHex by remember { mutableStateOf(projectToEdit?.colorHex ?: PROJECT_COLORS.first().second) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (projectToEdit == null) "New Project" else "Edit Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) nameError = null
                    },
                    label = { Text("Project Name *") },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Theme Color", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PROJECT_COLORS.forEach { (_, hex) ->
                        val isSelected = selectedColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(android.graphics.Color.parseColor(hex)))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = "Project name cannot be empty"
                        return@Button
                    }
                    onSave(name.trim(), description.ifBlank { null }, selectedColorHex)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
