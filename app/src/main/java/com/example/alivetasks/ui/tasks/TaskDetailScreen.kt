package com.example.alivetasks.ui.tasks

import com.example.alivetasks.reminder.decodeReminderRules
import com.example.alivetasks.reminder.encodeReminderRules
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.util.parseLocalDateOrNull
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.example.alivetasks.util.RecurrenceHelper

@Composable
internal fun TaskDetailPage(
    entry: TaskWithRelatedNames?, notes: NotesFeedState,
    today: LocalDate, plan: DayPlan, timer: ThreadTimer, vm: MainViewModel,
    visit: (String) -> Unit, back: () -> Unit, complete: (TaskWithRelatedNames) -> Unit,
    scroll: LazyListState, feedbackHost: SnackbarHostState, projectEmoji: String?,
    endFocus: () -> Unit, changeNote: (String, String) -> Unit
) {
    val taskId = entry?.task?.id
    val linked = remember(notes.notes, taskId) {
        if (taskId == null) emptyList() else notes.notes.filter { taskId in it.note.links() }
    }
    DetailPage(scroll, feedbackHost, header = {
        if (entry == null) ThemedBackButton("← BACK", back)
        else TaskDetailHeader(entry.task, linked, vm, visit, back) { noteId -> changeNote(entry.task.id, noteId) }
    }, footer = {
        if (entry != null) {
            TaskActions(entry.task, timer, vm, visit, endFocus) { complete(entry) }
        }
    }) {
        item {
            if (entry != null) TaskDetailScreen(entry, notes, today, plan, vm, visit, linked, timer, projectEmoji) { complete(entry) }
            else BodyCaption("Task unavailable")
        }
    }
}

@Composable
private fun TaskDetailHeader(
    task: Task, linked: List<NoteWithRelatedNames>, vm: MainViewModel,
    visit: (String) -> Unit, back: () -> Unit, changeNote: (String) -> Unit
) {
    val archived = task.deletedAt != null
    val canSchedule = !archived && task.status != "Done"
    val feedback = LocalThreadFeedback.current
    var duplicating by remember(task.id) { mutableStateOf(false) }
    LibraryBack("← BACK", back) {
        if (!archived) DetailOptionsMenu("Task options") { dismiss ->
            if (task.status == "Done") TaskViewMenuOption("Edit task", icon = ModernIcons.PenNib) { dismiss(); visit("Edit task/${task.id}") }
            if (task.projectId != null) TaskViewMenuOption("Change project", icon = ModernIcons.RoundedFolder) {
                dismiss()
                visit("Assign project/${task.id}")
            }
            linked.forEach { entry ->
                val note = entry.note
                val detail = if (linked.size == 1) null else if (note.isEncrypted) "Locked note"
                    else note.title.ifBlank { "Untitled note" }
                TaskViewMenuOption("Change note", detail = detail, icon = ModernIcons.RoundedNote) {
                    dismiss()
                    changeNote(note.id)
                }
            }
            if (canSchedule && task.dueStartDate != null) TaskViewMenuOption("Move to Inbox", icon = ModernIcons.Inbox) {
                dismiss()
                vm.setDayThreadSchedule(task.id, null, null, null, repeatRule = RecurrenceHelper.NONE) {
                    feedback(if (it) "Moved to Inbox" else "Couldn’t move task")
                }
            }
            TaskViewMenuOption("Duplicate task", icon = ModernIcons.Copy) {
                dismiss()
                if (!duplicating) {
                    duplicating = true
                    vm.duplicateTask(task) { id ->
                        duplicating = false
                        if (id != null) visit("Task/$id") else feedback("Couldn’t duplicate task")
                    }
                }
            }
            TaskViewMenuOption("Archive task", icon = ModernIcons.Archive) {
                dismiss()
                vm.deleteTask(task.id)
            }
        }
    }
}

