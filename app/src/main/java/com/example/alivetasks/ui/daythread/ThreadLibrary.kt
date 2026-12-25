package com.example.alivetasks.ui.daythread

import kotlin.math.roundToInt
import com.example.alivetasks.widget.HomeScreenShortcuts
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import com.example.alivetasks.ui.theme.ActionNavy
import com.example.alivetasks.ui.theme.GlassBackground
import com.example.alivetasks.ui.theme.DarkOnSurfaceVariant
import com.example.alivetasks.ui.theme.DarkSurfaceVariant
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import com.example.alivetasks.ui.text.NoteBodyKind
import com.example.alivetasks.ui.text.NoteBodyBlock
import com.example.alivetasks.ui.text.noteRichText
import com.example.alivetasks.ui.text.noteReadingBody
import com.example.alivetasks.ui.text.noteWebLink
import com.example.alivetasks.ui.text.parseNoteBody
import com.example.alivetasks.ui.text.replaceNoteBlockTarget
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.example.alivetasks.util.RecurrenceHelper
import org.json.JSONArray



@Composable
private fun LibraryBack(label: String, back: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = SettingsTouchTarget), verticalAlignment = Alignment.CenterVertically) {
        ThemedBackButton(label, back)
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
internal fun LibrarySearch(value: String, onValueChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Tile, shape = RoundedCornerShape(HomeControlRadius)) {
        Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            BasicTextField(value, onValueChange, modifier = Modifier.weight(1f), singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp),
                decorationBox = { inner ->
                    if (value.isEmpty()) Text(hint, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
                    inner()
                })
        }
    }
}

private val TaskFocusIconSize = 20.dp
internal val TasksActionVerticalPadding = 8.dp

@Composable
internal fun LibraryTabs(values: List<String>, selected: String, grouped: Boolean = false, choose: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (grouped) 8.dp else 4.dp)) {
        values.forEach { value ->
            val shape = RoundedCornerShape(HomeControlRadius)
            Box(
                Modifier.weight(1f).height(if (grouped) 48.dp else 40.dp)
                    .clip(shape).appHapticClickable { choose(value) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.fillMaxWidth().height(40.dp)
                        .then(if (grouped && value != selected) Modifier else Modifier.glassAwareButtonBackground(
                            HomeControlRadius, if (value == selected) ActionFill else Tile, shape, emphasized = value == selected
                        )),
                    contentAlignment = Alignment.Center
                ) {
                    Text(value, color = if (value == selected) ActionLabel else Ink,
                        fontFamily = ManropeFamily, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun FPrimaryButton(label: String, modifier: Modifier = Modifier, action: () -> Unit) {
    Surface(
        modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .builtInGlassButtonFace(HomeControlRadius).appHapticClickable(onClick = action),
        color = glassAwareButtonContainerColor(ActionFill), shape = RoundedCornerShape(HomeControlRadius)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = ActionLabel, fontFamily = ManropeFamily, fontSize = 13.sp)
        }
    }
}

@Composable
private fun LibrarySearchPrompt(onClick: () -> Unit) {
    val glass = LocalHomeGlass.current
    Surface(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .then(if (glass) Modifier.dayHomeGlass(HomeControlRadius, Tile, horizontalEdgeHighlights = true) else Modifier)
            .appHapticClickable(onClick = onClick),
        color = if (glass) Color.Transparent else Tile, shape = RoundedCornerShape(HomeControlRadius)
    ) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Find a task, thought or project", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
        }
    }
}

internal val LibraryButtonHeight = 31.dp

@Composable
internal fun LibraryTrigger(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val radius = HomeControlRadius
    Row(
        modifier.heightIn(min = if (LocalHomeGlass.current) 32.dp else LibraryButtonHeight).clip(RoundedCornerShape(radius))
            .dayHomeGlass(radius, Tile, balanceReflection = true)
            .appHapticClickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("LIBRARY", color = Ink, fontFamily = ManropeFamily, fontSize = 11.sp, maxLines = 1)
        Icon(Icons.Outlined.Layers, contentDescription = "Library", tint = Ink, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun LibraryCollectionRow(
    title: String,
    count: Int?,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    compact: Boolean = false,
    showDivider: Boolean = true,
    open: () -> Unit
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable(onClick = open)) {
        Row(Modifier.fillMaxWidth().heightIn(min = if (compact) 46.dp else 78.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(if (compact) 20.dp else 22.dp))
            Spacer(Modifier.width(if (compact) 12.dp else 14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 2.dp)) {
                Text(title, color = Ink, fontFamily = ManropeFamily,
                    fontSize = if (compact) 16.sp else 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(description, color = Muted, fontFamily = ManropeFamily, fontSize = 10.sp, lineHeight = 13.sp,
                    maxLines = if (compact) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
            }
            if (count != null) {
                Text(count.toString(), color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp)
                Spacer(Modifier.width(8.dp))
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = Muted, modifier = Modifier.size(18.dp))
        }
        if (showDivider) {
            HorizontalDivider(color = if (compact) compactListDividerColor() else FBorder)
        }
    }
}

@Composable
internal fun LibraryDrawerContent(
    taskCount: Int,
    habitCount: Int?,
    projectCount: Int,
    noteCount: Int,
    close: () -> Unit,
    toggle: () -> Unit,
    open: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", color = Ink, fontFamily = ManropeFamily, fontSize = 24.sp,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        .appHapticClickable(role = Role.Button, onClickLabel = "Close Library", onClick = toggle)
                        .padding(top = 8.dp).semantics { heading() })
                IconButton(onClick = close) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Library", tint = Ink)
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
                LibrarySearchPrompt { open("Search") }
                Spacer(Modifier.height(4.dp))
                LibraryCollectionRow("Home", null, "Day thread", ModernIcons.RoundedHome, compact = true) { open("Day thread") }
                LibraryCollectionRow("Tasks", taskCount, "Open, completed and archived", ModernIcons.RoundedTasks, compact = true) { open("All tasks") }
                if (habitCount != null) LibraryCollectionRow("Habits", habitCount, "Routines and check-in history", HomeAddChoice.HABIT.icon, compact = true) { open("Habits") }
                LibraryCollectionRow("Projects", projectCount, "Active goals and finished work", HomeAddChoice.PROJECT.icon, compact = true) { open("Projects") }
                LibraryCollectionRow("Notes", noteCount, "Thoughts and linked context", HomeAddChoice.NOTE.icon, compact = true) { open("Notes") }
                Spacer(Modifier.height(4.dp))
                if (androidx.compose.ui.platform.LocalContext.current
                        .getSharedPreferences("vault_display", android.content.Context.MODE_PRIVATE)
                        .getBoolean("show_library", false)) {
                    LibraryCollectionRow("Alive Secrets", null, "Unlock your saved pairs", Icons.Outlined.Key,
                        compact = true) { open("Secret vault") }
                }
                LibraryCollectionRow("Settings", null, "Theme, haptics and focus preferences", Icons.Outlined.Settings, compact = true, showDivider = false) { open("Settings") }
            }
        }
    }
}

@Composable
private fun AppSettingsScreen(vm: MainViewModel, back: () -> Unit, openQuotes: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val wallpaper by vm.homeWallpaper.collectAsStateWithLifecycle()
    var wallpaperError by remember { mutableStateOf(false) }
    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            wallpaperError = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                vm.updateHomeWallpaper(uri.toString())
            }.isFailure
        }
    }
    val sampleWorkspaceAvailable by vm.sampleWorkspaceAvailable.collectAsStateWithLifecycle()
    val sampleWorkspaceMessage by vm.sampleWorkspaceMessage.collectAsStateWithLifecycle()
    val sampleWorkspaceBusy by vm.sampleWorkspaceBusy.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refreshSampleWorkspaceState() }
    var hapticsEnabled by remember { mutableStateOf(AppHaptics.isEnabled(context)) }

    fun updateHapticsEnabled(enabled: Boolean) {
        hapticsEnabled = enabled
        AppHaptics.setEnabled(context, enabled)
        if (enabled) AppHaptics.perform(context)
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            LibraryBack("← DAY THREAD", back)
            DayThreadHeading("Settings")
        }
        ThreadGlassPanel(18.dp, horizontalEdgeHighlights = true) {
            Row(
                Modifier.settingsRowClick(openQuotes).padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.FormatQuote, null, tint = Accent)
                Column(Modifier.weight(1f)) {
                    Text("Quotes", color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.SemiBold)
                    BodyCaption("Manage books and quotes for Home")
                }
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Muted)
            }
        }
        val appearance by vm.themePreference.collectAsStateWithLifecycle()
        val glass = appearance == com.example.alivetasks.ui.theme.ThemePreference.GLASS.value
        SettingsGroup("Appearance", Icons.Outlined.Palette) {
            val themes = com.example.alivetasks.ui.theme.ThemePreference.entries
            SettingsChoices("Theme", themes.map { it.value }, appearance, choose = vm::updateThemePreference)
            if (glass) {
                val finish by vm.glassFinish.collectAsStateWithLifecycle()
                SettingsGlassFinish(finish, vm::updateGlassFinish, vm::saveGlassFinish)
            }
            HorizontalDivider(Modifier.padding(top = 8.dp), color = Ink.copy(alpha = .14f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Wallpaper", Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily)
                SettingsWallpaperButton(onClick = { wallpaperPicker.launch(arrayOf("image/*")) }) {
                    Text(if (wallpaper == null) "Choose image" else "Change", color = Ink,
                        fontFamily = ManropeFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
                if (wallpaper != null) {
                    SettingsWallpaperButton(onClick = {
                        vm.updateHomeWallpaper(null)
                        wallpaperError = false
                    }) {
                        Icon(Icons.Outlined.Close, "Remove wallpaper", tint = Ink, modifier = Modifier.size(16.dp))
                    }
                }
            }
            if (wallpaperError) Text("Couldn’t save access to this image. Choose another image.", color = MaterialTheme.colorScheme.error)
            if (wallpaper != null) {
                val savedOpacity by vm.wallpaperOpacity.collectAsStateWithLifecycle()
                val opacity = savedOpacity.coerceAtLeast(MinimumWallpaperOpacity)
                SettingsWallpaperOpacity(
                    opacity, vm::updateWallpaperOpacity, vm::saveWallpaperOpacity,
                    minimum = MinimumWallpaperOpacity, label = "Opacity", description = "Wallpaper opacity"
                )
            }
            if (glass && wallpaper == null) {
                val background by vm.glassBackground.collectAsStateWithLifecycle()
                val presets = remember { GlassBackground.entries.sortedBy { it.dark }.associateBy { it.label } }
                SettingsChoices(
                    "Built-in background",
                    presets.keys.toList(),
                    background.label,
                    swatch = { presets[it]?.swatch },
                    group = { if (presets[it]?.dark == true) "Dark" else "Light" }
                ) { label -> presets[label]?.let(vm::updateGlassBackground) }
            }
        }
        if (glass) {
            SettingsGroup("Trays and popups", Icons.Outlined.Layers) {
                val finish by vm.overlayGlassFinish.collectAsStateWithLifecycle()
                val opacity by vm.overlayWallpaperOpacity.collectAsStateWithLifecycle()
                SettingsGlassFinish(finish, vm::updateOverlayGlassFinish, vm::saveOverlayGlassFinish,
                    label = "Tray and popup glass finish")
                val opacityLabel = if (wallpaper == null) "Background opacity" else "Wallpaper opacity"
                SettingsWallpaperOpacity(opacity, vm::updateOverlayWallpaperOpacity, vm::saveOverlayWallpaperOpacity,
                    minimum = 0f, label = opacityLabel, description = "Tray and popup ${opacityLabel.lowercase()}")
            }
        }
        SettingsGroup("Calendar", Icons.Outlined.CalendarToday) {
            val use24HourTime = LocalUse24HourTime.current
            SettingsChoices("Time format", listOf("12-hour", "24-hour"), if (use24HourTime) "24-hour" else "12-hour") {
                vm.updateTimeFormat(it == "24-hour")
            }
            CalendarHoursSetting()
        }
        SettingsGroup("Home", ModernIcons.RoundedHome) {
            val compactHome by vm.compactHome.collectAsStateWithLifecycle()
            SettingsToggle("Compact Home", compactHome, vm::updateCompactHome)
            val autoScrollOpenTask by vm.autoScrollOpenTask.collectAsStateWithLifecycle()
            SettingsToggle("Auto-scroll to open task", autoScrollOpenTask, vm::updateAutoScrollOpenTask)
            val floatingNavEnabled by vm.floatingNavEnabled.collectAsStateWithLifecycle()
            val dailyRitualsEnabled by vm.dailyRitualsEnabled.collectAsStateWithLifecycle()
            SettingsToggle("Daily rituals", dailyRitualsEnabled, vm::updateDailyRituals)
            if (dailyRitualsEnabled) {
                val ritualLayout by vm.dailyRitualLayout.collectAsStateWithLifecycle()
                SettingsChoices("Ritual layout", listOf("Cards", "List"), ritualLayout, choose = vm::updateDailyRitualLayout)
            }
            SettingsToggle("Floating navigation", floatingNavEnabled, vm::updateFloatingNav)
        }
        SettingsGroup("Focus and feedback", Icons.Outlined.Tune) {
            val focusLayout by vm.focusLayoutPreference.collectAsStateWithLifecycle()
            SettingsChoices("Focus design", listOf("Energy", "Circle"), if (focusLayout == "D1_D2") "Circle" else "Energy") {
                vm.updateFocusLayoutPreference(if (it == "Circle") "D1_D2" else "D3_D4")
            }
            SettingsToggle("Haptic feedback", hapticsEnabled, ::updateHapticsEnabled)
        }
        SettingsGroup("Workspace", ModernIcons.RoundedFolder) {
            SettingsToggle(
                label = "Sample data",
                checked = sampleWorkspaceAvailable == true,
                onChange = { enabled ->
                    when {
                        sampleWorkspaceAvailable == null -> vm.refreshSampleWorkspaceState()
                        enabled -> vm.loadSampleWorkspace()
                        else -> vm.clearSampleWorkspace()
                    }
                },
                enabled = sampleWorkspaceBusy == null && (sampleWorkspaceAvailable != null || sampleWorkspaceMessage != null),
                status = sampleWorkspaceBusy
            )
            sampleWorkspaceMessage?.takeIf { sampleWorkspaceAvailable == null || it.startsWith("Sample data could not") }
                ?.let { message ->
                    Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Muted,
                        fontFamily = ManropeFamily, fontSize = 11.sp)
                }
        }
    }
}

