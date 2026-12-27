package com.example.alivetasks.ui.vault

import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import android.icu.text.BreakIterator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatColorReset
import androidx.compose.material.icons.outlined.InsertEmoticon
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import android.icu.lang.UCharacter
import android.icu.lang.UProperty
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

private fun groupSymbol(value: String, previous: String): String {
    if (value.isEmpty()) return value
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(value)
    fun emoji(start: Int, end: Int): Boolean {
        val cp = value.codePointAt(start)
        // Plain digits, # and * are valid text unless part of an emoji keycap.
        return (cp > 127 && UCharacter.hasBinaryProperty(cp, UProperty.EMOJI)) ||
            value.substring(start, end).contains('\u20e3')
    }
    val first = iterator.next()
    if (emoji(0, first)) return value.take(first)
    val second = iterator.next()
    if (second == BreakIterator.DONE) return value
    if (emoji(first, second)) return if (previous == value.take(first)) previous else value.substring(first, second)
    // Inserting or pasting before an existing emoji must not displace it.
    if (previous.isNotEmpty() && value.endsWith(previous) && emoji(value.length - previous.length, value.length)) return previous
    return value.take(second)
}

internal fun VaultSecret.fieldLabel(index: Int): String {
    val type = fields[index].type
    val number = fields.take(index + 1).count { it.type == type }
    return if (number == 1 && fields.drop(index + 1).none { it.type == type }) type.label
        else "${type.label} $number"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewSecretGroupSheet(
    group: SecretGroup, groups: List<SecretGroup>, busy: Boolean, error: String?,
    dismiss: () -> Unit, save: (SecretGroup) -> Unit
) {
    val saving by rememberUpdatedState(busy)
    val confirmSheetChange: (SheetValue) -> Boolean = remember {
        { it != SheetValue.Hidden || !saving }
    }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = confirmSheetChange)
    val titleFocus = remember { FocusRequester() }
    FocusCreationTitle(state, titleFocus)
    CreationTray(state, dismiss = { if (!busy) dismiss() }) {
        GroupEditor(group, groups, busy, linkedCount = 0, deleteGroup = {},
            titleFocus = titleFocus, saveError = error, save = save)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.GroupEditor(
    original: SecretGroup, groups: List<SecretGroup>, busy: Boolean,
    linkedCount: Int, deleteGroup: () -> Unit,
    titleFocus: FocusRequester? = null, saveError: String? = null, save: (SecretGroup) -> Unit
) {
    var group by remember(original) { mutableStateOf(original) }
    val existing = !original.isBuiltInView && groups.any { it.id == original.id }
    var confirming by remember(original.id) { mutableStateOf(false) }
    if (existing && confirming) {
        val groupName = original.name
        ThreadAlertDialog(
            onDismissRequest = { confirming = false },
            containerColor = Paper,
            title = { Text("Delete “$groupName”?", color = Ink) },
            text = {
                val message = when (linkedCount) {
                    0 -> "This group is empty."
                    1 -> "1 pair will move to Ungrouped."
                    else -> "$linkedCount pairs will move to Ungrouped."
                }
                Text("$message No pairs will be deleted. You can’t undo deleting the group.", color = Ink)
            },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    confirming = false
                    deleteGroup()
                }) { Text("Delete group", color = RailRed) }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Cancel", color = Ink) } }
        )
    }
    var attempted by remember { mutableStateOf(false) }
    val name = group.name.trim()
    val problem = when {
        name.isEmpty() -> "Enter a group name."
        groups.any { it.id != group.id && it.name.equals(name, true) } -> "Choose a different group name."
        else -> null
    }
    @Composable
    fun GroupColorChoices(onPick: () -> Unit = {}) {
        Caption("GROUP COLOR")
        FlowRow {
            val uncolored = group.color == NO_GROUP_COLOR
            VaultPickerTile("No color", if (uncolored) ActionFill else Tile, uncolored, !busy,
                onClick = { group = group.copy(color = NO_GROUP_COLOR); onPick() }) {
                Icon(Icons.Outlined.FormatColorReset, null, Modifier.size(22.dp),
                    tint = if (uncolored) ActionLabel else Ink)
            }
            groupColors.forEachIndexed { i, color ->
                val active = group.color == i
                VaultPickerTile(groupColorNames[i], color, active, !busy,
                    onClick = { group = group.copy(color = i); onPick() }) {
                    if (active) Text("✓", color = if (color.luminance() > .39f) Color.Black else Color.White,
                        fontSize = 20.sp)
                }
            }
        }
    }

    fun submitGroup() {
        attempted = true
        if (problem == null) save(group.copy(name = name))
    }
    if (titleFocus != null) {
        var pickingColor by remember { mutableStateOf(false) }
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TrayTitleLayout(VaultCreationAction.GROUP.label, icon = {
                EmojiIconButton(group.symbol.ifBlank { null }, "Group icon", !busy) {
                    group = group.copy(symbol = it.orEmpty())
                }
            }) {
                TrayInput(group.name, { group = group.copy(name = it) }, "Group name", "Enter a group name",
                    !busy, Modifier.focusRequester(titleFocus), isTitle = true)
            }
            if (attempted && problem != null) Text(problem, color = RailRed)
            groupColorNames.getOrNull(group.color)?.let { color ->
                QuickAddValue(color, ModernIcons.Tune, !busy, tint = groupColors.getOrNull(group.color) ?: Accent,
                    removeLabel = "Clear group color", remove = { group = group.copy(color = NO_GROUP_COLOR) }) {
                    pickingColor = true
                }
            }
        }
        if (attempted && saveError != null) Text(saveError, color = RailRed)
        HorizontalDivider(color = FBorder)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box {
                HapticIconButton(enabled = !busy, onClick = { pickingColor = true }) {
                    CaptureToolbarIcon(ModernIcons.Tune, "Group color", group.color != NO_GROUP_COLOR)
                }
                ThreadDropdownMenu(pickingColor, { pickingColor = false }, Paper, 16.dp,
                    modifier = Modifier.width(234.dp)) {
                    GroupColorChoices { pickingColor = false }
                }
            }
            Spacer(Modifier.weight(1f))
            CaptureSaveIcon(!busy, "Save group", ::submitGroup)
        }
        return
    }
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Heading(if (existing) "Edit group" else VaultCreationAction.GROUP.label) }
            if (existing) {
                TextButton(enabled = !busy, onClick = { confirming = true },
                    shape = RoundedCornerShape(HomeControlRadius)) {
                    Text("Delete group", color = RailRed, fontFamily = ManropeFamily)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val color = groupColors.getOrNull(group.color)
            val tint = color ?: Muted
            Box(Modifier.width(80.dp).padding(top = 8.dp).height(56.dp).clip(RoundedCornerShape(14.dp))
                .background(if (color == null) Color.Transparent else if (tint.luminance() > .39f) Color(0xff192c41) else Color.White)
                .border(1.dp, Muted.copy(alpha = .55f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center) {
                androidx.compose.foundation.text.BasicTextField(
                    group.symbol, { group = group.copy(symbol = groupSymbol(it, group.symbol)) },
                    Modifier.fillMaxSize().semantics { contentDescription = "Group icon" },
                    singleLine = true, enabled = !busy, cursorBrush = androidx.compose.ui.graphics.SolidColor(tint),
                    textStyle = androidx.compose.ui.text.TextStyle(color = tint, fontSize = 22.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                    decorationBox = { input ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (group.symbol.isEmpty()) Icon(Icons.Outlined.InsertEmoticon, null, tint = tint)
                            Box(Modifier.fillMaxWidth().symbolTint(color)) { input() }
                        }
                    })
            }
            VaultInput(group.name, { group = group.copy(name = it) }, "Group name *", enabled = !busy,
                singleLine = true, modifier = Modifier.weight(1f),
                error = if (attempted) problem else null)
        }
        BodyCaption("Use one emoji or up to two characters.")
        GroupColorChoices()
    }
    if (attempted && saveError != null) Text(saveError, color = RailRed)
    VaultAction("Save group", true, !busy, Modifier.fillMaxWidth().padding(top = 8.dp), onClick = ::submitGroup)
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
    val initialFieldIds = remember(pair.id) { pair.fields.mapTo(hashSetOf()) { it.editorId } }
    var pickingGroup by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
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
            VaultIconAction(pair.kind.symbol, "Pair icon: ${pair.kind.label}", enabled = !busy, background = false) {
                pickingIcon = true
            }
            ThreadDropdownMenu(pickingIcon, { pickingIcon = false }, Paper, 16.dp,
                modifier = Modifier.width(230.dp)) {
                IconChoices()
            }
        }
    }
    @Composable
    fun GroupChoice() {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!quickAdd) Text("Group", Modifier.weight(1f), color = Muted, fontSize = 14.sp)
            val current = groups.find { it.id == pair.groupId }
            Box(Modifier.widthIn(max = 184.dp)) {
                if (quickAdd) {
                    HapticIconButton(enabled = !busy, onClick = { pickingGroup = true }) {
                        CaptureToolbarIcon(ModernIcons.RoundedGroup, current?.let { "Group: ${it.name}" } ?: "Choose group", current != null)
                    }
                } else Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                    .appHapticClickable(enabled = !busy) { focus.clearFocus(); pickingGroup = true }
                    .padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (current != null) GroupBadge(current, true)
                    Text(current?.name ?: "Ungrouped", Modifier.weight(1f, fill = false), color = Ink, fontSize = 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(ModernIcons.ChevronDown, null, Modifier.size(18.dp), Ink)
                }
                ThreadDropdownMenu(pickingGroup, { pickingGroup = false }, Paper, 16.dp,
                    modifier = Modifier.width(184.dp).heightIn(max = 240.dp)) {
                    if (quickAdd) VaultOption(VaultCreationAction.GROUP.label, icon = ModernIcons.RoundedPlus) {
                        pickingGroup = false
                        newGroup()
                    }
                    VaultOption("Ungrouped", current == null) { pickingGroup = false; change(pair.copy(groupId = "")) }
                    groups.forEach { g ->
                        VaultGroupOption(g, current == g) { pickingGroup = false; change(pair.copy(groupId = g.id)) }
                    }
                }
            }
            if (!quickAdd) VaultIconAction(ModernIcons.RoundedPlus, VaultCreationAction.GROUP.label, enabled = !busy, onClick = newGroup)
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
            ThreadDropdownMenu(adding, { adding = false }, Paper, 16.dp) {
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
            TrayTitleLayout("New pair", icon = { PairIconChoice() }) {
                TrayInput(pair.name, { change(pair.copy(name = it)) }, "Title", "Enter a pair title", !busy,
                    Modifier.focusRequester(titleFocus), isTitle = true)
            }
            if (attempted && pair.name.isBlank()) Text("Enter a title.", color = RailRed)
        } else {
            Heading(if (exists) "Edit pair" else "New pair")
            VaultInput(pair.name, { change(pair.copy(name = it)) }, "Title *", singleLine = true, enabled = !busy,
                error = "Enter a title.".takeIf { attempted && pair.name.isBlank() })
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
                                if (quickAdd) TrayInput(field.displayName, { update(field.copy(displayName = it)) },
                                    nameLabel, nameLabel, !busy, modifier)
                                else VaultInput(field.displayName, { update(field.copy(displayName = it)) },
                                    nameLabel, enabled = !busy, singleLine = true, modifier = modifier)
                            }
                        }
                    }
                    if (!quickAdd || id !in initialFieldIds) {
                        VaultIconAction(ModernIcons.CircledClose, "Remove $label", enabled = !busy) {
                            change(pair.copy(fields = pair.fields.filterNot { it.editorId == id }))
                        }
                    }
                }
            }
        }
        if (!quickAdd) AddField()
        if (!quickAdd) VaultSwitch("Favorite", pair.pinned) { change(pair.copy(pinned = it)) }
    }
    val selectedGroup = groups.firstOrNull { it.id == pair.groupId }
    if (quickAdd && (selectedGroup != null || pair.pinned)) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedGroup != null) {
                QuickAddValue(selectedGroup.name, ModernIcons.RoundedGroup, !busy,
                    removeLabel = "Clear group", remove = { change(pair.copy(groupId = "")) }) { pickingGroup = true }
            }
            if (pair.pinned) QuickAddValue("Favorite", ModernIcons.FavoriteFilled, !busy,
                removeLabel = "Remove favorite", remove = { change(pair.copy(pinned = false)) }) {}
        }
    }
    if (attempted && saveError != null) Text(saveError, color = RailRed)
    if (quickAdd) {
        HorizontalDivider(color = FBorder)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GroupChoice()
            AddField()
            HapticIconButton(enabled = !busy, onClick = { change(pair.copy(pinned = !pair.pinned)) }) {
                CaptureToolbarIcon(ModernIcons.Favorite, "Favorite", pair.pinned)
            }
            Spacer(Modifier.weight(1f))
            CaptureSaveIcon(!busy, "Save pair", ::submit)
        }
    } else VaultAction("Save pair", true, !busy, Modifier.fillMaxWidth().padding(top = 8.dp), onClick = ::submit)
}

