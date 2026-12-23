package com.example.alivetasks.ui.search
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*

internal data class ThreadSearchMatch(val title: String, val kind: String, val destination: String)

@Composable
internal fun rememberThreadSearchMatches(
    query: String,
    tasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>,
    notes: NotesFeedState,
    habits: List<Habit>,
    dailyRitualsEnabled: Boolean
): List<ThreadSearchMatch> {
    val term = query.trim()
    return remember(term, tasks, projects, notes, habits, dailyRitualsEnabled) {
        if (term.isEmpty()) return@remember emptyList()
        buildList {
            for ((task, projectName) in tasks) {
                if (task.taskName.contains(term, true) ||
                    task.taskDescription?.contains(term, true) == true ||
                    projectName?.contains(term, true) == true
                ) {
                    add(ThreadSearchMatch(task.taskName, "Task", "Task/${task.id}"))
                }
            }
            if (dailyRitualsEnabled) {
                habits.filter { it.name.contains(term, true) }
                    .forEach { add(ThreadSearchMatch(it.name, "Habit", "Habits")) }
            }
            projects.map { it.project }.filter { it.name.contains(term, true) }
                .forEach { add(ThreadSearchMatch(it.name, "Project", "Project/${it.id}")) }
            notes.notes.map { it.note }.filter {
                !it.isEncrypted && (it.title.contains(term, true) || it.content.contains(term, true))
            }.forEach { add(ThreadSearchMatch(it.title, "Note", "Note/${it.id}")) }
        }
    }
}

@Composable
internal fun ThreadSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    tasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>,
    notes: NotesFeedState,
    habits: List<Habit>,
    dailyRitualsEnabled: Boolean,
    visit: (String) -> Unit
) {
    val term = query.trim()
    Heading("Search everything")
    OutlinedTextField(query, onQueryChange, modifier = Modifier.fillMaxWidth(),
        label = { Text(if (dailyRitualsEnabled) "Tasks, habits, projects, notes" else "Tasks, projects, notes") }, singleLine = true)
    val matches = rememberThreadSearchMatches(term, tasks, projects, notes, habits, dailyRitualsEnabled)
    when {
        term.isEmpty() -> BodyCaption("Search by name, project, or words from a note.", Modifier.padding(top = 8.dp))
        matches.isEmpty() && !notes.loaded -> {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
            BodyCaption("Loading your notes…", Modifier.padding(top = 8.dp))
        }
        matches.isEmpty() -> {
            Spacer(Modifier.height(8.dp))
            Text("No matches for “$term”", color = Ink, fontFamily = ManropeFamily, fontSize = 17.sp)
            BodyCaption("Try a shorter term or a project name.", Modifier.padding(vertical = 8.dp))
            Command("Clear search") { onQueryChange("") }
        }
        else -> matches.forEach { (title, kind, destination) -> Record(title, kind) { visit(destination) } }
    }
}
