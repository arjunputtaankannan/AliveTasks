package com.example.alivetasks.ui.library

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.*
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.DayPlan
import com.example.alivetasks.ui.notes.NoteAccess
import com.example.alivetasks.ui.notes.NoteDetailPage
import com.example.alivetasks.ui.projects.ProjectDetailScreen

@Composable
internal fun LibraryDetailPage(
    kind: String, id: String, tasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>, deletedNotes: List<NoteWithRelatedNames>, plan: DayPlan,
    vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit, access: NoteAccess,
    scroll: LazyListState, feedback: SnackbarHostState, railCompletions: Map<String, Float>,
    complete: (TaskWithRelatedNames) -> Unit
) {
    val project = projects.find { it.project.id == id }
    val note = notes.find { it.note.id == id } ?: deletedNotes.find { it.note.id == id }
    when {
        kind == "Project" && project != null ->
            ProjectDetailScreen(project, tasks, notes, plan, vm, visit, back, scroll, feedback, railCompletions, complete)
        kind == "Note" && note != null ->
            NoteDetailPage(note, tasks, projects, vm, visit, back, access, scroll, feedback)
        else -> DetailPage(scroll, feedback, header = { ThemedBackButton("← BACK", back) }, footer = {}) {
            item { BodyCaption("$kind unavailable") }
        }
    }
}
