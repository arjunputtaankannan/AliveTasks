package com.example.alivetasks.ui.library
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.util.parseLocalDateOrNull
import com.example.alivetasks.widget.HomeScreenShortcuts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import com.example.alivetasks.ui.text.replaceNoteBlockTarget
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.example.alivetasks.util.RecurrenceHelper
import org.json.JSONArray

@Composable
internal fun LibraryDetailPage(
    kind: String, id: String, tasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>, deletedNotes: List<NoteWithRelatedNames>, plan: DayPlan,
    vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit, access: NoteAccess,
    scroll: LazyListState, feedback: SnackbarHostState
) {
    val project = projects.find { it.project.id == id }
    val note = notes.find { it.note.id == id } ?: deletedNotes.find { it.note.id == id }
    when {
        kind == "Project" && project != null ->
            ProjectDetailScreen(project, tasks, notes, plan, vm, visit, back, scroll, feedback)
        kind == "Note" && note != null -> {
            var editing by remember(id) { mutableStateOf(false) }
            // Keep unfinished edits in memory only when the vault locks.
            val memory = remember(id, editing) { NoteDraftMemory() }
            val locked = note.note.isEncrypted && access.unlockedId != id
            Column(if (locked) Modifier.fillMaxSize().statusBarsPadding().padding(24.dp) else Modifier.fillMaxSize()) {
                NoteVaultGate(note.note, access, vm, back, hasDraft = memory.draft?.dirty == true) { body, changeLock ->
                    NoteDetailScreen(note, tasks, vm, visit, back, body, changeLock, scroll, feedback) { editing = true }
                    if (editing) NoteDraftScreen(note.note, body, note.note.projectId, projects, tasks, vm,
                        back = { editing = false }, memory = memory)
                }
            }
        }
        else -> DetailPage(scroll, feedback, header = { ThemedBackButton("← BACK", back) }, footer = {}) {
            item { BodyCaption("$kind unavailable") }
        }
    }
}

