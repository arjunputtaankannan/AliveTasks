package com.example.alivetasks.ui.screens.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.ui.screens.notes.NotesTokens

internal enum class ProjectMenuAction { COMPLETE, EDIT, PIN, DUPLICATE, EXPORT, ARCHIVE, DELETE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebugScreenIndexSheet(onDismiss: () -> Unit) {
    val noteScreens = listOf(
        "01 · Grid", "02 · List", "03 · Search results", "04 · Search start", "05 · Multi-select",
        "06 · Note editor", "07 · Note detail", "08 · Link task tray", "09 · Project picker",
        "10 · Note actions", "11 · Lock note", "12 · Locked note", "13 · Grid at scale",
        "14 · Filters and sort", "15 · Filter chip counts", "16 · Colour tray", "17 · Note details",
        "18 · Sort", "19 · Projects filter", "20 · Locked colourways"
    )
    val projectScreens = listOf(
        "P01 · Projects home (list)", "P02 · Projects home (grid)", "P03 · Project detail",
        "P04 · Create / edit project", "P05 · Sort and filter", "P06 · Project actions",
        "P07 · Goal model and health", "P08 · Milestones tray", "P09 · Status and priority",
        "P10 · Project colour tray", "P11 · Add attachment tray"
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NotesTokens.Surface,
        contentColor = NotesTokens.TextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = { SheetHandle() }
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
            Text("Screen index", color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("Design target · 412 × 900 dp", color = NotesTokens.TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
            LazyColumn(Modifier.heightIn(max = 620.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                item { Text("NOTES", style = sectionStyle(), modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)) }
                items(noteScreens) { screen -> IndexRow(screen) }
                item { Text("PROJECTS", style = sectionStyle(), modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) }
                items(projectScreens) { screen -> IndexRow(screen) }
            }
        }
    }
}

@Composable
private fun IndexRow(label: String) {
    Row(Modifier.fillMaxWidth().heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = NotesTokens.TextSecondary, fontSize = 11.5.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProjectsFilterSheet(
    scopeLabel: String,
    projectCount: Int,
    order: ProjectOrder,
    layout: ProjectLayout,
    onLayout: (ProjectLayout) -> Unit,
    newestFirst: Boolean,
    grouping: ProjectGrouping,
    includeArchived: Boolean,
    onlyBehind: Boolean,
    onlyOverdue: Boolean,
    dueThisMonth: Boolean,
    includeCompleted: Boolean,
    priorities: Set<String>,
    resultCount: Int,
    totalCount: Int,
    onDismiss: () -> Unit,
    onOrder: (ProjectOrder) -> Unit,
    onDirection: (Boolean) -> Unit,
    onGrouping: (ProjectGrouping) -> Unit,
    onArchived: (Boolean) -> Unit,
    onBehind: (Boolean) -> Unit,
    onOverdue: (Boolean) -> Unit,
    onMonth: (Boolean) -> Unit,
    onCompleted: (Boolean) -> Unit,
    onPriorities: (Set<String>) -> Unit,
    onReset: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NotesTokens.Surface,
        contentColor = NotesTokens.TextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = { SheetHandle() }
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Sort & filter", color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("$projectCount projects in $scopeLabel · ${if (resultCount == totalCount) "no filters" else "filters applied"}", color = NotesTokens.TextTertiary, fontSize = 11.sp)
                }
                SheetClose(onDismiss)
            }

            Text("VIEW", style = sectionStyle())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LayoutOption("List", layout == ProjectLayout.LIST, Modifier.weight(1f)) { onLayout(ProjectLayout.LIST) }
                LayoutOption("Grid", layout == ProjectLayout.GRID, Modifier.weight(1f)) { onLayout(ProjectLayout.GRID) }
            }
            Text("SORT BY", style = sectionStyle())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OrderOption(ProjectOrder.DEADLINE, "Nearest deadline", order == ProjectOrder.DEADLINE, Modifier.weight(1f), onOrder)
                OrderOption(ProjectOrder.RECENT, "Recently touched", order == ProjectOrder.RECENT, Modifier.weight(1f), onOrder)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OrderOption(ProjectOrder.TITLE, "Name", order == ProjectOrder.TITLE, Modifier.weight(1f), onOrder)
                OrderOption(ProjectOrder.PRIORITY, "Priority", order == ProjectOrder.PRIORITY, Modifier.weight(1f), onOrder)
                OrderOption(ProjectOrder.PROGRESS, "Progress", order == ProjectOrder.PROGRESS, Modifier.weight(1f), onOrder)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FilterPill("Ascending", !newestFirst, { onDirection(false) })
                FilterPill("Descending", newestFirst, { onDirection(true) })
            }

