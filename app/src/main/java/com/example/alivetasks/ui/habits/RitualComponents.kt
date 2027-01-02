package com.example.alivetasks.ui.habits

import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.library.TaskViewMenuOption
import androidx.compose.foundation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.domain.habit.currentHabitStreak
import com.example.alivetasks.ui.theme.DarkSurfaceVariant
import com.example.alivetasks.ui.theme.LightSurfaceVariant
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import java.time.LocalDate
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import kotlin.math.*

@Composable
private fun RitualSectionTitle(history: () -> Unit) {
    Row(
        Modifier.heightIn(min = 42.dp).tutorialAnchor(TutorialControl.RitualLink, history)
            .clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(onClick = history, onClickLabel = "Open Rituals", role = Role.Button),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(ModernIcons.Ritual, null, Modifier.padding(end = 6.dp).size(16.dp), tint = Muted)
        Text("DAILY RITUALS", color = Muted, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = SecondaryFontFamily)
        Text("↗", Modifier.padding(start = 4.dp), color = Accent, fontFamily = SecondaryFontFamily, fontSize = 13.sp, lineHeight = 16.sp)
    }
}

@Composable
internal fun EmptyDailyRituals(history: () -> Unit, add: () -> Unit) {
    Column {
        RitualSectionTitle(history)
        Command("Add ritual", icon = ModernIcons.Ritual, action = add)
    }
}

