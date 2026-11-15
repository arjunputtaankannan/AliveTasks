package com.example.alivetasks.ui.screens

import androidx.compose.runtime.Composable
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames

@Composable
fun NotesScreen(
    mainViewModel: MainViewModel,
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    initialAddNote: Boolean = false,
    initialProjectId: String? = null,
    onClearInitialAddNote: () -> Unit = {},
    autoFocusQuickAdd: Boolean = false,
    onAutoFocusHandled: () -> Unit = {},
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit = { _, _ -> }
) {
    NotesTabScreen(
        mainViewModel = mainViewModel,
        projects = projects,
        allTasks = allTasks,
        initialAddNote = initialAddNote,
        initialProjectId = initialProjectId,
        onClearInitialAddNote = onClearInitialAddNote,
        autoFocusQuickAdd = autoFocusQuickAdd,
        onAutoFocusHandled = onAutoFocusHandled,
        onQuickAddStateChanged = onQuickAddStateChanged
    )
}