@Composable
internal fun settingsSwitchColors(): SwitchColors = appSwitchColors(if (LocalDarkAppearance.current) {
    SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = ActionNavy,
        checkedBorderColor = ActionNavy
    )
} else SwitchDefaults.colors())

@Composable
private fun SettingsToggle(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    status: String? = null
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily)
        val semantics = Modifier.semantics {
            contentDescription = label
            status?.let { stateDescription = it }
        }
        if (LocalHomeGlass.current) {
            Box(
                semantics.sizeIn(minWidth = 52.dp, minHeight = SettingsTouchTarget)
                    .clip(RoundedCornerShape(HomeControlRadius))
                    .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(52.dp, 28.dp)
                        .dayHomeGlass(14.dp, Paper, horizontalEdgeHighlights = true)
                        .background(Ink.copy(alpha = if (checked && enabled) .22f else .06f), CircleShape)
                        .padding(horizontal = 4.dp),
                    contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Box(Modifier.size(20.dp).glassControlHighlight(enabled, neutral = !checked))
                }
            }
        } else {
            Switch(checked = checked, onCheckedChange = onChange, enabled = enabled,
                colors = settingsSwitchColors(), modifier = semantics)
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.padding(horizontal = 4.dp).semantics(mergeDescendants = true) { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(18.dp))
            Text(title, color = Ink, fontFamily = ManropeFamily, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        ThreadGlassPanel(18.dp, horizontalEdgeHighlights = true) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content
            )
        }
    }
}

@Composable
private fun settingsValuePillFill(): Color =
    if (LocalDarkAppearance.current && !LocalHomeGlass.current) DarkSurfaceVariant else Accent.copy(alpha = .10f)

@Composable
private fun Modifier.settingsControlSurface(): Modifier =
    if (LocalHomeGlass.current) {
        glassButtonFace(SettingsControlRadius)
    } else {
        background(settingsValuePillFill(), RoundedCornerShape(SettingsControlRadius))
    }

private val SettingsControlRadius = 8.dp
private val SettingsControlHeight = 32.dp
private val SettingsTouchTarget = 48.dp

@Composable
internal fun Modifier.settingsRowClick(onClick: () -> Unit): Modifier =
    fillMaxWidth().heightIn(min = SettingsTouchTarget).clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable(role = Role.Button, onClick = onClick)

@Composable
private fun SettingsWallpaperButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.sizeIn(minWidth = SettingsTouchTarget, minHeight = SettingsTouchTarget)
            .clip(RoundedCornerShape(SettingsControlRadius))
            .appHapticClickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.sizeIn(minWidth = SettingsControlHeight, minHeight = SettingsControlHeight)
                .settingsControlSurface()
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
            content = { content() }
        )
    }
}

@Composable
internal fun SettingsRowValue(value: String, dropdown: Boolean = false) {
    val dark = LocalDarkAppearance.current && !LocalHomeGlass.current
    val labelColor = if (dark) DarkOnSurfaceVariant else Accent
    Row(
        Modifier.heightIn(min = SettingsControlHeight).settingsControlSurface()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(value, color = labelColor, fontFamily = ManropeFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Icon(
            if (dropdown) Icons.Outlined.KeyboardArrowDown else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null, tint = labelColor, modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SettingsChoices(
    label: String,
    values: List<String>,
    selected: String,
    swatch: ((String) -> Color?)? = null,
    group: ((String) -> String)? = null,
    choose: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        Modifier.settingsRowClick { expanded = true },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily)
        val density = LocalDensity.current
        val menuWidth = 192.dp
        var anchorWidth by remember { mutableIntStateOf(0) }
        Box(Modifier.onSizeChanged { anchorWidth = it.width }) {
            SettingsRowValue(selected, dropdown = true)
            ThreadDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = Tile,
                radius = 12.dp,
                modifier = Modifier.width(menuWidth),
                offset = DpOffset(with(density) { anchorWidth.toDp() } - menuWidth, 0.dp)
            ) {
                values.forEachIndexed { index, value ->
                    val section = group?.invoke(value)
                    if (section != null && (index == 0 || section != group.invoke(values[index - 1]))) {
                        Text(section, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                            .semantics { heading() }, color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    val isSelected = value == selected
                    DropdownMenuItem(
                        text = { Text(value, color = Ink, fontFamily = ManropeFamily) },
                        leadingIcon = swatch?.invoke(value)?.let { color ->
                            { Box(Modifier.size(16.dp).background(color, CircleShape).border(1.dp, Ink.copy(alpha = .24f), CircleShape)) }
                        },
                        trailingIcon = if (isSelected) {
                            { CompletionTick(tint = Ink) }
                        } else null,
                        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)).semantics { this.selected = isSelected },
                        onClick = {
                            expanded = false
                            choose(value)
                        }
                    )
                }
            }
        }
    }
}


@Composable
private fun SettingsGlassFinish(finish: Float, update: (Float) -> Unit, save: () -> Unit, label: String = "Glass finish") {
    val styles = GlassFinish.entries
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Glass finish", color = Ink, fontFamily = ManropeFamily)
        SettingsSlider(
            value = finish,
            onValueChange = update,
            onValueChangeFinished = save,
            valueRange = 0f..styles.lastIndex.toFloat(),
            modifier = Modifier.weight(1f).semantics {
                contentDescription = label
                stateDescription = styles[finish.roundToInt()].label
            }
        )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        styles.forEach { style ->
            val current = style.ordinal == finish.roundToInt()
            Box(
                Modifier.weight(1f).heightIn(min = SettingsTouchTarget)
                    .clip(RoundedCornerShape(SettingsControlRadius))
                    .semantics { selected = current }
                    .appHapticClickable {
                        update(style.ordinal.toFloat())
                        save()
                    }
                    .padding(vertical = 8.dp)
                    .then(if (current) Modifier.settingsControlSurface() else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Text(style.label, color = if (current) Ink else Muted, fontSize = 12.sp,
                    fontFamily = ManropeFamily, fontWeight = if (current) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }

}

@Composable
private fun SettingsWallpaperOpacity(
    opacity: Float,
    update: (Float) -> Unit,
    save: () -> Unit,
    minimum: Float,
    label: String,
    description: String
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily)
        Text("${(opacity * 100).roundToInt()}%", color = Ink, fontSize = 12.sp, fontFamily = PlexMonoFamily)
    }
    SettingsSlider(value = opacity, onValueChange = update, valueRange = minimum..1f,
        onValueChangeFinished = save, modifier = Modifier.semantics { contentDescription = description })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalHomeGlass.current
    val active = when {
        !glass -> ActionNavy
        LocalDarkAppearance.current -> Color(0xffe0e0e0)
        else -> Ink.copy(alpha = .74f)
    }
    val inactive = when {
        glass -> settingsValuePillFill()
        LocalDarkAppearance.current -> FBorder
        else -> Accent.copy(alpha = .15f)
    }
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        modifier = modifier.fillMaxWidth(),
        thumb = {
            Box(Modifier.size(20.dp).then(if (glass) {
                Modifier.glassControlHighlight()
            } else {
                Modifier.background(active, CircleShape).border(2.dp, Color.White, CircleShape)
            }))
        },
        track = {
            Box(Modifier.fillMaxWidth().height(if (glass) 8.dp else 6.dp).clip(CircleShape)
                .then(if (glass) Modifier.dayHomeGlass(4.dp, Paper, horizontalEdgeHighlights = true)
                    else Modifier.background(inactive))) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().then(if (glass) {
                    Modifier.background(sliderGlassHighlight(active), CircleShape)
                } else Modifier.background(active, CircleShape)))
            }
        }
    )
}

private fun sliderGlassHighlight(tint: Color) = androidx.compose.ui.graphics.Brush.verticalGradient(
    0f to Color.White.copy(alpha = .42f),
    .24f to tint.copy(alpha = .27f),
    .70f to tint.copy(alpha = .17f),
    1f to Color.White.copy(alpha = .23f)
)

