package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.ui.text.NoteBodyKind
import com.example.alivetasks.ui.text.noteRichText
import com.example.alivetasks.ui.text.parseNoteBody
import java.time.LocalDate
import org.json.JSONArray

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

@Composable
private fun HabitWeek(habits: List<Habit>, today: LocalDate, plan: DayPlan, toggle: (Habit) -> Unit, add: (String) -> Unit, update: (Habit) -> Unit) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    val monday = today.minusDays(today.dayOfWeek.value - 1L).plusWeeks(offset.toLong())
    CommandStrip {
        Command("← Week") { offset-- }
        Caption(monday.toString())
        if (offset < 0) Command("Next →") { offset++ }
    }
    var archivedView by rememberSaveable { mutableStateOf(false) }
    CommandStrip { Command("Active", !archivedView) { archivedView = false }; Command("Archived", archivedView) { archivedView = true } }
    val visibleHabits = habits.filter { (it.archivedAt != null) == archivedView }
    var editHabit by rememberSaveable { mutableStateOf<String?>(null) }
    var editDate by rememberSaveable { mutableStateOf("") }
    visibleHabits.forEach { habit ->
        val dates = plan.history(habit)
        Record(habit.name, "${habit.streak} day streak · Personal best ${habit.maximumStreak}") {
            editDate = today.toString()
            editHabit = habit.id
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (i in 0L..6L) {
                val date = monday.plusDays(i)
                val checked = date.toString() in dates
                Box(Modifier.weight(1f).height(48.dp)
                    .background(if (checked) Accent else Tile, RoundedCornerShape(5.dp))
                    .clickable(enabled = date <= today && !archivedView, onClickLabel = "${habit.name}, $date") {
                        editDate = date.toString()
                        editHabit = habit.id
                    }, contentAlignment = Alignment.Center) {
                    Text(date.dayOfWeek.name.take(1) + if (checked) " ✓" else "", color = if (checked) Color.White else Ink)
                }
            }
        }
    }
    val inspected = habits.find { it.id == editHabit }
    if (inspected != null) {
        val checked = editDate in plan.history(inspected)
        AlertDialog(onDismissRequest = { editHabit = null }, title = { Text(inspected.name) },
            text = { Text("$editDate · " + if (checked) "Checked in" else "No recorded check-in") },
            confirmButton = { TextButton(onClick = {
                update(plan.reviseHistory(inspected, LocalDate.parse(editDate)))
                editHabit = null
            }) { Text(if (checked) "Undo check-in" else "Check in") } },
            dismissButton = { TextButton(onClick = { editHabit = null }) { Text("Close") } })
    }
    if (visibleHabits.isEmpty()) Caption(if (archivedView) "No archived habits." else "No habits yet.")
    visibleHabits.forEach { habit ->
        Command(if (archivedView) "Restore ${habit.name}" else "Archive ${habit.name}") { update(habit.copy(archivedAt = if (archivedView) null else System.currentTimeMillis())) }
    }
    if (!archivedView) OutlinedTextField(name, { name = it }, label = { Text("New ritual") }, singleLine = true)
    if (!archivedView && name.isNotBlank()) Command("Add ritual", true) { add(name.trim()); name = "" }
}

