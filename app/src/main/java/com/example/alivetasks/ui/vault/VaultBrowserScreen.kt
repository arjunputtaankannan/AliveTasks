package com.example.alivetasks.ui.vault
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.popups.FloatingQuickAdd
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.search.ThreadSearchMatch
import androidx.compose.foundation.lazy.rememberLazyListState
import android.net.Uri
import android.os.Build
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import android.content.Intent
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.automirrored.outlined.AddToHomeScreen
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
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
    SecretKind.WEBSITE -> ModernIcons.Globe
    SecretKind.SECURITY -> Icons.Outlined.Shield
    SecretKind.CUSTOM -> Icons.Outlined.Tag
    SecretKind.PHONE -> ModernIcons.Phone
}

private val groupColors = listOf(0xff236c62, 0xff684f99, 0xff94541c, 0xff325d97,
    0xffa14361, 0xff4c636b, 0xff8f4635,
    0xffdc3037, 0xfff47719, 0xffffca28, 0xff91c83e, 0xff36a357, 0xff009688, 0xff16bad1,
    0xff57b8ff, 0xff2764db, 0xff3946ab, 0xff8a46cc, 0xffcc3ac5, 0xffef689c, 0xff805548,
    0xff172a44, 0xff80858d, 0xff151618, 0xffffffff
).map { Color(it) }

private val groupColorNames = listOf("Forest", "Lavender", "Ochre", "Denim", "Rose", "Slate", "Brick",
    "Red", "Orange", "Yellow", "Lime", "Green", "Teal", "Cyan", "Sky", "Blue", "Indigo",
    "Purple", "Magenta", "Pink", "Brown", "Navy", "Gray", "Black", "White")

internal val secretGroupPalette = groupColorNames.zip(groupColors.map { it.rgbHex() })

internal val SecretGroup.displayColorHex: String?
    get() = colorHex ?: secretGroupPalette.getOrNull(color)?.second