@Composable
private fun VaultTrayInput(
    value: String, change: (String) -> Unit, label: String, enabled: Boolean, modifier: Modifier,
    keyboard: KeyboardType, secret: Boolean, show: Boolean, error: String?
) {
    var revealed by remember(secret, show) { mutableStateOf(show) }
    TrayInput(value, change, label, label, enabled, modifier,
        singleLine = label != FieldType.NOTES.label,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = if (secret) KeyboardType.Password else keyboard, autoCorrectEnabled = !secret
        ),
        visualTransformation = if (secret && !revealed) androidx.compose.ui.text.input.PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,
        trailing = if (secret) {
            {
                VaultIconAction(if (revealed) ModernIcons.HidePreview else ModernIcons.Preview,
                    if (revealed) "Hide $label" else "Show $label", enabled, background = false) { revealed = !revealed }
            }
        } else null
    )
    if (error != null) Text(error, color = RailRed)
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
    reorder: (List<SecretGroup>) -> Unit
) {
    val drag = remember { VaultRowDrag() }
    val scroll = rememberScrollState()
    val haptic = rememberAppHapticFeedback()
    VaultDragScroll(drag, scroll)
    if (groups.size > 1) {
        Text("Hold and drag to reorder. The first three appear on the bar.",
            Modifier.width(248.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
    }
    Column(Modifier.heightIn(max = 320.dp).onGloballyPositioned {
        drag.viewportTop = it.positionInRoot().y
        drag.viewportBottom = drag.viewportTop + it.size.height
    }.verticalScroll(scroll)) {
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
                            drag.start(group.id, groups.map { g -> g.id }, it.y, 0f)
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
                    if (group.isBuiltInView) BuiltInGroupRow(group)
                    else VaultGroupOption(group) { if (!busy && drag.active == null) edit(group) }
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
