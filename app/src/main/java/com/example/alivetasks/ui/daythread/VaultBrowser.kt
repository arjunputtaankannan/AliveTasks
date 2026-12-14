package com.example.alivetasks.ui.daythread

import android.net.Uri
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.crypto.*
import java.util.UUID

internal val SecretKind.symbol get() = when (this) {
    SecretKind.LOGIN -> Icons.Outlined.Key
    SecretKind.EMAIL -> Icons.Outlined.Email
    SecretKind.API_KEY -> Icons.Outlined.Code
    SecretKind.CARD -> Icons.Outlined.CreditCard
    SecretKind.DATABASE -> Icons.Outlined.Storage
    SecretKind.WIFI -> Icons.Outlined.Wifi
    SecretKind.WEBSITE -> Icons.Outlined.Language
    SecretKind.SECURITY -> Icons.Outlined.Shield
    SecretKind.CUSTOM -> Icons.Outlined.Tag
}

internal val groupColors = listOf(0xff236c62, 0xff684f99, 0xff94541c, 0xff325d97,
    0xffa14361, 0xff4c636b, 0xff8f4635,
    0xffdc3037, 0xfff47719, 0xffffca28, 0xff91c83e, 0xff36a357, 0xff009688, 0xff16bad1,
    0xff57b8ff, 0xff2764db, 0xff3946ab, 0xff8a46cc, 0xffcc3ac5, 0xffef689c, 0xff805548,
    0xff172a44, 0xff80858d, 0xff151618, 0xffffffff
).map { Color(it) }

internal val groupColorNames = listOf("Forest", "Lavender", "Ochre", "Denim", "Rose", "Slate", "Brick",
    "Red", "Orange", "Yellow", "Lime", "Green", "Teal", "Cyan", "Sky", "Blue", "Indigo",
    "Purple", "Magenta", "Pink", "Brown", "Navy", "Gray", "Black", "White")

internal fun Modifier.symbolTint(tint: Color) = drawWithContent {
    val canvas = drawContext.canvas
    canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { colorFilter = ColorFilter.tint(tint) })
    drawContent()
    canvas.restore()
}


private enum class VaultMenu { SETTINGS, ADD, GROUPS, MORE, SORT }
private val filters = listOf("All pairs", "Favorites only", "Has website", "Has notes", "Key only", "Value only") +
    SecretKind.entries.map { it.label }

private data class ViewOptions(val order: Int = 0, val filter: Int = 0, val group: Int = 0, val collapsed: Boolean = false) {
    fun matches(p: VaultSecret): Boolean {
        val types = p.fields.map { it.type }
        return when (filter) {
            0 -> true
            1 -> p.pinned
            2 -> FieldType.WEBSITE in types
            3 -> FieldType.NOTES in types
            4 -> types.any { it.identifier } && types.none { it.sensitive }
            5 -> types.none { it.identifier } && types.any { it.sensitive }
            else -> p.kind.label == filters[filter]
        }
    }
}