            Text("GROUP BY", style = sectionStyle())
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(ProjectGrouping.HEALTH, ProjectGrouping.STATUS, ProjectGrouping.PRIORITY).forEach { item ->
                    FilterPill(item.label(), grouping == item, { onGrouping(item) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(ProjectGrouping.DUE_DATE, ProjectGrouping.NONE).forEach { item ->
                    FilterPill(item.label(), grouping == item, { onGrouping(item) })
                }
            }
            Text("Sections use the selected group only; cards do not repeat it.", color = NotesTokens.TextFaint, fontSize = 10.sp)

            Text("SHOW", style = sectionStyle())
            CheckRow("Behind schedule / at risk", onlyBehind, onBehind)
            CheckRow("With overdue tasks", onlyOverdue, onOverdue)
            CheckRow("Due this month", dueThisMonth, onMonth)
            CheckRow("Completed", includeCompleted, onCompleted)
            CheckRow("Archived projects", includeArchived, onArchived)

            Text("PRIORITY", style = sectionStyle())
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("HIGH", "MEDIUM", "LOW").forEach { value ->
                    val next = priorities.toMutableSet().apply { if (contains(value)) remove(value) else add(value) }
                    FilterPill(value.lowercase().replaceFirstChar { it.uppercase() }, value in priorities, { onPriorities(next) })
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onReset) { Text("Reset", color = NotesTokens.TextSecondary) }
                Spacer(Modifier.weight(1f))
                Button(onClick = onDismiss, shape = RoundedCornerShape(12.dp), colors = primaryButtonColors()) {
                    Text("Show $resultCount ${if (resultCount == 1) "project" else "projects"}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProjectActionSheet(
    project: Project,
    taskCount: Int,
    onDismiss: () -> Unit,
    onAction: (ProjectMenuAction) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NotesTokens.Surface,
        contentColor = NotesTokens.TextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = { SheetHandle() }
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(project.name, color = NotesTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$taskCount ${if (taskCount == 1) "task" else "tasks"} · manage this project", color = NotesTokens.TextTertiary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
            Text("ORGANISE", style = sectionStyle(), modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
            ProjectActionRow("Mark complete", "Sets status to Done · keeps tasks and notes", NotesTokens.AccentGreen, onClick = { onAction(ProjectMenuAction.COMPLETE) })
            ProjectActionRow("Edit project", "Name, status, colour, timeline", NotesTokens.TextSecondary, onClick = { onAction(ProjectMenuAction.EDIT) })
            ProjectActionRow(if (project.isPinned) "Remove from top" else "Pin to top", if (project.isPinned) "Pinned" else "Keeps this goal easy to find", NotesTokens.HeartActive, onClick = { onAction(ProjectMenuAction.PIN) })
            ProjectActionRow("Duplicate", "Creates a separate goal; tasks stay linked once", NotesTokens.TextSecondary, onClick = { onAction(ProjectMenuAction.DUPLICATE) })
            Text("SHARE", style = sectionStyle(), modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
            ProjectActionRow("Export as Markdown", "Copy or share a readable project summary", NotesTokens.AccentBlue, onClick = { onAction(ProjectMenuAction.EXPORT) })
            Text("DANGER", style = sectionStyle(), modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
            ProjectActionRow("Archive", "Hides from lists · tasks and notes stay linked", NotesTokens.TextSecondary, onClick = { onAction(ProjectMenuAction.ARCHIVE) })
            ProjectActionRow("Delete project", "Removes the goal · tasks and notes are kept · undo available", NotesTokens.Destructive, danger = true, onClick = { onAction(ProjectMenuAction.DELETE) })
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(46.dp).clip(RoundedCornerShape(13.dp)).clickable(onClick = onDismiss),
                color = NotesTokens.SurfaceRaised,
                shape = RoundedCornerShape(13.dp)
            ) {
                Box(contentAlignment = Alignment.Center) { Text("Cancel", color = NotesTokens.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun ProjectActionRow(
    title: String,
    subtitle: String,
    accent: Color,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Surface(shape = RoundedCornerShape(10.dp), color = if (danger) accent.copy(alpha = .14f) else NotesTokens.SurfaceRaised, modifier = Modifier.size(34.dp)) {
            Box(contentAlignment = Alignment.Center) {
                val icon = when {
                    title.contains("complete", true) -> Icons.Filled.Check
                    title.contains("edit", true) -> Icons.Filled.Edit
                    title.contains("pin", true) || title.contains("top", true) -> Icons.Filled.Favorite
                    title.contains("duplicate", true) -> Icons.Filled.ContentCopy
                    title.contains("export", true) || title.contains("share", true) -> Icons.Filled.Share
                    title.contains("archive", true) -> Icons.Filled.Archive
                    title.contains("delete", true) -> Icons.Filled.DeleteOutline
                    else -> Icons.Filled.Info
                }
                Icon(icon, null, tint = accent, modifier = Modifier.size(17.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, color = if (danger) accent else NotesTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = NotesTokens.TextTertiary, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun OrderOption(order: ProjectOrder, label: String, selected: Boolean, modifier: Modifier, onSelect: (ProjectOrder) -> Unit) {
    Surface(
        modifier = modifier.height(38.dp).clip(RoundedCornerShape(12.dp)).clickable { onSelect(order) },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) NotesTokens.TextPrimary else NotesTokens.SurfaceRaised
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) NotesTokens.Background else NotesTokens.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun LayoutOption(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(38.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) NotesTokens.TextPrimary else NotesTokens.SurfaceRaised
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) NotesTokens.Background else NotesTokens.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.height(32.dp).clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) NotesTokens.TextPrimary else NotesTokens.SurfaceRaised
    ) {
        Box(Modifier.padding(horizontal = 11.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) NotesTokens.Background else NotesTokens.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(10.dp)).clickable { onChecked(!checked) }.padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChecked,
            modifier = Modifier.size(38.dp),
            colors = CheckboxDefaults.colors(
                checkedColor = NotesTokens.TextPrimary,
                uncheckedColor = NotesTokens.TextTertiary,
                checkmarkColor = NotesTokens.Background
            )
        )
        Text(label, color = NotesTokens.TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SheetHandle() {
    Box(Modifier.padding(top = 10.dp, bottom = 10.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(NotesTokens.TextTertiary.copy(alpha = .48f)))
}

@Composable
private fun SheetClose(onClick: () -> Unit) {
    Surface(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick), color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(10.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Close, "Close", tint = NotesTokens.TextSecondary, modifier = Modifier.size(17.dp)) }
    }
}

@Composable
private fun sectionStyle() = androidx.compose.ui.text.TextStyle(
    color = NotesTokens.TextTertiary,
    fontSize = 9.5.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 1.sp
)

private fun ProjectGrouping.label(): String = when (this) {
    ProjectGrouping.HEALTH -> "Health"
    ProjectGrouping.STATUS -> "Status"
    ProjectGrouping.PRIORITY -> "Priority"
    ProjectGrouping.DUE_DATE -> "Due date"
    ProjectGrouping.NONE -> "None (flat)"
}

@Composable
private fun primaryButtonColors() = ButtonDefaults.buttonColors(
    containerColor = NotesTokens.TextPrimary,
    contentColor = NotesTokens.Background
)
