package com.example.alivetasks.ui.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
internal fun ritualTrendFill(fraction: Float): Color =
    if (fraction >= 1f) focusEnergyColor("Deep")
    else focusEnergyColor("Light").copy(alpha = .25f + .75f * (fraction * 2f).coerceAtMost(1f))

private enum class TrendPeriod(val label: String, val samples: Int, val rangeLabel: String) {
    Weekly("Weekly", 8, "Last 8 weeks"),
    Monthly("Monthly", 12, "Last 12 months"),
    Yearly("Yearly", 5, "Last 5 years");

    fun start(date: LocalDate): LocalDate = when (this) {
        Weekly -> date.habitWeekStart()
        Monthly -> date.withDayOfMonth(1)
        Yearly -> date.withDayOfYear(1)
    }

    fun shift(start: LocalDate, offset: Long): LocalDate = when (this) {
        Weekly -> start.plusWeeks(offset)
        Monthly -> start.plusMonths(offset)
        Yearly -> start.plusYears(offset)
    }

    fun daysIn(start: LocalDate): Int = ChronoUnit.DAYS.between(start, shift(start, 1)).toInt()

    fun label(start: LocalDate): String = when (this) {
        Weekly -> "Week of " + start.format(DateTimeFormatter.ofPattern("MMM d"))
        Monthly -> start.format(DateTimeFormatter.ofPattern("MMM yyyy"))
        Yearly -> start.year.toString()
    }
}

@Composable
internal fun RitualTrendCard(dates: Set<String>, today: LocalDate) {
    var period by rememberSaveable { mutableStateOf(TrendPeriod.Weekly) }
    val feedback = rememberAppHapticFeedback()
    val shape = RoundedCornerShape(8.dp)
    RitualDetailCard(verticalPadding = 10.dp, itemSpacing = 8.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text("Check-in trend", color = Ink, fontFamily = PrimaryFontFamily, fontSize = 15.sp)
            BodyCaption(period.rangeLabel)
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TrendPeriod.entries.forEach { option ->
                val active = option == period
                Box(Modifier.weight(1f).heightIn(min = 36.dp).clip(shape)
                    .background(if (active) ActionFill else Paper)
                    .selectable(selected = active, role = Role.Tab) {
                        if (!active) {
                            feedback()
                            period = option
                        }
                    }, contentAlignment = Alignment.Center) {
                    Text(option.label, color = if (active) ActionLabel else Ink,
                        fontFamily = PrimaryFontFamily, fontSize = 12.sp)
                }
            }
        }
        SwipePages(
            period,
            neighbor = { step -> TrendPeriod.entries.getOrNull(period.ordinal + step) },
            onPage = { period = it },
            modifier = Modifier.fillMaxWidth()
        ) { displayedPeriod, active ->
            RitualTrendChart(dates, today, displayedPeriod, active)
        }
    }
}

@Composable
private fun RitualTrendChart(dates: Set<String>, today: LocalDate, period: TrendPeriod, enabled: Boolean) {
    var selected by rememberSaveable(period) { mutableIntStateOf(period.samples - 1) }
    val starts = remember(today, period) {
        List(period.samples) { period.shift(period.start(today), (it - period.samples + 1).toLong()) }
    }
    val counts = remember(dates, today, period, starts) {
        val countsByStart = dates.asSequence()
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .filter { it <= today && it >= starts.first() }
            .groupingBy { period.start(it) }.eachCount()
        starts.map { countsByStart[it] ?: 0 }
    }
    val feedback = rememberAppHapticFeedback()
    val barShape = RoundedCornerShape(if (period == TrendPeriod.Monthly) 6.dp else 8.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val count = counts[selected]
        RitualSelectionSummary(period.label(starts[selected]),
            "$count of ${period.daysIn(starts[selected])} days", count > 0)
        Row(Modifier.fillMaxWidth().height(64.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            counts.forEachIndexed { index, count ->
                val active = index == selected
                val start = starts[index]
                val totalDays = period.daysIn(start)
                val fraction = (count.toFloat() / totalDays).coerceIn(0f, 1f)
                val fill = ritualTrendFill(fraction)
                Box(Modifier.weight(1f).fillMaxHeight().clip(barShape)
                    .selectable(selected = active, enabled = enabled, role = Role.Button) {
                        feedback()
                        selected = index
                    }
                    .semantics { contentDescription = "${period.label(start)}, $count of $totalDays days checked in" },
                    contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth(.8f).fillMaxHeight().clip(barShape).background(Paper)
                        .then(if (active) Modifier.border(2.dp, ActionFill, barShape) else Modifier),
                        contentAlignment = Alignment.BottomCenter) {
                        if (count > 0) Box(Modifier.fillMaxWidth().fillMaxHeight(fraction).background(fill))
                    }
                }
            }
        }
    }
}
