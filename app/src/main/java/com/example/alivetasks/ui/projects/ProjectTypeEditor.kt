package com.example.alivetasks.ui.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.TaskViewMenuOption
import com.example.alivetasks.ui.navigation.LibraryBack

@Composable
internal fun ProjectMilestoneLabel(name: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(ModernIcons.Milestone, null, tint = Muted, modifier = Modifier.size(16.dp))
        Text(name, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
    }
}

@Composable
internal fun ProjectTypeEditor(type: ProjectType?, onBack: () -> Unit, save: (ProjectType) -> Unit) {
    var name by rememberSaveable { mutableStateOf(type?.name.orEmpty()) }
    var colorHex by rememberSaveable { mutableStateOf(type?.colorHex) }
    var milestones by rememberSaveable { mutableStateOf(ArrayList(type?.milestones.orEmpty())) }
    var editingMilestone by rememberSaveable { mutableStateOf<Int?>(null) }
    var nameRequired by rememberSaveable { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    fun leave() {
        if (name != type?.name.orEmpty() || milestones != type?.milestones.orEmpty() || colorHex != type?.colorHex) {
            confirmDiscard = true
        }
        else onBack()
    }
    fun move(from: Int, to: Int) {
        milestones = ArrayList(milestones).apply { add(to, removeAt(from)) }
    }
    BackHandler { leave() }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 26.dp, vertical = 12.dp)) {
        LibraryBack("← PROJECT TYPES", ::leave)
        DayThreadHeading(if (type == null) "New project type" else "Edit project type")
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it; nameRequired = false }, Modifier.weight(1f),
                        label = { Text("Type name") }, singleLine = true, shape = RoundedCornerShape(HomeControlRadius),
                        isError = nameRequired, supportingText = if (nameRequired) ({ Text("Enter a type name.") }) else null)
                    CaptureColorPicker("Project type color", colorHex, enabled = true) { colorHex = it }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Caption("MILESTONES", Modifier.weight(1f))
                    HapticTextButton(onClick = { editingMilestone = milestones.size }) {
                        Icon(ModernIcons.RoundedPlus, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add milestone")
                    }
                }
                if (milestones.isEmpty()) BodyCaption("Add a checkpoint such as “Design approved” or “Event held”.")
            }
            itemsIndexed(milestones) { index, milestone ->
                DetailCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            LinkedDetailRow(milestone, ModernIcons.Milestone) { editingMilestone = index }
                        }
                        DetailOptionsMenu("Milestone options", compact = true) { dismiss ->
                            TaskViewMenuOption("Edit", icon = ModernIcons.PenNib) { dismiss(); editingMilestone = index }
                            if (index > 0) TaskViewMenuOption("Move up", icon = ModernIcons.ArrowUp) {
                                dismiss()
                                move(index, index - 1)
                            }
                            if (index < milestones.lastIndex) TaskViewMenuOption("Move down", icon = ModernIcons.ArrowDown) {
                                dismiss()
                                move(index, index + 1)
                            }
                            TaskViewMenuOption("Remove", icon = ModernIcons.Trash) {
                                dismiss()
                                milestones = ArrayList(milestones).apply { removeAt(index) }
                            }
                        }
                    }
                }
            }
        }
        FActionButton("Save project type", Modifier.fillMaxWidth(), icon = ModernIcons.Save) {
            if (name.isBlank()) nameRequired = true
            else save(ProjectType(name.trim(), milestones.toList(), colorHex))
        }
    }
    editingMilestone?.let { index ->
        val original = milestones.getOrNull(index)
        var title by rememberSaveable(index) { mutableStateOf(original.orEmpty()) }
        ThreadAlertDialog(
            onDismissRequest = { editingMilestone = null },
            title = { Text(if (original == null) "Add milestone" else "Edit milestone") },
            text = {
                OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Milestone name") }, shape = RoundedCornerShape(HomeControlRadius))
            },
            dismissButton = { HapticTextButton(onClick = { editingMilestone = null }) { Text("Cancel") } },
            confirmButton = {
                HapticTextButton(enabled = title.isNotBlank(), onClick = {
                    milestones = ArrayList(milestones).apply {
                        if (original == null) add(title.trim()) else this[index] = title.trim()
                    }
                    editingMilestone = null
                }) { Text(if (original == null) "Add" else "Done") }
            }
        )
    }
    if (confirmDiscard) ThreadAlertDialog(
        onDismissRequest = { confirmDiscard = false },
        title = { Text("Discard changes?") },
        text = { Text("Your project type edits haven’t been saved.") },
        dismissButton = { HapticTextButton(onClick = { confirmDiscard = false }) { Text("Keep editing") } },
        confirmButton = { HapticTextButton(onClick = onBack) { Text("Discard") } }
    )
}
