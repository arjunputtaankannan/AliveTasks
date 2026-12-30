package com.example.alivetasks.ui.projects
import com.example.alivetasks.reminder.decodeReminderRules
import com.example.alivetasks.reminder.encodeReminderRules
import com.example.alivetasks.reminder.shiftReminderRules
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.alivetasks.ui.icons.ModernIcons
import java.time.LocalDate
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import com.example.alivetasks.util.parseLocalDateOrNull

@Composable
internal fun ProjectScheduleButton(
    project: Project,
    vm: MainViewModel,
    enabled: Boolean,
    trigger: @Composable (() -> Unit) -> Unit
) {
    val startDate = project.startDate ?: project.endDate
    val schedule = Task(id = project.id, taskName = project.name,
        dueStartDate = startDate, dueEndDate = project.endDate, startTime = project.startTime)
    ListScheduleButton(schedule, LocalDate.now(), null, enabled = enabled, dateOnly = true, trigger = trigger) { start, end, _, _, _ ->
        vm.updateProject(project.copy(startDate = start.toString(), endDate = end.toString(),
            reminderRulesJson = shiftReminderRules(project.reminderRulesJson, startDate, start.toString(), end.toString())))
    }
}

@Composable
internal fun ProjectDetailScreen(
    entry: ProjectWithStats, tasks: List<TaskWithRelatedNames>, notes: List<NoteWithRelatedNames>,
    plan: DayPlan, vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit,
    scroll: LazyListState, feedback: SnackbarHostState, railCompletions: Map<String, Float>,
    complete: (TaskWithRelatedNames) -> Unit
) {
    val project = entry.project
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
            vm.updateProject(project.copy(reminderTimeMillis = time, reminderMode = mode,
                reminderRulesJson = encodeReminderRules(rules)))
            editingReminder = false
        }
    }
    var showNotes by rememberSaveable(project.id) { mutableStateOf(true) }
    var milestoneName by rememberSaveable(project.id) { mutableStateOf<String?>(null) }
    var editingMilestoneDates by rememberSaveable(project.id) { mutableStateOf(false) }
    val pickMilestoneDate = LocalThemedDatePicker.current
    val milestones by vm.projectMilestones.collectAsStateWithLifecycle()
    val steps = remember(milestones, project.id) {
        milestones.filter { it.projectId == project.id }.sortedBy { it.position }
    }
    val (done, open) = remember(tasks, project.id) {
        tasks.filter { it.task.projectId == project.id && it.task.deletedAt == null }
            .sortedWith(compareBy<TaskWithRelatedNames>({ !it.task.status.equals("In progress", true) },
                { it.task.dueStartDate ?: "9999" }, { it.task.startTime ?: "24:00" }, { it.task.createdTime }))
            .partition { it.task.status == "Done" }
    }
    val projectNotes = remember(notes, project.id) { notes.filter { it.note.projectId == project.id } }
    val projectTasks = done.sortedBy { it.task.completedAt ?: plan.completedAt(it.task.id) } + open
    val taskNotes = remember(notes, open, done, project.id) {
        val taskIds = (open + done).mapTo(mutableSetOf()) { it.task.id }
        notes.filter { it.note.projectId != project.id && it.note.links().any(taskIds::contains) }
    }
    val noteCounts = remember(notes) { notes.flatMap { it.note.links() }.groupingBy { it }.eachCount() }
    fun toggleArchive() {
        vm.updateProject(project.copy(archivedAt = if (archived) null else System.currentTimeMillis()))
        back()
    }
    DetailPage(scroll, feedback, header = {
        LibraryBack("← BACK", back) {
            DetailOptionsMenu("Project options") { dismiss ->
                HomeFocusProjectMenuOption(project, dismiss)
                if (!archived) TaskViewMenuOption("Edit project", icon = ModernIcons.PenNib) { dismiss(); editing = true }
                if (!archived && steps.isNotEmpty()) {
                    TaskViewMenuOption("Milestone dates", icon = ModernIcons.RoundedCalendar) {
                        dismiss()
                        editingMilestoneDates = true
                    }
                }
                TaskViewMenuOption(if (archived) "Restore project" else "Archive project",
                    icon = if (archived) ModernIcons.Restore else ModernIcons.Archive) { dismiss(); toggleArchive() }
            }
        }
    }, footer = {
        if (archived) DetailEditAction("Restore project", icon = ModernIcons.Restore, edit = ::toggleArchive)
        else {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FActionButton("Add task", Modifier.weight(1f), primary = false, icon = ModernIcons.RoundedTasks) { visit("Create project task/${project.id}") }
                FActionButton("Add note", Modifier.weight(1f), primary = false, icon = ModernIcons.RoundedNote) { visit("Create project note/${project.id}") }
                FActionButton("Add milestone", Modifier.weight(1f), primary = false, icon = ModernIcons.MilestoneFlag) { milestoneName = "" }
            }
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
                            vm.updateProject(project.copy(priority = priority))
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
                    ProjectScheduleButton(project, vm, enabled = !archived) { open ->
                        DetailProperty("Schedule", listOfNotNull(project.startDate, project.endDate).distinct()
                            .joinToString(" – ", transform = ::shortDate).ifBlank { "Set dates" },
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
                            vm.updateProject(project.copy(reminderTimeMillis = null, reminderRulesJson = "[]"))
                        }, leadingIcon = ModernIcons.Bell) { editingReminder = true }
                    }
                }
            }
        }
        if (steps.isNotEmpty()) item {
            Spacer(Modifier.height(12.dp))
            ProjectMilestoneTrail(steps, enabled = !archived, editDates = { editingMilestoneDates = true }) { step ->
                vm.toggleProjectMilestone(step.id, step.completedAt == null)
            }
        }
        if (projectTasks.isEmpty()) item {
            CollectionEmptyContent("No tasks in this project yet.",
                Modifier.fillMaxWidth().heightIn(min = 116.dp),
                detail = if (archived) "Restore the project to add tasks." else "Use Add task below to start planning this project.")
        } else {
            item { Caption("TASKS", Modifier.padding(top = 16.dp, bottom = 8.dp)) }
            itemsIndexed(projectTasks, key = { _, entry -> "task-${entry.task.id}" }) { index, entry ->
                Box(Modifier.animateItem()) {
                    ProjectWorkRow(entry.task, projectTasks.getOrNull(index + 1)?.task, railCompletions[entry.task.id],
                        plan, noteCounts[entry.task.id] ?: 0, visit, !archived) { complete(entry) }
                }
            }
        }
        if (projectNotes.isNotEmpty() || taskNotes.isNotEmpty()) {
            item { TaskGroupHeader("Notes", projectNotes.size + taskNotes.size, showNotes) { showNotes = !showNotes } }
            if (showNotes) {
                listOf("PROJECT NOTES" to projectNotes, "TASK NOTES" to taskNotes).forEach { (label, entries) ->
                    if (entries.isNotEmpty()) {
                        item { Caption(label) }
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
    if (editing) ProjectCaptureSheet(vm, tasks, dismiss = { editing = false }, original = project)
    if (editingMilestoneDates && !archived) {
        ThreadAlertDialog(
            onDismissRequest = { editingMilestoneDates = false },
            title = { Text("Milestone dates") },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    steps.forEach { step ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                TaskViewMenuOption(
                                    step.title,
                                    detail = step.plannedAt?.let(::shortDate) ?: "Set date",
                                    icon = ModernIcons.RoundedCalendar
                                ) {
                                    editingMilestoneDates = false
                                    pickMilestoneDate(step.plannedAt.parseLocalDateOrNull() ?: LocalDate.now()) { date ->
                                        vm.setMilestonePlannedDate(step.id, date.toString())
                                    }
                                }
                            }
                            if (step.plannedAt != null) {
                                HapticIconButton(onClick = { vm.setMilestonePlannedDate(step.id, null) }) {
                                    Icon(ModernIcons.CircledClose, "Clear date for ${step.title}", tint = Muted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { DialogConfirmButton("Done") { editingMilestoneDates = false } }
        )
    }
    milestoneName?.let { name ->
        ThreadAlertDialog(
            onDismissRequest = { milestoneName = null },
            title = { Text("Add milestone") },
            text = { OutlinedTextField(name, { milestoneName = it }, singleLine = true,
                label = { Text("Milestone name") }, shape = RoundedCornerShape(HomeControlRadius)) },
            dismissButton = { HapticTextButton(onClick = { milestoneName = null }) { Text("Cancel") } },
            confirmButton = {
                DialogConfirmButton("Add", enabled = name.isNotBlank()) {
                    vm.saveProjectMilestone(ProjectMilestone(projectId = project.id, title = name.trim(),
                        position = (steps.maxOfOrNull { it.position } ?: -1) + 1))
                    milestoneName = null
                }
            }
        )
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