@Composable
internal fun CollectionTopControls(
    kind: String, filters: CollectionFilter, tasks: List<TaskWithRelatedNames>,
    deletedTasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>, today: LocalDate, collapse: Boolean,
    vm: MainViewModel, floating: Boolean, back: () -> Unit, openLibrary: () -> Unit
) {
    val sort: @Composable () -> Unit = {
        CollectionViewMenu(kind, filters, tasks, deletedTasks, projects, notes, today,
            collapse, vm::updateCollapseTaskGroupsByDefault)
    }
    if (floating) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LibraryTrigger(onClick = openLibrary)
            Spacer(Modifier.weight(1f))
            sort()
        }
    } else LibraryBack("\u2190 DAY THREAD", back, trailing = sort)
}

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.libraryCollectionItems(
    kind: String, tasks: List<TaskWithRelatedNames>, deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>, notes: List<NoteWithRelatedNames>, deletedNotes: List<NoteWithRelatedNames>, plan: DayPlan,
    filters: CollectionFilter, visit: (String) -> Unit, back: () -> Unit,
    complete: (TaskWithRelatedNames) -> Unit,
    selection: CollectionSelection,
    applySelection: (CollectionBatchAction, Set<String>) -> Unit,
    hasFloatingNav: Boolean,
    today: LocalDate,
    collapseTaskGroupsByDefault: Boolean,
    vm: MainViewModel,
    onChanged: () -> Unit,
    pinnedBackground: @Composable () -> Modifier,
    schedule: (TaskWithRelatedNames, LocalDate) -> Unit,
    focusedMinutes: (String) -> Int?
) {
    val taskMatches = if (kind == "All tasks") {
        val source = if (filters.selection == "Archived") deletedTasks else tasks
        val noteFilter = filters.taskNote
        val linkedIds = if (noteFilter == null) emptySet() else notes.asSequence()
            .filter { noteFilter == "with" || noteFilter == "without" || it.note.id == noteFilter }
            .flatMap { it.note.links().asSequence() }
            .toSet()
        val sort = if (filters.selection == "Due") {
            queueComparator(filters.taskSort, compareBy<TaskWithRelatedNames> { it.task.dueEndDate ?: it.task.dueStartDate }
                .thenBy { it.task.createdTime })
        } else queueComparator(filters.taskSort)
        source.filter { entry ->
            matchesTask(entry, filters, today.toString()) &&
                (noteFilter == null || (entry.task.id in linkedIds) == (noteFilter != "without"))
        }.sortedWith(sort)
    } else emptyList()
    val todayEssentialId = if (filters.selection == "Today") tasks.firstOrNull { entry ->
        entry.task.isScheduledOn(today.toString()) &&
            TaskPriority.from(entry.task.priority) == TaskPriority.Essential
    }?.task?.id else null
    val projectMatches = if (kind == "Projects") projects.filter { entry ->
        (filters.selection == "All" || entry.collectionStatus() == filters.selection) &&
            (filters.date.isEmpty() || entry.project.endDate == filters.date) &&
            (filters.taskPriority == null || entry.project.priority.equals(filters.taskPriority, ignoreCase = true))
    } else emptyList()
    val noteMatches = if (kind == "Notes") {
        val source = if (filters.selection == "Archived") deletedNotes else notes
        source.filter { (filters.selection != "Favorites" || it.note.isPinned) &&
            (filters.project.isEmpty() || it.note.projectId == filters.project) &&
            (filters.date.isEmpty() || it.note.editedDay().toString() == filters.date)
        }
    } else emptyList()
    item(key = "collection-header") {
        when (kind) {
            "All tasks" -> TasksSummary(tasks, today)
            "Projects" -> CollectionSummary("Projects", projects.count { it.project.archivedAt == null }, listOf(
                "ACTIVE" to projects.count { it.collectionStatus() == "Active" },
                "DONE" to projects.count { it.collectionStatus() == "Done" },
                "ARCHIVED" to projects.count { it.collectionStatus() == "Archived" }
            ))
            "Notes" -> CollectionSummary("Notes", notes.size, listOf(
                "FAVORITES" to notes.count { it.note.isPinned },
                "LOCKED" to notes.count { it.note.isEncrypted },
                "ARCHIVED" to deletedNotes.size
            ))
        }
    }

    val collectionFilterLabels = if (kind == "Projects" || kind == "Notes") buildList {
        if (filters.selection != "All") add(filters.selection)
        if (kind == "Projects") filters.taskPriority?.let { add(it) }
        if (kind == "Notes" && filters.project.isNotEmpty()) {
            add(projects.firstOrNull { it.project.id == filters.project }?.project?.name ?: "Selected project")
        }
        if (filters.date.isNotEmpty()) {
            add(runCatching { LocalDate.parse(filters.date).format(TaskGroupDateFormat) }.getOrDefault(filters.date))
        }
    } else emptyList()

    if (!selection.active) stickyHeader(key = "collection-controls") {
        Column(
            Modifier.fillMaxWidth().then(pinnedBackground()).pointerInput(Unit) {}
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CollectionTabs(kind, filters, onChanged)
            if (collectionFilterLabels.isNotEmpty()) {
                val showing = if (kind == "Projects") projectMatches.size else noteMatches.size
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.FilterList, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
                    Text(
                        "$showing shown · ${collectionFilterLabels.joinToString(" · ")}",
                        color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp
                    )
                }
            }
        }
    }
    if (selection.active) stickyHeader(key = "collection-selection") {
        val available = when (kind) {
            "All tasks" -> taskMatches.mapTo(mutableSetOf()) { it.task.id }
            "Projects" -> projectMatches.mapTo(mutableSetOf()) { it.project.id }
            else -> noteMatches.mapTo(mutableSetOf()) { it.note.id }
        }
        val selected = selection.ids
        val eligible = when (kind) {
            "All tasks" -> {
                val entries = taskMatches.map { it.task }.filter { it.id in selected }
                mapOf(
                    CompleteTasks to entries.filter { it.deletedAt == null && it.status != "Done" }.mapTo(mutableSetOf()) { it.id },
                    ReopenTasks to entries.filter { it.deletedAt == null && it.status == "Done" }.mapTo(mutableSetOf()) { it.id },
                    ArchiveTasks to entries.filter { it.deletedAt == null }.mapTo(mutableSetOf()) { it.id },
                    RestoreTasks to entries.filter { it.deletedAt != null }.mapTo(mutableSetOf()) { it.id }
                )
            }
            "Projects" -> {
                val entries = projectMatches.map { it.project }.filter { it.id in selected }
                mapOf(
                    ArchiveProjects to entries.filter { it.archivedAt == null }.mapTo(mutableSetOf()) { it.id },
                    RestoreProjects to entries.filter { it.archivedAt != null }.mapTo(mutableSetOf()) { it.id }
                )
            }
            else -> {
                val entries = noteMatches.map { it.note }.filter { it.id in selected }
                mapOf(
                    FavoriteNotes to entries.filter { it.deletedAt == null && !it.isPinned }.mapTo(mutableSetOf()) { it.id },
                    UnfavoriteNotes to entries.filter { it.deletedAt == null && it.isPinned }.mapTo(mutableSetOf()) { it.id },
                    ArchiveNotes to entries.filter { it.deletedAt == null }.mapTo(mutableSetOf()) { it.id },
                    RestoreNotes to entries.filter { it.deletedAt != null }.mapTo(mutableSetOf()) { it.id }
                )
            }
        }
        CollectionSelectionBar(selection, available, eligible.filterValues { it.isNotEmpty() }, applySelection)
    }

    when (kind) {
        "All tasks" -> {
            val matches = taskMatches
            val groups = when (filters.taskGroup) {
                TaskGroup.Date -> matches.groupBy { it.task.dueStartDate.orEmpty() }
                    .toSortedMap(compareBy<String> { it.isBlank() }.thenBy { it })
                    .map { (date, entries) ->
                        val label = when {
                            date.isBlank() -> "Unscheduled"
                            date.substringBefore('-') == today.year.toString() -> shortDate(date)
                            else -> runCatching { LocalDate.parse(date).format(TaskGroupDateFormat) }.getOrDefault(date)
                        }
                        TaskSection(date, label, entries)
                    }
                TaskGroup.Project -> matches.groupBy { it.task.projectId to it.projectName }
                    .entries.sortedBy { it.key.second.orEmpty().lowercase() }
                    .map { (project, entries) ->
                        TaskSection(project.first.orEmpty(), project.second ?: if (project.first == null) "Personal" else "Project", entries)
                    }
                TaskGroup.Priority -> matches.groupBy { taskPriorityText(it.task.priority) }
                    .entries.sortedBy { priorityGroupRank(it.key) }
                    .map { (priority, entries) ->
                        TaskSection(priority, priority, entries)
                    }
                TaskGroup.Status -> matches.groupBy { it.task.status }
                    .entries.sortedBy { (status, _) -> status == "Done" }
                    .map { (status, entries) -> TaskSection(status, status, entries) }
                TaskGroup.None -> {
                    if (filters.selection == "Today") listOf(TaskSection("today", null, matches)) else {
                        val (done, open) = matches.partition { it.task.status == "Done" }
                        listOf(
                            TaskSection("open", null, open),
                            TaskSection("done", "Completed".takeIf { filters.selection == "All" }, done)
                        )
                    }
                }
            }
            groups.filter { it.entries.isNotEmpty() }.forEach { section ->
                val expanded = collectionSectionExpanded("task", section, filters, collapseTaskGroupsByDefault)
                if (expanded) {
                    items(section.entries, key = { "library-task-${it.task.id}" }, contentType = { "library-task" }) { entry ->
                        val queueStatus = when (filters.selection) {
                            "Inbox" -> inboxWaitingLabel(entry.task.createdTime, today)
                            "Due" -> overdueAgeLabel(entry, today)
                            else -> null
                        }
                        val isDone = entry.task.status == "Done"
                        val showScheduleActions = !isDone && filters.selection in setOf("All", "Inbox")
                        LibraryTaskRow(entry, isDone = isDone, open = { visit("Task/${entry.task.id}") },
                            focus = { visit("Energy/${entry.task.id}") }, complete = { complete(entry) },
                            today = today, plan = plan, vm = vm, selection = selection,
                            todayEssential = entry.task.id == todayEssentialId,
                            overdue = filters.selection == "Due",
                            selectionName = filters.selection,
                            queueStatus = queueStatus,
                            focusedMinutes = focusedMinutes(entry.task.id),
                            scheduleActions = if (showScheduleActions) {
                                { QueueScheduleActions(today, entry, visit, schedule,
                                    waitingLabel = queueStatus.takeIf { filters.selection == "Inbox" },
                                    showMoveToday = filters.selection == "Inbox") }
                            } else null
                        )
                    }
                }
            }
            if (matches.isEmpty()) item {
                val hasFilters = filters.taskProject != null || filters.taskPriority != null || filters.taskNote != null ||
                    (filters.date.isNotEmpty() && filters.selection !in setOf("Today", "Inbox"))
                BodyCaption(if (hasFilters) "No tasks match these filters." else when (filters.selection) {
                    "Today" -> "Nothing scheduled for today."
                    "Due" -> "You’re caught up."
                    "Inbox" -> "No unscheduled tasks."
                    "Open" -> "No open tasks."
                    "Done" -> "No completed tasks."
                    "Archived" -> "No archived tasks."
                    else -> "No tasks yet."
                })
            }
        }
        "Projects" -> {
            val matches = projectMatches
            val byName = compareBy<ProjectWithStats, String>(String.CASE_INSENSITIVE_ORDER) { it.project.name }
            val sorted = when (filters.collectionSort) {
                CollectionSort.Date -> matches.sortedWith(compareBy<ProjectWithStats> { it.project.endDate ?: "9999" }.then(byName))
                CollectionSort.Recent -> matches.sortedByDescending { it.project.lastEditedTime }
                CollectionSort.Priority -> matches.sortedWith(compareBy<ProjectWithStats> {
                    priorityGroupRank(it.project.priority.orEmpty())
                }.then(byName))
                else -> if (filters.targetSort && filters.collectionSort == null)
                    matches.sortedWith(compareBy<ProjectWithStats> { it.project.endDate ?: "9999" }.then(byName))
                else matches.sortedWith(byName)
            }
            val groups = when (filters.taskGroup) {
                TaskGroup.Date -> sorted.groupBy { it.project.endDate.orEmpty() }.toSortedMap(compareBy<String> { it.isBlank() }.thenBy { it })
                    .map { (date, entries) -> TaskSection(date, date.takeIf(String::isNotBlank)?.let(::shortDate) ?: "No target date", entries) }
                TaskGroup.Priority -> sorted.groupBy { it.project.priority.orEmpty().lowercase() }.entries.sortedBy { priorityGroupRank(it.key) }
                    .map { (priority, entries) -> TaskSection(priority, priority.replaceFirstChar { it.titlecase() }.ifEmpty { "No priority" }, entries) }
                TaskGroup.Status -> sorted.groupBy { it.collectionStatus() }.toSortedMap()
                    .map { (status, entries) -> TaskSection(status, status, entries) }
                else -> listOf(TaskSection("all", null, sorted))
            }
            groups.forEach { section ->
                if (collectionSectionExpanded("project", section, filters, collapseTaskGroupsByDefault)) {
                    items(section.entries, key = { "library-project-${it.project.id}" }, contentType = { "library-project" }) { entry ->
                        ProjectCollectionRow(entry, selection) { visit("Project/${entry.project.id}") }
                    }
                }
            }
            if (matches.isEmpty()) item { BodyCaption("No projects match this view.") }
        }
        "Notes" -> {
            val matches = noteMatches
            val sorted = when (filters.collectionSort) {
                CollectionSort.Name -> matches.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.note.collectionTitle() })
                CollectionSort.Oldest -> matches.sortedBy { it.note.lastEditedTime }
                else -> matches.sortedByDescending { it.note.lastEditedTime }
            }
            val groups = when (filters.taskGroup) {
                TaskGroup.Date -> sorted.groupBy { it.note.editedDay() }.toSortedMap(reverseOrder())
                    .map { (date, entries) -> TaskSection(date.toString(), shortDate(date.toString()), entries) }
                TaskGroup.Project -> sorted.groupBy { it.note.projectId to it.projectName }.entries
                    .sortedBy { it.key.second.orEmpty().lowercase() }
                    .map { (project, entries) -> TaskSection(project.first.orEmpty(), project.second ?: "Personal", entries) }
                TaskGroup.Status -> sorted.groupBy { it.note.isPinned }.entries.sortedByDescending { it.key }
                    .map { (favorite, entries) -> TaskSection(favorite.toString(), if (favorite) "Favorites" else "Other notes", entries) }
                else -> listOf(TaskSection("all", null, sorted))
            }
            groups.forEach { section ->
                if (collectionSectionExpanded("note", section, filters, collapseTaskGroupsByDefault)) {
                    items(section.entries, key = { "library-note-${it.note.id}" }, contentType = { "library-note" }) { entry ->
                        NoteCollectionRow(entry, filters.selection == "Archived", selection) { visit("Note/${entry.note.id}") }
                    }
                }
            }
            if (matches.isEmpty()) item { BodyCaption("No notes match this view.") }
        }
    }
}

private fun ProjectWithStats.collectionStatus() = when {
    project.archivedAt != null -> "Archived"
    project.status.equals("DONE", true) || (totalTasks > 0 && completedTasks == totalTasks) -> "Done"
    else -> "Active"
}

private fun Note.editedDay(): LocalDate =
    java.time.Instant.ofEpochMilli(lastEditedTime).atZone(java.time.ZoneId.systemDefault()).toLocalDate()

private fun Note.collectionTitle() = if (isEncrypted) "Locked note" else title.ifBlank { "Untitled" }

private data class TaskSection<T>(val id: String, val title: String?, val entries: List<T>)

private fun LazyListScope.collectionSectionExpanded(
    kind: String, section: TaskSection<*>, filters: CollectionFilter, collapseByDefault: Boolean
): Boolean {
    val title = section.title ?: return true
    val key = filters.taskGroup to section.id
    val overridden = key in filters.taskGroupExpansionOverrides
    val expanded = (filters.taskGroup == TaskGroup.None || !collapseByDefault) != overridden
    item(key = "library-$kind-section-${key.first}-${key.second}", contentType = "library-section") {
        TaskGroupHeader(title, section.entries.size, expanded) {
            filters.taskGroupExpansionOverrides = if (overridden) filters.taskGroupExpansionOverrides - key
            else filters.taskGroupExpansionOverrides + key
        }
    }
    return expanded
}

@Composable
private fun TasksSummary(tasks: List<TaskWithRelatedNames>, today: LocalDate) {
    val open = tasks.filter { it.task.status != "Done" }
    val date = today.toString()
    CollectionSummary("Tasks", tasks.size, listOf(
        "OPEN" to open.size,
        "DUE" to open.count { it.task.isOverdueOn(date) },
        "INBOX" to open.count { it.task.dueStartDate.isNullOrBlank() }
    ))
}

