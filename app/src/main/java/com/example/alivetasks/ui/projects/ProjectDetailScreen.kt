package com.example.alivetasks.ui.projects
import android.content.Context
import com.example.alivetasks.reminder.decodeReminderRules
import com.example.alivetasks.reminder.encodeReminderRules
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.example.alivetasks.ui.icons.ModernIcons
import java.time.LocalDate
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*

internal fun Project.shortDateRange(): String = listOfNotNull(startDate, endDate)
    .filter(String::isNotBlank).distinct().joinToString(" – ", transform = ::shortDate)

@Composable
internal fun ProjectDateLink(project: Project, changeDates: suspend (String, String, String) -> Boolean) {
    val dates = project.shortDateRange()
    ProjectScheduleButton(project, changeDates, enabled = true) { open ->
        Row(
            Modifier.heightIn(min = 32.dp).clip(RoundedCornerShape(HomeControlRadius))
                .appHapticClickable(role = Role.Button, onClickLabel = "Edit project dates", onClick = open)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (dates.isBlank()) {
                Icon(ModernIcons.RoundedCalendar, null, tint = Muted, modifier = Modifier.size(14.dp))
            }
            Caption(dates.ifBlank { "Set dates" })
            ListLinkArrow(Muted)
        }
    }
}

@Composable
private fun ProjectScheduleButton(
    project: Project,
    changeDates: suspend (String, String, String) -> Boolean,
    enabled: Boolean,
    trigger: @Composable (() -> Unit) -> Unit
) {
    var conflict by remember(project.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val startDate = project.startDate ?: project.endDate
    val schedule = Task(id = project.id, taskName = project.name,
        dueStartDate = startDate, dueEndDate = project.endDate, startTime = project.startTime)
    ListScheduleButton(schedule, LocalDate.now(), null, enabled = enabled, dateOnly = true, trigger = trigger) { start, end, _, _, _ ->
        scope.launch {
            if (!changeDates(project.id, start.toString(), end.toString())) conflict = true
        }
    }
    if (conflict) ThreadAlertDialog(
        onDismissRequest = { conflict = false },
        title = { Text("Check project dates") },
        text = { Text("Choose a range that includes all milestone targets, or change the targets in Milestones first.") },
        confirmButton = { DialogConfirmButton("OK") { conflict = false } }
    )
}

@Composable
internal fun ProjectDetailScreen(
    entry: ProjectWithStats, tasks: List<TaskWithRelatedNames>, notes: List<NoteWithRelatedNames>,
    plan: DayPlan, vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit,
    scroll: LazyListState, feedback: SnackbarHostState, railCompletions: Map<String, Float>,
    complete: (TaskWithRelatedNames) -> Unit
) {
    val project = entry.project
    val notify = LocalThreadFeedback.current
    val reminderTask = Task(id = project.id, taskName = project.name,
        dueStartDate = project.startDate ?: project.endDate, dueEndDate = project.endDate, startTime = project.startTime)
    val archived = project.archivedAt != null
    var editing by rememberSaveable(project.id) { mutableStateOf(false) }
    var editingReminder by rememberSaveable(project.id) { mutableStateOf(false) }
    if (editingReminder && !archived) {
        TaskReminderDialog(
            task = reminderTask,
            saved = project.reminderTimeMillis,
            initialMode = project.reminderMode,
            rulesJson = project.reminderRulesJson,
            dismiss = { editingReminder = false }
        ) { rules ->
            val (time, mode) = rules.primaryReminder(reminderTask)
            vm.setProjectReminder(project.id, time, mode, encodeReminderRules(rules)) {
                notify("Couldn’t save the project reminder.")
            }
            editingReminder = false
        }
    }
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("collection_views", Context.MODE_PRIVATE) }
    var showTasks by remember(preferences) { mutableStateOf(preferences.getBoolean("projectDetail.tasksExpanded", true)) }
    var showNotes by remember(preferences) { mutableStateOf(preferences.getBoolean("projectDetail.notesExpanded", true)) }
    var adding by rememberSaveable(project.id) { mutableStateOf(false) }
    var expanded by rememberSaveable(project.id) { mutableStateOf(false) }
    val steps = remember(entry.milestones) { entry.milestones.sortedWith(milestoneOrder) }
    if (adding && !archived) {
        MilestoneEditorDialog("", null, project.startDate, project.endDate, false, { adding = false }) { name, date ->
            vm.saveProjectMilestone(ProjectMilestone(projectId = project.id, title = name, plannedAt = date))
            adding = false
        }
    }
    BackHandler(enabled = expanded) { expanded = false }
    if (expanded) {
        ProjectMilestonesPage(project, steps, vm, feedback, { expanded = false }, { adding = true })
        return
    }
    val (done, open) = remember(tasks, project.id) {
        tasks.filter { it.task.projectId == project.id && it.task.deletedAt == null }
            .sortedWith(compareBy<TaskWithRelatedNames>({ !it.task.status.equals("In progress", true) },
                { it.task.dueStartDate ?: "9999" }, { it.task.startTime ?: "24:00" }, { it.task.createdTime }))
            .partition { it.task.status == "Done" }
    }
    val projectNotes = remember(notes, project.id) { notes.filter { it.note.projectId == project.id } }
    val projectTasks = remember(done, open, plan) { done.sortedBy { it.task.completedAt ?: plan.completedAt(it.task.id) } + open }
    val taskNotes = remember(notes, open, done, project.id) {
        val taskIds = (open + done).mapTo(mutableSetOf()) { it.task.id }
        notes.filter { it.note.projectId != project.id && it.note.links().any(taskIds::contains) }
    }
    val noteCounts = remember(notes) { notes.flatMap { it.note.links() }.groupingBy { it }.eachCount() }
    fun toggleArchive() {
        vm.setProjectArchived(project.id, !archived) { notify("Couldn’t update the project.") }
        back()
    }
    DetailPage(scroll, feedback, header = {
        LibraryBack("← BACK", back) {
            DetailOptionsMenu("Project options") { dismiss ->
                if (!archived) TaskViewMenuOption("Edit project", icon = ModernIcons.PenNib) { dismiss(); editing = true }
                if (!archived || steps.isNotEmpty()) {
                    TaskViewMenuOption("Milestones", icon = ModernIcons.MilestonePin) {
                        dismiss()
                        expanded = true
                    }
                }
                TaskViewMenuOption(if (archived) "Restore project" else "Archive project",
                    icon = if (archived) ModernIcons.Restore else ModernIcons.Archive) { dismiss(); toggleArchive() }
            }
        }
    }, footer = {
        if (archived) DetailEditAction("Restore project", icon = ModernIcons.Restore, edit = ::toggleArchive)
        else {
            ProjectAddActions(
                addTask = { visit("Create project task/${project.id}") },
                addNote = { visit("Create project note/${project.id}") },
                addMilestone = { adding = true }
            )
            DetailEditAction("Edit project") { editing = true }
        }
    }, clipScrollContentToSafeArea = true) {
        item {
            val showReminder = !archived || project.reminderTimeMillis != null
            DetailCard(bottomPadding = if (showReminder) 4.dp else 16.dp) {
                DetailRecordHeader(
                    if (archived) "ARCHIVED PROJECT" else "PROJECT",
                    project.name, project.emoji, ModernIcons.Project, project.colorHex,
                    titleGap = 0.dp,
                    metadata = {
                        if (archived) project.priority?.let { PriorityText(it) }
                        else HomePriorityDropdown(project.priority.orEmpty(), detailHeader = true) { priority ->
                            vm.setProjectPriority(project.id, priority) { notify("Couldn’t update priority.") }
                        }
                    }
                )
                project.description?.takeIf(String::isNotBlank)?.let {
                    Text(it, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 15.sp, lineHeight = 22.sp)
                }
                ProjectProgress(
                    entry.completedTasks, entry.totalTasks, steps.count { it.completedAt != null }, steps.size,
                    showRings = true
                )
                Column {
                    ProjectScheduleButton(project, vm::changeProjectDates, enabled = !archived) { open ->
                        DetailProperty("Schedule", project.shortDateRange().ifBlank { "Set dates" },
                            !archived, leadingIcon = ModernIcons.RoundedCalendar,
                            action = open)
                    }
                    if (showReminder) {
                        TasksDivider()
                        val rules = decodeReminderRules(project.reminderRulesJson, project.reminderTimeMillis, project.reminderMode)
                        val (next, mode) = rules.primaryReminder(reminderTask)
                        val reminderLabel = if (rules.size > 1) "${rules.size} reminders" else next?.let {
                            "${reminderName(mode)} · ${taskDetailTimestamp(it, LocalUse24HourTime.current)}"
                        }
                        DetailReminderRow(reminderLabel, !archived, reminderCount = rules.size, clear = {
                            vm.setProjectReminder(project.id, null, project.reminderMode, "[]") {
                                notify("Couldn’t clear the project reminder.")
                            }
                        }, leadingIcon = ModernIcons.Bell) { editingReminder = true }
                    }
                }
            }
        }
        if (steps.isNotEmpty()) item {
            Spacer(Modifier.height(12.dp))
            ProjectMilestoneTrail(steps, enabled = !archived, openFull = { expanded = true }) { step ->
                vm.toggleProjectMilestone(step.id, step.completedAt == null) { notify("Couldn’t update the milestone.") }
            }
        }
        item(key = "project-tasks-header") {
            TaskGroupHeader("Tasks", projectTasks.size, showTasks, completed = done.size) {
                showTasks = !showTasks
                preferences.edit().putBoolean("projectDetail.tasksExpanded", showTasks).apply()
            }
        }
        if (showTasks && projectTasks.isEmpty()) item {
            CollectionEmptyContent("No tasks in this project yet.",
                Modifier.fillMaxWidth().heightIn(min = 116.dp),
                detail = if (archived) "Restore the project to add tasks." else "Use Add task below to start planning this project.")
        } else if (showTasks) {
            itemsIndexed(projectTasks, key = { _, entry -> "task-${entry.task.id}" }) { index, entry ->
                Box(Modifier.animateItem()) {
                    ProjectWorkRow(entry.task, projectTasks.getOrNull(index + 1)?.task, railCompletions[entry.task.id],
                        plan, noteCounts[entry.task.id] ?: 0, visit, !archived) { complete(entry) }
                }
            }
        }
        if (projectNotes.isNotEmpty() || taskNotes.isNotEmpty()) {
            item(key = "project-notes-header") {
                TaskGroupHeader("Notes", projectNotes.size + taskNotes.size, showNotes) {
                    showNotes = !showNotes
                    preferences.edit().putBoolean("projectDetail.notesExpanded", showNotes).apply()
                }
            }
            if (showNotes) {
                listOf(null to projectNotes, "TASK NOTES" to taskNotes).forEach { (label, entries) ->
                    if (entries.isNotEmpty()) {
                        if (label != null) item { Caption(label) }
                        items(entries, key = { "note-${it.note.id}" }) { linked ->
                            DetailProperty("Note",
                                if (linked.note.isEncrypted) "Locked note" else linked.note.title.ifBlank { "Untitled note" },
                                leadingIcon = if (linked.note.isEncrypted) ModernIcons.Lock else ModernIcons.RoundedNote,
                                iconColorHex = linked.note.colorHex.takeUnless { linked.note.isEncrypted },
                                leadingEmoji = linked.note.emoji.takeUnless { linked.note.isEncrypted }) {
                                visit("Note/${linked.note.id}")
                            }
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            ThreadGlassPanel(16.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    DetailDates(project.createdTime, project.lastEditedTime)
                }
            }
        }
    }
    if (editing) ProjectCaptureSheet(vm, tasks, dismiss = { editing = false }, original = project, existingMilestones = steps)
}

@Composable
internal fun ProjectAddActions(addTask: () -> Unit, addNote: () -> Unit, addMilestone: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        val showIcons = maxWidth >= 320.dp * LocalDensity.current.fontScale
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FActionButton("Add task", Modifier.weight(1f), primary = false,
                icon = if (showIcons) ModernIcons.RoundedTasks else null, action = addTask)
            FActionButton("Add note", Modifier.weight(1f), primary = false,
                icon = if (showIcons) ModernIcons.RoundedNote else null, action = addNote)
            FActionButton("Add milestone", Modifier.weight(1.4f), primary = false,
                icon = if (showIcons) ModernIcons.MilestonePin else null, action = addMilestone)
        }
    }
}

@Composable
private fun ProjectWorkRow(
    task: Task, nextTask: Task?, completionStart: Float?, plan: DayPlan, noteCount: Int,
    visit: (String) -> Unit, canComplete: Boolean, complete: () -> Unit
) {
    val done = task.status == "Done"
    TrailTaskEntry(
        task = task,
        open = { visit("Task/${task.id}") },
        toggle = complete,
        nextTask = nextTask.takeIf { done },
        completionStart = completionStart.takeIf { done },
        priority = { PriorityText(task.priority) },
        schedule = {
            val label = if (done) task.completedAt?.let { taskDetailTimestamp(it, LocalUse24HourTime.current) } else null
            Text(label ?: task.scheduleDateTimeLabel(LocalUse24HourTime.current) ?: "Unscheduled",
                Modifier.weight(1f), color = Muted, fontFamily = SecondaryFontFamily, fontSize = 10.sp,
                lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
        },
        focusAction = {
            if (!done && canComplete) TaskFocusButton(true) { visit("Energy/${task.id}") }
        },
        completionAction = {
            if (canComplete) TaskCompletionCheckbox(task, onToggle = complete) else TaskCheckboxMark(done)
        }
    ) {
        val details = buildList {
            plan.forTask(task).estimateFor(task)?.let { add("$it min") }
            if (noteCount > 0) add(if (noteCount == 1) "1 note" else "$noteCount notes")
        }
        if (details.isNotEmpty()) BodyCaption(details.joinToString(" · "))
    }
}
