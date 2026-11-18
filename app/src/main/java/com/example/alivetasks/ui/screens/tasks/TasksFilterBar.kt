package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import kotlinx.coroutines.launch

@Composable
fun TasksSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(NotesTokens.Space46),
        color = NotesTokens.Surface,
        shape = RoundedCornerShape(NotesTokens.Space16)
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = NotesTokens.Space14),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space9)
        ) {
            Icon(Icons.Filled.Search, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space17))
            Box(Modifier.weight(1f)) {
                if (query.isBlank()) Text("Search tasks", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type13)
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(NotesTokens.TextPrimary),
                    textStyle = androidx.compose.ui.text.TextStyle(color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type13),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotBlank()) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Clear search",
                    tint = NotesTokens.TextTertiary,
                    modifier = Modifier.size(NotesTokens.Space18).clickable { onQueryChange("") }
                )
            }
        }
    }
}

@Composable
fun TasksFilterBar(
    quickFilter: TaskQuickFilter,
    onSelectQuickFilter: (TaskQuickFilter) -> Unit,
    activeTasksCount: Int,
    todayTasksCount: Int,
    upcomingTasksCount: Int,
    inboxTasksCount: Int,
    doneTasksCount: Int,
    modifier: Modifier = Modifier
) {
    val filters = listOf(
        Triple(TaskQuickFilter.ALL, "Active", activeTasksCount),
        Triple(TaskQuickFilter.TODAY, "Today", todayTasksCount),
        Triple(TaskQuickFilter.UPCOMING, "Next", upcomingTasksCount),
        Triple(TaskQuickFilter.NO_DATE, "Inbox", inboxTasksCount),
        Triple(TaskQuickFilter.COMPLETED, "Done", doneTasksCount)
    )
    Surface(
        modifier = modifier.fillMaxWidth().height(NotesTokens.Space46),
        color = NotesTokens.Surface,
        shape = RoundedCornerShape(NotesTokens.Space20)
    ) {
        Row(Modifier.fillMaxSize().padding(NotesTokens.Space3), verticalAlignment = Alignment.CenterVertically) {
            filters.forEach { (filter, label, count) ->
                val selected = quickFilter == filter
                Column(
                    Modifier.weight(1f).fillMaxSize()
                        .clip(RoundedCornerShape(NotesTokens.Space17))
                        .background(if (selected) NotesTokens.TextPrimary else Color.Transparent)
                        .clickable { onSelectQuickFilter(filter) }
                        .padding(vertical = NotesTokens.Space4),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        label,
                        color = if (selected) NotesTokens.Background else NotesTokens.TextSecondary,
                        fontSize = NotesTokens.Type10,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Text(
                        count.toString(),
                        color = if (selected) NotesTokens.Background.copy(alpha = .65f) else NotesTokens.TextTertiary,
                        fontSize = NotesTokens.Type9,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TasksProjectFilterButton(
    projects: List<Project>,
    selectedProjectId: String?,
    onSelectProject: (String?) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    val selectedProject = remember(projects, selectedProjectId) { projects.firstOrNull { it.id == selectedProjectId } }
    val shape = RoundedCornerShape(NotesTokens.Space12)

    Box {
        Surface(
            modifier = Modifier.size(NotesTokens.Space40).clip(shape).clickable { showPicker = true },
            shape = shape,
            color = NotesTokens.Surface
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    ModernIcons.RoundedFolder,
                    contentDescription = if (selectedProject == null) "Filter by project" else "Project filter: ${selectedProject.name}",
                    tint = if (selectedProject == null) NotesTokens.TextSecondary else NotesTokens.AccentBlue,
                    modifier = Modifier.size(NotesTokens.Space18)
                )
                if (selectedProject != null) {
                    Surface(
                        Modifier.align(Alignment.TopEnd).padding(NotesTokens.Space4).size(NotesTokens.Space7),
                        color = NotesTokens.AccentBlue,
                        shape = CircleShape
                    ) {}
                }
            }
        }
    }

    if (showPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        var projectQuery by remember { mutableStateOf("") }
        val matchingProjects = remember(projects, projectQuery) {
            projects.filter { projectQuery.isBlank() || it.name.contains(projectQuery, ignoreCase = true) }
                .sortedBy { it.name.lowercase() }
        }
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = sheetState,
            containerColor = NotesTokens.Surface,
            contentColor = NotesTokens.TextPrimary,
            shape = RoundedCornerShape(topStart = NotesTokens.SheetRadius, topEnd = NotesTokens.SheetRadius),
            dragHandle = { TasksSheetHandle() }
        ) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding()
                    .padding(horizontal = NotesTokens.SheetHorizontal)
                    .padding(bottom = NotesTokens.Space18),
                verticalArrangement = Arrangement.spacedBy(NotesTokens.Space8)
            ) {
                Text("Filter by project", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type17, fontWeight = FontWeight.Bold)
                Text(
                    selectedProject?.name?.let { "Showing tasks in $it" } ?: "Show tasks from any project",
                    color = NotesTokens.TextTertiary,
                    fontSize = NotesTokens.Type11
                )
                Surface(Modifier.fillMaxWidth().height(NotesTokens.Space44), color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(NotesTokens.Space12)) {
                    Row(Modifier.padding(horizontal = NotesTokens.Space12), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
                        Icon(Icons.Filled.Search, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
                        Box(Modifier.weight(1f)) {
                            if (projectQuery.isBlank()) Text("Search ${projects.size} projects", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type12)
                            BasicTextField(
                                value = projectQuery,
                                onValueChange = { projectQuery = it },
                                singleLine = true,
                                cursorBrush = SolidColor(NotesTokens.TextPrimary),
                                textStyle = androidx.compose.ui.text.TextStyle(color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (projectQuery.isNotBlank()) {
                            Icon(Icons.Filled.Close, "Clear project search", tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16).clickable { projectQuery = "" })
                        }
                    }
                }
                LazyColumn(
                    Modifier.fillMaxWidth().heightIn(max = 430.dp).clip(RoundedCornerShape(NotesTokens.Space12)).background(NotesTokens.SurfaceRaised),
                    verticalArrangement = Arrangement.spacedBy(NotesTokens.Space2)
                ) {
                    item {
                        ProjectFilterOption(
                            name = "All projects",
                            detail = "No project filter",
                            selected = selectedProjectId == null,
                            onClick = {
                                onSelectProject(null)
                                scope.launch { sheetState.hide() }.invokeOnCompletion { showPicker = false }
                            }
                        )
                    }
                    items(matchingProjects, key = { it.id }) { project ->
                        ProjectFilterOption(
                            name = project.name,
                            detail = "${project.name} tasks",
                            selected = project.id == selectedProjectId,
                            onClick = {
                                onSelectProject(project.id)
                                scope.launch { sheetState.hide() }.invokeOnCompletion { showPicker = false }
                            }
                        )
                    }
                    if (matchingProjects.isEmpty()) {
                        item { Text("No matching projects", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type11, modifier = Modifier.padding(NotesTokens.Space14)) }
                    }
                }
                Spacer(Modifier.height(NotesTokens.Space4))
            }
        }
    }
}

@Composable
private fun ProjectFilterOption(name: String, detail: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space48).clickable(onClick = onClick).padding(horizontal = NotesTokens.Space10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space9)
    ) {
        Surface(
            modifier = Modifier.size(NotesTokens.Space22),
            shape = RoundedCornerShape(NotesTokens.Space7),
            color = if (selected) NotesTokens.TextPrimary else Color.Transparent,
            border = BorderStroke(1.dp, if (selected) NotesTokens.TextPrimary else NotesTokens.TextTertiary)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (selected) Icon(Icons.Filled.Check, null, tint = NotesTokens.Background, modifier = Modifier.size(NotesTokens.Space13))
            }
        }
        Icon(ModernIcons.RoundedFolder, null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space16))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space1)) {
            Text(name, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TasksSheetHandle() {
    Box(Modifier.padding(top = NotesTokens.Space8, bottom = NotesTokens.Space8).size(width = NotesTokens.Space36, height = NotesTokens.Space4).clip(CircleShape).background(NotesTokens.TextFaint))
}
