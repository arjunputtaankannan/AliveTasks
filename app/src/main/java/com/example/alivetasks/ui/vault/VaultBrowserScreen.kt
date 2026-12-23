package com.example.alivetasks.ui.vault
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import android.net.Uri
import android.os.Build
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.outlined.AddToHomeScreen
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.delay
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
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

// Map luminance to the group hue so emoji retain eyes, outlines and highlights.
internal fun Modifier.symbolTint(tint: Color?) = drawWithContent {
    val canvas = drawContext.canvas
    val matrix = ColorMatrix()
    matrix.setToSaturation(0f)
    if (tint != null) {
        for (row in 0..2) {
            val component = when (row) { 0 -> tint.red; 1 -> tint.green; else -> tint.blue }
            for (col in 0..2) matrix[row, col] *= .38f + .75f * component
        }
    }
    canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply {
        colorFilter = ColorFilter.colorMatrix(matrix)
    })
    drawContent()
    canvas.restore()
}


private enum class VaultView(val label: String) {
    CARDS("Cards"), TABLE("Table"), NOTES("Notes")
}

private enum class VaultMenu { SETTINGS, ADD, GROUPS, MORE, SORT }
private val filters = listOf("All pairs", "Favorites only", "Has website", "Has notes", "Key only", "Value only") +
    SecretKind.entries.map { it.label }

