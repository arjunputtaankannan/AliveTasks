package com.example.alivetasks.ui.tasks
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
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
            TaskActions(entry.task, timer, vm, visit, endFocus)
        }
    }) {
        item {
            if (entry != null) TaskDetailScreen(entry, essentialId, notes, today, plan, vm, visit, linked, timer) { complete(entry) }
            else BodyCaption("Task unavailable")
        }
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
    timer: ThreadTimer, complete: () -> Unit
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
                    val done = task.status == "Done"
                    HapticIconButton(onClick = complete) {
                        Icon(
                            if (done) ModernIcons.DoneStatusFilled else ModernIcons.OpenStatus,
                            if (done) "Reopen task" else "Mark task done",
                            tint = Ink
                        )
                    }
                }
            }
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
            TasksDivider()
            DetailProperty("Project", item.projectName ?: if (archived) "None" else "Assign project",
                enabled = !archived || item.projectName != null) {
                visit(if (item.projectName != null) "Project/${task.projectId}" else "Assign project/${task.id}")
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
    Spacer(Modifier.height(16.dp))
    Caption("NOTES")
    Spacer(Modifier.height(8.dp))
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            if (linked.isEmpty()) {
                DetailProperty("Note", when {
                    !notes.loaded -> "Loading…"
                    archived -> "None"
                    else -> "Add a note"
                }, enabled = !archived && notes.loaded, action = openNote)
            }
            linked.forEachIndexed { index, entry ->
                val note = entry.note
                if (index > 0) TasksDivider()
                DetailProperty("Note", if (note.isEncrypted) "Locked note" else note.title.ifBlank { "Untitled note" },
                    preview = if (note.isEncrypted) null else notes.previews[note.id]) { visit("Note/${note.id}") }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Caption("ACTIVITY")
    Spacer(Modifier.height(8.dp))
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            val recorded = timer.recordedMillis(task.id)
            val sessions = timer.history(task.id)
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
            facts.forEach { (label, value) ->
                TasksDivider()
                DetailProperty(label, value, enabled = false) {}
            }
        }
    }
}

@Composable
private fun TaskActions(task: Task, timer: ThreadTimer, vm: MainViewModel, visit: (String) -> Unit, endFocus: () -> Unit) {
    val focusActive = timer.taskId == task.id
    if (!focusActive && task.deletedAt == null && task.status == "Done") return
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
        DetailProperty("Schedule", label, enabled, action = open)
    }) { from, until, first, last, repeat ->
        save(from.toString(), until.toString(), first?.toString(), last?.toString(), repeat)
    }
}
