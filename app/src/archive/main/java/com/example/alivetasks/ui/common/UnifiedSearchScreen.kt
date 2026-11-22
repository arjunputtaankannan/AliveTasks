package com.example.alivetasks.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.screens.notes.NotesFilterChip
import com.example.alivetasks.ui.screens.notes.NotesNoteRow
import com.example.alivetasks.ui.screens.notes.NotesSectionHeader
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.ui.screens.notes.cleanNotePreview
import com.example.alivetasks.ui.text.highlightSearchMatches
import com.example.alivetasks.ui.text.searchTextSnippet
import kotlinx.coroutines.delay
import java.time.LocalDate

/** The category order changes with the tab that opened search; result matching is global. */
enum class GlobalSearchKind { TASKS, PROJECTS, NOTES }

data class GlobalSearchRequest(
    val id: Long,
    val originRoute: String,
    val preferredRoute: String,
    val initialQuery: String = ""
)

fun searchPriorityForRoute(route: String): List<GlobalSearchKind> = when (route) {
    MainViewModel.ENTITY_NOTES -> listOf(GlobalSearchKind.NOTES, GlobalSearchKind.TASKS, GlobalSearchKind.PROJECTS)
    MainViewModel.ENTITY_PROJECTS -> listOf(GlobalSearchKind.PROJECTS, GlobalSearchKind.TASKS, GlobalSearchKind.NOTES)
    else -> listOf(GlobalSearchKind.TASKS, GlobalSearchKind.PROJECTS, GlobalSearchKind.NOTES)
}

fun TaskWithRelatedNames.matchesGlobalSearch(rawQuery: String): Boolean {
    val q = rawQuery.trim()
    if (q.isEmpty()) return true
    return listOfNotNull(
        task.taskName, task.taskDescription, task.status, task.priority, task.dueStartDate,
        task.dueEndDate, task.startTime, task.endTime, projectName,
        task.subtasks.joinToString(" ") { it.title }
    ).any { it.contains(q, ignoreCase = true) }
}

fun Project.matchesGlobalSearch(rawQuery: String): Boolean {
    val q = rawQuery.trim()
    if (q.isEmpty()) return true
    return listOfNotNull(name, description, status, priority, startDate, endDate)
        .any { it.contains(q, ignoreCase = true) }
}