@Composable
private fun CollectionSummary(title: String, total: Int, counts: List<Pair<String, Int>>) {
    val countTopInset = with(LocalDensity.current) { 8.sp.toDp() }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) { DayThreadHeading(title) }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Heading(total.toString())
                Caption("TOTAL "+title.uppercase())
            }
            Column(
                Modifier.width(IntrinsicSize.Max).fillMaxHeight().padding(top = countTopInset),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                counts.forEach { (label, count) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Caption(label, Modifier.weight(1f))
                        Caption(count.toString())
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollectionTabs(kind: String, filters: CollectionFilter, onChanged: () -> Unit) {
    val tabs = when (kind) {
        "Projects" -> listOf("All", "Active", "Done")
        "Notes" -> listOf("All", "Favorites")
        else -> listOf("Today", "All", "Due", "Inbox")
    }
    val extraTabs = if (kind == "All tasks") listOf("Open", "Done", "Archived") else listOf("Archived")
    val selected = filters.selection
    var expanded by remember { mutableStateOf(false) }
    ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                LibraryTabs(tabs, selected, grouped = true) {
                    if (filters.selection != it) {
                        filters.selection = it
                        onChanged()
                    }
                }
            }
            Box {
                val active = selected in extraTabs
                Box(
                    Modifier.width(if (active) 88.dp else 48.dp).height(48.dp)
                        .semantics { stateDescription = if (active) selected else "" }
                        .clip(RoundedCornerShape(HomeControlRadius))
                        .appHapticClickable(role = Role.Button) { expanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        Modifier.fillMaxWidth().height(40.dp)
                            .then(if (active) Modifier.glassAwareButtonBackground(HomeControlRadius, ActionFill) else Modifier)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (active) {
                            Text(selected, color = ActionLabel, fontFamily = ManropeFamily, fontSize = 11.sp,
                                modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Outlined.MoreHoriz, if (kind == "All tasks") "More task views" else "More ${kind.lowercase()} views", tint = if (active) ActionLabel else Ink,
                            modifier = Modifier.size(16.dp))
                    }
                }
                ThreadDropdownMenu(expanded, { expanded = false }, containerColor = Paper, radius = 16.dp) {
                    extraTabs.forEach { tab ->
                        TaskViewMenuOption(tab, selected = tab == selected) {
                            if (filters.selection != tab) {
                                filters.selection = tab
                                onChanged()
                            }
                            expanded = false
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskGroupHeader(title: String, count: Int, expanded: Boolean, toggle: () -> Unit) {
    Row(
        Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 48.dp)
            .semantics { heading(); stateDescription = if (expanded) "Expanded" else "Collapsed" }
            .clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClick = toggle)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily,
            fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 23.sp)
        Caption(count.toString())
        Icon(if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
            null, tint = Muted, modifier = Modifier.size(20.dp))
    }
}

private val TaskGroupDateFormat = DateTimeFormatter.ofPattern("MMM d, uuuu")

internal enum class TaskGroup(val label: String) {
    None("None"), Date("Date"), Project("Project"), Priority("Priority"), Status("Status")
}

@Composable
private fun CollectionViewMenu(
    kind: String,
    filters: CollectionFilter,
    tasks: List<TaskWithRelatedNames>,
    deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>,
    today: LocalDate,
    collapseTaskGroupsByDefault: Boolean,
    updateCollapseTaskGroupsByDefault: (Boolean) -> Unit
) {
    var page by remember { mutableStateOf<String?>(null) }
    val openDatePicker = LocalThemedDatePicker.current
    val isTasks = kind == "All tasks"
    val isNotes = kind == "Notes"
    val sortOptions = if (isNotes) listOf(CollectionSort.Recent, CollectionSort.Oldest, CollectionSort.Name)
        else listOf(CollectionSort.Name, CollectionSort.Date, CollectionSort.Priority, CollectionSort.Recent)
    val selectedSort = filters.collectionSort ?: when {
        isNotes -> CollectionSort.Recent
        filters.targetSort -> CollectionSort.Date
        else -> CollectionSort.Name
    }
    val groupOptions = when (kind) {
        "Notes" -> listOf(TaskGroup.None, TaskGroup.Date, TaskGroup.Project, TaskGroup.Status)
        "Projects" -> listOf(TaskGroup.None, TaskGroup.Date, TaskGroup.Priority, TaskGroup.Status)
        else -> TaskGroup.entries
    }
    val projectOptions = remember(isTasks, tasks, deletedTasks, projects) {
        if (!isTasks) projects.map { it.project.id to it.project.name }.sortedBy { it.second.lowercase() }
        else (tasks + deletedTasks).filter { it.task.projectId != null }
            .associate { it.task.projectId to (it.projectName ?: "Project") }
            .toList().sortedBy { it.second.lowercase() }
    }
    val project = if (isTasks) filters.taskProject else filters.project.ifBlank { null }
    val projectLabel = when (project) {
        null -> "All projects"
        "" -> "Personal"
        else -> projectOptions.firstOrNull { it.first == project }?.second ?: "Project"
    }
    val noteTitle: (NoteWithRelatedNames) -> String = { it.note.title.ifBlank { "Untitled note" } }
    val noteOptions = remember(notes) {
        notes.filter { !it.note.isEncrypted && it.note.links().isNotEmpty() }
            .sortedBy { noteTitle(it).lowercase() }
    }
    val noteChoices = listOf(null to "Any", "with" to "With notes", "without" to "Without notes")
    val noteLabel = noteChoices.firstOrNull { it.first == filters.taskNote }?.second
        ?: noteOptions.firstOrNull { it.note.id == filters.taskNote }?.let(noteTitle)
        ?: "Linked note"
    Box {
        CollectionSortButton { page = "View" }
        ThreadDropdownMenu(
            expanded = page != null,
            onDismissRequest = { page = null },
            containerColor = Paper,
            radius = 16.dp,
            modifier = Modifier.width(244.dp)
        ) {
            if (page != null && page != "View") {
                CollectionMenuBack(page.orEmpty()) { page = "View" }
            }
            when (page) {
                "Sort" -> if (isTasks) QueueSort.entries.forEach { sort ->
                    TaskViewMenuOption(sort.label, selected = sort == filters.taskSort) {
                        filters.taskSort = sort
                        page = null
                    }
                } else sortOptions.forEach { sort ->
                    TaskViewMenuOption(sort.label, selected = sort == selectedSort) {
                        filters.collectionSort = sort
                        page = null
                    }
                }
                "Group by" -> {
                    groupOptions.forEach { group ->
                        TaskViewMenuOption(group.label, selected = group == filters.taskGroup) {
                            if (filters.taskGroup != group) filters.taskGroupExpansionOverrides = emptySet()
                            filters.taskGroup = group
                            page = null
                        }
                    }
                    TasksDivider(Modifier.padding(horizontal = 16.dp))
                    CollectionCollapseOption(collapseTaskGroupsByDefault) {
                        filters.taskGroupExpansionOverrides = emptySet()
                        updateCollapseTaskGroupsByDefault(!collapseTaskGroupsByDefault)
                    }
                }
                "Project" -> (listOf(null to "All projects") + (if (isTasks) listOf("" to "Personal") else emptyList()) + projectOptions).forEach { (id, name) ->
                    TaskViewMenuOption(name, selected = id == project) {
                        if (isTasks) filters.taskProject = id else filters.project = id.orEmpty()
                        page = null
                    }
                }
                "Priority" -> (listOf(null to "All priorities") +
                    (if (isTasks) TaskPriorityOptions else listOf("High", "Medium", "Low")).map { it to it })
                    .forEach { (priority, label) ->
                        TaskViewMenuOption(label, selected = priority == filters.taskPriority) {
                            filters.taskPriority = priority
                            page = null
                        }
                    }
                "Notes" -> {
                    noteChoices.forEach { (id, label) ->
                        TaskViewMenuOption(label, selected = id == filters.taskNote) {
                            filters.taskNote = id
                            page = null
                        }
                    }
                    if (noteOptions.isNotEmpty()) TasksMenuHeading("Linked notes", divider = true)
                    noteOptions.forEach { entry ->
                        TaskViewMenuOption(
                            noteTitle(entry),
                            selected = entry.note.id == filters.taskNote,
                            detail = listOfNotNull(entry.projectName, entry.taskName).joinToString(" · ").ifBlank { null }
                        ) {
                            filters.taskNote = entry.note.id
                            page = null
                        }
                    }
                }
                else -> {
                    TasksMenuHeading("Sort")
                    TasksMenuLink(if (isTasks) filters.taskSort.label else selectedSort.label) { page = "Sort" }
                    TasksMenuHeading("Group by", divider = true)
                    TasksMenuLink(filters.taskGroup.label) { page = "Group by" }
                    TasksMenuHeading("Filters", divider = true)
                    if (isTasks || isNotes) TasksMenuLink("Project", projectLabel) { page = "Project" }
                    if (!isNotes) TasksMenuLink("Priority", filters.taskPriority ?: "All priorities") { page = "Priority" }
                    if (isTasks) TasksMenuLink("Notes", noteLabel) { page = "Notes" }
                    if (filters.selection !in setOf("Today", "Inbox")) {
                        val dateLabel = filters.date.takeIf(String::isNotBlank)?.let(::shortDate) ?: "All dates"
                        TasksMenuLink(if (isNotes) "Edited date" else if (isTasks) "Date" else "Target date", dateLabel) {
                            page = null
                            openDatePicker(filters.date.takeIf(String::isNotBlank)?.let(LocalDate::parse) ?: today) {
                                filters.date = it.toString()
                            }
                        }
                        if (filters.date.isNotEmpty()) {
                            TaskViewMenuOption("Clear date") {
                                filters.date = ""
                                page = null
                            }
                        }
                    }
                    if (project != null || filters.taskPriority != null || filters.taskNote != null || filters.date.isNotEmpty()) {
                        TaskViewMenuOption("Clear all filters") {
                            filters.taskProject = null
                            filters.project = ""
                            filters.taskPriority = null
                            filters.taskNote = null
                            filters.date = ""
                            page = null
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollectionSortButton(open: () -> Unit) {
    Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable(role = Role.Button) { open() },
        contentAlignment = Alignment.CenterStart) {
        ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
            Row(Modifier.heightIn(min = 32.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Tune, null, tint = Ink, modifier = Modifier.size(16.dp))
                Text("Sort & filter", color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp)
                Icon(Icons.Outlined.KeyboardArrowDown, null, tint = Ink, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
internal fun CollectionMenuBack(label: String, back: () -> Unit) {
    DropdownMenuItem(
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
        text = { Text(label, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.SemiBold) },
        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to Sort & filter", tint = Ink) },
        onClick = rememberAppHapticAction { back() }
    )
    TasksDivider(Modifier.padding(horizontal = 16.dp))
}

@Composable
internal fun CollectionCollapseOption(checked: Boolean, toggle: () -> Unit) {
    val toggleDefault = rememberAppHapticAction(toggle)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clip(RoundedCornerShape(HomeControlRadius))
            .toggleable(checked, role = Role.Checkbox, onValueChange = { toggleDefault() })
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Collapse groups by default", Modifier.weight(1f), color = Ink,
            fontFamily = ManropeFamily, fontSize = 13.sp)
        TaskCheckboxMark(checked)
    }
}

@Composable
internal fun TasksDivider(modifier: Modifier = Modifier, color: Color = compactListDividerColor()) {
    HorizontalDivider(modifier, thickness = with(LocalDensity.current) { 1.toDp() }, color = color)
}

@Composable
internal fun TasksMenuHeading(label: String, divider: Boolean = false) {
    if (divider) TasksDivider(Modifier.padding(horizontal = 16.dp))
    Text(
        label,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp).semantics { heading() },
        color = Muted,
        fontFamily = ManropeFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp
    )
}

@Composable
internal fun TasksMenuLink(label: String, value: String? = null, onClick: () -> Unit) {
    DropdownMenuItem(
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
                if (value != null) {
                    Text(
                        value,
                        modifier = Modifier.weight(1f),
                        color = Muted,
                        fontFamily = ManropeFamily,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }
            }
        },
        trailingIcon = {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Muted, modifier = Modifier.size(16.dp))
        },
        onClick = rememberAppHapticAction(onClick)
    )
}

@Composable
internal fun TaskViewMenuOption(label: String, selected: Boolean = false, detail: String? = null, onClick: () -> Unit) {
    DropdownMenuItem(
        modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
        text = {
            Column(Modifier.padding(vertical = if (detail == null) 0.dp else 6.dp)) {
                Text(label, color = Ink, fontFamily = ManropeFamily)
                if (detail != null) Text(detail, color = Muted, fontFamily = ManropeFamily,
                    fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        },
        trailingIcon = if (selected) ({ CompletionTick(Ink) }) else null,
        onClick = rememberAppHapticAction(onClick)
    )
}

internal fun Task.isScheduledOn(date: String): Boolean =
    dueStartDate?.takeIf(String::isNotBlank)?.let { it <= date && date <= (dueEndDate ?: it) } == true

internal fun Task.isOverdueOn(date: String): Boolean =
    status != "Done" && dueStartDate?.takeIf(String::isNotBlank)?.let { (dueEndDate ?: it) < date } == true

private fun overdueAgeLabel(entry: TaskWithRelatedNames, today: LocalDate): String {
    val task = entry.task
    val due = runCatching { LocalDate.parse(task.dueEndDate ?: task.dueStartDate) }.getOrNull()
    return due?.let { "${java.time.temporal.ChronoUnit.DAYS.between(it, today)}d due" } ?: "Due"
}

private fun matchesTask(item: TaskWithRelatedNames, filters: CollectionFilter, today: String): Boolean {
    val task = item.task
    if (filters.taskProject != null && task.projectId.orEmpty() != filters.taskProject) return false
    if (filters.taskPriority != null && taskPriorityText(task.priority) != taskPriorityText(filters.taskPriority.orEmpty())) return false
    when (filters.selection) {
        "Today" -> return task.isScheduledOn(today)
        "Inbox" -> return task.status != "Done" && task.dueStartDate.isNullOrBlank()
        "Due" -> if (!task.isOverdueOn(today)) return false
        "Open" -> if (task.status == "Done") return false
        "Done" -> if (task.status != "Done") return false
    }
    return filters.date.isEmpty() || task.isScheduledOn(filters.date)
}

@Composable
private fun LibraryTaskRow(item: TaskWithRelatedNames, isDone: Boolean, open: () -> Unit, focus: () -> Unit, complete: () -> Unit,
    today: LocalDate, plan: DayPlan, vm: MainViewModel, selection: CollectionSelection,
    todayEssential: Boolean,
    overdue: Boolean,
    selectionName: String,
    queueStatus: String? = null,
    focusedMinutes: Int? = null,
    scheduleActions: (@Composable () -> Unit)? = null
) {
    val task = item.task
    val archived = task.deletedAt != null
    val schedule = task.scheduleDateTimeLabel(LocalUse24HourTime.current)
    val completedAt = task.completedAt ?: plan.completedAt(task.id).takeIf { it > 0 }
    val hasDate = !task.dueStartDate.isNullOrBlank() || !task.dueEndDate.isNullOrBlank()

    val glass = LocalHomeGlass.current
    val feedback = LocalThreadFeedback.current
    if (!selection.active) {
        TrailTaskEntry(
            task = task,
            open = { if (selectionName != "Done") open() },
            toggle = complete,
            connectsNext = false,
            priority = {
                if (isDone || selectionName in setOf("Done", "Archived")) {
                    PriorityText(task.priority, todayEssential = todayEssential)
                } else {
                    HomePriorityDropdown(task.priority, todayEssential = todayEssential) { priority ->
                        vm.setTaskPriority(task.id, priority) { saved ->
                            if (!saved) feedback("Couldn’t update priority. Try again.")
                        }
                    }
                }
            },
            schedule = {
                if (archived && task.deletedAt != null) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        Caption("Archived ${collectionTimestamp(task.deletedAt)}")
                    }
                } else if (isDone && completedAt != null) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        val details = listOf(collectionTimestamp(completedAt), focusedMinutes?.let { "$it m focused" })
                            .filterNotNull().joinToString(" · ")
                        Caption(details)
                    }
                } else if (schedule != null && !archived && !isDone) {
                    TaskRowScheduleEditor(task, today, vm) { edit -> TrailScheduleLink(schedule, edit) }
                } else if (!archived && !isDone && schedule == null && selectionName in setOf("All", "Inbox", "Open")) {
                    TaskRowScheduleEditor(task, today, vm) { edit -> TrailScheduleLink("Choose a date", edit) }
                } else {
                    Spacer(Modifier.weight(1f))
                }
            },
            focusAction = {
                if (!isDone && !archived) TaskFocusButton(iconOnly = true, focus = focus)
            },
            completionAction = {
                if (archived) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
                            .appHapticClickable(role = Role.Button, onClick = open),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.ChevronRight, "Open archived task", tint = Ink, modifier = Modifier.size(18.dp))
                    }
                } else if (selectionName == "Done") TaskCheckboxMark(true)
                else TaskCompletionCheckbox(task, onToggle = complete)
            },
            titleEnabled = selectionName != "Done",
            rowBottomPadding = if (selectionName in setOf("Due", "Inbox")) {
                0.dp
            } else null,
            actions = {
                if (!archived && !isDone && overdue) {
                    TaskRowScheduleEditor(task, today, vm) { edit ->
                        PastTaskMoveActions(task, today, plan, vm, feedback, edit,
                            showChooseDate = false, leadingLabel = queueStatus)
                    }
                } else if (scheduleActions != null) scheduleActions()
                if (focusedMinutes != null) Caption("${focusedMinutes}m focused")
            }
        )
        return
    }
    Column(
        Modifier.fillMaxWidth().threadItemGlass()
            .then(if (selection.active) Modifier.collectionItemClick(task.id, selection, open = open) else Modifier)
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .then(if (!selection.active) Modifier.collectionItemClick(task.id, selection, open = open) else Modifier)
                .padding(vertical = 8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    PriorityText(task.priority)
                    if (TaskPriority.from(task.priority) == TaskPriority.Essential) {
                        EssentialTaskStar(todayEssential = todayEssential, completed = isDone)
                    }
                }
                val rowTimestamp = when {
                    archived && task.deletedAt != null -> "Archived ${collectionTimestamp(task.deletedAt)}"
                    isDone && completedAt != null -> listOf(collectionTimestamp(completedAt), focusedMinutes?.let { "$it m focused" })
                        .filterNotNull().joinToString(" · ")
                    else -> null
                }
                if (rowTimestamp != null) {
                    Text(rowTimestamp, color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ItemIconTitle(task.emoji, Modifier.weight(1f)) {
                    Text(task.taskName, color = Ink, fontFamily = ManropeFamily,
                        fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 27.sp)
                }
                if (selection.active) TaskCheckboxMark(task.id in selection.ids)
            }
            if (selectionName == "Inbox" && queueStatus != null) Caption(queueStatus)
            if (focusedMinutes != null) Caption("${focusedMinutes}m focused")
        }
        if (selection.active && schedule != null) BodyCaption(schedule, Modifier.padding(bottom = 8.dp))
        if (!selection.active) BoxWithConstraints(Modifier.fillMaxWidth()) {
            val iconOnlyFocus = !isDone && !archived && taskFocusLabelCrowdsActions(
                maxWidth, schedule, hasDate, scheduleActions != null, task.projectId == null
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (schedule != null && (hasDate || scheduleActions == null)) {
                        val scheduleChip: @Composable (() -> Unit) -> Unit = { edit ->
                            Box(
                                Modifier.weight(1f, fill = false).then(
                                    if (archived) Modifier else Modifier.heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(HomeControlRadius))
                                        .appHapticClickable(role = Role.Button, onClickLabel = "Edit schedule", onClick = edit)
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
                                    Text(
                                        schedule, Modifier.padding(8.dp), color = Muted, fontFamily = ManropeFamily,
                                        fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (archived) {
                            scheduleChip {}
                        } else {
                            TaskRowScheduleEditor(task, today, vm, scheduleChip)
                        }
                    }
                    scheduleActions?.invoke()
                }
                if (!isDone && !archived) {
                    TaskFocusButton(iconOnlyFocus, focus = focus)
                }
                if (archived) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
                            .appHapticClickable(role = Role.Button, onClick = open),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.ChevronRight, "Open archived task", tint = Ink, modifier = Modifier.size(18.dp))
                    }
                } else {
                    TaskCompletionCheckbox(task, onToggle = complete)
                }
            }
        }
        if (!glass) TasksDivider(color = compactListDividerColor().copy(alpha = .08f))
    }
}

@Composable
internal fun taskFocusLabelCrowdsActions(
    availableWidth: androidx.compose.ui.unit.Dp,
    schedule: String?,
    hasDate: Boolean,
    hasScheduleActions: Boolean,
    unassigned: Boolean
): Boolean {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val textStyle = LocalTextStyle.current.copy(fontFamily = ManropeFamily)
    fun textWidth(label: String, fontSize: Int) = with(density) {
        measurer.measure(label, style = textStyle.copy(fontSize = fontSize.sp), maxLines = 1).size.width.toDp()
    }

    val focusWidth = maxOf(48.dp, textWidth("Focus", 11) + TaskFocusIconSize + 20.dp)
    val assignWidth = if (hasScheduleActions && unassigned) maxOf(48.dp, textWidth("Assign", 11) + 35.dp) else 0.dp
    val actionsWidth = if (hasScheduleActions && !hasDate) {
        maxOf(48.dp, textWidth("Today", 11) + 16.dp) +
            maxOf(48.dp, textWidth("Choose date", 11) + 35.dp) + 8.dp +
            if (unassigned) assignWidth + 8.dp else 0.dp
    } else {
        val scheduleWidth = schedule?.let { textWidth(it, 12) + 16.dp } ?: 0.dp
        scheduleWidth + assignWidth + if (scheduleWidth > 0.dp && assignWidth > 0.dp) 8.dp else 0.dp
    }
    return actionsWidth + focusWidth + 56.dp > availableWidth
}

@Composable
internal fun TaskFocusButton(iconOnly: Boolean, label: String = "Focus", focus: () -> Unit) {
    val radius = HomeControlRadius
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(radius))
            .appHapticClickable(role = Role.Button, onClick = focus),
        contentAlignment = Alignment.Center
    ) {
        ThreadGlassPanel(radius, horizontalEdgeHighlights = true) {
            Row(
                Modifier.heightIn(min = 32.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TaskFocusPlayIcon(
                    modifier = if (iconOnly) Modifier.semantics { contentDescription = label } else Modifier
                )
                if (!iconOnly) Text(label, color = Ink, fontFamily = ManropeFamily, fontSize = 11.sp)
            }
        }
    }
}

@Composable
internal fun TaskFocusPlayIcon(modifier: Modifier = Modifier) {
    val tint = Ink
    Canvas(modifier.size(TaskFocusIconSize)) {
        val triangle = Path().apply {
            moveTo(size.width * .3f, size.height * .3f)
            quadraticTo(size.width * .3f, size.height * .2f, size.width * .4f, size.height * .264f)
            lineTo(size.width * .69f, size.height * .449f)
            quadraticTo(size.width * .77f, size.height * .5f, size.width * .69f, size.height * .551f)
            lineTo(size.width * .4f, size.height * .736f)
            quadraticTo(size.width * .3f, size.height * .8f, size.width * .3f, size.height * .7f)
            close()
        }
        drawPath(triangle, tint, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

internal fun Task.scheduleDateTimeLabel(use24HourTime: Boolean): String? {
    val date = listOfNotNull(dueStartDate, dueEndDate).distinct()
        .joinToString(" – ", transform = ::shortDate).takeIf(String::isNotEmpty)
    val start = parseThreadTime(startTime)?.formatThreadTime(use24HourTime)
    val end = parseThreadTime(endTime)?.formatThreadTime(use24HourTime)
    val time = when {
        start != null && end != null -> "$start – $end"
        end != null -> "Ends at $end"
        else -> start
    }
    return listOfNotNull(date, time).joinToString(" · ").takeIf(String::isNotEmpty)
}

internal fun shortDate(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("MMM d"))
}.getOrDefault(value)

@Composable
private fun ProjectCollectionRow(entry: ProjectWithStats, selection: CollectionSelection, open: () -> Unit) {
    val project = entry.project
    val tint = project.colorHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: Accent
    val context = listOfNotNull(
        entry.collectionStatus(),
        project.priority?.trim()?.takeIf(String::isNotEmpty)?.lowercase()
            ?.replaceFirstChar { it.titlecase() }?.let { "$it priority" }
    ).joinToString(" · ")
    CollectionEntryRow(project.id, selection, context, project.name, project.emoji, "Open project", open) {
        if (!project.description.isNullOrBlank()) {
            Text(project.description, color = Muted, fontFamily = ManropeFamily, fontSize = 13.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        val due = project.endDate?.let { "Due ${shortDate(it)}" }
        val progressLabel = if (entry.totalTasks > 0) "${entry.completedTasks}/${entry.totalTasks} tasks" else "No tasks"
        BodyCaption(listOfNotNull(due, progressLabel).joinToString(" · "))
        if (entry.totalTasks > 0) {
            LinearProgressIndicator(
                progress = { (entry.completedTasks.toFloat() / entry.totalTasks).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                color = tint, trackColor = compactListDividerColor()
            )
        }
    }
}

@Composable
private fun NoteCollectionRow(entry: NoteWithRelatedNames, archived: Boolean, selection: CollectionSelection, open: () -> Unit) {
    val note = entry.note
    val context = listOfNotNull(
        if (archived) "Archived" else entry.projectName ?: entry.taskName ?: "Personal",
        "Favorite".takeIf { note.isPinned }
    ).joinToString(" · ")
    val edited = java.time.Instant.ofEpochMilli(note.lastEditedTime).atZone(java.time.ZoneId.systemDefault())
    val timeFormat = LocalUse24HourTime.current
    CollectionEntryRow(note.id, selection, context, note.collectionTitle(), note.emoji.takeUnless { note.isEncrypted }, "Open note", open) {
        val preview = if (note.isEncrypted) "Encrypted on this device" else
            note.content.lineSequence().firstOrNull { it.isNotBlank() }?.removePrefix("> ")?.take(120).orEmpty()
        if (preview.isNotBlank()) {
            Text(preview, color = Muted, fontFamily = ManropeFamily, fontSize = 13.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        BodyCaption("Edited ${shortDate(edited.toLocalDate().toString())} · ${edited.toLocalTime().formatThreadTime(timeFormat)}")
    }
}

@Composable
private fun CollectionEntryRow(
    id: String,
    selection: CollectionSelection,
    context: String,
    title: String,
    emoji: String?,
    openLabel: String,
    open: () -> Unit,
    details: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalHomeGlass.current
    Column(Modifier.fillMaxWidth().threadItemGlass()) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .collectionItemClick(id, selection, openLabel, open)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Caption(context.uppercase())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ItemIconTitle(emoji, Modifier.weight(1f)) {
                    Text(title, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
                        fontSize = 24.sp, lineHeight = 27.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (selection.active) TaskCheckboxMark(id in selection.ids)
                else Icon(Icons.Outlined.ArrowOutward, null, tint = Ink, modifier = Modifier.size(16.dp))
            }
            details()
        }
        if (!glass) TasksDivider(color = compactListDividerColor().copy(alpha = .08f))
    }
}

@Composable
internal fun LibraryDetailPage(
    kind: String, id: String, tasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>,
    notes: List<NoteWithRelatedNames>, deletedNotes: List<NoteWithRelatedNames>, plan: DayPlan,
    vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit, access: NoteAccess,
    scroll: LazyListState, feedback: SnackbarHostState
) {
    val project = projects.find { it.project.id == id }
    val note = notes.find { it.note.id == id } ?: deletedNotes.find { it.note.id == id }
    when {
        kind == "Project" && project != null ->
            ProjectDetailScreen(project, tasks, notes, plan, vm, visit, back, scroll, feedback)
        kind == "Note" && note != null -> {
            var editing by remember(id) { mutableStateOf(false) }
            // Keep unfinished edits in memory only when the vault locks.
            val memory = remember(id, editing) { NoteDraftMemory() }
            val locked = note.note.isEncrypted && access.unlockedId != id
            Column(if (locked) Modifier.fillMaxSize().statusBarsPadding().padding(24.dp) else Modifier.fillMaxSize()) {
                NoteVaultGate(note.note, access, vm, back, hasDraft = memory.draft?.dirty == true) { body, changeLock ->
                    NoteDetailScreen(note, tasks, vm, visit, back, body, changeLock, scroll, feedback) { editing = true }
                    if (editing) NoteDraftScreen(note.note, body, note.note.projectId, projects, tasks, vm,
                        back = { editing = false }, memory = memory)
                }
            }
        }
        else -> DetailPage(scroll, feedback, header = { ThemedBackButton("← BACK", back) }, footer = {}) {
            item { BodyCaption("$kind unavailable") }
        }
    }
}

@Composable
private fun DetailCard(content: @Composable ColumnScope.() -> Unit) {
    ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun DetailDates(created: Long, modified: Long) {
    val use24 = LocalUse24HourTime.current
    DetailProperty("Created", taskDetailTimestamp(created, use24), enabled = false) {}
    TasksDivider()
    DetailProperty("Last modified", taskDetailTimestamp(modified, use24), enabled = false) {}
}

@Composable
private fun ProjectDetailScreen(
    entry: ProjectWithStats, tasks: List<TaskWithRelatedNames>, notes: List<NoteWithRelatedNames>,
    plan: DayPlan, vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit,
    scroll: LazyListState, feedback: SnackbarHostState
) {
    val project = entry.project
    val archived = project.archivedAt != null
    var editing by rememberSaveable(project.id) { mutableStateOf(false) }
    var showOpen by rememberSaveable(project.id) { mutableStateOf(true) }
    var showDone by rememberSaveable(project.id) { mutableStateOf(false) }
    var showNotes by rememberSaveable(project.id) { mutableStateOf(true) }
    var showMilestones by rememberSaveable(project.id) { mutableStateOf(true) }
    val milestones by vm.projectMilestones.collectAsStateWithLifecycle()
    val steps = remember(milestones, project.id) {
        milestones.filter { it.projectId == project.id }.sortedBy { it.position }
    }
    val (done, open) = remember(tasks, project.id) {
        tasks.filter { it.task.projectId == project.id && it.task.deletedAt == null }
            .sortedWith(compareBy<TaskWithRelatedNames>({ !it.task.status.equals("In progress", true) },
                { it.task.dueStartDate ?: "9999" }, { it.task.startTime ?: "24:00" }, { it.task.createdTime }))
            .partition { it.task.status == "Done" }
    }
    val projectNotes = remember(notes, project.id) { notes.filter { it.note.projectId == project.id } }
    val noteCounts = remember(notes) { notes.flatMap { it.note.links() }.groupingBy { it }.eachCount() }
    fun toggleArchive() {
        vm.updateProject(project.copy(archivedAt = if (archived) null else System.currentTimeMillis()))
        back()
    }
    DetailPage(scroll, feedback, header = {
        LibraryBack("← BACK", back) {
            DetailOptionsMenu("Project options") { dismiss ->
                if (!archived) {
                    TaskViewMenuOption("Edit project") { dismiss(); editing = true }
                    TaskViewMenuOption("Add task") { dismiss(); visit("Create project task/${project.id}") }
                    TaskViewMenuOption("Add note") { dismiss(); visit("Create project note/${project.id}") }
                    TasksDivider(Modifier.padding(horizontal = 16.dp))
                }
                TaskViewMenuOption(if (archived) "Restore project" else "Archive project") { dismiss(); toggleArchive() }
            }
        }
    }, footer = {
        if (archived) DetailEditAction("Restore project", ::toggleArchive)
        else {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FActionButton("+ Task", Modifier.weight(1f), primary = false) { visit("Create project task/${project.id}") }
                FActionButton("+ Note", Modifier.weight(1f), primary = false) { visit("Create project note/${project.id}") }
            }
            DetailEditAction("Edit project") { editing = true }
        }
    }) {
        item {
            DetailCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Caption(if (archived) "ARCHIVED PROJECT" else "PROJECT")
                    project.endDate?.let { Caption("DUE ${shortDate(it).uppercase()}") }
                }
                ItemIconTitle(project.emoji) { DayThreadHeading(project.name) }
                project.description?.takeIf(String::isNotBlank)?.let {
                    Text(it, color = Ink, fontFamily = ManropeFamily, fontSize = 15.sp, lineHeight = 22.sp)
                }
                BodyCaption("${entry.completedTasks} of ${entry.totalTasks} tasks complete")
                if (entry.totalTasks > 0) Meter(entry.completedTasks, entry.totalTasks, track = Ink.copy(alpha = .12f))
            }
        }
        if (open.isEmpty() && done.isEmpty()) item {
            BodyCaption(if (archived) "No linked tasks." else "Use + Task to create a task or Edit project to link existing tasks.",
                Modifier.padding(top = 16.dp))
        }
        if (open.isNotEmpty()) {
            item { TaskGroupHeader("Open", open.size, showOpen) { showOpen = !showOpen } }
            if (showOpen) items(open, key = { "open-${it.task.id}" }) {
                ProjectWorkRow(it.task, plan, noteCounts[it.task.id] ?: 0, visit)
            }
        }
        if (steps.isNotEmpty()) {
            item { TaskGroupHeader("Milestones", steps.size, showMilestones) { showMilestones = !showMilestones } }
            if (showMilestones) items(steps) { milestone ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskCheckboxMark(milestone.completedAt != null)
                    Text(milestone.title, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
                    milestone.plannedAt?.let { Caption(shortDate(it)) }
                }
            }
        }
        if (projectNotes.isNotEmpty()) {
            item { TaskGroupHeader("Notes", projectNotes.size, showNotes) { showNotes = !showNotes } }
            if (showNotes) items(projectNotes, key = { "note-${it.note.id}" }) { linked ->
                NoteDetailLink(if (linked.note.isEncrypted) "Locked note" else linked.note.title.ifBlank { "Untitled note" },
                    CaptureLink.NOTE.icon) { visit("Note/${linked.note.id}") }
            }
        }
        if (done.isNotEmpty()) {
            item { TaskGroupHeader("Done", done.size, showDone) { showDone = !showDone } }
            if (showDone) items(done, key = { "done-${it.task.id}" }) {
                ProjectWorkRow(it.task, plan, noteCounts[it.task.id] ?: 0, visit)
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            ThreadGlassPanel(16.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    DetailDates(project.createdTime, project.lastEditedTime)
                }
            }
        }
    }
    if (editing) ProjectCaptureSheet(vm, tasks, dismiss = { editing = false }, original = project)
}

@Composable
private fun ProjectWorkRow(task: Task, plan: DayPlan, noteCount: Int, visit: (String) -> Unit) {
    val done = task.status == "Done"
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable { visit("Task/${task.id}") }.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (done) Caption("DONE" + (task.completedAt?.let { " · ${shortTimestamp(it)}" } ?: ""))
            else PriorityText(task.priority)
            Text(task.taskName, color = if (done) Muted else Ink, fontFamily = ManropeFamily,
                fontSize = 18.sp, lineHeight = 24.sp)
            val details = buildList {
                add(task.scheduleDateTimeLabel(LocalUse24HourTime.current) ?: "Unscheduled")
                plan.forTask(task).estimateFor(task)?.let { add("$it min") }
                if (noteCount > 0) add(if (noteCount == 1) "1 note" else "$noteCount notes")
            }
            BodyCaption(details.joinToString(" · "))
        }
        if (done) CompletionTick(Muted) else TaskFocusButton(true) { visit("Energy/${task.id}") }
    }
    TasksDivider()
}

@Composable
internal fun FActionButton(label: String, modifier: Modifier = Modifier, primary: Boolean = true, action: () -> Unit) {
    Surface(
        modifier.height(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .builtInGlassButtonFace(HomeControlRadius, emphasized = primary).appHapticClickable(onClick = action),
        color = glassAwareButtonContainerColor(if (primary) ActionFill else Tile),
        shape = RoundedCornerShape(HomeControlRadius)
    ) {
        Box(contentAlignment = Alignment.Center) { Text(label, color = if (primary) ActionLabel else Ink, fontFamily = ManropeFamily, fontSize = 13.sp) }
    }
}

@Composable
private fun DetailOptionsMenu(
    label: String, enabled: Boolean = true, options: @Composable (dismiss: () -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(enabled = enabled, role = Role.Button, onClickLabel = label) { expanded = true },
            contentAlignment = Alignment.Center) {
            Text("•••", color = Muted, fontSize = 18.sp)
        }
        ThreadDropdownMenu(expanded, { expanded = false }, containerColor = Paper, radius = 16.dp) {
            options { expanded = false }
        }
    }
}

@Composable
internal fun TaskDetailPage(
    entry: TaskWithRelatedNames?, essentialId: String?, notes: NotesFeedState,
    today: LocalDate, plan: DayPlan, timer: ThreadTimer, vm: MainViewModel,
    visit: (String) -> Unit, back: () -> Unit, complete: (TaskWithRelatedNames) -> Unit,
    scroll: LazyListState, feedbackHost: SnackbarHostState, endFocus: () -> Unit
) {
    val taskId = entry?.task?.id
    val linked = remember(notes.notes, taskId) {
        if (taskId == null) emptyList() else notes.notes.filter { taskId in it.note.links() }
    }
    DetailPage(scroll, feedbackHost, header = {
        if (entry == null) ThemedBackButton("← BACK", back)
        else TaskDetailHeader(entry.task, when {
            !notes.loaded -> null
            linked.isEmpty() -> "Add a note"
            else -> "Open note"
        }, vm, visit, back)
    }, footer = {
        if (entry != null) {
            TaskActions(entry.task, timer, vm, visit, endFocus) { complete(entry) }
            if (entry.task.deletedAt == null) DetailEditAction("Edit task") { visit("Edit task/${entry.task.id}") }
        }
    }) {
        item {
            if (entry != null) TaskDetailScreen(entry, essentialId, notes, today, plan, vm, visit, linked, timer)
            else BodyCaption("Task unavailable")
        }
    }
}

@Composable
private fun DetailPage(
    scroll: LazyListState, feedbackHost: SnackbarHostState, header: @Composable () -> Unit,
    footer: @Composable ColumnScope.() -> Unit, content: LazyListScope.() -> Unit
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().padding(start = 26.dp, end = 26.dp, top = 14.dp)) { header() }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), state = scroll,
                contentPadding = PaddingValues(start = 26.dp, end = 26.dp, top = 16.dp, bottom = 14.dp),
                content = content)
            ThreadFeedbackHost(feedbackHost, Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 12.dp))
        }
        Column(Modifier.fillMaxWidth().padding(start = 26.dp, end = 26.dp, bottom = 22.dp), content = footer)
    }
}