@Composable
private fun TaskDetailScreen(
    item: TaskWithRelatedNames, notes: NotesFeedState,
    today: LocalDate, plan: DayPlan, vm: MainViewModel, visit: (String) -> Unit, linked: List<NoteWithRelatedNames>,
    timer: ThreadTimer, projectEmoji: String?, complete: () -> Unit
) {
    val task = item.task
    val use24HourTime = LocalUse24HourTime.current
    val statusLabel = if (task.deletedAt != null) "Archived · ${task.status}" else task.status
    val archived = task.deletedAt != null
    val canSchedule = !archived && task.status != "Done"
    val feedback = LocalThreadFeedback.current
    val openNote = { visit("Task notes/${task.id}") }
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                if (archived || task.status == "Done") {
                    PriorityText(task.priority)
                }
                else HomePriorityDropdown(task.priority) { priority ->
                    vm.setTaskPriority(task.id, priority) { saved ->
                        if (!saved) feedback("Couldn’t update priority. Try again.")
                    }
                }
                Caption(statusLabel.uppercase())
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    ItemIconTitle(task.emoji) { DayThreadHeading(task.taskName) }
                }
                if (!archived) {
                    TaskCompletionCheckbox(task, onToggle = complete)
                }
            }
            task.taskDescription?.takeIf(String::isNotBlank)?.let { description ->
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(description, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }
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
    val savedRules = decodeReminderRules(task.reminderRulesJson, task.reminderTimeMillis, task.reminderMode)
    val (nextReminder, nextMode) = savedRules.primaryReminder(task)
    val reminder = if (savedRules.size > 1) "${savedRules.size} reminders" else nextReminder?.let { timestamp ->
        val mode = when (nextMode) {
            "ALARM" -> "Alarm"
            "CALL" -> "Call"
            else -> "Notification"
        }
        "$mode · ${taskDetailTimestamp(timestamp, use24HourTime)}"
    }
    var pickingReminder by remember(task.id) { mutableStateOf(false) }
    if (pickingReminder && canSchedule) {
        TaskReminderDialog(task, task.reminderTimeMillis, task.reminderMode, task.reminderRulesJson,
            dismiss = { pickingReminder = false }) { rules ->
            val (at, mode) = rules.primaryReminder(task)
            pickingReminder = false
            vm.setTaskReminder(task.id, at, mode, encodeReminderRules(rules)) { saved ->
                feedback(if (saved) "Reminder saved" else "Couldn’t save reminder")
            }
        }
    }
    val facts = listOfNotNull(
        RecurrenceHelper.getShortLabel(task.recurrenceRule)?.let {
            Triple("Repeats", RecurrenceHelper.getLabel(task.recurrenceRule), ModernIcons.RoundedRepeat)
        },
        task.completedAt?.takeIf { task.status == "Done" }?.let {
            Triple("Completed at", taskDetailTimestamp(it, use24HourTime), ModernIcons.DoneStatus)
        },
        Triple("Created", taskDetailTimestamp(task.createdTime, use24HourTime), ModernIcons.RoundedCalendar),
        Triple("Last modified", taskDetailTimestamp(task.lastEditedTime, use24HourTime), ModernIcons.PenNib)
    )
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            TaskScheduleRow(task, today, canSchedule) { from, until, start, end, repeat ->
                vm.setDayThreadSchedule(task.id, from, start, end, until, repeat) {
                    feedback(if (it) "Schedule updated" else "Couldn’t update schedule")
                }
            }
            if (canSchedule || reminder != null) {
                TasksDivider()
                DetailReminderRow(reminder, canSchedule, reminderCount = savedRules.size, clear = {
                    vm.setTaskReminder(task.id, null, task.reminderMode, "[]") { saved ->
                        feedback(if (saved) "Reminder removed" else "Couldn’t remove reminder")
                    }
                }, leadingIcon = ModernIcons.Bell) { pickingReminder = true }
            }
            TasksDivider()
            DetailProperty("Estimate", estimated?.let { "$it min" } ?: if (canEstimate) "Set estimate" else "No estimate",
                enabled = canEstimate, leadingIcon = ModernIcons.Clock, metadata = estimated != null) { editingEstimate = true }
            if (canSchedule || task.projectId != null) {
                TasksDivider()
                DetailProperty("Project", item.projectName ?: if (task.projectId != null) "Linked project" else "Assign project",
                    enabled = !archived || item.projectName != null,
                    iconColorHex = item.projectColor,
                    leadingIcon = ModernIcons.RoundedFolder, leadingEmoji = projectEmoji) {
                    visit(if (task.projectId != null) "Project/${task.projectId}" else "Assign project/${task.id}")
                }
            }
            if (canSchedule || linked.isNotEmpty()) {
                if (linked.isEmpty()) {
                    TasksDivider()
                    DetailProperty("Note", if (notes.loaded) "Add a note" else "Loading…",
                        enabled = notes.loaded, leadingIcon = ModernIcons.RoundedNote, action = openNote)
                }
                linked.forEach { entry ->
                    val note = entry.note
                    TasksDivider()
                    DetailProperty("Note", if (note.isEncrypted) "Locked note" else note.title.ifBlank { "Untitled note" },
                        leadingIcon = if (note.isEncrypted) ModernIcons.Lock else ModernIcons.RoundedNote,
                        iconColorHex = note.colorHex.takeUnless { note.isEncrypted },
                        leadingEmoji = note.emoji.takeUnless { note.isEncrypted }) { visit("Note/${note.id}") }
                }
            }
        }
    }
    TaskDetailSubtasks(task, vm)
    Spacer(Modifier.height(16.dp))
    Caption("ACTIVITY")
    Spacer(Modifier.height(8.dp))
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            val recorded = timer.recordedMillis(task.id)
            val sessions = timer.history(task.id)
            DetailProperty("Actual focus", recorded.takeIf { it > 0 }?.let(::focusDurationLabel) ?: "No sessions recorded",
                enabled = false, leadingIcon = ModernIcons.FocusTarget, metadata = recorded > 0) {}
            if (sessions.isNotEmpty()) {
                var showSessions by rememberSaveable(task.id) { mutableStateOf(false) }
                TasksDivider()
                DetailProperty("Focus history", "${sessions.size} sessions", leadingIcon = ModernIcons.Restore, metadata = true,
                    actionIcon = if (showSessions) ModernIcons.ChevronUp else ModernIcons.ChevronDown) {
                    showSessions = !showSessions
                }
                if (showSessions) {
                    sessions.asReversed().forEach { session ->
                        BodyCaption("${taskDetailTimestamp(session.endedAt, use24HourTime)} · ${focusDurationLabel(session.elapsedMillis)}",
                            Modifier.padding(vertical = 6.dp))
                    }
                    val earlier = recorded - sessions.sumOf { it.elapsedMillis }
                    if (earlier > 0) BodyCaption("${focusDurationLabel(earlier)} recorded before session history")
                }
            }
            facts.forEach { (label, value, icon) ->
                TasksDivider()
                DetailProperty(label, value, enabled = false, leadingIcon = icon, metadata = true) {}
            }
        }
    }
}

