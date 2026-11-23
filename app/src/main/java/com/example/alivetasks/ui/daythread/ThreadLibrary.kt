package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.ui.text.NoteBodyKind
import com.example.alivetasks.ui.text.noteRichText
import com.example.alivetasks.ui.text.parseNoteBody
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import org.json.JSONArray



@Composable
private fun LibraryBack(label: String, back: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        ThemedBackButton(label, back)
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
private fun LibrarySearch(value: String, onValueChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Tile, shape = RoundedCornerShape(6.dp)) {
        Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            BasicTextField(value, onValueChange, modifier = Modifier.weight(1f), singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp),
                decorationBox = { inner ->
                    if (value.isEmpty()) Text(hint, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
                    inner()
                })
        }
    }
}

@Composable
private fun LibraryTabs(values: List<String>, selected: String, choose: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        values.forEach { value ->
            Surface(Modifier.weight(1f).height(40.dp).appHapticClickable { choose(value) },
                color = if (value == selected) Accent else Tile, shape = RoundedCornerShape(5.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(value, color = if (value == selected) OnFilled else Ink,
                        fontFamily = ManropeFamily, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun FPrimaryButton(label: String, modifier: Modifier = Modifier, action: () -> Unit) {
    Surface(modifier.fillMaxWidth().height(48.dp).appHapticClickable(onClick = action), color = Ink, shape = RoundedCornerShape(6.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = OnFilled, fontFamily = ManropeFamily, fontSize = 13.sp)
        }
    }
}

@Composable
private fun LibrarySearchPrompt(onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().height(48.dp).appHapticClickable(onClick = onClick), color = Tile, shape = RoundedCornerShape(6.dp)) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Find a task, thought or project", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
        }
    }
}

@Composable
private fun LibraryCollectionRow(title: String, count: Int?, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector, open: () -> Unit) {
    Column(Modifier.fillMaxWidth().appHapticClickable(onClick = open)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 78.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = Ink, fontFamily = ManropeFamily, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Text(description, color = Muted, fontFamily = ManropeFamily, fontSize = 10.sp, lineHeight = 14.sp)
            }
            if (count != null) {
                Text(count.toString(), color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp)
                Spacer(Modifier.width(8.dp))
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = Muted, modifier = Modifier.size(18.dp))
        }
        HorizontalDivider(color = FBorder)
    }
}

