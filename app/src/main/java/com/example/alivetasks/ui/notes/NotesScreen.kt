package com.example.alivetasks.ui.notes

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.CollectionBatchAction.*
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.library.*
import java.time.LocalDate

internal fun LazyListScope.NotesScreen(
    state: LibraryCollectionState,
    notes: List<NoteWithRelatedNames>,
    deletedNotes: List<NoteWithRelatedNames>,
    projects: List<ProjectWithStats>,
    toggleFavorite: (String, Boolean) -> Unit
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
                NoteCollectionRow(entry, filters.selection == "Archived", selection, toggleFavorite) { visit("Note/${entry.note.id}") }
            }
        }
    }
    if (matches.isEmpty()) item {
        CollectionEmptyState("No notes match this view.", if (filterLabels.isEmpty()) "Add note" else "Clear view") {
            if (filterLabels.isEmpty()) visit("Create note")
            else filters.applyView(CollectionFilter.defaultView(state.kind))
        }
    }
}

private fun Note.editedDay(): LocalDate =
    java.time.Instant.ofEpochMilli(lastEditedTime).atZone(java.time.ZoneId.systemDefault()).toLocalDate()

private fun Note.collectionTitle() = if (isEncrypted) "Locked note" else title.ifBlank { "Untitled" }

@Composable
private fun NoteCollectionRow(entry: NoteWithRelatedNames, archived: Boolean, selection: CollectionSelection,
    toggleFavorite: (String, Boolean) -> Unit, open: () -> Unit) {
    val note = entry.note
    val context = listOfNotNull(
        if (archived) "Archived" else entry.projectName ?: entry.taskName ?: "Personal",
        "Favorite".takeIf { note.isPinned }
    ).joinToString(" · ")
    val edited = java.time.Instant.ofEpochMilli(note.lastEditedTime).atZone(java.time.ZoneId.systemDefault())
    val timeFormat = LocalUse24HourTime.current
    CollectionEntryRow(note.id, selection, context, note.collectionTitle(),
        note.emoji.takeUnless { note.isEncrypted }, "Open note", open,
        fallbackIcon = if (note.isEncrypted) ModernIcons.Lock else ModernIcons.RoundedNote,
        dateLabel = "${shortDate(edited.toLocalDate().toString())} · ${edited.toLocalTime().formatThreadTime(timeFormat)}",
        trailing = {
            HapticIconButton(enabled = !archived, onClick = { toggleFavorite(note.id, !note.isPinned) }) {
                Icon(if (note.isPinned) ModernIcons.FavoriteFilled else ModernIcons.Favorite,
                    if (note.isPinned) "Remove favorite" else "Add favorite", tint = if (note.isPinned) Ink else Muted,
                    modifier = Modifier.size(16.dp))
            }
        }) {
        val preview = if (note.isEncrypted) "Encrypted on this device" else
            note.content.lineSequence().firstOrNull { it.isNotBlank() }?.removePrefix("> ")?.take(120).orEmpty()
        if (preview.isNotBlank()) {
            Text(preview, color = Muted, fontFamily = ManropeFamily, fontSize = 13.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