@Composable
fun UnifiedSearchScreen(
    query: String,
    recentSearches: List<String>,
    noteResults: List<NoteWithRelatedNames>,
    tasks: List<TaskWithRelatedNames>,
    projects: List<Project>,
    preferredRoute: String,
    activeFilter: String,
    loading: Boolean,
    onQuery: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onFilter: (String) -> Unit,
    onClose: () -> Unit,
    onOpenNote: (NoteWithRelatedNames) -> Unit,
    onOpenTask: (TaskWithRelatedNames) -> Unit,
    onOpenProject: (Project) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    LaunchedEffect(query) {
        val submittedQuery = query.trim()
        if (submittedQuery.length >= 2) {
            delay(700)
            onSearchSubmit(submittedQuery)
        }
    }

    val normalizedFilter = activeFilter.lowercase()
    val matchingNotes = remember(noteResults, query, normalizedFilter) {
        noteResults.filter { item ->
            val matchesText = query.isBlank() ||
                item.note.title.contains(query.trim(), true) ||
                item.note.content.contains(query.trim(), true) ||
                item.projectName?.contains(query.trim(), true) == true ||
                item.taskName?.contains(query.trim(), true) == true
            val matchesFilter = when (normalizedFilter) {
                "favorites" -> item.note.isPinned
                "vault", "locked" -> item.note.isEncrypted
                "reminders" -> item.note.reminderTimeMillis != null
                "this week" -> item.note.lastEditedTime >= System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
                else -> true
            }
            matchesText && matchesFilter
        }
    }
    val matchingTasks = remember(tasks, query, normalizedFilter) {
        tasks.filter { item ->
            item.matchesGlobalSearch(query) && when (normalizedFilter) {
                "favorites", "vault", "locked" -> false
                "reminders" -> item.task.reminderTimeMillis != null
                "this week" -> item.task.dueStartDate?.let { it in currentWeekRange() } == true
                else -> true
            }
        }
    }
    val matchingProjects = remember(projects, query, normalizedFilter) {
        projects.filter { project ->
            project.matchesGlobalSearch(query) && when (normalizedFilter) {
                "favorites", "vault", "locked", "reminders" -> false
                "this week" -> listOfNotNull(project.startDate, project.endDate).any { it in currentWeekRange() }
                else -> true
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = NotesTokens.PageHorizontal)) {
        Row(
            Modifier.fillMaxWidth().padding(top = NotesTokens.Space12, bottom = NotesTokens.Space14),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)
        ) {
            Surface(
                Modifier.weight(1f).height(NotesTokens.Space46),
                shape = RoundedCornerShape(NotesTokens.Space16),
                color = NotesTokens.Surface
            ) {
                Row(Modifier.padding(horizontal = NotesTokens.Space14), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space17))
                    Spacer(Modifier.width(NotesTokens.Space8))
                    BasicTextField(
                        value = query,
                        onValueChange = onQuery,
                        modifier = Modifier.weight(1f).focusRequester(focusRequester),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(query); keyboardController?.hide() }),
                        cursorBrush = SolidColor(NotesTokens.TextPrimary),
                        textStyle = LocalTextStyle.current.copy(color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type14),
                        decorationBox = { inner -> Box { if (query.isEmpty()) Text("Search notes, tasks, projects", color = NotesTokens.TextTertiary); inner() } }
                    )
                    Icon(Icons.Default.Mic, "Voice search", tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
                }
            }
            TextButton(onClick = onClose) { Text("Cancel", color = NotesTokens.TextSecondary) }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
            listOf("Everything", "Favorites", "Vault", "This week").forEach { label ->
                val selected = when (label) {
                    "Everything" -> normalizedFilter !in setOf("favorites", "vault", "locked", "reminders", "this week")
                    else -> normalizedFilter == label.lowercase()
                }
                NotesFilterChip(label, 0, selected, { onFilter(if (label == "Everything") "All" else label) }, label == "Favorites", Modifier.weight(1f), showCount = false)
            }
        }
        Spacer(Modifier.height(NotesTokens.Space14))

        if (query.isBlank()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("RECENT", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, letterSpacing = NotesTokens.Type1, modifier = Modifier.weight(1f))
                if (recentSearches.isNotEmpty()) Text("Clear", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type10, modifier = Modifier.clickable(onClick = onClearRecentSearches).padding(NotesTokens.Space4))
            }
            if (recentSearches.isEmpty()) Text("No recent searches", color = NotesTokens.TextSecondary, modifier = Modifier.padding(top = NotesTokens.Space12))
            else LazyRow(Modifier.fillMaxWidth().padding(top = NotesTokens.Space6), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                items(recentSearches) { search ->
                    Surface(Modifier.clickable { onRecentSearch(search) }, color = NotesTokens.Surface, shape = RoundedCornerShape(NotesTokens.Space10)) {
                        Row(Modifier.padding(horizontal = NotesTokens.Space10, vertical = NotesTokens.Space7), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space5)) {
                            Icon(Icons.Default.Search, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space12))
                            Text(search, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type10, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.height(NotesTokens.Space22))
            Text("QUICK FILTERS", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, letterSpacing = NotesTokens.Type1)
            Row(Modifier.fillMaxWidth().padding(top = NotesTokens.Space10), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                listOf("Favorites", "Vault", "Reminders", "This week").forEach { label ->
                    NotesFilterChip(label, 0, normalizedFilter == label.lowercase(), { onFilter(label) }, label == "Favorites", Modifier.weight(1f), showCount = false)
                }
            }
            Spacer(Modifier.height(NotesTokens.Space22))
            Text("SEARCH INSIDE", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, letterSpacing = NotesTokens.Type1)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(NotesTokens.Space2), contentPadding = PaddingValues(bottom = NotesTokens.Space16)) {
                items(projects, key = { "search_inside_${it.id}" }) { project ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space10)).clickable { onOpenProject(project) }
                            .padding(vertical = NotesTokens.Space10, horizontal = NotesTokens.Space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)
                    ) {
                        Icon(Icons.Default.Folder, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space14))
                        Text(project.name, color = NotesTokens.TextSecondary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${noteResults.count { note -> note.note.projectId == project.id }} notes", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type9)
                    }
                }
            }
        } else {
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = NotesTokens.TextPrimary, trackColor = NotesTokens.SurfaceHigh)
            val total = matchingNotes.size + matchingTasks.size + matchingProjects.size
            Text("$total results", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type12, modifier = Modifier.padding(vertical = NotesTokens.Space10))
            val orderedKinds = remember(preferredRoute) { searchPriorityForRoute(preferredRoute) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(NotesTokens.Space8), contentPadding = PaddingValues(bottom = NotesTokens.Space20)) {
                orderedKinds.forEach { kind ->
                    when (kind) {
                        GlobalSearchKind.NOTES -> {
                            if (matchingNotes.isNotEmpty()) item(key = "notes_header") { NotesSectionHeader("NOTES", matchingNotes.size) }
                            items(matchingNotes, key = { "search_note_${it.note.id}" }) { note ->
                                val matchingContentLine = if (note.note.isEncrypted) null else note.note.content
                                    .lineSequence()
                                    .firstOrNull { it.contains(query.trim(), ignoreCase = true) }
                                val preview = matchingContentLine?.let { line ->
                                    searchTextSnippet(line.cleanNotePreview(), query)
                                }
                                NotesNoteRow(
                                    item = note,
                                    selected = false,
                                    onClick = { onSearchSubmit(query); onOpenNote(note) },
                                    onLongPress = {},
                                    onFavorite = {},
                                    previewText = preview,
                                    highlightQuery = query
                                )
                            }
                        }
                        GlobalSearchKind.TASKS -> {
                            if (matchingTasks.isNotEmpty()) item(key = "tasks_header") { NotesSectionHeader("TASKS", matchingTasks.size) }
                            items(matchingTasks, key = { "search_task_${it.task.id}" }) { item ->
                                TaskSearchResultRow(item, query, onClick = { onSearchSubmit(query); onOpenTask(item) })
                            }
                        }
                        GlobalSearchKind.PROJECTS -> {
                            if (matchingProjects.isNotEmpty()) item(key = "projects_header") { NotesSectionHeader("PROJECTS", matchingProjects.size) }
                            items(matchingProjects, key = { "search_project_${it.id}" }) { project ->
                                ProjectSearchResultRow(project, query, onClick = { onSearchSubmit(query); onOpenProject(project) })
                            }
                        }
                    }
                }
                if (total == 0 && !loading) item { Text("No matches", color = NotesTokens.TextSecondary, modifier = Modifier.padding(NotesTokens.Space16)) }
                item { Text("Searching notes, tasks, and projects across your database", color = NotesTokens.TextFaint, fontSize = NotesTokens.Type10, modifier = Modifier.padding(NotesTokens.Space8)) }
            }
        }
    }
}

