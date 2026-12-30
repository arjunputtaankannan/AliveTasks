package com.example.alivetasks.ui.library

import com.example.alivetasks.ui.icons.ModernIcons

import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.example.alivetasks.util.parseLocalDateOrNull

@Composable
internal fun CollectionTopControls(
    kind: LibraryCollectionKind, filters: CollectionFilter, tasks: List<TaskWithRelatedNames>,
    deletedTasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>, today: LocalDate, collapse: Boolean, openLibrary: () -> Unit
) {
    val pickRange = LocalDateRangePicker.current
    Row(Modifier.fillMaxWidth().heightIn(min = PageControlsHeight), verticalAlignment = Alignment.CenterVertically) {
        LibraryTrigger(onClick = openLibrary)
        Row(
            Modifier.weight(1f).padding(start = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val label = filters.dateLabel() ?: when (kind) {
                LibraryCollectionKind.Projects -> "Target date"
                LibraryCollectionKind.Notes -> "Edited date"
                else -> "Date"
            }
            if (kind != LibraryCollectionKind.Tasks || filters.selection !in setOf("Today", "Inbox")) {
                CollectionSortButton(label, ModernIcons.RoundedCalendar, modifier = Modifier.weight(1f, fill = false)) {
                    pickRange(filters.date.parseLocalDateOrNull() ?: today, filters.endDate.parseLocalDateOrNull(), emptySet()) {
                        start, end -> filters.setDates(start, end)
                    }
                }
            }
            CollectionViewMenu(kind, filters, tasks, deletedTasks, projects, notes, collapse, compact = true)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.collectionPageControls(
    state: LibraryCollectionState,
    showing: Int,
    filterLabels: List<String>,
    heading: @Composable () -> Unit,
    available: () -> Set<String>,
    eligible: (Set<String>) -> Map<CollectionBatchAction, Set<String>>
) {
    item(key = "collection-header") {
        Column(Modifier.fillMaxWidth()) {
            heading()
            if (!state.selection.active && filterLabels.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                CollectionFilterSummary(showing, filterLabels) {
                    state.filters.applyView(CollectionFilter.defaultView(state.kind))
                }
            }
        }
    }
    if (state.selection.active) stickyHeader(key = "collection-selection") {
        CollectionSelectionBar(
            state.selection, available(), eligible(state.selection.ids).filterValues { it.isNotEmpty() },
            state.applySelection
        )
    }
}

internal data class CollectionSection<T>(val id: String, val title: String?, val entries: List<T>)

internal fun LazyListScope.collectionSectionExpanded(
    kind: String, section: CollectionSection<*>, filters: CollectionFilter, collapseByDefault: Boolean
): Boolean {
    val title = section.title ?: return true
    val key = filters.taskGroup to section.id
    val overridden = key in filters.taskGroupExpansionOverrides
    val expanded = (filters.taskGroup == TaskGroup.None || !(filters.collapseGroups ?: collapseByDefault)) != overridden
    item(key = "library-$kind-section-${key.first}-${key.second}", contentType = "library-section") {
        TaskGroupHeader(title, section.entries.size, expanded) {
            filters.taskGroupExpansionOverrides = if (overridden) filters.taskGroupExpansionOverrides - key
            else filters.taskGroupExpansionOverrides + key
        }
    }
    return expanded
}

internal fun LibraryCollectionKind.viewTabs(): List<FloatingViewTab> = when (this) {
    LibraryCollectionKind.Home -> emptyList()
    LibraryCollectionKind.Tasks -> listOf(
        FloatingViewTab("Today", "Today", ModernIcons.RoundedCalendar, ModernIcons.CalendarFilled),
        FloatingViewTab("All", "All", ModernIcons.RoundedTasks, ModernIcons.TasksFilled),
        FloatingViewTab("Due", "Due", ModernIcons.Clock, ModernIcons.ClockFilled),
        FloatingViewTab("Inbox", "Inbox", ModernIcons.Inbox, ModernIcons.InboxFilled),
        FloatingViewTab("Open", "Open", ModernIcons.OpenStatus, ModernIcons.OpenStatusFilled),
        FloatingViewTab("Done", "Done", ModernIcons.DoneStatus, ModernIcons.DoneStatus),
        FloatingViewTab("Archived", "Archived", ModernIcons.Archive, ModernIcons.ArchiveFilled)
    )
    LibraryCollectionKind.Projects -> listOf(
        FloatingViewTab("All", "All", ModernIcons.Project, ModernIcons.ProjectFilled),
        FloatingViewTab("Active", "Active", ModernIcons.ActiveStatus, ModernIcons.ActiveStatusFilled),
        FloatingViewTab("Done", "Done", ModernIcons.DoneStatus, ModernIcons.DoneStatus),
        FloatingViewTab("Archived", "Archived", ModernIcons.Archive, ModernIcons.ArchiveFilled)
    )
    LibraryCollectionKind.Notes -> listOf(
        FloatingViewTab("Recents", "Recents", ModernIcons.Clock, ModernIcons.ClockFilled),
        FloatingViewTab("All", "All", ModernIcons.RoundedNote, ModernIcons.NoteFilled),
        FloatingViewTab("Personal", "Personal", ModernIcons.Profile, ModernIcons.ProfileFilled),
        FloatingViewTab("Favorites", "Favorites", ModernIcons.Favorite, ModernIcons.FavoriteFilled),
        FloatingViewTab("Archived", "Archived", ModernIcons.Archive, ModernIcons.ArchiveFilled)
    )
}

@Composable
internal fun TaskGroupHeader(title: String, count: Int, expanded: Boolean, toggle: () -> Unit) {
    Row(
        Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 48.dp)
            .semantics { heading(); stateDescription = if (expanded) "Expanded" else "Collapsed" }
            .clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClick = toggle)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily,
            fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 23.sp)
        Caption(count.toString())
        Icon(if (expanded) ModernIcons.ChevronUp else ModernIcons.ChevronDown,
            null, tint = Muted, modifier = Modifier.size(20.dp))
    }
}

internal val CollectionGroupDateFormat = DateTimeFormatter.ofPattern("MMM d, uuuu")

@Composable
internal fun CollectionChecklistItem(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .then(if (enabled) Modifier.appHapticClickable(
                onClickLabel = if (checked) "Uncheck $title" else "Complete $title",
                onClick = onToggle
            ) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TaskCheckboxMark(checked)
        Text(title, color = if (checked) Muted else Ink, fontFamily = PrimaryFontFamily,
            fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun CollectionEntryRow(
    id: String,
    selection: CollectionSelection,
    context: String?,
    title: String,
    emoji: String?,
    openLabel: String,
    open: () -> Unit,
    dateLabel: String? = null,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    reminderMode: String? = null,
    colorHex: String? = null,
    contextContent: (@Composable () -> Unit)? = null,
    dateContent: (@Composable () -> Unit)? = null,
    compact: Boolean = false,
    aboveTitle: (@Composable () -> Unit)? = null,
    details: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalHomeGlass.current
    Column(Modifier.fillMaxWidth().threadItemGlass()) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .collectionItemClick(id, selection, openLabel, open)
                .padding(vertical = if (compact) 6.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            if (context != null || contextContent != null || dateContent != null || dateLabel != null) Row(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (contextContent == null) context?.let { Caption(it.uppercase()) } else contextContent()
                }
                if (dateContent != null) dateContent() else dateLabel?.let { Caption(it) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    if (aboveTitle != null) {
                        val iconIndent = if (!emoji.isNullOrBlank() || fallbackIcon != null) {
                            with(androidx.compose.ui.platform.LocalDensity.current) { ListTitleIconWidth.toDp() }
                        } else 0.dp
                        Box(Modifier.padding(start = iconIndent, bottom = 2.dp)) { aboveTitle() }
                    }
                    ReminderTitle(title, reminderMode, color = Ink,
                        fontFamily = PrimaryFontFamily, fontWeight = FontWeight.Medium,
                        fontSize = 24.sp, lineHeight = 27.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        leadingEmoji = emoji, leadingIcon = fallbackIcon, leadingColorHex = colorHex)
                }
                if (selection.active) TaskCheckboxMark(id in selection.ids)
                else if (trailing != null) trailing()
                else ListLinkArrow(Ink)
            }
            details()
        }
        if (!glass) TasksDivider(color = compactListDividerColor().copy(alpha = .08f))
    }
}