@Composable
private fun AppSettingsScreen(vm: MainViewModel, back: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var hapticsEnabled by remember { mutableStateOf(AppHaptics.isEnabled(context)) }
    var hapticLevel by remember {
        mutableStateOf(AppHaptics.level(context).takeUnless { it == AppHaptics.Level.DISABLED } ?: AppHaptics.Level.LOW)
    }

    fun updateHapticsEnabled(enabled: Boolean) {
        hapticsEnabled = enabled
        if (enabled && hapticLevel == AppHaptics.Level.DISABLED) {
            hapticLevel = AppHaptics.Level.LOW
            AppHaptics.setLevel(context, hapticLevel)
        }
        AppHaptics.setEnabled(context, enabled)
        if (enabled) AppHaptics.perform(context)
    }

    fun updateHapticLevel(level: AppHaptics.Level) {
        hapticLevel = level
        AppHaptics.setLevel(context, level)
        AppHaptics.setEnabled(context, hapticsEnabled)
        if (hapticsEnabled) AppHaptics.perform(context)
    }

    Column(Modifier.fillMaxWidth()) {
        LibraryBack("← LIBRARY", back)
        Spacer(Modifier.height(12.dp))
        Heading("Settings")
        Spacer(Modifier.height(8.dp))
        Text("Make the app feel right for you.", color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))
        val appearance by vm.themePreference.collectAsStateWithLifecycle()
        Caption("THEME")
        Spacer(Modifier.height(8.dp))
        LibraryTabs(com.example.alivetasks.ui.theme.ThemePreference.entries.map { it.value }, appearance, vm::updateThemePreference)
        Spacer(Modifier.height(20.dp))
        Caption("FOCUS DESIGN")
        Spacer(Modifier.height(8.dp))
        val focusLayout by vm.focusLayoutPreference.collectAsStateWithLifecycle()
        LibraryTabs(listOf("D3 / D4 · Energy", "D1 / D2 · Circle"), if (focusLayout == "D1_D2") "D1 / D2 · Circle" else "D3 / D4 · Energy") {
            vm.updateFocusLayoutPreference(if (it == "D1 / D2 · Circle") "D1_D2" else "D3_D4")
        }
        Spacer(Modifier.height(20.dp))
        Caption("INTERACTION")
        Spacer(Modifier.height(8.dp))
        Surface(color = Tile, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Vibration, contentDescription = null, tint = Accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Haptic feedback", color = Ink, fontFamily = ManropeFamily, fontSize = 16.sp)
                        Text("Gentle feedback for taps and actions", color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp)
                    }
                    Switch(checked = hapticsEnabled, onCheckedChange = ::updateHapticsEnabled)
                }
                if (hapticsEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Paper).padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf(
                            AppHaptics.Level.HIGH to "High",
                            AppHaptics.Level.MEDIUM to "Medium",
                            AppHaptics.Level.LOW to "Low"
                        ).forEach { (level, label) ->
                            Surface(
                                Modifier.weight(1f).height(40.dp).clickable { updateHapticLevel(level) },
                                color = if (hapticLevel == level) Accent else Color.Transparent,
                                shape = RoundedCornerShape(9.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, color = if (hapticLevel == level) Paper else Muted,
                                        fontFamily = PlexMonoFamily, fontSize = 11.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryCollectionScreen(
    kind: String, tasks: List<TaskWithRelatedNames>, deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>, notes: List<NoteWithRelatedNames>, deletedNotes: List<NoteWithRelatedNames>,
    filters: CollectionFilter, visit: (String) -> Unit, back: () -> Unit,
    complete: (TaskWithRelatedNames) -> Unit
) {
    var projectMenu by rememberSaveable { mutableStateOf(false) }
    val title = if (kind == "All tasks") "All tasks" else kind
    LibraryBack("← LIBRARY", back)
    Spacer(Modifier.height(10.dp))
    Heading(title)
    Spacer(Modifier.height(14.dp))
    if (kind == "All tasks") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LibrarySearch(filters.query, { filters.query = it }, "Search ${tasks.size} tasks", Modifier.weight(1f))
            Surface(Modifier.size(44.dp).appHapticClickable { visit("Create task") }, color = Ink, shape = RoundedCornerShape(6.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Add, "New task", tint = OnFilled) }
            }
        }
        Spacer(Modifier.height(12.dp))
        LibraryTabs(listOf("All", "Open", "Done", "Archived"), filters.selection) { filters.selection = it }
    } else {
        LibrarySearch(filters.query, { filters.query = it }, "Search ${if (kind == "Projects") projects.size else notes.size} ${kind.lowercase()}", Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        LibraryTabs(
            if (kind == "Projects") listOf("All", "Active", "Done", "Archived") else listOf("All", "Favorites", "Archived"),
            filters.selection
        ) { filters.selection = it }
    }
    Spacer(Modifier.height(10.dp))

    val openDatePicker = LocalThemedDatePicker.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CalendarMonth, null, tint = Muted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                filters.date.ifEmpty { when (kind) { "Projects" -> "Any target date"; "Notes" -> "Edited: all dates"; else -> "All dates" } } + "⌄",
                Modifier.appHapticClickable { openDatePicker(filters.date.takeIf(String::isNotEmpty)?.let(LocalDate::parse) ?: LocalDate.now()) { filters.date = it.toString() } },
                color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp, maxLines = 1
            )
            if (filters.date.isNotEmpty()) Text("  ×", Modifier.appHapticClickable { filters.date = "" }, color = Accent, fontSize = 14.sp)
        }
        when (kind) {
            "All tasks" -> {
                val source = if (filters.selection == "Archived") deletedTasks else tasks
                Text("${source.count { matchesTask(it, filters) }} records", color = Muted, fontFamily = ManropeFamily, fontSize = 10.sp)
            }
            "Projects" -> Text(if (filters.targetSort) "Sort: target ↑" else "Sort & filter ↗",
                Modifier.appHapticClickable { filters.targetSort = !filters.targetSort }, color = Muted, fontFamily = ManropeFamily, fontSize = 10.sp, maxLines = 1)
            "Notes" -> {
                Spacer(Modifier.width(8.dp))
                Text(projects.find { it.project.id == filters.project }?.project?.name ?: "Project: all ⌄",
                    Modifier.appHapticClickable { projectMenu = true }, color = Muted, fontFamily = ManropeFamily, fontSize = 10.sp, maxLines = 1)
            DropdownMenu(expanded = projectMenu, onDismissRequest = { projectMenu = false }) {
                HapticDropdownMenuItem(text = { Text("All projects") }, onClick = { filters.project = ""; projectMenu = false })
                projects.forEach { p -> HapticDropdownMenuItem(text = { Text(p.project.name) }, onClick = { filters.project = p.project.id; projectMenu = false }) }
            }
            }
        }
    }
    Spacer(Modifier.height(18.dp))

    when (kind) {
        "All tasks" -> {
            val source = if (filters.selection == "Archived") deletedTasks else tasks
            val matches = source.filter { matchesTask(it, filters) }
            val open = matches.filter { it.task.status != "Done" && filters.selection != "Done" }
            val done = matches.filter { it.task.status == "Done" && filters.selection != "Open" }
            if (open.isNotEmpty()) {
                Caption("OPEN · ${open.size}")
                Spacer(Modifier.height(4.dp))
                open.forEach { LibraryTaskRow(it, isDone = false, open = { visit("Task/${it.task.id}") }, focus = { visit("Energy/${it.task.id}") }, complete = { complete(it) }) }
            }
            if (done.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Caption("COMPLETED · ${done.size}")
                Spacer(Modifier.height(4.dp))
                done.forEach { LibraryTaskRow(it, isDone = true, open = { visit("Task/${it.task.id}") }, focus = { visit("Task/${it.task.id}") }, complete = { complete(it) }) }
            }
            if (matches.isEmpty()) Text("No tasks match these filters.", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
            if (filters.selection != "Archived" && deletedTasks.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("${deletedTasks.size} archived tasks ↗", Modifier.appHapticClickable { filters.selection = "Archived" }, color = Accent, fontFamily = ManropeFamily, fontSize = 11.sp)
            }
        }
        "Projects" -> {
            val matches = projects.filter { project ->
                val archived = project.project.archivedAt != null
                val completed = project.project.status.equals("DONE", true) || (project.totalTasks > 0 && project.completedTasks == project.totalTasks)
                val statusMatches = when (filters.selection) {
                    "Active" -> !archived && !completed
                    "Done" -> !archived && completed
                    "Archived" -> archived
                    else -> true
                }
                statusMatches && project.project.name.contains(filters.query, true) &&
                    (filters.date.isEmpty() || project.project.endDate == filters.date)
            }
            val sorted = if (filters.targetSort) matches.sortedBy { it.project.endDate ?: "9999" } else matches.sortedBy { it.project.name.lowercase() }
            sorted.forEachIndexed { index, entry ->
                ProjectCollectionRow(entry, index == sorted.lastIndex) { visit("Project/${entry.project.id}") }
            }
            if (matches.isEmpty()) Text("No projects match these filters.", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
            Spacer(Modifier.height(18.dp))
            FPrimaryButton("+ New project") { visit("Create project") }
        }
        "Notes" -> {
            val source = if (filters.selection == "Archived") deletedNotes else notes
            val matches = source.filter { note ->
                val isFavorite = note.note.isPinned
                (filters.selection != "Favorites" || isFavorite) &&
                    (filters.project.isEmpty() || note.note.projectId == filters.project) &&
                    (filters.date.isEmpty() || java.time.Instant.ofEpochMilli(note.note.lastEditedTime).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString() == filters.date) &&
                    (filters.query.isBlank() || note.note.title.contains(filters.query, true) || (!note.note.isEncrypted && note.note.content.contains(filters.query, true)))
            }.sortedByDescending { it.note.lastEditedTime }
            matches.forEach { entry ->
                NoteCollectionRow(entry, filters.selection == "Archived") { visit("Note/${entry.note.id}") }
            }
            if (matches.isEmpty()) Text("No notes match these filters.", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
            Spacer(Modifier.height(18.dp))
            FPrimaryButton("+ New note") { visit("Create note") }
        }
    }
}

private fun matchesTask(item: TaskWithRelatedNames, filters: CollectionFilter): Boolean {
    val task = item.task
    val dateMatch = filters.date.isEmpty() || task.dueStartDate?.let { start ->
        start <= filters.date && filters.date <= (task.dueEndDate ?: start)
    } == true
    val statusMatch = when (filters.selection) {
        "Open" -> task.status != "Done"
        "Done" -> task.status == "Done"
        else -> true
    }
    return task.taskName.contains(filters.query, true) && dateMatch && statusMatch
}

@Composable
private fun LibraryTaskRow(item: TaskWithRelatedNames, isDone: Boolean, open: () -> Unit, focus: () -> Unit, complete: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 74.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (isDone) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                if (isDone) "Completed" else "Mark complete", tint = if (isDone) Accent else Muted,
                modifier = Modifier.size(20.dp).appHapticClickable(onClick = complete))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).appHapticClickable(onClick = open), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.task.taskName, color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${item.task.dueStartDate?.let(::shortDate) ?: "Waiting Room"} · ${item.projectName ?: "Personal"}", color = Muted,
                    fontFamily = ManropeFamily, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Icon(if (isDone) Icons.Outlined.ChevronRight else Icons.Outlined.PlayArrow,
                if (isDone) "Open task" else "Focus task", tint = Accent, modifier = Modifier.size(20.dp).appHapticClickable(onClick = if (isDone) open else focus))
        }
        HorizontalDivider(color = FBorder)
    }
}