@Composable
private fun TaskSearchResultRow(item: TaskWithRelatedNames, query: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = NotesTokens.Surface,
        shape = RoundedCornerShape(NotesTokens.Space15)
    ) {
        Row(Modifier.padding(NotesTokens.Space14), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space9)) {
            Icon(Icons.Default.CheckCircle, null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space18))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space2)) {
                Text(
                    highlightSearchMatches(item.task.taskName, query, NotesTokens.SearchMatch.copy(alpha = .86f), NotesTokens.Background),
                    color = NotesTokens.TextPrimary,
                    fontSize = NotesTokens.Type13,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val matchingDescription = item.task.taskDescription?.takeIf { it.contains(query, ignoreCase = true) }
                val matchingSubtask = item.task.subtasks.firstOrNull { it.title.contains(query, ignoreCase = true) }?.title
                val metadata = listOfNotNull(
                    item.projectName,
                    item.task.status,
                    item.task.priority.takeIf { it.isNotBlank() },
                    item.task.dueStartDate,
                    item.task.dueEndDate,
                    item.task.startTime,
                    item.task.endTime
                )
                val detail = when {
                    matchingDescription != null -> searchTextSnippet(matchingDescription, query)
                    matchingSubtask != null -> searchTextSnippet(matchingSubtask, query)
                    else -> (metadata.filter { it.contains(query, ignoreCase = true) } + metadata.filterNot { it.contains(query, ignoreCase = true) })
                        .distinct().joinToString(" · ")
                }
                if (detail.isNotBlank()) {
                    Text(
                        highlightSearchMatches(detail, query, NotesTokens.SearchMatch.copy(alpha = .86f), NotesTokens.Background),
                        color = NotesTokens.TextTertiary,
                        fontSize = NotesTokens.Type10,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectSearchResultRow(project: Project, query: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = NotesTokens.Surface,
        shape = RoundedCornerShape(NotesTokens.Space15)
    ) {
        Row(Modifier.padding(NotesTokens.Space14), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
            Icon(Icons.Default.Folder, null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space18))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space2)) {
                Text(
                    highlightSearchMatches(project.name, query, NotesTokens.SearchMatch.copy(alpha = .86f), NotesTokens.Background),
                    color = NotesTokens.TextPrimary,
                    fontSize = NotesTokens.Type13,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val matchingDescription = project.description?.takeIf { it.contains(query, ignoreCase = true) }
                val metadata = listOfNotNull(
                    project.status.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                    project.priority?.lowercase()?.replaceFirstChar { it.uppercase() },
                    project.startDate,
                    project.endDate
                )
                val detail = matchingDescription?.let { searchTextSnippet(it, query) }
                    ?: (metadata.filter { it.contains(query, ignoreCase = true) } + metadata.filterNot { it.contains(query, ignoreCase = true) })
                        .distinct().joinToString(" · ")
                if (detail.isNotBlank()) {
                    Text(
                        highlightSearchMatches(detail, query, NotesTokens.SearchMatch.copy(alpha = .86f), NotesTokens.Background),
                        color = NotesTokens.TextTertiary,
                        fontSize = NotesTokens.Type10,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun currentWeekRange(): ClosedRange<String> {
    val today = LocalDate.now()
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val sunday = monday.plusDays(6)
    return monday.toString()..sunday.toString()
}