@Composable
private fun TaskDetailHeader(
    task: Task, noteAction: String?, vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit
) {
    val archived = task.deletedAt != null
    val canSchedule = !archived && task.status != "Done"
    val feedback = LocalThreadFeedback.current
    LibraryBack("← BACK", back) {
        DetailOptionsMenu("Task options") { dismiss ->
            if (!archived) {
                TaskViewMenuOption("Edit task") { dismiss(); visit("Edit task/${task.id}") }
                TaskViewMenuOption(if (task.projectId == null) "Assign project" else "Change project") {
                    dismiss()
                    visit("Assign project/${task.id}")
                }
                if (noteAction != null) TaskViewMenuOption(noteAction) {
                    dismiss()
                    visit("Task notes/${task.id}")
                }
                if (canSchedule && task.dueStartDate != null) TaskViewMenuOption("Move to Inbox") {
                    dismiss()
                    vm.setDayThreadSchedule(task.id, null, null, null, repeatRule = RecurrenceHelper.NONE) {
                        feedback(if (it) "Moved to Inbox" else "Couldn’t move task")
                    }
                }
                TasksDivider(Modifier.padding(horizontal = 16.dp))
            }
            TaskViewMenuOption(if (archived) "Restore task" else "Archive task") {
                dismiss()
                if (archived) vm.restoreTask(task.id) else vm.deleteTask(task.id)
            }
        }
    }
}