@Composable
internal fun PastRitualRows(habits: List<Habit>, plan: DayPlan, history: () -> Unit, toggle: (Habit) -> Unit) {
    if (habits.isEmpty()) return
    var expanded by rememberSaveable(plan.date) { mutableStateOf(false) }
    val checked = habits.filter { plan.date.toString() in plan.history(it) }
    val visible = if (expanded) habits else habits.filterNot { it in checked }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RitualSectionTitle(history)
        Spacer(Modifier.weight(1f))
        Text("${checked.size}/${habits.size}", color = Muted, fontFamily = SecondaryFontFamily, fontSize = 12.sp)
        val toggleLabel = if (expanded) "Collapse daily rituals" else "Expand daily rituals"
        Icon(
            if (expanded) ModernIcons.ChevronUp else ModernIcons.ChevronDown,
            contentDescription = null,
            modifier = Modifier.clip(RoundedCornerShape(HomeControlRadius))
                .appHapticClickable(role = Role.Button, onClickLabel = toggleLabel) { expanded = !expanded }
                .semantics { contentDescription = toggleLabel }
                .padding(horizontal = 12.dp).size(18.dp),
            tint = Ink
        )
    }
    if (visible.isNotEmpty()) ThreadGlassPanel(12.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            visible.forEachIndexed { index, habit ->
                if (index > 0) HorizontalDivider(color = compactListDividerColor())
                val logged = habit in checked
                Row(Modifier.fillMaxWidth().heightIn(min = 42.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(habit.name, Modifier.weight(1f).padding(end = 8.dp), color = Ink,
                        fontFamily = PrimaryFontFamily, fontSize = 14.sp, maxLines = 2,
                        overflow = TextOverflow.Ellipsis)
                    if (logged) {
                        Row(
                            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
                                .appHapticClickable(role = Role.Button, onClickLabel = "Change check-in") { toggle(habit) }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CompletionTick(Accent, Modifier.clearAndSetSemantics { })
                            Text("Checked in", color = Accent, fontFamily = SecondaryFontFamily, fontSize = 11.sp)
                        }
                    } else ThemedBackButton(
                        "Log check-in",
                        onClick = { toggle(habit) },
                        fillColor = if (LocalDarkAppearance.current) DarkSurfaceVariant else LightSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RitualCards(habits: List<Habit>, today: LocalDate, plan: DayPlan, history: () -> Unit, update: (Habit) -> Unit, toggle: (Habit) -> Unit) {
    var selectedId by rememberSaveable(today) { mutableStateOf<String?>(null) }
    val feedback = rememberAppHapticFeedback()
    habits.find { it.id == selectedId }?.let { habit ->
        RitualDetailPage(habit, today, plan, update, toggle) { selectedId = null }
    }
    val ritualScroll = rememberScrollState()
    val checkIns = remember(today) { RitualCheckIns() }
    RitualProgress(habits, today, plan, history)
    if (habits.isEmpty()) Command("Add your first ritual", action = history)
    else Row(Modifier.horizontalScroll(ritualScroll), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        checkIns.order(habits, today, plan).forEachIndexed { index, habit -> key(habit.id) {
            val dates = plan.history(habit)
            val checked = today.toString() in dates
            val editable = today <= LocalDate.now()
            val glass = LocalHomeGlass.current
            val compact = LocalCompactHome.current
            val cardSize = if (compact) Modifier.width(106.dp).heightIn(min = 98.dp)
                else Modifier.width(120.dp).heightIn(min = 116.dp)
            val cardRadius = if (glass) 17.dp else 9.dp
            val tutorial = if (index == 0) Modifier.tutorialAnchor(TutorialControl.RitualItem) { selectedId = habit.id }
                else Modifier
            Column(tutorial.then(cardSize).dayHomeGlass(cardRadius, if (glass) Paper else Tile)
                .clip(RoundedCornerShape(cardRadius))
                .combinedClickable(onLongClickLabel = "Open ritual details", onLongClick = { selectedId = habit.id },
                    onClick = { if (editable) { feedback(); checkIns.toggle(habit, today, checked, toggle) } }).padding(if (compact) 6.dp else 8.dp),
                verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    RitualCheckInGlyph(habit, checked, checkIns, Modifier.padding(top = 2.dp), size = 15.dp)
                    if (editable) {
                        Text(if (checked) "✓" else "+", color = if (checked) Accent else Muted,
                            modifier = Modifier.semantics {
                                contentDescription = if (checked) "Checked in" else "Not checked in"
                            })
                    }
                }
                Text(habit.name, Modifier.fillMaxWidth().padding(top = 3.dp), color = if (editable) Ink else Muted,
                    fontFamily = PrimaryFontFamily, fontSize = if (compact) 13.sp else 14.sp,
                    lineHeight = 17.sp, minLines = 2)
                Column(Modifier.padding(top = if (compact) 2.dp else 8.dp)) {
                    val monday = today.minusDays(today.dayOfWeek.value - 1L)
                    val week = (0L..6L).map { monday.plusDays(it).toString() in dates }
                    RitualWeekDots(week)
                    RitualStreak(currentHabitStreak(dates, today))
                }
            }
        } }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RitualList(
    habits: List<Habit>, day: LocalDate, plan: DayPlan, history: () -> Unit,
    update: (Habit) -> Unit, toggle: (Habit) -> Unit
) {
    var selectedId by rememberSaveable(day) { mutableStateOf<String?>(null) }
    val feedback = rememberAppHapticFeedback()
    habits.find { it.id == selectedId }?.let { habit ->
        RitualDetailPage(habit, day, plan, update, toggle) { selectedId = null }
    }
    val checkIns = remember(day) { RitualCheckIns() }
    RitualProgress(habits, day, plan, history)
    if (habits.isEmpty()) {
        Command("Add your first ritual", action = history)
        return
    }
    val editable = day <= LocalDate.now()
    val monday = day.minusDays(day.dayOfWeek.value - 1L)
    ThreadGlassPanel(12.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            checkIns.order(habits, day, plan).forEachIndexed { index, habit -> key(habit.id) {
                if (index > 0) HorizontalDivider(color = compactListDividerColor())
                val dates = plan.history(habit)
                val checked = day.toString() in dates
                val week = (0L..6L).map { monday.plusDays(it).toString() in dates }
                val streak = currentHabitStreak(dates, day)
                val tutorial = if (index == 0) Modifier.tutorialAnchor(TutorialControl.RitualItem) { selectedId = habit.id }
                    else Modifier
                Row(
                    tutorial.fillMaxWidth().heightIn(min = if (LocalCompactHome.current) 52.dp else 64.dp)
                        .clip(RoundedCornerShape(HomeControlRadius))
                        .appHapticClickable(role = Role.Button, onClickLabel = "Open ritual details") { selectedId = habit.id }
                        .padding(vertical = if (LocalCompactHome.current) 2.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RitualCheckInGlyph(habit, checked, checkIns, size = 20.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(habit.name, color = if (editable) Ink else Muted, fontFamily = PrimaryFontFamily,
                            fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        RitualStreak(streak)
                    }
                    Box(Modifier.width(74.dp)) { RitualWeekDots(week) }
                    if (editable) {
                        Box(
                            Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
                                .appHapticClickable(role = Role.Button, onClickLabel = if (checked) "Undo check-in" else "Check in") {
                                    feedback()
                                    checkIns.toggle(habit, day, checked, toggle)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            GlassIconFace {
                                Text(if (checked) "✓" else "+", color = if (checked) Accent else Muted, fontSize = 22.sp,
                                    modifier = Modifier.semantics { contentDescription = if (checked) "Checked in" else "Not checked in" })
                            }
                        }
                    }
                }
            } }
        }
    }
}

private class RitualCheckIns {
    private val celebrating = mutableStateMapOf<String, Boolean>()

    fun order(habits: List<Habit>, day: LocalDate, plan: DayPlan) =
        habits.sortedBy { it.id !in celebrating && day.toString() in plan.history(it) }

    fun isCelebrating(id: String) = id in celebrating

    fun toggle(habit: Habit, day: LocalDate, checked: Boolean, toggle: (Habit) -> Unit) {
        if (habit.id in celebrating) return
        if (!checked && day == LocalDate.now()) celebrating[habit.id] = true
        toggle(habit)
    }

    fun finish(id: String) { celebrating.remove(id) }
}

@Composable
private fun RitualProgress(habits: List<Habit>, day: LocalDate, plan: DayPlan, history: () -> Unit) {
    val checked = habits.count { day.toString() in plan.history(it) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RitualSectionTitle(history)
        Spacer(Modifier.weight(1f))
        Text("$checked/${habits.size}", color = Muted, fontFamily = SecondaryFontFamily, fontSize = 12.sp)
    }
}

@Composable
private fun RitualCheckInGlyph(habit: Habit, checked: Boolean, checkIns: RitualCheckIns,
                               modifier: Modifier = Modifier, size: Dp) {
    val celebrating = checkIns.isCelebrating(habit.id)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(celebrating) {
        if (celebrating) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(520))
            checkIns.finish(habit.id)
        }
    }
    val icon = savedHabitVector(habit.emoji.orEmpty()) ?: habitIcon(habit.name, habit.emoji)
    val reading = icon == ModernIcons.RoundedBook
    val tint = if (checked) Accent else Muted
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        val motion = Modifier.graphicsLayer {
            if (celebrating) {
                val pulse = sin(progress.value * PI).toFloat()
                scaleX = if (reading) 1f - pulse * .28f else 1f + pulse * .28f
                scaleY = 1f + pulse * .18f
                rotationZ = if (reading) 0f else sin(progress.value * 2 * PI).toFloat() * 14f
            }
        }
        if (celebrating && reading && progress.value > .72f) {
            Icon(Icons.Outlined.Book, null, motion.size(size), tint = tint)
        } else {
            HabitGlyph(habit.name, habit.emoji, tint, motion, size)
            if (celebrating && reading) Canvas(Modifier.matchParentSize()) {
                val turn = sin(progress.value * 3 * PI).toFloat()
                drawLine(tint, Offset(this.size.width / 2, this.size.height * .75f),
                    Offset(this.size.width * (.5f + turn * .28f), this.size.height * .23f), 1.dp.toPx())
            }
        }
    }
}

internal data class HabitIconOption(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val previousEmoji: String
)

internal val habitIconOptions = listOf(
    HabitIconOption("Water", Icons.Outlined.WaterDrop, "💧"),
    HabitIconOption("Reading", ModernIcons.RoundedBook, "📚"),
    HabitIconOption("Walking", Icons.AutoMirrored.Outlined.DirectionsWalk, "🚶"),
    HabitIconOption("Meditation", Icons.Outlined.SelfImprovement, "🧘"),
    HabitIconOption("Exercise", Icons.Outlined.FitnessCenter, "🏋️"),
    HabitIconOption("Sleep", Icons.Outlined.Bedtime, "🌙"),
    HabitIconOption("Plant", Icons.Outlined.Eco, "🌱"),
    HabitIconOption("Art", Icons.Outlined.Palette, "🎨"),
    HabitIconOption("Music", Icons.Outlined.MusicNote, "🎵"),
    HabitIconOption("Food", Icons.Outlined.Restaurant, "🥗"),
    HabitIconOption("Sun", Icons.Outlined.LightMode, "☀️"),
    HabitIconOption("Star", ModernIcons.FavoriteFilled, "⭐")
)

internal fun savedHabitVector(selection: String) = habitIconOptions
    .firstOrNull { it.label == selection }?.icon

@Composable
internal fun HabitGlyph(
    name: String, selection: String?, tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp
) {
    val savedIcon = selection?.let(::savedHabitVector)
    if (selection.isNullOrBlank() || savedIcon != null) {
        Icon(savedIcon ?: habitIcon(name, null), null, modifier.size(size), tint = tint)
    } else {
        Box(modifier) { EmojiIcon(selection, tint, size) }
    }
}

private fun habitIcon(name: String, selection: String?): androidx.compose.ui.graphics.vector.ImageVector {
    habitIconOptions.firstOrNull { it.label == selection || it.previousEmoji == selection }?.let { return it.icon }
    val title = name.lowercase()
    return when {
        "water" in title || "hydrat" in title -> Icons.Outlined.WaterDrop
        "read" in title || "book" in title -> ModernIcons.RoundedBook
        "walk" in title || "step" in title -> Icons.AutoMirrored.Outlined.DirectionsWalk
        "meditat" in title || "breath" in title || "yoga" in title -> Icons.Outlined.SelfImprovement
        "sleep" in title || "bed" in title -> Icons.Outlined.Bedtime
        "workout" in title || "exercise" in title || "strength" in title -> Icons.Outlined.FitnessCenter
        else -> ModernIcons.Ritual
    }
}

@Composable
internal fun RitualStreak(days: Int, showZero: Boolean = false, prominent: Boolean = false) {
    val color = when {
        days >= 21 -> focusEnergyColor("Deep")
        days > 10 -> focusEnergyColor("Light")
        else -> Muted
    }
    Row(
        Modifier.height(if (prominent) 20.dp else 16.dp).clearAndSetSemantics {
            contentDescription = "$days day streak"
        },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat((days / 21).coerceIn(1, 3)) {
            Icon(ModernIcons.RoundedFlame, null, Modifier.size(if (prominent) 16.dp else 13.dp), tint = color)
        }
        if (days > 0 || showZero) Text(days.toString(), color = color, fontFamily = SecondaryFontFamily,
            fontSize = if (prominent) 14.sp else 10.sp)
    }
}

@Composable
private fun RitualWeekDots(week: List<Boolean>) {
    val checkedColor = focusEnergyColor("Light")
    val total = week.count { it }
    Row(
        Modifier.fillMaxWidth().height(14.dp).clearAndSetSemantics {
            contentDescription = "$total of 7 days checked in"
        },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        week.forEach { checked ->
            val color = if (checked) checkedColor else IdleRail
            Box(Modifier.size(7.dp), contentAlignment = Alignment.Center) {
                Spacer(Modifier.size(if (checked) 6.dp else 3.dp).background(color, CircleShape))
            }
        }
    }
}

@Composable
internal fun RitualDetailPage(habit: Habit, day: LocalDate, plan: DayPlan, update: (Habit) -> Unit,
                              toggle: (Habit) -> Unit, onArchiveToggle: (() -> Unit)? = null, dismiss: () -> Unit) {
    val dates = plan.history(habit)
    val today = LocalDate.now()
    val format = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")
    var selected by rememberSaveable(habit.id) { mutableStateOf(day.toString()) }
    val date = LocalDate.parse(selected)
    var confirming by rememberSaveable { mutableStateOf(false) }
    val tutorial = LocalRitualTutorial.current
    var tryingSwipes by rememberSaveable(habit.id, tutorial?.label) { mutableStateOf(false) }
    fun selectDate(value: LocalDate) {
        selected = value.toString()
    }
    fun adjacentMonth(value: LocalDate, step: Int): LocalDate? {
        if (step > 0 && value.withDayOfMonth(value.lengthOfMonth()) >= today) return null
        return minOf(today, value.plusMonths(step.toLong())).takeIf { it.year in 1..9999 }
    }
    val summaryCard: @Composable () -> Unit = {
        RitualDetailCard(verticalPadding = 12.dp, itemSpacing = 8.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RitualSummaryMetric("Current streak") {
                    RitualStreak(currentHabitStreak(dates, today), showZero = true, prominent = true)
                }
                RitualSummaryMetric("Best streak") {
                    RitualStreak(maxOf(habit.maximumStreak, habit.streak), showZero = true, prominent = true)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val recent = (0L until 30).count { today.minusDays(it).toString() in dates }
                RitualSummaryMetric("Last 30 days") {
                    Text("$recent", color = Ink, fontFamily = SecondaryFontFamily, fontSize = 14.sp)
                }
                RitualSummaryMetric("Total check-ins") {
                    Text(dates.size.toString(), color = Ink, fontFamily = SecondaryFontFamily, fontSize = 14.sp)
                }
            }
            TasksDivider()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                Text("Last check-in", color = Muted,
                    fontFamily = PrimaryFontFamily, fontSize = 14.sp)
                Text(dates.maxOrNull()?.let { runCatching { LocalDate.parse(it).format(format) }.getOrNull() } ?: "None yet",
                    color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold)
            }
        }
    }
    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = LocalView.current
        val dark = LocalDarkAppearance.current
        LaunchedEffect(view, dark) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
            val bars = WindowCompat.getInsetsController(window, view)
            bars.isAppearanceLightStatusBars = !dark
            bars.isAppearanceLightNavigationBars = !dark
        }
        ThreadFullscreenOverlay {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()
                    .padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding)) {
                    LibraryBack("← BACK", dismiss) {
                        if (onArchiveToggle != null && habit.archivedAt == null) {
                            DetailOptionsMenu("Ritual options") { close ->
                                TaskViewMenuOption("Archive ritual", icon = ModernIcons.Archive) {
                                    close()
                                    onArchiveToggle()
                                }
                            }
                        }
                    }
                    Column(
                        Modifier.weight(1f).fillMaxWidth().padding(bottom = 8.dp)
                            .verticalScroll(rememberScrollState()).padding(top = PageTitleTopPadding),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HabitGlyph(habit.name, habit.emoji, Accent, size = 24.dp)
                            Box(Modifier.weight(1f)) { DayThreadHeading(habit.name) }
                        }
                        RitualTrendCard(dates, today)
                        SwipePages(
                            date,
                            neighbor = { step -> adjacentMonth(date, step) },
                            onPage = ::selectDate,
                            modifier = Modifier.fillMaxWidth()
                        ) { pageDate, activePage ->
                            val pageStart = pageDate.withDayOfMonth(1)
                            val pageEnd = pageDate.withDayOfMonth(pageDate.lengthOfMonth())
                            RitualDetailCard(topPadding = 4.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val previous = adjacentMonth(pageDate, -1)
                                    val next = adjacentMonth(pageDate, 1)
                                    HapticIconButton(modifier = Modifier.size(width = 48.dp, height = 36.dp),
                                        enabled = activePage && previous != null, onClick = { previous?.let(::selectDate) }) {
                                        Icon(ModernIcons.ChevronLeft, "Previous month", Modifier.size(16.dp))
                                    }
                                    Text(pageDate.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy")),
                                        Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    HapticIconButton(modifier = Modifier.size(width = 48.dp, height = 36.dp),
                                        enabled = activePage && next != null, onClick = { next?.let(::selectDate) }) {
                                        Icon(ModernIcons.ChevronRight, "Next month", Modifier.size(16.dp))
                                    }
                                }
                                val pageChecked = pageDate.toString() in dates
                                RitualSelectionSummary(pageDate.format(format),
                                    if (pageChecked) "Checked in" else "No check-in", pageChecked)
                                val gridStart = pageStart.habitWeekStart()
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    repeat(7) { index ->
                                        val weekday = gridStart.plusDays(index.toLong()).format(java.time.format.DateTimeFormatter.ofPattern("EEE"))
                                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Caption(weekday) }
                                    }
                                }
                                val checkedColor = focusEnergyColor("Light")
                                val weekCount = ((pageEnd.toEpochDay() - gridStart.toEpochDay()) / 7).toInt() + 1
                                Column(Modifier.height(231.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    repeat(weekCount) { week ->
                                        val cells = List(7) { gridStart.plusWeeks(week.toLong()).plusDays(it.toLong()) }
                                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            cells.forEach { cell ->
                                                if (cell < pageStart || cell > pageEnd) {
                                                    Spacer(Modifier.weight(1f).fillMaxHeight())
                                                    return@forEach
                                                }
                                                val selectedDay = cell == pageDate
                                                val isToday = cell == today
                                                val completed = cell.toString() in dates
                                                val shape = RoundedCornerShape(8.dp)
                                                val face = when {
                                                    selectedDay -> ActionFill
                                                    completed -> checkedColor.copy(alpha = .16f)
                                                    else -> Tile
                                                }
                                                val dateTint = when {
                                                    selectedDay -> ActionLabel
                                                    isToday -> Accent
                                                    cell > today -> Muted
                                                    else -> Ink
                                                }
                                                val dayLabel = buildString {
                                                    append(cell.format(format))
                                                    if (isToday) append(", today")
                                                    if (completed) append(", checked in")
                                                }
                                                Column(Modifier.weight(1f).fillMaxHeight().clip(shape)
                                                    .then(if (selectedDay) Modifier.glassAwareButtonBackground(8.dp, face)
                                                        else Modifier.dayHomeGlass(8.dp, face, faceTint = face.takeIf { completed }))
                                                    .then(if (isToday && !selectedDay) Modifier.border(1.dp, Accent, shape) else Modifier)
                                                    .semantics { this.selected = selectedDay; contentDescription = dayLabel }
                                                    .appHapticClickable(enabled = activePage && cell <= today,
                                                        onClickLabel = when {
                                                            habit.archivedAt != null -> "Select date"
                                                            completed -> "Undo check-in"
                                                            else -> "Check in"
                                                        }) {
                                                        selectDate(cell)
                                                        if (habit.archivedAt == null) confirming = true
                                                    },
                                                    verticalArrangement = Arrangement.Center,
                                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Box(
                                                        Modifier.size(22.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(cell.dayOfMonth.toString(), color = dateTint, fontSize = 14.sp,
                                                            fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal)
                                                    }
                                                    Text(if (completed) "✓" else "·",
                                                        color = if (selectedDay) ActionLabel else if (completed) checkedColor else Muted,
                                                        fontSize = 10.sp, lineHeight = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                                val monthCheckIns = dates.count { it.startsWith(pageStart.toString().take(7)) }
                                Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BodyCaption(if (monthCheckIns == 1) "1 check-in this month" else "$monthCheckIns check-ins this month",
                                        Modifier.weight(1f))
                                    if (today !in pageStart..pageEnd) {
                                        TaskActionLink("This month", dense = true) {
                                            if (activePage) selectDate(today)
                                        }
                                    }
                                }
                            }
                        }
                        summaryCard()
                    }
                    if (habit.archivedAt != null && onArchiveToggle != null) {
                        FActionButton("Restore ritual", Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
                            icon = ModernIcons.Restore, action = onArchiveToggle)
                    }
                }
                if (tutorial != null) {
                    RitualDetailTutorialOverlay(
                        label = tutorial.label,
                        practicing = tryingSwipes,
                        practice = { tryingSwipes = true },
                        returnToGuide = { tryingSwipes = false },
                        back = { dismiss(); tutorial.back() },
                        done = { dismiss(); tutorial.done() },
                        skip = { dismiss(); tutorial.skip() }
                    )
                }
            }
        }
    }
    if (confirming && habit.archivedAt == null) RitualCheckInDialog(
        habitName = habit.name,
        date = date,
        checked = selected in dates,
        onDismiss = { confirming = false },
        onConfirm = {
            if (date == today && date == day) toggle(habit)
            else update(plan.reviseHistory(habit, date))
        }
    )
}

@Composable
private fun RowScope.RitualSummaryMetric(label: String, value: @Composable () -> Unit) {
    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = Muted, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
        value()
    }
}

@Composable
internal fun RitualDetailCard(
    verticalPadding: Dp = 8.dp,
    itemSpacing: Dp = 6.dp,
    topPadding: Dp = verticalPadding,
    content: @Composable ColumnScope.() -> Unit
) {
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = topPadding, bottom = verticalPadding),
            verticalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.CenterVertically), content = content)
    }
}

