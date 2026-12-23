package com.example.alivetasks.ui.settings
import com.example.alivetasks.ui.home.CalendarStartHourKey
import com.example.alivetasks.ui.home.CalendarEndHourKey
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun CalendarHoursSetting() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("day_thread", Context.MODE_PRIVATE) }
    var start by remember { mutableIntStateOf(prefs.getInt(CalendarStartHourKey, 0)) }
    var end by remember { mutableIntStateOf(prefs.getInt(CalendarEndHourKey, 24)) }
    var editing by remember { mutableStateOf(false) }

    val use24HourTime = LocalUse24HourTime.current
    Row(
        Modifier.settingsRowClick { editing = true },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text("Calendar hours", Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily)
        SettingsRowValue("${formatCalendarMinute(start * 60, use24HourTime)}–${formatCalendarMinute(end * 60, use24HourTime)}")
    }
    if (editing) {
        var startInput by remember { mutableStateOf(start.toString()) }
        var endInput by remember { mutableStateOf(end.toString()) }
        val first = startInput.toIntOrNull()
        val last = endInput.toIntOrNull()
        val valid = first != null && last != null && first in 0..23 && last in 1..24 && first < last
        val keyboard = KeyboardOptions(keyboardType = KeyboardType.Number)
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = Accent.copy(alpha = .14f),
            unfocusedContainerColor = Accent.copy(alpha = .07f),
            cursorColor = Accent,
            focusedLabelColor = Accent,
            unfocusedLabelColor = Muted,
            focusedTextColor = Ink,
            unfocusedTextColor = Ink
        )
        SettingsDialog(
            onDismiss = { editing = false },
            heading = "Calendar hours",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Use whole hours in 24-hour time. Tasks outside these hours stay visible.")
                    OutlinedTextField(startInput, { startInput = it.filter(Char::isDigit).take(2) },
                        label = { Text("Start hour (0–23)") }, singleLine = true, keyboardOptions = keyboard, modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors, shape = androidx.compose.foundation.shape.RoundedCornerShape(HomeControlRadius))
                    OutlinedTextField(endInput, { endInput = it.filter(Char::isDigit).take(2) },
                        label = { Text("End hour (1–24)") }, singleLine = true, keyboardOptions = keyboard, modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors, shape = androidx.compose.foundation.shape.RoundedCornerShape(HomeControlRadius))
                    if (!valid) Text("Enter an end hour after the start hour.", color = RailRed)
                }
            },
            confirm = {
                Button(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(HomeControlRadius),
                    modifier = if (valid) Modifier.builtInGlassButtonFace(HomeControlRadius) else Modifier,
                    colors = ButtonDefaults.buttonColors(containerColor = glassAwareButtonContainerColor(ActionFill), contentColor = ActionLabel),
                    enabled = valid, onClick = {
                    start = checkNotNull(first)
                    end = checkNotNull(last)
                    prefs.edit().putInt(CalendarStartHourKey, start).putInt(CalendarEndHourKey, end).apply()
                    editing = false
                }) { Text("Save", color = if (valid) ActionLabel else Muted, fontFamily = ManropeFamily, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) }
            }
        )
    }
}
