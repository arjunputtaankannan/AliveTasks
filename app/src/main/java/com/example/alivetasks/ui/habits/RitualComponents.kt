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
import androidx.compose.material.icons.outlined.KeyboardArrowUp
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
import com.example.alivetasks.ui.theme.DarkSurfaceVariant
import com.example.alivetasks.ui.theme.LightSurfaceVariant
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import java.time.LocalDate
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.ui.text.input.KeyboardType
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
                    val latestCheck = if (checked) today else today.minusDays(1)
                    val streak = generateSequence(latestCheck) { it.minusDays(1) }
                        .takeWhile { it.toString() in dates }.count()
                    RitualStreak(streak)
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
                val latestCheck = if (checked) day else day.minusDays(1)
                val streak = generateSequence(latestCheck) { it.minusDays(1) }
                    .takeWhile { it.toString() in dates }.count()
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
                            Text(if (checked) "✓" else "+", color = if (checked) Accent else Muted, fontSize = 22.sp,
                                modifier = Modifier.semantics { contentDescription = if (checked) "Checked in" else "Not checked in" })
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
private fun RitualStreak(days: Int) {
    val tier = when {
        days >= 21 -> "Deep"
        days > 10 -> "Steady"
        else -> "Light"
    }
    val color = if (days == 0) Muted else focusEnergyColor(tier)
    Row(
        Modifier.height(16.dp).clearAndSetSemantics {
            contentDescription = "$days day streak"
        },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat((days / 21).coerceIn(1, 3)) {
            Icon(ModernIcons.RoundedFlame, null, Modifier.size(13.dp), tint = color)
        }
        if (days > 0) Text(days.toString(), color = color, fontFamily = SecondaryFontFamily, fontSize = 10.sp)
    }
}

