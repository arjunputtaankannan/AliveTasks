package com.example.alivetasks.ui.notes

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val matches = source.filter { (filters.selection != "Favorites" || it.note.isPinned) &&
        (filters.project.isEmpty() || it.note.projectId == filters.project) &&
        filters.matchesDate(it.note.editedDay().toString())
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
    val groups = when (filters.taskGroup) {
        TaskGroup.Date -> sorted.groupBy { it.note.editedDay() }.toSortedMap(reverseOrder())
            .map { (date, entries) -> CollectionSection(date.toString(), shortDate(date.toString()), entries) }
        TaskGroup.Project -> sorted.groupBy { it.note.projectId to it.projectName }.entries
            .sortedBy { it.key.second.orEmpty().lowercase() }
            .map { (project, entries) -> CollectionSection(project.first.orEmpty(), project.second ?: "Personal", entries) }
        TaskGroup.Status -> sorted.groupBy { it.note.isPinned }.entries.sortedByDescending { it.key }
            .map { (favorite, entries) -> CollectionSection(favorite.toString(), if (favorite) "Favorites" else "Other notes", entries) }
        else -> listOf(CollectionSection("all", null, sorted))
    }
    groups.forEach { section ->
        if (collectionSectionExpanded("note", section, filters, collapseTaskGroupsByDefault)) {
            items(section.entries, key = { "library-note-${it.note.id}" }, contentType = { "library-note" }) { entry ->
                NoteCollectionRow(entry, filters.selection == "Archived", selection, vm) { visit("Note/${entry.note.id}") }
            }
        }
    }
    if (matches.isEmpty()) item {
        val filtered = filters.project.isNotEmpty() || filters.date.isNotEmpty()
        val showAll = !filtered && filters.selection in setOf("Favorites", "Archived")
        val message = if (filtered) "No notes match these filters." else when (filters.selection) {
            "Favorites" -> "No favorite notes."
            "Archived" -> "No archived notes."
            else -> "No notes yet."
        }
        val detail = when {
            filtered -> "Clear the filters to see more notes."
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
    vm: MainViewModel, open: () -> Unit) {
    val note = entry.note
    val context = if (archived) "Archived" else entry.projectName ?: entry.taskName ?: "Personal"
    val edited = java.time.Instant.ofEpochMilli(note.lastEditedTime).atZone(java.time.ZoneId.systemDefault())
    val timeFormat = LocalUse24HourTime.current
    CollectionEntryRow(note.id, selection, context, note.collectionTitle(),
        note.emoji.takeUnless { note.isEncrypted }, "Open note", open,
        fallbackIcon = if (note.isEncrypted) ModernIcons.Lock else ModernIcons.RoundedNote,
        colorHex = note.colorHex.takeUnless { note.isEncrypted },
        contextContent = if (!archived && note.projectId != null && !entry.projectName.isNullOrBlank()) ({
            RecordIcon(entry.projectEmoji, ModernIcons.RoundedFolder, entry.projectColor, size = 18.dp)
            Caption(context.uppercase())
        }) else null,
        dateLabel = "${shortDate(edited.toLocalDate().toString())} · ${edited.toLocalTime().formatThreadTime(timeFormat)}",
        trailing = {
            HapticIconButton(enabled = !archived, onClick = { vm.toggleNotePinned(note.id, !note.isPinned) }) {
                Icon(if (note.isPinned) ModernIcons.FavoriteFilled else ModernIcons.Favorite,
                    if (note.isPinned) "Remove favorite" else "Add favorite", tint = if (note.isPinned && !archived) Ink else Muted,
                    modifier = Modifier.size(16.dp))
            }
        }) {
        note.typeName?.takeIf { !note.isEncrypted }?.let { type ->
            Text(type, color = Muted, fontFamily = PrimaryFontFamily,
                fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val checklist = remember(note.isEncrypted, note.content) {
            if (note.isEncrypted) emptyList() else parseNoteBody(noteReadingBody(note.content).markdown)
                .filter { it.kind == NoteBodyKind.CHECKLIST }
        }
        if (checklist.isNotEmpty()) {
            var expanded by rememberSaveable(note.id) { mutableStateOf(false) }
            var saving by remember(note.content) { mutableStateOf(false) }
            var saveFailed by remember(note.content) { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            val showItems = expanded && !selection.active
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).then(
                    if (selection.active) Modifier else Modifier.appHapticClickable(
                        onClickLabel = if (expanded) "Collapse checklist" else "Expand checklist"
                    ) { expanded = !expanded }
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(ModernIcons.RoundedTasks, null, tint = Muted, modifier = Modifier.size(18.dp))
                BodyCaption("${checklist.count { it.checked }} of ${checklist.size} checked")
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
        val preview = if (note.isEncrypted) "Encrypted on this device" else if (checklist.isNotEmpty()) "" else
            note.content.lineSequence().firstOrNull { it.isNotBlank() }?.removePrefix("> ")?.take(120).orEmpty()
        if (preview.isNotBlank()) {
            Text(preview, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 13.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