@Composable
internal fun VaultBrowser(
    data: VaultContents, busy: Boolean, show: Boolean, error: String?,
    persist: (VaultContents, () -> Unit) -> Unit, copy: (String, String) -> Unit,
    activity: () -> Unit, onEditing: (Boolean) -> Unit,
    back: () -> Unit, lock: () -> Unit, toggleVisibility: (Boolean) -> Unit,
    unlockSettings: () -> Unit, shortcut: (() -> Unit)?, export: () -> Unit, openSite: (Uri) -> Unit
) {
    val prefs = LocalContext.current.getSharedPreferences("vault_display", Context.MODE_PRIVATE)
    var library by remember { mutableStateOf(prefs.getBoolean("show_library", false)) }
    var menu by remember { mutableStateOf<VaultMenu?>(null) }
    var group by remember { mutableStateOf<String?>(null) }
    var options by remember { mutableStateOf(ViewOptions()) }
    var query by remember { mutableStateOf("") }
    var bin by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf<String?>(null) }
    var swiped by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf<VaultSecret?>(null) }
    var groupDraft by remember { mutableStateOf<SecretGroup?>(null) }
    var purge by remember { mutableStateOf<VaultSecret?>(null) }
    var folds by remember(group, options, query, bin) { mutableStateOf(emptySet<String>()) }
    val groups = remember(data.groups) { data.groups.associateBy { it.id } }
    val deleted = data.pairs.count { it.deletedAt != 0L }
    fun select(id: String?) {
        group = id
        query = ""
        expanded = null
        swiped = null
        menu = null
    }
    fun update(p: VaultSecret, done: () -> Unit = {}) {
        val pairs = if (data.pairs.any { it.id == p.id }) data.pairs.map { if (it.id == p.id) p else it }
            else data.pairs + p
        persist(data.copy(pairs = pairs), done)
    }
    fun newGroup() {
        menu = null
        groupDraft = SecretGroup(UUID.randomUUID().toString(), "", "", data.groups.size % groupColors.size)
    }
    fun leave() {
        if (busy) return
        when {
            groupDraft != null -> groupDraft = null
            draft != null -> draft = null
            swiped != null -> swiped = null
            bin -> { bin = false; select(group) }
            else -> back()
        }
    }
    BackHandler { leave() }
    val shown = remember(data, group, query, options, bin) {
        val q = query.trim()
        val pairs = data.pairs.filter { p ->
            (if (bin) p.deletedAt != 0L else p.deletedAt == 0L &&
                (group == null || p.groupId == group) && options.matches(p)) &&
                (p.name.contains(q, true) || groups[p.groupId]?.name.orEmpty().contains(q, true) ||
                    p.fields.any { !it.type.sensitive && (it.displayName.contains(q, true) ||
                        (it.type != FieldType.NOTES && it.value.contains(q, true))) })
        }
        if (bin) pairs.sortedByDescending { it.deletedAt } else when (options.order) {
            1 -> pairs.sortedBy { it.name.lowercase() }
            2 -> pairs.sortedByDescending { it.name.lowercase() }
            3 -> pairs.asReversed()
            else -> pairs
        }.sortedByDescending { it.pinned }
    }
    val buckets = remember(shown, options.group, bin) {
        if (bin || options.group == 0) mapOf("" to shown) else shown.groupBy {
            when (options.group) {
                1 -> it.groupId
                2 -> it.kind.label
                else -> it.name.substring(0, it.name.offsetByCodePoints(0, 1)).uppercase()
            }
        }.let { if (options.group == 3) it.toSortedMap() else it }
    }
    val editing = draft != null || groupDraft != null
    LaunchedEffect(editing) { onEditing(editing) }
    LaunchedEffect(menu, query, options) { activity() }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ThemedBackButton(if (editing) "← CANCEL" else if (bin) "← VAULT" else "← DAY THREAD", ::leave)
            Spacer(Modifier.weight(1f))
            if (!editing && !bin) {
                Box {
                    val active = options != ViewOptions()
                    Row(Modifier.height(40.dp).clip(RoundedCornerShape(12.dp))
                        .glassAwareButtonBackground(12.dp, if (active) ActionFill else Tile, emphasized = active)
                        .appHapticClickable { menu = VaultMenu.SORT }.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val tint = if (active) ActionLabel else Ink
                        Icon(Icons.Outlined.Tune, null, Modifier.size(16.dp), tint)
                        Text("Sort & filter", color = tint, fontSize = 12.sp, fontFamily = ManropeFamily)
                    }
                    if (menu == VaultMenu.SORT) SortPopup(options, activity, { menu = null }) {
                        options = it
                        swiped = null
                        expanded = null
                        menu = null
                    }
                }
                Box {
                    VaultIconAction(Icons.Outlined.Settings, "Settings", enabled = !busy) { menu = VaultMenu.SETTINGS }
                    ThreadDropdownMenu(menu == VaultMenu.SETTINGS, { menu = null }, Paper, 16.dp,
                        modifier = Modifier.vaultInteraction(activity)) {
                        VaultSwitch("Show passwords", show, toggleVisibility)
                        VaultSwitch("Sample data", data.pairs.any { it.sample } || data.groups.any { it.sample }) { enabled ->
                            if (!busy) {
                                menu = null
                                persist(data.withSamplePairs(enabled)) {
                                    select(null)
                                    options = ViewOptions()
                                }
                            }
                        }
                        VaultSwitch("Show in Library", library) {
                            library = it
                            prefs.edit().putBoolean("show_library", it).apply()
                        }
                        VaultOption("Unlock options ↗") { menu = null; unlockSettings() }
                        if (shortcut != null) VaultOption("Add home shortcut") { menu = null; shortcut() }
                        VaultOption("Manage groups") { menu = VaultMenu.GROUPS }
                        VaultOption("Recycle bin · $deleted") { bin = true; select(group) }
                        if (data.pairs.any { !it.sample && it.deletedAt == 0L }) VaultOption("Export") { menu = null; export() }
                        VaultOption("Lock now") { menu = null; lock() }
                    }
                    ThreadDropdownMenu(menu == VaultMenu.GROUPS, { menu = null }, Paper, 16.dp,
                        modifier = Modifier.vaultInteraction(activity)) {
                        VaultGroupOrder(data.groups, busy,
                            edit = { groupDraft = it; menu = null },
                            reorder = { ordered -> persist(data.copy(groups = ordered)) {} })
                        VaultOption("+ New group", action = ::newGroup)
                    }
                }
            }
        }
        error?.let { Text(it, color = RailRed) }
        val gd = groupDraft
        val pair = draft
        if (gd != null) {
            GroupEditor(gd, data.groups, busy) { updated ->
                persist(data.copy(groups = if (gd.id in groups) data.groups.map { if (it.id == gd.id) updated else it }
                    else data.groups + updated)) {
                    groupDraft = null
                    if (pair != null) draft = pair.copy(groupId = updated.id)
                    else if (gd.id !in groups) select(updated.id)
                }
            }
        } else if (pair != null) {
            PairEditor(pair, data.groups, data.pairs.any { it.id == pair.id }, show, busy,
                { draft = it }, ::newGroup) {
                update(it) {
                    draft = null
                    select(if (group == null) null else it.groupId)
                    if (!options.matches(it)) options = options.copy(filter = 0)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { DayThreadHeading(if (bin) "Recycle bin" else "Alive Secrets") }
                Column(horizontalAlignment = Alignment.End) {
                    Text(shown.size.toString(), fontFamily = ManropeFamily, color = Ink, fontSize = 26.sp)
                    Caption(if (shown.size == 1) "PAIR" else "PAIRS")
                }
            }
            if (bin) BodyCaption("Deleted pairs stay here for 30 days.")
            key(group, options, bin, query) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 8.dp)) {
                    if (shown.isEmpty()) item {
                        BodyCaption(when {
                            query.isNotBlank() -> "No matches. Try a different name."
                            bin -> "Your recycle bin is empty."
                            options.filter != 0 -> "No matches. Try another filter."
                            else -> "Tap + to add your first pair."
                        })
                    }
                    buckets.forEach { (label, values) ->
                        val grouped = !bin && options.group != 0
                        val collapsed = grouped && ((options.collapsed && query.isBlank()) xor (label in folds))
                        if (grouped) item(key = "header:$label") {
                            val g = if (options.group == 1) groups[label] else null
                            Row(Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                                .appHapticClickable { folds = if (label in folds) folds - label else folds + label },
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (g != null) GroupBadge(g, true)
                                Text(g?.name ?: label.ifEmpty { "Ungrouped" }, Modifier.weight(1f),
                                    color = Ink, fontSize = 19.sp, fontFamily = ManropeFamily)
                                Caption(values.size.toString())
                                Icon(if (collapsed) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess, null, tint = Muted)
                            }
                        }
                        if (!collapsed) itemsIndexed(values, key = { _, pair -> pair.id }) { index, p ->
                            val first = !grouped || index == 0
                            val last = !grouped || index == values.lastIndex
                            if (!grouped && index > 0) Spacer(Modifier.height(8.dp))
                            SecretCard(p, first, last, if (group == null && options.group != 1) groups[p.groupId] else null,
                                expanded == p.id, swiped == p.id, show, busy, copy, openSite,
                                expand = { expanded = if (expanded == p.id) null else p.id },
                                swipe = { swiped = if (it) p.id else null },
                                favorite = { update(p.copy(pinned = !p.pinned)) },
                                edit = { swiped = null; draft = p },
                                delete = {
                                    if (bin) purge = p else update(p.copy(deletedAt = System.currentTimeMillis())) {
                                        swiped = null; expanded = null
                                    }
                                },
                                restore = { update(p.copy(deletedAt = 0L)) })
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!bin) GroupTabs(data.groups, group, activity, ::select)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThreadGlassPanel(16.dp, Modifier.weight(1f), horizontalEdgeHighlights = true) {
                        BasicTextField(query, { query = it; swiped = null }, singleLine = true,
                            modifier = Modifier.fillMaxWidth(), cursorBrush = SolidColor(Ink),
                            textStyle = TextStyle(color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp),
                            decorationBox = { input ->
                                Row(Modifier.height(52.dp).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Search, null, Modifier.size(18.dp), Ink)
                                    Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                        if (query.isEmpty()) BodyCaption(if (bin) "Search recycle bin" else "Search secrets")
                                        input()
                                    }
                                    if (query.isNotEmpty()) VaultIconAction(Icons.Outlined.Close, "Clear", background = false) { query = "" }
                                }
                            })
                    }
                    if (!bin) Box {
                        Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                            .then(if (LocalHomeGlass.current) Modifier.dayHomeGlass(16.dp, Paper) else Modifier.background(ActionFill))
                            .appHapticClickable(enabled = !busy) { menu = VaultMenu.ADD }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, "Add", Modifier.size(26.dp), if (LocalHomeGlass.current) Ink else ActionLabel)
                        }
                        ThreadDropdownMenu(menu == VaultMenu.ADD, { menu = null }, Paper, 16.dp) {
                            VaultOption("New pair") {
                                menu = null
                                draft = VaultSecret(UUID.randomUUID().toString(), "", SecretKind.LOGIN,
                                    FieldType.defaults(), groupId = group.orEmpty())
                            }
                            VaultOption("New group", action = ::newGroup)
                        }
                    }
                }
            }
        }
    }
    purge?.let { p ->
        ThreadAlertDialog(onDismissRequest = { purge = null }, containerColor = Paper,
            title = { Text("Delete permanently?", color = Ink) },
            text = { BodyCaption("You won’t be able to restore “${p.name}”.") },
            confirmButton = { TextButton(enabled = !busy, onClick = {
                persist(data.copy(pairs = data.pairs.filterNot { it.id == p.id })) { purge = null }
            }) { Text("Delete permanently", color = RailRed) } },
            dismissButton = { TextButton(onClick = { purge = null }) { Text("Cancel", color = Ink) } })
    }
}