@Composable
private fun DetailCard(content: @Composable ColumnScope.() -> Unit) {
    ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun DetailDates(created: Long, modified: Long) {
    val use24 = LocalUse24HourTime.current
    DetailProperty("Created", taskDetailTimestamp(created, use24), enabled = false) {}
    TasksDivider()
    DetailProperty("Last modified", taskDetailTimestamp(modified, use24), enabled = false) {}
}

@Composable
private fun ProjectDetailScreen(
    entry: ProjectWithStats, tasks: List<TaskWithRelatedNames>, notes: List<NoteWithRelatedNames>,
    plan: DayPlan, vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit,
    scroll: LazyListState, feedback: SnackbarHostState
) {
    val project = entry.project
    val archived = project.archivedAt != null
    var editing by rememberSaveable(project.id) { mutableStateOf(false) }
    var showOpen by rememberSaveable(project.id) { mutableStateOf(true) }
    var showDone by rememberSaveable(project.id) { mutableStateOf(false) }
    var showNotes by rememberSaveable(project.id) { mutableStateOf(true) }
    var showMilestones by rememberSaveable(project.id) { mutableStateOf(true) }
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
    val noteCounts = remember(notes) { notes.flatMap { it.note.links() }.groupingBy { it }.eachCount() }
    fun toggleArchive() {
        vm.updateProject(project.copy(archivedAt = if (archived) null else System.currentTimeMillis()))
        back()
    }
    DetailPage(scroll, feedback, header = {
        LibraryBack("← BACK", back) {
            DetailOptionsMenu("Project options") { dismiss ->
                if (!archived) {
                    TaskViewMenuOption("Edit project") { dismiss(); editing = true }
                    TaskViewMenuOption("Add task") { dismiss(); visit("Create project task/${project.id}") }
                    TaskViewMenuOption("Add note") { dismiss(); visit("Create project note/${project.id}") }
                    TasksDivider(Modifier.padding(horizontal = 16.dp))
                }
                TaskViewMenuOption(if (archived) "Restore project" else "Archive project") { dismiss(); toggleArchive() }
            }
        }
    }, footer = {
        if (archived) DetailEditAction("Restore project", ::toggleArchive)
        else {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FActionButton("+ Task", Modifier.weight(1f), primary = false) { visit("Create project task/${project.id}") }
                FActionButton("+ Note", Modifier.weight(1f), primary = false) { visit("Create project note/${project.id}") }
            }
            DetailEditAction("Edit project") { editing = true }
        }
    }, clipScrollContentToSafeArea = true) {
        item {
            DetailCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Caption(if (archived) "ARCHIVED PROJECT" else "PROJECT")
                    project.endDate?.let { Caption("DUE ${shortDate(it).uppercase()}") }
                }
                ItemIconTitle(project.emoji) { DayThreadHeading(project.name) }
                project.description?.takeIf(String::isNotBlank)?.let {
                    Text(it, color = Ink, fontFamily = ManropeFamily, fontSize = 15.sp, lineHeight = 22.sp)
                }
                BodyCaption("${entry.completedTasks} of ${entry.totalTasks} tasks complete")
                if (entry.totalTasks > 0) Meter(entry.completedTasks, entry.totalTasks, track = Ink.copy(alpha = .12f))
            }
        }
        if (open.isEmpty() && done.isEmpty()) item {
            BodyCaption(if (archived) "No linked tasks." else "Use + Task to create a task or Edit project to link existing tasks.",
                Modifier.padding(top = 16.dp))
        }
        if (open.isNotEmpty()) {
            item { TaskGroupHeader("Open", open.size, showOpen) { showOpen = !showOpen } }
            if (showOpen) items(open, key = { "open-${it.task.id}" }) {
                ProjectWorkRow(it.task, plan, noteCounts[it.task.id] ?: 0, visit)
            }
        }
        if (steps.isNotEmpty()) {
            item { TaskGroupHeader("Milestones", steps.size, showMilestones) { showMilestones = !showMilestones } }
            if (showMilestones) items(steps) { milestone ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskCheckboxMark(milestone.completedAt != null)
                    Text(milestone.title, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
                    milestone.plannedAt?.let { Caption(shortDate(it)) }
                }
            }
        }
        if (projectNotes.isNotEmpty()) {
            item { TaskGroupHeader("Notes", projectNotes.size, showNotes) { showNotes = !showNotes } }
            if (showNotes) items(projectNotes, key = { "note-${it.note.id}" }) { linked ->
                NoteDetailLink(if (linked.note.isEncrypted) "Locked note" else linked.note.title.ifBlank { "Untitled note" },
                    CaptureLink.NOTE.icon) { visit("Note/${linked.note.id}") }
            }
        }
        if (done.isNotEmpty()) {
            item { TaskGroupHeader("Done", done.size, showDone) { showDone = !showDone } }
            if (showDone) items(done, key = { "done-${it.task.id}" }) {
                ProjectWorkRow(it.task, plan, noteCounts[it.task.id] ?: 0, visit)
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
}

@Composable
private fun ProjectWorkRow(task: Task, plan: DayPlan, noteCount: Int, visit: (String) -> Unit) {
    val done = task.status == "Done"
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable { visit("Task/${task.id}") }.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (done) Caption("DONE" + (task.completedAt?.let { " · ${shortTimestamp(it)}" } ?: ""))
            else PriorityText(task.priority)
            Text(task.taskName, color = if (done) Muted else Ink, fontFamily = ManropeFamily,
                fontSize = 18.sp, lineHeight = 24.sp)
            val details = buildList {
                add(task.scheduleDateTimeLabel(LocalUse24HourTime.current) ?: "Unscheduled")
                plan.forTask(task).estimateFor(task)?.let { add("$it min") }
                if (noteCount > 0) add(if (noteCount == 1) "1 note" else "$noteCount notes")
            }
            BodyCaption(details.joinToString(" · "))
        }
        if (done) CompletionTick(Muted) else TaskFocusButton(true) { visit("Energy/${task.id}") }
    }
    TasksDivider()
}