// Map luminance to the group hue so emoji retain eyes, outlines and highlights.
internal fun Modifier.symbolTint(tint: Color?) = drawWithContent {
    if (tint == null) {
        drawContent()
        return@drawWithContent
    }
    val canvas = drawContext.canvas
    val matrix = ColorMatrix()
    matrix.setToSaturation(0f)
    for (row in 0..2) {
        val component = when (row) { 0 -> tint.red; 1 -> tint.green; else -> tint.blue }
        for (col in 0..2) matrix[row, col] *= .38f + .75f * component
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

private enum class VaultMenu { MORE, SORT }
private val filters = listOf("All pairs", "Favorites only", "Has website", "Has notes", "Key only", "Value only") +
    SecretKind.entries.map { it.label }
private val vaultSorts = listOf("Default", "Title A–Z", "Title Z–A", "Newest first")
private val vaultGroups = listOf("None", "Group name", "Pair icon", "First letter of title")
private const val SavedVaultView = "saved_sort_filter_view"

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

private data class SavedVaultBrowseView(val options: ViewOptions, val groupId: String)

private fun encodeVaultView(options: ViewOptions, groupId: String): String {
    val saved = JSONObject()
        .put("order", options.order)
        .put("filter", options.filter)
        .put("group", options.group)
        .put("collapsed", options.collapsed)
        .put("tab", groupId)
    options.column?.let { column ->
        saved.put("column", JSONObject()
            .put("label", column.label)
            .put("type", column.type?.name.orEmpty())
            .put("index", column.index)
            .put("width", column.width.value.toDouble()))
    }
    return saved.toString()
}

private fun decodeVaultView(value: String): SavedVaultBrowseView? {
    val savedView = runCatching { JSONObject(value) }.getOrNull() ?: return null
    val savedColumn = savedView.optJSONObject("column")?.let { column ->
        val label = column.optString("label")
        val typeName = column.optString("type")
        val type = FieldType.entries.firstOrNull { it.name == typeName }
        if (label.isBlank() || (typeName.isNotEmpty() && type == null)) null
        else VaultColumn(label, type, column.optInt("index"), column.optDouble("width", 0.0).toFloat().dp)
    }
    return SavedVaultBrowseView(
        ViewOptions(
            order = savedView.optInt("order").takeIf { it in vaultSorts.indices } ?: 0,
            filter = savedView.optInt("filter").takeIf { it in filters.indices } ?: 0,
            group = savedView.optInt("group").takeIf { it in vaultGroups.indices } ?: 0,
            collapsed = savedView.optBoolean("collapsed"),
            column = savedColumn
        ),
        savedView.optString("tab", allView.id)
    )
}

internal class VaultBrowseState(prefs: SharedPreferences) {
    val savedViews = SavedViewSlots(prefs, SavedVaultView)
    private val savedView = savedViews.entries.values.firstNotNullOfOrNull { decodeVaultView(it.value) }
    val options = mutableStateOf(savedView?.options ?: ViewOptions())
    val savedGroupId = savedView?.groupId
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
    back: () -> Unit, logOut: () -> Unit, toggleVisibility: (Boolean) -> Unit,
    unlockSettings: () -> Unit, shortcut: (() -> Unit)?, export: () -> Unit, backup: () -> Unit, restoreBackup: () -> Unit, openSite: (Uri) -> Unit,
    initialCreation: VaultCreationAction? = null, onCreationOpened: () -> Unit = {},
    openLibrary: (() -> Unit)? = null
) {
    val autofillContext = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = LocalContext.current.getSharedPreferences("vault_display", Context.MODE_PRIVATE)
    var columnOrder by remember {
        mutableStateOf(prefs.getString("vault_column_order", "").orEmpty().split('|').filter { it.isNotEmpty() })
    }
    val library = rememberVaultDisplayPreference(ShowVaultInLibrary)
    val showInHomeSearch = rememberVaultDisplayPreference(ShowSecretsInHomeSearch)
    var view by remember {
        val saved = prefs.getString("vault_view", null)
        mutableStateOf(VaultView.entries.firstOrNull { it.name == saved }
            ?: if (prefs.getBoolean("table_view", false)) VaultView.TABLE else VaultView.CARDS)
    }
    var menu by remember { mutableStateOf<VaultMenu?>(null) }
    var pendingView by remember { mutableStateOf<String?>(null) }
    var options by browse.options
    var quickAddExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf<String?>(null) }
    var selectedSearchResult by remember { mutableStateOf<String?>(null) }
    val searchScroll = rememberLazyListState()
    var bin by browse.bin
    var expanded by browse.expanded
    var settingsOpen by remember { mutableStateOf(false) }
    var managingGroups by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<VaultSecret?>(null) }
    var newPairDraft by remember { mutableStateOf<VaultSecret?>(null) }
    var groupDraft by remember { mutableStateOf<SecretGroup?>(null) }
    var groupToDelete by remember { mutableStateOf<SecretGroup?>(null) }
    var purge by remember { mutableStateOf<VaultSecret?>(null) }
    val groups = remember(data.groups) { data.groups.associateBy { it.id } }
    val groupTabs = remember(data.groups, data.tabOrder) {
        val tabs = (listOf(allView) + data.groups + ungroupedView).associateBy { it.id }
        (data.tabOrder + tabs.keys).distinct().mapNotNull { tabs[it] }
    }
    val defaultGroup = when {
        browse.savedGroupId != null -> groupTabs.firstOrNull { it.id == browse.savedGroupId }?.selectionId
        options.group == 1 || data.groups.isEmpty() -> null
        else -> groupTabs.first().selectionId
    }
    var group by remember(browse) { browse.group ?: mutableStateOf(defaultGroup).also { browse.group = it } }
    var folds by remember(group, options, bin) { mutableStateOf(emptySet<String>()) }
    val deleted = data.pairs.count { it.deletedAt != 0L }
    fun select(id: String?) {
        group = id
        searchQuery = null
        quickAddExpanded = false
        expanded = null
        menu = null
    }
    fun clearView() {
        options = ViewOptions()
        select(null)
    }
    fun update(p: VaultSecret, done: () -> Unit = {}) {
        val pairs = if (data.pairs.any { it.id == p.id }) data.pairs.map { if (it.id == p.id) p else it }
            else data.pairs + p
        persist(data.copy(pairs = pairs), done)
    }
    fun newPair() {
        menu = null
        quickAddExpanded = false
        searchQuery = null
        newPairDraft = VaultSecret(UUID.randomUUID().toString(), "", SecretKind.LOGIN,
            listOf(SecretField(FieldType.USERNAME), SecretField(FieldType.PASSWORD)), groupId = group.orEmpty())
    }
    fun newGroup() {
        menu = null
        quickAddExpanded = false
        searchQuery = null
        groupDraft = SecretGroup(UUID.randomUUID().toString(), "", "", NO_GROUP_COLOR)
    }
    fun startCreation(action: VaultCreationAction) {
        when (action) {
            VaultCreationAction.PAIR -> newPair()
            VaultCreationAction.GROUP -> newGroup()
        }
    }
    LaunchedEffect(initialCreation, busy) {
        if (initialCreation != null && !busy) {
            startCreation(initialCreation)
            onCreationOpened()
        }
    }
    fun leave() {
        if (busy) return
        when {
            groupDraft != null -> groupDraft = null
            newPairDraft != null -> newPairDraft = null
            draft != null -> draft = null
            managingGroups -> managingGroups = false
            settingsOpen -> settingsOpen = false
            bin -> { bin = false; select(group) }
            else -> back()
        }
    }
    BackHandler { leave() }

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
    fun pairsForGroup(groupId: String?): List<VaultSecret> {
        val previous = pulse
        val source = if (previous == null) data.pairs else data.pairs.map {
            if (it.id == previous.first) it.copy(pinned = previous.second) else it
        }
        val pairs = source.filter { p ->
            (if (bin) p.deletedAt != 0L else p.deletedAt == 0L &&
                (groupId == null || p.groupId == groupId) && options.matches(p))
        }
        if (bin) return pairs.sortedByDescending { it.deletedAt }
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
        return if (tableView) sorted else sorted.sortedByDescending { it.pinned }
    }
    val shown = remember(data, group, options, bin, pulse, tableView) { pairsForGroup(group) }
    val document = view == VaultView.NOTES && !bin
    fun bucketPairs(shown: List<VaultSecret>): Map<String, List<VaultSecret>> {
        return if (bin || options.group == 0) mapOf("" to shown) else shown.groupBy {
            when (options.group) {
                1 -> it.groupId
                2 -> it.kind.label
                else -> it.name.substring(0, it.name.offsetByCodePoints(0, 1)).uppercase()
            }
        }.let { if (options.group == 3 && !tableSort) it.toSortedMap() else it }
    }
    val buckets = remember(shown, options.group, bin, tableSort) { bucketPairs(shown) }
    val editing = draft != null
    val tableOpen = tableView && !editing && !settingsOpen && !managingGroups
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
    val showGroupTabs = data.groups.isNotEmpty() && !bin && options.group != 1
    val tabs = if (showGroupTabs) groupTabs.map { g ->
        FloatingViewTab(g.id, g.name) { tint, selected -> GroupTabIcon(g, tint, selected) }
    } else emptyList()
    val selectView: (String) -> Unit = { selected ->
        activity()
        groupTabs.firstOrNull { it.id == selected }?.let { select(it.selectionId) }
    }
    val groupSwipeHandle = remember { SwipePageHandle() }
    val groupPage = group ?: allView.id
    val groupPageIndex = tabs.indexOfFirst { it.id == groupPage }
    val swipeGroups = !settingsOpen && !quickAddExpanded && groupDraft == null && newPairDraft == null && !editing && !busy && !tableOpen && groupPageIndex >= 0
    val editorOpen = editing || groupDraft != null || newPairDraft != null
    LaunchedEffect(editorOpen) { onEditing(editorOpen) }
    LaunchedEffect(menu, searchQuery, options) { activity() }
    pendingView?.let { value ->
        SavedViewNameDialog(dismiss = { pendingView = null }) { name ->
            activity()
            browse.savedViews.add(name, value)
            pendingView = null
        }
    }
    if (settingsOpen && !managingGroups) {
        VaultSettingsPage(activity, feedbackHost, back = { settingsOpen = false }) {
            SettingsSection("Layout") {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsItemRow("Pair layout",
                        Icons.AutoMirrored.Outlined.ViewQuilt, compact = true)
                    Box(Modifier.padding(horizontal = 12.dp)) {
                        LibraryTabs(VaultView.entries.map { it.label }, view.label) { label ->
                            view = VaultView.entries.first { it.label == label }
                            expanded = null
                            if (view != VaultView.TABLE && options.column != null) {
                                options = options.copy(order = 0, column = null)
                            }
                            prefs.edit().putString("vault_view", view.name).remove("table_view").apply()
                        }
                    }
                }
                if (view == VaultView.TABLE && columnOrder.isNotEmpty()) {
                    VaultOption("Reset column order", icon = ModernIcons.Restore) {
                        columnOrder = emptyList()
                        prefs.edit().remove("vault_column_order").apply()
                    }
                }
            }
            SettingsSection("Visibility and access") {
                VaultSwitch("Show sensitive values", show, ModernIcons.Preview,
                    description = "Reveal passwords and other sensitive values while the vault is unlocked.",
                    toggle = toggleVisibility)
                TasksDivider(Modifier.padding(horizontal = 16.dp))
                VaultSwitch("Show Alive Secrets in Library", library, ModernIcons.Layers,
                    description = "Adds a Library entry and vault shortcuts to Home Quick Add.") {
                    prefs.edit().putBoolean(ShowVaultInLibrary, it).apply()
                }
                SettingsItemRow(
                    label = "Triple-tap Library",
                    icon = ModernIcons.LockOpen,
                    description = if (library) {
                        "If you hide Alive Secrets from Library, tap the Library button three times quickly to open it."
                    } else {
                        "Alive Secrets is hidden. Tap the Library button three times quickly, then unlock as usual."
                    }
                )
                VaultSwitch("Include secrets in Home search", showInHomeSearch, ModernIcons.Search,
                    description = "Find and copy from saved pairs in Home search after unlocking.") {
                    prefs.edit().putBoolean(ShowSecretsInHomeSearch, it).apply()
                }
                if (shortcut != null) VaultOption("Add a shortcut to the Android home screen", icon = Icons.AutoMirrored.Outlined.AddToHomeScreen) { shortcut() }
            }
            SettingsSection("Groups and deleted pairs") {
                if (view == VaultView.TABLE) VaultOption("New pair", icon = ModernIcons.RoundedPair, action = { settingsOpen = false; newPair() })
                VaultOption("Manage groups", icon = Icons.Outlined.FolderOpen) { managingGroups = true }
                VaultOption("Deleted pairs · $deleted", icon = ModernIcons.Trash) { settingsOpen = false; bin = true; select(group) }
            }
            SettingsSection("Export and backup") {
                if (data.pairs.any { it.deletedAt == 0L }) VaultOption("Export to text or Excel", icon = ModernIcons.FileExport,
                    description = "Saves a readable, unencrypted file.") { export() }
                VaultOption("Create encrypted backup", icon = ModernIcons.EncryptedBackup,
                    description = "Save a passphrase-protected backup to a local folder or a cloud drive in the file picker.") { backup() }
                VaultOption("Restore encrypted backup", icon = ModernIcons.BackupImport) { restoreBackup() }
            }
            SettingsSection("Autofill") {
                if (Build.VERSION.SDK_INT >= 26) {
                    VaultOption("Set up Android autofill ↗", icon = ModernIcons.Autofill) {
                        val request = Intent(android.provider.Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE,
                            Uri.parse("package:${autofillContext.packageName}"))
                        try {
                            autofillContext.startActivity(request)
                        } catch (_: android.content.ActivityNotFoundException) {
                            scope.launch { feedbackHost.showSnackbar("Autofill settings are unavailable on this device.") }
                        }
                    }
                    VaultOption("Open browser autofill settings ↗", icon = ModernIcons.Globe) {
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
            }
            SettingsSection("Vault session") {
                VaultOption("Manage unlock methods ↗", icon = ModernIcons.LockOpen) { unlockSettings() }
                VaultOption("Log out", icon = ModernIcons.LogOut) { if (!busy) logOut() }
            }
        }
        return
    }
    if (managingGroups) {
        VaultManageGroupsPage(
            groups = groupTabs, busy = busy, error = error, activity = activity,
            back = { managingGroups = false }, newGroup = ::newGroup,
            edit = { groupDraft = it },
            delete = { groupToDelete = it },
            reorder = { ordered ->
                persist(data.copy(
                    groups = ordered.filterNot { it.isBuiltInView },
                    tabOrder = ordered.map { it.id }
                )) {}
            }
        )
    } else Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().padding(horizontal = if (wideTable) 8.dp else PageHorizontalInset)) {
        Row(Modifier.fillMaxWidth().padding(top = if (wideTable) 0.dp else PageControlsTopPadding),
            verticalAlignment = Alignment.CenterVertically) {
            if (!editing && !bin && openLibrary != null) {
                LibraryTrigger(onClick = { if (!busy) openLibrary() })
            } else {
                ThemedBackButton(if (editing) "← CANCEL" else if (bin) "← VAULT" else "← DAY THREAD", ::leave)
            }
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
                    if (menu == VaultMenu.SORT) {
                        SortPopup(
                            options, activity, { menu = null }, slots = browse.savedViews,
                            groupChoices = groupTabs, selectedGroupId = group, selectGroup = ::select,
                            save = {
                                pendingView = encodeVaultView(options, group ?: allView.id)
                                menu = null
                            },
                            load = { value ->
                                decodeVaultView(value)?.let { saved ->
                                    options = saved.options
                                    select(groupTabs.firstOrNull { it.id == saved.groupId }?.selectionId)
                                }
                            },
                            clear = ::clearView
                        ) {
                            options = it
                            expanded = null
                        }
                    }
                }
                val openSettings = {
                    menu = null
                    settingsOpen = true
                }
                val settingsAnchor = if (busy) Modifier else Modifier.tutorialAnchor(TutorialControl.SecretsSettings, openSettings)
                Box(settingsAnchor) {
                    VaultIconAction(ModernIcons.RoundedSettings, "Alive Secrets settings", enabled = !busy, onClick = openSettings)
                }
            }
        }
        if (!editing && !bin) {
            val labels = buildList {
                if (!showGroupTabs) groupTabs.firstOrNull { it.id == group }?.name?.let(::add)
                if (options.filter != 0) add(filters[options.filter])
                val sortColumn = options.column
                if (sortColumn != null) add(sortColumn.label)
                else if (options.order != 0) add(vaultSorts[options.order])
                if (options.group != 0) add("By ${vaultGroups[options.group].lowercase()}")
            }
            CollectionFilterSummary(shown.size, labels, clear = ::clearView)
        }
        error?.let { Text(it, color = RailRed) }
        val pair = draft
        if (pair != null) {
            PairEditor(pair, data.groups, data.pairs.any { it.id == pair.id }, show, busy,
                { draft = it }, ::newGroup) {
                update(it) {
                    draft = null
                    select(if (group == null) null else it.groupId)
                    if (!options.matches(it)) options = options.copy(filter = 0)
                }
            }
        } else {
            if (!wideTable) Row(Modifier.fillMaxWidth().padding(top = PageTitleTopPadding, bottom = 12.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    DayThreadHeading(if (bin) "Recycle bin" else "Alive Secrets")
                    if (showGroupTabs) groupTabs.firstOrNull { it.id == groupPage }?.let {
                        BodyCaption(it.name)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(shown.size.toString(), fontFamily = PrimaryFontFamily, color = Ink, fontSize = 26.sp)
                    Caption(if (shown.size == 1) "PAIR" else "PAIRS")
                }
            }
            if (bin) BodyCaption("Deleted pairs stay here for 30 days.")
            if (tableOpen && !wideTable) {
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
            key(group, options, bin, view) {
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
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    SwipePages(groupPage,
                        neighbor = { step -> tabs.getOrNull(groupPageIndex + step)?.id },
                        onPage = { target ->
                            browse.list.requestScrollToItem(0)
                            selectView(target)
                        },
                        modifier = Modifier.fillMaxSize(), enabled = swipeGroups, handle = groupSwipeHandle
                    ) { page, active ->
                        val pageGroup = if (active) group else groupTabs.firstOrNull { it.id == page }?.selectionId
                        val pagePairs = if (active) shown else remember(data, pageGroup, options, pulse) { pairsForGroup(pageGroup) }
                        val pageBuckets = if (active) buckets else remember(pagePairs, options.group) { bucketPairs(pagePairs) }
                        val pageScroll = if (!active) rememberLazyListState() else if (bin) browse.binList else browse.list
                        LazyColumn(Modifier.fillMaxSize(), state = pageScroll,
                            contentPadding = PaddingValues(bottom = 88.dp)) {
                            if (pagePairs.isEmpty()) item {
                                val groupHasPairs = data.pairs.any {
                                    it.deletedAt == 0L && (pageGroup == null || it.groupId == pageGroup)
                                }
                                when {
                                    bin -> CollectionEmptyState("Recycle bin is empty.", "View pairs", 1f,
                                        actionIcon = ModernIcons.RoundedPair, detail = "Deleted pairs will appear here.",
                                        action = ::leave)
                                    groupHasPairs -> CollectionEmptyState("No pairs match these filters.", "Clear view", 1f,
                                        actionIcon = ModernIcons.CircledClose, detail = "Reset the view to see your saved pairs.",
                                        action = ::clearView)
                                    else -> CollectionEmptyState(
                                        if (pageGroup == null) "No pairs yet." else "No pairs in this group yet.",
                                        "Add pair", 1f, actionIcon = ModernIcons.RoundedPair,
                                        detail = if (pageGroup == null) "Add a pair to save a password or another private detail."
                                            else "Add a pair to start organizing this group.",
                                        action = ::newPair
                                    )
                                }
                            }
                            pageBuckets.entries.forEachIndexed { sectionIndex, (label, values) ->
                                val grouped = !bin && options.group != 0
                                val collapsed = grouped && (options.collapsed xor (active && label in folds))
                                if (grouped) item(key = "header:$label") {
                                    val g = if (options.group == 1) groups[label] else null
                                    if (document && sectionIndex > 0) {
                                        Spacer(Modifier.height(16.dp))
                                        HorizontalDivider(thickness = 1.dp, color = Ink.copy(alpha = .32f))
                                    }
                                    Row(Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                                        .appHapticClickable { folds = if (active && label in folds) folds - label else folds + label },
                                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (g != null) GroupBadge(g, true)
                                        else if (document && options.group == 1 && label.isEmpty()) {
                                            GroupTabIcon(ungroupedView, Ink)
                                        }
                                        Text(g?.name ?: label.ifEmpty { "Ungrouped" }, Modifier.weight(1f),
                                            color = Ink, fontSize = if (document) 22.sp else 19.sp, fontFamily = PrimaryFontFamily,
                                            fontWeight = if (document) androidx.compose.ui.text.font.FontWeight.SemiBold else null)
                                        Caption(values.size.toString())
                                        Icon(if (collapsed) ModernIcons.ChevronDown else Icons.Outlined.ExpandLess, null, tint = Muted)
                                    }
                                }
                                if (!collapsed) itemsIndexed(values, key = { _, pair -> pair.id }) { index, p ->
                                    val first = !grouped || index == 0
                                    val last = !grouped || index == values.lastIndex
                                    if (inTable) {
                                        VaultTableRow(p, columns, horizontal, groups[p.groupId]?.name, show,
                                            expanded == p.id, copy, openSite) {
                                            expanded = if (expanded == p.id) null else p.id
                                        }
                                        if (expanded != p.id) return@itemsIndexed
                                    } else if (document && !grouped && index > 0) {
                                        HorizontalDivider(Modifier.padding(vertical = 4.dp),
                                            thickness = .5.dp, color = Muted.copy(alpha = .24f))
                                    } else if ((!grouped || document) && index > 0) Spacer(Modifier.height(8.dp))
                                    SecretCard(p, first, last, if (pageGroup == null && options.group != 1) groups[p.groupId] else null,
                                        active && expanded == p.id, show, busy, copy, openSite,
                                        expand = { expanded = if (expanded == p.id) null else p.id },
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
                                        edit = { draft = p },
                                        duplicate = {
                                            if (!busy) {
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
                                                expanded = null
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
                    }
                    ThreadFeedbackHost(feedbackHost, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }
    if (!editorOpen && !busy) {
        if (showGroupTabs && !quickAddExpanded) {
            FloatingViewDock(tabs, group ?: allView.id,
                scrollState = browse.list, swipeHandle = groupSwipeHandle, showActiveMarker = true, choose = selectView)
        }
        FloatingQuickAdd(
            expanded = quickAddExpanded,
            onExpandedChange = { quickAddExpanded = it },
            onQuickAdd = {},
            showHabits = false,
            searchMatches = { query ->
                val term = query.trim()
                if (term.isEmpty()) emptyList() else shown
                    .filter { it.matchesQuickSearch(term, groups[it.groupId]?.name.orEmpty()) }
                    .map { ThreadSearchMatch(it.name, "Pair", it.id) }
            },
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            resultsScroll = searchScroll,
            notesLoaded = true,
            onSearchResult = { id ->
                quickAddExpanded = false
                searchQuery = null
                selectedSearchResult = id
            },
            modifier = Modifier.fillMaxSize(),
            quickActions = if (bin) emptyList() else VaultCreationAction.entries.map { it.quickAction },
            onQuickAction = { VaultCreationAction.fromRoute(it)?.let(::startCreation) },
            privateSearch = true
        )
    }
    }
    newPairDraft?.let { pending ->
        NewSecretPairSheet(pending, data.groups, show, busy, error,
            change = { newPairDraft = it }, newGroup = ::newGroup, dismiss = { newPairDraft = null }) { saved ->
            update(saved) {
                newPairDraft = null
                select(if (group == null) null else saved.groupId)
                if (!options.matches(saved)) options = options.copy(filter = 0)
            }
        }
    }
    fun deleteGroup(groupToRemove: SecretGroup) {
        val updated = data.removeGroup(groupToRemove.id)
        persist(updated) {
            groupDraft = null
            groupToDelete = null
            if (updated.groups.isEmpty()) select(null)
            else if (group == groupToRemove.id) select("")
        }
    }
    groupToDelete?.let { pending ->
        ConfirmSecretGroupDeletion(pending, data.pairs.count { it.groupId == pending.id }, busy,
            dismiss = { if (!busy) groupToDelete = null },
            delete = { deleteGroup(pending) })
    }
    groupDraft?.let { pending ->
        val existing = pending.id in groups
        SecretGroupSheet(
            pending, data.groups, busy, error,
            linkedCount = data.pairs.count { it.groupId == pending.id },
            deleteGroup = { deleteGroup(pending) },
            dismiss = { groupDraft = null }
        ) { updated ->
            val updatedGroups = if (existing) data.groups.map { if (it.id == pending.id) updated else it }
                else data.groups + updated
            persist(data.copy(groups = updatedGroups)) {
                groupDraft = null
                if (!existing && !managingGroups) {
                    val quickPair = newPairDraft
                    val pair = draft
                    when {
                        quickPair != null -> newPairDraft = quickPair.copy(groupId = updated.id)
                        pair != null -> draft = pair.copy(groupId = updated.id)
                        else -> select(updated.id)
                    }
                }
            }
        }
    }
    LaunchedEffect(selectedSearchResult, buckets, folds) {
        val id = selectedSearchResult ?: return@LaunchedEffect
        var index = 0
        val grouped = !bin && options.group != 0
        for ((label, pairs) in buckets) {
            val collapsed = grouped && (options.collapsed xor (label in folds))
            if (grouped) index++
            val position = pairs.indexOfFirst { it.id == id }
            if (position >= 0) {
                if (collapsed) {
                    folds = if (label in folds) folds - label else folds + label
                } else {
                    expanded = id
                    val list = if (bin) browse.binList else browse.list
                    list.scrollToItem(index + position)
                    selectedSearchResult = null
                }
                return@LaunchedEffect
            }
            if (!collapsed) index += pairs.size
        }
        selectedSearchResult = null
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
internal fun VaultOption(
    label: String, selected: Boolean = false, icon: ImageVector? = null,
    description: String? = null, action: () -> Unit
) {
    if (icon != null) {
        SettingsItemRow(label, icon, Modifier.clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClick = action), description = description)
    } else {
        DropdownMenuItem(text = { Text(label, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp) },
            onClick = action, trailingIcon = { if (selected) Text("✓", color = Ink, fontSize = 18.sp) })
    }
}

@Composable
internal fun VaultSwitch(
    label: String, checked: Boolean, icon: ImageVector? = null,
    description: String? = null, toggle: (Boolean) -> Unit
) {
    if (icon != null) {
        SettingsItemRow(label, icon, description = description) {
            Switch(checked, toggle, colors = appSwitchColors(), modifier = Modifier.semantics { contentDescription = label })
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, Modifier.weight(1f), color = Ink, fontSize = 14.sp, fontFamily = PrimaryFontFamily)
            Switch(checked, toggle, colors = appSwitchColors(), modifier = Modifier.semantics { contentDescription = label })
        }
    }
}

@Composable
private fun SortPopup(
    options: ViewOptions, activity: () -> Unit, dismiss: () -> Unit, slots: SavedViewSlots,
    groupChoices: List<SecretGroup>, selectedGroupId: String?, selectGroup: (String?) -> Unit,
    save: () -> Unit, load: (String) -> Unit, clear: () -> Unit, apply: (ViewOptions) -> Unit
) {
    var page by remember { mutableStateOf("View") }
    ThreadDropdownMenu(true, dismiss, Paper, 16.dp, modifier = Modifier.width(244.dp).vaultInteraction(activity)) {
        if (page == "View") {
            TasksMenuHeading("Sort")
            TasksMenuLink(
                options.column?.let { it.label + if (options.order == 1) " ↑" else " ↓" } ?: vaultSorts[options.order],
                icon = ModernIcons.Sort
            ) { page = "Sort" }
            TasksMenuHeading("Group by", divider = true)
            TasksMenuLink(vaultGroups[options.group], icon = ModernIcons.Layers) { page = "Group by" }
            TasksMenuHeading("Filters", divider = true)
            TasksMenuLink("Show", filters[options.filter], ModernIcons.Filter) { page = "Show" }
            val groupLabel = if (selectedGroupId == null) "All groups"
                else groupChoices.firstOrNull { it.id == selectedGroupId }?.name ?: "All groups"
            TasksMenuLink("Group", groupLabel, ModernIcons.RoundedFolder) { page = "Group" }
            SavedViewMenuActions(slots, save, load, clear)
        } else if (page == "Group") {
            CollectionMenuBack("Group") { page = "View" }
            TaskViewMenuOption("All groups", selected = selectedGroupId == null, icon = ModernIcons.LoadView) {
                selectGroup(null)
            }
            groupChoices.filter { it.id != allView.id }.forEach { group ->
                TaskViewMenuOption(group.name, selected = selectedGroupId == group.id, icon = ModernIcons.RoundedFolder) {
                    selectGroup(group.id)
                }
            }
        } else {
            CollectionMenuBack(page) { page = "View" }
            val (choices, selected) = when (page) {
                "Sort" -> vaultSorts to (if (options.column == null) options.order else -1)
                "Group by" -> vaultGroups to options.group
                else -> filters to options.filter
            }
            choices.forEachIndexed { index, label ->
                val icon = when (page) {
                    "Sort" -> when (index) {
                        1 -> ModernIcons.ArrowUp
                        2 -> ModernIcons.ArrowDown
                        3 -> ModernIcons.Clock
                        else -> ModernIcons.Sort
                    }
                    "Group by" -> when (index) {
                        1 -> ModernIcons.RoundedFolder
                        2 -> ModernIcons.Smile
                        3 -> ModernIcons.Alphabetical
                        else -> ModernIcons.Close
                    }
                    else -> when (index) {
                        0 -> ModernIcons.Filter
                        1 -> ModernIcons.Favorite
                        2 -> ModernIcons.Globe
                        3 -> ModernIcons.RoundedNote
                        else -> ModernIcons.RoundedPair
                    }
                }
                TaskViewMenuOption(label, selected = selected == index, icon = icon) {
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
        Text(group.name, Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
        Text("Built-in", color = Muted, fontFamily = PrimaryFontFamily, fontSize = 12.sp)
    }
}

internal val SecretGroup.isBuiltInView get() = id == allView.id || id == ungroupedView.id
private val SecretGroup.selectionId get() = id.takeUnless { it == allView.id }

@Composable
private fun GroupTabIcon(group: SecretGroup, tint: Color, selected: Boolean = false) {
    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
        val iconSize = Modifier.size(18.dp)
        when {
            group.id == allView.id ->
                Icon(if (selected) ModernIcons.AllPairsFilled else ModernIcons.AllPairs, null, iconSize, tint)
            group.id.isEmpty() ->
                Icon(if (selected) Icons.Filled.FolderOff else Icons.Outlined.FolderOff, null, iconSize, tint)
            group.displayColorHex != null -> GroupBadge(group, iconOnly = true, dock = true)
            group.symbol.isBlank() ->
                Icon(if (selected) ModernIcons.FolderFilled else ModernIcons.RoundedFolder, null, iconSize, tint)
            else -> Text(group.symbol, Modifier.clearAndSetSemantics {},
                color = tint, fontSize = 15.sp, lineHeight = 20.sp, maxLines = 1)
        }
    }
}

@Composable
internal fun VaultGroupOption(g: SecretGroup, selected: Boolean = false, choose: () -> Unit) {
    DropdownMenuItem(onClick = choose,
        text = { Text(g.name, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp) },
        leadingIcon = { if (g.id.isNotEmpty()) GroupBadge(g, true) },
        trailingIcon = { if (selected) Text("✓", color = Ink) })
}

@Composable
internal fun GroupBadge(g: SecretGroup, iconOnly: Boolean = false, dock: Boolean = false) {
    val color = recordAccent(g.displayColorHex)
    val tint = color ?: Muted
    val light = tint.luminance() > 0.39f
    val fill = androidx.compose.ui.graphics.lerp(if (light) Color(0xff162535) else Color.White, tint, 0.14f)
    val badgeSize = if (dock) Modifier.size(24.dp) else Modifier.widthIn(max = 110.dp)
    Row(badgeSize.background(if (color == null) Color.Transparent else fill, RoundedCornerShape(8.dp))
        .then(if (dock) Modifier else Modifier.padding(horizontal = 6.dp, vertical = 4.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (dock) Arrangement.Center else Arrangement.spacedBy(4.dp)) {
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
        Icon(if (liked) ModernIcons.FavoriteFilled else ModernIcons.Favorite,
            if (liked) "Remove favorite" else "Favorite", Modifier.size(20.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value },
            ActionFill)
    }
}

@Composable
internal fun SecretCard(
    p: VaultSecret, first: Boolean, last: Boolean, group: SecretGroup?, expanded: Boolean, show: Boolean, busy: Boolean,
    copy: (String, String, String?) -> Unit, openSite: (Uri) -> Unit,
    pulsing: Boolean, plain: Boolean, document: Boolean, expand: () -> Unit, favorite: () -> Unit, edit: () -> Unit,
    duplicate: () -> Unit, delete: () -> Unit, restore: () -> Unit
) {
    val bin = p.deletedAt != 0L
    val fields = p.fields
    val top = if (first) 16.dp else 0.dp
    val bottom = if (last) 16.dp else 0.dp
    val radius = RoundedCornerShape(top, top, bottom, bottom)
    val pairActions: @Composable () -> Unit = {
        DetailOptionsMenu("Pair options", enabled = !busy, compact = true) { dismiss ->
            VaultOption("Edit", icon = ModernIcons.PenNib) { dismiss(); edit() }
            VaultOption("Duplicate", icon = ModernIcons.Copy) { dismiss(); duplicate() }
            VaultOption("Move to recycle bin", icon = ModernIcons.Trash) { dismiss(); delete() }
        }
    }
    Box(Modifier.fillMaxWidth().clip(radius).then(if (plain) Modifier else
        Modifier.dayHomeGlass(16.dp, Tile, shape = radius))) {
        if (document) {
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PairIcon(p)
                    Text(p.name, Modifier.weight(1f).padding(horizontal = 8.dp), color = Ink,
                        fontFamily = PrimaryFontFamily, fontSize = 18.sp, lineHeight = 24.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    if (group != null) GroupBadge(group)
                    VaultHeart(p.pinned, pulsing, busy, favorite)
                    if (!bin) pairActions()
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
                                    VaultIconAction(ModernIcons.Copy, "Copy $label", background = false) {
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
                    .appHapticClickable(onClick = expand),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PairIcon(p)
                    Text(p.name, Modifier.weight(1f, fill = false), color = Ink, fontFamily = PrimaryFontFamily,
                        fontSize = 16.sp, maxLines = if (expanded) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis)
                    Icon(if (expanded) Icons.Outlined.ExpandLess else ModernIcons.ChevronDown,
                        if (expanded) "Collapse" else "Expand", Modifier.size(16.dp), Ink)
                }
                if (group != null) GroupBadge(group)
                if (!bin) {
                    VaultHeart(p.pinned, pulsing, busy, favorite)
                    if (!bin) pairActions()
                }
            }
            if (expanded) {
                fields.forEachIndexed { index, field ->
                    val label = p.fieldLabel(index)
                    HorizontalDivider(thickness = 0.5.dp, color = Muted.copy(alpha = 0.20f))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        FieldText(field, label, show, false, Modifier.weight(1f), openSite)
                        if (!bin) VaultIconAction(ModernIcons.Copy, "Copy $label") {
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
                            VaultIconAction(ModernIcons.Copy, "Copy $label") { copy(field.value, label, p.nextCopyValue(field)) }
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
            fontFamily = if (field.type == FieldType.NOTES) PrimaryFontFamily else SecondaryFontFamily,
            maxLines = if (compact) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis,
            textDecoration = if (uri == null) null else androidx.compose.ui.text.style.TextDecoration.Underline)
        if (!compact && field.displayName.isNotBlank() && (!field.type.sensitive || show)) {
            Text(field.value, color = Muted, fontSize = 12.sp, fontFamily = SecondaryFontFamily)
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

private fun VaultSecret.matchesQuickSearch(term: String, groupName: String): Boolean =
    name.contains(term, ignoreCase = true) || groupName.contains(term, ignoreCase = true) ||
        fields.any { field ->
            when (field.type) {
                FieldType.PASSWORD -> field.value.contains(term)
                FieldType.VALUE -> false
                FieldType.WEBSITE -> field.matchesWebsite(term)
                else -> field.displayName.contains(term, ignoreCase = true) ||
                    (field.type != FieldType.NOTES && field.value.contains(term, ignoreCase = true))
            }
        }
