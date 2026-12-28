package com.example.alivetasks.ui.habits
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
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
import java.time.temporal.WeekFields

@Composable
internal fun HabitHistoryScreen(
    habits: List<Habit>, today: LocalDate, plan: DayPlan, update: (Habit) -> Unit,
    initialHabitId: String?, archivedView: Boolean, weekOffset: Long
) {
    var selectedHabitId by rememberSaveable(initialHabitId) { mutableStateOf(initialHabitId) }
    var selectedDate by rememberSaveable(initialHabitId) { mutableStateOf(today.toString()) }
    val monday = today.habitWeekStart().plusWeeks(weekOffset)
    val visible = habits.filter { (it.archivedAt != null) == archivedView }

    DayThreadHeading("Habits")
    val sunday = monday.plusDays(6)
    val week = monday.get(WeekFields.ISO.weekOfWeekBasedYear())
    val shortFormat = DateTimeFormatter.ofPattern("MMM d")
    val fullFormat = DateTimeFormatter.ofPattern("MMM d, yyyy")
    val start = monday.format(if (monday.year == sunday.year) shortFormat else fullFormat)
    BodyCaption("Week $week · $start – ${sunday.format(fullFormat)}")
    Spacer(Modifier.height(8.dp))
    val weekdayFormat = DateTimeFormatter.ofPattern("EEE")
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (0L..6L).forEach { dayIndex ->
            val date = monday.plusDays(dayIndex)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                val tint = if (date == today) Accent else Muted
                Text(date.format(weekdayFormat), color = tint,
                    fontFamily = PlexMonoFamily, fontSize = 10.sp, maxLines = 1)
                Text(date.dayOfMonth.toString(), color = tint,
                    fontFamily = PlexMonoFamily, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    visible.forEachIndexed { index, habit ->
        val dates = plan.history(habit)
        val openHabit = { selectedHabitId = habit.id; selectedDate = today.toString() }
        val tutorial = if (index == 0) Modifier.tutorialAnchor(TutorialControl.HabitItem, openHabit) else Modifier
        ThreadGlassPanel(14.dp) {
            Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) {
                Row(tutorial.fillMaxWidth().heightIn(min = 42.dp).appHapticClickable(onClick = openHabit),
                    verticalAlignment = Alignment.CenterVertically) {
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