@Composable
internal fun RitualSelectionSummary(label: String, value: String, hasActivity: Boolean) {
    val tint = if (hasActivity) focusEnergyColor("Light") else Muted
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BodyCaption(label, Modifier.weight(1f))
        Text(value, Modifier.clip(RoundedCornerShape(8.dp)).background(tint.copy(alpha = .14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
            color = tint, fontFamily = SecondaryFontFamily, fontSize = 11.sp)
    }
}

@Composable
internal fun RitualCheckInDialog(
    habitName: String,
    date: LocalDate,
    checked: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val formattedDate = date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy"))
    val action = if (checked) "Undo check-in" else "Check in"
    ThreadAlertDialog(
        onDismissRequest = onDismiss,
        radius = 18.dp,
        containerColor = Paper,
        titleContentColor = Ink,
        textContentColor = Muted,
        tonalElevation = 0.dp,
        title = { Text("$action?", fontFamily = PrimaryFontFamily, fontWeight = FontWeight.Medium) },
        text = { Text("$habitName · $formattedDate", fontFamily = PrimaryFontFamily) },
        confirmButton = {
            DialogConfirmButton(action) {
                onConfirm()
                onDismiss()
            }
        },
        dismissButton = { DialogCancelButton(onDismiss) }
    )
}

internal val FocusControlRadius = 12.dp
internal val FocusControlShape = RoundedCornerShape(FocusControlRadius)