internal fun LazyListScope.threadLibrary(kind: String, id: String, filters: CollectionFilter, today: LocalDate, tasks: List<TaskWithRelatedNames>, deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>, notes: NotesFeedState, deletedNotes: List<NoteWithRelatedNames>, habits: List<Habit>, plan: DayPlan, visit: (String) -> Unit,
    row: @Composable (TaskWithRelatedNames) -> Unit, toggle: (Habit) -> Unit, complete: (TaskWithRelatedNames) -> Unit,
    vm: MainViewModel, back: () -> Unit) {
    val project = projects.find { it.project.id == id }
    val task = (tasks + deletedTasks).find { it.task.id == id }
    val note = (notes.notes + deletedNotes).find { it.note.id == id }
    when (kind) {
        "Library" -> {
            item { Heading("Library"); Caption("Everything you’ve kept."); Command("Find a task, thought or project") { visit("Search") } }
            listOf("All tasks" to tasks.size, "Habits" to habits.size, "Projects" to projects.size, "Notes" to notes.notes.size).forEach { (title, count) ->
                item { Record(title, "$count records  ↗") { visit(title) } }
            }
        }
        "Search" -> item { ThreadSearch(tasks, projects, notes.notes, habits, visit) }
        "Create task", "Create dated task", "Create project task", "Edit task" -> item {
            TaskDraftScreen(
                task = if (kind == "Edit task") task else null,
                initialDate = when (kind) { "Create dated task" -> id; "Edit task" -> task?.task?.dueStartDate; else -> null },
                initialProjectId = if (kind == "Create project task") id else if (kind == "Edit task") task?.task?.projectId else null,
                projects = projects,
                today = today,
                vm = vm,
                onSaved = { back() }
            )
        }
        "Create project" -> item { ProjectDraftScreen(projects = projects, vm = vm, onSaved = { back() }) }
        "Create note", "Create project note", "Edit note" -> item {
            NoteDraftScreen(
                note = if (kind == "Edit note") note else null,
                projectId = when (kind) { "Create project note" -> id; "Edit note" -> note?.note?.projectId; else -> null },
                vm = vm,
                onSaved = { back() }
            )
        }
        "Habits" -> item { Heading("Habits"); HabitWeek(habits, today, plan, toggle, vm::insertHabit, vm::updateHabit) }
        "All tasks", "Projects", "Notes" -> collections(kind, tasks, deletedTasks, projects, notes.notes, deletedNotes, filters,
            visit)
        "Project" -> if (project != null) {
            item {
                Heading(project.project.name)
                project.project.description?.let { Text(it, color = Ink) }
                Caption("${project.completedTasks}/${project.totalTasks} tasks complete")
                Meter(project.completedTasks, project.totalTasks)
                val milestones by vm.projectMilestones.collectAsStateWithLifecycle()
                milestones.filter { it.projectId == id }.sortedBy { it.position }.forEach { Caption(it.title + "   " + (it.plannedAt ?: "")) }
            }
            items(tasks.filter { it.task.projectId == id }.sortedWith(compareBy<TaskWithRelatedNames>({ if (it.task.status == "Done") 0 else if (it.task.status == "IN_PROGRESS") 1 else 2 }, { if (it.task.status == "Done") -(it.task.completedAt ?: 0L) else 0L }, { it.task.dueStartDate ?: "9999" })), key = { it.task.id }) { row(it) }
            noteRows(notes.notes.filter { it.note.projectId == id }, visit)
            item { CommandStrip { Command("+ Task") { visit("Create project task/$id") }; Command("+ Note") { visit("Create project note/$id") } } }
        }
        "Task" -> if (task != null) {
            item {
                Caption(task.task.dueStartDate ?: "WAITING ROOM")
                if (task.task.deletedAt != null) Command("Restore task", true) { vm.restoreTask(id) }
                Heading(task.task.taskName)
                task.task.projectId?.let { pid -> Command(task.projectName ?: "Project") { visit("Project/$pid") } }
                Record(task.task.priority + " priority", "Task settings ↗") { visit("Edit task/$id") }
                Caption((plan.estimateOrNull(id)?.let { "$it min" } ?: "Estimate needed") + if (plan.essential == id) "  ·  Today’s essential" else "")
                task.task.taskDescription?.let { Text(it, color = Ink) }
                task.task.subtasks.forEach { step -> Record((if (step.isDone) "✓  " else "○  ") + step.title, "") { vm.toggleSubtaskCompletion(id, step.id) } }
            }
            noteRows(notes.notes.filter { id in it.note.links() }, visit)
            item { CommandStrip {
                if (task.task.status != "Done") Command("Start focus", true) { visit("Energy/$id") }
                Command(if (task.task.status == "Done") "Reopen" else "Mark done") { complete(task) }
                Command("Edit") { visit("Edit task/$id") }
            } }
        }
        "Note" -> if (note != null) item {
            if (note.note.deletedAt != null) Command("Restore note", true) { vm.restoreNote(id) }
            if (note.note.isEncrypted) {
                Heading("Locked note")
                Caption("This note is encrypted on this device.")
            } else {
                Heading(note.note.title.ifBlank { "Untitled" })
                note.note.projectId?.let { Command(note.projectName ?: "Project") { visit("Project/$it") } }
                val linked = note.note.links()
                tasks.filter { it.task.id in linked }.forEach { Record(it.task.taskName, "Linked task ↗") { visit("Task/${it.task.id}") } }
                Text(note.note.content.lineSequence().take(2).joinToString(" ").take(140), color = Muted)
                NoteBlocks(note.note.content)
                Caption("Edited " + java.time.Instant.ofEpochMilli(note.note.lastEditedTime).atZone(java.time.ZoneId.systemDefault()).toLocalDate())
                Command("Edit note", true) { visit("Edit note/$id") }
            }
        }
        "Schedule" -> if (task != null) item {
            val context = LocalContext.current
            val original = task.task
            var day by rememberSaveable { mutableStateOf(original.dueStartDate) }
            var projectId by rememberSaveable { mutableStateOf(original.projectId) }
            Heading("Schedule or assign")
            Text(original.taskName, color = Ink)
            Caption(day ?: "No date")
            CommandStrip {
                Command("Today") { day = today.toString() }
                Command("Tomorrow") { day = today.plusDays(1).toString() }
                Command("Pick date") { pickDate(context, today) { day = it.toString() } }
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

@Composable
private fun TaskDraftScreen(
    task: TaskWithRelatedNames?,
    initialDate: String?,
    initialProjectId: String?,
    projects: List<ProjectWithStats>,
    today: LocalDate,
    vm: MainViewModel,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val original = task?.task
    var title by rememberSaveable(original?.id, initialDate) { mutableStateOf(original?.taskName.orEmpty()) }
    var description by rememberSaveable(original?.id, initialDate) { mutableStateOf(original?.taskDescription.orEmpty()) }
    var date by rememberSaveable(original?.id, initialDate) { mutableStateOf(initialDate ?: original?.dueStartDate) }
    var projectId by rememberSaveable(original?.id, initialProjectId) { mutableStateOf(initialProjectId) }
    var priority by rememberSaveable(original?.id) { mutableStateOf(original?.priority ?: "Medium") }
    Heading(if (original == null) "A task, captured." else "Task details")
    OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Task") }, singleLine = true)
    OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 2)
    Caption("DATE")
    CommandStrip {
        Command(date ?: "Waiting Room", date == null) { date = null }
        Command("Today") { date = today.toString() }
        Command("Choose date") { pickDate(context, date?.let(LocalDate::parse) ?: today) { date = it.toString() } }
    }
    Caption("PROJECT")
    CommandStrip {
        Command("Personal", projectId == null) { projectId = null }
        projects.filter { it.project.archivedAt == null && it.project.deletedAt == null }.forEach { entry ->
            Command(entry.project.name, entry.project.id == projectId) { projectId = entry.project.id }
        }
    }
    Caption("PRIORITY")
    CommandStrip { listOf("Low", "Medium", "High").forEach { value -> Command(value, priority == value) { priority = value } } }
    Command("Save task", true) {
        if (title.isNotBlank()) {
            if (original == null) vm.createTask(title.trim(), description.trim().ifBlank { null }, date, date, projectId, priority)
            else vm.updateTask(original, title.trim(), description.trim().ifBlank { null }, date,
                if (date == original.dueStartDate) original.dueEndDate else date,
                projectId, priority, original.subtasksJson, original.reminderTimeMillis,
                original.reminderMode, original.startTime, original.endTime, original.recurrenceRule)
            onSaved()
        }
    }
}

@Composable
private fun ProjectDraftScreen(projects: List<ProjectWithStats>, vm: MainViewModel, onSaved: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var targetDate by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    Heading("A project to work through.")
    OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Project name") }, singleLine = true)
    OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 3)
    Command("Target: ${targetDate ?: "Choose date"}") {
        pickDate(context, targetDate?.let(LocalDate::parse) ?: LocalDate.now()) { targetDate = it.toString() }
    }
    Command("Create project", true) {
        if (name.isNotBlank()) { vm.createProject(name.trim(), description.trim().ifBlank { null }, endDate = targetDate); onSaved() }
    }
}

@Composable
private fun NoteDraftScreen(note: NoteWithRelatedNames?, projectId: String?, vm: MainViewModel, onSaved: () -> Unit) {
    val original = note?.note
    var title by rememberSaveable(original?.id) { mutableStateOf(original?.title.orEmpty()) }
    var content by rememberSaveable(original?.id) { mutableStateOf(original?.content.orEmpty()) }
    Heading(if (original == null) "A note to keep." else "Edit note")
    OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Title") }, singleLine = true)
    OutlinedTextField(content, { content = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp), label = { Text("Write a thought…") }, minLines = 8)
    Command("Save note", true) {
        if (original == null) vm.createNote(title.trim().ifBlank { "Untitled" }, content, projectId)
        else vm.updateNote(original.copy(title = title.trim().ifBlank { "Untitled" }, content = content, lastEditedTime = System.currentTimeMillis()))
        onSaved()
    }
}

@Composable
private fun ThreadSearch(tasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>, notes: List<NoteWithRelatedNames>, habits: List<Habit>, visit: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    Heading("Search everything")
    OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Tasks, habits, projects, notes") }, singleLine = true)
    if (query.isNotBlank()) {
        tasks.filter { it.task.taskName.contains(query, true) || it.task.taskDescription?.contains(query, true) == true }.forEach { Record(it.task.taskName, "Task") { visit("Task/${it.task.id}") } }
        habits.filter { it.name.contains(query, true) }.forEach { Record(it.name, "Habit") { visit("Habits") } }
        projects.filter { it.project.name.contains(query, true) }.forEach { Record(it.project.name, "Project") { visit("Project/${it.project.id}") } }
        notes.filter { !it.note.isEncrypted && (it.note.title.contains(query, true) || it.note.content.contains(query, true)) }.forEach { Record(it.note.title, "Note") { visit("Note/${it.note.id}") } }
    }
}

@Composable
private fun NoteBlocks(content: String) {
    remember(content) { parseNoteBody(content) }.forEach { block ->
        when (block.kind) {
            NoteBodyKind.DIVIDER -> HorizontalDivider()
            NoteBodyKind.CHECKLIST -> Text((if (block.checked) "☑ " else "☐ ") + block.text, color = Ink)
            NoteBodyKind.HEADING -> Heading(block.text)
            else -> Text(noteRichText(block.text, Accent), color = Ink)
        }
    }
}

internal class CollectionFilter(query: String = "", selection: String = "All", date: String = "", project: String = "") {
    var date by mutableStateOf(date)
    var project by mutableStateOf(project)
    var query by mutableStateOf(query)
    var selection by mutableStateOf(selection)
    var targetSort by mutableStateOf(false)
    companion object {
        val saver = androidx.compose.runtime.saveable.listSaver<CollectionFilter, String>(
            save = { listOf(it.query, it.selection, it.date, it.project, it.targetSort.toString()) }, restore = { CollectionFilter(it[0], it[1], it[2], it[3]).also { f -> f.targetSort = it[4].toBoolean() } })
    }
}

private fun LazyListScope.collections(kind: String, tasks: List<TaskWithRelatedNames>, deletedTasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>, deletedNotes: List<NoteWithRelatedNames>, filters: CollectionFilter, visit: (String) -> Unit) {
    val selected = filters.selection
    item {
        Heading(kind)
        OutlinedTextField(filters.query, { filters.query = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Search $kind") }, singleLine = true)
        CommandStrip {
            val choices = when (kind) {
                "Projects" -> listOf("All", "Active", "Done", "Archived")
                "Notes" -> listOf("All", "Favorites", "Archived")
                else -> listOf("All", "Open", "Done", "Archived")
            }
            choices.forEach { Command(it, it == selected) { filters.selection = it } }
        }
    }
    item {
        val context = LocalContext.current
        var choosingProject by rememberSaveable { mutableStateOf(false) }
        CommandStrip {
            Command(filters.date.ifEmpty { if (kind == "Projects") "Target date" else if (kind == "Notes") "Edited date" else "Scheduled date" }) {
                pickDate(context, filters.date.takeIf { it.isNotEmpty() }?.let(LocalDate::parse) ?: LocalDate.now()) { filters.date = it.toString() }
            }
            if (filters.date.isNotEmpty()) Command("All dates") { filters.date = "" }
            if (kind == "Notes") Command(projects.find { it.project.id == filters.project }?.project?.name ?: "All projects") { choosingProject = true }
            if (kind == "Projects") Command(if (filters.targetSort) "Sort: Target" else "Sort: Name") { filters.targetSort = !filters.targetSort }
        }
        if (choosingProject) {
            androidx.compose.material3.DropdownMenu(expanded = true, onDismissRequest = { choosingProject = false }) {
                DropdownMenuItem(text = { Text("All projects") }, onClick = { filters.project = ""; choosingProject = false })
                projects.forEach { entry ->
                    DropdownMenuItem(text = { Text(entry.project.name) }, onClick = { filters.project = entry.project.id; choosingProject = false })
                }
            }
        }
    }
    when (kind) {
        "Projects" -> {
            item { Command("+ New project") { visit("Create project") } }
            val matches = projects.filter { it.project.name.contains(filters.query, true) && (filters.date.isEmpty() || it.project.endDate == filters.date) && when (selected) {
                "Archived" -> it.project.archivedAt != null
                "Active" -> it.project.archivedAt == null && it.project.status != "DONE"
                "Done" -> it.project.status == "DONE"
                else -> true
            } }
            val sorted = if (filters.targetSort) matches.sortedBy { it.project.endDate ?: "9999" } else matches.sortedBy { it.project.name.lowercase() }
            items(sorted, key = { it.project.id }) {
                Record(it.project.name, "${it.completedTasks}/${it.totalTasks} tasks  ·  ${it.project.endDate ?: "No date"}") {
                    visit("Project/${it.project.id}")
                }
            }
            if (matches.isEmpty()) item { Caption("No matching projects") }
        }
        "Notes" -> {
            item { Command("+ New note") { visit("Create note") } }
            val noteSource = if (selected == "Archived") deletedNotes else notes
            val matches = noteSource.filter { (filters.project.isEmpty() || filters.project == it.note.projectId) &&
                (filters.date.isEmpty() || java.time.Instant.ofEpochMilli(it.note.lastEditedTime)
                    .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString() == filters.date) && (selected != "Favorites" || it.note.isPinned) &&
                (filters.query.isEmpty() || !it.note.isEncrypted && it.note.title.contains(filters.query, true)) }
            items(matches, key = { "note-" + it.note.id }) {
                Record(if (it.note.isEncrypted) "Locked note" else it.note.title.ifBlank { "Untitled" },
                    if (selected == "Archived") "Archived" else (it.note.content.lineSequence().firstOrNull()?.take(90) ?: it.projectName.orEmpty())) { visit("Note/${it.note.id}") }
            }
            if (matches.isEmpty()) item { Caption("No matching notes") }
        }
        else -> {
            item { Command("+ New task") { visit("Create task") } }
            val taskSource = if (selected == "Archived") deletedTasks else tasks
            val matches = taskSource.filter { it.task.taskName.contains(filters.query, true) &&
                (filters.date.isEmpty() || it.task.dueStartDate?.let { first ->
                    first <= filters.date && filters.date <= (it.task.dueEndDate ?: first)
                } == true) && when (selected) {
                "Archived" -> true
                "Open" -> it.task.status != "Done"
                "Done" -> it.task.status == "Done"
                else -> true
            } }
            items(matches, key = { it.task.id }) {
                Record(it.task.taskName, "${it.task.status}  ·  ${it.projectName ?: "Personal"}") { visit("Task/${it.task.id}") }
            }
            if (matches.isEmpty()) item { Caption("No matching tasks") }
        }
    }
}









