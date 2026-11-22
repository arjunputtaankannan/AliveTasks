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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun TaskSheetReminderSection(
    reminderMode: String,
    onSelectReminderMode: (String) -> Unit,
    reminderTimeMillis: Long?,
    onSelectReminderTimeMillis: (Long?) -> Unit,
    reminderOffsetMinutes: Int?,
    onSelectReminderOffsetMinutes: (Int?) -> Unit,
    selectedUntimedPreset: String?,
    onSelectUntimedPreset: (String?) -> Unit,
    selectedStartDateMillis: Long?,
    onSelectStartDateMillis: (Long?) -> Unit,
    startTime: String?,
    onClearReminder: () -> Unit,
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
    val hasReminder = reminderTimeMillis != null
    var expanded by remember { mutableStateOf(hasReminder) }
    val reminderSummary = reminderTimeMillis?.let {
        SimpleDateFormat("EEE, MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(it))
    } ?: "No reminder set"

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
            // Keep reminder status compact until the user opens its controls.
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
                    val headerIcon = when (reminderMode) {
                        ReminderManager.MODE_ALARM -> ModernIcons.Clock
                        ReminderManager.MODE_CALL -> ModernIcons.Phone
                        else -> ModernIcons.Bell
                    }
                    Icon(
                        imageVector = headerIcon,
                        contentDescription = null,
                        tint = if (hasReminder) colors.actionPillBackground else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reminder", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                        Text(
                            reminderSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasReminder) colors.actionPillBackground else colors.textSecondary,
                            maxLines = 1
                        )
                    }
                    Text(if (expanded) "Hide" else "Edit", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.actionPillBackground)
                }

                if (hasReminder || reminderOffsetMinutes != null || selectedUntimedPreset != null) {
                    TextButton(
                        onClick = onClearReminder,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (expanded) {
            // 1. Alert Type Segmented Selector: Notification, Alarm, Call Alert
            Surface(
                shape = RoundedCornerShape(NotesTokens.Space12),
                color = colors.secondaryPillBackground,
                border = colors.secondaryPillBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val modes = listOf(
                        Triple(ReminderManager.MODE_NOTIFICATION, "Notification", ModernIcons.Bell),
                        Triple(ReminderManager.MODE_ALARM, "Alarm", ModernIcons.Clock),
                        Triple(ReminderManager.MODE_CALL, "Call Alert", ModernIcons.Phone)
                    )

                    modes.forEach { (mode, label, icon) ->
                        val isSelected = reminderMode == mode
                        Surface(
                            onClick = { onSelectReminderMode(mode) },
                            shape = RoundedCornerShape(NotesTokens.Space10),
                            color = if (isSelected) colors.actionPillBackground else Color.Transparent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) colors.actionPillContent else colors.textSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) colors.actionPillContent else colors.textSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Smart Quick Presets (Relative to start time or Untimed)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (startTime != null) "Quick Options (relative to ${TaskSheetUtils.formatDisplayTime(startTime)}):" else "Quick Options:",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (startTime != null) {
                        val relativeOptions = listOf(
                            0 to "At start",
                            15 to "15m before",
                            30 to "30m before",
                            60 to "1h before",
                            120 to "2h before"
                        )
                        relativeOptions.forEach { (offset, label) ->
                            val isSelected = reminderOffsetMinutes == offset && reminderTimeMillis != null
                            Surface(
                                onClick = {
                                    if (isSelected) {
                                        onSelectReminderOffsetMinutes(null)
                                        onSelectReminderTimeMillis(null)
                                    } else {
                                        val baseStart = selectedStartDateMillis ?: todayMillis
                                        if (selectedStartDateMillis == null) onSelectStartDateMillis(todayMillis)
                                        onSelectReminderOffsetMinutes(offset)
                                        onSelectUntimedPreset(null)
                                        onSelectReminderTimeMillis(
                                            TaskSheetUtils.computeRelativeReminderMillis(baseStart, startTime, offset)
                                        )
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
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    } else {
                        val untimedOptions = listOf(
                            "15m" to "In 15m",
                            "30m" to "In 30m",
                            "1h" to "In 1h",
                            "2h" to "In 2h",
                            "tonight" to "Tonight",
                            "tomorrow" to "Tomorrow"
                        )
                        untimedOptions.forEach { (presetKey, label) ->
                            val isSelected = selectedUntimedPreset == presetKey && reminderTimeMillis != null
                            Surface(
                                onClick = {
                                    if (isSelected) {
                                        onSelectUntimedPreset(null)
                                        onSelectReminderTimeMillis(null)
                                    } else {
                                        onSelectUntimedPreset(presetKey)
                                        onSelectReminderOffsetMinutes(null)
                                        onSelectReminderTimeMillis(TaskSheetUtils.computeUntimedReminderMillis(presetKey))
                                        if (presetKey == "tomorrow") {
                                            onSelectStartDateMillis(tomorrowMillis)
                                        } else if (selectedStartDateMillis == null) {
                                            onSelectStartDateMillis(todayMillis)
                                        }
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
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Custom Time Picker Surface Card
            Surface(
                onClick = {
                    val cal = Calendar.getInstance()
                    reminderTimeMillis?.let { cal.timeInMillis = it }
                    android.app.TimePickerDialog(
                        context,
                        { _, hourOfDay, minute ->
                            val c = Calendar.getInstance()
                            (selectedStartDateMillis ?: todayMillis).let { c.timeInMillis = it }
                            c.set(Calendar.HOUR_OF_DAY, hourOfDay)
                            c.set(Calendar.MINUTE, minute)
                            c.set(Calendar.SECOND, 0)
                            c.set(Calendar.MILLISECOND, 0)
                            if (c.timeInMillis <= System.currentTimeMillis()) {
                                c.add(Calendar.DAY_OF_YEAR, 1)
                            }
                            onSelectReminderOffsetMinutes(null)
                            onSelectUntimedPreset(null)
                            onSelectReminderTimeMillis(c.timeInMillis)
                            if (selectedStartDateMillis == null) {
                                onSelectStartDateMillis(c.timeInMillis)
                            }
                        },
                        cal.get(Calendar.HOUR_OF_DAY),
                        cal.get(Calendar.MINUTE),
                        false
                    ).show()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(NotesTokens.Space12),
                color = if (reminderTimeMillis != null) colors.actionPillBackground.copy(alpha = 0.12f)
                else colors.secondaryPillBackground,
                border = if (reminderTimeMillis != null) BorderStroke(1.dp, colors.actionPillBackground)
                else colors.secondaryPillBorder
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val cardIcon = when (reminderMode) {
                            ReminderManager.MODE_ALARM -> ModernIcons.Clock
                            ReminderManager.MODE_CALL -> ModernIcons.Phone
                            else -> ModernIcons.Bell
                        }
                        Icon(
                            imageVector = cardIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (reminderTimeMillis != null) colors.actionPillBackground else colors.textSecondary
                        )
                        Column {
                            val modeTitle = when (reminderMode) {
                                ReminderManager.MODE_ALARM -> "Alarm Scheduled"
                                ReminderManager.MODE_CALL -> "Call Alert Scheduled"
                                else -> "Notification Alert"
                            }
                            Text(
                                text = if (reminderTimeMillis != null) modeTitle else "No Reminder Scheduled",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            val reminderSummary = if (reminderTimeMillis != null) {
                                val timeFormat = SimpleDateFormat("EEE, MMM d, yyyy • h:mm a", Locale.getDefault())
                                    .format(Date(reminderTimeMillis))
                                val relativeLabel = when {
                                    reminderOffsetMinutes != null && startTime != null -> {
                                        when (reminderOffsetMinutes) {
                                            0 -> " (At start)"
                                            15 -> " (15m before)"
                                            30 -> " (30m before)"
                                            60 -> " (1h before)"
                                            120 -> " (2h before)"
                                            1440 -> " (1d before)"
                                            else -> " (${reminderOffsetMinutes}m before)"
                                        }
                                    }
                                    selectedUntimedPreset != null -> {
                                        when (selectedUntimedPreset) {
                                            "15m" -> " (in 15m)"
                                            "30m" -> " (in 30m)"
                                            "1h" -> " (in 1h)"
                                            "2h" -> " (in 2h)"
                                            "tonight" -> " (tonight)"
                                            "tomorrow" -> " (tomorrow)"
                                            else -> ""
                                        }
                                    }
                                    else -> ""
                                }
                                "$timeFormat$relativeLabel"
                            } else "Tap to choose custom time"
                            Text(
                                text = reminderSummary,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (reminderTimeMillis != null) colors.actionPillBackground else colors.textMuted
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Pick Time",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.actionPillBackground
                        )
                        Icon(
                            imageVector = ModernIcons.Clock,
                            contentDescription = null,
                            tint = colors.actionPillBackground,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            }
        }
    }
}
