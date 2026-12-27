package com.example.alivetasks.reminder

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MockCallScreen(
    title: String,
    description: String?,
    type: String,
    priority: String,
    projectName: String?,
    projectIcon: String?,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onReplayVoice: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit
) {
    var isConnected by remember { mutableStateOf(false) }
    var secondsElapsed by remember { mutableIntStateOf(0) }
    LaunchedEffect(isConnected) {
        if (isConnected) {
            while (true) {
                delay(1000L)
                secondsElapsed++
            }
        }
    }
    val answerColor = focusEnergyColor("Light")
    val buttonLabel = if (LocalDarkAppearance.current) Paper else Color.White
    Column(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 20.dp)
    ) {
        AlertBrand()
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CallAvatar(isConnected, projectIcon.takeIf { type == "PROJECT" })
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Caption(if (isConnected) "CONNECTED · %02d:%02d".format(secondsElapsed / 60, secondsElapsed % 60)
                        else "INCOMING REMINDER CALL")
                    if (type == "PROJECT") Caption("PROJECT")
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(title, color = Ink, fontFamily = ManropeFamily, fontSize = 32.sp, lineHeight = 40.sp)
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(description, color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp,
                    lineHeight = 22.sp)
            }
            Spacer(Modifier.height(12.dp))
            if (type != "PROJECT") AlertContext(type, priority, projectName, projectIcon)
        }
        if (isConnected) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                CallAction("Replay voice", ModernIcons.Speaker, Tile, Ink, onReplayVoice)
                CallAction("Snooze", ModernIcons.Clock, Tile, Ink, onSnooze)
                CallAction("End call", ModernIcons.PhoneDown, RailRed, buttonLabel, onDecline)
            }
            if (type == "TASK") {
                Spacer(Modifier.height(12.dp))
                AlertButton("Mark task as done", Modifier.fillMaxWidth(), primary = false, action = onComplete)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                CallAction("Decline", ModernIcons.PhoneDown, RailRed, buttonLabel, onDecline)
                CallAction("Answer", ModernIcons.Phone, answerColor, buttonLabel) {
                    isConnected = true
                    onAnswer()
                }
            }
        }
    }
}

@Composable
private fun CallAvatar(connected: Boolean, projectIcon: String?) {
    val transition = rememberInfiniteTransition(label = "Incoming call ring")
    val ringScale by transition.animateFloat(
        initialValue = 1f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "Ring size"
    )
    Box(Modifier.size(74.dp), contentAlignment = Alignment.Center) {
        if (!connected) {
            Box(Modifier.size(64.dp).scale(ringScale).border(1.dp, FBorder, CircleShape))
        }
        Box(Modifier.size(54.dp).clip(CircleShape).background(Tile), contentAlignment = Alignment.Center) {
            if (projectIcon.isNullOrBlank()) {
                Icon(if (connected) ModernIcons.Speaker else ModernIcons.Phone, null, tint = Ink,
                    modifier = Modifier.size(26.dp))
            } else {
                EmojiIcon(projectIcon, Ink, size = 28.dp)
            }
        }
    }
}

@Composable
private fun CallAction(label: String, icon: ImageVector, fill: Color, tint: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(fill)
                .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, tint = tint, modifier = Modifier.size(28.dp))
        }
        BodyCaption(label)
    }
}

@Composable
fun AlarmScreen(
    title: String,
    description: String?,
    type: String,
    priority: String,
    projectName: String?,
    projectIcon: String?,
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit
) {
    val currentTime = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()) }
    Column(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 20.dp)
    ) {
        AlertBrand()
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(ModernIcons.AlarmClock, null, tint = RailRed, modifier = Modifier.size(24.dp))
                Caption("ALARM RINGING")
            }
            Spacer(Modifier.height(10.dp))
            Text(currentTime, color = Ink, fontFamily = ManropeFamily, fontSize = 54.sp, lineHeight = 60.sp)
            Spacer(Modifier.height(20.dp))
            DetailCard {
                AlertContext(type, priority, projectName, projectIcon)
                Text(title, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
                    fontSize = 26.sp, lineHeight = 32.sp)
                if (!description.isNullOrBlank()) {
                    Text(description, color = Muted, fontFamily = ManropeFamily, fontSize = 14.sp, lineHeight = 21.sp)
                }
            }
        }
        AlertButton("Dismiss alarm", Modifier.fillMaxWidth(), action = onDismiss)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AlertButton("Snooze 10 min", Modifier.weight(1f), primary = false, action = onSnooze)
            AlertButton(if (type == "TASK") "Mark done" else "Close", Modifier.weight(1f), primary = false,
                action = onComplete)
        }
    }
}

@Composable
private fun AlertButton(label: String, modifier: Modifier, primary: Boolean = true, action: () -> Unit) {
    Button(
        onClick = action,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(HomeControlRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (primary) ActionFill else Tile,
            contentColor = if (primary) ActionLabel else Ink
        )
    ) {
        Text(label, fontFamily = ManropeFamily, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AlertBrand() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(ModernIcons.Bell, null, tint = Muted, modifier = Modifier.size(16.dp))
        Caption("ALIVETASKS")
    }
}

@Composable
private fun AlertContext(type: String, priority: String, projectName: String?, projectIcon: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (type == "PROJECT") AlertProjectIcon(projectIcon)
            Caption(when (type) {
                "NOTE" -> "NOTE"
                "PROJECT" -> "PROJECT"
                else -> "TASK"
            })
            if (type == "TASK") PriorityText(priority)
        }
        if (!projectName.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AlertProjectIcon(projectIcon)
                BodyCaption(projectName)
            }
        }
    }
}

@Composable
private fun AlertProjectIcon(projectIcon: String?) {
    if (projectIcon.isNullOrBlank()) {
        Icon(ModernIcons.RoundedFolder, null, tint = Muted, modifier = Modifier.size(16.dp))
    } else {
        EmojiIcon(projectIcon, Ink, size = 18.dp)
    }
}
