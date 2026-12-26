package com.example.alivetasks.ui.projects
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*

@Composable
internal fun ProjectDetailScreen(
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
