package com.example.alivetasks.ui.daythread

import androidx.compose.foundation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalDensity
import com.example.alivetasks.data.model.*
import com.example.alivetasks.ui.theme.DarkSurfaceVariant
import com.example.alivetasks.ui.theme.LightSurfaceVariant
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import java.time.LocalDate
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect


@Composable
private fun RitualSectionTitle(history: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(onClick = history, role = Role.Button).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("DAILY RITUALS", color = Muted, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = PlexMonoFamily)
        Text("↗", Modifier.padding(start = 4.dp), color = Accent, fontFamily = PlexMonoFamily, fontSize = 13.sp, lineHeight = 16.sp)
    }
}

@Composable
internal fun PastRitualRows(habits: List<Habit>, plan: DayPlan, history: () -> Unit, toggle: (Habit) -> Unit) {
    if (habits.isEmpty()) return
    var expanded by rememberSaveable(plan.date) { mutableStateOf(false) }
    val checked = habits.filter { plan.date.toString() in plan.history(it) }
    val visible = if (expanded) habits else habits.filterNot { it in checked }
    Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
        RitualSectionTitle(history)
        Spacer(Modifier.weight(1f))
        Text("${checked.size}/${habits.size}", color = Muted, fontFamily = PlexMonoFamily, fontSize = 12.sp)
        ThreadIconCompact(if (expanded) "Collapse daily rituals" else "Expand daily rituals",
            if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown) { expanded = !expanded }
    }
    Spacer(Modifier.height(8.dp))
    if (visible.isNotEmpty()) ThreadGlassPanel(12.dp, horizontalEdgeHighlights = visible.size <= 3) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            visible.forEachIndexed { index, habit ->
                if (index > 0) HorizontalDivider(color = compactListDividerColor())
                val logged = habit in checked
                Row(Modifier.fillMaxWidth().heightIn(min = 42.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(habit.name, Modifier.weight(1f).padding(end = 8.dp), color = Ink,
                        fontFamily = ManropeFamily, fontSize = 14.sp, maxLines = 2,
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
                            Text("Checked in", color = Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun RitualCards(habits: List<Habit>, today: LocalDate, plan: DayPlan, history: () -> Unit, update: (Habit) -> Unit, toggle: (Habit) -> Unit) {
    var selectedId by rememberSaveable(today) { mutableStateOf<String?>(null) }
    val feedback = rememberAppHapticFeedback()
    habits.find { it.id == selectedId }?.let { habit ->
        RitualDetailSheet(habit, today, plan, update, toggle) { selectedId = null }
    }
    val ritualScroll = rememberScrollState()
    val checkIns = remember(today) { RitualCheckIns() }
    RitualProgress(habits, today, plan, history)
    Spacer(Modifier.height(if (LocalCompactHome.current) 4.dp else 8.dp))
    if (habits.isEmpty()) Command("Add your first ritual", action = history)
    else Row(Modifier.horizontalScroll(ritualScroll), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        checkIns.order(habits, today, plan).forEach { habit -> key(habit.id) {
            val dates = plan.history(habit)
            val checked = today.toString() in dates
            val editable = today <= LocalDate.now()
            val glass = LocalHomeGlass.current
            val compact = LocalCompactHome.current
            val cardSize = if (compact) Modifier.width(94.dp).heightIn(min = 82.dp)
                else if (glass) Modifier.size(104.dp) else Modifier.width(114.dp).heightIn(min = 98.dp)
            val cardRadius = if (glass) 17.dp else 9.dp
            Column(cardSize.dayHomeGlass(cardRadius, if (glass) Paper else Tile, horizontalEdgeHighlights = glass)
                .clip(RoundedCornerShape(cardRadius))
                .combinedClickable(onLongClickLabel = "Open ritual details", onLongClick = { selectedId = habit.id },
                    onClick = { if (editable) { feedback(); checkIns.toggle(habit, today, checked, toggle) } }).padding(if (compact) 6.dp else 8.dp),
                verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RitualCheckInGlyph(habit, checked, checkIns, Modifier.padding(top = 2.dp), size = 15.dp)
                    Text(habit.name, Modifier.weight(1f), color = if (editable) Ink else Muted,
                        fontSize = if (glass) 13.sp else TextUnit.Unspecified,
                        lineHeight = if (glass) 17.sp else TextUnit.Unspecified,
                        minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (editable) {
                        Text(if (checked) "✓" else "+", color = if (checked) Accent else Muted,
                            modifier = Modifier.semantics {
                                contentDescription = if (checked) "Checked in" else "Not checked in"
                            })
                    }
                }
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
        RitualDetailSheet(habit, day, plan, update, toggle) { selectedId = null }
    }
    val checkIns = remember(day) { RitualCheckIns() }
    RitualProgress(habits, day, plan, history)
    Spacer(Modifier.height(8.dp))
    if (habits.isEmpty()) {
        Command("Add your first ritual", action = history)
        return
    }
    val editable = day <= LocalDate.now()
    val monday = day.minusDays(day.dayOfWeek.value - 1L)
    ThreadGlassPanel(12.dp, horizontalEdgeHighlights = habits.size <= 3) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            checkIns.order(habits, day, plan).forEachIndexed { index, habit -> key(habit.id) {
                if (index > 0) HorizontalDivider(color = compactListDividerColor())
                val dates = plan.history(habit)
                val checked = day.toString() in dates
                val week = (0L..6L).map { monday.plusDays(it).toString() in dates }
                val latestCheck = if (checked) day else day.minusDays(1)
                val streak = generateSequence(latestCheck) { it.minusDays(1) }
                    .takeWhile { it.toString() in dates }.count()
                Row(
                    Modifier.fillMaxWidth().heightIn(min = if (LocalCompactHome.current) 52.dp else 64.dp)
                        .clip(RoundedCornerShape(HomeControlRadius))
                        .appHapticClickable(role = Role.Button, onClickLabel = "Open ritual details") { selectedId = habit.id }
                        .padding(vertical = if (LocalCompactHome.current) 2.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RitualCheckInGlyph(habit, checked, checkIns, size = 20.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(habit.name, color = if (editable) Ink else Muted, fontFamily = ManropeFamily,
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
    Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
        RitualSectionTitle(history)
        Spacer(Modifier.weight(1f))
        Text("$checked/${habits.size}", color = Muted, fontFamily = PlexMonoFamily, fontSize = 12.sp)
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
    val reading = icon == Icons.AutoMirrored.Outlined.MenuBook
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
    HabitIconOption("Reading", Icons.AutoMirrored.Outlined.MenuBook, "📚"),
    HabitIconOption("Walking", Icons.AutoMirrored.Outlined.DirectionsWalk, "🚶"),
    HabitIconOption("Meditation", Icons.Outlined.SelfImprovement, "🧘"),
    HabitIconOption("Exercise", Icons.Outlined.FitnessCenter, "🏋️"),
    HabitIconOption("Sleep", Icons.Outlined.Bedtime, "🌙"),
    HabitIconOption("Plant", Icons.Outlined.Eco, "🌱"),
    HabitIconOption("Art", Icons.Outlined.Palette, "🎨"),
    HabitIconOption("Music", Icons.Outlined.MusicNote, "🎵"),
    HabitIconOption("Food", Icons.Outlined.Restaurant, "🥗"),
    HabitIconOption("Sun", Icons.Outlined.LightMode, "☀️"),
    HabitIconOption("Star", Icons.Outlined.Star, "⭐")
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
        "read" in title || "book" in title -> Icons.AutoMirrored.Outlined.MenuBook
        "walk" in title || "step" in title -> Icons.AutoMirrored.Outlined.DirectionsWalk
        "meditat" in title || "breath" in title || "yoga" in title -> Icons.Outlined.SelfImprovement
        "sleep" in title || "bed" in title -> Icons.Outlined.Bedtime
        "workout" in title || "exercise" in title || "strength" in title -> Icons.Outlined.FitnessCenter
        else -> Icons.Outlined.Eco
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
            Icon(Icons.Outlined.LocalFireDepartment, null, Modifier.size(13.dp), tint = color)
        }
        if (days > 0) Text(days.toString(), color = color, fontFamily = PlexMonoFamily, fontSize = 10.sp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RitualDetailSheet(habit: Habit, day: LocalDate, plan: DayPlan, update: (Habit) -> Unit,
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
    val monday = date.minusDays(date.dayOfWeek.value - 1L)
    val checked = selected in dates
    var confirming by rememberSaveable { mutableStateOf(false) }
    val checkAction = if (checked) "Undo check-in" else "Check in"
    var monthly by rememberSaveable(habit.id) { mutableStateOf(false) }
    val first = if (monthly) date.withDayOfMonth(1) else monday
    val last = if (monthly) date.withDayOfMonth(date.lengthOfMonth()) else monday.plusDays(6)
    fun selectDate(value: LocalDate) {
        selected = value.toString()
        dateEntry = value.format(java.time.format.DateTimeFormatter.ofPattern("ddMMuuuu"))
    }
    fun advance(step: Long): Boolean {
        if (step > 0 && last >= day) return false
        selectDate(minOf(day, if (monthly) date.plusMonths(step) else date.plusWeeks(step)))
        return true
    }
    val detailSwipe: (Boolean, Long) -> Boolean = { vertical, step ->
        vertical && if (step > 0) {
            val changed = !monthly
            monthly = true
            changed
        } else if (monthly) {
            monthly = false
            true
        } else {
            dismiss()
            true
        }
    }
    val calendarSwipe: (Boolean, Long) -> Boolean = { vertical, step ->
        if (vertical) {
            val changedDate = runCatching { date.plusYears(step) }.getOrNull()
            if (changedDate == null || changedDate == date) false else {
                selectDate(changedDate)
                true
            }
        } else advance(step)
    }
    val trayShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = overlayContainerColor(Paper),
        shape = trayShape, contentColor = Ink,
        // Keep the expanded month tray anchored at one height while paging through months.
        modifier = Modifier.statusBarsPadding().then(if (monthly) Modifier.fillMaxHeight() else Modifier),
        dragHandle = null,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().then(if (monthly) Modifier.fillMaxHeight() else Modifier).threadGlassOverlay(28.dp, Paper, trayShape)) {
        Box(Modifier.fillMaxWidth().calendarSwipes(detailSwipe), contentAlignment = Alignment.Center) {
            BottomSheetDefaults.DragHandle()
        }
        Column(Modifier.fillMaxWidth().then(if (monthly) Modifier.weight(1f) else Modifier)
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
            .padding(top = if (monthly) 0.dp else 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.fillMaxWidth().calendarSwipes(detailSwipe),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Caption("DAILY RITUAL")
                Heading(habit.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
            Column(Modifier.fillMaxWidth().calendarSwipes(calendarSwipe), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HapticTextButton(onClick = { advance(-1) }) { Text("‹") }
                    Text(if (monthly) date.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy")) else monday.format(format),
                        Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    HapticTextButton(enabled = last < day, onClick = { advance(1) }) { Text("›") }
                }
                val gridStart = first.minusDays(first.dayOfWeek.value - 1L)
                val weeks = if (monthly) 6 else 1
                repeat(weeks) { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    (0L..6L).forEach { offset ->
                        val cell = gridStart.plusWeeks(week.toLong()).plusDays(offset)
                        if (cell < first || cell > last) {
                            Spacer(Modifier.weight(1f))
                            return@forEach
                        }
                        val active = cell == date
                        Column(Modifier.weight(1f).background(if (active) ActionFill else Tile, RoundedCornerShape(6.dp))
                            .appHapticClickable(enabled = cell <= day) { selectDate(cell) }
                            .padding(vertical = if (monthly) 2.dp else 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            val fg = if (active) ActionLabel else Muted
                            Text(cell.dayOfWeek.name.take(1), color = fg, fontSize = 10.sp)
                            Text(cell.dayOfMonth.toString(), color = fg, fontSize = 14.sp)
                            Text(if (cell.toString() in dates) "✓" else "·", color = fg,
                                fontSize = if (monthly) 10.sp else 14.sp, lineHeight = if (monthly) 12.sp else 20.sp)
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
                label = { Text("CUSTOM DATE · DD/MM/YYYY", fontFamily = PlexMonoFamily, fontSize = 11.sp) },
                placeholder = { Text("DD/MM/YYYY", fontFamily = PlexMonoFamily) },
                visualTransformation = DateEntryVisualTransformation(),
                isError = dateEntryInvalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = PlexMonoFamily, fontSize = 16.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Ink, unfocusedTextColor = Ink,
                    focusedBorderColor = Accent, unfocusedBorderColor = Muted,
                    focusedLabelColor = Accent, unfocusedLabelColor = Muted,
                    cursorColor = Accent, errorBorderColor = RailRed
                )
            )
            if (dateEntryInvalid) Text("Enter a valid date", color = RailRed, fontFamily = ManropeFamily, fontSize = 12.sp)
        }
            BodyCaption(date.format(format) + if (checked) " · Checked in" else " · No check-in",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (date <= LocalDate.now() && habit.archivedAt == null) Command(checkAction, true) {
                    if (date < LocalDate.now()) confirming = true else if (date == day) toggle(habit)
                    else update(plan.reviseHistory(habit, date))
                }
                Spacer(Modifier.weight(1f))
                Command("Close", action = dismiss)
            }
            if (onArchiveToggle != null) {
                HapticTextButton(onClick = onArchiveToggle, modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(if (habit.archivedAt == null) "Archive habit" else "Restore habit", color = Muted)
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
        title = { Text("Edit past check-in?", fontFamily = ManropeFamily, fontWeight = FontWeight.Medium) },
        text = { Text("${habit.name} · ${date.format(format)}", fontFamily = ManropeFamily) },
        confirmButton = { Command(checkAction, true) { update(plan.reviseHistory(habit, date)); confirming = false } },
        dismissButton = { Command("Cancel", action = { confirming = false }) }
    )
}

private val FocusControlRadius = 12.dp
private val FocusControlShape = RoundedCornerShape(FocusControlRadius)

@Composable
internal fun FocusDeck(
    item: TaskWithRelatedNames, timer: ThreadTimer, now: Long, estimate: Int?, layout: String,
    noteLabel: String, projectLabel: String, modifier: Modifier = Modifier,
    details: () -> Unit, openNotes: () -> Unit, openProject: () -> Unit,
    endFocus: () -> Unit, collapseFocus: (() -> Unit)?, back: () -> Unit
) {
    val circle = layout == "D1_D2"
    val active = timer.taskId == item.task.id
    var minutes by rememberSaveable(item.task.id) { mutableIntStateOf(energyMinutes(timer.energy)) }
    var custom by rememberSaveable(item.task.id) { mutableStateOf<String?>(null) }
    val left = if (active) timer.left(now) else minutes * 60_000L
    val elapsed = if (active) timer.elapsed(now) else 0L
    val paused = active && timer.deadline == 0L
    val status = when {
        item.task.status == "Done" -> "TASK COMPLETE"
        !active -> "SUGGESTED SESSION"
        elapsed > timer.duration -> "+${focusTime(elapsed - timer.duration)} OVERTIME"
        paused -> "${focusTime(elapsed)} ELAPSED · PAUSED"
        else -> "${focusTime(elapsed)} ELAPSED"
    }
    val selectEnergy: (String) -> Unit = { energy ->
        timer.selectEnergy(energy)
        minutes = energyMinutes(energy)
    }
    custom?.let { input ->
        val validMinutes = input.toIntOrNull()?.takeIf { it in 1..720 }
        ThreadAlertDialog(
            onDismissRequest = { custom = null },
            title = { Text("Custom focus time", color = Ink) },
            text = {
                OutlinedTextField(
                    input, { custom = it.filter(Char::isDigit).take(3) },
                    label = { Text("Minutes (1–720)") }, singleLine = true,
                    shape = FocusControlShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(
                    enabled = validMinutes != null,
                    shape = FocusControlShape,
                    onClick = rememberAppHapticAction {
                        validMinutes?.let { minutes = it }
                        custom = null
                    }
                ) { Text("Apply", color = if (validMinutes != null) Ink else Muted) }
            },
            dismissButton = {
                TextButton(shape = FocusControlShape, onClick = rememberAppHapticAction { custom = null }) {
                    Text("Cancel", color = Ink)
                }
            },
            containerColor = Paper
        )
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val preferredDialWidth = minOf(maxWidth, if (circle) 270.dp else 300.dp)
        val canFitPage = maxHeight >= 600.dp && LocalDensity.current.fontScale < 1.3f
        Column(
            if (canFitPage) Modifier.fillMaxSize() else Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                ThemedBackButton("← BACK", back)
                if (active && collapseFocus != null) {
                    ThreadIconCompact("Collapse Focus to picture-in-picture", Icons.Outlined.PictureInPictureAlt, collapseFocus)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FocusText(
                    if (active) "Stay with one thing." else "Find your focus.",
                    size = if (active) 33 else 37,
                    weight = FontWeight.Medium
                )
                FocusText(
                    if (active) "Your place is saved if you step away." else "How much attention can you give?",
                    size = 14, color = Muted
                )
            }
            val dialModifier = Modifier.fillMaxWidth().then(
                if (canFitPage) Modifier.weight(1f)
                else Modifier.height(if (circle) preferredDialWidth else preferredDialWidth * (220f / 300f))
            )
            BoxWithConstraints(dialModifier, contentAlignment = Alignment.Center) {
                val plannedMinutes = if (active) (timer.duration / 60_000L).toInt() else minutes
                val progress = if (active && timer.duration > 0L) {
                    (elapsed.toFloat() / timer.duration).coerceIn(0f, 1f)
                } else null
                val dialWidth = minOf(preferredDialWidth, if (circle) maxHeight else maxHeight * (300f / 220f))
                if (maxHeight >= 104.dp) {
                    FocusDial(circle, progress, timer.energy, plannedMinutes, focusTime(left + 999), status, dialWidth)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FocusText(focusTime(left + 999), 32, weight = FontWeight.Medium)
                        Caption(status)
                    }
                }
            }
            if (!active) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocusPresets(timer.energy, selectEnergy)
                    FocusDuration(minutes) { custom = minutes.toString() }
                    HorizontalDivider(thickness = with(LocalDensity.current) { 1.toDp() }, color = compactListDividerColor())
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clip(FocusControlShape).appHapticClickable(role = Role.Button, onClick = details)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FocusText("YOUR TASK ↗", 11, Accent)
                    FocusText(item.task.taskName, 28, weight = FontWeight.Medium, maxLines = if (canFitPage) 2 else Int.MAX_VALUE)
                    item.task.scheduleDateTimeLabel(LocalUse24HourTime.current)?.let { schedule ->
                        FocusText(schedule, 13, Muted)
                    }
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocusSecondary(noteLabel, Modifier.weight(1f).fillMaxHeight(), opensScreen = true, action = openNotes)
                    FocusSecondary(projectLabel, Modifier.weight(1f).fillMaxHeight(), opensScreen = true, action = openProject)
                }
                estimate?.let { target ->
                    val spent = timer.focusedMillis(item.task.id, now)
                    if (spent > 0) {
                        val difference = target * 60_000L - spent
                        val delta = (abs(difference) + 59_999L) / 60_000L
                        val summary = if (difference < 0) "$delta min over estimate" else "$delta min remaining"
                        FocusText("$target min estimate · $summary", 12, Muted)
                    }
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    item.task.status == "Done" -> FocusSecondary("Open completed task", action = details)
                    active -> {
                        FocusPrimary(if (paused) "▷  Resume session" else "Ⅱ  Pause session") {
                            if (paused) timer.resume() else timer.pause()
                        }
                        FocusText(
                            if (circle) "Your timer continues if you leave this screen.\nFinishing focus does not mark the task done."
                            else "${timer.duration / 60_000L}-minute session · ${timer.energy} energy\nTask completion remains a separate choice.",
                            12, Muted
                        )
                        FocusSecondary(
                            label = "End session",
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            action = endFocus
                        )
                    }
                    timer.taskId == null -> {
                        FocusPrimary("▷  Start focus") {
                            timer.start(item.task.id, minutes, timer.energy)
                        }
                        FocusText(
                            if (circle) "One task at a time. Completion stays your choice."
                            else "Energy suggests a duration. Your task and daily budget stay the same.",
                            12, Muted
                        )
                    }
                    else -> {
                        FocusText("Another task has the active session.", 13, Muted)
                        FocusSecondary("End current session", action = endFocus)
                    }
                }
            }
        }
    }
}

internal data class FocusTimeReview(val measured: Long, val previous: Long, val planned: Long, val after: (Long) -> Unit)

@Composable
internal fun FocusTimeReviewDialog(review: FocusTimeReview, dismiss: () -> Unit, save: (Long) -> Unit) {
    val recordedMinutes = roundedFocusMinutes(review.measured)
    var input by rememberSaveable(review.measured) { mutableStateOf(recordedMinutes.toString()) }
    val minutes = input.toIntOrNull()?.takeIf { it in 1..maxOf(1440, recordedMinutes) }
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Confirm focus time") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val planned = review.planned.takeIf { it > 0L }?.let { "${roundedFocusMinutes(it)} min planned · " }.orEmpty()
                BodyCaption("${planned}${focusTime(review.measured)} focused. Adjust the time if needed.")
                if (review.previous > 0) BodyCaption("${focusTime(review.previous)} already recorded from earlier sessions.")
                OutlinedTextField(input, { input = it.filter(Char::isDigit).take(7) },
                    label = { Text("Minutes for this session") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton(enabled = minutes != null, onClick = rememberAppHapticAction {
                minutes?.let { save(if (it == recordedMinutes) review.measured else it * 60_000L) }
            }) { Text("Record time") }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } }
    )
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
private fun FocusText(
    value: String, size: Int, color: Color = Ink, weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    val family = if (android.os.Build.VERSION.SDK_INT >= 26) remember(weight) {
        androidx.compose.ui.text.font.FontFamily(
            androidx.compose.ui.text.font.Font(
                resId = com.example.alivetasks.R.font.manrope_variable,
                weight = weight,
                variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
                    androidx.compose.ui.text.font.FontVariation.weight(weight.weight)
                )
            )
        )
    } else ManropeFamily
    Text(value, modifier, color = color, fontFamily = family, fontWeight = weight,
        fontSize = size.sp, lineHeight = (size * 1.25f).sp, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun FocusPrimary(label: String, action: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(FocusControlShape)
            .builtInGlassButtonFace(FocusControlRadius, FocusControlShape)
            .appHapticClickable(role = Role.Button, onClick = action),
        color = glassAwareButtonContainerColor(ActionFill), shape = FocusControlShape
    ) {
        Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
            FocusText(label, 14, ActionLabel, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FocusSecondary(
    label: String,
    modifier: Modifier = Modifier,
    opensScreen: Boolean = false,
    action: () -> Unit
) {
    ThreadGlassPanel(
        FocusControlRadius,
        modifier = modifier.heightIn(min = 48.dp).clip(FocusControlShape)
            .appHapticClickable(role = Role.Button, onClick = action),
        horizontalEdgeHighlights = true
    ) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusText(label, 13, modifier = Modifier.weight(1f, fill = false), maxLines = if (opensScreen) 2 else Int.MAX_VALUE)
                if (opensScreen) {
                    Icon(Icons.Outlined.ArrowOutward, null, tint = Ink, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun FocusDial(
    circle: Boolean, progress: Float?, energy: String, plannedMinutes: Int,
    time: String, status: String, width: Dp
) {
    val accent = Accent
    val faint = Muted.copy(alpha = .30f)
    val spent = if (LocalDarkAppearance.current) Color(0xff84909d) else Color(0xff8b97a3)
    val marker = Ink
    val markerOutline = Paper
    val light = focusEnergyColor("Light")
    val deep = focusEnergyColor("Deep")
    val selectedDot = when (energy) { "Light" -> 6; "Deep" -> 24; else -> 12 }
    val selectedCount = selectedDot + 1
    val lightDots = if (plannedMinutes <= 10) selectedCount else {
        (selectedCount * 10f / plannedMinutes).roundToInt()
            .coerceIn(1, selectedCount - if (plannedMinutes > 20) 2 else 1)
    }
    val lightAndSteadyDots = if (plannedMinutes <= 20) selectedCount else {
        (selectedCount * 20f / plannedMinutes).roundToInt().coerceIn(lightDots + 1, selectedCount - 1)
    }
    val minutes = plannedMinutes.coerceAtLeast(1)
    val bands = listOf(
        minOf(minutes, 10) to light,
        (minutes - 10).coerceIn(0, 10) to accent,
        (minutes - 20).coerceAtLeast(0) to deep
    )
    val elapsedMinutes = (progress ?: 0f) * minutes
    var elapsedArcDots = 0f
    val arcColors = if (circle) emptyList() else buildList {
        val dotCounts = listOf(lightDots, lightAndSteadyDots - lightDots, selectedCount - lightAndSteadyDots)
        var bandStart = 0
        bands.forEachIndexed { index, (bandMinutes, color) ->
            val count = dotCounts[index]
            if (count > 0) {
                val elapsedDots = ((elapsedMinutes - bandStart) / bandMinutes).coerceIn(0f, 1f) * count
                elapsedArcDots += elapsedDots
                repeat(count) { dot ->
                    add(lerp(color, spent, (elapsedDots - dot).coerceIn(0f, 1f)))
                }
            }
            bandStart += bandMinutes
        }
    }
    // Match the coordinates in the design export and scale the whole dial on narrower displays.
    val scale = width.value / if (circle) 270f else 300f
    Box(Modifier.width(width).height(if (circle) width else (220 * scale).dp)) {
        Canvas(Modifier.matchParentSize()) {
            if (circle) {
                val stroke = Stroke(2.5.dp.toPx())
                var bandStart = 0
                var pointer: Offset? = null
                bands.forEachIndexed { index, (duration, color) ->
                    if (duration == 0) return@forEachIndexed
                    val radius = size.width * (192f + 34f * index) / 540f
                    val bandEnd = bandStart + duration
                    val fraction = ((elapsedMinutes - bandStart) / duration).coerceIn(0f, 1f)
                    if (fraction == 0f) {
                        drawCircle(color, radius, style = stroke)
                    } else if (fraction < 1f) {
                        drawArc(
                            color = color, startAngle = -90f + 360f * fraction,
                            sweepAngle = 360f * (1f - fraction), useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2f, radius * 2f), style = stroke
                        )
                    }
                    if (progress != null && elapsedMinutes >= bandStart && elapsedMinutes < bandEnd) {
                        val angle = -Math.PI / 2 + 2 * Math.PI * fraction
                        pointer = Offset(
                            center.x + radius * cos(angle).toFloat(),
                            center.y + radius * sin(angle).toFloat()
                        )
                    }
                    bandStart = bandEnd
                }
                pointer?.let { position ->
                    drawCircle(markerOutline, 6.dp.toPx(), position)
                    drawCircle(marker, 4.5.dp.toPx(), position)
                }
            } else {
                val unit = size.width / 300f
                for (dot in 0..24) {
                    val angle = Math.PI * (1 + dot / 24.0)
                    drawCircle(
                        arcColors.getOrElse(dot) { faint },
                        (if (progress == null && dot == selectedDot) 5.5f else 2.5f) * unit,
                        Offset((150f + 124f * cos(angle).toFloat()) * unit, (143f + 124f * sin(angle).toFloat()) * unit)
                    )
                }
                if (progress != null) {
                    // The lead dot tracks the same transition as the fading dots.
                    val positionIndex = (elapsedArcDots - .5f).coerceIn(0f, selectedDot.toFloat())
                    val angle = Math.PI * (1 + positionIndex / 24.0)
                    val position = Offset(
                        (150f + 124f * cos(angle).toFloat()) * unit,
                        (143f + 124f * sin(angle).toFloat()) * unit
                    )
                    drawCircle(markerOutline, 7f * unit, position)
                    drawCircle(marker, 5f * unit, position)
                }
            }
        }
        Column(
            if (circle) Modifier.align(Alignment.Center) else Modifier.align(Alignment.TopCenter).padding(top = (83 * scale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!circle) {
                val energyColor = focusEnergyColor(energy)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(focusEnergyIcon(energy), contentDescription = null, tint = energyColor, modifier = Modifier.size(13.dp))
                    FocusText(energy.uppercase(), 10, energyColor)
                }
            }
            FocusText(time, (46 * scale.coerceAtLeast(.64f)).roundToInt(), weight = FontWeight.Medium)
            Text(status, color = Muted, fontFamily = PlexMonoFamily, fontSize = 9.sp)
        }
        if (!circle) {
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = (14 * scale).dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("LIGHT", color = Muted, fontFamily = PlexMonoFamily, fontSize = 10.sp)
                Text("DEEP", color = Muted, fontFamily = PlexMonoFamily, fontSize = 10.sp)
            }
        }
    }
}

private fun focusTime(millis: Long): String = "%02d:%02d".format(millis / 60_000L, millis / 1000L % 60L)
private fun energyMinutes(value: String) = when (value) { "Light" -> 10; "Deep" -> 45; else -> 20 }

@Composable
internal fun focusEnergyColor(energy: String): Color {
    val dark = LocalDarkAppearance.current
    return when (energy) {
        "Light" -> if (dark) Color(0xff80d3c1) else Color(0xff25816f)
        "Deep" -> if (dark) Color(0xffffa479) else Color(0xffb94216)
        else -> Accent
    }
}

private fun focusEnergyIcon(energy: String) = when (energy) {
    "Light" -> Icons.Outlined.Eco
    "Deep" -> Icons.Outlined.LocalFireDepartment
    else -> Icons.Outlined.Waves
}

@Composable
private fun FocusPresets(selected: String, choose: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Light", "Steady", "Deep").forEach { label ->
            val isSelected = selected == label
            val energyColor = focusEnergyColor(label)
            val usePresetTint = useBuiltInGlassButtons
            val selectedTint = if (usePresetTint) ActionLabel else OnFilled
            Surface(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(FocusControlShape)
                    .builtInGlassButtonFace(FocusControlRadius, FocusControlShape, emphasized = isSelected)
                    .semantics { this.selected = isSelected }
                    .appHapticClickable(role = Role.Button) { choose(label) },
                color = glassAwareButtonContainerColor(if (isSelected) energyColor else Tile), shape = FocusControlShape
            ) {
                Row(
                    Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(focusEnergyIcon(label), contentDescription = null,
                        tint = if (isSelected) selectedTint else energyColor, modifier = Modifier.size(15.dp))
                    FocusText(label, 12,
                        if (isSelected) selectedTint else Ink)
                }
            }
        }
    }
}

@Composable
private fun FocusDuration(minutes: Int, edit: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FocusText("Session duration",
            12, Muted, modifier = Modifier.weight(1f))
        ThreadGlassPanel(
            FocusControlRadius,
            modifier = Modifier.heightIn(min = 48.dp).clip(FocusControlShape)
                .appHapticClickable(onClickLabel = "Custom focus minutes", role = Role.Button, onClick = edit),
            horizontalEdgeHighlights = true
        ) {
            Row(
                Modifier.padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FocusText("$minutes min", 13, Ink)
                Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
internal fun PlanningPage(tasks: List<TaskWithRelatedNames>, plan: DayPlan,
                          readOnly: Boolean, focusedMinutes: (String) -> Int,
                          move: (TaskWithRelatedNames, LocalDate) -> Unit,
                          moveToInbox: (TaskWithRelatedNames) -> Unit) {
    val chooseDate = LocalThemedDatePicker.current
    val capacity = plan.capacity
    val estimates = tasks.associate { row -> row.task.id to plan.estimateFor(row.task) }
    val (doneTasks, openTasks) = tasks.partition { it.task.status == "Done" }
    val completedMinutes = doneTasks.sumOf { focusedMinutes(it.task.id).takeIf { minutes -> minutes > 0 } ?: estimates[it.task.id] ?: 0 }
    val planned = openTasks.sumOf { estimates[it.task.id] ?: 0 }
    val allocated = planned + completedMinutes
    val over = allocated > capacity
    val unestimated = openTasks.count { estimates[it.task.id] == null }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var choosingMove by rememberSaveable { mutableStateOf(false) }
    val moving = !readOnly && choosingMove
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DayThreadHeading("Time budget")
        ThreadGlassPanel(16.dp, horizontalEdgeHighlights = true) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Caption(plan.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")).uppercase())
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Caption(if (over) "OVER CAPACITY" else "BUDGET NOT ALLOCATED")
                        val balance = abs(capacity - allocated).toString()
                        Text("$balance min", color = if (over) RailRed else Accent,
                            fontSize = if (balance.length > 3) 40.sp else 50.sp, lineHeight = 56.sp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BudgetLegendItem("Done", focusEnergyColor("Light"))
                        BudgetLegendItem("Planned", Accent)
                        BudgetLegendItem("Available", Ink.copy(alpha = .18f))
                        BudgetLegendItem("Over budget", RailRed)
                    }
                }
                Spacer(Modifier.height(8.dp))
                CapacityStrip(allocated, capacity, completedMinutes, allocationTray = true)
                BodyCaption("Each bar = 5 minutes", Modifier.padding(top = 4.dp))
                if (over && !readOnly && openTasks.isNotEmpty()) {
                    Text("Shorten an estimate or move a task to free up time.",
                        Modifier.padding(top = 8.dp), color = RailRed, fontSize = 12.sp)
                }
                val focusTotal = tasks.sumOf { focusedMinutes(it.task.id) }
                if (focusTotal > 0) Caption("${focusTotal}m focused", Modifier.padding(top = 4.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Caption("${completedMinutes}m done · ${planned}m planned")
                    Spacer(Modifier.weight(1f))
                    if (readOnly) Caption("${capacity}m capacity")
                    else Text("${capacity}m capacity · Edit ↗", Modifier.clip(RoundedCornerShape(HomeControlRadius))
                        .appHapticClickable(role = Role.Button) { editing = "capacity" }.padding(vertical = 8.dp),
                        color = Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                }
            }
        }
        if (!readOnly && openTasks.isNotEmpty()) {
            if (moving) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Choose a task to move", Modifier.weight(1f), color = Ink,
                        style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { choosingMove = false }) { Text("Cancel") }
                }
                BodyCaption("Reschedule a task or put it back in your Inbox.")
            } else {
                FPrimaryButton("Move a task") { choosingMove = true }
            }
        }
        if (!moving && unestimated > 0) {
            BodyCaption(
                "$unestimated open ${if (unestimated == 1) "task has" else "tasks have"} no estimate. Only estimated work counts toward the budget.",
                Modifier.padding(bottom = 8.dp)
            )
        }
        if (!moving && openTasks.isNotEmpty()) {
            Caption("OPEN · ${openTasks.size}" + if (readOnly) " · READ ONLY" else "", Modifier.padding(top = 8.dp))
        }
        openTasks.forEach { row ->
            if (moving) {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(row.task.taskName, color = Ink, fontSize = 14.sp)
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        TaskActionLink("Choose a date") {
                            chooseDate(plan.date) { date ->
                                if (date != plan.date) move(row, date)
                            }
                        }
                        TaskActionLink("Move to Inbox") { moveToInbox(row) }
                        val today = LocalDate.now()
                        if (plan.date != today) {
                            TaskActionLink("Move to today", primary = true) { move(row, today) }
                        }
                    }
                }
            } else {
                val rowAction = if (readOnly) Modifier else Modifier.clip(RoundedCornerShape(HomeControlRadius))
                    .appHapticClickable(role = Role.Button) { editing = row.task.id }
                Row(Modifier.fillMaxWidth().then(rowAction).heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(row.task.taskName, Modifier.weight(1f), color = Ink, fontSize = 14.sp)
                    Spacer(Modifier.width(8.dp))
                    val minutes = estimates[row.task.id]?.let { "${it}m" }
                    val label = if (readOnly) minutes ?: "No estimate" else "${minutes ?: "Set estimate"} ⌄"
                    Column(horizontalAlignment = Alignment.End) {
                        Text(label, color = if (readOnly) Muted else Accent, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                        val actual = focusedMinutes(row.task.id)
                        if (actual > 0) BodyCaption("${actual}m focused")
                    }
                }
            }
            HorizontalDivider(color = compactListDividerColor())
        }
        if (!moving && doneTasks.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Caption("DONE · ${doneTasks.size} · READ ONLY")
            BodyCaption("Recorded focus time counts toward your budget. Tasks without a recording use their estimate.", Modifier.padding(top = 4.dp))
            doneTasks.forEach { row ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    CompletionTick(Muted)
                    Text(row.task.taskName, Modifier.weight(1f), color = Muted, fontSize = 14.sp)
                    val duration = focusedMinutes(row.task.id).takeIf { it > 0 }?.let { "${it}m focused" }
                        ?: estimates[row.task.id]?.let { "${it}m estimated" } ?: "No estimate"
                    Text(duration,
                        color = Muted, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                }
                HorizontalDivider(color = compactListDividerColor())
            }
        }
        Spacer(Modifier.height(16.dp))
    }
    editing?.takeUnless { readOnly }?.let { key ->
        EstimateMinutesDialog(
            initial = if (key == "capacity") capacity else estimates[key],
            title = if (key == "capacity") "Edit capacity" else "Task estimate",
            dismiss = { editing = null }
        ) { minutes ->
            if (key == "capacity") plan.limit(minutes)
            else openTasks.firstOrNull { it.task.id == key }?.let { plan.setEstimate(it.task, minutes) }
            editing = null
        }
    }
}

@Composable
private fun BudgetLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(width = 5.dp, height = 14.dp).background(color))
        BodyCaption(label)
    }
}

@Composable
internal fun EstimateMinutesDialog(
    initial: Int?, title: String = "Task estimate", dismiss: () -> Unit, apply: (Int) -> Unit
) {
    var input by rememberSaveable(initial, title) { mutableStateOf(initial?.toString().orEmpty()) }
    val minutes = input.toIntOrNull()?.takeIf { it in 1..9999 }
    val invalid = input.isNotEmpty() && minutes == null
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(input, { input = it.filter(Char::isDigit).take(4) }, singleLine = true,
                label = { Text("Minutes") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = invalid, supportingText = if (invalid) ({ Text("Enter a whole number from 1 to 9999.") }) else null)
        },
        confirmButton = {
            HapticTextButton(enabled = minutes != null, onClick = { minutes?.let(apply) }) { Text("Apply") }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } }
    )
}
