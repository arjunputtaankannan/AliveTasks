package com.example.alivetasks.ui.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.TaskViewMenuOption
import com.example.alivetasks.ui.navigation.LibraryBack

@Composable
internal fun ProjectTypeEditor(type: ProjectType?, onBack: () -> Unit, save: (ProjectType) -> Unit) {
    var name by rememberSaveable { mutableStateOf(type?.name.orEmpty()) }
    var colorHex by rememberSaveable { mutableStateOf(type?.colorHex) }
    var milestones by rememberSaveable { mutableStateOf(ArrayList(type?.milestones.orEmpty())) }
    var editingMilestone by rememberSaveable { mutableStateOf<Int?>(null) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val fieldShape = RoundedCornerShape(HomeControlRadius)

    fun leave() {
        if (name != type?.name.orEmpty() || milestones != type?.milestones.orEmpty() || colorHex != type?.colorHex) {
            focus.clearFocus()
            confirmDiscard = true
        } else onBack()
    }

    fun move(from: Int, to: Int) {
        milestones = ArrayList(milestones).apply { add(to, removeAt(from)) }
    }

    BackHandler(onBack = ::leave)
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 26.dp, vertical = 12.dp)) {
        LibraryBack("← PROJECT TEMPLATES", ::leave)
        DayThreadHeading(if (type == null) "New project template" else "Edit project template")
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (preview) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecordIconTile(null, ModernIcons.ProjectTemplate, colorHex, size = 24.dp)
                    Text(name.trim().ifBlank { "Untitled template" }, color = Ink,
                        fontFamily = PrimaryFontFamily, fontSize = 18.sp)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        name, { name = it }, Modifier.weight(1f),
                        label = { Text("Template name") }, singleLine = true, shape = fieldShape,
                        isError = attempted && name.isBlank(),
                        supportingText = if (attempted && name.isBlank()) ({ Text("Enter a template name.") }) else null
                    )
                    CaptureColorPicker("Project template color", colorHex, enabled = true) { colorHex = it }
                }
                BodyCaption("Milestones are copied into a new project when you choose this template.")
            }
            DetailCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Caption("MILESTONES", Modifier.weight(1f))
                    Caption(milestones.size.toString())
                }
                if (milestones.isEmpty()) {
                    BodyCaption(if (preview) "No milestones yet." else "Add a checkpoint such as “Design approved” or “Event held”.")
                }
                Column(Modifier.fillMaxWidth()) {
                    milestones.forEachIndexed { index, milestone ->
                        TemplateMilestoneRow(milestone, index > 0, index < milestones.lastIndex, preview,
                            edit = { editingMilestone = index }) {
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
                if (!preview) {
                    HapticTextButton(onClick = {
                        focus.clearFocus()
                        editingMilestone = milestones.size
                    }) {
                        Icon(ModernIcons.Milestone, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add milestone", fontFamily = PrimaryFontFamily)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FActionButton(if (preview) "Edit details" else "Preview", Modifier.weight(1f), primary = false,
                icon = if (preview) ModernIcons.PenNib else ModernIcons.Preview) {
                focus.clearFocus()
                preview = !preview
            }
            FActionButton("Save template", Modifier.weight(1f), icon = ModernIcons.Save) {
                attempted = true
                if (name.isBlank()) {
                    preview = false
                } else {
                    focus.clearFocus()
                    save(ProjectType(name.trim(), milestones.toList(), colorHex))
                }
            }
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
                    label = { Text("Milestone name") }, shape = fieldShape)
            },
            dismissButton = { HapticTextButton(onClick = { editingMilestone = null }) { Text("Cancel") } },
            confirmButton = {
                DialogConfirmButton(if (original == null) "Add" else "Done", enabled = title.isNotBlank()) {
                    milestones = ArrayList(milestones).apply {
                        if (original == null) add(title.trim()) else this[index] = title.trim()
                    }
                    editingMilestone = null
                }
            }
        )
    }
    if (confirmDiscard) CaptureDiscardDialog("project template", keepEditing = { confirmDiscard = false }, discard = onBack)
}

@Composable
private fun TemplateMilestoneRow(
    title: String, hasPrevious: Boolean, hasNext: Boolean, preview: Boolean,
    edit: () -> Unit, options: @Composable () -> Unit
) {
    val line = Muted.copy(alpha = .4f)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.width(20.dp).fillMaxHeight().drawBehind {
                val x = size.width / 2
                val center = size.height / 2
                val markerRadius = 7.dp.toPx()
                if (hasPrevious) drawLine(line, Offset(x, 0f), Offset(x, center - markerRadius), 1.5.dp.toPx())
                if (hasNext) drawLine(line, Offset(x, center + markerRadius), Offset(x, size.height), 1.5.dp.toPx())
            },
            contentAlignment = Alignment.Center
        ) {
            Icon(ModernIcons.OpenStatus, null, tint = Accent, modifier = Modifier.size(16.dp))
        }
        Text(title, Modifier.weight(1f)
            .then(if (preview) Modifier else Modifier.appHapticClickable(onClickLabel = "Edit milestone", onClick = edit))
            .padding(vertical = 8.dp),
            color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
        if (!preview) options()
    }
}
