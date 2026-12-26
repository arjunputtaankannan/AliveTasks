package com.example.alivetasks.ui.library

import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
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

@Composable
internal fun CollectionTopControls(
    kind: LibraryCollectionKind, filters: CollectionFilter, tasks: List<TaskWithRelatedNames>,
    deletedTasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>, today: LocalDate, collapse: Boolean,
    updateCollapse: (Boolean) -> Unit, floating: Boolean, back: () -> Unit, openLibrary: () -> Unit
) {
    val sort: @Composable () -> Unit = {
        CollectionViewMenu(kind, filters, tasks, deletedTasks, projects, notes, today,
            collapse, updateCollapse)
    }
    if (floating) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LibraryTrigger(onClick = openLibrary)
            Spacer(Modifier.weight(1f))
            sort()
        }
    } else LibraryBack(AppLabels.LIBRARY_BACK, back, trailing = sort)
}

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.collectionPageControls(
    kind: LibraryCollectionKind,
    state: LibraryCollectionState,
    showing: Int,
    filterLabels: List<String>,
    available: () -> Set<String>,
    eligible: (Set<String>) -> Map<CollectionBatchAction, Set<String>>
) {
    if (!state.selection.active) stickyHeader(key = "collection-controls") {
        Column(
            Modifier.fillMaxWidth().then(state.pinnedBackground()).pointerInput(Unit) {}
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CollectionTabs(kind, state.filters, state.onChanged)
            CollectionFilterSummary(showing, filterLabels)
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
    val expanded = (filters.taskGroup == TaskGroup.None || !collapseByDefault) != overridden
    item(key = "library-$kind-section-${key.first}-${key.second}", contentType = "library-section") {
        TaskGroupHeader(title, section.entries.size, expanded) {
            filters.taskGroupExpansionOverrides = if (overridden) filters.taskGroupExpansionOverrides - key
            else filters.taskGroupExpansionOverrides + key
        }
    }
    return expanded
}

@Composable
internal fun CollectionTabs(kind: LibraryCollectionKind, filters: CollectionFilter, onChanged: () -> Unit) {
    val tabs = when (kind) {
        LibraryCollectionKind.Projects -> listOf("All", "Active", "Done")
        LibraryCollectionKind.Notes -> listOf("All", "Favorites")
        else -> listOf("Today", "All", "Due", "Inbox")
    }
    val extraTabs = if (kind == LibraryCollectionKind.Tasks) listOf("Open", "Done", "Archived") else listOf("Archived")
    val selected = filters.selection
    var expanded by remember { mutableStateOf(false) }
    ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                LibraryTabs(tabs, selected, grouped = true) {
                    if (filters.selection != it) {
                        filters.selection = it
                        onChanged()
                    }
                }
            }
            Box {
                val active = selected in extraTabs
                Box(
                    Modifier.width(if (active) 88.dp else 48.dp).height(48.dp)
                        .semantics { stateDescription = if (active) selected else "" }
                        .clip(RoundedCornerShape(HomeControlRadius))
                        .appHapticClickable(role = Role.Button) { expanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        Modifier.fillMaxWidth().height(40.dp)
                            .then(if (active) Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill) else Modifier)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (active) {
                            Text(selected, color = ActionLabel, fontFamily = ManropeFamily, fontSize = 11.sp,
                                modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Outlined.MoreHoriz, if (kind == LibraryCollectionKind.Tasks) "More task views" else "More ${kind.routeName.lowercase()} views", tint = if (active) ActionLabel else Ink,
                            modifier = Modifier.size(16.dp))
                    }
                }
                ThreadDropdownMenu(expanded, { expanded = false }, containerColor = Paper, radius = 16.dp) {
                    extraTabs.forEach { tab ->
                        TaskViewMenuOption(tab, selected = tab == selected) {
                            if (filters.selection != tab) {
                                filters.selection = tab
                                onChanged()
                            }
                            expanded = false
                        }
                    }
                }
            }
        }
    }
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
        Text(title, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily,
            fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 23.sp)
        Caption(count.toString())
        Icon(if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
            null, tint = Muted, modifier = Modifier.size(20.dp))
    }
}

internal val CollectionGroupDateFormat = DateTimeFormatter.ofPattern("MMM d, uuuu")

@Composable
internal fun CollectionEntryRow(
    id: String,
    selection: CollectionSelection,
    context: String,
    title: String,
    emoji: String?,
    openLabel: String,
    open: () -> Unit,
    details: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalHomeGlass.current
    Column(Modifier.fillMaxWidth().threadItemGlass()) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .collectionItemClick(id, selection, openLabel, open)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Caption(context.uppercase())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ItemIconTitle(emoji, Modifier.weight(1f)) {
                    Text(title, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
                        fontSize = 24.sp, lineHeight = 27.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (selection.active) TaskCheckboxMark(id in selection.ids)
                else Icon(Icons.Outlined.ArrowOutward, null, tint = Ink, modifier = Modifier.size(16.dp))
            }
            details()
        }
        if (!glass) TasksDivider(color = compactListDividerColor().copy(alpha = .08f))
    }
}
