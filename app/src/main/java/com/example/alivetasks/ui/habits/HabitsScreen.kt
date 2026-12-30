package com.example.alivetasks.ui.habits
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.CollectionOverview
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.habitHistoryItems(
    habits: List<Habit>, today: LocalDate, plan: DayPlan, update: (Habit) -> Unit,
    archivedView: Boolean, weekOffset: Long, openDetail: (Habit) -> Unit
) {
    val monday = today.habitWeekStart().plusWeeks(weekOffset)
    val visible = habits.filter { (it.archivedAt != null) == archivedView }
    if (visible.isEmpty()) return

    val weekDays = List(7) { monday.plusDays(it.toLong()) }
    val weekKeys = weekDays.map(LocalDate::toString)
    val shortFormat = DateTimeFormatter.ofPattern("MMM d")
    val fullFormat = DateTimeFormatter.ofPattern("MMM d, yyyy")
    val sunday = weekDays.last()
    val start = monday.format(if (monday.year == sunday.year) shortFormat else fullFormat)

    item(key = "ritual-week-header") {
        val dailyCounts = IntArray(weekDays.size)
        val todayKey = today.toString()
        val currentWeekStart = today.habitWeekStart().toString()
        val currentMonthStart = today.withDayOfMonth(1).toString()
        var todayCount = 0
        var currentWeekCount = 0
        var currentMonthCount = 0
        visible.forEach { habit ->
            val dates = plan.history(habit)
            weekKeys.forEachIndexed { index, key ->
                if (key in dates) dailyCounts[index]++
            }
            if (!archivedView) {
                if (todayKey in dates) todayCount++
                currentWeekCount += dates.count { it in currentWeekStart..todayKey }
                currentMonthCount += dates.count { it in currentMonthStart..todayKey }
            }
        }
        val checkIns = dailyCounts.sum()
        val daysWithActivity = dailyCounts.count { it > 0 }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CollectionOverview(if (archivedView) "Archived rituals" else "Rituals", visible.size, emptyList(),
                totalLabel = if (visible.size == 1) "RITUAL" else "RITUALS")
            DetailCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("$start – ${sunday.format(fullFormat)}", color = Ink, fontFamily = PrimaryFontFamily, fontSize = 15.sp)
                        if (weekOffset != 0L || archivedView) {
                            BodyCaption("$checkIns of ${weekDays.size * visible.size} check-ins")
                        }
                    }
                    Icon(ModernIcons.Ritual, null, Modifier.size(20.dp), tint = Accent)
                }
                TasksDivider()
                if (!archivedView) {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RitualProgressRing("Today", todayCount, visible.size)
                        RitualProgressRing("This week", currentWeekCount, 7 * visible.size)
                        RitualProgressRing("This month", currentMonthCount, today.lengthOfMonth() * visible.size)
                    }
                } else {
                    BodyCaption(if (daysWithActivity == 1) "1 day with activity" else "$daysWithActivity days with activity")
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        val weekdayFormat = DateTimeFormatter.ofPattern("EEE")
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            weekDays.forEachIndexed { index, date ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val tint = if (date == today) Accent else Muted
                    Text(date.format(weekdayFormat), color = tint,
                        fontFamily = SecondaryFontFamily, fontSize = 10.sp, maxLines = 1)
                    Text(date.dayOfMonth.toString(), color = tint,
                        fontFamily = SecondaryFontFamily, fontSize = 12.sp, maxLines = 1)
                    Text(if (date > today) "–" else "${dailyCounts[index]}/${visible.size}",
                        color = if (dailyCounts[index] > 0) focusEnergyColor("Light") else Muted,
                        fontFamily = SecondaryFontFamily, fontSize = 10.sp, maxLines = 1)
                }
            }
        }
    }
    itemsIndexed(visible, key = { _, habit -> habit.id }, contentType = { _, _ -> "ritual" }) { index, habit ->
        var pastDate by remember(monday) { mutableStateOf<LocalDate?>(null) }
        val dates = plan.history(habit)
        val openHabit = { openDetail(habit) }
        val tutorial = if (index == 0) Modifier.tutorialAnchor(TutorialControl.HabitItem, openHabit) else Modifier
        RitualWeekCard(habit, weekDays, today, dates, !archivedView, tutorial, openHabit) { date ->
            if (date == today) update(plan.reviseHistory(habit, date))
            else pastDate = date
        }
        pastDate?.let { date ->
            RitualCheckInDialog(
                habitName = habit.name,
                date = date,
                checked = date.toString() in dates,
                onDismiss = { pastDate = null },
                onConfirm = { update(plan.reviseHistory(habit, date)) }
            )
        }
    }

    if (!archivedView) {
        item(key = "ritual-activity-heatmap") { RitualActivityHeatmap(visible, today, plan) }
    }
}

@Composable
private fun RitualProgressRing(label: String, count: Int, total: Int) {
    val fraction = (count.toFloat() / total).coerceIn(0f, 1f)
    val progress by animateFloatAsState(fraction, label = "Ritual progress")
    val fill = ritualTrendFill(fraction)
    val track = Ink.copy(alpha = .14f)
    Row(
        Modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BodyCaption(label)
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Ink, fontWeight = FontWeight.SemiBold)) { append(count.toString()) }
                    withStyle(SpanStyle(color = Muted, fontSize = 11.sp)) { append("/$total") }
                },
                fontFamily = SecondaryFontFamily,
                fontSize = 15.sp,
                lineHeight = 17.sp
            )
        }
        Canvas(Modifier.size(34.dp)) {
            val stroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val topLeft = Offset(inset, inset)
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            if (progress < 1f) {
                drawArc(track, -90f + 360f * progress, 360f * (1f - progress), false, topLeft, arcSize, style = stroke)
            }
            if (progress > 0f) {
                drawArc(fill, -90f, 360f * progress, false, topLeft, arcSize, style = stroke)
            }
        }
    }
}