private fun shortDate(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("MMM d"))
}.getOrDefault(value)

@Composable
private fun ProjectCollectionRow(entry: ProjectWithStats, last: Boolean, open: () -> Unit) {
    val tint = entry.project.colorHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: Accent
    Row(Modifier.fillMaxWidth().heightIn(min = 88.dp).appHapticClickable(onClick = open), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(18.dp).height(70.dp), contentAlignment = Alignment.TopCenter) {
            val borderColor = FBorder
            Canvas(Modifier.fillMaxSize()) {
                if (!last) drawLine(borderColor, androidx.compose.ui.geometry.Offset(center.x, 8.dp.toPx()),
                    androidx.compose.ui.geometry.Offset(center.x, size.height), 1.dp.toPx())
            }
            Spacer(Modifier.padding(top = 4.dp).size(12.dp).background(Paper, CircleShape).border(3.dp, tint, CircleShape))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(entry.project.name, color = Ink, fontFamily = ManropeFamily, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val due = entry.project.endDate?.let { "Due ${shortDate(it)}" } ?: "No target date"
            Text("${entry.completedTasks}/${entry.totalTasks} tasks · $due", color = Muted, fontFamily = ManropeFamily, fontSize = 10.sp)
        }
        Icon(Icons.Outlined.ArrowOutward, "Open project", tint = tint, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun NoteCollectionRow(entry: NoteWithRelatedNames, archived: Boolean, open: () -> Unit) {
    Column(Modifier.fillMaxWidth().appHapticClickable(onClick = open).padding(vertical = 14.dp)) {
        Text(if (entry.note.isEncrypted) "Locked note" else entry.note.title.ifBlank { "Untitled" },
            color = Ink, fontFamily = ManropeFamily, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        val preview = if (entry.note.isEncrypted) "Encrypted on this device" else entry.note.content.lineSequence().firstOrNull { it.isNotBlank() }?.removePrefix("> ")?.take(90).orEmpty()
        if (preview.isNotBlank()) Text(preview, color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        val context = entry.projectName ?: entry.taskName ?: "Personal"
        val edited = runCatching {
            java.time.Instant.ofEpochMilli(entry.note.lastEditedTime).atZone(java.time.ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("MMM d · HH:mm"))
        }.getOrDefault("")
        Text((if (archived) "Archived" else context) + " · " + edited, color = Muted, fontFamily = ManropeFamily, fontSize = 9.sp)
    }
    HorizontalDivider(color = FBorder)
}

@Composable
private fun ProjectDetailScreen(
    entry: ProjectWithStats, tasks: List<TaskWithRelatedNames>, notes: List<NoteWithRelatedNames>,
    today: LocalDate, plan: DayPlan, vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit
) {
    val project = entry.project
    var menu by rememberSaveable { mutableStateOf(false) }
    val milestones by vm.projectMilestones.collectAsStateWithLifecycle()
    val projectMilestones = milestones.filter { it.projectId == project.id }.sortedBy { it.position }
    val linkedTasks = tasks.filter { it.task.projectId == project.id && it.task.deletedAt == null }
    val finished = linkedTasks.filter { it.task.status == "Done" }.sortedBy { it.task.completedAt ?: it.task.lastEditedTime }
    val remaining = linkedTasks.filter { it.task.status != "Done" }
    val current = remaining.firstOrNull { it.task.status.equals("In progress", true) }
        ?: remaining.firstOrNull { it.task.dueStartDate == today.toString() }
    val upcoming = remaining.filter { it.task.id != current?.task?.id }.sortedWith(
        compareBy<TaskWithRelatedNames>({ it.task.dueStartDate ?: "9999" }, { it.task.startTime ?: "24:00" }, { it.task.createdTime })
    )

    LibraryBack("← PROJECTS", back) {
        Box {
            Text("•••", Modifier.appHapticClickable { menu = true }.padding(horizontal = 8.dp), color = Muted, fontSize = 18.sp)
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                HapticDropdownMenuItem(text = { Text("Edit project") }, onClick = { menu = false; visit("Edit project/${project.id}") })
                HapticDropdownMenuItem(text = { Text(if (project.archivedAt == null) "Archive project" else "Restore project") }, onClick = {
                    vm.updateProject(project.copy(archivedAt = if (project.archivedAt == null) System.currentTimeMillis() else null))
                    menu = false
                    back()
                })
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Heading(project.name)
    Spacer(Modifier.height(5.dp))
    project.description?.takeIf(String::isNotBlank)?.let {
        Text(it, color = Muted, fontFamily = ManropeFamily, fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(10.dp))
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("${entry.completedTasks} / ${entry.totalTasks} tasks complete", Modifier.weight(1f), color = Accent,
            fontFamily = ManropeFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        project.endDate?.let { Text("Due ${shortDate(it)}", color = Muted, fontFamily = PlexMonoFamily, fontSize = 8.sp) }
    }
    Spacer(Modifier.height(7.dp))
    Meter(entry.completedTasks, entry.totalTasks)
    if (projectMilestones.isNotEmpty()) {
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Caption(projectMilestones.first().title.uppercase())
            Spacer(Modifier.weight(1f))
            Text("Date order⌄", color = Muted, fontFamily = ManropeFamily, fontSize = 9.sp)
        }
        projectMilestones.forEach { milestone ->
            Row(Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (milestone.completedAt != null) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    null, tint = if (milestone.completedAt != null) Accent else Muted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(8.dp))
                Text(milestone.title, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp)
                milestone.plannedAt?.let { Caption(shortDate(it)) }
            }
        }
    }
    Spacer(Modifier.height(18.dp))
    finished.forEach { ProjectWorkRow(it, "DONE · ${it.task.completedAt?.let(::shortTimestamp) ?: shortDate(it.task.dueEndDate ?: today.toString())}", Accent, true,
        estimateMinutes = plan.estimateOrNull(it.task.id), noteCount = notes.count { note -> it.task.id in note.note.links() },
        open = { visit("Task/${it.task.id}") }) }
    current?.let { entryTask ->
        ProjectWorkRow(entryTask, "YOU ARE HERE · TODAY", Accent, true,
            estimateMinutes = plan.estimateOrNull(entryTask.task.id), noteCount = notes.count { note -> entryTask.task.id in note.note.links() },
            open = { visit("Task/${entryTask.task.id}") }, focus = { visit("Energy/${entryTask.task.id}") })
    }
    upcoming.forEach { entryTask ->
        val date = entryTask.task.dueStartDate?.let(::shortDate) ?: "UNSCHEDULED"
        ProjectWorkRow(entryTask, "UP NEXT · $date", Muted, false,
            estimateMinutes = plan.estimateOrNull(entryTask.task.id), noteCount = notes.count { note -> entryTask.task.id in note.note.links() },
            open = { visit("Task/${entryTask.task.id}") }, focus = { visit("Energy/${entryTask.task.id}") })
    }
    if (linkedTasks.isEmpty()) Text("No project tasks yet.", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
    val projectNotes = notes.filter { it.note.projectId == project.id }
    if (projectNotes.isNotEmpty()) {
        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = FBorder)
        Spacer(Modifier.height(12.dp))
        Caption("PROJECT NOTES · ${projectNotes.size}")
        Spacer(Modifier.height(6.dp))
        Text(projectNotes.joinToString(" · ") { it.note.title.ifBlank { "Untitled" } } + "  ↗",
            Modifier.appHapticClickable { visit("Note/${projectNotes.first().note.id}") }, color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp)
    }
    Spacer(Modifier.height(20.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FActionButton("+ Task", Modifier.weight(1f)) { visit("Create project task/${project.id}") }
        FActionButton("+ Note", Modifier.weight(1f)) { visit("Create project note/${project.id}") }
    }
}

@Composable
private fun ProjectWorkRow(
    item: TaskWithRelatedNames,
    label: String,
    color: Color,
    emphasized: Boolean,
    estimateMinutes: Int?,
    noteCount: Int,
    open: () -> Unit,
    focus: () -> Unit = open
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 78.dp).appHapticClickable(onClick = open), verticalAlignment = Alignment.Top) {
        Box(Modifier.width(18.dp).height(78.dp), contentAlignment = Alignment.TopCenter) {
            val borderColor = FBorder
            Canvas(Modifier.fillMaxSize()) {
                drawLine(borderColor, androidx.compose.ui.geometry.Offset(center.x, 10.dp.toPx()),
                    androidx.compose.ui.geometry.Offset(center.x, size.height), 1.dp.toPx())
            }
            Spacer(Modifier.padding(top = 4.dp).size(if (emphasized) 14.dp else 11.dp)
                .background(Paper, CircleShape).border(if (emphasized) 3.dp else 2.dp, color, CircleShape))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, color = if (emphasized) Accent else Muted, fontFamily = ManropeFamily, fontSize = 8.sp, fontWeight = FontWeight.Medium)
            Text(item.task.taskName, color = if (item.task.status == "Done") Muted else Ink, fontFamily = ManropeFamily,
                fontSize = 17.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp)
            val details = buildList {
                estimateMinutes?.let { add("$it min") }
                if (noteCount > 0) add("$noteCount ${if (noteCount == 1) "note" else "notes"}")
            }.joinToString(" · ")
            if (details.isNotEmpty()) Text("$details ↗", color = Muted, fontFamily = ManropeFamily, fontSize = 10.sp)
        }
        if (item.task.status != "Done") Text("▷ Focus", Modifier.appHapticClickable(onClick = focus).padding(top = 22.dp), color = Accent, fontFamily = ManropeFamily, fontSize = 10.sp)
    }
}

@Composable
private fun FActionButton(label: String, modifier: Modifier = Modifier, primary: Boolean = true, action: () -> Unit) {
    Surface(modifier.height(48.dp).appHapticClickable(onClick = action), color = if (primary) Ink else Tile, shape = RoundedCornerShape(6.dp)) {
        Box(contentAlignment = Alignment.Center) { Text(label, color = if (primary) OnFilled else Ink, fontFamily = ManropeFamily, fontSize = 13.sp) }
    }
}

@Composable
private fun TaskDetailScreen(
    item: TaskWithRelatedNames, tasks: List<TaskWithRelatedNames>, notes: List<NoteWithRelatedNames>,
    today: LocalDate, plan: DayPlan, timer: ThreadTimer, vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit, complete: () -> Unit
) {
    val task = item.task
    var menu by rememberSaveable { mutableStateOf(false) }
    val scheduled = tasks.filter { candidate ->
        candidate.task.status != "Done" && candidate.task.dueStartDate?.let { start ->
            start <= today.toString() && today.toString() <= (candidate.task.dueEndDate ?: start)
        } == true
    }.sortedWith(compareBy({ plan.order.indexOf(it.task.id).let { index -> if (index < 0) Int.MAX_VALUE else index } }, { it.task.startTime ?: "24:00" }))
    val isEssential = scheduled.firstOrNull()?.task?.id == task.id
    val dateLabel = task.dueStartDate?.let { runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("EEE, d MMM")) }.getOrDefault(it) } ?: "WAITING ROOM"
    val eyebrow = listOfNotNull(dateLabel, task.startTime, if (isEssential) "ESSENTIAL" else null).joinToString(" · ").uppercase()
    val linked = notes.filter { task.id in it.note.links() }
    val focusActive = timer.taskId == task.id

    LibraryBack("← BACK TO YOUR WORK", back) {
        Box {
            Text("•••", Modifier.appHapticClickable { menu = true }.padding(horizontal = 8.dp), color = Muted, fontSize = 18.sp)
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                HapticDropdownMenuItem(text = { Text("Edit task") }, onClick = { menu = false; visit("Edit task/${task.id}") })
                HapticDropdownMenuItem(text = { Text(if (task.deletedAt != null) "Restore task" else "Archive task") }, onClick = {
                    if (task.deletedAt != null) vm.restoreTask(task.id) else vm.deleteTask(task.id)
                    menu = false
                })
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(eyebrow, color = Accent, fontFamily = ManropeFamily, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(14.dp))
    Text(task.taskName, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium, fontSize = 30.sp, lineHeight = 36.sp)
    if (item.projectName != null && task.projectId != null) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(40.dp).appHapticClickable { visit("Project/${task.projectId}") }, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Layers, null, tint = Accent, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(9.dp))
            Text(item.projectName, color = Accent, fontFamily = ManropeFamily, fontSize = 13.sp)
            Spacer(Modifier.width(5.dp))
            Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(14.dp))
        }
    }
    Spacer(Modifier.height(12.dp))
    FDetailField("SCHEDULE", listOfNotNull(task.dueStartDate?.let(::shortDate), task.startTime).joinToString(" · ").ifBlank { "Unscheduled" }) { visit("Edit task/${task.id}") }
    FDetailField("ESTIMATE", plan.estimateOrNull(task.id)?.let { "$it minutes" } ?: "Add estimate") { visit("Edit task/${task.id}") }
    FDetailField("PRIORITY", if (isEssential) "Today’s essential" else "${task.priority} priority") { visit("Edit task/${task.id}") }
    task.taskDescription?.takeIf(String::isNotBlank)?.let {
        Spacer(Modifier.height(20.dp))
        Text(it, color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 19.sp)
    }
    if (task.subtasks.isNotEmpty()) {
        Spacer(Modifier.height(20.dp))
        Caption("SMALL STEPS · ${task.completedSubtasksCount} OF ${task.totalSubtasksCount}")
        Spacer(Modifier.height(7.dp))
        task.subtasks.forEach { subtask ->
            Row(Modifier.fillMaxWidth().heightIn(min = 38.dp).appHapticClickable { vm.toggleSubtaskCompletion(task.id, subtask.id) }, verticalAlignment = Alignment.CenterVertically) {
                Icon(if (subtask.isDone) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank, null,
                    tint = if (subtask.isDone) Accent else Muted, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(10.dp))
                Text(subtask.title, color = if (subtask.isDone) Muted else Ink, fontFamily = ManropeFamily, fontSize = 12.sp)
            }
        }
    }
    if (focusActive) {
        Spacer(Modifier.height(14.dp))
        Caption(if (timer.deadline == 0L) "FOCUS PAUSED · READY TO RESUME" else "FOCUS IN PROGRESS")
    }
    if (linked.isNotEmpty()) {
        Spacer(Modifier.height(20.dp))
        Caption("LINKED NOTES · ${linked.size}")
        Spacer(Modifier.height(6.dp))
        linked.forEach { linkedNote ->
            Row(Modifier.fillMaxWidth().heightIn(min = 34.dp).appHapticClickable { visit("Note/${linkedNote.note.id}") }, verticalAlignment = Alignment.CenterVertically) {
                Text(linkedNote.note.title.ifBlank { "Untitled note" }, Modifier.weight(1f), color = Accent, fontFamily = ManropeFamily, fontSize = 13.sp)
                Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(14.dp))
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (focusActive) {
            FActionButton("Open focus", Modifier.weight(1f)) { visit("Energy/${task.id}") }
            FActionButton("End session", Modifier.weight(1f), primary = false) { timer.end() }
        } else if (task.status != "Done") FActionButton("Start focus", Modifier.weight(1f)) { visit("Energy/${task.id}") }
        FActionButton(if (task.status == "Done") "Reopen" else "Mark done", Modifier.weight(1f), primary = false, action = complete)
    }
    Spacer(Modifier.height(14.dp))
    Text("Created ${shortTimestamp(task.createdTime)} · Edited ${detailTimestamp(task.lastEditedTime, today)}", color = Muted,
        fontFamily = ManropeFamily, fontSize = 9.sp)
}

private fun detailTimestamp(value: Long, today: LocalDate): String = runCatching {
    val local = java.time.Instant.ofEpochMilli(value).atZone(java.time.ZoneId.systemDefault())
    val date = local.toLocalDate()
    val prefix = if (date == today) "today" else date.format(DateTimeFormatter.ofPattern("MMM d"))
    "$prefix, ${local.format(DateTimeFormatter.ofPattern("HH:mm"))}"
}.getOrDefault("")

@Composable
private fun FDetailField(label: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(42.dp).appHapticClickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = Muted, fontFamily = ManropeFamily, fontSize = 9.sp)
        Text("$value ⌄", color = Ink, fontFamily = ManropeFamily, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    HorizontalDivider(color = FBorder)
}

@Composable
private fun NoteDetailScreen(
    entry: NoteWithRelatedNames, tasks: List<TaskWithRelatedNames>, today: LocalDate,
    vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit
) {
    val note = entry.note
    var menu by rememberSaveable { mutableStateOf(false) }
    LibraryBack("← BACK TO YOUR WORK", back) {
        Box {
            Text("•••", Modifier.appHapticClickable { menu = true }.padding(horizontal = 8.dp), color = Muted, fontSize = 18.sp)
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                HapticDropdownMenuItem(text = { Text("Edit note") }, onClick = { menu = false; visit("Edit note/${note.id}") })
                HapticDropdownMenuItem(text = { Text(if (note.isPinned) "Remove favorite" else "Add favorite") }, onClick = {
                    vm.toggleNotePinned(note.id, !note.isPinned); menu = false
                })
                if (note.deletedAt != null) HapticDropdownMenuItem(text = { Text("Restore note") }, onClick = { vm.restoreNote(note.id); menu = false })
            }
        }
    }
    if (note.isEncrypted) {
        Spacer(Modifier.height(18.dp))
        Heading("Locked note")
        Text("This note is encrypted on this device.", color = Muted, fontFamily = ManropeFamily, fontSize = 13.sp)
        return
    }
    val edited = java.time.Instant.ofEpochMilli(note.lastEditedTime).atZone(java.time.ZoneId.systemDefault())
    val editedLabel = if (edited.toLocalDate() == today) "TODAY" else edited.format(DateTimeFormatter.ofPattern("MMM d")).uppercase()
    Spacer(Modifier.height(5.dp))
    Caption("NOTE · EDITED $editedLabel, ${edited.format(DateTimeFormatter.ofPattern("HH:mm"))}")
    Spacer(Modifier.height(12.dp))
    Text(note.title.ifBlank { "Untitled" }, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium, fontSize = 30.sp, lineHeight = 36.sp)
    if (entry.projectName != null && note.projectId != null) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().heightIn(min = 34.dp).appHapticClickable { visit("Project/${note.projectId}") }, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Layers, null, tint = Accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(entry.projectName, color = Accent, fontFamily = ManropeFamily, fontSize = 12.sp)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(13.dp))
        }
    }
    val linkedTasks = tasks.filter { it.task.id in note.links() }
    linkedTasks.forEach { linked ->
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).appHapticClickable { visit("Task/${linked.task.id}") }, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CheckCircle, null, tint = Accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(linked.task.taskName, Modifier.weight(1f), color = Accent, fontFamily = ManropeFamily, fontSize = 12.sp)
            Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(13.dp))
        }
    }
    Spacer(Modifier.height(18.dp))
    NoteBlocks(note.content)
    Spacer(Modifier.height(18.dp))
    FPrimaryButton("Edit note") { visit("Edit note/${note.id}") }
    Spacer(Modifier.height(12.dp))
    Text("Created ${shortTimestamp(note.createdTime)} · Saved on this device", color = Muted, fontFamily = ManropeFamily, fontSize = 9.sp)
}