@Composable
internal fun VaultOption(label: String, selected: Boolean = false, action: () -> Unit) {
    DropdownMenuItem(text = { Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp) },
        onClick = action, trailingIcon = { if (selected) Text("✓", color = Ink, fontSize = 18.sp) })
}

@Composable
internal fun VaultSwitch(label: String, checked: Boolean, toggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f), color = Ink, fontSize = 14.sp, fontFamily = ManropeFamily)
        Switch(checked, toggle, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun SortPopup(options: ViewOptions, activity: () -> Unit, dismiss: () -> Unit, apply: (ViewOptions) -> Unit) {
    var state by remember { mutableStateOf(options) }
    ThreadDropdownMenu(true, dismiss, Paper, 16.dp, modifier = Modifier.width(284.dp).vaultInteraction(activity)) {
        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VaultChoice(activity, "Sort by", listOf("Default", "Title A–Z", "Title Z–A", "Newest first"), state.order) {
                state = state.copy(order = it)
            }
            BodyCaption("Favorites stay first in each list.")
            VaultChoice(activity, "Show", filters, state.filter) { state = state.copy(filter = it) }
            VaultChoice(activity, "Group by", listOf("None", "Group name", "Pair icon", "First letter of title"), state.group) {
                state = state.copy(group = it, collapsed = it != 0 && state.collapsed)
            }
            if (state.group != 0) VaultSwitch("Collapse by default", state.collapsed) { state = state.copy(collapsed = it) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VaultAction("Reset", modifier = Modifier.weight(1f)) { apply(ViewOptions()) }
                VaultAction("Apply", filled = true, modifier = Modifier.weight(1f)) { apply(state) }
            }
        }
    }
}

