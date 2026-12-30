package com.example.alivetasks.ui.notes

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.CollectionBatchAction.*
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.text.NoteBodyKind
import com.example.alivetasks.ui.text.noteReadingBody
import com.example.alivetasks.ui.text.parseNoteBody
import com.example.alivetasks.MainViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

internal fun LazyListScope.NotesScreen(
    state: LibraryCollectionState,
    notes: List<NoteWithRelatedNames>,
    deletedNotes: List<NoteWithRelatedNames>,
    projects: List<ProjectWithStats>,
    vm: MainViewModel
) {
    val filters = state.filters
    val selection = state.selection
    val visit = state.visit
    val collapseTaskGroupsByDefault = state.collapseTaskGroupsByDefault
    val source = if (filters.selection == "Archived") deletedNotes else notes
    val today = LocalDate.now()
    val recentDays = today.minusDays(6)..today
    val matches = source.filter { entry ->
        val note = entry.note
        val editedDay = note.editedDay()
        val matchesTab = when (filters.selection) {
            "Recents" -> editedDay in recentDays
            "Personal" -> note.projectId.isNullOrBlank()
            "Favorites" -> note.isPinned
            else -> true
        }
        matchesTab && (filters.project.isEmpty() || note.projectId == filters.project) &&
            filters.matchesDate(editedDay.toString())
    }

    val filterLabels = buildList {
        filters.collectionSort?.label?.let(::add)
        if (filters.taskGroup != TaskGroup.None) add("By ${filters.taskGroup.label.lowercase()}")
        if (filters.project.isNotEmpty()) {
            add(projects.firstOrNull { it.project.id == filters.project }?.project?.name ?: "Selected project")
        }
        filters.dateLabel()?.let(::add)
    }
    collectionPageControls(state, matches.size, filterLabels,
        heading = {
            CollectionOverview("Notes", notes.size, listOf(
                "FAVORITES" to notes.count { it.note.isPinned },
                "LOCKED" to notes.count { it.note.isEncrypted },
                "ARCHIVED" to deletedNotes.size
            ))
        },
        available = { matches.mapTo(mutableSetOf()) { it.note.id } },
        eligible = { selected ->
            val entries = matches.map { it.note }.filter { it.id in selected }
            mapOf(
                FavoriteNotes to entries.filter { it.deletedAt == null && !it.isPinned }.mapTo(mutableSetOf()) { it.id },
                UnfavoriteNotes to entries.filter { it.deletedAt == null && it.isPinned }.mapTo(mutableSetOf()) { it.id },
                ArchiveNotes to entries.filter { it.deletedAt == null }.mapTo(mutableSetOf()) { it.id },
                RestoreNotes to entries.filter { it.deletedAt != null }.mapTo(mutableSetOf()) { it.id }
            )
        }
    )

    val sorted = when (filters.collectionSort) {
        CollectionSort.Name -> matches.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.note.collectionTitle() })
        CollectionSort.Oldest -> matches.sortedBy { it.note.lastEditedTime }
        else -> matches.sortedByDescending { it.note.lastEditedTime }
    }
    val usesRecentSections = filters.selection == "Recents" && filters.taskGroup == TaskGroup.None
    val groups = when {
        usesRecentSections -> {
            val yesterday = today.minusDays(1)
            val bySection = sorted.groupBy { entry ->
                when (entry.note.editedDay()) {
                    today -> "Today"
                    yesterday -> "Yesterday"
                    else -> "Earlier"
                }
            }
            listOf("Today", "Yesterday", "Earlier").mapNotNull { title ->
                bySection[title]?.let { CollectionSection("recent-$title", title, it) }
            }
        }
        filters.taskGroup == TaskGroup.Date -> sorted.groupBy { it.note.editedDay() }.toSortedMap(reverseOrder())
            .map { (date, entries) -> CollectionSection(date.toString(), shortDate(date.toString()), entries) }
        filters.taskGroup == TaskGroup.Project -> sorted.groupBy { it.note.projectId to it.projectName }.entries
            .sortedBy { it.key.second.orEmpty().lowercase() }
            .map { (project, entries) -> CollectionSection(project.first.orEmpty(), project.second ?: "Personal", entries) }
        filters.taskGroup == TaskGroup.Status -> sorted.groupBy { it.note.isPinned }.entries.sortedByDescending { it.key }
            .map { (favorite, entries) -> CollectionSection(favorite.toString(), if (favorite) "Favorites" else "Other notes", entries) }
        else -> listOf(CollectionSection("all", null, sorted))
    }
    groups.forEach { section ->
        if (usesRecentSections) {
            item(key = "library-note-section-${section.id}", contentType = "library-section") {
                Caption(section.title.orEmpty(), Modifier.padding(top = 8.dp, bottom = 2.dp).semantics { heading() })
            }
        }
        if (usesRecentSections || collectionSectionExpanded("note", section, filters, collapseTaskGroupsByDefault)) {
            items(section.entries, key = { "library-note-${it.note.id}" }, contentType = { "library-note" }) { entry ->
                NoteCollectionRow(entry, filters.selection == "Archived", selection, vm, visit)
            }
        }
    }
    if (matches.isEmpty()) item {
        val filtered = filters.project.isNotEmpty() || filters.date.isNotEmpty()
        val showAll = !filtered && filters.selection in setOf("Recents", "Personal", "Favorites", "Archived")
        val message = if (filtered) "No notes match these filters." else when (filters.selection) {
            "Recents" -> "No recently edited notes."
            "Personal" -> "No personal notes."
            "Favorites" -> "No favorite notes."
            "Archived" -> "No archived notes."
            else -> "No notes yet."
        }
        val detail = when {
            filtered -> "Clear the filters to see more notes."
            filters.selection == "Recents" -> "Notes edited in the last 7 days appear here."
            filters.selection == "Personal" -> "Notes without a project appear here."
            filters.selection == "Favorites" -> "Star a note to find it here."
            filters.selection == "Archived" -> "Notes you archive will appear here."
            else -> "Add a note for an idea, checklist, or something you want to remember."
        }
        CollectionEmptyState(message, when {
            filtered -> "Clear filters"
            showAll -> "View all notes"
            else -> "Add note"
        }, actionIcon = if (filtered) ModernIcons.CircledClose else ModernIcons.RoundedNote, detail = detail) {
            when {
                filtered -> filters.applyView(CollectionFilter(filters.selection))
                showAll -> filters.selection = "All"
                else -> visit("Create note")
            }
        }
    }
}

