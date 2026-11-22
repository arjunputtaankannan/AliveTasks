package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TasksViewMenu(
    currentMode: TasksLayoutMode,
    onSelectMode: (TasksLayoutMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(NotesTokens.Space12)

    Surface(
        modifier = modifier.size(NotesTokens.Space40).clip(shape).clickable { expanded = true },
        shape = shape,
        color = NotesTokens.Surface
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Tune, "Choose task view", tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space18))
        }
    }

    if (expanded) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        ModalBottomSheet(
            onDismissRequest = { expanded = false },
            sheetState = sheetState,
            containerColor = NotesTokens.Surface,
            contentColor = NotesTokens.TextPrimary,
            shape = RoundedCornerShape(topStart = NotesTokens.SheetRadius, topEnd = NotesTokens.SheetRadius),
            dragHandle = { TaskViewsSheetHandle() }
        ) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding()
                    .padding(horizontal = NotesTokens.SheetHorizontal)
                    .padding(bottom = NotesTokens.Space16),
                verticalArrangement = Arrangement.spacedBy(NotesTokens.Space7)
            ) {
                Text("Task views", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type17, fontWeight = FontWeight.Bold)
                Text("Choose how to organize your tasks", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type11, modifier = Modifier.padding(bottom = NotesTokens.Space4))
                TaskViewOption("List", "Browse tasks by due date and status", ModernIcons.RoundedTasks, currentMode == TasksLayoutMode.LIST) {
                    onSelectMode(TasksLayoutMode.LIST)
                    scope.launch { sheetState.hide() }.invokeOnCompletion { expanded = false }
                }
                TaskViewOption("Matrix", "Group tasks by urgency and priority", ModernIcons.Asterisk, currentMode == TasksLayoutMode.EISENHOWER) {
                    onSelectMode(TasksLayoutMode.EISENHOWER)
                    scope.launch { sheetState.hide() }.invokeOnCompletion { expanded = false }
                }
                TaskViewOption("Calendar", "Plan tasks by day, week, or month", ModernIcons.RoundedCalendar, currentMode == TasksLayoutMode.CALENDAR) {
                    onSelectMode(TasksLayoutMode.CALENDAR)
                    scope.launch { sheetState.hide() }.invokeOnCompletion { expanded = false }
                }
            }
        }
    }
}

@Composable
private fun TaskViewOption(title: String, subtitle: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space12))
            .background(if (selected) NotesTokens.SurfaceRaised else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = NotesTokens.Space10, vertical = NotesTokens.Space9),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space10)
    ) {
        Surface(Modifier.size(NotesTokens.Space36), color = if (selected) NotesTokens.TextPrimary.copy(alpha = .1f) else NotesTokens.SurfaceRaised, shape = RoundedCornerShape(NotesTokens.Space10)) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = if (selected) NotesTokens.TextPrimary else NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space18)) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space1)) {
            Text(title, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type13, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10)
        }
        if (selected) Icon(Icons.Filled.Check, "Selected", tint = NotesTokens.TextPrimary, modifier = Modifier.size(NotesTokens.Space18))
    }
}

@Composable
private fun TaskViewsSheetHandle() {
    Box(Modifier.padding(top = NotesTokens.Space8, bottom = NotesTokens.Space8).size(width = NotesTokens.Space36, height = NotesTokens.Space4).clip(CircleShape).background(NotesTokens.TextFaint))
}