@Composable
private fun VaultChoice(activity: () -> Unit, label: String, choices: List<String>, index: Int, choose: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    Box(Modifier.onSizeChanged { width = it.width }) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
            .appHapticClickable { open = true }.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Muted, fontSize = 13.sp)
            Text(choices[index], Modifier.weight(1f).padding(horizontal = 8.dp), color = Ink,
                textAlign = androidx.compose.ui.text.style.TextAlign.End, fontSize = 14.sp)
            Icon(Icons.Outlined.ExpandMore, null, Modifier.size(18.dp), Ink)
        }
        val menuWidth = with(LocalDensity.current) { width.toDp() }
        ThreadDropdownMenu(open, { open = false }, Paper, 16.dp, modifier = Modifier.width(menuWidth).vaultInteraction(activity)) {
            choices.forEachIndexed { i, option -> VaultOption(option, i == index) { open = false; choose(i) } }
        }
    }
}

@Composable
private fun GroupTabs(groups: List<SecretGroup>, selected: String?, activity: () -> Unit, choose: (String?) -> Unit) {
    var more by remember { mutableStateOf(false) }
    val extras = groups.drop(3) + SecretGroup("", "Ungrouped", "", 0)
    val extra = extras.find { it.id == selected }
    ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            (listOf<SecretGroup?>(null) + groups.take(3)).forEach { g ->
                val active = selected == g?.id
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(HomeControlRadius))
                    .appHapticClickable { choose(g?.id) }, contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxWidth().height(40.dp).then(if (active)
                        Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill) else Modifier),
                        contentAlignment = Alignment.Center) {
                        Text(g?.name ?: "All", color = if (active) ActionLabel else Ink, fontFamily = ManropeFamily,
                            fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Box {
                Row(Modifier.width(if (extra == null) 48.dp else 88.dp).height(48.dp)
                    .clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { more = true }
                    .padding(vertical = 4.dp).then(if (extra != null)
                        Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill) else Modifier)
                    .padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center) {
                    if (extra != null) Text(extra.name, Modifier.weight(1f), color = ActionLabel, fontSize = 11.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Outlined.MoreHoriz, "More groups", Modifier.size(16.dp), if (extra == null) Ink else ActionLabel)
                }
                ThreadDropdownMenu(more, { more = false }, Paper, 16.dp, modifier = Modifier.vaultInteraction(activity)) {
                    extras.forEach { g -> VaultGroupOption(g, selected == g.id) {
                        more = false; choose(g.id)
                    } }
                }
            }
        }
    }
}

