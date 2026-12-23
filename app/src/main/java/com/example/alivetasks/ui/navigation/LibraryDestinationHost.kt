package com.example.alivetasks.ui.navigation
import com.example.alivetasks.ui.home.popups.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*
import com.example.alivetasks.ui.projects.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.ui.notes.NotesFeedState
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import com.example.alivetasks.ui.icons.ModernIcons
import java.time.LocalDate
internal fun LazyListScope.threadLibrary(kind: String, id: String, filters: CollectionFilter, today: LocalDate, tasks: List<TaskWithRelatedNames>, deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>, notes: NotesFeedState, deletedNotes: List<NoteWithRelatedNames>, habits: List<Habit>, plan: DayPlan, visit: (String) -> Unit,
    toggle: (Habit) -> Unit, complete: (TaskWithRelatedNames) -> Unit,
    previousRoute: String?,
    dailyRitualsEnabled: Boolean,
    collapseTaskGroupsByDefault: Boolean,
    vm: MainViewModel, back: () -> Unit, hasFloatingNav: Boolean,
    collectionSelection: CollectionSelection, applySelection: (CollectionBatchAction, Set<String>) -> Unit,
    onCollectionChanged: () -> Unit, pinnedBackground: @Composable () -> Modifier,
    focusedMinutes: (String) -> Int? = { null }) {
    val task = (tasks + deletedTasks).find { it.task.id == id }
    when (kind) {
        "Library" -> {
            item {
                Column(Modifier.fillMaxWidth()) {
                    LibraryBack("← DAY THREAD", back)
                    Spacer(Modifier.height(8.dp))
                    Heading("Library")
                    Spacer(Modifier.height(8.dp))
                    Text("Everything you’ve kept.\nNot just what’s on today.", color = Muted,
                        fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(16.dp))
                    LibrarySearchPrompt { visit("Search") }
                    Spacer(Modifier.height(32.dp))
                    LibraryCollectionRow("Tasks", tasks.size, "Open, completed and archived", ModernIcons.RoundedTasks) { visit("All tasks") }
                    if (dailyRitualsEnabled) LibraryCollectionRow("Habits", habits.size, "Routines, streaks and check-in history", HomeAddChoice.HABIT.icon) { visit("Habits") }
                    LibraryCollectionRow("Projects", projects.size, "Active goals and finished work", HomeAddChoice.PROJECT.icon) { visit("Projects") }
                    LibraryCollectionRow("Notes", notes.notes.size, "Short thoughts and linked context", HomeAddChoice.NOTE.icon) { visit("Notes") }
                    LibraryCollectionRow("Settings", null, "Interaction and app preferences", Icons.Outlined.Settings) { visit("Settings") }
                    Spacer(Modifier.height(16.dp))
                    Text("Each collection includes its own date and status filters.\nNothing disappears when the day ends.",
                        color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
        "Settings" -> item { AppSettingsScreen(vm, back) { visit("Quotes") } }
        "Habits" -> item {
            val backLabel = if (previousRoute == "Library") "← LIBRARY" else "← DAY THREAD"
            HabitHistoryScreen(habits, LocalDate.now(), plan, vm::updateHabit, backLabel, back, id.ifEmpty { null })
        }
        "All tasks", "Projects", "Notes" -> {
            val collectionState = LibraryCollectionState(
                tasks = tasks,
                deletedTasks = deletedTasks,
                projects = projects,
                notes = notes.notes,
                deletedNotes = deletedNotes,
                plan = plan,
                filters = filters,
                visit = visit,
                back = back,
                complete = complete,
                selection = collectionSelection,
                applySelection = applySelection,
                hasFloatingNav = hasFloatingNav,
                today = today,
                collapseTaskGroupsByDefault = collapseTaskGroupsByDefault,
                viewModel = vm,
                onChanged = onCollectionChanged,
                pinnedBackground = pinnedBackground,
                schedule = { entry, date ->
                    val task = entry.task
                    val duration = runCatching {
                        java.time.temporal.ChronoUnit.DAYS.between(
                            LocalDate.parse(task.dueStartDate), LocalDate.parse(task.dueEndDate)
                        )
                    }.getOrNull()
                    vm.rescheduleTask(task.id, date.toString(), duration?.let { date.plusDays(it).toString() })
                },
                focusedMinutes = focusedMinutes
            )
            when (kind) {
                "All tasks" -> TasksScreen(collectionState)
                "Projects" -> ProjectsScreen(collectionState)
                "Notes" -> NotesScreen(collectionState)
            }
        }
        "Schedule" -> if (task != null) item {
            val openDatePicker = LocalThemedDatePicker.current
            val original = task.task
            var day by rememberSaveable { mutableStateOf(original.dueStartDate) }
            var projectId by rememberSaveable { mutableStateOf(original.projectId) }
            Heading("Schedule or assign")
            Text(original.taskName, color = Ink)
            Caption(day ?: "No date")
            CommandStrip {
                Command("Today") { day = today.toString() }
                Command("Tomorrow") { day = today.plusDays(1).toString() }
                Command("Pick date") { openDatePicker(today) { day = it.toString() } }
            }
            Caption("ASSIGN PROJECT")
            Record("Personal", if (projectId == null) "Selected" else "") { projectId = null }
            projects.filter { it.project.archivedAt == null }.forEach { p ->
                Record(p.project.name, if (p.project.id == projectId) "Selected" else "") { projectId = p.project.id }
            }
            Command("Save changes", true) {
                if (day != original.dueStartDate || projectId != original.projectId) {
                    val span = runCatching {
                        java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(original.dueStartDate), LocalDate.parse(original.dueEndDate))
                    }.getOrNull()
                    val end = if (day == original.dueStartDate) original.dueEndDate else
                        day?.let { start -> span?.let { LocalDate.parse(start).plusDays(it).toString() } }
                    vm.updateTask(original, original.taskName, original.taskDescription, day, end, projectId,
                        original.priority, original.subtasksJson, original.reminderTimeMillis)
                }
                back()
                if (day != null && day != original.dueStartDate) visit("Timeline/$day")
            }
            Command("Keep waiting") { back() }
            Command("Edit task details") { visit("Edit task/$id") }
        }
    }
}