internal data class ViewOptions(val order: Int = 0, val filter: Int = 0, val group: Int = 0, val collapsed: Boolean = false,
    val column: VaultColumn? = null
) {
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

internal class VaultBrowseState {
    val options = mutableStateOf(ViewOptions())
    val query = mutableStateOf("")
    val expanded = mutableStateOf<String?>(null)
    val bin = mutableStateOf(false)
    val list = androidx.compose.foundation.lazy.LazyListState()
    val binList = androidx.compose.foundation.lazy.LazyListState()
    val horizontal = androidx.compose.foundation.ScrollState(0)
    var group: MutableState<String?>? = null
}

@Composable
internal fun VaultBrowser(
    data: VaultContents, browse: VaultBrowseState, busy: Boolean, show: Boolean, error: String?,
    persist: (VaultContents, () -> Unit) -> Unit, copy: (String, String, String?) -> Unit,
    feedbackHost: SnackbarHostState, activity: () -> Unit, onEditing: (Boolean) -> Unit,
    back: () -> Unit, lock: () -> Unit, toggleVisibility: (Boolean) -> Unit,
    unlockSettings: () -> Unit, shortcut: (() -> Unit)?, export: () -> Unit, backup: () -> Unit, restoreBackup: () -> Unit, openSite: (Uri) -> Unit
) {
    val autofillContext = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = LocalContext.current.getSharedPreferences("vault_display", Context.MODE_PRIVATE)
    var columnOrder by remember {
        mutableStateOf(prefs.getString("vault_column_order", "").orEmpty().split('|').filter { it.isNotEmpty() })
    }
    var library by remember { mutableStateOf(prefs.getBoolean("show_library", false)) }
    var view by remember {
        val saved = prefs.getString("vault_view", null)
        mutableStateOf(VaultView.entries.firstOrNull { it.name == saved }
            ?: if (prefs.getBoolean("table_view", false)) VaultView.TABLE else VaultView.CARDS)
    }
    var menu by remember { mutableStateOf<VaultMenu?>(null) }
    var options by browse.options
    var query by browse.query
    var bin by browse.bin
    var expanded by browse.expanded
    var swiped by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf<VaultSecret?>(null) }
    var groupDraft by remember { mutableStateOf<SecretGroup?>(null) }
    var purge by remember { mutableStateOf<VaultSecret?>(null) }
    val groups = remember(data.groups) { data.groups.associateBy { it.id } }
    val groupTabs = remember(data.groups, data.tabOrder) {
        val tabs = (listOf(allView) + data.groups + ungroupedView).associateBy { it.id }
        (data.tabOrder + tabs.keys).distinct().mapNotNull { tabs[it] }
    }
    val defaultGroup = if (data.groups.isEmpty() || options.group == 1) null else groupTabs.first().selectionId
    var group by (browse.group ?: mutableStateOf(defaultGroup).also { browse.group = it })
    var folds by remember(group, options, query, bin) { mutableStateOf(emptySet<String>()) }
    val deleted = data.pairs.count { it.deletedAt != 0L }
    fun select(id: String?) {
        group = if (options.group == 1) null else id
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
    fun newPair() {
        menu = null
        draft = VaultSecret(UUID.randomUUID().toString(), "", SecretKind.LOGIN,
            FieldType.defaults(), groupId = group.orEmpty())
    }
    fun newGroup() {
        menu = null
        groupDraft = SecretGroup(UUID.randomUUID().toString(), "", "", NO_GROUP_COLOR)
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

    var searchFocused by remember { mutableStateOf(false) }
    val searching = searchFocused && WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val haptic = rememberAppHapticFeedback()
    // Save immediately, but hold the previous sort/filter position during the heart pulse.
    var pulse by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    LaunchedEffect(pulse) {
        if (pulse != null) {
            delay(320)
            pulse = null
        }
    }
    val tableView = view == VaultView.TABLE && !bin
    val tableSort = tableView && options.order in 1..2
    val shown = remember(data, group, query, options, bin, pulse, tableView) {
        val q = query.trim()
        val previous = pulse
        val source = if (previous == null) data.pairs else data.pairs.map {
            if (it.id == previous.first) it.copy(pinned = previous.second) else it
        }
        val pairs = source.filter { p ->
            (if (bin) p.deletedAt != 0L else p.deletedAt == 0L &&
                (group == null || p.groupId == group) && options.matches(p)) &&
                (p.name.contains(q, true) || groups[p.groupId]?.name.orEmpty().contains(q, true) ||
                    p.fields.any { field ->
                        when (field.type) {
                            FieldType.PASSWORD -> field.value.contains(q)
                            FieldType.VALUE -> false
                            FieldType.WEBSITE -> field.matchesWebsite(q)
                            else -> field.displayName.contains(q, true) ||
                                (field.type != FieldType.NOTES && field.value.contains(q, true))
                        }
                    })
        }
        if (bin) return@remember pairs.sortedByDescending { it.deletedAt }
        val sorted = when (options.order) {
            1, 2 -> {
                val column = options.column
                val ascending = if (tableSort) tableComparator() else String.CASE_INSENSITIVE_ORDER
                val direction = if (options.order == 1) ascending else ascending.reversed()
                pairs.map { pair ->
                    val value = if (column == null) pair.name.trim()
                        else column.sortValue(pair, groups[pair.groupId]?.name)
                    pair to value
                }.sortedWith(compareBy(nullsLast(direction)) { it.second }).map { it.first }
            }
            3 -> pairs.asReversed()
            else -> pairs
        }
        if (tableView) sorted else sorted.sortedByDescending { it.pinned }
    }
    val document = view == VaultView.NOTES && !bin
    val buckets = remember(shown, options.group, bin, tableSort) {
        if (bin || options.group == 0) mapOf("" to shown) else shown.groupBy {
            when (options.group) {
                1 -> it.groupId
                2 -> it.kind.label
                else -> it.name.substring(0, it.name.offsetByCodePoints(0, 1)).uppercase()
            }
        }.let { if (options.group == 3 && !tableSort) it.toSortedMap() else it }
    }
    val editing = draft != null || groupDraft != null
    val tableOpen = tableView && !editing
    var manualOrientation by remember(view) { mutableStateOf<Int?>(null) }
    if (tableOpen) {
        val host = LocalContext.current.findVaultActivity()
        // Keep the session in this activity. A real pause still locks the vault.
        DisposableEffect(host) {
            val previous = host?.requestedOrientation
            onDispose {
                if (host != null && previous != null) host.requestedOrientation = previous
            }
        }
        LaunchedEffect(host, manualOrientation) {
            host?.requestedOrientation = manualOrientation ?: ActivityInfo.SCREEN_ORIENTATION_SENSOR
        }
    }
    val wideTable = tableOpen && LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(editing) { onEditing(editing) }
    LaunchedEffect(menu, query, options) { activity() }
    Column(Modifier.fillMaxSize().padding(horizontal = if (wideTable) 8.dp else 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = if (wideTable) 0.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            ThemedBackButton(if (editing) "← CANCEL" else if (bin) "← VAULT" else "← DAY THREAD", ::leave)
            if (wideTable) {
                TableLegend(Modifier.weight(1f).padding(horizontal = 8.dp))
                VaultIconAction(Icons.Outlined.ScreenRotation, "Rotate to portrait") {
                    manualOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (!editing && !bin) {
                Box {
                    CollectionSortButton { menu = VaultMenu.SORT }
                    if (menu == VaultMenu.SORT) SortPopup(options, activity, { menu = null }) {
                        val changedGroupScope = (options.group == 1) != (it.group == 1)
                        options = it
                        if (changedGroupScope) {
                            group = if (it.group == 1 || data.groups.isEmpty()) null else groupTabs.first().selectionId
                        }
                        swiped = null
                        expanded = null
                    }
                }
                Box {
                    VaultIconAction(Icons.Outlined.Settings, "Settings", enabled = !busy) { menu = VaultMenu.SETTINGS }
                    ThreadDropdownMenu(menu == VaultMenu.SETTINGS, { menu = null }, Paper, 16.dp,
                        modifier = Modifier.vaultInteraction(activity)) {
                        Column(Modifier.width(264.dp).padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            VaultSettingRow("View",
                                Icons.AutoMirrored.Outlined.ViewQuilt, compact = true)
                            Box(Modifier.padding(horizontal = 12.dp)) {
                                LibraryTabs(VaultView.entries.map { it.label }, view.label) { label ->
                                    view = VaultView.entries.first { it.label == label }
                                    expanded = null
                                    swiped = null
                                    if (view != VaultView.TABLE && options.column != null) {
                                        options = options.copy(order = 0, column = null)
                                    }
                                    prefs.edit().putString("vault_view", view.name).remove("table_view").apply()
                                }
                            }
                        }
                        VaultSwitch("Show passwords", show, Icons.Outlined.Visibility, toggleVisibility)
                        TasksDivider(Modifier.padding(horizontal = 16.dp))
                        VaultSwitch("Show in Library", library, Icons.Outlined.Layers) {
                            library = it
                            prefs.edit().putBoolean("show_library", it).apply()
                        }
                        if (shortcut != null) VaultOption("Add home shortcut", icon = Icons.AutoMirrored.Outlined.AddToHomeScreen) { menu = null; shortcut() }
                        TasksDivider(Modifier.padding(horizontal = 16.dp))
                        if (wideTable) VaultOption("New pair", icon = Icons.Outlined.Add, action = ::newPair)
                        VaultOption("Manage groups", icon = Icons.Outlined.FolderOpen) { menu = VaultMenu.GROUPS }
                        VaultOption("Recycle bin · $deleted", icon = Icons.Outlined.DeleteOutline) { bin = true; select(group) }
                        if (data.pairs.any { it.deletedAt == 0L }) VaultOption("Export", icon = Icons.Outlined.FileDownload) { menu = null; export() }
                        TasksDivider(Modifier.padding(horizontal = 16.dp))
                        VaultOption("Back up Alive Secrets", icon = Icons.Outlined.FileDownload) { menu = null; backup() }
                        VaultOption("Restore from backup", icon = Icons.Outlined.FileDownload) { menu = null; restoreBackup() }
                        if (Build.VERSION.SDK_INT >= 26) {
                            VaultOption("Android autofill ↗", icon = Icons.Outlined.LockOpen) {
                                menu = null
                                val request = Intent(android.provider.Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE,
                                    Uri.parse("package:${autofillContext.packageName}"))
                                try {
                                    autofillContext.startActivity(request)
                                } catch (_: android.content.ActivityNotFoundException) {
                                    scope.launch { feedbackHost.showSnackbar("Autofill settings are unavailable on this device.") }
                                }
                            }
                            VaultOption("Browser autofill ↗", icon = Icons.Outlined.Language) {
                                menu = null
                                val preferences = Intent(Intent.ACTION_APPLICATION_PREFERENCES)
                                    .addCategory(Intent.CATEGORY_DEFAULT)
                                    .addCategory(Intent.CATEGORY_APP_BROWSER)
                                    .addCategory(Intent.CATEGORY_PREFERENCE)
                                val browsers = autofillContext.packageManager
                                    .queryIntentActivities(preferences, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
                                    .filter { it.activityInfo.exported }
                                    .map { it.activityInfo.packageName }.distinct()
                                val destination = when (browsers.size) {
                                    0 -> null
                                    1 -> preferences.setPackage(browsers.single())
                                    else -> Intent.createChooser(preferences, "Browser autofill settings")
                                }
                                val opened = try {
                                    if (destination != null) autofillContext.startActivity(destination)
                                    destination != null
                                } catch (_: android.content.ActivityNotFoundException) {
                                    false
                                } catch (_: SecurityException) {
                                    false
                                }
                                if (!opened) scope.launch {
                                    feedbackHost.showSnackbar("In Chrome settings, open Autofill and passwords → Autofill settings → Autofill using another service.")
                                }
                            }
                        }
                        if (view == VaultView.TABLE && columnOrder.isNotEmpty()) {
                            VaultOption("Reset column order", icon = Icons.AutoMirrored.Outlined.ViewQuilt) {
                                columnOrder = emptyList()
                                prefs.edit().remove("vault_column_order").apply()
                                menu = null
                            }
                        }
                        VaultOption("Unlock options ↗", icon = Icons.Outlined.LockOpen) { menu = null; unlockSettings() }
                        VaultOption("Lock now", icon = Icons.Outlined.Lock) { menu = null; lock() }
                    }
                    ThreadDropdownMenu(menu == VaultMenu.GROUPS, { menu = null }, Paper, 16.dp,
                        modifier = Modifier.vaultInteraction(activity)) {
                        if (data.groups.isNotEmpty()) VaultGroupOrder(groupTabs, busy,
                            edit = { groupDraft = it; menu = null },
                            reorder = { ordered ->
                                persist(data.copy(
                                    groups = ordered.filterNot { it.isBuiltInView },
                                    tabOrder = ordered.map { it.id }
                                )) {}
                            })
                        VaultOption("+ New group", action = ::newGroup)
                    }
                }
            }
        }
        error?.let { Text(it, color = RailRed) }
        val gd = groupDraft
        val pair = draft
        if (gd != null) {
            GroupEditor(gd, data.groups, busy,
                linkedCount = data.pairs.count { it.groupId == gd.id },
                deleteGroup = {
                    val updated = data.removeGroup(gd.id)
                    persist(updated) {
                        groupDraft = null
                        if (pair?.groupId == gd.id) draft = pair.copy(groupId = "")
                        if (updated.groups.isEmpty()) select(null)
                        else if (group == gd.id) select("")
                    }
                }
            ) { updated ->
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
            if (!searching && !wideTable) Row(Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { DayThreadHeading(if (bin) "Recycle bin" else "Alive Secrets") }
                Column(horizontalAlignment = Alignment.End) {
                    Text(shown.size.toString(), fontFamily = ManropeFamily, color = Ink, fontSize = 26.sp)
                    Caption(if (shown.size == 1) "PAIR" else "PAIRS")
                }
            }
            if (bin && !searching) BodyCaption("Deleted pairs stay here for 30 days.")
            if (tableOpen && !wideTable && !searching) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TableLegend(Modifier.weight(1f))
                    VaultIconAction(Icons.Outlined.ScreenRotation, "Rotate to landscape") {
                        manualOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                }
            }
            val inTable = tableOpen && shown.isNotEmpty()
            val columns = remember(inTable, shown, group, options.group, data.groups, columnOrder) {
                if (inTable) vaultColumns(shown, group == null && options.group != 1 && groups.isNotEmpty(), columnOrder)
                else emptyList()
            }
            LaunchedEffect(tableOpen, columns, options.column) {
                val active = options.column
                if (tableOpen && active != null && shown.isNotEmpty()) {
                    val current = columns.find { it.matchesColumn(active) }
                    if (current != active) {
                        options = options.copy(column = current, order = if (current == null) 0 else options.order)
                    }
                }
            }
            val horizontal = browse.horizontal
            key(group, options, bin, query, view) {
                if (inTable) {
                    VaultTableHeader(columns, horizontal, options.order, options.column,
                        reorder = { order ->
                            activity()
                            columnOrder = (order + columnOrder).distinct()
                            prefs.edit().putString("vault_column_order", columnOrder.joinToString("|")).apply()
                        }) { column ->
                        val next = when {
                            column != options.column && column?.matchesColumn(options.column) != true -> 1
                            options.order == 1 -> 2
                            options.order == 2 -> 0
                            else -> 1
                        }
                        options = options.copy(order = next, column = column.takeIf { next != 0 })
                        expanded = null
                        swiped = null
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(Modifier.fillMaxSize(), state = if (bin) browse.binList else browse.list,
                        contentPadding = PaddingValues(bottom = 8.dp)) {
                        if (shown.isEmpty()) item {
                            BodyCaption(when {
                                query.isNotBlank() -> "No matches. Try a different name or website."
                                bin -> "Your recycle bin is empty."
                                options.filter != 0 -> "No matches. Try another filter."
                                wideTable -> "Open Settings and choose New pair to get started."
                                else -> "Tap + to add your first pair."
                            })
                        }
                        buckets.entries.forEachIndexed { sectionIndex, (label, values) ->
                            val grouped = !bin && options.group != 0
                            val collapsed = grouped && ((options.collapsed && query.isBlank()) xor (label in folds))
                            if (grouped) item(key = "header:$label") {
                                val g = if (options.group == 1) groups[label] else null
                                if (document && sectionIndex > 0) {
                                    Spacer(Modifier.height(16.dp))
                                    HorizontalDivider(thickness = 1.dp, color = Ink.copy(alpha = .32f))
                                }
                                Row(Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                                    .appHapticClickable { folds = if (label in folds) folds - label else folds + label },
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (g != null) GroupBadge(g, true)
                                    else if (document && options.group == 1 && label.isEmpty()) {
                                        GroupTabIcon(ungroupedView, Ink)
                                    }
                                    Text(g?.name ?: label.ifEmpty { "Ungrouped" }, Modifier.weight(1f),
                                        color = Ink, fontSize = if (document) 22.sp else 19.sp, fontFamily = ManropeFamily,
                                        fontWeight = if (document) androidx.compose.ui.text.font.FontWeight.SemiBold else null)
                                    Caption(values.size.toString())
                                    Icon(if (collapsed) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess, null, tint = Muted)
                                }
                            }
                            if (!collapsed) itemsIndexed(values, key = { _, pair -> pair.id }) { index, p ->
                                val first = !grouped || index == 0
                                val last = !grouped || index == values.lastIndex
                                if (inTable) {
                                    VaultTableRow(p, columns, horizontal, groups[p.groupId]?.name, show,
                                        expanded == p.id, copy, openSite) {
                                        swiped = null
                                        expanded = if (expanded == p.id) null else p.id
                                    }
                                    if (expanded != p.id) return@itemsIndexed
                                } else if (document && !grouped && index > 0) {
                                    HorizontalDivider(Modifier.padding(vertical = 4.dp),
                                        thickness = .5.dp, color = Muted.copy(alpha = .24f))
                                } else if ((!grouped || document) && index > 0) Spacer(Modifier.height(8.dp))
                                SecretCard(p, first, last, if (group == null && options.group != 1) groups[p.groupId] else null,
                                    expanded == p.id, swiped == p.id, show, busy, copy, openSite,
                                    expand = { expanded = if (expanded == p.id) null else p.id },
                                    swipe = { swiped = if (it) p.id else null },
                                    pulsing = pulse?.first == p.id,
                                    document = document,
                                    plain = document || groups[p.groupId]?.color == NO_GROUP_COLOR,
                                    favorite = {
                                        if (pulse == null) {
                                            haptic()
                                            pulse = p.id to p.pinned
                                            update(p.copy(pinned = !p.pinned))
                                        }
                                    },
                                    edit = { swiped = null; draft = p },
                                    duplicate = {
                                        if (!busy) {
                                            swiped = null
                                            draft = p.copy(
                                                id = UUID.randomUUID().toString(),
                                                name = "${p.name} (copy)",
                                                pinned = false,
                                                fields = p.fields.map { it.copy(editorId = UUID.randomUUID().toString()) }
                                            )
                                        }
                                    },
                                    delete = {
                                        if (bin) purge = p else update(p.copy(deletedAt = System.currentTimeMillis())) {
                                            swiped = null; expanded = null
                                        }
                                    },
                                    restore = {
                                        update(p.copy(deletedAt = 0L)) {
                                            expanded = null
                                            scope.launch {
                                                feedbackHost.currentSnackbarData?.dismiss()
                                                feedbackHost.showSnackbar("Entry restored to Alive Secrets",
                                                    duration = SnackbarDuration.Short)
                                            }
                                        }
                                    })
                            }
                        }
                    }
                    ThreadFeedbackHost(feedbackHost, Modifier.align(Alignment.BottomCenter))
                }
            }
            if (!wideTable) VaultBottomControls {
                if (data.groups.isNotEmpty() && !bin && !searching && options.group != 1) {
                    GroupTabs(groupTabs, group, activity, ::select)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaultSearchBar(query, { query = it; swiped = null }, Modifier.weight(1f),
                        placeholder = if (bin) "Search recycle bin" else "Search secrets",
                        onFocusChange = { searchFocused = it })
                    if (!bin && !searching) Box {
                        Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                            .then(if (LocalHomeGlass.current) Modifier.dayHomeGlass(16.dp, Paper) else Modifier.background(ActionFill))
                            .appHapticClickable(enabled = !busy) { menu = VaultMenu.ADD }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, "Add", Modifier.size(26.dp), if (LocalHomeGlass.current) Ink else ActionLabel)
                        }
                        ThreadDropdownMenu(menu == VaultMenu.ADD, { menu = null }, Paper, 16.dp) {
                            VaultOption("New pair", action = ::newPair)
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
                persist(data.copy(pairs = data.pairs.filterNot { it.id == p.id })) { purge = null; expanded = null }
            }) { Text("Delete permanently", color = RailRed) } },
            dismissButton = { TextButton(onClick = { purge = null }) { Text("Cancel", color = Ink) } })
    }
}

@Composable
private fun VaultSettingRow(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = if (compact) 24.dp else 48.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = Ink)
        }
        Text(label, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily,
            fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp)
        trailing()
    }
}

@Composable
internal fun VaultOption(label: String, selected: Boolean = false, icon: ImageVector? = null, action: () -> Unit) {
    if (icon != null) {
        VaultSettingRow(label, icon, Modifier.clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClick = action))
    } else {
        DropdownMenuItem(text = { Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp) },
            onClick = action, trailingIcon = { if (selected) Text("✓", color = Ink, fontSize = 18.sp) })
    }
}