@Composable
internal fun VaultGroupOption(g: SecretGroup, selected: Boolean = false, choose: () -> Unit) {
    DropdownMenuItem(onClick = choose,
        text = { Text(g.name, color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp) },
        leadingIcon = { if (g.id.isNotEmpty()) GroupBadge(g, true) },
        trailingIcon = { if (selected) Text("✓", color = Ink) })
}

@Composable
internal fun GroupBadge(g: SecretGroup, iconOnly: Boolean = false) {
    val tint = groupColors.getOrElse(g.color) { groupColors.first() }
    val light = tint.luminance() > 0.39f
    val fill = androidx.compose.ui.graphics.lerp(if (light) Color(0xff162535) else Color.White, tint, 0.14f)
    Row(Modifier.widthIn(max = 110.dp).background(fill, RoundedCornerShape(8.dp))
        .padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (iconOnly || g.symbol.isNotEmpty()) Text(g.symbol.ifEmpty { "◇" }, Modifier.symbolTint(tint),
            color = tint, fontSize = if (iconOnly) 15.sp else 12.sp, maxLines = 1)
        if (!iconOnly) Text(g.name, color = if (light) Color.White else androidx.compose.ui.graphics.lerp(tint, Color.Black, .25f),
            fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SecretCard(
    p: VaultSecret, first: Boolean, last: Boolean, group: SecretGroup?, expanded: Boolean, swiped: Boolean, show: Boolean, busy: Boolean,
    copy: (String, String) -> Unit, openSite: (Uri) -> Unit,
    expand: () -> Unit, swipe: (Boolean) -> Unit, favorite: () -> Unit, edit: () -> Unit,
    delete: () -> Unit, restore: () -> Unit
) {
    val bin = p.deletedAt != 0L
    val fields = p.fields
    val top = if (first) 16.dp else 0.dp
    val bottom = if (last) 16.dp else 0.dp
    val radius = RoundedCornerShape(top, top, bottom, bottom)
    val distance = with(androidx.compose.ui.platform.LocalDensity.current) { 128.dp.toPx() }
    var drag by remember { mutableStateOf<Float?>(null) }
    val target = drag ?: if (swiped) distance else 0f
    val offset by androidx.compose.animation.core.animateFloatAsState(target,
        animationSpec = if (drag == null) androidx.compose.animation.core.tween(150)
            else androidx.compose.animation.core.snap(), label = "Pair actions")
    val gestures = if (bin) Modifier else Modifier.pointerInput(swiped, busy) {
        if (!busy) detectHorizontalDragGestures(
            onDragStart = { drag = if (swiped) distance else 0f },
            onDragCancel = { drag = null },
            onDragEnd = {
                swipe((drag ?: 0f) > distance * if (swiped) 0.67f else 0.33f)
                drag = null
            }
        ) { change, delta ->
            change.consume()
            drag = ((drag ?: 0f) - delta).coerceIn(0f, distance)
        }
    }.semantics {
        customActions = listOf(CustomAccessibilityAction("Edit") { edit(); true },
            CustomAccessibilityAction("Move to recycle bin") { delete(); true })
    }
    Box(Modifier.fillMaxWidth().clip(radius).then(gestures)) {
        if (offset > 0f) Row(Modifier.matchParentSize()
            .offset { androidx.compose.ui.unit.IntOffset((distance - offset).toInt(), 0) },
            horizontalArrangement = Arrangement.End) {
            listOf(false, true).forEach { remove ->
                val color = if (remove) RailRed else Ink
                Column(Modifier.width(64.dp).fillMaxHeight().background(color.copy(alpha = 0.12f))
                    .appHapticClickable(enabled = swiped && !busy, onClick = if (remove) delete else edit),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(if (remove) Icons.Outlined.Delete else Icons.Outlined.Edit, null, Modifier.size(18.dp), color)
                    Text(if (remove) "Delete" else "Edit", color = color, fontSize = 12.sp)
                }
            }
        }
        // Translate the full face so expanding and wrapping never change during a swipe.
        Box(Modifier.fillMaxWidth().offset { androidx.compose.ui.unit.IntOffset(-offset.toInt(), 0) }
            .clip(radius).dayHomeGlass(16.dp, Tile, shape = radius, horizontalEdgeHighlights = true)) {
            Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp)) {
                if (!first) HorizontalDivider(thickness = 0.5.dp, color = Muted.copy(alpha = 0.2f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                        .appHapticClickable { if (swiped) swipe(false) else expand() },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(p.kind.symbol, p.kind.label, Modifier.size(26.dp).background(Muted.copy(alpha = 0.1f),
                            RoundedCornerShape(8.dp)).padding(4.dp), Ink)
                        Text(p.name, Modifier.weight(1f, fill = false), color = Ink, fontFamily = ManropeFamily,
                            fontSize = 16.sp, maxLines = if (expanded) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis)
                        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            if (expanded) "Collapse" else "Expand", Modifier.size(16.dp), Ink)
                    }
                    if (group != null) GroupBadge(group)
                    if (!bin) {
                        IconButton(onClick = favorite, enabled = !busy) {
                            Icon(if (p.pinned) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                if (p.pinned) "Remove favorite" else "Favorite", Modifier.size(19.dp),
                                ActionFill)
                        }
                    }
                }
                if (expanded) {
                    fields.forEachIndexed { index, field ->
                        val label = p.fieldLabel(index)
                        HorizontalDivider(thickness = 0.5.dp, color = Muted.copy(alpha = 0.20f))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            FieldText(field, label, show, false, Modifier.weight(1f), openSite)
                            if (!bin) VaultIconAction(Icons.Outlined.ContentCopy, "Copy $label") {
                                copy(field.value, label)
                            }
                        }
                    }
                } else if (!bin) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        fields.take(2).forEachIndexed { index, field ->
                            if (index > 0) {
                                VerticalDivider(Modifier.height(24.dp), thickness = 0.5.dp, color = Muted.copy(alpha = 0.25f))
                                Spacer(Modifier.width(8.dp))
                            }
                            val label = p.fieldLabel(index)
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                FieldText(field, label, show, true, Modifier.weight(1f), openSite)
                                VaultIconAction(Icons.Outlined.ContentCopy, "Copy $label") { copy(field.value, label) }
                            }
                        }
                    }
                }
                if (bin) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val days = 30 - (System.currentTimeMillis() - p.deletedAt) / 86_400_000L
                    Text(if (days == 1L) "1 day left" else "$days days left", Modifier.weight(1f), fontSize = 12.sp, color = Muted)
                    TextButton(onClick = restore, enabled = !busy) { Text("Restore", color = Ink) }
                    TextButton(onClick = delete, enabled = !busy) { Text("Delete", color = RailRed) }
                }
            }
        }
    }
}

