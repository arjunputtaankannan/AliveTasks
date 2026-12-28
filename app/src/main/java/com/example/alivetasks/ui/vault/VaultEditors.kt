package com.example.alivetasks.ui.vault

import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatColorReset
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.crypto.*

@Composable
private fun VaultPickerTile(
    label: String,
    fill: Color,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    // Keep the visible square inset from the full touch target on all four sides.
    val outline = Muted.copy(alpha = .3f)
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
            .semantics { contentDescription = label; selected = active }
            .appHapticClickable(enabled = enabled, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(40.dp).drawBehind {
                val radius = size.minDimension * .35f
                drawRoundRect(outline, cornerRadius = CornerRadius(radius))
                val inset = 1.dp.toPx()
                drawRoundRect(
                    fill,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height - 2 * inset),
                    cornerRadius = CornerRadius(radius - inset)
                )
            },
            contentAlignment = Alignment.Center
        ) { content() }
    }
}

// A sibling hit target keeps the native text selection gesture out of a reorder.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TapToEdit(
    enabled: Boolean, hasTrailingControl: Boolean = false, input: @Composable (Modifier) -> Unit
) {
    val requester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        input(Modifier.fillMaxWidth().focusRequester(requester).onFocusChanged { focused = it.isFocused })
        if (enabled && (!focused || !WindowInsets.isImeVisible)) {
            Box(Modifier.matchParentSize().padding(end = if (hasTrailingControl) 48.dp else 0.dp).pointerInput(keyboard) {
                detectTapGestures(onTap = {
                    requester.requestFocus()
                    keyboard?.show()
                })
            })
        }
    }
}

internal fun VaultSecret.fieldLabel(index: Int): String {
    val type = fields[index].type
    val number = fields.take(index + 1).count { it.type == type }
    return if (number == 1 && fields.drop(index + 1).none { it.type == type }) type.label
        else "${type.label} $number"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SecretGroupSheet(
    original: SecretGroup, groups: List<SecretGroup>, busy: Boolean, error: String?,
    linkedCount: Int, deleteGroup: () -> Unit, dismiss: () -> Unit, save: (SecretGroup) -> Unit
) {
    var group by remember(original.id) { mutableStateOf(original) }
    var pickingColor by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }
    var refocusTitle by remember { mutableStateOf(false) }
    val existing = groups.any { it.id == original.id }
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val saving by rememberUpdatedState(busy)
    val confirmSheetChange: (SheetValue) -> Boolean = remember {
        { it != SheetValue.Hidden || !saving }
    }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = confirmSheetChange)
    val name = group.name.trim()
    val problem = when {
        name.isEmpty() -> "Enter a group name."
        groups.any { it.id != group.id && it.name.equals(name, true) } -> "Choose a different group name."
        else -> null
    }
    FocusCreationTitle(state, titleFocus)
    LaunchedEffect(refocusTitle) {
        if (refocusTitle) {
            withFrameNanos { }
            titleFocus.requestFocus()
            keyboard?.show()
            refocusTitle = false
        }
    }
    CreationTray(state, dismiss = { if (!busy) dismiss() }) {
        Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TrayTitleLayout(if (existing) "Edit secret group" else VaultCreationAction.GROUP.label, icon = {
                val colorPreview: (@Composable () -> Unit)? = if (group.symbol.isNotBlank() || group.color in groupColors.indices) {
                    { GroupBadge(group, iconOnly = true) }
                } else null
                EmojiIconButton(group.symbol.ifBlank { null }, "Group icon", !busy, preview = colorPreview) {
                    group = group.copy(symbol = it.orEmpty())
                    refocusTitle = true
                }
            }) {
                TrayInput(group.name, { group = group.copy(name = it) }, "Group name", "Enter a group name",
                    !busy, Modifier.focusRequester(titleFocus), isTitle = true)
            }
            if (attempted && problem != null) Text(problem, color = RailRed)
            if (attempted && error != null) Text(error, color = RailRed)
        }
        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = FBorder)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box {
                val colorLabel = groupColorNames.getOrNull(group.color) ?: "No color"
                HapticIconButton(enabled = !busy, onClick = { pickingColor = true }) {
                    Box(Modifier.semantics { contentDescription = "Group color: $colorLabel" }) {
                        GroupColorSwatch(group.color)
                    }
                }
                if (pickingColor) AboveCaptureMenu(dismiss = { pickingColor = false }, modifier = Modifier.width(226.dp)) {
                    FlowRow(Modifier.padding(horizontal = 8.dp), maxItemsInEachRow = 4,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (listOf(NO_GROUP_COLOR) + groupColors.indices).forEach { color ->
                            val label = groupColorNames.getOrNull(color) ?: "No color"
                            val selected = color == group.color
                            HapticIconButton(enabled = !busy, modifier = Modifier.size(48.dp), onClick = {
                                group = group.copy(color = color)
                                pickingColor = false
                            }) {
                                Box(Modifier.semantics { contentDescription = label; this.selected = selected }) {
                                    GroupColorSwatch(color, selected)
                                }
                            }
                        }
                    }
                }
            }
            if (existing) VaultIconAction(ModernIcons.Trash, "Delete group", enabled = !busy, background = false) {
                keyboard?.hide()
                confirming = true
            }
            Spacer(Modifier.weight(1f))
            CaptureSaveIcon(!busy, "Save group") {
                attempted = true
                if (problem == null) { keyboard?.hide(); save(group.copy(name = name)) }
            }
        }
    }
    if (confirming) ConfirmSecretGroupDeletion(original, linkedCount, busy,
        dismiss = { confirming = false }, delete = deleteGroup)
}