@Composable
internal fun VaultSwitch(label: String, checked: Boolean, icon: ImageVector? = null, toggle: (Boolean) -> Unit) {
    if (icon != null) {
        VaultSettingRow(label, icon) {
            Switch(checked, toggle, colors = appSwitchColors(), modifier = Modifier.semantics { contentDescription = label })
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, Modifier.weight(1f), color = Ink, fontSize = 14.sp, fontFamily = ManropeFamily)
            Switch(checked, toggle, colors = appSwitchColors(), modifier = Modifier.semantics { contentDescription = label })
        }
    }
}

@Composable
private fun SortPopup(options: ViewOptions, activity: () -> Unit, dismiss: () -> Unit, apply: (ViewOptions) -> Unit) {
    var page by remember { mutableStateOf("View") }
    val sorts = listOf("Default", "Title A–Z", "Title Z–A", "Newest first")
    val groups = listOf("None", "Group name", "Pair icon", "First letter of title")
    ThreadDropdownMenu(true, dismiss, Paper, 16.dp, modifier = Modifier.width(244.dp).vaultInteraction(activity)) {
        if (page == "View") {
            TasksMenuHeading("Sort")
            TasksMenuLink(options.column?.let { it.label + if (options.order == 1) " ↑" else " ↓" } ?: sorts[options.order]) { page = "Sort" }
            TasksMenuHeading("Group by", divider = true)
            TasksMenuLink(groups[options.group]) { page = "Group by" }
            TasksMenuHeading("Filters", divider = true)
            TasksMenuLink("Show", filters[options.filter]) { page = "Show" }
            if (options != ViewOptions()) {
                TaskViewMenuOption("Reset view") { apply(ViewOptions()); dismiss() }
            }
        } else {
            CollectionMenuBack(page) { page = "View" }
            val (choices, selected) = when (page) {
                "Sort" -> sorts to (if (options.column == null) options.order else -1)
                "Group by" -> groups to options.group
                else -> filters to options.filter
            }
            choices.forEachIndexed { index, label ->
                TaskViewMenuOption(label, selected = selected == index) {
                    apply(when (page) {
                        "Sort" -> options.copy(order = index, column = null)
                        "Group by" -> options.copy(group = index)
                        else -> options.copy(filter = index)
                    })
                    dismiss()
                }
            }
            if (page == "Group by") {
                TasksDivider(Modifier.padding(horizontal = 16.dp))
                CollectionCollapseOption(options.collapsed) {
                    apply(options.copy(collapsed = !options.collapsed))
                }
            }
        }
    }
}

