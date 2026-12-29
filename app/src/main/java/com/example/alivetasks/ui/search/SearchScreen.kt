package com.example.alivetasks.ui.search
import com.example.alivetasks.reminder.titleReminderMode
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.quotes.DayQuotes
import com.example.alivetasks.ui.quotes.quoteSearchMatches
import com.example.alivetasks.ui.quotes.bookSearchMatches
import com.example.alivetasks.ui.vault.VaultHomeSearch
import com.example.alivetasks.ui.vault.UnlockSecretsSearchResult
import com.example.alivetasks.ui.vault.homeVaultMatches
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

internal data class ThreadSearchMatch(
    val title: String, val kind: String, val destination: String, val copyable: Boolean = false,
    val reminderMode: String? = null, val colorHex: String? = null, val emoji: String? = null
)

internal enum class ThreadSearchScope(val label: String) {
    ALL("everything"), TASKS("tasks"), PROJECTS("projects"), NOTES("notes"), HABITS("rituals")
}

@Composable
internal fun rememberThreadSearchMatches(
    query: String,
    tasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>,
    notes: NotesFeedState,
    habits: List<Habit>,
    dailyRitualsEnabled: Boolean,
    quotes: DayQuotes,
    scope: ThreadSearchScope
): List<ThreadSearchMatch> {
    val term = query.trim()
    val quoteMatches = if (term.isNotEmpty() && scope == ThreadSearchScope.ALL) {
        quotes.quoteSearchMatches(term) + quotes.bookSearchMatches(term)
    } else emptyList()
    return remember(term, tasks, projects, notes, habits, dailyRitualsEnabled, scope, quoteMatches) {
        if (term.isEmpty()) return@remember emptyList()
        buildList {
            if (scope == ThreadSearchScope.ALL || scope == ThreadSearchScope.TASKS) for ((task, projectName) in tasks) {
                if (task.taskName.contains(term, true) ||
                    task.taskDescription?.contains(term, true) == true ||
                    projectName?.contains(term, true) == true
                ) {
                    add(ThreadSearchMatch(task.taskName, "Task", "Task/${task.id}",
                        reminderMode = task.titleReminderMode()))
                }
            }
            if (dailyRitualsEnabled && (scope == ThreadSearchScope.ALL || scope == ThreadSearchScope.HABITS)) {
                habits.filter { it.name.contains(term, true) }
                    .forEach { add(ThreadSearchMatch(it.name, "Ritual", "Habits/${it.id}")) }
            }
            if (scope == ThreadSearchScope.ALL || scope == ThreadSearchScope.PROJECTS) projects.map { it.project }.filter { it.name.contains(term, true) }
                .forEach { project ->
                    add(ThreadSearchMatch(project.name, "Project", "Project/${project.id}",
                        reminderMode = project.titleReminderMode(), colorHex = project.colorHex, emoji = project.emoji))
                }
            if (scope == ThreadSearchScope.ALL || scope == ThreadSearchScope.NOTES) notes.notes.map { it.note }.filter {
                !it.isEncrypted && (it.title.contains(term, true) || it.content.contains(term, true))
            }.forEach { add(ThreadSearchMatch(it.title, "Note", "Note/${it.id}", colorHex = it.colorHex, emoji = it.emoji)) }
            addAll(quoteMatches)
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
    quotes: DayQuotes,
    scope: ThreadSearchScope,
    visit: (String) -> Unit,
    showVaultSearch: Boolean = false,
    vaultSearch: VaultHomeSearch? = null,
    unlockVaultSearch: () -> Unit = {}
) {
    val term = query.trim()
    val waitsForNotes = scope == ThreadSearchScope.ALL || scope == ThreadSearchScope.NOTES
    Heading("Search ${scope.label}")
    OutlinedTextField(query, onQueryChange, modifier = Modifier.fillMaxWidth(),
        label = { Text("Search ${scope.label}") }, singleLine = true)
    val matches = rememberThreadSearchMatches(term, tasks, projects, notes, habits, dailyRitualsEnabled, quotes, scope) +
        if (showVaultSearch && scope == ThreadSearchScope.ALL) homeVaultMatches(term, vaultSearch) else emptyList()
    when {
        term.isEmpty() -> BodyCaption("Search by name or content.", Modifier.padding(top = 8.dp))
        matches.isEmpty() && waitsForNotes && !notes.loaded -> {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
            BodyCaption("Loading your notes…", Modifier.padding(top = 8.dp))
        }
        matches.isEmpty() -> {
            CollectionEmptyContent("No matches for “$term”", Modifier.fillMaxWidth().heightIn(min = 180.dp),
                actionLabel = "Clear search", actionIcon = ModernIcons.CircledClose,
                detail = "Try a shorter or different search term.") { onQueryChange("") }
        }
        else -> matches.forEach { match ->
            when {
                match.kind != "Vault" -> Record(match.title, match.kind, match.reminderMode,
                    icon = when (match.kind) {
                        "Project" -> com.example.alivetasks.ui.icons.ModernIcons.Project
                        "Note" -> com.example.alivetasks.ui.icons.ModernIcons.RoundedNote
                        "Ritual" -> com.example.alivetasks.ui.icons.ModernIcons.Ritual
                        else -> null
                    }, emoji = match.emoji, colorHex = match.colorHex) { visit(match.destination) }
                match.destination == UnlockSecretsSearchResult -> Record(match.title, "Vault") { unlockVaultSearch() }
                else -> Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(match.title, modifier = Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily)
                    if (match.copyable) HapticTextButton(onClick = { vaultSearch?.copy?.invoke(match.destination) }) {
                        Text("Copy", color = Ink)
                    }
                }
            }
        }
    }
}
