package com.example.alivetasks.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.common.GlobalSearchRequest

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
    onQuickAddStateChanged: (Boolean, () -> Unit) -> Unit = { _, _ -> },
    initialNoteToOpen: NoteWithRelatedNames? = null,
    onExternalNoteBack: () -> Unit = {},
    externalSearchRequest: GlobalSearchRequest? = null,
    onExternalSearchBack: () -> Unit = {}
) {
    // A cross-tab note handoff must create the detail page as its initial content.
    // Re-keying prevents a previously composed Notes home page from flashing first.
    key(initialNoteToOpen?.note?.id) {
        NotesTabScreen(
            mainViewModel = mainViewModel,
            projects = projects,
            allTasks = allTasks,
            initialAddNote = initialAddNote,
            initialProjectId = initialProjectId,
            onClearInitialAddNote = onClearInitialAddNote,
            autoFocusQuickAdd = autoFocusQuickAdd,
            onAutoFocusHandled = onAutoFocusHandled,
            onQuickAddStateChanged = onQuickAddStateChanged,
            initialNoteToOpen = initialNoteToOpen,
            onExternalNoteBack = onExternalNoteBack,
            externalSearchRequest = externalSearchRequest,
            onExternalSearchBack = onExternalSearchBack
        )
    }
}
