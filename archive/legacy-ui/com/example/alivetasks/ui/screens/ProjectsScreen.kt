package com.example.alivetasks.ui.screens

import androidx.compose.runtime.Composable
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.screens.projects.ProjectsFeatureScreen

@Composable
fun ProjectsScreen(
    mainViewModel: MainViewModel,
    projectsWithStats: List<ProjectWithStats>,
    allTasks: List<TaskWithRelatedNames>,
    allNotes: List<NoteWithRelatedNames>,
    onTaskStatusChange: (taskId: String, isDone: Boolean) -> Unit,
    onEditTask: (TaskWithRelatedNames) -> Unit,
    onOpenNote: (NoteWithRelatedNames) -> Unit,
    onAddNewTaskForProject: (projectId: String) -> Unit,
    onAddNewNoteForProject: (projectId: String) -> Unit,
    onOpenGlobalSearch: () -> Unit = {},
    initialAddProject: Boolean = false,
    onAddProjectHandled: () -> Unit = {}
) {
    ProjectsFeatureScreen(
        mainViewModel = mainViewModel,
        projectsWithStats = projectsWithStats,
        allTasks = allTasks,
        allNotes = allNotes,
        onTaskStatusChange = onTaskStatusChange,
        onEditTask = onEditTask,
        onOpenNote = onOpenNote,
        onAddNewTaskForProject = onAddNewTaskForProject,
        onAddNewNoteForProject = onAddNewNoteForProject,
        onOpenGlobalSearch = onOpenGlobalSearch,
        initialAddProject = initialAddProject,
        onAddProjectHandled = onAddProjectHandled
    )
}