@Composable
private fun TaskDetailScreen(
    item: TaskWithRelatedNames, essentialId: String?, notes: NotesFeedState,
    today: LocalDate, plan: DayPlan, vm: MainViewModel, visit: (String) -> Unit, linked: List<NoteWithRelatedNames>,
    timer: ThreadTimer
) {
    val task = item.task
    val isEssential = essentialId == task.id
    val use24HourTime = LocalUse24HourTime.current
    val statusLabel = if (task.deletedAt != null) "Archived · ${task.status}" else task.status
    val archived = task.deletedAt != null
    val canSchedule = !archived && task.status != "Done"
    val feedback = LocalThreadFeedback.current
    val openNote = { visit("Task notes/${task.id}") }
    ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                if (archived || task.status == "Done") {
                    val scheduledEnd = task.dueEndDate ?: task.dueStartDate
                    val historical = task.status == "Done" && scheduledEnd?.let { it < today.toString() } == true
                    PriorityText(task.priority)
                }
                else HomePriorityDropdown(task.priority) { priority ->
                    vm.setTaskPriority(task.id, priority) { saved ->
                        if (!saved) feedback("Couldn’t update priority. Try again.")
                    }
                }
                Caption(statusLabel.uppercase())
            }
            ItemIconTitle(task.emoji) { DayThreadHeading(task.taskName) }
            task.taskDescription?.takeIf(String::isNotBlank)?.let { description ->
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(description, color = Ink, fontFamily = ManropeFamily, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }
            if (isEssential) BodyCaption("Today’s Essential")
        }
    }
    Spacer(Modifier.height(16.dp))
    val taskPlan = remember(plan, task.dueStartDate, task.dueEndDate) { plan.forTask(task) }
    val estimated = taskPlan.estimateFor(task)
    val canEstimate = canSchedule && taskPlan.date >= LocalDate.now()
    var editingEstimate by rememberSaveable(task.id) { mutableStateOf(false) }
    if (editingEstimate && canEstimate) {
        EstimateMinutesDialog(estimated, dismiss = { editingEstimate = false }) { minutes ->
            taskPlan.setEstimate(task, minutes)
            editingEstimate = false
            feedback("Estimate saved")
        }
    }
    val reminder = task.reminderTimeMillis?.let { timestamp ->
        val mode = when (task.reminderMode) {
            "ALARM" -> "Alarm"
            "CALL" -> "Call"
            else -> "Notification"
        }
        "$mode · ${taskDetailTimestamp(timestamp, use24HourTime)}"
    }
    val facts = listOfNotNull(
        RecurrenceHelper.getShortLabel(task.recurrenceRule)?.let { "Repeats" to RecurrenceHelper.getLabel(task.recurrenceRule) },
        reminder?.let { "Reminder" to it },
        "Created" to taskDetailTimestamp(task.createdTime, use24HourTime),
        "Last modified" to taskDetailTimestamp(task.lastEditedTime, use24HourTime)
    )
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            TaskScheduleRow(task, today, canSchedule) { from, until, start, end, repeat ->
                vm.setDayThreadSchedule(task.id, from, start, end, until, repeat) {
                    feedback(if (it) "Schedule updated" else "Couldn’t update schedule")
                }
            }
            TasksDivider()
            DetailProperty("Estimate", estimated?.let { "$it min" } ?: if (canEstimate) "Set estimate" else "No estimate",
                enabled = canEstimate) { editingEstimate = true }
            val recorded = timer.recordedMillis(task.id)
            val sessions = timer.history(task.id)
            TasksDivider()
            DetailProperty("Actual focus", recorded.takeIf { it > 0 }?.let(::focusDurationLabel) ?: "No sessions recorded",
                enabled = false) {}
            if (sessions.isNotEmpty()) {
                var showSessions by rememberSaveable(task.id) { mutableStateOf(false) }
                TasksDivider()
                DetailProperty("Focus history", "${sessions.size} sessions") { showSessions = !showSessions }
                if (showSessions) {
                    sessions.asReversed().forEach { session ->
                        BodyCaption("${taskDetailTimestamp(session.endedAt, use24HourTime)} · ${focusDurationLabel(session.elapsedMillis)}",
                            Modifier.padding(vertical = 6.dp))
                    }
                    val earlier = recorded - sessions.sumOf { it.elapsedMillis }
                    if (earlier > 0) BodyCaption("${focusDurationLabel(earlier)} recorded before session history")
                }
            }
            TasksDivider()
            DetailProperty("Project", item.projectName ?: if (archived) "None" else "Assign project",
                enabled = !archived || item.projectName != null) {
                visit(if (item.projectName != null) "Project/${task.projectId}" else "Assign project/${task.id}")
            }
            if (linked.isEmpty()) {
                TasksDivider()
                DetailProperty("Note", when {
                    !notes.loaded -> "Loading…"
                    archived -> "None"
                    else -> "Add a note"
                }, enabled = !archived && notes.loaded, action = openNote)
            }
            linked.forEach { entry ->
                val note = entry.note
                TasksDivider()
                DetailProperty("Note", if (note.isEncrypted) "Locked note" else note.title.ifBlank { "Untitled note" },
                    preview = if (note.isEncrypted) null else notes.previews[note.id]) { visit("Note/${note.id}") }
            }
            facts.forEach { (label, value) ->
                TasksDivider()
                DetailProperty(label, value, enabled = false) {}
            }
        }
    }
    if (task.subtasks.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Caption("SMALL STEPS · ${task.completedSubtasksCount} OF ${task.totalSubtasksCount}")
        Spacer(Modifier.height(8.dp))
        task.subtasks.forEach { subtask ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { vm.toggleSubtaskCompletion(task.id, subtask.id) }, verticalAlignment = Alignment.CenterVertically) {
                TaskCheckboxMark(subtask.isDone)
                Spacer(Modifier.width(8.dp))
                Text(subtask.title, color = if (subtask.isDone) Muted else Ink, fontFamily = ManropeFamily, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun TaskActions(task: Task, timer: ThreadTimer, vm: MainViewModel, visit: (String) -> Unit, endFocus: () -> Unit, complete: () -> Unit) {
    val focusActive = timer.taskId == task.id
    Spacer(Modifier.height(16.dp))
    if (focusActive) {
        Caption(if (timer.deadline == 0L) "FOCUS PAUSED · READY TO RESUME" else "FOCUS IN PROGRESS")
        Spacer(Modifier.height(8.dp))
    }
    if (task.deletedAt != null) {
        FActionButton("Restore task", Modifier.fillMaxWidth()) { vm.restoreTask(task.id) }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (focusActive) {
                FActionButton("Open focus", Modifier.weight(1f)) { visit("Energy/${task.id}") }
                FActionButton("End session", Modifier.weight(1f), primary = false, action = endFocus)
            } else if (task.status != "Done") FActionButton("Start focus", Modifier.weight(1f)) { visit("Energy/${task.id}") }
            FActionButton(if (task.status == "Done") "Reopen" else "Mark done", Modifier.weight(1f), primary = false, action = complete)
        }
    }
}

@Composable
private fun DetailProperty(
    label: String, value: String, enabled: Boolean = true, preview: String? = null,
    action: () -> Unit
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
        .then(if (enabled) Modifier.appHapticClickable(role = Role.Button, onClick = action) else Modifier)
        .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.width(88.dp), color = Muted, fontFamily = ManropeFamily, fontSize = 13.sp)
        Column(Modifier.weight(1f)) {
            Text(value, color = Ink, fontSize = 14.sp, fontFamily = ManropeFamily, lineHeight = 20.sp)
            if (!preview.isNullOrBlank()) Text(preview, color = Muted, fontSize = 12.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp)
        }
        if (enabled) Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun TaskScheduleRow(
    task: Task, today: LocalDate, enabled: Boolean,
    save: (String, String, String?, String?, String) -> Unit
) {
    val use24 = LocalUse24HourTime.current
    fun time(raw: String?) = raw?.takeIf(String::isNotBlank)?.let { parseThreadTime(it)?.formatThreadTime(use24) ?: it }
    val date = listOfNotNull(task.dueStartDate, task.dueEndDate).distinct().joinToString(" – ") {
        runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("d MMM yyyy")) }.getOrDefault(it)
    }
    val start = time(task.startTime)
    val end = time(task.endTime)
    val range = when {
        start != null && end != null -> "$start – $end"
        end != null -> "Ends at $end"
        else -> start
    }
    val label = listOfNotNull(date.takeIf(String::isNotBlank), range).joinToString(" · ")
        .ifBlank { if (enabled) "Set date and time" else "Unscheduled" }
    ListScheduleButton(task, today, null, enabled = enabled, trigger = { open ->
        DetailProperty("Schedule", label, enabled, action = open)
    }) { from, until, first, last, repeat ->
        save(from.toString(), until.toString(), first?.toString(), last?.toString(), repeat)
    }
}

