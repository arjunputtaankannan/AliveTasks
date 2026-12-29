package com.example.alivetasks.ui.settings
import android.graphics.Bitmap
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import kotlin.math.roundToInt
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import com.example.alivetasks.ui.theme.ActionNavy
import com.example.alivetasks.ui.theme.LocalAppAppearance
import com.example.alivetasks.ui.theme.GlassBackground
import com.example.alivetasks.ui.theme.DarkOnSurfaceVariant
import com.example.alivetasks.ui.theme.DarkSurfaceVariant
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.profile.LocalProfile
import com.example.alivetasks.ui.profile.ProfileNameRow

@Composable
internal fun AppSettingsScreen(vm: MainViewModel, openLibrary: () -> Unit, modifier: Modifier = Modifier,
    profile: LocalProfile, profilePhoto: Bitmap?, editProfile: () -> Unit,
    replayTutorial: () -> Unit) {
    val settingsScroll = rememberLazyListState()
    var templatePage by rememberSaveable { mutableStateOf<TemplatePage?>(null) }
    var showPriorityColors by rememberSaveable { mutableStateOf(false) }
    var showBackup by rememberSaveable { mutableStateOf(false) }
    if (showBackup) {
        BackupSettingsPage(vm, onBack = { showBackup = false })
        return
    }
    templatePage?.let { initialPage ->
        TemplateTypesScreen(initialPage, onBack = { templatePage = null })
        return
    }
    if (showPriorityColors) {
        PriorityColorsPage(onBack = { showPriorityColors = false })
        return
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }
    var resetError by rememberSaveable { mutableStateOf(false) }
    if (confirmReset) {
        SettingsDialog(
            heading = "Restore default settings?",
            onDismiss = { if (!resetting) confirmReset = false },
            confirm = {
                DialogConfirmButton(if (resetting) "Resetting…" else "Reset settings", enabled = !resetting) {
                    resetting = true
                    resetError = false
                    scope.launch {
                        try {
                            vm.resetSettings(context)
                            Toast.makeText(context, "Default settings restored", Toast.LENGTH_SHORT).show()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            resetError = true
                        } finally {
                            resetting = false
                        }
                    }
                }
            }
        ) {
            Text(
                "This clears all saved views and resets app and Alive Secrets preferences. " +
                    "Your vault will require its passcode. Your backup drive will disconnect and scheduled backups will stop. " +
                    "Your content, profile, templates, and existing backups are kept." +
                    (if (resetError) "\n\nThe reset was interrupted. Try again." else ""),
                fontFamily = PrimaryFontFamily
            )
        }
    }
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

    val appearance by vm.themePreference.collectAsStateWithLifecycle()
    val glass = appearance == com.example.alivetasks.ui.theme.ThemePreference.GLASS.value
    LazyColumn(
        modifier = modifier,
        state = settingsScroll,
        contentPadding = PaddingValues(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings-heading") {
            Column(verticalArrangement = Arrangement.spacedBy(PageTitleTopPadding)) {
                Box(Modifier.heightIn(min = PageControlsHeight), contentAlignment = Alignment.CenterStart) {
                    LibraryTrigger(onClick = openLibrary)
                }
                DayThreadHeading("Settings")
            }
        }
        item(key = "profile") {
            SettingsSection("Profile") {
                Row(Modifier.fillMaxWidth().settingsRowClick(editProfile).padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProfileNameRow(profile, profilePhoto, Modifier.weight(1f))
                    Icon(ModernIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(16.dp))
                }
            }
        }
        item(key = "Appearance") {
            SettingsSection("Appearance") {
                val themes = com.example.alivetasks.ui.theme.ThemePreference.entries
                SettingsChoices("Theme", ModernIcons.Palette, themes.map { it.value }, appearance,
                    tutorialControl = TutorialControl.Theme, choose = vm::updateThemePreference)
                if (glass) {
                    val finish by vm.glassFinish.collectAsStateWithLifecycle()
                    SettingsGlassFinish(finish, vm::updateGlassFinish, vm::saveGlassFinish)
                }
                SettingsItemRow("Wallpaper", ModernIcons.Image) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsWallpaperButton(onClick = { wallpaperPicker.launch(arrayOf("image/*")) }) {
                            Text(if (wallpaper == null) "Choose image" else "Change", color = settingsControlLabel(Ink),
                                fontFamily = PrimaryFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                        if (wallpaper != null) {
                            SettingsWallpaperButton(onClick = {
                                vm.updateHomeWallpaper(null)
                                wallpaperError = false
                            }) {
                                Icon(ModernIcons.Close, "Remove wallpaper", tint = settingsControlLabel(Ink), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                if (wallpaperError) Text("Couldn’t save access to this image. Choose another image.",
                    Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error)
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
                        ModernIcons.Layers,
                        presets.keys.toList(),
                        background.label,
                        swatch = { presets[it]?.swatch },
                        group = { if (presets[it]?.dark == true) "Dark" else "Light" }
                    ) { label -> presets[label]?.let(vm::updateGlassBackground) }
                }
                SettingsLink("Priority colors", ModernIcons.Flag, "Choose priority colors for tasks and projects.") {
                    showPriorityColors = true
                }
            }
        }
        if (glass) {
            item(key = "Trays and popups") {
                SettingsSection("Trays and popups") {
                    val finish by vm.overlayGlassFinish.collectAsStateWithLifecycle()
                    val opacity by vm.overlayWallpaperOpacity.collectAsStateWithLifecycle()
                    SettingsGlassFinish(finish, vm::updateOverlayGlassFinish, vm::saveOverlayGlassFinish,
                        label = "Tray and popup glass finish")
                    val opacityLabel = if (wallpaper == null) "Background opacity" else "Wallpaper opacity"
                    SettingsWallpaperOpacity(opacity, vm::updateOverlayWallpaperOpacity, vm::saveOverlayWallpaperOpacity,
                        minimum = 0f, label = opacityLabel, description = "Tray and popup ${opacityLabel.lowercase()}")
                }
            }
        }
        item(key = "app-appearance") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { AppAppearanceSettings() }
        }
        item(key = "Calendar") {
            SettingsSection("Calendar") {
                val use24HourTime = LocalUse24HourTime.current
                SettingsChoices("Time format", ModernIcons.Clock, listOf("12-hour", "24-hour"), if (use24HourTime) "24-hour" else "12-hour") {
                    vm.updateTimeFormat(it == "24-hour")
                }
                CalendarHoursSetting()
            }
        }
        item(key = "Home") {
            SettingsSection("Home and launch") {
                val defaultLaunchPage by vm.defaultLaunchTab.collectAsStateWithLifecycle()
                val dailyRitualsEnabled by vm.dailyRitualsEnabled.collectAsStateWithLifecycle()
                val launchPages = LaunchPage.available(dailyRitualsEnabled)
                val selectedLaunchPage = LaunchPage.fromPreference(defaultLaunchPage).let {
                    if (it in launchPages) it else LaunchPage.HOME
                }
                SettingsChoices(
                    "Default launch page",
                    ModernIcons.RoundedHome,
                    launchPages.map { it.label },
                    selectedLaunchPage.label
                ) { label ->
                    launchPages.firstOrNull { it.label == label }?.destination?.routeName?.let(vm::setDefaultLaunchTab)
                }
                val compactHome by vm.compactHome.collectAsStateWithLifecycle()
                SettingsToggle("Compact Home", ModernIcons.Collapse, compactHome, vm::updateCompactHome,
                    description = "Show a denser task list on Home.")
                val autoScrollOpenTask by vm.autoScrollOpenTask.collectAsStateWithLifecycle()
                SettingsToggle("Auto-scroll on Home", ModernIcons.ArrowDown, autoScrollOpenTask, vm::updateAutoScrollOpenTask,
                    description = "Jump to the first open task in Today’s list at launch.")
            }
        }
        item(key = "Daily rituals") {
            SettingsSection("Daily rituals") {
                val dailyRitualsEnabled by vm.dailyRitualsEnabled.collectAsStateWithLifecycle()
                SettingsToggle("Daily rituals", ModernIcons.Ritual, dailyRitualsEnabled, vm::updateDailyRituals,
                    description = "Show ritual check-ins on Home and enable the Rituals page.")
                if (dailyRitualsEnabled) {
                    val ritualLayout by vm.dailyRitualLayout.collectAsStateWithLifecycle()
                    SettingsChoices("Ritual layout", ModernIcons.RoundedTasks, listOf("Cards", "List"), ritualLayout,
                        choose = vm::updateDailyRitualLayout)
                }
            }
        }
        item(key = "Focus and feedback") {
            SettingsSection("Focus and feedback") {
                val focusLayout by vm.focusLayoutPreference.collectAsStateWithLifecycle()
                SettingsChoices("Focus timer style", ModernIcons.FocusTarget, listOf("Energy", "Circle"),
                    if (focusLayout == "D1_D2") "Circle" else "Energy") {
                    vm.updateFocusLayoutPreference(if (it == "Circle") "D1_D2" else "D3_D4")
                }
                SettingsToggle("Haptic feedback", ModernIcons.Zap, hapticsEnabled, ::updateHapticsEnabled,
                    description = "Feel a short vibration for supported taps and gestures.")
            }
        }
        item(key = "Templates") {
            SettingsSection("Templates") {
                SettingsLink("Project templates", ModernIcons.ProjectTemplate, "Reuse milestones and a default color.") { templatePage = TemplatePage.PROJECT }
                SettingsLink("Note templates", ModernIcons.NoteTemplate, "Set up note categories, colors, and starter details.") { templatePage = TemplatePage.NOTE }
            }
        }
        item(key = "Guided tour") {
            SettingsSection("Guided tour") {
                SettingsLink("Replay tutorial", ModernIcons.RoundedBook,
                    "Practice with the app’s controls again.", replayTutorial)
            }
        }
        item(key = "Workspace") {
            SettingsSection("Workspace") {
                SettingsLink("Backup & restore", ModernIcons.EncryptedBackup,
                    "Save or restore an encrypted copy of your app data.") { showBackup = true }
                SettingsLink("Reset settings", ModernIcons.Restore,
                    "Restore default preferences and clear saved views.") {
                    resetError = false
                    confirmReset = true
                }
                SettingsToggle(
                    label = "Sample data",
                    icon = ModernIcons.Layers,
                    description = "Add examples to explore the app. Turn off to remove the examples.",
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
                        Text(message, Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = Muted,
                            fontFamily = PrimaryFontFamily, fontSize = 11.sp)
                    }
            }
        }
        item(key = "customer-support") {
            SettingsSection("Customer support") {
                SettingsItemRow("Support email", ModernIcons.ProfileEmail,
                    description = "support@alivetasks.example (placeholder)")
                SettingsItemRow("Support hours", ModernIcons.Clock,
                    description = "Monday–Friday, 9 AM–5 PM (example)")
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
    icon: ImageVector,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    status: String? = null,
    description: String? = null
) {
    SettingsItemRow(label, icon, description = description) {
        val semantics = Modifier.semantics {
            contentDescription = label
            status?.let { stateDescription = it }
        }
        if (LocalHomeGlass.current) {
            Box(
                semantics.sizeIn(minWidth = 52.dp, minHeight = StandardTouchTarget)
                    .clip(RoundedCornerShape(HomeControlRadius))
                    .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(52.dp, 28.dp)
                        .dayHomeGlass(14.dp, Paper)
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
private fun SettingsLink(
    title: String,
    icon: ImageVector,
    description: String,
    open: () -> Unit
) {
    SettingsItemRow(title, icon, Modifier.settingsRowClick(open), description = description) {
        Icon(ModernIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun settingsValuePillFill(): Color =
    if (LocalDarkAppearance.current && !LocalHomeGlass.current) DarkSurfaceVariant else Accent.copy(alpha = .10f)

@Composable
private fun settingsControlLabel(default: Color): Color =
    secondaryValueFill()?.let { supportingAccent(it, default) } ?: default

@Composable
private fun Modifier.settingsControlSurface(): Modifier {
    val tint = secondaryValueFill()
    return if (LocalHomeGlass.current) {
        if (tint == null) glassButtonFace(SettingsControlRadius)
        else dayHomeGlass(SettingsControlRadius, Tile, solidFace = tint)
    } else {
        background(tint ?: settingsValuePillFill(), RoundedCornerShape(SettingsControlRadius))
    }
}

private val SettingsControlRadius = 8.dp
private val SettingsControlHeight = 32.dp


@Composable
internal fun Modifier.settingsRowClick(onClick: () -> Unit): Modifier =
    fillMaxWidth().heightIn(min = StandardTouchTarget).clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable(role = Role.Button, onClick = onClick)

@Composable
private fun SettingsWallpaperButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.sizeIn(minWidth = StandardTouchTarget, minHeight = StandardTouchTarget)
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
    val labelColor = settingsControlLabel(if (dark) DarkOnSurfaceVariant else Accent)
    Row(
        Modifier.heightIn(min = SettingsControlHeight).settingsControlSurface()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(value, color = labelColor, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Icon(
            if (dropdown) ModernIcons.ChevronDown else ModernIcons.ChevronRight,
            contentDescription = null, tint = labelColor, modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
internal fun SettingsChoices(
    label: String,
    icon: ImageVector,
    values: List<String>,
    selected: String,
    swatch: ((String) -> Color?)? = null,
    group: ((String) -> String)? = null,
    tutorialControl: TutorialControl? = null,
    optionFont: ((String) -> androidx.compose.ui.text.font.FontFamily?)? = null,
    choose: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val open = { expanded = true }
    val anchor = if (tutorialControl == null) Modifier else Modifier.tutorialAnchor(tutorialControl, open)
    SettingsItemRow(label, icon, anchor.settingsRowClick(open)) {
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
                        text = { Text(value, color = Ink, fontFamily = optionFont?.invoke(value) ?: PrimaryFontFamily) },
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
    val selectedStyle = finish.roundToInt().coerceIn(styles.indices)
    val currentStyle = styles[selectedStyle].label
    SettingsItemRow(label, ModernIcons.Layers, description = "Adjust how much detail shows through the glass.") {
        Caption(currentStyle)
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        SettingsSlider(
            value = finish,
            onValueChange = update,
            onValueChangeFinished = save,
            valueRange = 0f..styles.lastIndex.toFloat(),
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = currentStyle
            }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            styles.forEach { style ->
                val current = style.ordinal == selectedStyle
                Box(
                    Modifier.weight(1f).heightIn(min = StandardTouchTarget)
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
                    Text(style.label, color = if (current) settingsControlLabel(Ink) else Muted, fontSize = 12.sp,
                        fontFamily = PrimaryFontFamily, fontWeight = if (current) FontWeight.Bold else FontWeight.Normal)
                }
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
    SettingsItemRow(label, ModernIcons.Tune) {
        Caption("${(opacity * 100).roundToInt()}%")
    }
    SettingsSlider(value = opacity, onValueChange = update, valueRange = minimum..1f,
        onValueChangeFinished = save,
        modifier = Modifier.padding(horizontal = 16.dp).semantics { contentDescription = description })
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
        LocalAppAppearance.current.primaryColor != null -> PrimaryControlTint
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
                .then(if (glass) Modifier.dayHomeGlass(4.dp, Paper)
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
