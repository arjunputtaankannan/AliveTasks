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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.input.KeyboardType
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
    Surface(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .builtInGlassButtonFace(HomeControlRadius, emphasized = false).appHapticClickable(onClick = onClick),
        color = glassAwareButtonContainerColor(Tile), shape = RoundedCornerShape(HomeControlRadius)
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
internal fun LibraryTrigger(onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val radius = HomeControlRadius
    Row(
        modifier.heightIn(min = if (LocalHomeGlass.current) 32.dp else LibraryButtonHeight).clip(RoundedCornerShape(radius))
            // The overlay draws the visible trigger. Its in-row placeholder only supplies position.
            .then(if (LocalHomeGlass.current && onClick == null) Modifier
                else Modifier.dayHomeGlass(radius, Tile, balanceReflection = true))
            .then(if (onClick == null) Modifier.graphicsLayer { alpha = 0f }
                .clearAndSetSemantics {} else Modifier.appHapticClickable(onClick = onClick))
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
internal fun LibraryQuickPanel(
    taskCount: Int,
    habitCount: Int?,
    projectCount: Int,
    noteCount: Int,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    open: (String) -> Unit
) {
    val panelShape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier.widthIn(max = 380.dp).fillMaxWidth(0.78f).heightIn(max = 350.dp).wrapContentHeight()
            .graphicsLayer {
                val fraction = progress().coerceIn(0f, 1f)
                shape = panelShape
                clip = true
                shadowElevation = 12.dp.toPx()
                alpha = fraction
                translationY = -8.dp.toPx() * (1f - fraction)
            }
            .clickable(interactionSource = null, indication = null) {}
            .then(if (LocalHomeGlass.current) Modifier.dayHomeGlass(22.dp, Paper, overlay = true) else Modifier),
        color = if (LocalHomeGlass.current) Color.Transparent else Paper,
        shape = panelShape
    ) {
        Column(
            Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(start = 24.dp, end = 16.dp, top = 52.dp, bottom = 8.dp)
        ) {
            LibrarySearchPrompt { open("Search") }
            Spacer(Modifier.height(4.dp))
            LibraryCollectionRow("Tasks", taskCount, "Open, completed and archived", ModernIcons.RoundedTasks, compact = true) { open("All tasks") }
            if (habitCount != null) LibraryCollectionRow("Habits", habitCount, "Routines and check-in history", HomeAddChoice.HABIT.icon, compact = true) { open("Habits") }
            LibraryCollectionRow("Projects", projectCount, "Active goals and finished work", HomeAddChoice.PROJECT.icon, compact = true) { open("Projects") }
            LibraryCollectionRow("Notes", noteCount, "Thoughts and linked context", HomeAddChoice.NOTE.icon, compact = true) { open("Notes") }
            Spacer(Modifier.height(4.dp))
            LibraryCollectionRow("Settings", null, "Theme, haptics and focus preferences", Icons.Outlined.Settings, compact = true, showDivider = false) { open("Settings") }
        }
    }
}

@Composable
private fun AppSettingsScreen(vm: MainViewModel, back: () -> Unit) {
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

    Column(Modifier.fillMaxWidth()) {
        LibraryBack("← DAY THREAD", back)
        Spacer(Modifier.height(8.dp))
        Heading("Settings")
        Spacer(Modifier.height(16.dp))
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
            HorizontalDivider(color = Ink.copy(alpha = .14f))
            val focusLayout by vm.focusLayoutPreference.collectAsStateWithLifecycle()
            SettingsChoices("Focus design", listOf("Energy", "Circle"), if (focusLayout == "D1_D2") "Circle" else "Energy") {
                vm.updateFocusLayoutPreference(if (it == "Circle") "D1_D2" else "D3_D4")
            }
        }
        Spacer(Modifier.height(12.dp))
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
            Spacer(Modifier.height(12.dp))
        }
        SettingsGroup("Calendar", Icons.Outlined.CalendarToday) {
            val use24HourTime = LocalUse24HourTime.current
            SettingsChoices("Time format", listOf("12-hour", "24-hour"), if (use24HourTime) "24-hour" else "12-hour") {
                vm.updateTimeFormat(it == "24-hour")
            }
            CalendarHoursSetting()
        }
        Spacer(Modifier.height(12.dp))
        SettingsGroup("App preferences", Icons.Outlined.Tune) {
            val floatingNavEnabled by vm.floatingNavEnabled.collectAsStateWithLifecycle()
            val dailyRitualsEnabled by vm.dailyRitualsEnabled.collectAsStateWithLifecycle()
            SettingsToggle("Daily rituals", dailyRitualsEnabled, vm::updateDailyRituals)
            SettingsToggle("Floating navigation", floatingNavEnabled, vm::updateFloatingNav)
            SettingsToggle("Haptic feedback", hapticsEnabled, ::updateHapticsEnabled)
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
private fun settingsSwitchColors(): SwitchColors = if (LocalDarkAppearance.current) {
    SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = ActionNavy,
        checkedBorderColor = ActionNavy,
        uncheckedThumbColor = Muted,
        uncheckedTrackColor = Paper,
        uncheckedBorderColor = FBorder
    )
} else SwitchDefaults.colors()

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
                    Box(Modifier.size(20.dp).glassControlHighlight(enabled))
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
    ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().background(settingsValuePillFill())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics(mergeDescendants = true) { heading() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, null, tint = Ink, modifier = Modifier.size(20.dp))
                Text(title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), content = content)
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
            if (dropdown) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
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
                    if (section != null && (index == 0 || section != group?.invoke(values[index - 1]))) {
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

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.libraryCollectionItems(
    kind: String, tasks: List<TaskWithRelatedNames>, deletedTasks: List<TaskWithRelatedNames>,
    projects: List<ProjectWithStats>, notes: List<NoteWithRelatedNames>, deletedNotes: List<NoteWithRelatedNames>,
    filters: CollectionFilter, visit: (String) -> Unit, back: () -> Unit,
    complete: (TaskWithRelatedNames) -> Unit,
    selection: CollectionSelection,
    applySelection: (CollectionBatchAction, Set<String>) -> Unit,
    hasFloatingNav: Boolean,
    today: LocalDate,
    collapseTaskGroupsByDefault: Boolean,
    vm: MainViewModel,
    schedule: (TaskWithRelatedNames, LocalDate) -> Unit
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
    val hasMatches = taskMatches.isNotEmpty() || projectMatches.isNotEmpty() || noteMatches.isNotEmpty()

    item(key = "collection-header") {
        if (!selection.active) {
            val controls: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hasMatches) ThemedBackButton("Select", onClick = selection::start)
                    CollectionViewMenu(kind, filters, tasks, deletedTasks, projects, notes, today,
                        collapseTaskGroupsByDefault, vm::updateCollapseTaskGroupsByDefault)
                }
            }
            if (hasFloatingNav) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { controls() }
            } else {
                LibraryBack("← DAY THREAD", back, trailing = controls)
            }
        }
        Spacer(Modifier.height(8.dp))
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
        if (!selection.active) {
            Spacer(Modifier.height(16.dp))
            CollectionTabs(kind, filters)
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
                TaskGroup.Priority -> matches.groupBy { it.task.priority.lowercase() }
                    .entries.sortedBy { priorityGroupRank(it.key) }
                    .map { (priority, entries) ->
                        TaskSection(priority, priority.replaceFirstChar { it.titlecase() }.ifBlank { "No priority" }, entries)
                    }
                TaskGroup.Status -> matches.groupBy { it.task.status }
                    .entries.sortedBy { (status, _) -> status == "Done" }
                    .map { (status, entries) -> TaskSection(status, status, entries) }
                TaskGroup.None -> {
                    val (done, open) = matches.partition { it.task.status == "Done" }
                    listOf(
                        TaskSection("open", null, open),
                        TaskSection("done", "Completed".takeIf { filters.selection in setOf("All", "Today") }, done)
                    )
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
                        val showScheduleActions = !isDone && filters.selection in setOf("All", "Inbox", "Due")
                        LibraryTaskRow(entry, isDone = isDone, open = { visit("Task/${entry.task.id}") },
                            focus = { visit("Energy/${entry.task.id}") }, complete = { complete(entry) },
                            today = today, vm = vm, selection = selection,
                            queueStatus = queueStatus,
                            scheduleActions = if (showScheduleActions) {
                                { QueueScheduleActions(today, entry, visit, schedule, vm) }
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
private fun CollectionTabs(kind: String, filters: CollectionFilter) {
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
                LibraryTabs(tabs, selected, grouped = true) { filters.selection = it }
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
                            filters.selection = tab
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
        Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button) { page = "View" },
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
        ThreadDropdownMenu(
            expanded = page != null,
            onDismissRequest = { page = null },
            containerColor = Paper,
            radius = 16.dp,
            modifier = Modifier.width(244.dp)
        ) {
            if (page != null && page != "View") {
                DropdownMenuItem(
                    modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius)),
                    text = { Text(page.orEmpty(), color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to Sort & filter", tint = Ink) },
                    onClick = rememberAppHapticAction { page = "View" }
                )
                TasksDivider(Modifier.padding(horizontal = 16.dp))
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
                    val toggleDefault = rememberAppHapticAction {
                        filters.taskGroupExpansionOverrides = emptySet()
                        updateCollapseTaskGroupsByDefault(!collapseTaskGroupsByDefault)
                    }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(HomeControlRadius))
                            .toggleable(collapseTaskGroupsByDefault, role = Role.Checkbox, onValueChange = { toggleDefault() })
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Collapse groups by default", Modifier.weight(1f), color = Ink,
                            fontFamily = ManropeFamily, fontSize = 13.sp)
                        TaskCheckboxMark(collapseTaskGroupsByDefault)
                    }
                }
                "Project" -> (listOf(null to "All projects") + (if (isTasks) listOf("" to "Personal") else emptyList()) + projectOptions).forEach { (id, name) ->
                    TaskViewMenuOption(name, selected = id == project) {
                        if (isTasks) filters.taskProject = id else filters.project = id.orEmpty()
                        page = null
                    }
                }
                "Priority" -> (listOf(null to "All priorities") + TaskPriorityOptions
                    .filter { isTasks || it != Task.NO_PRIORITY }.map { it to it })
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
private fun TasksDivider(modifier: Modifier = Modifier, color: Color = compactListDividerColor()) {
    HorizontalDivider(modifier, thickness = with(LocalDensity.current) { 1.toDp() }, color = color)
}

@Composable
private fun TasksMenuHeading(label: String, divider: Boolean = false) {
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
private fun TasksMenuLink(label: String, value: String? = null, onClick: () -> Unit) {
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
private fun TaskViewMenuOption(label: String, selected: Boolean = false, detail: String? = null, onClick: () -> Unit) {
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

private fun Task.isScheduledOn(date: String): Boolean =
    dueStartDate?.takeIf(String::isNotBlank)?.let { it <= date && date <= (dueEndDate ?: it) } == true

internal fun Task.isOverdueOn(date: String): Boolean =
    status != "Done" && dueStartDate?.takeIf(String::isNotBlank)?.let { (dueEndDate ?: it) < date } == true

private fun overdueAgeLabel(entry: TaskWithRelatedNames, today: LocalDate): String {
    val task = entry.task
    val due = runCatching { LocalDate.parse(task.dueEndDate ?: task.dueStartDate) }.getOrNull()
    return due?.let { "${java.time.temporal.ChronoUnit.DAYS.between(it, today)}d overdue" } ?: "Overdue"
}

private fun matchesTask(item: TaskWithRelatedNames, filters: CollectionFilter, today: String): Boolean {
    val task = item.task
    if (filters.taskProject != null && task.projectId.orEmpty() != filters.taskProject) return false
    if (filters.taskPriority != null && !task.priority.equals(filters.taskPriority, ignoreCase = true)) return false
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
    today: LocalDate, vm: MainViewModel, selection: CollectionSelection,
    queueStatus: String? = null, scheduleActions: (@Composable () -> Unit)? = null
) {
    val task = item.task
    val archived = task.deletedAt != null
    val schedule = task.scheduleDateTimeLabel(LocalUse24HourTime.current)
    val hasDate = !task.dueStartDate.isNullOrBlank() || !task.dueEndDate.isNullOrBlank()

    val glass = LocalHomeGlass.current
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
                PriorityText(task.priority)
                if (queueStatus != null) {
                    Text(queueStatus, color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp)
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
                    TaskFocusButton(iconOnlyFocus, focus)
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
internal fun TaskFocusButton(iconOnly: Boolean, focus: () -> Unit) {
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
                    modifier = if (iconOnly) Modifier.semantics { contentDescription = "Focus" } else Modifier
                )
                if (!iconOnly) Text("Focus", color = Ink, fontFamily = ManropeFamily, fontSize = 11.sp)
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
private fun ProjectDetailScreen(
    entry: ProjectWithStats, tasks: List<TaskWithRelatedNames>, notes: List<NoteWithRelatedNames>,
    today: LocalDate, plan: DayPlan, vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit,
    backLabel: String
) {
    val project = entry.project
    var menu by rememberSaveable { mutableStateOf(false) }
    val milestones by vm.projectMilestones.collectAsStateWithLifecycle()
    val projectMilestones = remember(milestones, project.id) {
        milestones.filter { it.projectId == project.id }.sortedBy { it.position }
    }
    val linkedTasks = remember(tasks, project.id) {
        tasks.filter { it.task.projectId == project.id && it.task.deletedAt == null }
    }
    val finished = remember(linkedTasks) {
        linkedTasks.filter { it.task.status == "Done" }.sortedBy { it.task.completedAt ?: it.task.lastEditedTime }
    }
    val remaining = remember(linkedTasks) { linkedTasks.filter { it.task.status != "Done" } }
    val current = remaining.firstOrNull { it.task.status.equals("In progress", true) }
        ?: remaining.firstOrNull { it.task.dueStartDate == today.toString() }
    val upcoming = remaining.filter { it.task.id != current?.task?.id }.sortedWith(
        compareBy<TaskWithRelatedNames>({ it.task.dueStartDate ?: "9999" }, { it.task.startTime ?: "24:00" }, { it.task.createdTime })
    )

    LibraryBack(backLabel, back) {
        Box {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
                    .appHapticClickable(role = Role.Button, onClickLabel = "More options") { menu = true },
                contentAlignment = Alignment.Center
            ) {
                Text("•••", color = Muted, fontSize = 18.sp)
            }
            ThreadDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                HapticDropdownMenuItem(text = { Text(if (project.archivedAt == null) "Archive project" else "Restore project") }, onClick = {
                    vm.updateProject(project.copy(archivedAt = if (project.archivedAt == null) System.currentTimeMillis() else null))
                    menu = false
                    back()
                })
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    ItemIconTitle(project.emoji) { Heading(project.name) }
    Spacer(Modifier.height(4.dp))
    project.description?.takeIf(String::isNotBlank)?.let {
        Text(it, color = Muted, fontFamily = ManropeFamily, fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(8.dp))
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("${entry.completedTasks} / ${entry.totalTasks} tasks complete", Modifier.weight(1f), color = Accent,
            fontFamily = ManropeFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        project.endDate?.let { Text("Due ${shortDate(it)}", color = Muted, fontFamily = PlexMonoFamily, fontSize = 8.sp) }
    }
    Spacer(Modifier.height(8.dp))
    Meter(entry.completedTasks, entry.totalTasks)
    if (projectMilestones.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Caption(projectMilestones.first().title.uppercase())
            Spacer(Modifier.weight(1f))
            Text("Date order⌄", color = Muted, fontFamily = ManropeFamily, fontSize = 9.sp)
        }
        projectMilestones.forEach { milestone ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                    if (milestone.completedAt != null) CompletionTick(Accent)
                    else Icon(Icons.Outlined.RadioButtonUnchecked, null, tint = Muted, modifier = Modifier.size(14.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(milestone.title, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp)
                milestone.plannedAt?.let { Caption(shortDate(it)) }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    finished.forEach { ProjectWorkRow(it, "DONE · ${it.task.completedAt?.let(::shortTimestamp) ?: shortDate(it.task.dueEndDate ?: today.toString())}", Accent, true,
        estimateMinutes = plan.estimateOrNull(it.task.id), noteCount = notes.count { note -> it.task.id in note.note.links() },
        open = { visit("Task/${it.task.id}") }) }
    current?.let { entryTask ->
        ProjectWorkRow(entryTask, "YOU ARE HERE · TODAY", Accent, true,
            estimateMinutes = plan.estimateOrNull(entryTask.task.id), noteCount = notes.count { note -> entryTask.task.id in note.note.links() },
            open = { visit("Task/${entryTask.task.id}") }, focus = { visit("Energy/${entryTask.task.id}") })
    }
    upcoming.forEach { entryTask ->
        val date = entryTask.task.dueStartDate?.let(::shortDate) ?: "UNSCHEDULED"
        ProjectWorkRow(entryTask, "UP NEXT · $date", Muted, false,
            estimateMinutes = plan.estimateOrNull(entryTask.task.id), noteCount = notes.count { note -> entryTask.task.id in note.note.links() },
            open = { visit("Task/${entryTask.task.id}") }, focus = { visit("Energy/${entryTask.task.id}") })
    }
    if (linkedTasks.isEmpty()) Text("No project tasks yet.", color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
    val projectNotes = notes.filter { it.note.projectId == project.id }
    if (projectNotes.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = FBorder)
        Spacer(Modifier.height(8.dp))
        Caption("PROJECT NOTES · ${projectNotes.size}")
        Spacer(Modifier.height(4.dp))
        Text(projectNotes.joinToString(" · ") { if (it.note.isEncrypted) "Locked note" else it.note.title.ifBlank { "Untitled" } } + "  ↗",
            Modifier.appHapticClickable { visit("Note/${projectNotes.first().note.id}") }, color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp)
    }
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FActionButton("+ Task", Modifier.weight(1f)) { visit("Create project task/${project.id}") }
        FActionButton("+ Note", Modifier.weight(1f)) { visit("Create project note/${project.id}") }
    }
    DetailEditAction("Edit project") { visit("Edit project/${project.id}") }
}

@Composable
private fun ProjectWorkRow(
    item: TaskWithRelatedNames,
    label: String,
    color: Color,
    emphasized: Boolean,
    estimateMinutes: Int?,
    noteCount: Int,
    open: () -> Unit,
    focus: () -> Unit = open
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 78.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable(onClick = open), verticalAlignment = Alignment.Top) {
        Box(Modifier.width(18.dp).height(78.dp), contentAlignment = Alignment.TopCenter) {
            val borderColor = FBorder
            Canvas(Modifier.fillMaxSize()) {
                drawLine(borderColor, androidx.compose.ui.geometry.Offset(center.x, 10.dp.toPx()),
                    androidx.compose.ui.geometry.Offset(center.x, size.height), 1.dp.toPx())
            }
            Spacer(Modifier.padding(top = 4.dp).size(if (emphasized) 14.dp else 11.dp)
                .background(Paper, CircleShape).border(if (emphasized) 3.dp else 2.dp, color, CircleShape))
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f).padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, color = if (emphasized) Accent else Muted, fontFamily = ManropeFamily, fontSize = 8.sp, fontWeight = FontWeight.Medium)
            Text(item.task.taskName, color = if (item.task.status == "Done") Muted else Ink, fontFamily = ManropeFamily,
                fontSize = 17.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp)
            val details = buildList {
                estimateMinutes?.let { add("$it min") }
                if (noteCount > 0) add("$noteCount ${if (noteCount == 1) "note" else "notes"}")
            }.joinToString(" · ")
            if (details.isNotEmpty()) Text("$details ↗", color = Muted, fontFamily = ManropeFamily, fontSize = 10.sp)
        }
        if (item.task.status != "Done") Text("▷ Focus", Modifier.appHapticClickable(onClick = focus).padding(top = 24.dp), color = Accent, fontFamily = ManropeFamily, fontSize = 10.sp)
    }
}

@Composable
private fun FActionButton(label: String, modifier: Modifier = Modifier, primary: Boolean = true, action: () -> Unit) {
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
private fun TaskDetailScreen(
    item: TaskWithRelatedNames, tasks: List<TaskWithRelatedNames>, notes: List<NoteWithRelatedNames>,
    today: LocalDate, plan: DayPlan, timer: ThreadTimer, vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit, complete: () -> Unit
) {
    val task = item.task
    var menu by rememberSaveable { mutableStateOf(false) }
    val order = plan.order
    val essentialId = remember(tasks, order, today) {
        val date = today.toString()
        tasks.asSequence().filter { candidate ->
            candidate.task.status != "Done" && candidate.task.dueStartDate?.let { start ->
                start <= date && date <= (candidate.task.dueEndDate ?: start)
            } == true
        }.minWithOrNull(dayTaskOrder(order))?.task?.id
    }
    val isEssential = essentialId == task.id
    val use24HourTime = LocalUse24HourTime.current
    val startLabel = task.startTime?.takeIf(String::isNotBlank)?.let {
        parseThreadTime(it)?.formatThreadTime(use24HourTime) ?: it
    }
    val endLabel = task.endTime?.takeIf(String::isNotBlank)?.let {
        parseThreadTime(it)?.formatThreadTime(use24HourTime) ?: it
    }
    val statusLabel = if (task.deletedAt != null) "Archived · ${task.status}" else task.status
    val linked = remember(notes, task.id) { notes.filter { task.id in it.note.links() } }
    val focusActive = timer.taskId == task.id

    LibraryBack("← BACK TO YOUR WORK", back) {
        Box {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
                    .appHapticClickable(role = Role.Button, onClickLabel = "More options") { menu = true },
                contentAlignment = Alignment.Center
            ) {
                Text("•••", color = Muted, fontSize = 18.sp)
            }
            ThreadDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                HapticDropdownMenuItem(text = { Text(if (task.deletedAt != null) "Restore task" else "Archive task") }, onClick = {
                    if (task.deletedAt != null) vm.restoreTask(task.id) else vm.deleteTask(task.id)
                    menu = false
                })
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Caption(statusLabel.uppercase())
            ItemIconTitle(task.emoji) { DayThreadHeading(task.taskName) }
            if (item.projectName != null && task.projectId != null) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { visit("Project/${task.projectId}") },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val projectColor = item.projectColor?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
                    Box(Modifier.size(8.dp).background(projectColor ?: DefaultProjectColor, CircleShape))
                    Text(item.projectName.uppercase(), color = Ink, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                    Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(14.dp))
                }
            }
            task.taskDescription?.takeIf(String::isNotBlank)?.let { description ->
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(description, color = Ink, fontFamily = ManropeFamily, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }
        }
    }
    Spacer(Modifier.height(24.dp))
    Caption("TASK DETAILS")
    Spacer(Modifier.height(8.dp))
    val estimated = scheduledTaskMinutes(task) ?: plan.estimateOrNull(task.id)
    val dateRange = listOfNotNull(task.dueStartDate, task.dueEndDate)
        .distinct().joinToString(" – ") { date ->
            runCatching { LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM yyyy")) }.getOrDefault(date)
        }
    val timeRange = when {
        startLabel != null && endLabel != null -> "$startLabel – $endLabel"
        endLabel != null -> "Ends at $endLabel"
        else -> startLabel ?: "Anytime"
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
        "DATE" to dateRange.ifBlank { "Unscheduled" },
        "TIME" to timeRange,
        estimated?.let { "ESTIMATE" to "$it min" },
        "PRIORITY" to if (isEssential) "${task.priority} · Today’s essential" else task.priority,
        RecurrenceHelper.getShortLabel(task.recurrenceRule)?.let { "REPEATS" to RecurrenceHelper.getLabel(task.recurrenceRule) },
        reminder?.let { "REMINDER" to it },
        task.completedAt?.takeIf { task.status == "Done" }?.let { "COMPLETED" to taskDetailTimestamp(it, use24HourTime) }
    )
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            facts.forEachIndexed { index, (label, value) ->
                if (index > 0) HorizontalDivider(color = compactListDividerColor())
                TaskDetailFact(label, value)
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
    if (focusActive) {
        Spacer(Modifier.height(16.dp))
        Caption(if (timer.deadline == 0L) "FOCUS PAUSED · READY TO RESUME" else "FOCUS IN PROGRESS")
    }
    if (linked.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Caption("LINKED NOTES · ${linked.size}")
        Spacer(Modifier.height(4.dp))
        linked.forEach { linkedNote ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { visit("Note/${linkedNote.note.id}") }, verticalAlignment = Alignment.CenterVertically) {
                Text(if (linkedNote.note.isEncrypted) "Locked note" else linkedNote.note.title.ifBlank { "Untitled note" },
                    Modifier.weight(1f), color = Accent, fontFamily = ManropeFamily, fontSize = 13.sp)
                Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(14.dp))
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (focusActive) {
            FActionButton("Open focus", Modifier.weight(1f)) { visit("Energy/${task.id}") }
            FActionButton("End session", Modifier.weight(1f), primary = false) { timer.end() }
        } else if (task.status != "Done") FActionButton("Start focus", Modifier.weight(1f)) { visit("Energy/${task.id}") }
        FActionButton(if (task.status == "Done") "Reopen" else "Mark done", Modifier.weight(1f), primary = false, action = complete)
    }
    Spacer(Modifier.height(16.dp))
    Text("Created ${taskDetailTimestamp(task.createdTime, use24HourTime)}", color = Muted,
        fontFamily = ManropeFamily, fontSize = 12.sp)
    Text("Edited ${taskDetailTimestamp(task.lastEditedTime, use24HourTime)}", color = Muted,
        fontFamily = ManropeFamily, fontSize = 12.sp)
    DetailEditAction("Edit task") { visit("Edit task/${task.id}") }
}

private fun taskDetailTimestamp(value: Long, use24HourTime: Boolean): String = runCatching {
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
private fun TaskDetailFact(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Caption(label)
        Text(value, color = Ink, fontFamily = ManropeFamily, fontSize = 15.sp)
    }
}

@Composable
private fun NoteDetailScreen(
    entry: NoteWithRelatedNames, tasks: List<TaskWithRelatedNames>, today: LocalDate,
    vm: MainViewModel, visit: (String) -> Unit, back: () -> Unit, body: String, changeLock: () -> Unit
) {
    val note = entry.note
    val context = androidx.compose.ui.platform.LocalContext.current
    val shortcutFeedback = LocalThreadFeedback.current
    var menu by rememberSaveable { mutableStateOf(false) }
    LibraryBack("← BACK TO YOUR WORK", back) {
        Box {
            Icon(Icons.Outlined.MoreHoriz, contentDescription = "Note options",
                tint = Muted, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable { menu = true }.padding(8.dp))
            ThreadDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                HapticDropdownMenuItem(text = { Text(if (note.isEncrypted) "Remove note lock" else "Lock note") }, onClick = {
                    menu = false
                    changeLock()
                })
                HapticDropdownMenuItem(text = { Text(if (note.isPinned) "Remove favorite" else "Add favorite") }, onClick = {
                    vm.toggleNotePinned(note.id, !note.isPinned); menu = false
                })
                if (note.deletedAt == null && HomeScreenShortcuts.isSupported(context)) {
                    HapticDropdownMenuItem(text = { Text("Add to home screen") }, onClick = {
                        menu = false
                        if (!HomeScreenShortcuts.pin(context, note)) shortcutFeedback("Could not add shortcut")
                    })
                }
                if (note.deletedAt != null) HapticDropdownMenuItem(text = { Text("Restore note") }, onClick = { vm.restoreNote(note.id); menu = false })
            }
        }
    }
    val edited = java.time.Instant.ofEpochMilli(note.lastEditedTime).atZone(java.time.ZoneId.systemDefault())
    val editedLabel = if (edited.toLocalDate() == today) "TODAY" else edited.format(DateTimeFormatter.ofPattern("MMM d")).uppercase()
    Spacer(Modifier.height(8.dp))
    Text("NOTE · EDITED $editedLabel, ${edited.format(DateTimeFormatter.ofPattern("HH:mm"))}",
        color = Muted, fontFamily = noteReadingFont(), fontSize = 10.sp)
    Spacer(Modifier.height(24.dp))
    ItemIconTitle(note.emoji) {
        Text(note.title.ifBlank { "Untitled" }, color = Ink, fontFamily = noteReadingFont(FontWeight.Medium),
            fontWeight = FontWeight.Medium, fontSize = 37.sp, lineHeight = 45.sp)
    }
    val linkedTasks = tasks.filter { it.task.id in note.links() }
    if (entry.projectName != null || linkedTasks.isNotEmpty()) Spacer(Modifier.height(16.dp))
    if (entry.projectName != null && note.projectId != null) {
        NoteDetailLink(entry.projectName, Icons.Outlined.Layers) { visit("Project/${note.projectId}") }
    }
    linkedTasks.forEach { linked ->
        NoteDetailLink(linked.task.taskName, Icons.Outlined.CheckCircle) { visit("Task/${linked.task.id}") }
    }
    Spacer(Modifier.height(24.dp))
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
    val editNote = { visit("Edit note/${note.id}") }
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
    Spacer(Modifier.height(16.dp))
    Text("Created ${shortTimestamp(note.createdTime)} · Saved on this device",
        color = Muted, fontFamily = noteReadingFont(), fontSize = 11.sp)
    DetailEditAction("Edit note", editNote)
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
            Text(label, Modifier.weight(1f, fill = false), color = Accent, fontFamily = noteReadingFont(), fontSize = 14.sp)
            Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(13.dp))
        }
    }
    HorizontalDivider(color = FBorder)
}

private fun shortTimestamp(value: Long): String = runCatching {
    java.time.Instant.ofEpochMilli(value).atZone(java.time.ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d"))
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
    Spacer(Modifier.height(8.dp))
    DayThreadHeading("Habits")
    LibraryTabs(listOf("Active", "Archived"), if (archivedView) "Archived" else "Active") {
        archivedView = it == "Archived"
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HapticIconButton(onClick = { weekOffset-- }) { Icon(Icons.Outlined.KeyboardArrowLeft, "Previous week", tint = Muted) }
        Text("${monday.dayOfMonth}–${sunday.dayOfMonth} ${sunday.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${sunday.year}  ⌄",
            Modifier.weight(1f).appHapticClickable { openDatePicker(monday) { picked ->
                weekOffset = java.time.temporal.ChronoUnit.WEEKS.between(today.minusDays(today.dayOfWeek.value - 1L), picked.minusDays(picked.dayOfWeek.value - 1L)).toInt()
            } }, color = Ink, fontFamily = ManropeFamily, fontSize = 13.sp)
        HapticIconButton(onClick = { if (weekOffset < 0) weekOffset++ }) {
            Icon(Icons.Outlined.KeyboardArrowRight, "Next week", tint = if (weekOffset < 0) Muted else Tile)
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
    projects: List<ProjectWithStats>, notes: NotesFeedState, deletedNotes: List<NoteWithRelatedNames>, habits: List<Habit>, plan: DayPlan, timer: ThreadTimer, visit: (String) -> Unit,
    toggle: (Habit) -> Unit, complete: (TaskWithRelatedNames) -> Unit,
    previousRoute: String?,
    dailyRitualsEnabled: Boolean,
    collapseTaskGroupsByDefault: Boolean,
    vm: MainViewModel, back: () -> Unit, noteAccess: NoteAccess, hasFloatingNav: Boolean,
    collectionSelection: CollectionSelection, applySelection: (CollectionBatchAction, Set<String>) -> Unit) {
    val project = projects.find { it.project.id == id }
    val task = (tasks + deletedTasks).find { it.task.id == id }
    val note = (notes.notes + deletedNotes).find { it.note.id == id }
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
        "Settings" -> item { AppSettingsScreen(vm, back) }
        "Search" -> item { ThreadSearch(tasks, projects, notes, habits, dailyRitualsEnabled, visit) }
        "Create task", "Create dated task", "Create project task", "Edit task" -> item {
            if (kind == "Edit task" && task == null) {
                BodyCaption("This task is no longer available. Go back and choose another task.")
                return@item
            }
            TaskDraftScreen(
                task = if (kind == "Edit task") task else null,
                initialDate = when (kind) { "Create dated task" -> id; "Edit task" -> task?.task?.dueStartDate; else -> null },
                initialProjectId = if (kind == "Create project task") id else if (kind == "Edit task") task?.task?.projectId else null,
                projects = projects,
                today = today,
                plan = plan,
                vm = vm,
                onSaved = { back() }
            )
        }
        "Edit project" -> project?.let { entry -> item { ProjectDraftScreen(project = entry.project, vm = vm, onSaved = { back() }) } }
        "Edit note" -> item {
            if (note == null) {
                ThemedBackButton("← BACK", back)
                Caption("Note unavailable")
            } else {
                // Keep the draft in memory while PIN entry hides the editor after backgrounding.
                val draft = remember(note.note.id) { NoteDraftMemory() }
                NoteVaultGate(note.note, noteAccess, vm, back, hasDraft = draft.draft?.dirty == true) { body, _ ->
                    NoteDraftScreen(note.note, body, note.note.projectId, projects, tasks, vm, back, draft)
                }
            }
        }
        "Habits" -> item {
            val backLabel = if (previousRoute == "Library") "← LIBRARY" else "← DAY THREAD"
            HabitHistoryScreen(habits, LocalDate.now(), plan, vm::updateHabit, backLabel, back, id.ifEmpty { null })
        }
        "All tasks", "Projects", "Notes" -> {
            libraryCollectionItems(
                kind, tasks, deletedTasks, projects, notes.notes, deletedNotes, filters, visit, back,
                complete, collectionSelection, applySelection, hasFloatingNav, LocalDate.now(), collapseTaskGroupsByDefault, vm
            ) { entry, date ->
                val task = entry.task
                val duration = runCatching {
                    java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(task.dueStartDate), LocalDate.parse(task.dueEndDate))
                }.getOrNull()
                vm.rescheduleTask(task.id, date.toString(), duration?.let { date.plusDays(it).toString() })
            }
        }
        "Project" -> item {
            if (project != null) {
                val backLabel = when (previousRoute) {
                    "Day thread" -> "← DAY THREAD"
                    "Projects" -> "← PROJECTS"
                    else -> "← BACK TO YOUR WORK"
                }
                ProjectDetailScreen(project, tasks, notes.notes, today, plan, vm, visit, back, backLabel)
            } else {
                ThemedBackButton("← BACK", back)
                BodyCaption("Project unavailable")
            }
        }
        "Task" -> item {
            if (task != null) TaskDetailScreen(task, tasks, notes.notes, today, plan, timer, vm, visit, back) { complete(task) }
            else {
                ThemedBackButton("← BACK", back)
                BodyCaption("Task unavailable")
            }
        }
        "Note" -> item {
            if (note == null) {
                ThemedBackButton("← BACK", back)
                Caption("Note unavailable")
            } else NoteVaultGate(note.note, noteAccess, vm, back) { body, changeLock ->
                NoteDetailScreen(note, tasks, today, vm, visit, back, body, changeLock)
            }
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

@Composable
private fun TaskDraftScreen(
    task: TaskWithRelatedNames?,
    initialDate: String?,
    initialProjectId: String?,
    projects: List<ProjectWithStats>,
    today: LocalDate,
    plan: DayPlan,
    vm: MainViewModel,
    onSaved: () -> Unit
) {
    val original = task?.task
    var title by rememberSaveable(original?.id, initialDate) { mutableStateOf(original?.taskName.orEmpty()) }
    var emoji by rememberSaveable(original?.id) { mutableStateOf(original?.emoji) }
    var description by rememberSaveable(original?.id, initialDate) { mutableStateOf(original?.taskDescription.orEmpty()) }
    var date by rememberSaveable(original?.id, initialDate) { mutableStateOf(initialDate ?: original?.dueStartDate) }
    var projectId by rememberSaveable(original?.id, initialProjectId) { mutableStateOf(initialProjectId) }
    var priority by rememberSaveable(original?.id) { mutableStateOf(original?.priority ?: Task.NO_PRIORITY) }
    var endDate by rememberSaveable(original?.id, initialDate) { mutableStateOf(original?.dueEndDate) }
    var startTime by rememberSaveable(original?.id) { mutableStateOf(original?.startTime) }
    var endTime by rememberSaveable(original?.id) { mutableStateOf(original?.endTime) }
    var recurrence by rememberSaveable(original?.id) { mutableStateOf(original?.recurrenceRule) }
    val draftId = rememberSaveable(original?.id) { original?.id ?: java.util.UUID.randomUUID().toString() }
    val schedule = (original ?: Task(id = draftId, taskName = "")).copy(
        dueStartDate = date, dueEndDate = endDate, startTime = startTime, endTime = endTime, recurrenceRule = recurrence
    )
    val autoEstimate = scheduledTaskMinutes(schedule)
    var estimate by rememberSaveable(original?.id) { mutableStateOf(original?.id?.let(plan::estimateOrNull)?.toString().orEmpty()) }
    val feedback = LocalThreadFeedback.current
    var saving by remember { mutableStateOf(false) }
    var editorVisible by remember { mutableStateOf(true) }
    DisposableEffect(Unit) { onDispose { editorVisible = false } }
    var saveFailed by rememberSaveable { mutableStateOf(false) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val titleMissing = attempted && title.isBlank()
    val minutes = estimate.toIntOrNull()?.takeIf { it in 1..9999 }
    val estimateInvalid = estimate.isNotBlank() && minutes == null
    DayThreadHeading(if (original == null) "Add task" else "Edit task")
    IconTitleRow(emoji, "Task icon", !saving, onIconChange = { emoji = it }) {
        OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Task") }, singleLine = true, enabled = !saving,
            isError = titleMissing, supportingText = if (titleMissing) ({ Text("Enter a task name.") }) else null)
    }
    OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 2, enabled = !saving)
    Spacer(Modifier.height(16.dp))
    Caption("SCHEDULE")
    Spacer(Modifier.height(4.dp))
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(4.dp)) {
            val dates = listOfNotNull(date, endDate).distinct().joinToString(" → ", transform = ::shortDate)
            BodyCaption(dates.ifBlank { "Inbox · unscheduled" })
            ListScheduleButton(schedule, today, autoEstimate ?: minutes, enabled = !saving,
                emptyLabel = if (date == null) "Set date and time" else null) { from, until, start, end, repeat ->
                date = from.toString()
                endDate = until.toString()
                startTime = start?.toString()
                endTime = end?.toString()
                recurrence = repeat
            }
            if (date != null && !saving) HapticTextButton(onClick = {
                date = null
                endDate = null
                startTime = null
                endTime = null
                recurrence = null
            }) { Text("Move to Inbox") }
        }
    }
    Spacer(Modifier.height(8.dp))
    if (autoEstimate != null) {
        TaskDetailFact("ESTIMATE · FROM SCHEDULE", "$autoEstimate min")
    } else if (original != null) {
        OutlinedTextField(estimate, { estimate = it }, Modifier.fillMaxWidth(),
            label = { Text("Estimate in minutes") }, singleLine = true, enabled = !saving, isError = estimateInvalid,
            supportingText = if (estimateInvalid) ({ Text("Enter a whole number from 1 to 9999.") }) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
    }
    Caption("PROJECT")
    CommandStrip {
        Command("Personal", projectId == null) { projectId = null }
        projects.filter { it.project.archivedAt == null && it.project.deletedAt == null }.forEach { entry ->
            Command(entry.project.name, entry.project.id == projectId) { projectId = entry.project.id }
        }
    }
    Caption("PRIORITY")
    CommandStrip {
        TaskPriorityOptions.forEach { value ->
            Command(value, priority.equals(value, ignoreCase = true)) { priority = value }
        }
    }
    if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (saveFailed) Text("Couldn’t save the task. Your draft is still here.", color = RailRed)
    if (!saving) Command(if (saveFailed) "Retry save" else "Save task", true) {
        attempted = true
        if (title.isNotBlank() && (autoEstimate != null || !estimateInvalid)) {
            saving = true
            saveFailed = false
            val savedMinutes = minutes
            val saved: (Boolean) -> Unit = saved@{ success ->
                if (!editorVisible) return@saved
                saving = false
                saveFailed = !success
                if (success) {
                    if (original != null && savedMinutes != null && autoEstimate == null) plan.allocate(original.id, savedMinutes)
                    feedback("Task saved")
                    onSaved()
                }
            }
            if (original == null) vm.createTask(title.trim(), description.trim().ifBlank { null }, date, endDate,
                projectId, priority, startTime = startTime, endTime = endTime, recurrenceRule = recurrence, emoji = emoji, onSaved = saved)
            else vm.updateTask(original.copy(emoji = emoji), title.trim(), description.trim().ifBlank { null }, date,
                endDate,
                projectId, priority, original.subtasksJson, original.reminderTimeMillis,
                original.reminderMode, startTime, endTime, recurrence, onSaved = saved)
        }
    }
}

@Composable
private fun ProjectDraftScreen(project: Project, vm: MainViewModel, onSaved: () -> Unit) {
    var name by rememberSaveable(project.id) { mutableStateOf(project.name.orEmpty()) }
    var emoji by rememberSaveable(project.id) { mutableStateOf(project.emoji) }
    var description by rememberSaveable(project.id) { mutableStateOf(project.description.orEmpty()) }
    var targetDate by rememberSaveable(project.id) { mutableStateOf(project.endDate) }
    val openDatePicker = LocalThemedDatePicker.current
    Heading("Project details")
    IconTitleRow(emoji, "Project icon", onIconChange = { emoji = it }) {
        OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Project name") }, singleLine = true)
    }
    OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 3)
    Command("Target: ${targetDate ?: "Choose date"}") {
        openDatePicker(targetDate?.let(LocalDate::parse) ?: LocalDate.now()) { targetDate = it.toString() }
    }
    Command("Save project", true) {
        if (name.isNotBlank()) {
            vm.updateProject(project.copy(name = name.trim(), emoji = emoji, description = description.trim().ifBlank { null }, endDate = targetDate, lastEditedTime = System.currentTimeMillis()))
            onSaved()
        }
    }
}

@Composable
private fun ThreadSearch(tasks: List<TaskWithRelatedNames>, projects: List<ProjectWithStats>, notes: NotesFeedState, habits: List<Habit>, dailyRitualsEnabled: Boolean, visit: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val term = query.trim()
    Heading("Search everything")
    OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(),
        label = { Text(if (dailyRitualsEnabled) "Tasks, habits, projects, notes" else "Tasks, projects, notes") }, singleLine = true)
    val matches = remember(term, tasks, habits, projects, notes, dailyRitualsEnabled) {
        buildList<Triple<String, String, String>> {
            if (term.isNotEmpty()) {
                tasks.filter { entry ->
                    listOfNotNull(entry.task.taskName, entry.task.taskDescription, entry.projectName).any { it.contains(term, true) }
                }.forEach { add(Triple(it.task.taskName, "Task", "Task/${it.task.id}")) }
                if (dailyRitualsEnabled) habits.filter { it.name.contains(term, true) }.forEach { add(Triple(it.name, "Habit", "Habits")) }
                projects.filter { it.project.name.contains(term, true) }.forEach { add(Triple(it.project.name, "Project", "Project/${it.project.id}")) }
                notes.notes.filter { !it.note.isEncrypted && (it.note.title.contains(term, true) || it.note.content.contains(term, true)) }
                    .forEach { add(Triple(it.note.title, "Note", "Note/${it.note.id}")) }
            }
        }
    }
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
            Command("Clear search") { query = "" }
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
                    Icon(if (block.checked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                        if (block.checked) "Checked" else "Unchecked",
                        tint = if (block.checked) Accent else Muted, modifier = Modifier.size(18.dp))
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
                        fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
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
                        if (block != null && normalized != null) replaceTarget?.invoke(block, normalized)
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