@Composable
private fun TaskDetailSubtasks(task: Task, vm: MainViewModel) {
    val canEdit = task.deletedAt == null && task.status != "Done"
    if (task.subtasks.isEmpty()) return
    val use24 = LocalUse24HourTime.current
    var expanded by rememberSaveable(task.id) { mutableStateOf(true) }
    var draft by remember(task.id) { mutableStateOf<String?>(null) }
    var editingId by remember(task.id) { mutableStateOf<String?>(null) }
    var saving by remember(task.id) { mutableStateOf(false) }
    val feedback = LocalThreadFeedback.current
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth().appHapticClickable { expanded = !expanded },
        verticalAlignment = Alignment.CenterVertically) {
        Caption("SUBTASKS", Modifier.weight(1f))
        Caption("${task.completedSubtasksCount} of ${task.totalSubtasksCount}")
        HapticIconButton(onClick = { expanded = !expanded }) {
            Icon(if (expanded) ModernIcons.ChevronUp else ModernIcons.ChevronDown,
                if (expanded) "Collapse subtasks" else "Expand subtasks", tint = Muted)
        }
    }
    if (expanded) task.subtasks.forEach { subtask ->
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            HapticIconButton(enabled = canEdit, onClick = { vm.toggleSubtaskCompletion(task.id, subtask.id) }) {
                TaskCheckboxMark(subtask.isDone, Modifier.semantics {
                    contentDescription = if (subtask.isDone) "Reopen ${subtask.title}" else "Complete ${subtask.title}"
                })
            }
            Column(Modifier.weight(1f).appHapticClickable(enabled = canEdit, onClickLabel = "Edit subtask") {
                editingId = subtask.id
                draft = subtask.title
            }.padding(vertical = 12.dp)) {
                Text(subtask.title, color = if (subtask.isDone) Muted else Ink, fontFamily = PrimaryFontFamily)
                subtask.completedAt?.takeIf { subtask.isDone }?.let { BodyCaption(taskDetailTimestamp(it, use24)) }
            }
        }
    }
    draft?.takeIf { canEdit }?.let { name ->
        ThreadAlertDialog(
            onDismissRequest = { if (!saving) draft = null },
            title = { Text(if (editingId == null) "Add subtask" else "Edit subtask") },
            text = {
                OutlinedTextField(name, { draft = it }, Modifier.fillMaxWidth(),
                    enabled = !saving, singleLine = true, label = { Text("Subtask name") },
                    shape = RoundedCornerShape(HomeControlRadius))
            },
            dismissButton = {
                Row {
                    HapticTextButton(onClick = { draft = null }, enabled = !saving) { Text("Cancel") }
                    editingId?.let { id ->
                        HapticTextButton(enabled = !saving, onClick = {
                            saving = true
                            vm.deleteSubtask(task.id, id) { saved ->
                                saving = false
                                if (saved) draft = null else feedback("Couldn’t delete subtask")
                            }
                        }) { Text("Delete", color = RailRed) }
                    }
                }
            },
            confirmButton = {
                DialogConfirmButton("Save", enabled = !saving && name.isNotBlank()) {
                    saving = true
                    vm.saveSubtask(task.id, editingId, name) { saved ->
                        saving = false
                        if (saved) draft = null else feedback("Couldn’t save subtask")
                    }
                }
            }
        )
    }
}