@Composable
private fun RitualWeekDots(week: List<Boolean>) {
    val total = week.count { it }
    val green = focusEnergyColor("Light")
    val blue = focusEnergyColor("Steady")
    val fire = focusEnergyColor("Deep")
    var checkedSoFar = 0
    Row(
        Modifier.fillMaxWidth().height(14.dp).clearAndSetSemantics {
            contentDescription = "$total of 7 days checked in"
        },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        week.forEach { checked ->
            if (checked) checkedSoFar++
            val color = when {
                !checked -> IdleRail
                total == 7 && checkedSoFar >= 6 -> fire
                checkedSoFar <= 2 -> green
                else -> blue
            }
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
    val format = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")
    var selected by rememberSaveable(habit.id) { mutableStateOf(day.toString()) }
    val date = LocalDate.parse(selected)
    var dateEntry by rememberSaveable(habit.id) {
        mutableStateOf(date.format(java.time.format.DateTimeFormatter.ofPattern("ddMMuuuu")))
    }
    val formattedDateEntry = remember(dateEntry) { formatDateDigits(dateEntry) }
    val parsedDateEntry = remember(formattedDateEntry) { parseDateEntry(formattedDateEntry) }
    val dateEntryInvalid = dateEntry.length == 8 && parsedDateEntry == null
    val checked = selected in dates
    var confirming by rememberSaveable { mutableStateOf(false) }
    val checkAction = if (checked) "Undo check-in" else "Check in"
    val last = date.withDayOfMonth(date.lengthOfMonth())
    fun selectDate(value: LocalDate) {
        selected = value.toString()
        dateEntry = value.format(java.time.format.DateTimeFormatter.ofPattern("ddMMuuuu"))
    }
    fun advance(step: Long): Boolean {
        if (step > 0 && last >= day) return false
        selectDate(minOf(day, date.plusMonths(step)))
        return true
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
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(top = PageTitleTopPadding, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayThreadHeading(habit.name)
                    if (LocalRitualTutorial.current) {
                        BodyCaption("Swipe left or right on the calendar to change months. Swipe up or down on it to change years.")
                    }
                    Column(Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("Current streak" to "${habit.streak} days", "Best streak" to "${maxOf(habit.maximumStreak, habit.streak)} days",
                                "Check-ins" to dates.size.toString()).forEach { (label, value) ->
                                Column { Text(value, color = Ink, fontSize = 20.sp); BodyCaption(label) }
                            }
                        }
                        BodyCaption("Last check-in · " + (dates.maxOrNull()?.let { LocalDate.parse(it).format(format) } ?: "None yet"))
                        HorizontalDivider(color = FBorder)
                        Caption("CHECK-IN HISTORY")
                    }
                    SwipePages(date,
                        neighbor = { step -> date.plusYears(step.toLong()).takeIf { it.year in 1..9999 } },
                        onPage = ::selectDate, modifier = Modifier.fillMaxWidth(),
                        orientation = androidx.compose.foundation.gestures.Orientation.Vertical
                    ) { pageYear, activeYear ->
                        SwipePages(pageYear,
                            neighbor = { step ->
                                val end = pageYear.withDayOfMonth(pageYear.lengthOfMonth())
                                if (step > 0 && end >= day) null
                                else {
                                    val next = pageYear.plusMonths(step.toLong())
                                    minOf(day, next).takeIf { it.year in 1..9999 }
                                }
                            },
                            onPage = ::selectDate, modifier = Modifier.fillMaxWidth(),enabled = activeYear
                        ) { pageDate, _ ->
                            val pageStart = pageDate.withDayOfMonth(1)
                            val pageEnd = pageDate.withDayOfMonth(pageDate.lengthOfMonth())
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    HapticTextButton(onClick = { advance(-1) }) { Text("‹") }
                                    Text(pageDate.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy")),
                                        Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    HapticTextButton(enabled = pageEnd < day, onClick = { advance(1) }) { Text("›") }
                                }
                                val gridStart = pageStart.habitWeekStart()
                                repeat(6) { week ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        (0L..6L).forEach { offset ->
                                            val cell = gridStart.plusWeeks(week.toLong()).plusDays(offset)
                                            if (cell < pageStart || cell > pageEnd) {
                                                Spacer(Modifier.weight(1f))
                                                return@forEach
                                            }
                                            val active = cell == date
                                            Column(Modifier.weight(1f).background(if (active) ActionFill else Tile, RoundedCornerShape(6.dp))
                                                .appHapticClickable(enabled = cell <= day) { selectDate(cell) }
                                                .padding(vertical = 2.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally) {
                                                val fg = if (active) ActionLabel else Muted
                                                Text(cell.dayOfWeek.name.take(1), color = fg, fontSize = 10.sp)
                                                Text(cell.dayOfMonth.toString(), color = fg, fontSize = 14.sp)
                                                Text(if (cell.toString() in dates) "✓" else "·", color = fg,
                                                    fontSize = 10.sp, lineHeight = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = dateEntry,
                        onValueChange = { input ->
                            val digits = input.filter(Char::isDigit).take(8)
                            dateEntry = digits
                            parseDateEntry(formatDateDigits(digits))?.let(::selectDate)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        label = { Text("CUSTOM DATE · DD/MM/YYYY", fontFamily = SecondaryFontFamily, fontSize = 11.sp) },
                        placeholder = { Text("DD/MM/YYYY", fontFamily = SecondaryFontFamily) },
                        visualTransformation = DateEntryVisualTransformation(),
                        isError = dateEntryInvalid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = SecondaryFontFamily, fontSize = 16.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Ink, unfocusedTextColor = Ink,
                            focusedBorderColor = Accent, unfocusedBorderColor = Muted,
                            focusedLabelColor = Accent, unfocusedLabelColor = Muted,
                            cursorColor = Accent, errorBorderColor = RailRed
                        )
                    )
                    if (dateEntryInvalid) Text("Enter a valid date", color = RailRed, fontFamily = PrimaryFontFamily, fontSize = 12.sp)
                }
                Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BodyCaption(date.format(format) + if (checked) " · Checked in" else " · No check-in")
                    if (habit.archivedAt != null && onArchiveToggle != null) {
                        Command("Restore ritual", primary = true, icon = ModernIcons.Restore, action = onArchiveToggle)
                    } else if (date <= LocalDate.now() && habit.archivedAt == null) {
                        Command(checkAction, primary = true) {
                            if (date < LocalDate.now()) confirming = true else if (date == day) toggle(habit)
                            else update(plan.reviseHistory(habit, date))
                        }
                    }
                }
            }
        }
    }
    if (confirming) ThreadAlertDialog(
        onDismissRequest = { confirming = false },
        radius = 18.dp,
        containerColor = Paper,
        titleContentColor = Ink,
        textContentColor = Muted,
        tonalElevation = 0.dp,
        title = { Text("Edit past check-in?", fontFamily = PrimaryFontFamily, fontWeight = FontWeight.Medium) },
        text = { Text("${habit.name} · ${date.format(format)}", fontFamily = PrimaryFontFamily) },
        confirmButton = { Command(checkAction, true) { update(plan.reviseHistory(habit, date)); confirming = false } },
        dismissButton = { Command("Cancel", action = { confirming = false }) }
    )
}

internal val FocusControlRadius = 12.dp
internal val FocusControlShape = RoundedCornerShape(FocusControlRadius)
