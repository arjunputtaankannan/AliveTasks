package com.example.alivetasks.reminder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons

@Composable
internal fun MockCallScreen(
    title: String,
    description: String?,
    type: String,
    priority: String,
    projectName: String?,
    initiallyAnswered: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onReplayVoice: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit
) {
    var answered by rememberSaveable { mutableStateOf(initiallyAnswered) }
    ReminderAlertPage(
        mode = ReminderManager.MODE_CALL,
        status = if (answered) "CALL CONNECTED" else "REMINDER CALL",
        title = title,
        description = description.takeIf { answered },
        type = type,
        priority = priority,
        projectName = projectName
    ) {
        if (answered) {
            ReminderSecondaryActions("End call", onDecline, "Replay reminder", onReplayVoice)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FActionButton("Snooze 10 min", Modifier.weight(1f), primary = false, action = onSnooze)
                if (type == "TASK") FActionButton("Mark done", Modifier.weight(1f), action = onComplete)
            }
        } else {
            ReminderSecondaryActions("Decline", onDecline, "Snooze 10 min", onSnooze)
            FActionButton("Answer", Modifier.fillMaxWidth()) {
                answered = true
                onAnswer()
            }
        }
    }
}

@Composable
internal fun AlarmScreen(
    title: String,
    description: String?,
    type: String,
    priority: String,
    projectName: String?,
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit
) {
    ReminderAlertPage(
        mode = ReminderManager.MODE_ALARM,
        status = "REMINDER ALARM",
        title = title,
        description = description,
        type = type,
        priority = priority,
        projectName = projectName
    ) {
        if (type == "TASK") {
            ReminderSecondaryActions("Dismiss", onDismiss, "Snooze 10 min", onSnooze)
            FActionButton("Mark done", Modifier.fillMaxWidth(), action = onComplete)
        } else {
            FActionButton("Snooze 10 min", Modifier.fillMaxWidth(), primary = false, action = onSnooze)
            FActionButton("Dismiss", Modifier.fillMaxWidth(), action = onDismiss)
        }
    }
}

@Composable
private fun ReminderAlertPage(
    mode: String,
    status: String,
    title: String,
    description: String?,
    type: String,
    priority: String,
    projectName: String?,
    actions: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding()
            .padding(horizontal = 26.dp, vertical = 20.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(color = Tile, shape = RoundedCornerShape(HomeControlRadius)) {
                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    Icon(reminderModeIcon(mode), null, tint = Accent, modifier = Modifier.size(32.dp))
                }
            }
            Caption(status)
            Text(title, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
                fontSize = 34.sp, lineHeight = 40.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Caption(when (type) {
                    "PROJECT" -> "PROJECT"
                    "NOTE" -> "NOTE"
                    else -> "TASK"
                })
                if (type == "TASK") PriorityText(priority)
            }
            if (!projectName.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(ModernIcons.RoundedFolder, null, tint = Muted, modifier = Modifier.size(18.dp))
                    BodyCaption(projectName)
                }
            }
            if (!description.isNullOrBlank()) {
                DetailCard {
                    Text(description, color = Ink, fontFamily = ManropeFamily, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            content = actions)
    }
}

@Composable
private fun ReminderSecondaryActions(first: String, onFirst: () -> Unit, second: String, onSecond: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FActionButton(first, Modifier.weight(1f), primary = false, action = onFirst)
        FActionButton(second, Modifier.weight(1f), primary = false, action = onSecond)
    }
}
