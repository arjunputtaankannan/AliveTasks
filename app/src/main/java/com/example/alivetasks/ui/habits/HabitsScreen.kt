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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import java.time.LocalDate

@Composable
internal fun HabitHistoryScreen(
    habits: List<Habit>, today: LocalDate, plan: DayPlan, update: (Habit) -> Unit, openLibrary: () -> Unit,
    initialHabitId: String?
) {
    var weekOffset by rememberSaveable { mutableIntStateOf(0) }
    var archivedView by rememberSaveable(initialHabitId) {
        mutableStateOf(habits.any { it.id == initialHabitId && it.archivedAt != null })
    }
    var selectedHabitId by rememberSaveable(initialHabitId) { mutableStateOf(initialHabitId) }
    var selectedDate by rememberSaveable(initialHabitId) { mutableStateOf(today.toString()) }
    val openDatePicker = LocalThemedDatePicker.current
    val monday = today.minusDays(today.dayOfWeek.value - 1L).plusWeeks(weekOffset.toLong())
    val sunday = monday.plusDays(6)
    val visible = habits.filter { (it.archivedAt != null) == archivedView }

    LibraryTrigger(onClick = openLibrary)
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