@Composable
internal fun FActionButton(label: String, modifier: Modifier = Modifier, primary: Boolean = true, action: () -> Unit) {
    Surface(
        modifier.height(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .builtInGlassButtonFace(HomeControlRadius, emphasized = primary).appHapticClickable(onClick = action),
        color = glassAwareButtonContainerColor(if (primary) ActionFill else Tile),
        shape = RoundedCornerShape(HomeControlRadius)
    ) {
        Box(contentAlignment = Alignment.Center) { Text(label, color = if (primary) ActionLabel else Ink, fontFamily = ManropeFamily, fontSize = 13.sp) }
    }
}

@Composable
private fun DetailOptionsMenu(
    label: String, enabled: Boolean = true, options: @Composable (dismiss: () -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(enabled = enabled, role = Role.Button, onClickLabel = label) { expanded = true },
            contentAlignment = Alignment.Center) {
            Text("•••", color = Muted, fontSize = 18.sp)
        }
        ThreadDropdownMenu(expanded, { expanded = false }, containerColor = Paper, radius = 16.dp) {
            options { expanded = false }
        }
    }
}

@Composable
internal fun TaskDetailPage(
    entry: TaskWithRelatedNames?, essentialId: String?, notes: NotesFeedState,
    today: LocalDate, plan: DayPlan, timer: ThreadTimer, vm: MainViewModel,
    visit: (String) -> Unit, back: () -> Unit, complete: (TaskWithRelatedNames) -> Unit,
    scroll: LazyListState, feedbackHost: SnackbarHostState, endFocus: () -> Unit
) {
    val taskId = entry?.task?.id
    val linked = remember(notes.notes, taskId) {
        if (taskId == null) emptyList() else notes.notes.filter { taskId in it.note.links() }
    }
    DetailPage(scroll, feedbackHost, header = {
        if (entry == null) ThemedBackButton("← BACK", back)
        else TaskDetailHeader(entry.task, when {
            !notes.loaded -> null
            linked.isEmpty() -> "Add a note"
            else -> "Open note"
        }, vm, visit, back)
    }, footer = {
        if (entry != null) {
            TaskActions(entry.task, timer, vm, visit, endFocus) { complete(entry) }
            if (entry.task.deletedAt == null) DetailEditAction("Edit task") { visit("Edit task/${entry.task.id}") }
        }
    }) {
        item {
            if (entry != null) TaskDetailScreen(entry, essentialId, notes, today, plan, vm, visit, linked, timer)
            else BodyCaption("Task unavailable")
        }
    }
}

@Composable
private fun DetailPage(
    scroll: LazyListState, feedbackHost: SnackbarHostState, header: @Composable () -> Unit,
    footer: @Composable ColumnScope.() -> Unit,
    clipScrollContentToSafeArea: Boolean = false,
    content: LazyListScope.() -> Unit
) {
    val pageModifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
        .then(if (clipScrollContentToSafeArea) Modifier.clipToBounds() else Modifier)
    Column(pageModifier) {
        Box(Modifier.fillMaxWidth().padding(start = 26.dp, end = 26.dp, top = 14.dp)) { header() }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), state = scroll,
                contentPadding = PaddingValues(start = 26.dp, end = 26.dp, top = 16.dp, bottom = 14.dp),
                content = content)
            ThreadFeedbackHost(feedbackHost, Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 12.dp))
        }
        Column(Modifier.fillMaxWidth().padding(start = 26.dp, end = 26.dp, bottom = 22.dp), content = footer)
    }
}