@Composable
private fun TaskActions(task: Task, timer: ThreadTimer, vm: MainViewModel, visit: (String) -> Unit, endFocus: () -> Unit, reopen: () -> Unit) {
    val focusActive = timer.taskId == task.id
    var adding by remember(task.id) { mutableStateOf(false) }
    val feedback = LocalThreadFeedback.current
    if (adding && task.status != "Done" && task.deletedAt == null) QuickAddSubtasksDialog(emptyList(), dismiss = { adding = false }) { names ->
        adding = false
        if (names.isNotEmpty()) vm.addSubtasks(task.id, names) { saved ->
            if (!saved) feedback("Couldn’t save subtasks")
        }
    }

    Spacer(Modifier.height(16.dp))
    if (focusActive) {
        Caption(if (timer.deadline == 0L) "FOCUS PAUSED · READY TO RESUME" else "FOCUS IN PROGRESS")
        Spacer(Modifier.height(8.dp))
    }
    if (task.deletedAt != null) {
        FActionButton("Restore task", Modifier.fillMaxWidth(), icon = ModernIcons.Restore) { vm.restoreTask(task.id) }
    } else {
        if (focusActive) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FActionButton("Open focus", Modifier.weight(1f), primary = false, icon = ModernIcons.FocusTarget) { visit("Energy/${task.id}") }
                FActionButton("End session", Modifier.weight(1f), primary = false, icon = ModernIcons.FocusStop, action = endFocus)
            }
            Spacer(Modifier.height(8.dp))
        }
        if (task.status == "Done") FActionButton("Reopen task", Modifier.fillMaxWidth(), icon = ModernIcons.Restore, action = reopen)
        else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!focusActive) FActionButton("Start focus", Modifier.weight(1f), primary = false, icon = ModernIcons.FocusPlay) { visit("Energy/${task.id}") }
                FActionButton("Add subtask", Modifier.weight(1f), primary = false, icon = ModernIcons.SubtaskAdd) { adding = true }
            }
            Spacer(Modifier.height(8.dp))
            FActionButton("Edit task", Modifier.fillMaxWidth(), icon = ModernIcons.PenNib) { visit("Edit task/${task.id}") }
        }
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
        var menuOpen by remember(task.id) { mutableStateOf(false) }
        fun moveTo(day: LocalDate) {
            val originalStart = task.dueStartDate.parseLocalDateOrNull()
            val originalEnd = task.dueEndDate.parseLocalDateOrNull()
            val span = if (originalStart != null && originalEnd != null) {
                java.time.temporal.ChronoUnit.DAYS.between(originalStart, originalEnd).coerceAtLeast(0L)
            } else 0L
            save(day.toString(), day.plusDays(span).toString(), task.startTime, task.endTime,
                task.recurrenceRule ?: RecurrenceHelper.NONE)
        }
        Box {
            DetailProperty("Schedule", label, enabled, leadingIcon = ModernIcons.RoundedCalendar,
                metadata = date.isNotBlank() || range != null) { menuOpen = true }
            Box(Modifier.align(Alignment.CenterEnd).size(1.dp)) {
                ThreadDropdownMenu(menuOpen, { menuOpen = false }) {
                    TaskViewMenuOption("Today", icon = ModernIcons.RoundedCalendar) { menuOpen = false; moveTo(today) }
                    TaskViewMenuOption("Tomorrow", icon = ModernIcons.RoundedCalendar) { menuOpen = false; moveTo(today.plusDays(1)) }
                    TaskViewMenuOption("Pick a date", icon = ModernIcons.RoundedCalendar) { menuOpen = false; open() }
                }
            }
        }
    }) { from, until, first, last, repeat ->
        save(from.toString(), until.toString(), first?.toString(), last?.toString(), repeat)
    }
}