@Composable
internal fun ConfirmSecretGroupDeletion(
    group: SecretGroup, linkedCount: Int, busy: Boolean, dismiss: () -> Unit, delete: () -> Unit
) {
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        containerColor = Paper,
        title = { Text("Delete “${group.name}”?", color = Ink) },
        text = {
            val message = when (linkedCount) {
                0 -> "This group is empty."
                1 -> "1 pair will move to Ungrouped."
                else -> "$linkedCount pairs will move to Ungrouped."
            }
            Text("$message No pairs will be deleted. You can’t undo deleting the group.", color = Ink)
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = delete) {
                Text("Delete group", color = RailRed)
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel", color = Ink) } }
    )
}

@Composable
private fun GroupColorSwatch(index: Int, selected: Boolean = false) {
    val color = groupColors.getOrNull(index)
    if (color == null) {
        Icon(Icons.Outlined.FormatColorReset, null, Modifier.size(22.dp),
            tint = if (selected) Ink else Muted)
    } else Box(
        Modifier.size(24.dp).background(color, CircleShape)
            .border(1.dp, if (selected) Ink else Muted, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Text("✓", color = if (color.luminance() > .39f) Color.Black else Color.White, fontSize = 14.sp)
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewSecretPairSheet(
    pair: VaultSecret, groups: List<SecretGroup>, show: Boolean, busy: Boolean, error: String?,
    change: (VaultSecret) -> Unit, newGroup: () -> Unit, dismiss: () -> Unit, save: (VaultSecret) -> Unit
) {
    val initial = remember(pair.id) { pair }
    var confirmDiscard by remember { mutableStateOf(false) }
    val preventDismissal by rememberUpdatedState(busy || pair != initial)
    val leave by rememberUpdatedState(newValue = {
        if (!busy) {
            if (pair != initial) confirmDiscard = true else dismiss()
        }
    })
    val confirmSheetChange: (SheetValue) -> Boolean = remember {
        { target ->
            if (target == SheetValue.Hidden && preventDismissal) {
                leave()
                false
            } else true
        }
    }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = confirmSheetChange)
    val titleFocus = remember { FocusRequester() }
    FocusCreationTitle(state, titleFocus)
    CreationTray(state, leave, growToStatusBar = true) {
        PairEditor(pair, groups, exists = false, show = show, busy = busy,
            change = change, newGroup = newGroup, titleFocus = titleFocus, saveError = error, save = save)
    }
    if (confirmDiscard) CaptureDiscardDialog("pair", { confirmDiscard = false }, dismiss)
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.PairEditor(
    pair: VaultSecret, groups: List<SecretGroup>, exists: Boolean, show: Boolean,
    busy: Boolean, change: (VaultSecret) -> Unit, newGroup: () -> Unit,
    titleFocus: FocusRequester? = null, saveError: String? = null, save: (VaultSecret) -> Unit
) {
    var attempted by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var pickingIcon by remember { mutableStateOf(false) }
    val quickAdd = titleFocus != null
    var pickingGroup by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val openGroupPicker = { keyboard?.hide(); pickingGroup = true }
    val fallbackTitleFocus = remember { FocusRequester() }
    val pairTitleFocus = titleFocus ?: fallbackTitleFocus
    val windowInfo = LocalWindowInfo.current
    var restoreKeyboard by remember { mutableStateOf(false) }
    LaunchedEffect(restoreKeyboard) {
        if (restoreKeyboard) {
            withFrameNanos { }
            snapshotFlow { windowInfo.isWindowFocused }.first { it }
            pairTitleFocus.requestFocus()
            keyboard?.show()
            restoreKeyboard = false
        }
    }
    fun errorFor(field: SecretField): String? {
        val text = field.value.trim()
        if (text.isEmpty()) return if (field.displayName.isNotBlank()) "Enter the destination or clear its name." else null
        return when (field.type) {
            FieldType.WEBSITE -> "Enter a website such as example.com.".takeIf { safeWebsite(text) == null }
            FieldType.EMAIL -> "Enter an address such as name@example.com.".takeUnless {
                android.util.Patterns.EMAIL_ADDRESS.matcher(text).matches()
            }
            FieldType.CONTACT -> "Enter a phone number with an optional country code.".takeUnless {
                text.any { it.isDigit() } && text.all { it.isDigit() || it in "+- ()." }
            }
            else -> null
        }
    }
    @Composable
    fun IconChoices() {
        Caption("ICON · ${pair.kind.label.uppercase()}")
        FlowRow {
            SecretKind.entries.forEach { kind ->
                val active = kind == pair.kind
                VaultPickerTile(kind.label, if (active) ActionFill else Tile, active, !busy, onClick = {
                    val login = kind in listOf(SecretKind.LOGIN, SecretKind.EMAIL, SecretKind.WEBSITE)
                    val fields = if (!exists && pair.fields.all { it.value.isEmpty() }) {
                        pair.fields.map { field ->
                            when {
                                field.type.identifier -> field.copy(type = if (login) FieldType.USERNAME else FieldType.KEY)
                                field.type.sensitive -> field.copy(type = if (login) FieldType.PASSWORD else FieldType.VALUE)
                                else -> field
                            }
                        }
                    } else pair.fields
                    change(pair.copy(kind = kind, fields = fields))
                    pickingIcon = false
                }) {
                    Icon(kind.symbol, null, Modifier.size(20.dp), if (active) ActionLabel else Ink)
                }
            }
        }
    }

    @Composable
    fun PairIconChoice() {
        Box {
            HapticIconButton(enabled = !busy, modifier = Modifier.size(48.dp), onClick = { pickingIcon = true }) {
                Icon(pair.kind.symbol, "Pair icon: ${pair.kind.label}", Modifier.size(24.dp), tint = Ink)
            }
            if (pickingIcon) AboveCaptureMenu(dismiss = { pickingIcon = false },
                modifier = Modifier.width(230.dp).padding(horizontal = 8.dp), preferAbove = false) {
                IconChoices()
            }
        }
    }
    @Composable
    fun PairMenu(expanded: Boolean, dismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
        if (quickAdd) {
            if (expanded) AboveCaptureMenu(dismiss, modifier = Modifier.width(164.dp)) {
                val scroll = rememberScrollState()
                val thumbColor = Muted.copy(alpha = .7f)
                Box(Modifier.heightIn(max = 240.dp).drawWithContent {
                    drawContent()
                    val overflow = scroll.maxValue
                    if (overflow > 0 && overflow != Int.MAX_VALUE) {
                        val thumb = (size.height * size.height / (size.height + overflow))
                            .coerceIn(20.dp.toPx().coerceAtMost(size.height), size.height)
                        val top = (size.height - thumb) * scroll.value / overflow
                        drawRoundRect(thumbColor, Offset(size.width - 5.dp.toPx(), top),
                            Size(3.dp.toPx(), thumb), CornerRadius(2.dp.toPx()))
                    }
                }) {
                    Column(Modifier.verticalScroll(scroll).padding(end = 8.dp), content = content)
                }
            }
        } else {
            ThreadDropdownMenu(expanded, dismiss, Paper, 16.dp, content = content)
        }
    }
    @Composable
    fun GroupChoice() {
        val current = groups.find { it.id == pair.groupId }
        if (quickAdd) {
            HapticIconButton(enabled = !busy, onClick = openGroupPicker) {
                CaptureToolbarIcon(ModernIcons.RoundedGroup, current?.let { "Group: ${it.name}" }
                    ?: "Choose group", current != null)
            }
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Group", Modifier.weight(1f), color = Muted, fontSize = 14.sp)
            Row(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                    .appHapticClickable(enabled = !busy, onClick = openGroupPicker).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                if (current != null) GroupBadge(current, true)
                Text(current?.name ?: "Ungrouped", Modifier.widthIn(max = 140.dp),
                    color = Ink, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(ModernIcons.ArrowOutward, null, Modifier.size(14.dp), Ink)
            }
        }
    }

    @Composable
    fun FavoriteAction() {
        HapticIconButton(enabled = !busy, onClick = { change(pair.copy(pinned = !pair.pinned)) }) {
            Icon(if (pair.pinned) ModernIcons.FavoriteFilled else ModernIcons.Favorite,
                if (pair.pinned) "Remove favorite" else "Add favorite",
                modifier = Modifier.size(22.dp), tint = if (pair.pinned) Accent else Muted)
        }
    }
    @Composable
    fun AddField() {
        Box {
            if (quickAdd) {
                HapticIconButton(enabled = !busy, onClick = { adding = true }) {
                    CaptureToolbarIcon(ModernIcons.RoundedPlus, "Add field", selected = false)
                }
            } else VaultAction("+ Add field", enabled = !busy) { adding = true }
            PairMenu(adding, { adding = false }) {
                FieldType.entries.forEach { type ->
                    VaultOption(type.label) {
                        adding = false
                        change(pair.copy(fields = pair.fields + SecretField(type)))
                    }
                }
            }
        }
    }

    fun submit() {
        attempted = true
        if (pair.name.isNotBlank() && pair.fields.none { errorFor(it) != null }) {
            val populated = pair.fields.map {
                if (it.type in listOf(FieldType.WEBSITE, FieldType.EMAIL, FieldType.CONTACT))
                    it.copy(value = it.value.trim(), displayName = it.displayName.trim()) else it
            }.filter { it.value.isNotEmpty() }
            save(pair.copy(name = pair.name.trim(), fields = populated))
        }
    }

    val scroll = rememberScrollState()
    val haptic = rememberAppHapticFeedback()
    val drag = remember { VaultRowDrag() }
    VaultDragScroll(drag, scroll)
    Column(Modifier.weight(1f, fill = !quickAdd).fillMaxWidth().onGloballyPositioned {
        drag.viewportTop = it.positionInRoot().y
        drag.viewportBottom = drag.viewportTop + it.size.height
    }.verticalScroll(scroll).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (quickAdd) 4.dp else 8.dp)) {
        if (titleFocus != null) {
            TrayTitleLayout("New pair", icon = { PairIconChoice() }, trailing = { FavoriteAction() }) {
                TrayInput(pair.name, { change(pair.copy(name = it)) }, "Title", "Enter a pair title", !busy,
                    Modifier.focusRequester(titleFocus), isTitle = true)
            }
            if (attempted && pair.name.isBlank()) Text("Enter a title.", color = RailRed)
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Heading(if (exists) "Edit pair" else "New pair") }
                FavoriteAction()
            }
            VaultInput(pair.name, { change(pair.copy(name = it)) }, "Title *", singleLine = true, enabled = !busy,
                modifier = Modifier.fillMaxWidth().focusRequester(pairTitleFocus), error = "Enter a title.".takeIf { attempted && pair.name.isBlank() })
            IconChoices()
            GroupChoice()
        }
        if (!quickAdd) BodyCaption("Long press a field and drag to reorder. The first two filled fields appear on the card.")
        val latest by rememberUpdatedState(pair)
        pair.fields.forEachIndexed { index, field ->
            key(field.editorId) {
                val id = field.editorId
                val moving = drag.active == id
                val label = pair.fieldLabel(index)
                fun update(updated: SecretField) {
                    change(latest.copy(fields = latest.fields.map { if (it.editorId == id) updated else it }))
                }
                fun move(target: Int) {
                    val fields = latest.fields.toMutableList()
                    val from = fields.indexOfFirst { it.editorId == id }
                    if (from >= 0 && target in fields.indices && target != from) {
                        fields.add(target, fields.removeAt(from))
                        change(latest.copy(fields = fields))
                    }
                }
                Row(Modifier.fillMaxWidth().onGloballyPositioned {
                    drag.bounds[id] = VaultRowBounds(it.positionInRoot().y, it.size.height.toFloat())
                }.zIndex(if (moving) 1f else 0f).semantics {
                    if (!busy) customActions = buildList {
                        if (index > 0) add(CustomAccessibilityAction("Move up") { move(index - 1); true })
                        if (index < pair.fields.lastIndex) add(CustomAccessibilityAction("Move down") { move(index + 1); true })
                    }
                }.pointerInput(id, busy, pair.fields.size) {
                    if (busy || pair.fields.size < 2) return@pointerInput
                    awaitEachGesture {
                        // Observe before the text input, leaving taps and early scrolling alone.
                        val down = awaitFirstDown(false, PointerEventPass.Initial)
                        if (down.position.x >= size.width - 48.dp.toPx()) return@awaitEachGesture
                        val cancelled = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis * 4 / 5) {
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val finger = event.changes.singleOrNull()
                                val holding = finger != null && finger.id == down.id && finger.pressed &&
                                    (finger.position - down.position).getDistance() <= viewConfiguration.touchSlop
                            } while (holding)
                            true
                        }
                        if (cancelled == true) return@awaitEachGesture
                        drag.start(id, latest.fields.map { it.editorId }, down.position.y, 8.dp.toPx())
                        if (drag.active != id) return@awaitEachGesture
                        haptic()
                        try {
                            while (true) {
                                val finger = awaitPointerEvent(PointerEventPass.Initial).changes
                                    .singleOrNull { it.id == down.id } ?: break
                                finger.consume()
                                if (!finger.pressed) {
                                    move(drag.target)
                                    break
                                }
                                val dy = finger.position.y - finger.previousPosition.y
                                drag.pointer += dy
                                drag.shift(dy)
                            }
                        } finally {
                            drag.finish()
                        }
                    }
                }.graphicsLayer {
                    translationY = drag.translation(index)
                }.then(if (moving) Modifier.background(Paper, RoundedCornerShape(14.dp)) else Modifier),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val type = field.type
                        val keyboard = when (type) {
                            FieldType.WEBSITE -> KeyboardType.Uri
                            FieldType.EMAIL -> KeyboardType.Email
                            FieldType.CONTACT -> KeyboardType.Phone
                            else -> KeyboardType.Text
                        }
                        TapToEdit(!busy && pair.fields.size > 1, hasTrailingControl = type.sensitive) { modifier ->
                            if (quickAdd) VaultTrayInput(field.value, { update(field.copy(value = it)) },
                                if (type == FieldType.CONTACT) "$label · Phone" else label,
                                !busy, modifier, keyboard, type.sensitive, show,
                                if (attempted) errorFor(field) else null)
                            else VaultInput(field.value, { update(field.copy(value = it)) },
                                if (type == FieldType.CONTACT) "$label · Phone" else label, enabled = !busy,
                                singleLine = type.identifier || keyboard != KeyboardType.Text,
                                keyboard = keyboard, secret = type.sensitive, reveal = show,
                                modifier = modifier, error = if (attempted) errorFor(field) else null)
                        }
                        if (type == FieldType.WEBSITE || type == FieldType.CONTACT) {
                            TapToEdit(!busy && pair.fields.size > 1) { modifier ->
                                val nameLabel = if (type == FieldType.WEBSITE) "Link name" else "Contact name"
                                if (quickAdd) VaultTrayInput(field.displayName, { update(field.copy(displayName = it)) },
                                    nameLabel, !busy, modifier, KeyboardType.Text, secret = false, show = false, error = null)
                                else VaultInput(field.displayName, { update(field.copy(displayName = it)) },
                                    nameLabel, enabled = !busy, singleLine = true, modifier = modifier)
                            }
                        }
                    }
                    VaultIconAction(ModernIcons.CircledClose, "Remove $label", enabled = !busy, background = false) {
                        change(pair.copy(fields = pair.fields.filterNot { it.editorId == id }))
                    }
                }
            }
        }
        if (!quickAdd) AddField()
    }
    val selectedGroup = groups.firstOrNull { it.id == pair.groupId }
    if (quickAdd && selectedGroup != null) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            QuickAddValue(selectedGroup.name, ModernIcons.RoundedGroup, !busy,
                removeLabel = "Clear group", remove = { change(pair.copy(groupId = "")) }, open = openGroupPicker)
        }
    }
    if (attempted && saveError != null) Text(saveError, color = RailRed)
    if (quickAdd) {
        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = FBorder)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GroupChoice()
            AddField()
            Spacer(Modifier.weight(1f))
            CaptureSaveIcon(!busy, "Save pair", ::submit)
        }
    } else VaultAction("Save pair", true, !busy, Modifier.fillMaxWidth().padding(top = 8.dp), onClick = ::submit)
    if (pickingGroup) {
        val choices = groups.map { CaptureChoice(it.id, it.name, emoji = it.symbol.takeIf(String::isNotBlank)) }
        CaptureLinkPicker(
            CaptureLink.GROUP, choices, setOfNotNull(selectedGroup?.id), dismiss = { pickingGroup = false },
            clearLabel = "Ungrouped", title = "Choose a secret group",
            choiceIcon = { choice -> groups.firstOrNull { it.id == choice.id }?.let { GroupBadge(it, iconOnly = true) } },
            addAction = VaultCreationAction.GROUP.label to {
                pickingGroup = false
                newGroup()
            }
        ) { selected ->
            pickingGroup = false
            change(pair.copy(groupId = selected.singleOrNull().orEmpty()))
            restoreKeyboard = true
        }
    }
}