@Composable
internal fun RitualWeekCard(
    habit: Habit, weekDays: List<LocalDate>, today: LocalDate, dates: Set<String>,
    editableDates: Boolean, tutorial: Modifier = Modifier,
    onOpen: () -> Unit, onDayClick: (LocalDate) -> Unit
) {
    val checkedColor = focusEnergyColor("Light")
    RitualDetailCard(verticalPadding = 16.dp, itemSpacing = 8.dp, topPadding = 4.dp) {
        Row(tutorial.fillMaxWidth().heightIn(min = 42.dp)
            .clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitGlyph(habit.name, habit.emoji, Accent, size = 21.dp)
            Text(habit.name, Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily, fontSize = 16.sp)
            RitualStreak(habit.streak, prominent = true)
            ListLinkArrow(Muted, contentDescription = "Open monthly history")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            weekDays.forEach { date ->
                val checked = date.toString() in dates
                val isToday = date == today
                val editable = date <= today && editableDates
                val shape = RoundedCornerShape(HomeControlRadius)
                Box(Modifier.weight(1f).heightIn(min = 40.dp).clip(shape)
                    .background(if (checked) checkedColor.copy(alpha = .16f) else Paper.copy(alpha = .65f))
                    .then(if (isToday) Modifier.border(1.dp, Accent, shape) else Modifier)
                    .appHapticClickable(enabled = editable,
                        onClickLabel = "${habit.name}, $date, ${if (checked) "checked in" else "no check-in"}") {
                        onDayClick(date)
                    }, contentAlignment = Alignment.Center) {
                    Text(if (checked) "✓" else if (isToday && editable) "+" else "·",
                        color = if (checked) checkedColor else Muted, fontFamily = PrimaryFontFamily, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun RitualActivityHeatmap(habits: List<Habit>, today: LocalDate, plan: DayPlan) {
    val latest = today.withDayOfMonth(1).minusMonths(2)
    var start by remember(latest) { mutableStateOf(latest) }
    val counts = mutableMapOf<String, Int>()
    habits.forEach { habit ->
        plan.history(habit).forEach { date -> counts[date] = (counts[date] ?: 0) + 1 }
    }
    val firstCheckIn = counts.keys.minOrNull()?.let { LocalDate.parse(it) } ?: today
    val checkedColor = focusEnergyColor("Light")
    val shape = RoundedCornerShape(4.dp)
    val dateFormat = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy") }
    val monthFormat = remember { DateTimeFormatter.ofPattern("MMM yyyy") }

    SwipePages(start, neighbor = { step ->
        val target = start.plusMonths(step * 3L)
        target.takeIf { it <= latest && it.plusMonths(3) > firstCheckIn }
    }, onPage = { start = it }, modifier = Modifier.fillMaxWidth()) { page, active ->
        val end = page.plusMonths(3).minusDays(1)
        val gridStart = page.habitWeekStart()
        val weeks = java.time.temporal.ChronoUnit.WEEKS.between(gridStart, end.habitWeekStart()).toInt() + 1
        var selected by remember(page, today) { mutableStateOf(minOf(end, today)) }
        val selectedCount = counts[selected.toString()] ?: 0

        DetailCard {
            Text("Ritual activity", color = Ink, fontFamily = PrimaryFontFamily, fontSize = 16.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                HapticIconButton(enabled = active && page > firstCheckIn, onClick = { start = page.minusMonths(3) }) {
                    Icon(ModernIcons.ChevronLeft, "Previous three months", Modifier.size(16.dp))
                }
                Text("${page.format(monthFormat)} – ${end.format(monthFormat)}", Modifier.weight(1f),
                    color = Ink, fontFamily = PrimaryFontFamily,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                HapticIconButton(enabled = active && page < latest, onClick = { start = page.plusMonths(3) }) {
                    Icon(ModernIcons.ChevronRight, "Next three months", Modifier.size(16.dp))
                }
            }

            RitualSelectionSummary(selected.format(dateFormat), "$selectedCount of ${habits.size} checked in", selectedCount > 0)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(weeks) { week ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(7) { day ->
                            val date = gridStart.plusDays((week * 7 + day).toLong())
                            val cell = Modifier.fillMaxWidth().height(22.dp)
                            if (date < page || date > end || date > today) {
                                Spacer(cell)
                            } else {
                                val count = counts[date.toString()] ?: 0
                                val fill = if (count == 0) Paper
                                    else checkedColor.copy(alpha = .28f + .72f * count / habits.size)
                                Box(cell.clip(shape).background(fill)
                                    .then(if (date == selected) Modifier.border(2.dp, Ink, shape) else Modifier)
                                    .semantics { contentDescription = "${date.format(dateFormat)}, $count of ${habits.size} checked in" }
                                    .appHapticClickable(enabled = active) { selected = date },
                                    contentAlignment = Alignment.Center) {
                                    Text(date.dayOfMonth.toString(),
                                        color = if (count == 0) readableAccent(Muted, fill) else readableAccent(Ink, fill),
                                        fontFamily = SecondaryFontFamily, fontSize = 9.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                BodyCaption("None")
                listOf(Paper, checkedColor.copy(alpha = .35f), checkedColor.copy(alpha = .65f), checkedColor)
                    .forEach { color -> Box(Modifier.size(12.dp).clip(shape).background(color)) }
                BodyCaption("All")
            }
        }
    }
}
