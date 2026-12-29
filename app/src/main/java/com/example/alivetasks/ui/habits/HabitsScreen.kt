package com.example.alivetasks.ui.habits
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.CollectionOverview
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun HabitHistoryScreen(
    habits: List<Habit>, today: LocalDate, plan: DayPlan, update: (Habit) -> Unit,
    initialHabitId: String?, archivedView: Boolean, weekOffset: Long
) {
    var selectedHabitId by rememberSaveable(initialHabitId) { mutableStateOf(initialHabitId) }
    var selectedDate by rememberSaveable(initialHabitId) { mutableStateOf(today.toString()) }
    val monday = today.habitWeekStart().plusWeeks(weekOffset)
    val visible = habits.filter { (it.archivedAt != null) == archivedView }
    if (visible.isEmpty()) return


    val weekDays = List(7) { monday.plusDays(it.toLong()) }
    val histories = visible.associate { it.id to plan.history(it) }
    val checkIns = histories.values.sumOf { dates -> weekDays.count { it.toString() in dates } }
    val shortFormat = DateTimeFormatter.ofPattern("MMM d")
    val fullFormat = DateTimeFormatter.ofPattern("MMM d, yyyy")
    val sunday = weekDays.last()
    val start = monday.format(if (monday.year == sunday.year) shortFormat else fullFormat)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CollectionOverview(if (archivedView) "Archived rituals" else "Rituals", visible.size, emptyList(),
            totalLabel = if (visible.size == 1) "RITUAL" else "RITUALS")
        DetailCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("$start – ${sunday.format(fullFormat)}", color = Ink, fontFamily = PrimaryFontFamily, fontSize = 15.sp)
                    BodyCaption(if (checkIns == 1) "1 check-in this week" else "$checkIns check-ins this week")
                }
                Icon(ModernIcons.Ritual, null, Modifier.size(20.dp), tint = Accent)
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    val weekdayFormat = DateTimeFormatter.ofPattern("EEE")
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        weekDays.forEach { date ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                val tint = if (date == today) Accent else Muted
                Text(date.format(weekdayFormat), color = tint,
                    fontFamily = SecondaryFontFamily, fontSize = 10.sp, maxLines = 1)
                Text(date.dayOfMonth.toString(), color = tint,
                    fontFamily = SecondaryFontFamily, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    visible.forEachIndexed { index, habit ->
        val dates = histories.getValue(habit.id)
        val weekChecks = weekDays.map { it.toString() in dates }
        val weekColors = ritualWeekColors(weekChecks)
        val openHabit = { selectedHabitId = habit.id; selectedDate = today.toString() }
        val tutorial = if (index == 0) Modifier.tutorialAnchor(TutorialControl.HabitItem, openHabit) else Modifier
        DetailCard {
            Row(tutorial.fillMaxWidth().heightIn(min = 42.dp)
                .clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable(onClick = openHabit),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HabitGlyph(habit.name, habit.emoji, Accent, size = 21.dp)
                Text(habit.name, Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily, fontSize = 16.sp)
                RitualStreak(habit.streak)
                Icon(ModernIcons.ArrowOutward, "Open monthly history", Modifier.size(14.dp), tint = Muted)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                weekDays.forEachIndexed { dayIndex, date ->
                    val checked = weekChecks[dayIndex]
                    val isToday = date == today
                    val shape = RoundedCornerShape(HomeControlRadius)
                    val color = weekColors[dayIndex]
                    Box(Modifier.weight(1f).heightIn(min = 40.dp).clip(shape)
                        .background(if (checked) color.copy(alpha = .16f) else Paper.copy(alpha = .65f))
                        .then(if (isToday) Modifier.border(1.dp, Accent, shape) else Modifier)
                        .appHapticClickable(enabled = date <= today && !archivedView,
                            onClickLabel = "${habit.name}, $date, ${if (checked) "checked in" else "no check-in"}") {
                            if (isToday) update(plan.reviseHistory(habit, date))
                            else { selectedDate = date.toString(); selectedHabitId = habit.id }
                        }, contentAlignment = Alignment.Center) {
                        Text(if (checked) "✓" else if (isToday && !archivedView) "+" else "·",
                            color = if (checked) color else Muted, fontFamily = PrimaryFontFamily, fontSize = 16.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    habits.find { it.id == selectedHabitId }?.let { habit ->
        RitualDetailPage(habit, LocalDate.parse(selectedDate), plan, update,
            toggle = { update(plan.reviseHistory(it, today)) },
            onArchiveToggle = {
                update(habit.copy(archivedAt = if (habit.archivedAt == null) System.currentTimeMillis() else null))
                selectedHabitId = null
            },
            dismiss = { selectedHabitId = null })
    }
}