private fun shortTimestamp(value: Long): String = runCatching {
    java.time.Instant.ofEpochMilli(value).atZone(java.time.ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d"))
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

@Composable
private fun HabitHistoryScreen(
    habits: List<Habit>, today: LocalDate, plan: DayPlan, toggle: (Habit) -> Unit,
    add: (String) -> Unit, update: (Habit) -> Unit, backLabel: String, back: () -> Unit
) {
    var weekOffset by rememberSaveable { mutableIntStateOf(0) }
    var archivedView by rememberSaveable { mutableStateOf(false) }
    var newHabit by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var editHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    var editDate by rememberSaveable { mutableStateOf("") }
    val openDatePicker = LocalThemedDatePicker.current
    val monday = today.minusDays(today.dayOfWeek.value - 1L).plusWeeks(weekOffset.toLong())
    val sunday = monday.plusDays(6)
    val visible = habits.filter { (it.archivedAt != null) == archivedView }

    LibraryBack(backLabel, back)
    Spacer(Modifier.height(10.dp))
    Heading("Habits")
    Spacer(Modifier.height(5.dp))
    Text("${habits.count { it.archivedAt == null }} active rituals · Every check-in kept", color = Muted,
        fontFamily = ManropeFamily, fontSize = 12.sp)
    Spacer(Modifier.height(22.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HapticIconButton(onClick = { weekOffset-- }) { Icon(Icons.Outlined.KeyboardArrowLeft, "Previous week", tint = Muted) }
        Text("${monday.dayOfMonth}–${sunday.dayOfMonth} ${sunday.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${sunday.year}  ⌄",
            Modifier.weight(1f).appHapticClickable { openDatePicker(monday) { picked ->
                weekOffset = java.time.temporal.ChronoUnit.WEEKS.between(today.minusDays(today.dayOfWeek.value - 1L), picked.minusDays(picked.dayOfWeek.value - 1L)).toInt()
            } }, color = Ink, fontFamily = ManropeFamily, fontSize = 13.sp)
        HapticIconButton(onClick = { if (weekOffset < 0) weekOffset++ }) {
            Icon(Icons.Outlined.KeyboardArrowRight, "Next week", tint = if (weekOffset < 0) Muted else Tile)
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (0L..6L).forEach { dayIndex ->
            val date = monday.plusDays(dayIndex)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${date.dayOfWeek.name.take(1)} ${date.dayOfMonth}", color = if (date == today) Accent else Muted,
                    fontFamily = PlexMonoFamily, fontSize = 8.sp, maxLines = 1)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    visible.forEach { habit ->
        val dates = plan.history(habit)
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(habit.name, Modifier.weight(1f).appHapticClickable { editHabitId = habit.id; editDate = today.toString() },
                color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
            Text("${habit.streak} day streak ↗", Modifier.appHapticClickable { editHabitId = habit.id; editDate = today.toString() },
                color = Muted, fontFamily = PlexMonoFamily, fontSize = 9.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (0L..6L).forEach { dayIndex ->
                val date = monday.plusDays(dayIndex)
                val checked = date.toString() in dates
                val outlinedToday = date == today && !checked
                Box(Modifier.weight(1f).height(42.dp)
                    .background(if (checked) Accent else Tile, RoundedCornerShape(5.dp))
                    .then(if (outlinedToday) Modifier.border(1.dp, Accent, RoundedCornerShape(5.dp)) else Modifier)
                    .appHapticClickable(enabled = date <= today && !archivedView, onClickLabel = "${habit.name}, $date") {
                        if (date == today) toggle(habit)
                        else { editDate = date.toString(); editHabitId = habit.id }
                    }, contentAlignment = Alignment.Center) {
                    Text(if (checked) "✓" else if (outlinedToday) "+" else "", color = if (checked) OnFilled else Accent,
                        fontFamily = ManropeFamily, fontSize = 16.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
    if (visible.isEmpty()) Text(if (archivedView) "No archived habits." else "No habits yet.", color = Muted,
        fontFamily = ManropeFamily, fontSize = 12.sp)
    Spacer(Modifier.height(6.dp))
    Text("Blue = checked in · Outline = today\nFuture dates stay empty. Tap a day to inspect.", color = Muted,
        fontFamily = ManropeFamily, fontSize = 10.sp, lineHeight = 14.sp)
    Spacer(Modifier.height(18.dp))
    FPrimaryButton(if (archivedView) "Active habits" else if (newHabit) "Save new habit" else "+ New habit") {
        if (archivedView) archivedView = false
        else if (!newHabit) newHabit = true
        else if (newName.isNotBlank()) { add(newName.trim()); newName = ""; newHabit = false }
    }
    if (newHabit && !archivedView) {
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(newName, { newName = it }, Modifier.fillMaxWidth(), label = { Text("Habit name") }, singleLine = true)
    }
    Spacer(Modifier.height(14.dp))
    Text(if (archivedView) "← Active habits" else "Archived habits ↗", Modifier.appHapticClickable { archivedView = !archivedView },
        color = Accent, fontFamily = ManropeFamily, fontSize = 11.sp)

    val edited = habits.find { it.id == editHabitId }
    if (edited != null) {
        val checked = editDate in plan.history(edited)
        AlertDialog(onDismissRequest = { editHabitId = null }, title = { Text(edited.name) },
            text = { Text("$editDate · " + if (checked) "Checked in" else "No recorded check-in") },
            confirmButton = { HapticTextButton(onClick = {
                if (editDate == today.toString()) toggle(edited)
                else update(plan.reviseHistory(edited, LocalDate.parse(editDate)))
                editHabitId = null
            }) { Text(if (checked) "Undo check-in" else "Check in") } },
            dismissButton = {
                Row {
                    HapticTextButton(onClick = { update(edited.copy(archivedAt = if (archivedView) null else System.currentTimeMillis())); editHabitId = null }) {
                        Text(if (archivedView) "Restore" else "Archive")
                    }
                    HapticTextButton(onClick = { editHabitId = null }) { Text("Close") }
                }
            })
    }
}

internal fun LazyListScope.threadLibrary(kind: String, id: String, filters: CollectionFilter, today: LocalDate, tasks: List<TaskWithRelatedNames>, deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>, notes: NotesFeedState, deletedNotes: List<NoteWithRelatedNames>, habits: List<Habit>, plan: DayPlan, timer: ThreadTimer, visit: (String) -> Unit,
    row: @Composable (TaskWithRelatedNames) -> Unit, toggle: (Habit) -> Unit, complete: (TaskWithRelatedNames) -> Unit,
    habitBackLabel: String,
    vm: MainViewModel, back: () -> Unit) {
    val project = projects.find { it.project.id == id }
    val task = (tasks + deletedTasks).find { it.task.id == id }
    val note = (notes.notes + deletedNotes).find { it.note.id == id }
    when (kind) {
        "Library" -> {
            item {
                Column(Modifier.fillMaxWidth()) {
                    LibraryBack("← DAY THREAD", back)
                    Spacer(Modifier.height(12.dp))
                    Heading("Library")
                    Spacer(Modifier.height(7.dp))
                    Text("Everything you’ve kept.\nNot just what’s on today.", color = Muted,
                        fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(20.dp))
                    LibrarySearchPrompt { visit("Search") }
                    Spacer(Modifier.height(30.dp))
                    LibraryCollectionRow("Tasks", tasks.size, "Open, completed and archived", Icons.Outlined.Checklist) { visit("All tasks") }
                    LibraryCollectionRow("Habits", habits.size, "Routines, streaks and check-in history", Icons.Outlined.Replay) { visit("Habits") }
                    LibraryCollectionRow("Projects", projects.size, "Active goals and finished work", Icons.Outlined.Layers) { visit("Projects") }
                    LibraryCollectionRow("Notes", notes.notes.size, "Short thoughts and linked context", Icons.Outlined.EditNote) { visit("Notes") }
                    LibraryCollectionRow("Settings", null, "Interaction and app preferences", Icons.Outlined.Settings) { visit("Settings") }
                    Spacer(Modifier.height(18.dp))
                    Text("Each collection includes its own date and status filters.\nNothing disappears when the day ends.",
                        color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
        "Settings" -> item { AppSettingsScreen(vm, back) }
        "Search" -> item { ThreadSearch(tasks, projects, notes.notes, habits, visit) }
        "Create task", "Create dated task", "Create project task", "Edit task" -> item {
            TaskDraftScreen(
                task = if (kind == "Edit task") task else null,
                initialDate = when (kind) { "Create dated task" -> id; "Edit task" -> task?.task?.dueStartDate; else -> null },
                initialProjectId = if (kind == "Create project task") id else if (kind == "Edit task") task?.task?.projectId else null,
                projects = projects,
                today = today,
                plan = plan,
                vm = vm,
                onSaved = { back() }
            )
        }
        "Create project" -> item { ProjectDraftScreen(project = null, vm = vm, onSaved = { back() }) }
        "Edit project" -> project?.let { entry -> item { ProjectDraftScreen(project = entry.project, vm = vm, onSaved = { back() }) } }
        "Create note", "Create project note", "Edit note" -> item {
            NoteDraftScreen(
                note = if (kind == "Edit note") note else null,
                projectId = when (kind) { "Create project note" -> id; "Edit note" -> note?.note?.projectId; else -> null },
                vm = vm,
                onSaved = { back() }
            )
        }
        "Habits" -> item { HabitHistoryScreen(habits, today, plan, toggle, vm::insertHabit, vm::updateHabit, habitBackLabel, back) }
        "All tasks", "Projects", "Notes" -> item {
            LibraryCollectionScreen(kind, tasks, deletedTasks, projects, notes.notes, deletedNotes, filters, visit, back, complete)
        }
        "Project" -> project?.let { entry -> item {
            ProjectDetailScreen(entry, tasks, notes.notes, today, plan, vm, visit, back)
        } }
        "Task" -> task?.let { entry -> item {
            TaskDetailScreen(entry, tasks, notes.notes, today, plan, timer, vm, visit, back) { complete(entry) }
        } }
        "Note" -> note?.let { entry -> item {
            NoteDetailScreen(entry, tasks, today, vm, visit, back)
        } }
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

@Composable
private fun TaskDraftScreen(
    task: TaskWithRelatedNames?,
    initialDate: String?,
    initialProjectId: String?,
    projects: List<ProjectWithStats>,
    today: LocalDate,
    plan: DayPlan,
    vm: MainViewModel,
    onSaved: () -> Unit
) {
    val openDatePicker = LocalThemedDatePicker.current
    val original = task?.task
    var title by rememberSaveable(original?.id, initialDate) { mutableStateOf(original?.taskName.orEmpty()) }
    var description by rememberSaveable(original?.id, initialDate) { mutableStateOf(original?.taskDescription.orEmpty()) }
    var date by rememberSaveable(original?.id, initialDate) { mutableStateOf(initialDate ?: original?.dueStartDate) }
    var projectId by rememberSaveable(original?.id, initialProjectId) { mutableStateOf(initialProjectId) }
    var priority by rememberSaveable(original?.id) { mutableStateOf(original?.priority ?: "Medium") }
    var startTime by rememberSaveable(original?.id) { mutableStateOf(original?.startTime.orEmpty()) }
    var estimate by rememberSaveable(original?.id) { mutableStateOf(original?.id?.let(plan::estimateOrNull)?.toString().orEmpty()) }
    Heading(if (original == null) "A task, captured." else "Task details")
    OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Task") }, singleLine = true)
    OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 2)
    Caption("DATE")
    CommandStrip {
        Command(date ?: "Waiting Room", date == null) { date = null }
        Command("Today") { date = today.toString() }
        Command("Choose date") { openDatePicker(date?.let(LocalDate::parse) ?: today) { date = it.toString() } }
    }
    OutlinedTextField(startTime, { startTime = it }, Modifier.fillMaxWidth(), label = { Text("Start time (HH:mm, optional)") }, singleLine = true)
    if (original != null) {
        OutlinedTextField(estimate, { estimate = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(),
            label = { Text("Estimate in minutes") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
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
                original.reminderMode, startTime.trim().ifBlank { null }, original.endTime, original.recurrenceRule)
            if (original != null && estimate.isNotBlank()) plan.allocate(original.id, estimate.toIntOrNull()?.coerceAtLeast(1) ?: plan.estimate(original.id))
            onSaved()
        }
    }
}

@Composable
private fun ProjectDraftScreen(project: Project?, vm: MainViewModel, onSaved: () -> Unit) {
    var name by rememberSaveable(project?.id) { mutableStateOf(project?.name.orEmpty()) }
    var description by rememberSaveable(project?.id) { mutableStateOf(project?.description.orEmpty()) }
    var targetDate by rememberSaveable(project?.id) { mutableStateOf(project?.endDate) }
    val openDatePicker = LocalThemedDatePicker.current
    Heading(if (project == null) "A project to work through." else "Project details")
    OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Project name") }, singleLine = true)
    OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 3)
    Command("Target: ${targetDate ?: "Choose date"}") {
        openDatePicker(targetDate?.let(LocalDate::parse) ?: LocalDate.now()) { targetDate = it.toString() }
    }
    Command(if (project == null) "Create project" else "Save project", true) {
        if (name.isNotBlank()) {
            if (project == null) vm.createProject(name.trim(), description.trim().ifBlank { null }, endDate = targetDate)
            else vm.updateProject(project.copy(name = name.trim(), description = description.trim().ifBlank { null }, endDate = targetDate, lastEditedTime = System.currentTimeMillis()))
            onSaved()
        }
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
    remember(content) {
        val malformedLegacyMedia = Regex("(?i)content://|image%3a|!\\[image").containsMatchIn(content)
        parseNoteBody(content).mapNotNull { block ->
            val cleaned = cleanLegacyNoteText(block.text)
            if ((cleaned.isBlank() || (malformedLegacyMedia && cleaned.matches(Regex("[\\s.\\[\\]():/+t-]+")))) && block.kind != NoteBodyKind.DIVIDER) null
            else if (malformedLegacyMedia && cleaned.contains("▧ Image")) block.copy(kind = NoteBodyKind.IMAGE, text = "Image attachment")
            else block.copy(text = cleaned)
        }
    }.forEach { block ->
        val bodyText = block.text
        when (block.kind) {
            NoteBodyKind.DIVIDER -> HorizontalDivider()
            NoteBodyKind.CHECKLIST -> Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (block.checked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank, null,
                    tint = if (block.checked) Accent else Muted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(9.dp))
                Text(noteRichText(bodyText, Accent), color = Ink, fontFamily = ManropeFamily, fontSize = 13.sp, lineHeight = 18.sp)
            }
            NoteBodyKind.HEADING -> Text(bodyText, color = Ink, fontFamily = ManropeFamily, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            NoteBodyKind.QUOTE -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(3.dp).heightIn(min = 44.dp).background(Accent))
                Text("“$bodyText”", Modifier.padding(start = 12.dp, top = 5.dp, bottom = 5.dp),
                    color = Muted, fontFamily = ManropeFamily, fontSize = 17.sp, lineHeight = 23.sp)
            }
            NoteBodyKind.BULLET -> Text("•  $bodyText", color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 20.sp)
            NoteBodyKind.CODE -> Surface(color = Tile, shape = RoundedCornerShape(5.dp)) {
                Text(bodyText, Modifier.fillMaxWidth().padding(12.dp), color = Ink, fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
            }
            NoteBodyKind.IMAGE -> Text("▧  ${bodyText.ifBlank { "Image" }}", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
            NoteBodyKind.LINK -> Text(bodyText, color = Accent, fontFamily = ManropeFamily, fontSize = 14.sp)
            NoteBodyKind.PARAGRAPH -> Text(noteRichText(bodyText, Accent), color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

private fun cleanLegacyNoteText(source: String): String {
    val damagedMedia = Regex("(?i)!?\\[image|content://|image%3a").find(source)
    val malformedMarkdown = Regex("(?i)\\burl\\b|xid|image%3a|\\*\\*|\\[url]").containsMatchIn(source)
    if (damagedMedia != null || malformedMarkdown) {
        val readable = if (damagedMedia != null) {
            source.substring(0, damagedMedia.range.first).trimEnd() + "  ▧ Image"
        } else source
        return readable
            .replace(Regex("(?i)\\[url]|\\(url\\)|\\[[^]]*]"), " ")
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace("*", "")
            .replace(Regex("(?i)(?:bold|italic)+j?|xid|url|image%3a\\S*"), " ")
            .replace(Regex("(?i)\\.xid[^\\s]*"), " ")
            .replace(Regex("^[\\s.\\[\\]():/+t-]+(?=▧)"), "")
            .replace(Regex("[\\[\\]():]+"), " ")
            .replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex("^[\\s.\\[\\]():/+t-]+$"), "")
            .trim()
    }
    return source
        .replace(Regex("\\*([^*]+)-\\*\\*([^*]+)\\*")) { "${it.groupValues[1]}-${it.groupValues[2]}" }
        .replace(Regex("\\s*\\[\\s*]\\s*"), " ")
        .replace(Regex("[ \\t]{2,}"), " ")
        .trim()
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
        val openDatePicker = LocalThemedDatePicker.current
        var choosingProject by rememberSaveable { mutableStateOf(false) }
        CommandStrip {
            Command(filters.date.ifEmpty { if (kind == "Projects") "Target date" else if (kind == "Notes") "Edited date" else "Scheduled date" }) {
                openDatePicker(filters.date.takeIf { it.isNotEmpty() }?.let(LocalDate::parse) ?: LocalDate.now()) { filters.date = it.toString() }
            }
            if (filters.date.isNotEmpty()) Command("All dates") { filters.date = "" }
            if (kind == "Notes") Command(projects.find { it.project.id == filters.project }?.project?.name ?: "All projects") { choosingProject = true }
            if (kind == "Projects") Command(if (filters.targetSort) "Sort: Target" else "Sort: Name") { filters.targetSort = !filters.targetSort }
        }
        if (choosingProject) {
            androidx.compose.material3.DropdownMenu(expanded = true, onDismissRequest = { choosingProject = false }) {
                HapticDropdownMenuItem(text = { Text("All projects") }, onClick = { filters.project = ""; choosingProject = false })
                projects.forEach { entry ->
                    HapticDropdownMenuItem(text = { Text(entry.project.name) }, onClick = { filters.project = entry.project.id; choosingProject = false })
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