@Composable
private fun TaskDetailHeader(
    task: Task, noteAction: String?, vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit
) {
    val archived = task.deletedAt != null
    val canSchedule = !archived && task.status != "Done"
    val feedback = LocalThreadFeedback.current
    LibraryBack("← BACK", back) {
        DetailOptionsMenu("Task options") { dismiss ->
            if (!archived) {
                TaskViewMenuOption("Edit task") { dismiss(); visit("Edit task/${task.id}") }
                TaskViewMenuOption(if (task.projectId == null) "Assign project" else "Change project") {
                    dismiss()
                    visit("Assign project/${task.id}")
                }
                if (noteAction != null) TaskViewMenuOption(noteAction) {
                    dismiss()
                    visit("Task notes/${task.id}")
                }
                if (canSchedule && task.dueStartDate != null) TaskViewMenuOption("Move to Inbox") {
                    dismiss()
                    vm.setDayThreadSchedule(task.id, null, null, null, repeatRule = RecurrenceHelper.NONE) {
                        feedback(if (it) "Moved to Inbox" else "Couldn’t move task")
                    }
                }
                TasksDivider(Modifier.padding(horizontal = 16.dp))
            }
            TaskViewMenuOption(if (archived) "Restore task" else "Archive task") {
                dismiss()
                if (archived) vm.restoreTask(task.id) else vm.deleteTask(task.id)
            }
        }
    }
}

