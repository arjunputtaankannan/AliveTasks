package com.example.alivetasks.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.tasks.TaskCaptureSheet
import java.time.LocalDate

@Composable
internal fun HomeTaskCaptureOverlay(
    route: String?,
    taskFeedReady: Boolean,
    tasks: List<TaskWithRelatedNames>,
    selectedDay: LocalDate,
    selectedDayEnd: LocalDate?,
    projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onSaved: (scheduled: Boolean) -> Unit,
    onUnavailable: () -> Unit
) {
    val captureRoute = route ?: return
    val mode = captureRoute.substringBefore("/")
    val target = captureRoute.substringAfter("/", "")
    val editing = mode == "Edit task"
    val original = if (editing) tasks.find { it.task.id == target }?.task else null
    if (editing && original == null) {
        if (taskFeedReady) LaunchedEffect(captureRoute) {
            onDismiss()
            onUnavailable()
        }
        return
    }

    key(captureRoute) {
        TaskCaptureSheet(
            selectedDay = selectedDay,
            original = original,
            initialDate = target.takeIf { mode == "Create dated task" },
            initialEndDate = selectedDayEnd?.toString()?.takeIf { mode == "Create dated task" && target == selectedDay.toString() },
            initialProjectId = target.takeIf { mode == "Create project task" },
            projects = projects,
            notes = notes,
            viewModel = viewModel,
            onSaved = onSaved,
            dismiss = onDismiss
        )
    }
}