private fun Note.editedDay(): LocalDate =
    java.time.Instant.ofEpochMilli(lastEditedTime).atZone(java.time.ZoneId.systemDefault()).toLocalDate()

private fun Note.collectionTitle() = if (isEncrypted) "Locked note" else title.ifBlank { "Untitled" }

@Composable
private fun NoteCollectionRow(entry: NoteWithRelatedNames, archived: Boolean, selection: CollectionSelection,
    vm: MainViewModel, visit: (String) -> Unit) {
    val note = entry.note
    val open = { visit("Note/${note.id}") }
    val projectId = note.projectId
    val projectName = entry.projectName
    val edited = java.time.Instant.ofEpochMilli(note.lastEditedTime).atZone(java.time.ZoneId.systemDefault())
    val editedTime = edited.toLocalTime().formatThreadTime(LocalUse24HourTime.current)
    val blocks = remember(note.isEncrypted, note.content) {
        if (note.isEncrypted) emptyList() else parseNoteBody(noteReadingBody(note.content).markdown)
    }
    val checklist = blocks.filter { it.kind == NoteBodyKind.CHECKLIST }
    val preview = if (note.isEncrypted) "Encrypted on this device" else blocks.asSequence()
        .filter { it.kind !in setOf(NoteBodyKind.DIVIDER, NoteBodyKind.IMAGE) }
        .map { it.text.trim() }.filter { it.isNotBlank() }.take(2).joinToString(" ")
    CollectionEntryRow(note.id, selection, null, note.collectionTitle(),
        note.emoji.takeUnless { note.isEncrypted }, "Open note", open,
        fallbackIcon = if (note.isEncrypted) ModernIcons.Lock else ModernIcons.RoundedNote,
        colorHex = note.colorHex.takeUnless { note.isEncrypted },
        compact = true,
        trailing = {
            HapticIconButton(enabled = !archived, onClick = { vm.toggleNotePinned(note.id, !note.isPinned) }) {
                Icon(if (note.isPinned) ModernIcons.FavoriteFilled else ModernIcons.Favorite,
                    if (note.isPinned) "Remove favorite" else "Add favorite", tint = if (note.isPinned && !archived) Ink else Muted,
                    modifier = Modifier.size(16.dp))
            }
        }) {
        if (preview.isNotBlank()) {
            Text(preview, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 13.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (checklist.isNotEmpty()) {
            val checkedCount = checklist.count { it.checked }
            var expanded by rememberSaveable(note.id) { mutableStateOf(false) }
            var saving by remember(note.content) { mutableStateOf(false) }
            var saveFailed by remember(note.content) { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            val showItems = expanded && !selection.active
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp).then(
                    if (selection.active) Modifier else Modifier.appHapticClickable(
                        onClickLabel = if (expanded) "Collapse checklist" else "Expand checklist"
                    ) { expanded = !expanded }
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (checkedCount == checklist.size) {
                    CompletionTick(Accent, Modifier.size(18.dp))
                    Text("All $checkedCount checked", color = Accent, fontFamily = PrimaryFontFamily, fontSize = 13.sp)
                } else {
                    Icon(ModernIcons.RoundedTasks, null, tint = Muted, modifier = Modifier.size(18.dp))
                    BodyCaption("$checkedCount/${checklist.size} checked")
                }
                if (!selection.active) {
                    Icon(if (showItems) ModernIcons.ChevronUp else ModernIcons.ChevronDown,
                        null, tint = Muted, modifier = Modifier.size(16.dp))
                }
            }
            if (showItems) {
                checklist.take(3).forEach { item ->
                    CollectionChecklistItem(item.text, item.checked, enabled = !archived && !saving) {
                        if (!saving) {
                            saving = true
                            saveFailed = false
                            scope.launch {
                                if (!persistNoteChecklist(vm, note, note.content, item.line)) {
                                    saving = false
                                    saveFailed = true
                                }
                            }
                        }
                    }
                }
                if (checklist.size > 3) {
                    Row(Modifier.heightIn(min = 48.dp).appHapticClickable(onClick = open),
                        verticalAlignment = Alignment.CenterVertically) {
                        BodyCaption("Open full checklist")
                    }
                }
                if (saveFailed) Text("Could not update the checklist.", color = RailRed)
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                if (projectId != null && !projectName.isNullOrBlank() && !selection.active) {
                    TaskRecordLink(projectName, ModernIcons.Project, entry.projectEmoji, entry.projectColor,
                        "Open project", onClick = { visit("Project/$projectId") }, compact = true)
                } else {
                    BodyCaption(projectName?.takeIf { it.isNotBlank() } ?: if (projectId.isNullOrBlank()) "Personal" else "Project")
                }
            }
            Caption("${shortDate(edited.toLocalDate().toString())} · $editedTime")
        }
    }
}