@Composable
private fun FieldText(
    field: SecretField, label: String, show: Boolean, compact: Boolean,
    modifier: Modifier, openSite: (Uri) -> Unit
) {
    val uri = remember(field.type, field.value) {
        val input = field.value.trim()
        when (field.type) {
            FieldType.WEBSITE -> safeWebsite(input)
            FieldType.EMAIL, FieldType.USERNAME -> if (android.util.Patterns.EMAIL_ADDRESS.matcher(input).matches())
                Uri.fromParts("mailto", input, null) else null
            FieldType.CONTACT -> Uri.fromParts("tel", input, null)
            else -> null
        }
    }
    Column(modifier.then(if (uri == null) Modifier else Modifier.heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp)).appHapticClickable { openSite(uri) }).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Center) {
        if (!compact) Caption(label.uppercase())
        val text = when {
            field.type.sensitive && !show -> "••••••••"
            uri != null -> "${field.displayName.ifBlank { field.value }} ↗"
            else -> field.value
        }
        Text(text, color = if (uri != null) Accent else Ink, fontSize = if (compact) 13.sp else 14.sp,
            fontFamily = if (field.type == FieldType.NOTES) ManropeFamily else PlexMonoFamily,
            maxLines = if (compact) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis,
            textDecoration = if (uri == null) null else androidx.compose.ui.text.style.TextDecoration.Underline)
        if (!compact && field.displayName.isNotBlank()) {
            Text(field.value, color = Muted, fontSize = 12.sp, fontFamily = PlexMonoFamily)
        }
    }
}