private val allView = SecretGroup("view:all", "All", "", NO_GROUP_COLOR)
private val ungroupedView = SecretGroup("", "Ungrouped", "", NO_GROUP_COLOR)

@Composable
internal fun BuiltInGroupRow(group: SecretGroup) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) { GroupTabIcon(group, Muted) }
        Text(group.name, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
        Text("Built-in", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
    }
}

internal val SecretGroup.isBuiltInView get() = id == allView.id || id == ungroupedView.id
private val SecretGroup.selectionId get() = id.takeUnless { it == allView.id }

@Composable
private fun GroupTabIcon(group: SecretGroup, tint: Color) {
    when {
        group.id == allView.id -> Icon(Icons.Outlined.GridView, null, Modifier.size(16.dp), tint)
        group.id.isEmpty() -> Icon(Icons.Outlined.FolderOff, null, Modifier.size(16.dp), tint)
        group.symbol.isBlank() -> Icon(Icons.Outlined.Folder, null, Modifier.size(16.dp), tint)
        else -> Text(group.symbol, Modifier.symbolTint(null).clearAndSetSemantics {},
            color = tint, fontSize = 14.sp, maxLines = 1)
    }
}

@Composable
private fun GroupTabs(groups: List<SecretGroup>, selected: String?, activity: () -> Unit, choose: (String?) -> Unit) {
    var more by remember { mutableStateOf(false) }
    val visibleGroups = groups.take(3)
    val extras = groups.drop(visibleGroups.size)
    val extra = extras.find { it.selectionId == selected }
    ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            visibleGroups.forEach { g ->
                val active = selected == g.selectionId
                val width = when {
                    extra != null -> Modifier.width(48.dp)
                    g.id == allView.id -> Modifier.width(60.dp)
                    else -> Modifier.weight(1f)
                }
                Box(width.height(48.dp).clip(RoundedCornerShape(HomeControlRadius))
                    .semantics {
                        this.selected = active
                        if (extra != null) contentDescription = g.name
                    }
                    .appHapticClickable(role = Role.RadioButton) { choose(g.selectionId) },
                    contentAlignment = Alignment.Center) {
                    Row(Modifier.fillMaxWidth().height(40.dp).then(if (active)
                        Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill) else Modifier)
                        .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                        val foreground = if (active) ActionLabel else Ink
                        GroupTabIcon(g, foreground)
                        if (extra == null) Text(g.name, Modifier.weight(1f, fill = false), color = foreground,
                            fontFamily = ManropeFamily, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (extras.isNotEmpty()) Box(if (extra == null) Modifier.width(48.dp) else Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth().height(48.dp)
                    .clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { more = true }
                    .padding(vertical = 4.dp).then(if (extra != null)
                        Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill) else Modifier)
                    .padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                    if (extra != null) {
                        GroupTabIcon(extra, ActionLabel)
                        Text(extra.name, Modifier.weight(1f, fill = false), color = ActionLabel,
                            fontFamily = ManropeFamily, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Outlined.MoreHoriz, "More groups", Modifier.size(16.dp), if (extra == null) Ink else ActionLabel)
                }
                ThreadDropdownMenu(more, { more = false }, Paper, 16.dp, modifier = Modifier.vaultInteraction(activity)) {
                    extras.forEach { g ->
                        DropdownMenuItem(
                            text = { Text(g.name, color = Ink, fontFamily = ManropeFamily) },
                            leadingIcon = { GroupTabIcon(g, Ink) },
                            trailingIcon = { if (selected == g.selectionId) CompletionTick(Ink) },
                            onClick = rememberAppHapticAction { more = false; choose(g.selectionId) }
                        )
                    }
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
    val color = groupColors.getOrNull(g.color)
    val tint = color ?: Muted
    val light = tint.luminance() > 0.39f
    val fill = androidx.compose.ui.graphics.lerp(if (light) Color(0xff162535) else Color.White, tint, 0.14f)
    Row(Modifier.widthIn(max = 110.dp).background(if (color == null) Color.Transparent else fill, RoundedCornerShape(8.dp))
        .padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (iconOnly || g.symbol.isNotEmpty()) Text(g.symbol.ifEmpty { "◇" }, Modifier.symbolTint(color),
            color = tint, fontSize = if (iconOnly) 15.sp else 12.sp, maxLines = 1)
        if (!iconOnly) Text(g.name, color = if (color == null) Muted else if (light) Color.White else androidx.compose.ui.graphics.lerp(tint, Color.Black, .25f),
            fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PairIcon(p: VaultSecret) {
    Icon(p.kind.symbol, p.kind.label, Modifier.size(26.dp).background(Muted.copy(alpha = 0.1f),
        RoundedCornerShape(8.dp)).padding(4.dp), Ink)
}

@Composable
private fun VaultHeart(pinned: Boolean, pulsing: Boolean, busy: Boolean, favorite: () -> Unit) {
    val liked = pinned xor pulsing
    val scale = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(pulsing) {
        if (pulsing) {
            scale.animateTo(1.28f, androidx.compose.animation.core.tween(105))
            scale.animateTo(1f, androidx.compose.animation.core.tween(160))
        } else scale.snapTo(1f)
    }
    IconButton(onClick = favorite, enabled = !busy && !pulsing) {
        Icon(if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            if (liked) "Remove favorite" else "Favorite", Modifier.size(20.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value },
            ActionFill)
    }
}

@Composable
private fun SecretCard(
    p: VaultSecret, first: Boolean, last: Boolean, group: SecretGroup?, expanded: Boolean, swiped: Boolean, show: Boolean, busy: Boolean,
    copy: (String, String, String?) -> Unit, openSite: (Uri) -> Unit,
    pulsing: Boolean, plain: Boolean, document: Boolean, expand: () -> Unit, swipe: (Boolean) -> Unit, favorite: () -> Unit, edit: () -> Unit,
    duplicate: () -> Unit, delete: () -> Unit, restore: () -> Unit
) {
    val bin = p.deletedAt != 0L
    val fields = p.fields
    val top = if (first) 16.dp else 0.dp
    val bottom = if (last) 16.dp else 0.dp
    val radius = RoundedCornerShape(top, top, bottom, bottom)
    val distance = with(LocalDensity.current) { 208.dp.toPx() }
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
            CustomAccessibilityAction("Duplicate") { duplicate(); true },
            CustomAccessibilityAction("Move to recycle bin") { delete(); true })
    }
    Box(Modifier.fillMaxWidth().clip(radius).then(gestures)) {
        if (offset > 0f) Row(Modifier.matchParentSize()
            .offset { androidx.compose.ui.unit.IntOffset((distance - offset).toInt(), 0) },
            horizontalArrangement = Arrangement.End) {
            listOf(
                Triple("Edit", Icons.Outlined.Edit, edit),
                Triple("Duplicate", Icons.Outlined.ContentCopy, duplicate),
                Triple("Delete", Icons.Outlined.Delete, delete)
            ).forEach { (label, icon, action) ->
                val color = if (label == "Delete") RailRed else Ink
                Column(Modifier.width(if (label == "Duplicate") 80.dp else 64.dp).fillMaxHeight().background(color.copy(alpha = 0.12f))
                    .appHapticClickable(enabled = swiped && !busy, onClick = action),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, null, Modifier.size(18.dp), color)
                    Text(label, color = color, fontSize = 12.sp)
                }
            }
        }
        // Translate the full face so expanding and wrapping never change during a swipe.
        Box(Modifier.fillMaxWidth().offset { androidx.compose.ui.unit.IntOffset(-offset.toInt(), 0) }
            .clip(radius).then(if (plain) Modifier else
                Modifier.dayHomeGlass(16.dp, Tile, shape = radius, horizontalEdgeHighlights = true))) {
            if (document) {
                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PairIcon(p)
                        Text(p.name, Modifier.weight(1f).padding(horizontal = 8.dp), color = Ink,
                            fontFamily = ManropeFamily, fontSize = 18.sp, lineHeight = 24.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                        if (group != null) GroupBadge(group)
                        VaultHeart(p.pinned, pulsing, busy, favorite)
                    }
                    val rows = remember(fields) { documentFieldRows(fields) }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        rows.forEach { indices ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                indices.forEach { index ->
                                    val field = fields[index]
                                    val label = p.fieldLabel(index)
                                    Row(Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                                        FieldText(field, label, show, false, Modifier.weight(1f), openSite)
                                        VaultIconAction(Icons.Outlined.ContentCopy, "Copy $label", background = false) {
                                            copy(field.value, label, p.nextCopyValue(field))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp)) {
                if (!first) HorizontalDivider(thickness = 0.5.dp, color = Muted.copy(alpha = 0.2f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                        .appHapticClickable { if (swiped) swipe(false) else expand() },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PairIcon(p)
                        Text(p.name, Modifier.weight(1f, fill = false), color = Ink, fontFamily = ManropeFamily,
                            fontSize = 16.sp, maxLines = if (expanded) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis)
                        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            if (expanded) "Collapse" else "Expand", Modifier.size(16.dp), Ink)
                    }
                    if (group != null) GroupBadge(group)
                    if (!bin) {
                        VaultHeart(p.pinned, pulsing, busy, favorite)
                    }
                }
                if (expanded) {
                    fields.forEachIndexed { index, field ->
                        val label = p.fieldLabel(index)
                        HorizontalDivider(thickness = 0.5.dp, color = Muted.copy(alpha = 0.20f))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            FieldText(field, label, show, false, Modifier.weight(1f), openSite)
                            if (!bin) VaultIconAction(Icons.Outlined.ContentCopy, "Copy $label") {
                                copy(field.value, label, p.nextCopyValue(field))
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
                                VaultIconAction(Icons.Outlined.ContentCopy, "Copy $label") { copy(field.value, label, p.nextCopyValue(field)) }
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
    val uri = remember(field.type, field.value) { field.linkUri() }
    Column(modifier.then(if (uri == null) Modifier else Modifier.heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp)).appHapticClickable { openSite(uri) }).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Center) {
        if (!compact) Caption(label.uppercase())
        val text = field.displayText(show, uri)
        Text(text, color = if (uri != null) Accent else Ink, fontSize = if (compact) 13.sp else 14.sp,
            fontFamily = if (field.type == FieldType.NOTES) ManropeFamily else PlexMonoFamily,
            maxLines = if (compact) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis,
            textDecoration = if (uri == null) null else androidx.compose.ui.text.style.TextDecoration.Underline)
        if (!compact && field.displayName.isNotBlank() && (!field.type.sensitive || show)) {
            Text(field.value, color = Muted, fontSize = 12.sp, fontFamily = PlexMonoFamily)
        }
    }
}

private fun documentFieldRows(fields: List<SecretField>): List<List<Int>> {
    val byType = fields.indices.groupBy { fields[it].type }
    val partners = mutableMapOf<Int, Int>()
    for (type in listOf(FieldType.KEY, FieldType.USERNAME)) {
        val valueType = type.pairedValueType() ?: continue
        byType[type].orEmpty().zip(byType[valueType].orEmpty()).forEach { (key, value) ->
            if (fields[key].value.isNotBlank() && fields[value].value.isNotBlank()) {
                partners[key] = value
                partners[value] = key
            }
        }
    }
    return fields.indices.mapNotNull { index ->
        val partner = partners[index]
        when {
            fields[index].value.isBlank() -> null
            partner == null -> listOf(index)
            partner < index -> null
            fields[index].type.identifier -> listOf(index, partner)
            else -> listOf(partner, index)
        }
    }
}

@Composable
internal fun VaultBottomControls(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
internal fun VaultSearchBar(
    query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier,
    placeholder: String = "Search secrets", onFocusChange: (Boolean) -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    var searchFocused by remember { mutableStateOf(false) }
    ThreadGlassPanel(16.dp, modifier, horizontalEdgeHighlights = true) {
        BasicTextField(query, onQueryChange, singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { searchFocused = it.isFocused; onFocusChange(it.isFocused) },
            keyboardOptions = KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                autoCorrectEnabled = false, imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            cursorBrush = SolidColor(Ink),
            textStyle = TextStyle(color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp),
            decorationBox = { input ->
                Row(Modifier.height(52.dp).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Search, null, Modifier.size(18.dp), Ink)
                    Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        if (query.isEmpty()) BodyCaption(placeholder)
                        input()
                    }
                    if (searchFocused || query.isNotEmpty()) {
                        VaultIconAction(Icons.Outlined.Close, "Close search", background = false) {
                            onQueryChange("")
                            focusManager.clearFocus()
                        }
                    }
                }
            })
    }
}
