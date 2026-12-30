package com.example.alivetasks.ui.projects

import com.example.alivetasks.ui.navigation.StandardPageTitle
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.TaskViewMenuOption

@Composable
internal fun ProjectTypeEditor(type: ProjectType?, usedNames: List<String>, onBack: () -> Unit, save: (ProjectType) -> Unit) {
    var emoji by rememberSaveable { mutableStateOf(type?.emoji) }
    var name by rememberSaveable { mutableStateOf(type?.name.orEmpty()) }
    var colorHex by rememberSaveable { mutableStateOf(type?.colorHex) }
    var milestones by rememberSaveable { mutableStateOf(ArrayList(type?.milestones.orEmpty())) }
    var editingMilestone by rememberSaveable { mutableStateOf<Int?>(null) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    val drag = remember(milestones) { MilestoneDrag(milestones.size) }
    val haptic = rememberAppHapticFeedback()
    LaunchedEffect(drag, drag.source) {
        while (drag.source >= 0) {
            val edge = drag.viewportHeight * .15f
            val delta = when {
                drag.pointer < drag.viewportTop + edge -> -edge * .12f
                drag.pointer > drag.viewportTop + drag.viewportHeight - edge -> edge * .12f
                else -> 0f
            }
            if (delta != 0f) scroll.scrollBy(delta)
            delay(16)
        }
    }
    val fieldShape = RoundedCornerShape(HomeControlRadius)

    fun leave() {
        if (emoji != type?.emoji || name != type?.name.orEmpty() || milestones != type?.milestones.orEmpty() || colorHex != type?.colorHex) {
            focus.clearFocus()
            confirmDiscard = true
        } else onBack()
    }

    fun move(from: Int, to: Int) {
        if (to !in milestones.indices || from == to) return
        milestones = ArrayList(milestones).apply { add(to, removeAt(from)) }
    }

    val currentMove by rememberUpdatedState(::move)
    val nameError = when {
        name.isBlank() -> "Enter a template name."
        usedNames.any { it.equals(name.trim(), ignoreCase = true) } -> "That template name is already in use."
        else -> null
    }
    BackHandler(onBack = ::leave)
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding, bottom = 12.dp)) {
        StandardPageTitle("← PROJECT TEMPLATES", ::leave, if (type == null) "New project template" else "Edit project template")
        Column(
            Modifier.weight(1f).fillMaxWidth().onGloballyPositioned {
                drag.viewportTop = it.positionInRoot().y
                drag.viewportHeight = it.size.height.toFloat()
            }.verticalScroll(scroll).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = it }, Modifier.weight(1f),
                    label = { Text("Template name") }, singleLine = true, shape = fieldShape,
                    isError = attempted && nameError != null,
                    supportingText = if (attempted && nameError != null) ({ Text(nameError) }) else null
                )
                EmojiIconButton(emoji, "Project template icon", enabled = true) { emoji = it }
                CaptureColorPicker("Project template color", colorHex, enabled = true) { colorHex = it }
            }
            BodyCaption("Milestones are copied into a new project when you choose this template.")
            DetailCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Caption("MILESTONES", Modifier.weight(1f))
                    Caption(milestones.size.toString())
                }
                if (milestones.isEmpty()) {
                    BodyCaption("Add a checkpoint such as “Design approved” or “Event held”.")
                }
                Column(Modifier.fillMaxWidth()) {
                    milestones.forEachIndexed { index, milestone ->
                        val moving = drag.source == index
                        val gesture = if (milestones.size < 2) Modifier else Modifier.pointerInput(drag, index) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    drag.source = index
                                    drag.grab = it.y
                                    drag.pointer = drag.tops[index] + it.y
                                    haptic()
                                },
                                onDrag = { change, delta ->
                                    change.consume()
                                    drag.pointer += delta.y
                                },
                                onDragCancel = drag::finish,
                                onDragEnd = {
                                    val target = drag.target
                                    drag.finish()
                                    if (target != index) currentMove(index, target)
                                }
                            )
                        }
                        Box(Modifier.fillMaxWidth().zIndex(if (moving) 1f else 0f).onGloballyPositioned {
                            drag.tops[index] = it.positionInRoot().y
                            drag.heights[index] = it.size.height.toFloat()
                        }.then(gesture)) {
                            TemplateMilestoneRow(milestone, index > 0, index < milestones.lastIndex,
                                modifier = Modifier.graphicsLayer { translationY = drag.translation(index) }
                                    .then(if (moving) Modifier.background(Tile, fieldShape) else Modifier),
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
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FActionButton("Add milestone", Modifier.weight(1f), primary = false, icon = ModernIcons.MilestonePin) {
                focus.clearFocus()
                editingMilestone = milestones.size
            }
            FActionButton("Save template", Modifier.weight(1f), icon = ModernIcons.Save) {
                attempted = true
                if (nameError == null) {
                    focus.clearFocus()
                    save(ProjectType(name.trim(), milestones.toList(), colorHex, emoji))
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
            dismissButton = { HapticTextButton(onClick = { editingMilestone = null }) { Text("Cancel", color = Ink) } },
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
    title: String, hasPrevious: Boolean, hasNext: Boolean, modifier: Modifier,
    edit: () -> Unit, options: @Composable () -> Unit
) {
    val line = Muted.copy(alpha = .4f)
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.width(28.dp).fillMaxHeight().drawBehind {
                val x = size.width / 2
                val center = size.height / 2
                val markerRadius = 10.dp.toPx()
                if (hasPrevious) drawLine(line, Offset(x, 0f), Offset(x, center - markerRadius), 2.dp.toPx())
                if (hasNext) drawLine(line, Offset(x, center + markerRadius), Offset(x, size.height), 2.dp.toPx())
            },
            contentAlignment = Alignment.Center
        ) {
            Icon(ModernIcons.OpenStatus, null, tint = Accent, modifier = Modifier.size(24.dp))
        }
        Text(title, Modifier.weight(1f).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(onClickLabel = "Edit milestone", onClick = edit)
            .padding(vertical = 8.dp),
            color = Ink, fontFamily = PrimaryFontFamily, fontSize = 16.sp)
        options()
    }
}


private class MilestoneDrag(size: Int) {
    val tops = mutableStateListOf<Float>().apply { repeat(size) { add(0f) } }
    val heights = mutableStateListOf<Float>().apply { repeat(size) { add(0f) } }
    var viewportTop by mutableFloatStateOf(0f)
    var viewportHeight by mutableFloatStateOf(0f)
    var source by mutableIntStateOf(-1)
    var pointer by mutableFloatStateOf(0f)
    var grab = 0f

    val target: Int
        get() {
            if (source < 0) return -1
            val center = pointer - grab + heights[source] / 2
            val after = (source + 1 until tops.size).lastOrNull { center >= tops[it] + heights[it] / 2 }
            val before = (0 until source).firstOrNull { center <= tops[it] + heights[it] / 2 }
            return after ?: before ?: source
        }

    fun translation(index: Int): Float {
        if (source < 0) return 0f
        val destination = target
        return when {
            index == source -> pointer - grab - tops[index]
            index in (source + 1)..destination -> -heights[source]
            index in destination until source -> heights[source]
            else -> 0f
        }
    }

    fun finish() {
        source = -1
    }
}