internal fun taskDetailTimestamp(value: Long, use24HourTime: Boolean): String = runCatching {
    val local = java.time.Instant.ofEpochMilli(value).atZone(java.time.ZoneId.systemDefault())
    val date = local.toLocalDate().format(DateTimeFormatter.ofPattern("d MMM yyyy"))
    "$date · ${local.toLocalTime().formatThreadTime(use24HourTime)}"
}.getOrDefault("")

@Composable
private fun DetailEditAction(label: String, edit: () -> Unit) {
    Spacer(Modifier.height(16.dp))
    FActionButton(label, Modifier.fillMaxWidth(), action = edit)
}

@Composable
private fun NoteDetailScreen(
    entry: NoteWithRelatedNames, tasks: List<TaskWithRelatedNames>, vm: MainViewModel,
    visit: (String) -> Unit, back: () -> Unit, body: String, changeLock: () -> Unit,
    scroll: LazyListState, feedback: SnackbarHostState, editNote: () -> Unit
) {
    val note = entry.note
    val archived = note.deletedAt != null
    val context = androidx.compose.ui.platform.LocalContext.current
    val shortcutFeedback = LocalThreadFeedback.current
    val linkedTasks = remember(tasks, note.taskId, note.taskIdsJson) {
        val ids = note.links()
        tasks.filter { it.task.id in ids }
    }
    var savingBody by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun updateBody(error: String, save: suspend () -> Boolean) {
        if (!savingBody) {
            savingBody = true
            saveError = null
            scope.launch {
                if (!save()) saveError = error
                savingBody = false
            }
        }
    }
    DetailPage(scroll, feedback, header = {
        LibraryBack("← BACK", back) {
            DetailOptionsMenu("Note options") { dismiss ->
                if (archived) {
                    TaskViewMenuOption("Restore note") { dismiss(); vm.restoreNote(note.id) }
                } else {
                    TaskViewMenuOption("Edit note") { dismiss(); editNote() }
                    TaskViewMenuOption(if (note.isPinned) "Remove favorite" else "Add favorite") {
                        dismiss()
                        vm.toggleNotePinned(note.id, !note.isPinned)
                    }
                    TaskViewMenuOption(if (note.isEncrypted) "Remove note lock" else "Lock note") {
                        dismiss()
                        changeLock()
                    }
                    if (HomeScreenShortcuts.isSupported(context)) {
                        TaskViewMenuOption("Add to home screen") {
                            dismiss()
                            if (!HomeScreenShortcuts.pin(context, note)) shortcutFeedback("Could not add shortcut")
                        }
                    }
                    TasksDivider(Modifier.padding(horizontal = 16.dp))
                    TaskViewMenuOption("Archive note") { dismiss(); vm.deleteNote(note.id); back() }
                }
            }
        }
    }, footer = {
        if (archived) DetailEditAction("Restore note") { vm.restoreNote(note.id) }
        else DetailEditAction("Edit note", editNote)
    }) {
        item {
            DetailCard {
                Caption(buildList {
                    add("NOTE")
                    if (note.isPinned) add("FAVORITE")
                    if (note.isEncrypted) add("LOCKED")
                    if (archived) add("ARCHIVED")
                }.joinToString(" · "))
                ItemIconTitle(note.emoji) { DayThreadHeading(note.title.ifBlank { "Untitled" }) }
                if (archived) NoteBlocks(body, detailed = true)
                else {
                    NoteBlocks(
                        body, detailed = true, onEdit = editNote,
                        replaceTarget = { block, replacement ->
                            updateBody("Could not update the attachment or link. Try editing the note.") {
                                val updated = replaceNoteBlockTarget(body, block, replacement)
                                updated != null && persistNoteBody(vm, note, updated)
                            }
                        },
                        replaceImages = !note.isEncrypted
                    ) { lineIndex ->
                        updateBody("Could not update the checklist.") { persistNoteChecklist(vm, note, body, lineIndex) }
                    }
                    saveError?.let { Text(it, color = RailRed) }
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            ThreadGlassPanel(16.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    if (entry.projectName != null && note.projectId != null) {
                        DetailProperty("Project", entry.projectName) { visit("Project/${note.projectId}") }
                        TasksDivider()
                    }
                    linkedTasks.forEach { linked ->
                        DetailProperty("Task", linked.task.taskName) { visit("Task/${linked.task.id}") }
                        TasksDivider()
                    }
                    DetailDates(note.createdTime, note.lastEditedTime)
                }
            }
        }
    }
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
private fun noteReadingFont(weight: FontWeight = FontWeight.Normal): FontFamily =
    if (android.os.Build.VERSION.SDK_INT >= 26) remember(weight) {
        FontFamily(Font(com.example.alivetasks.R.font.manrope_variable, weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))))
    } else ManropeFamily

@Composable
private fun NoteDetailLink(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, open: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable(onClick = open).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Accent, modifier = Modifier.size(18.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
            Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(13.dp))
        }
    }
    TasksDivider()
}

