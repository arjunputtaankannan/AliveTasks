package com.example.alivetasks.ui.screens.tasks

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.util.DateUtils
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import com.example.alivetasks.util.RecurrenceHelper
import java.time.LocalTime
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskSheetScheduleSection(
    selectedStartDateMillis: Long?,
    onSelectStartDateMillis: (Long?) -> Unit,
    selectedEndDateMillis: Long?,
    onSelectEndDateMillis: (Long?) -> Unit,
    startTime: String?,
    onSelectStartTime: (String?) -> Unit,
    endTime: String?,
    onSelectEndTime: (String?) -> Unit,
    recurrenceRule: String?,
    onSelectRecurrenceRule: (String?) -> Unit,
    onClearSchedule: () -> Unit,
    onRelativeReminderRequested: (offsetMinutes: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = TaskUiPalette.colors

    val todayMillis = remember {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.timeInMillis
    }
    val tomorrowMillis = remember(todayMillis) { todayMillis + 24 * 60 * 60 * 1000L }
    val nextWeekMillis = remember(todayMillis) { todayMillis + 7 * 24 * 60 * 60 * 1000L }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    val hasScheduleDetails = selectedEndDateMillis != null || startTime != null || endTime != null || recurrenceRule != null
    var expanded by remember { mutableStateOf(hasScheduleDetails) }
    val scheduleSummary = buildList {
        selectedStartDateMillis?.let { add(DateUtils.formatMillisToDisplayDate(it)) }
        if (startTime != null) add(TaskSheetUtils.formatDisplayTime(startTime) ?: "Timed")
        else add("All day")
        if (selectedEndDateMillis != null && selectedStartDateMillis != null &&
            !TaskSheetUtils.isSameDay(selectedStartDateMillis, selectedEndDateMillis)
        ) add("Until ${DateUtils.formatMillisToDisplayDate(selectedEndDateMillis)}")
        recurrenceRule?.let { add(RecurrenceHelper.getLabel(it)) }
    }.joinToString(" · ").ifBlank { "No date or time" }

    Surface(
        shape = RoundedCornerShape(NotesTokens.CardRadius),
        color = colors.cardBackground,
        border = colors.cardBorder,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(NotesTokens.Space12).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space10)
        ) {
            // Compact summary stays visible; detailed scheduling controls expand on demand.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).clickable { expanded = !expanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space10)
                ) {
                    Icon(
                        imageVector = ModernIcons.RoundedCalendar,
                        contentDescription = null,
                        tint = if (hasScheduleDetails) colors.actionPillBackground else colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Schedule", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                        Text(
                            scheduleSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasScheduleDetails) colors.actionPillBackground else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(if (expanded) "Hide" else "Edit", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.actionPillBackground)
                }

                if (selectedStartDateMillis != null || selectedEndDateMillis != null || startTime != null || endTime != null || recurrenceRule != null) {
                    TextButton(
                        onClick = onClearSchedule,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "Clear All",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (expanded) {
            // Quick Date Chips (Set Start Date)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dateChips = listOf(
                    "Today" to todayMillis,
                    "Tomorrow" to tomorrowMillis,
                    "Next Week" to nextWeekMillis
                )
                dateChips.forEach { (label, targetMillis) ->
                    val isSelected = selectedStartDateMillis != null &&
                            TaskSheetUtils.isSameDay(selectedStartDateMillis, targetMillis) &&
                            selectedEndDateMillis == null
                    Surface(
                        onClick = {
                            onSelectStartDateMillis(targetMillis)
                            onSelectEndDateMillis(null)
                            if (startTime != null) {
                                onRelativeReminderRequested(15)
                            }
                        },
                        shape = RoundedCornerShape(NotesTokens.Space10),
                        color = if (isSelected) colors.actionPillBackground.copy(alpha = 0.12f) else colors.secondaryPillBackground,
                        border = if (isSelected) BorderStroke(1.dp, colors.actionPillBackground) else colors.secondaryPillBorder
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) colors.actionPillBackground else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // START SLOT: Start Date & Start Time Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Start Date Card
                Surface(
                    onClick = { showStartDatePicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(NotesTokens.Space12),
                    color = if (selectedStartDateMillis != null) colors.actionPillBackground.copy(alpha = 0.12f)
                    else colors.secondaryPillBackground,
                    border = if (selectedStartDateMillis != null) BorderStroke(1.dp, colors.actionPillBackground)
                    else colors.secondaryPillBorder
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = "Start Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = ModernIcons.RoundedCalendar,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (selectedStartDateMillis != null) colors.actionPillBackground else colors.textSecondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (selectedStartDateMillis != null) DateUtils.formatMillisToDisplayDate(selectedStartDateMillis) else "Set Date",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                color = if (selectedStartDateMillis != null) colors.textPrimary else colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Start Time Card
                Surface(
                    onClick = {
                        val defaultHour = startTime?.split(":")?.getOrNull(0)?.toIntOrNull() ?: 9
                        val defaultMin = startTime?.split(":")?.getOrNull(1)?.toIntOrNull() ?: 0
                        android.app.TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                val newStart = "%02d:%02d".format(hourOfDay, minute)
                                onSelectStartTime(newStart)
                                if (endTime == null) {
                                    onSelectEndTime(TaskSheetUtils.addMinutesToTime(newStart, 60))
                                }
                                onRelativeReminderRequested(15)
                            },
                            defaultHour,
                            defaultMin,
                            false
                        ).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(NotesTokens.Space12),
                    color = if (startTime != null) colors.actionPillBackground.copy(alpha = 0.12f)
                    else colors.secondaryPillBackground,
                    border = if (startTime != null) BorderStroke(1.dp, colors.actionPillBackground)
                    else colors.secondaryPillBorder
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = "Start Time",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = ModernIcons.Clock,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (startTime != null) colors.actionPillBackground else colors.textSecondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = TaskSheetUtils.formatDisplayTime(startTime) ?: "All Day",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                color = if (startTime != null) colors.textPrimary else colors.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // END SLOT: End Date & End Time Cards (Multi-day Range)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // End Date Card
                val hasMultiDayEnd = selectedEndDateMillis != null && (selectedStartDateMillis == null || !TaskSheetUtils.isSameDay(selectedStartDateMillis, selectedEndDateMillis))
                Surface(
                    onClick = { showEndDatePicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(NotesTokens.Space12),
                    color = if (hasMultiDayEnd) colors.actionPillBackground.copy(alpha = 0.12f)
                    else colors.secondaryPillBackground,
                    border = if (hasMultiDayEnd) BorderStroke(1.dp, colors.actionPillBackground)
                    else colors.secondaryPillBorder
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = "End Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = ModernIcons.RoundedCalendar,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (hasMultiDayEnd) colors.actionPillBackground else colors.textSecondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasMultiDayEnd) DateUtils.formatMillisToDisplayDate(selectedEndDateMillis) else "Same Day",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                color = if (hasMultiDayEnd) colors.textPrimary else colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // End Time Card
                Surface(
                    onClick = {
                        val defaultHour = endTime?.split(":")?.getOrNull(0)?.toIntOrNull()
                            ?: (startTime?.split(":")?.getOrNull(0)?.toIntOrNull()?.plus(1) ?: 10)
                        val defaultMin = endTime?.split(":")?.getOrNull(1)?.toIntOrNull() ?: 0
                        android.app.TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                onSelectEndTime("%02d:%02d".format(hourOfDay, minute))
                            },
                            defaultHour.coerceAtMost(23),
                            defaultMin,
                            false
                        ).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(NotesTokens.Space12),
                    color = if (endTime != null) colors.actionPillBackground.copy(alpha = 0.12f)
                    else colors.secondaryPillBackground,
                    border = if (endTime != null) BorderStroke(1.dp, colors.actionPillBackground)
                    else colors.secondaryPillBorder
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = "End Time",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = ModernIcons.Clock,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (endTime != null) colors.actionPillBackground else colors.textSecondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = TaskSheetUtils.formatDisplayTime(endTime) ?: "Set End",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                color = if (endTime != null) colors.textPrimary else colors.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Quick Duration & Multi-Day Shortcuts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick:",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )

                val timeShortcuts = listOf(
                    30 to "30m",
                    60 to "1h",
                    120 to "2h"
                )
                timeShortcuts.forEach { (mins, label) ->
                    Surface(
                        onClick = {
                            val nowHour = LocalTime.now().hour
                            val baseStart = startTime ?: "%02d:00".format(nowHour)
                            onSelectStartTime(baseStart)
                            onSelectEndTime(TaskSheetUtils.addMinutesToTime(baseStart, mins))
                            onRelativeReminderRequested(15)
                        },
                        shape = RoundedCornerShape(NotesTokens.Space10),
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }

                // Day shortcuts for multi-day
                val dayShortcuts = listOf(
                    1 to "+1 Day",
                    2 to "+2 Days",
                    7 to "+1 Week"
                )
                dayShortcuts.forEach { (days, label) ->
                    val isDaySelected = selectedEndDateMillis != null && selectedStartDateMillis != null &&
                            ((selectedEndDateMillis - selectedStartDateMillis) / 86400000L).toInt() == days
                    Surface(
                        onClick = {
                            val baseStart = selectedStartDateMillis ?: todayMillis
                            if (selectedStartDateMillis == null) onSelectStartDateMillis(baseStart)
                            onSelectEndDateMillis(baseStart + (days * 86400000L))
                        },
                        shape = RoundedCornerShape(NotesTokens.Space10),
                        color = if (isDaySelected) colors.actionPillBackground.copy(alpha = 0.12f) else colors.secondaryPillBackground,
                        border = if (isDaySelected) BorderStroke(1.dp, colors.actionPillBackground) else colors.secondaryPillBorder
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isDaySelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isDaySelected) colors.actionPillBackground else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // REPEAT / RECURRENCE SELECTOR
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = ModernIcons.RoundedRepeat,
                        contentDescription = null,
                        tint = if (recurrenceRule != null) colors.actionPillBackground else colors.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "REPEAT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textSecondary
                    )
                    if (recurrenceRule != null) {
                        Text(
                            text = "• ${RecurrenceHelper.getLabel(recurrenceRule)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.actionPillBackground
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val repeatOptions = listOf(
                        null to "Never",
                        RecurrenceHelper.DAILY to "Daily",
                        RecurrenceHelper.WEEKDAYS to "Weekdays",
                        RecurrenceHelper.WEEKLY to "Weekly",
                        RecurrenceHelper.BIWEEKLY to "Every 2w",
                        RecurrenceHelper.MONTHLY to "Monthly",
                        RecurrenceHelper.YEARLY to "Yearly"
                    )

                    repeatOptions.forEach { (ruleKey, label) ->
                        val isSelected = (recurrenceRule == null && ruleKey == null) || (recurrenceRule == ruleKey)
                        Surface(
                            onClick = { onSelectRecurrenceRule(ruleKey) },
                            shape = RoundedCornerShape(NotesTokens.Space10),
                            color = if (isSelected && ruleKey != null) colors.actionPillBackground.copy(alpha = 0.15f)
                            else if (isSelected) colors.actionPillBackground.copy(alpha = 0.10f)
                            else colors.secondaryPillBackground,
                            border = if (isSelected) BorderStroke(1.dp, colors.actionPillBackground) else colors.secondaryPillBorder
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) colors.actionPillBackground else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
            }
        }
    }

    // Start Date Picker Dialog
    if (showStartDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedStartDateMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = datePickerState.selectedDateMillis
                    onSelectStartDateMillis(picked)
                    if (picked != null && selectedEndDateMillis != null && selectedEndDateMillis < picked) {
                        onSelectEndDateMillis(picked)
                    }
                    showStartDatePicker = false
                }) {
                    Text("Set Start Date", fontWeight = FontWeight.Bold, color = colors.actionPillBackground)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // End Date Picker Dialog
    if (showEndDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedEndDateMillis ?: selectedStartDateMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = datePickerState.selectedDateMillis
                    onSelectEndDateMillis(picked)
                    if (picked != null && selectedStartDateMillis != null && picked < selectedStartDateMillis) {
                        onSelectStartDateMillis(picked)
                    }
                    showEndDatePicker = false
                }) {
                    Text("Set End Date", fontWeight = FontWeight.Bold, color = colors.actionPillBackground)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onSelectEndDateMillis(null)
                    showEndDatePicker = false
                }) {
                    Text("Clear End Date", color = colors.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
