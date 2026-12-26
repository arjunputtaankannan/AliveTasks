package com.example.alivetasks.ui.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.DayPlan
import com.example.alivetasks.ui.home.dayThreadSwipes
import com.example.alivetasks.ui.library.CollectionSortButton
import com.example.alivetasks.util.parseLocalDateOrNull
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields

internal fun LocalDate.habitWeekStart(): LocalDate = minusDays(dayOfWeek.value - 1L)

@Composable
internal fun HabitWeekFilter(
    today: LocalDate, weekOffset: Long, habits: List<Habit>, archived: Boolean, plan: DayPlan,
    selectWeek: (Long) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val currentMonday = today.habitWeekStart()
    val selectedMonday = currentMonday.plusWeeks(weekOffset)
    val week = selectedMonday.get(WeekFields.ISO.weekOfWeekBasedYear())
    val year = selectedMonday.get(WeekFields.ISO.weekBasedYear())
    CollectionSortButton("Week $week, $year", Icons.Outlined.CalendarToday) { open = true }
    if (open) {
        val activeWeeks by remember(habits, archived, plan) {
            derivedStateOf {
                habits.asSequence()
                    .filter { (it.archivedAt != null) == archived }
                    .flatMap { plan.history(it).asSequence() }
                    .mapNotNull { it.parseLocalDateOrNull()?.habitWeekStart() }
                    .toSet()
            }
        }
        HabitWeekPicker(selectedMonday, activeWeeks, dismiss = { open = false }) { monday ->
            selectWeek(ChronoUnit.WEEKS.between(currentMonday, monday))
            open = false
        }
    }
}

@Composable
private fun HabitWeekPicker(
    initialWeek: LocalDate, activeWeeks: Set<LocalDate>, dismiss: () -> Unit, confirm: (LocalDate) -> Unit
) {
    val iso = WeekFields.ISO
    var selectedWeek by remember { mutableStateOf(initialWeek) }
    var year by remember { mutableIntStateOf(initialWeek.get(iso.weekBasedYear())) }
    val weeks = remember(year) {
        val firstMonday = LocalDate.of(year, 1, 4).habitWeekStart()
        val lastWeek = LocalDate.of(year, 12, 28).get(iso.weekOfWeekBasedYear())
        List(lastWeek) { index -> firstMonday.plusWeeks(index.toLong()) }.chunked(7)
    }
    fun moveYear(step: Int) {
        year = (year + step).coerceIn(1, 9999)
    }
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 16.dp)
                .threadGlassOverlay(24.dp, Paper),
            shape = RoundedCornerShape(24.dp), color = overlayContainerColor(Tile), tonalElevation = 0.dp
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Column(
                    Modifier.fillMaxWidth().dayThreadSwipes { moveYear(it.toInt()) }
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Text("SELECT WEEK", color = Muted, fontFamily = PlexMonoFamily, fontSize = 11.sp)
                    Text("${shortDate(selectedWeek.toString())} – ${shortDate(selectedWeek.plusDays(6).toString())}",
                        modifier = Modifier.padding(top = 8.dp), color = Ink, fontFamily = ManropeFamily, fontSize = 20.sp)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(year.toString(), Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily, fontSize = 17.sp)
                        HapticIconButton(onClick = { moveYear(-1) }, enabled = year > 1) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Previous year", tint = Muted)
                        }
                        HapticIconButton(onClick = { moveYear(1) }, enabled = year < 9999) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Next year", tint = Muted)
                        }
                    }
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        weeks.forEach { row ->
                            Row(Modifier.fillMaxWidth()) {
                                row.forEach { monday ->
                                    val week = monday.get(iso.weekOfWeekBasedYear())
                                    val isSelected = monday == selectedWeek
                                    val hasActivity = monday in activeWeeks
                                    Box(
                                        Modifier.weight(1f).height(44.dp).clip(CircleShape)
                                            .background(if (isSelected) ActionFill else Color.Transparent)
                                            .semantics {
                                                selected = isSelected
                                                contentDescription = if (hasActivity) "Week $week, $year, has activity" else "Week $week, $year"
                                            }
                                            .appHapticClickable { selectedWeek = monday },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(week.toString(), Modifier.clearAndSetSemantics {},
                                            color = if (isSelected) DatePickerSelectionLabel else Ink,
                                            fontFamily = ManropeFamily, fontSize = 15.sp)
                                        if (hasActivity) {
                                            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(5.dp)
                                                .background(if (isSelected) DatePickerSelectionLabel else Accent, CircleShape))
                                        }
                                    }
                                }
                                repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                if (!LocalHomeGlass.current) HorizontalDivider(color = FBorder)
                Row(
                    Modifier.fillMaxWidth().background(if (LocalHomeGlass.current) Tile else Color.Transparent)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    HapticTextButton(onClick = dismiss) { Text("CANCEL", color = Muted, fontFamily = PlexMonoFamily) }
                    HapticTextButton(onClick = { confirm(selectedWeek) }) { Text("DONE", color = Accent, fontFamily = PlexMonoFamily) }
                }
            }
        }
    }
}