private fun shortTimestamp(value: Long): String = runCatching {
    java.time.Instant.ofEpochMilli(value).atZone(java.time.ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d"))
}.getOrDefault("")

@Composable
private fun collectionTimestamp(value: Long): String = runCatching {
    val local = java.time.Instant.ofEpochMilli(value).atZone(java.time.ZoneId.systemDefault())
    val now = LocalDate.now()
    val datePattern = if (local.toLocalDate().year == now.year) "MMM d" else "MMM d yyyy"
    "${local.format(DateTimeFormatter.ofPattern(datePattern))} · ${local.toLocalTime().formatThreadTime(LocalUse24HourTime.current)}"
}.getOrDefault("")

internal fun Note.links(): Set<String> = buildSet {
    taskId?.let(::add)
    runCatching { JSONArray(taskIdsJson ?: "[]") }.getOrNull()?.let { ids ->
        for (i in 0 until ids.length()) add(ids.optString(i))
    }
}

private fun LazyListScope.noteRows(notes: List<NoteWithRelatedNames>, visit: (String) -> Unit) {
    items(notes, key = { "note-" + it.note.id }) {
        Record(if (it.note.isEncrypted) "Locked note" else it.note.title.ifBlank { "Untitled" },
            it.projectName.orEmpty()) { visit("Note/${it.note.id}") }
    }
}

@Composable
private fun HabitHistoryScreen(
    habits: List<Habit>, today: LocalDate, plan: DayPlan, update: (Habit) -> Unit, backLabel: String, back: () -> Unit,
    initialHabitId: String?
) {
    var weekOffset by rememberSaveable { mutableIntStateOf(0) }
    var archivedView by rememberSaveable { mutableStateOf(false) }
    var selectedHabitId by rememberSaveable(initialHabitId) { mutableStateOf(initialHabitId) }
    var selectedDate by rememberSaveable(initialHabitId) { mutableStateOf(today.toString()) }
    val openDatePicker = LocalThemedDatePicker.current
    val monday = today.minusDays(today.dayOfWeek.value - 1L).plusWeeks(weekOffset.toLong())
    val sunday = monday.plusDays(6)
    val visible = habits.filter { (it.archivedAt != null) == archivedView }

    LibraryBack(backLabel, back)
    DayThreadHeading("Habits")
    LibraryTabs(listOf("Active", "Archived"), if (archivedView) "Archived" else "Active") {
        archivedView = it == "Archived"
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HapticIconButton(onClick = { weekOffset-- }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Previous week", tint = Muted) }
        Text("${monday.dayOfMonth}–${sunday.dayOfMonth} ${sunday.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${sunday.year}  ⌄",
            Modifier.weight(1f).appHapticClickable { openDatePicker(monday) { picked ->
                weekOffset = java.time.temporal.ChronoUnit.WEEKS.between(today.minusDays(today.dayOfWeek.value - 1L), picked.minusDays(picked.dayOfWeek.value - 1L)).toInt()
            } }, color = Ink, fontFamily = ManropeFamily, fontSize = 13.sp)
        HapticIconButton(onClick = { if (weekOffset < 0) weekOffset++ }) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Next week", tint = if (weekOffset < 0) Muted else Tile)
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (0L..6L).forEach { dayIndex ->
            val date = monday.plusDays(dayIndex)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${date.dayOfWeek.name.take(1)} ${date.dayOfMonth}", color = if (date == today) Accent else Muted,
                    fontFamily = PlexMonoFamily, fontSize = 8.sp, maxLines = 1)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    visible.forEach { habit ->
        val dates = plan.history(habit)
        ThreadGlassPanel(14.dp) {
            Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 42.dp).appHapticClickable { selectedHabitId = habit.id; selectedDate = today.toString() }, verticalAlignment = Alignment.CenterVertically) {
                    HabitGlyph(habit.name, habit.emoji, Accent)
                    Spacer(Modifier.width(8.dp))
                    Text(habit.name, Modifier.weight(1f),
                        color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
                    Text("${habit.streak}d  ↗",
                        color = Muted, fontFamily = PlexMonoFamily, fontSize = 9.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0L..6L).forEach { dayIndex ->
                        val date = monday.plusDays(dayIndex)
                        val checked = date.toString() in dates
                        val outlinedToday = date == today && !checked
                        Box(Modifier.weight(1f).height(42.dp)
                            .background(if (checked) ActionFill else Paper, RoundedCornerShape(8.dp))
                            .then(if (outlinedToday) Modifier.border(1.dp, Accent, RoundedCornerShape(8.dp)) else Modifier)
                            .appHapticClickable(enabled = date <= today && !archivedView, onClickLabel = "${habit.name}, $date") {
                                if (date == today) update(plan.reviseHistory(habit, date))
                                else { selectedDate = date.toString(); selectedHabitId = habit.id }
                            }, contentAlignment = Alignment.Center) {
                            Text(if (checked) "✓" else if (outlinedToday) "+" else "", color = if (checked) ActionLabel else Accent,
                                fontFamily = ManropeFamily, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (visible.isEmpty()) {
        BodyCaption(if (archivedView) "No archived habits." else "No habits yet. Tap Add habit to start.")
    }
    habits.find { it.id == selectedHabitId }?.let { habit ->
        RitualDetailSheet(habit, LocalDate.parse(selectedDate), plan, update,
            toggle = { update(plan.reviseHistory(it, today)) },
            onArchiveToggle = {
                update(habit.copy(archivedAt = if (habit.archivedAt == null) System.currentTimeMillis() else null))
                selectedHabitId = null
            },
            dismiss = { selectedHabitId = null })
    }
}

internal fun LazyListScope.threadLibrary(kind: String, id: String, filters: CollectionFilter, today: LocalDate, tasks: List<TaskWithRelatedNames>, deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>, notes: NotesFeedState, deletedNotes: List<NoteWithRelatedNames>, habits: List<Habit>, plan: DayPlan, visit: (String) -> Unit,
    toggle: (Habit) -> Unit, complete: (TaskWithRelatedNames) -> Unit,
    previousRoute: String?,
    dailyRitualsEnabled: Boolean,
    collapseTaskGroupsByDefault: Boolean,
    vm: MainViewModel, back: () -> Unit, hasFloatingNav: Boolean,
    collectionSelection: CollectionSelection, applySelection: (CollectionBatchAction, Set<String>) -> Unit,
    onCollectionChanged: () -> Unit, pinnedBackground: @Composable () -> Modifier,
    focusedMinutes: (String) -> Int? = { null }) {
    val task = (tasks + deletedTasks).find { it.task.id == id }
    when (kind) {
        "Library" -> {
            item {
                Column(Modifier.fillMaxWidth()) {
                    LibraryBack("← DAY THREAD", back)
                    Spacer(Modifier.height(8.dp))
                    Heading("Library")
                    Spacer(Modifier.height(8.dp))
                    Text("Everything you’ve kept.\nNot just what’s on today.", color = Muted,
                        fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(16.dp))
                    LibrarySearchPrompt { visit("Search") }
                    Spacer(Modifier.height(32.dp))
                    LibraryCollectionRow("Tasks", tasks.size, "Open, completed and archived", ModernIcons.RoundedTasks) { visit("All tasks") }
                    if (dailyRitualsEnabled) LibraryCollectionRow("Habits", habits.size, "Routines, streaks and check-in history", HomeAddChoice.HABIT.icon) { visit("Habits") }
                    LibraryCollectionRow("Projects", projects.size, "Active goals and finished work", HomeAddChoice.PROJECT.icon) { visit("Projects") }
                    LibraryCollectionRow("Notes", notes.notes.size, "Short thoughts and linked context", HomeAddChoice.NOTE.icon) { visit("Notes") }
                    LibraryCollectionRow("Settings", null, "Interaction and app preferences", Icons.Outlined.Settings) { visit("Settings") }
                    Spacer(Modifier.height(16.dp))
                    Text("Each collection includes its own date and status filters.\nNothing disappears when the day ends.",
                        color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
        "Settings" -> item { AppSettingsScreen(vm, back) { visit("Quotes") } }
        "Habits" -> item {
            val backLabel = if (previousRoute == "Library") "← LIBRARY" else "← DAY THREAD"
            HabitHistoryScreen(habits, LocalDate.now(), plan, vm::updateHabit, backLabel, back, id.ifEmpty { null })
        }
        "All tasks", "Projects", "Notes" -> {
            libraryCollectionItems(
                kind, tasks, deletedTasks, projects, notes.notes, deletedNotes, plan, filters, visit, back,
                complete, collectionSelection, applySelection, hasFloatingNav, LocalDate.now(), collapseTaskGroupsByDefault,
                vm, onCollectionChanged, pinnedBackground,
                schedule = { entry, date ->
                val task = entry.task
                val duration = runCatching {
                    java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(task.dueStartDate), LocalDate.parse(task.dueEndDate))
                }.getOrNull()
                vm.rescheduleTask(task.id, date.toString(), duration?.let { date.plusDays(it).toString() })
                },
                focusedMinutes = focusedMinutes
            )
        }
        "Schedule" -> if (task != null) item {
            val openDatePicker = LocalThemedDatePicker.current
            val original = task.task
            var day by rememberSaveable { mutableStateOf(original.dueStartDate) }
            var projectId by rememberSaveable { mutableStateOf(original.projectId) }
            Heading("Schedule or assign")
            Text(original.taskName, color = Ink)
            Caption(day ?: "No date")
            CommandStrip {
                Command("Today") { day = today.toString() }
                Command("Tomorrow") { day = today.plusDays(1).toString() }
                Command("Pick date") { openDatePicker(today) { day = it.toString() } }
            }
            Caption("ASSIGN PROJECT")
            Record("Personal", if (projectId == null) "Selected" else "") { projectId = null }
            projects.filter { it.project.archivedAt == null }.forEach { p ->
                Record(p.project.name, if (p.project.id == projectId) "Selected" else "") { projectId = p.project.id }
            }
            Command("Save changes", true) {
                if (day != original.dueStartDate || projectId != original.projectId) {
                    val span = runCatching {
                        java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(original.dueStartDate), LocalDate.parse(original.dueEndDate))
                    }.getOrNull()
                    val end = if (day == original.dueStartDate) original.dueEndDate else
                        day?.let { start -> span?.let { LocalDate.parse(start).plusDays(it).toString() } }
                    vm.updateTask(original, original.taskName, original.taskDescription, day, end, projectId,
                        original.priority, original.subtasksJson, original.reminderTimeMillis)
                }
                back()
                if (day != null && day != original.dueStartDate) visit("Timeline/$day")
            }
            Command("Keep waiting") { back() }
            Command("Edit task details") { visit("Edit task/$id") }
        }
    }
}

internal data class ThreadSearchMatch(val title: String, val kind: String, val destination: String)

@Composable
internal fun rememberThreadSearchMatches(
    query: String,
    tasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>,
    notes: NotesFeedState,
    habits: List<Habit>,
    dailyRitualsEnabled: Boolean
): List<ThreadSearchMatch> {
    val term = query.trim()
    return remember(term, tasks, projects, notes, habits, dailyRitualsEnabled) {
        if (term.isEmpty()) return@remember emptyList()
        buildList {
            for ((task, projectName) in tasks) {
                if (task.taskName.contains(term, true) ||
                    task.taskDescription?.contains(term, true) == true ||
                    projectName?.contains(term, true) == true
                ) {
                    add(ThreadSearchMatch(task.taskName, "Task", "Task/${task.id}"))
                }
            }
            if (dailyRitualsEnabled) {
                habits.filter { it.name.contains(term, true) }
                    .forEach { add(ThreadSearchMatch(it.name, "Habit", "Habits")) }
            }
            projects.map { it.project }.filter { it.name.contains(term, true) }
                .forEach { add(ThreadSearchMatch(it.name, "Project", "Project/${it.id}")) }
            notes.notes.map { it.note }.filter {
                !it.isEncrypted && (it.title.contains(term, true) || it.content.contains(term, true))
            }.forEach { add(ThreadSearchMatch(it.title, "Note", "Note/${it.id}")) }
        }
    }
}

@Composable
internal fun ThreadSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    tasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>,
    notes: NotesFeedState,
    habits: List<Habit>,
    dailyRitualsEnabled: Boolean,
    visit: (String) -> Unit
) {
    val term = query.trim()
    Heading("Search everything")
    OutlinedTextField(query, onQueryChange, modifier = Modifier.fillMaxWidth(),
        label = { Text(if (dailyRitualsEnabled) "Tasks, habits, projects, notes" else "Tasks, projects, notes") }, singleLine = true)
    val matches = rememberThreadSearchMatches(term, tasks, projects, notes, habits, dailyRitualsEnabled)
    when {
        term.isEmpty() -> BodyCaption("Search by name, project, or words from a note.", Modifier.padding(top = 8.dp))
        matches.isEmpty() && !notes.loaded -> {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
            BodyCaption("Loading your notes…", Modifier.padding(top = 8.dp))
        }
        matches.isEmpty() -> {
            Spacer(Modifier.height(8.dp))
            Text("No matches for “$term”", color = Ink, fontFamily = ManropeFamily, fontSize = 17.sp)
            BodyCaption("Try a shorter term or a project name.", Modifier.padding(vertical = 8.dp))
            Command("Clear search") { onQueryChange("") }
        }
        else -> matches.forEach { (title, kind, destination) -> Record(title, kind) { visit(destination) } }
    }
}

@Composable
internal fun NoteBlocks(
    content: String, detailed: Boolean = false, onEdit: (() -> Unit)? = null,
    replaceTarget: ((NoteBodyBlock, String) -> Unit)? = null, replaceImages: Boolean = false,
    onToggleChecklist: ((Int) -> Unit)? = null
) {
    val reading = remember(content) { noteReadingBody(content) }
    val blocks = remember(reading) { parseNoteBody(reading.markdown) }
    val bodyFont = noteReadingFont()
    val headingFont = noteReadingFont(FontWeight.SemiBold)
    val paragraphSize = if (detailed) 19.sp else 14.sp
    val paragraphLine = if (detailed) 27.sp else 20.sp
    var showOriginal by remember(content) { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var linkProblem by remember { mutableStateOf<NoteLinkProblem?>(null) }
    var replacingImage by remember { mutableStateOf<NoteBodyBlock?>(null) }
    var imageAccessError by remember { mutableStateOf(false) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val block = replacingImage
        replacingImage = null
        if (uri != null && block != null) {
            val granted = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.isSuccess
            if (granted) replaceTarget?.invoke(block, uri.toString()) else imageAccessError = true
        }
    }
    fun openLink(target: String, block: NoteBodyBlock? = null) {
        val address = noteWebLink(target)
        if (address == null) linkProblem = NoteLinkProblem(block, invalid = true)
        else {
            val connectivity = context.getSystemService(android.net.ConnectivityManager::class.java)
            if (connectivity != null && connectivity.activeNetwork == null) {
                linkProblem = NoteLinkProblem(block, invalid = false, offlineAddress = address)
            } else if (!openNoteAddress(context, address)) linkProblem = NoteLinkProblem(block, invalid = false)
        }
    }
    if (blocks.isEmpty()) BodyCaption("This note is empty.")
    Column(verticalArrangement = Arrangement.spacedBy(if (detailed) 14.dp else 8.dp)) {
        blocks.forEach { block ->
            val rich = noteRichText(block.text, Accent, hideLooseMarkers = reading.hasDamagedFormatting) { openLink(it) }
            when (block.kind) {
                NoteBodyKind.DIVIDER -> HorizontalDivider(color = FBorder)
                NoteBodyKind.CHECKLIST -> Row(
                    Modifier.fillMaxWidth().heightIn(min = if (detailed) 48.dp else 36.dp).then(
                        if (onToggleChecklist == null) Modifier
                        else Modifier.appHapticClickable(onClickLabel = if (block.checked) "Uncheck item" else "Check item") {
                            onToggleChecklist(block.line)
                        }
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TaskCheckboxMark(block.checked, Modifier.clearAndSetSemantics {
                        contentDescription = if (block.checked) "Checked" else "Unchecked"
                    })
                    Spacer(Modifier.width(8.dp))
                    Text(rich, color = if (block.checked) Muted else Ink, fontFamily = bodyFont, fontSize = 14.sp, lineHeight = 20.sp)
                }
                NoteBodyKind.HEADING -> Text(rich, color = Ink, fontFamily = headingFont,
                    fontSize = when (block.level) { 1 -> 24.sp; 2 -> 20.sp; else -> 17.sp },
                    fontWeight = FontWeight.SemiBold)
                NoteBodyKind.QUOTE -> Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.width(3.dp).fillMaxHeight().background(Accent))
                    Text(rich, Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                        color = Muted, fontFamily = bodyFont, fontSize = if (detailed) 21.sp else 16.sp,
                        lineHeight = if (detailed) 28.sp else 22.sp)
                }
                NoteBodyKind.BULLET -> Text(noteRichText("•  ${block.text}", Accent, reading.hasDamagedFormatting) { openLink(it) }, color = Ink,
                    fontFamily = bodyFont, fontSize = paragraphSize, lineHeight = paragraphLine)
                NoteBodyKind.CODE -> ThreadGlassPanel(5.dp) {
                    Text(block.text, Modifier.fillMaxWidth().padding(8.dp), color = Ink,
                        fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
                NoteBodyKind.IMAGE -> NoteAttachment(
                    block.text, block.url,
                    onReplace = if (replaceImages && replaceTarget != null) ({
                        replacingImage = block
                        imagePicker.launch(arrayOf("image/*"))
                    }) else null,
                    onOpenLink = { openLink(it, block) }
                )
                NoteBodyKind.LINK -> NoteDetailLink(block.text, Icons.Outlined.Link) { openLink(block.url.orEmpty(), block) }
                NoteBodyKind.NUMBERED, NoteBodyKind.PARAGRAPH -> Text(rich, color = Ink,
                    fontFamily = bodyFont, fontSize = paragraphSize, lineHeight = paragraphLine)
            }
        }
        if (reading.hasDamagedFormatting) {
            Text(
                if (showOriginal) "Hide original formatting" else "Show original formatting",
                Modifier.appHapticClickable { showOriginal = !showOriginal }.padding(vertical = 8.dp),
                color = Accent, fontFamily = bodyFont, fontSize = 13.sp
            )
            if (showOriginal) Text(content, color = Muted, fontFamily = PlexMonoFamily, fontSize = 12.sp, lineHeight = 18.sp)
        }
        if (imageAccessError) Text("Android didn’t grant access to that image. Choose Replace image and try a different file or folder.", color = RailRed)
    }
    linkProblem?.let { issue ->
        val block = issue.block
        val repair = issue.invalid && block?.kind == NoteBodyKind.LINK && replaceTarget != null
        var address by remember(issue) { mutableStateOf(block?.url.orEmpty()) }
        val normalized = noteWebLink(address)
        ThreadAlertDialog(
            onDismissRequest = { linkProblem = null }, containerColor = Paper,
            title = {
                Text(when {
                    issue.offlineAddress != null -> "No internet connection"
                    issue.invalid -> "Link unavailable"
                    else -> "Could not open link"
                })
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(when {
                        issue.offlineAddress != null -> "This link needs an internet connection. Connect to Wi-Fi or mobile data, then try again. Your note is still available."
                        issue.invalid -> "This link is missing a valid web address."
                        else -> "Android couldn’t find a browser for this link. Choose or install a browser, then try again."
                    })
                    if (repair) OutlinedTextField(address, { address = it }, label = { Text("Web address") }, singleLine = true)
                }
            },
            confirmButton = {
                when {
                    issue.offlineAddress != null -> HapticTextButton(onClick = {
                        linkProblem = null
                        openLink(issue.offlineAddress, block)
                    }) { Text("Try again") }
                    repair -> TextButton(enabled = normalized != null, onClick = {
                        if (block != null && normalized != null) replaceTarget.invoke(block, normalized)
                        linkProblem = null
                    }) { Text("Update link") }
                    issue.invalid && onEdit != null -> TextButton(onClick = { linkProblem = null; onEdit() }) { Text("Edit note") }
                    else -> TextButton(onClick = { linkProblem = null }) { Text("Close") }
                }
            },
            dismissButton = { TextButton(onClick = { linkProblem = null }) { Text("Cancel") } }
        )
    }
}

private data class NoteLinkProblem(val block: NoteBodyBlock?, val invalid: Boolean, val offlineAddress: String? = null)

internal enum class CollectionSort(val label: String) {
    Name("Name A–Z"), Date("Target date"), Priority("Priority"), Recent("Recently edited"), Oldest("Oldest edited")
}

internal class CollectionFilter(selection: String = "All", date: String = "", project: String = "") {
    var date by mutableStateOf(date)
    var project by mutableStateOf(project)
    var selection by mutableStateOf(selection)
    var targetSort by mutableStateOf(false)
    var collectionSort by mutableStateOf<CollectionSort?>(null)
    var taskSort by mutableStateOf(QueueSort.Oldest)
    var taskGroup by mutableStateOf(TaskGroup.None)
    var taskProject by mutableStateOf<String?>(null)
    var taskPriority by mutableStateOf<String?>(null)
    var taskNote by mutableStateOf<String?>(null)
    var taskGroupExpansionOverrides by mutableStateOf(emptySet<Pair<TaskGroup, String>>())
    companion object {
        val saver = androidx.compose.runtime.saveable.listSaver<CollectionFilter, String>(
            save = { listOf(it.selection, it.date, it.project, it.targetSort.toString(), it.taskSort.name,
                it.taskProject?.let { project -> "project:$project" }.orEmpty(), it.taskPriority.orEmpty(), it.taskGroup.name, it.taskNote.orEmpty(), it.collectionSort?.name.orEmpty()) },
            restore = { saved ->
                val hasTaskFilters = saved.size >= 7
                val stored = if (hasTaskFilters) saved.take(5) else saved
                val sort = QueueSort.entries.firstOrNull { it.name == stored.lastOrNull() }
                val fields = if (sort == null) stored.takeLast(4) else stored.dropLast(1)
                CollectionFilter(fields[0], fields[1], fields[2]).also {
                    it.targetSort = fields[3].toBoolean()
                    it.taskSort = sort ?: QueueSort.Oldest
                    if (hasTaskFilters) {
                        it.taskProject = saved[5].takeIf(String::isNotEmpty)?.removePrefix("project:")
                        it.taskPriority = saved[6].takeIf(String::isNotEmpty)
                        it.taskGroup = TaskGroup.entries.firstOrNull { group -> group.name == saved.getOrNull(7) } ?: TaskGroup.None
                        it.taskNote = saved.getOrNull(8)?.takeIf(String::isNotEmpty)
                        it.collectionSort = CollectionSort.entries.firstOrNull { sort -> sort.name == saved.getOrNull(9) }
                    }
                }
            }
        )
    }
}