@Composable
private fun VaultTrayInput(
    value: String, change: (String) -> Unit, label: String, enabled: Boolean, modifier: Modifier,
    keyboard: KeyboardType, secret: Boolean, show: Boolean, error: String?
) {
    var revealed by remember(secret, show) { mutableStateOf(show) }
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
        TrayInput(value, change, label, "Enter ${label.lowercase()}", enabled, modifier,
            singleLine = label != FieldType.NOTES.label,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = if (secret) KeyboardType.Password else keyboard, autoCorrectEnabled = !secret
            ),
            visualTransformation = if (secret && !revealed) androidx.compose.ui.text.input.PasswordVisualTransformation()
                else androidx.compose.ui.text.input.VisualTransformation.None,
            trailing = if (secret) {
                {
                    VaultIconAction(if (revealed) ModernIcons.Preview else ModernIcons.HidePreview,
                        if (revealed) "Hide $label" else "Show $label", enabled, background = false) { revealed = !revealed }
                }
            } else null
        )
        if (error != null) Text(error, color = RailRed)
    }
}
// Keep layout bounds fixed during the gesture. Only commit the new order on drop.
@Composable
private fun VaultDragScroll(drag: VaultRowDrag, scroll: ScrollState) {
    val edge = with(LocalDensity.current) { 48.dp.toPx() }
    LaunchedEffect(drag.active) {
        while (drag.active != null) {
            val distance = when {
                drag.pointer < drag.viewportTop + edge -> -edge / 8
                drag.pointer > drag.viewportBottom - edge -> edge / 8
                else -> 0f
            }
            if (distance != 0f) drag.shift(scroll.dispatchRawDelta(distance))
            delay(16)
        }
    }
}