@Composable
private fun TaskDetailScreen(
    item: TaskWithRelatedNames, essentialId: String?, notes: NotesFeedState,
    today: LocalDate, plan: DayPlan, vm: MainViewModel, visit: (String) -> Unit, linked: List<NoteWithRelatedNames>,
    timer: ThreadTimer
) {
    val task = item.task
    val isEssential = essentialId == task.id
    val use24HourTime = LocalUse24HourTime.current
    val statusLabel = if (task.deletedAt != null) "Archived · ${task.status}" else task.status
    val archived = task.deletedAt != null
    val canSchedule = !archived && task.status != "Done"
    val feedback = LocalThreadFeedback.current
    val openNote = { visit("Task notes/${task.id}") }
    ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                if (archived || task.status == "Done") {
                    val scheduledEnd = task.dueEndDate ?: task.dueStartDate
                    val historical = task.status == "Done" && scheduledEnd?.let { it < today.toString() } == true
                    PriorityText(task.priority)
                }
                else HomePriorityDropdown(task.priority) { priority ->
                    vm.setTaskPriority(task.id, priority) { saved ->
                        if (!saved) feedback("Couldn’t update priority. Try again.")
                    }
                }
                Caption(statusLabel.uppercase())
            }
            ItemIconTitle(task.emoji) { DayThreadHeading(task.taskName) }
            task.taskDescription?.takeIf(String::isNotBlank)?.let { description ->
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(description, color = Ink, fontFamily = ManropeFamily, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }
            if (isEssential) BodyCaption("Today’s Essential")
        }
    }
    Spacer(Modifier.height(16.dp))
    val taskPlan = remember(plan, task.dueStartDate, task.dueEndDate) { plan.forTask(task) }
    val estimated = taskPlan.estimateFor(task)
    val canEstimate = canSchedule && taskPlan.date >= LocalDate.now()
    var editingEstimate by rememberSaveable(task.id) { mutableStateOf(false) }
    if (editingEstimate && canEstimate) {
        EstimateMinutesDialog(estimated, dismiss = { editingEstimate = false }) { minutes ->
            taskPlan.setEstimate(task, minutes)
            editingEstimate = false
            feedback("Estimate saved")
        }
    }
    val reminder = task.reminderTimeMillis?.let { timestamp ->
        val mode = when (task.reminderMode) {
            "ALARM" -> "Alarm"
            "CALL" -> "Call"
            else -> "Notification"
        }
        "$mode · ${taskDetailTimestamp(timestamp, use24HourTime)}"
    }
    val facts = listOfNotNull(
        RecurrenceHelper.getShortLabel(task.recurrenceRule)?.let { "Repeats" to RecurrenceHelper.getLabel(task.recurrenceRule) },
        reminder?.let { "Reminder" to it },
        "Created" to taskDetailTimestamp(task.createdTime, use24HourTime),
        "Last modified" to taskDetailTimestamp(task.lastEditedTime, use24HourTime)
    )
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            TaskScheduleRow(task, today, canSchedule) { from, until, start, end, repeat ->
                vm.setDayThreadSchedule(task.id, from, start, end, until, repeat) {
                    feedback(if (it) "Schedule updated" else "Couldn’t update schedule")
                }
            }
            TasksDivider()
            DetailProperty("Estimate", estimated?.let { "$it min" } ?: if (canEstimate) "Set estimate" else "No estimate",
                enabled = canEstimate) { editingEstimate = true }
            val recorded = timer.recordedMillis(task.id)
            val sessions = timer.history(task.id)
            TasksDivider()
            DetailProperty("Actual focus", recorded.takeIf { it > 0 }?.let(::focusDurationLabel) ?: "No sessions recorded",
                enabled = false) {}
            if (sessions.isNotEmpty()) {
                var showSessions by rememberSaveable(task.id) { mutableStateOf(false) }
                TasksDivider()
                DetailProperty("Focus history", "${sessions.size} sessions") { showSessions = !showSessions }
                if (showSessions) {
                    sessions.asReversed().forEach { session ->
                        BodyCaption("${taskDetailTimestamp(session.endedAt, use24HourTime)} · ${focusDurationLabel(session.elapsedMillis)}",
                            Modifier.padding(vertical = 6.dp))
                    }
                    val earlier = recorded - sessions.sumOf { it.elapsedMillis }
                    if (earlier > 0) BodyCaption("${focusDurationLabel(earlier)} recorded before session history")
                }
            }
            TasksDivider()
            DetailProperty("Project", item.projectName ?: if (archived) "None" else "Assign project",
                enabled = !archived || item.projectName != null) {
                visit(if (item.projectName != null) "Project/${task.projectId}" else "Assign project/${task.id}")
            }
            if (linked.isEmpty()) {
                TasksDivider()
                DetailProperty("Note", when {
                    !notes.loaded -> "Loading…"
                    archived -> "None"
                    else -> "Add a note"
                }, enabled = !archived && notes.loaded, action = openNote)
            }
            linked.forEach { entry ->
                val note = entry.note
                TasksDivider()
                DetailProperty("Note", if (note.isEncrypted) "Locked note" else note.title.ifBlank { "Untitled note" },
                    preview = if (note.isEncrypted) null else notes.previews[note.id]) { visit("Note/${note.id}") }
            }
            facts.forEach { (label, value) ->
                TasksDivider()
                DetailProperty(label, value, enabled = false) {}
            }
        }
    }
    if (task.subtasks.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Caption("SMALL STEPS · ${task.completedSubtasksCount} OF ${task.totalSubtasksCount}")
        Spacer(Modifier.height(8.dp))
        task.subtasks.forEach { subtask ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { vm.toggleSubtaskCompletion(task.id, subtask.id) }, verticalAlignment = Alignment.CenterVertically) {
                TaskCheckboxMark(subtask.isDone)
                Spacer(Modifier.width(8.dp))
                Text(subtask.title, color = if (subtask.isDone) Muted else Ink, fontFamily = ManropeFamily, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun TaskActions(task: Task, timer: ThreadTimer, vm: MainViewModel, visit: (String) -> Unit, endFocus: () -> Unit, complete: () -> Unit) {
    val focusActive = timer.taskId == task.id
    Spacer(Modifier.height(16.dp))
    if (focusActive) {
        Caption(if (timer.deadline == 0L) "FOCUS PAUSED · READY TO RESUME" else "FOCUS IN PROGRESS")
        Spacer(Modifier.height(8.dp))
    }
    if (task.deletedAt != null) {
        FActionButton("Restore task", Modifier.fillMaxWidth()) { vm.restoreTask(task.id) }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (focusActive) {
                FActionButton("Open focus", Modifier.weight(1f)) { visit("Energy/${task.id}") }
                FActionButton("End session", Modifier.weight(1f), primary = false, action = endFocus)
            } else if (task.status != "Done") FActionButton("Start focus", Modifier.weight(1f)) { visit("Energy/${task.id}") }
            FActionButton(if (task.status == "Done") "Reopen" else "Mark done", Modifier.weight(1f), primary = false, action = complete)
        }
    }
}

@Composable
private fun DetailProperty(
    label: String, value: String, enabled: Boolean = true, preview: String? = null,
    action: () -> Unit
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
        .then(if (enabled) Modifier.appHapticClickable(role = Role.Button, onClick = action) else Modifier)
        .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.width(88.dp), color = Muted, fontFamily = ManropeFamily, fontSize = 13.sp)
        Column(Modifier.weight(1f)) {
            Text(value, color = Ink, fontSize = 14.sp, fontFamily = ManropeFamily, lineHeight = 20.sp)
            if (!preview.isNullOrBlank()) Text(preview, color = Muted, fontSize = 12.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp)
        }
        if (enabled) Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun TaskScheduleRow(
    task: Task, today: LocalDate, enabled: Boolean,
    save: (String, String, String?, String?, String) -> Unit
) {
    val use24 = LocalUse24HourTime.current
    fun time(raw: String?) = raw?.takeIf(String::isNotBlank)?.let { parseThreadTime(it)?.formatThreadTime(use24) ?: it }
    val date = listOfNotNull(task.dueStartDate, task.dueEndDate).distinct().joinToString(" – ") {
        it.parseLocalDateOrNull()?.format(DateTimeFormatter.ofPattern("d MMM yyyy")) ?: it
    }
    val start = time(task.startTime)
    val end = time(task.endTime)
    val range = when {
        start != null && end != null -> "$start – $end"
        end != null -> "Ends at $end"
        else -> start
    }
    val label = listOfNotNull(date.takeIf(String::isNotBlank), range).joinToString(" · ")
        .ifBlank { if (enabled) "Set date and time" else "Unscheduled" }
    ListScheduleButton(task, today, null, enabled = enabled, trigger = { open ->
        DetailProperty("Schedule", label, enabled, action = open)
    }) { from, until, first, last, repeat ->
        save(from.toString(), until.toString(), first?.toString(), last?.toString(), repeat)
    }
}

internal fun taskDetailTimestamp(value: Long, use24HourTime: Boolean): String =
    formatThreadTimestamp(value, use24HourTime, TimestampStyle.FULL_DATE_TIME)

@Composable
private fun DetailEditAction(label: String, edit: () -> Unit) {
    Spacer(Modifier.height(16.dp))
    FActionButton(label, Modifier.fillMaxWidth(), action = edit)
}

@Composable
private fun NoteDetailScreen(
    entry: NoteWithRelatedNames, tasks: List<TaskWithRelatedNames>, vm: MainViewModel,
    visit: (String) -> Unit, back: () -> Unit, body: String, changeLock: () -> Unit,
    scroll: LazyListState, feedback: SnackbarHostState, editNote: () -> Unit
) {
    val note = entry.note
    val archived = note.deletedAt != null
    val context = androidx.compose.ui.platform.LocalContext.current
    val shortcutFeedback = LocalThreadFeedback.current
    val linkedTasks = remember(tasks, note.taskId, note.taskIdsJson) {
        val ids = note.links()
        tasks.filter { it.task.id in ids }
    }
    var savingBody by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun updateBody(error: String, save: suspend () -> Boolean) {
        if (!savingBody) {
            savingBody = true
            saveError = null
            scope.launch {
                if (!save()) saveError = error
                savingBody = false
            }
        }
    }
    DetailPage(scroll, feedback, header = {
        LibraryBack("← BACK", back) {
            DetailOptionsMenu("Note options") { dismiss ->
                if (archived) {
                    TaskViewMenuOption("Restore note") { dismiss(); vm.restoreNote(note.id) }
                } else {
                    TaskViewMenuOption("Edit note") { dismiss(); editNote() }
                    TaskViewMenuOption(if (note.isPinned) "Remove favorite" else "Add favorite") {
                        dismiss()
                        vm.toggleNotePinned(note.id, !note.isPinned)
                    }
                    TaskViewMenuOption(if (note.isEncrypted) "Remove note lock" else "Lock note") {
                        dismiss()
                        changeLock()
                    }
                    if (HomeScreenShortcuts.isSupported(context)) {
                        TaskViewMenuOption("Add to home screen") {
                            dismiss()
                            if (!HomeScreenShortcuts.pin(context, note)) shortcutFeedback("Could not add shortcut")
                        }
                    }
                    TasksDivider(Modifier.padding(horizontal = 16.dp))
                    TaskViewMenuOption("Archive note") { dismiss(); vm.deleteNote(note.id); back() }
                }
            }
        }
    }, footer = {
        if (archived) DetailEditAction("Restore note") { vm.restoreNote(note.id) }
        else DetailEditAction("Edit note", editNote)
    }) {
        item {
            DetailCard {
                Caption(buildList {
                    add("NOTE")
                    if (note.isPinned) add("FAVORITE")
                    if (note.isEncrypted) add("LOCKED")
                    if (archived) add("ARCHIVED")
                }.joinToString(" · "))
                ItemIconTitle(note.emoji) { DayThreadHeading(note.title.ifBlank { "Untitled" }) }
                if (archived) NoteBlocks(body, detailed = true)
                else {
                    NoteBlocks(
                        body, detailed = true, onEdit = editNote,
                        replaceTarget = { block, replacement ->
                            updateBody("Could not update the attachment or link. Try editing the note.") {
                                val updated = replaceNoteBlockTarget(body, block, replacement)
                                updated != null && persistNoteBody(vm, note, updated)
                            }
                        },
                        replaceImages = !note.isEncrypted
                    ) { lineIndex ->
                        updateBody("Could not update the checklist.") { persistNoteChecklist(vm, note, body, lineIndex) }
                    }
                    saveError?.let { Text(it, color = RailRed) }
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            ThreadGlassPanel(16.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    if (entry.projectName != null && note.projectId != null) {
                        DetailProperty("Project", entry.projectName) { visit("Project/${note.projectId}") }
                        TasksDivider()
                    }
                    linkedTasks.forEach { linked ->
                        DetailProperty("Task", linked.task.taskName) { visit("Task/${linked.task.id}") }
                        TasksDivider()
                    }
                    DetailDates(note.createdTime, note.lastEditedTime)
                }
            }
        }
    }
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
internal fun noteReadingFont(weight: FontWeight = FontWeight.Normal): FontFamily =
    if (android.os.Build.VERSION.SDK_INT >= 26) remember(weight) {
        FontFamily(Font(com.example.alivetasks.R.font.manrope_variable, weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))))
    } else ManropeFamily

@Composable
internal fun NoteDetailLink(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, open: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable(onClick = open).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Accent, modifier = Modifier.size(18.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
            Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(13.dp))
        }
    }
    TasksDivider()
}

internal fun shortTimestamp(value: Long): String =
    formatThreadTimestamp(value, use24HourTime = true, TimestampStyle.DATE_ONLY)

@Composable
internal fun collectionTimestamp(value: Long): String = runCatching {
    formatThreadTimestamp(value, LocalUse24HourTime.current, TimestampStyle.CONTEXTUAL_DATE_TIME)
}.getOrDefault("")

internal fun Note.links(): Set<String> = buildSet {
    taskId?.let(::add)
    runCatching { JSONArray(taskIdsJson ?: "[]") }.getOrNull()?.let { ids ->
        for (i in 0 until ids.length()) add(ids.optString(i))
    }
}

private fun LazyListScope.noteRows(notes: List<NoteWithRelatedNames>, visit: (String) -> Unit) {
    items(notes, key = { "note-" + it.note.id }) {
        Record(if (it.note.isEncrypted) "Locked note" else it.note.title.ifBlank { "Untitled" },
            it.projectName.orEmpty()) { visit("Note/${it.note.id}") }
    }
}
