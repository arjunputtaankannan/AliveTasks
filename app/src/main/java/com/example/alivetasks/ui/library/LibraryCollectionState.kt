package com.example.alivetasks.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.CollectionBatchAction
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.home.DayPlan
import java.time.LocalDate

/** Data and actions shared by the Tasks, Projects, and Notes collection pages. */
internal data class LibraryCollectionState(
    val tasks: List<TaskWithRelatedNames>,
    val deletedTasks: List<TaskWithRelatedNames>,
    val projects: List<ProjectWithStats>,
    val notes: List<NoteWithRelatedNames>,
    val deletedNotes: List<NoteWithRelatedNames>,
    val plan: DayPlan,
    val filters: CollectionFilter,
    val visit: (String) -> Unit,
    val back: () -> Unit,
    val complete: (TaskWithRelatedNames) -> Unit,
    val selection: CollectionSelection,
    val applySelection: (CollectionBatchAction, Set<String>) -> Unit,
    val hasFloatingNav: Boolean,
    val today: LocalDate,
    val collapseTaskGroupsByDefault: Boolean,
    val viewModel: MainViewModel,
    val onChanged: () -> Unit,
    val pinnedBackground: @Composable () -> Modifier,
    val schedule: (TaskWithRelatedNames, LocalDate) -> Unit,
    val focusedMinutes: (String) -> Int?
)