@Composable
internal fun VaultGroupOrder(
    groups: List<SecretGroup>,
    busy: Boolean,
    edit: (SecretGroup) -> Unit,
    delete: (SecretGroup) -> Unit,
    reorder: (List<SecretGroup>) -> Unit,
    modifier: Modifier = Modifier
) {
    val drag = remember { VaultRowDrag() }
    val scroll = rememberScrollState()
    val haptic = rememberAppHapticFeedback()
    VaultDragScroll(drag, scroll)
    if (groups.size > 1) {
        Text("Hold and drag to reorder. The first three appear on the bar.",
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
    }
    Column(modifier.fillMaxWidth().onGloballyPositioned {
        drag.viewportTop = it.positionInRoot().y
        drag.viewportBottom = drag.viewportTop + it.size.height
    }.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.forEachIndexed { index, group ->
            key(group.id) {
                val moving = drag.active == group.id
                fun move(to: Int) {
                    if (!busy && to in groups.indices && to != index) {
                        reorder(groups.toMutableList().apply { add(to, removeAt(index)) })
                    }
                }
                Box(Modifier.fillMaxWidth().onGloballyPositioned {
                    drag.bounds[group.id] = VaultRowBounds(it.positionInRoot().y, it.size.height.toFloat())
                }.zIndex(if (moving) 1f else 0f).semantics {
                    customActions = buildList {
                        if (index > 0) add(CustomAccessibilityAction("Move up") { move(index - 1); true })
                        if (index < groups.lastIndex) add(CustomAccessibilityAction("Move down") { move(index + 1); true })
                    }
                }.pointerInput(groups, busy) {
                    if (!busy && groups.size > 1) detectDragGesturesAfterLongPress(
                        onDragStart = {
                            drag.start(group.id, groups.map { g -> g.id }, it.y, 8.dp.toPx())
                            haptic()
                        },
                        onDrag = { event, delta ->
                            event.consume()
                            drag.pointer += delta.y
                            drag.shift(delta.y)
                        },
                        onDragCancel = { drag.finish() },
                        onDragEnd = { move(drag.target); drag.finish() }
                    )
                }.graphicsLayer { translationY = drag.translation(index) }
                    .then(if (moving) Modifier.background(Tile, RoundedCornerShape(12.dp)) else Modifier)) {
                    ThreadGlassPanel(14.dp, Modifier.fillMaxWidth()) {
                        if (group.isBuiltInView) BuiltInGroupRow(group)
                        else Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                Modifier.weight(1f).heightIn(min = 48.dp)
                                    .appHapticClickable(enabled = !busy && !moving) { edit(group) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GroupBadge(group, iconOnly = true)
                                Text(group.name, color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
                            }
                            DetailOptionsMenu("Options for ${group.name}", enabled = !busy && !moving, compact = true) { dismiss ->
                                VaultOption("Edit", icon = ModernIcons.PenNib) { dismiss(); edit(group) }
                                VaultOption("Delete", icon = ModernIcons.Trash) { dismiss(); delete(group) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class VaultRowBounds(val top: Float, val height: Float)

private class VaultRowDrag {
    val bounds = mutableMapOf<String, VaultRowBounds>()
    var viewportTop = 0f
    var viewportBottom = 0f
    var pointer = 0f
    var active by mutableStateOf<String?>(null)
    var target by mutableIntStateOf(-1)
    private var source = -1
    private var space = 0f
    private var delta by mutableFloatStateOf(0f)
    private var original = emptyList<VaultRowBounds>()

    fun start(id: String, ids: List<String>, grab: Float, gap: Float) {
        original = ids.map { bounds[it] ?: return }
        source = ids.indexOf(id)
        if (source < 0) return
        target = source
        space = original[source].height + gap
        pointer = original[source].top + grab
        delta = 0f
        active = id
    }

    fun shift(distance: Float) {
        if (active == null) return
        val item = original[source]
        delta = (delta + distance).coerceIn(original.first().top - item.top,
            (original.last().top + original.last().height - item.top - item.height).coerceAtLeast(0f))
        // Compare the leading edge with each neighbor, even when row heights differ.
        target = when {
            delta < 0 -> (0 until source).count { index ->
                val other = original[index]
                item.top + delta > other.top + other.height / 2
            }
            else -> source + (source + 1 until original.size).count { index ->
                val other = original[index]
                item.top + item.height + delta > other.top + other.height / 2
            }
        }
    }

    fun translation(index: Int): Float = when {
        active == null -> 0f
        index == source -> delta
        index > source && index <= target -> -space
        index < source && index >= target -> space
        else -> 0f
    }

    fun finish() {
        active = null
        target = -1
    }
}
