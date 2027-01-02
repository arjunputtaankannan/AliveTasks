package com.example.alivetasks.ui.notes

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.CollectionBatchAction.*
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.text.NoteBodyBlock
import com.example.alivetasks.ui.text.NoteBodyKind
import com.example.alivetasks.ui.text.noteReadableMarkdown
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
    vm: MainViewModel,
    columns: Int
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
            val archived = filters.selection == "Archived"
            if (columns == 1) {
                items(section.entries, key = { "library-note-${it.note.id}" }, contentType = { "library-note" }) { entry ->
                    NoteCollectionRow(entry, archived, selection, vm, visit)
                }
            } else {
                // Keep section headers and selection full-width in the shared lazy list.
                items(section.entries.chunked(columns), key = { "library-note-${it.first().note.id}" },
                    contentType = { "library-note-grid" }) { row ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { entry ->
                            key(entry.note.id) {
                                NoteCollectionRow(entry, archived, selection, vm, visit, grid = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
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

internal fun noteCollectionPreview(blocks: List<NoteBodyBlock>): String = blocks.asSequence()
    .filter { it.kind != NoteBodyKind.DIVIDER && it.kind != NoteBodyKind.IMAGE }
    .map { if (it.kind == NoteBodyKind.CODE) it.text else noteReadableMarkdown(it.text) }
    .filter { it.isNotBlank() }
    .take(2)
    .joinToString(" ")

@Composable
private fun NoteCollectionRow(entry: NoteWithRelatedNames, archived: Boolean, selection: CollectionSelection,
    vm: MainViewModel, visit: (String) -> Unit, grid: Boolean = false, modifier: Modifier = Modifier) {
    val note = entry.note
    val open = { visit("Note/${note.id}") }
    val projectId = note.projectId
    val projectName = entry.projectName
    val edited = java.time.Instant.ofEpochMilli(note.lastEditedTime).atZone(java.time.ZoneId.systemDefault())
    val date = shortDate(edited.toLocalDate().toString())
    val blocks = remember(note.isEncrypted, note.content) {
        if (note.isEncrypted) emptyList() else parseNoteBody(noteReadingBody(note.content).markdown)
    }
    val checklist = remember(blocks) { blocks.filter { it.kind == NoteBodyKind.CHECKLIST } }
    val preview = remember(blocks, note.isEncrypted) {
        if (note.isEncrypted) "Encrypted on this device" else noteCollectionPreview(blocks)
    }
    val emoji = note.emoji.takeUnless { note.isEncrypted }
    val icon = if (note.isEncrypted) ModernIcons.Lock else ModernIcons.RoundedNote
    val color = note.colorHex.takeUnless { note.isEncrypted }

    @Composable
    fun Favorite() {
        HapticIconButton(enabled = !archived, onClick = { vm.toggleNotePinned(note.id, !note.isPinned) }) {
            Icon(if (note.isPinned) ModernIcons.FavoriteFilled else ModernIcons.Favorite,
                if (note.isPinned) "Remove favorite" else "Add favorite", tint = if (note.isPinned && !archived) Ink else Muted,
                modifier = Modifier.size(16.dp))
        }
    }

    @Composable
    fun ProjectLink() {
        if (projectId != null && !projectName.isNullOrBlank() && !selection.active) {
            TaskRecordLink(projectName, ModernIcons.Project, entry.projectEmoji, entry.projectColor,
                "Open project", onClick = { visit("Project/$projectId") }, compact = true)
        } else {
            BodyCaption(projectName?.takeIf { it.isNotBlank() } ?: if (projectId.isNullOrBlank()) "Personal" else "Project")
        }
    }

    @Composable
    fun Checklist() {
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
                horizontalArrangement = Arrangement.spacedBy(if (grid) 4.dp else 8.dp)
            ) {
                if (checkedCount == checklist.size) {
                    CompletionTick(Accent, Modifier.size(18.dp))
                    Text(if (grid) "$checkedCount/$checkedCount" else "All $checkedCount checked",
                        Modifier.weight(1f, fill = false), color = Accent, fontFamily = PrimaryFontFamily, fontSize = 13.sp)
                } else {
                    Icon(ModernIcons.RoundedTasks, null, tint = Muted, modifier = Modifier.size(18.dp))
                    BodyCaption("$checkedCount/${checklist.size}" + if (grid) "" else " checked",
                        Modifier.weight(1f, fill = false))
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
    }

    if (grid) {
        Column(modifier.dayHomeGlass(14.dp, Tile)
            .collectionItemClick(note.id, selection, "Open note", open)
            .padding(start = 10.dp, end = 8.dp, bottom = 8.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = StandardTouchTarget),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RecordIcon(emoji, icon, color, size = 18.dp)
                Caption(date, Modifier.weight(1f))
                if (selection.active) TaskCheckboxMark(note.id in selection.ids) else Favorite()
            }
            Text(note.collectionTitle(), color = Ink, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.Medium,
                fontSize = 17.sp, lineHeight = 21.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (preview.isNotBlank()) {
                Text(preview, Modifier.padding(top = 3.dp), color = Muted, fontFamily = PrimaryFontFamily,
                    fontSize = 13.sp, lineHeight = 17.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Checklist()
            Spacer(Modifier.weight(1f))
            if (projectId != null) ProjectLink()
        }
    } else {
        CollectionEntryRow(note.id, selection, null, note.collectionTitle(), emoji, "Open note", open,
            fallbackIcon = icon, colorHex = color, preview = preview, trailing = { Favorite() }) {
            Checklist()
            Row(Modifier.fillMaxWidth().heightIn(min = 28.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { ProjectLink() }
                Caption("$date · ${edited.toLocalTime().formatThreadTime(LocalUse24HourTime.current)}")
            }
        }
    }
}
