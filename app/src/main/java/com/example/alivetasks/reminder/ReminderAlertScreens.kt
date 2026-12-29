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
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.widget.WidgetPickerTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ReminderAlertTheme(settings: SettingsRepository, content: @Composable () -> Unit) {
    WidgetPickerTheme(settings) {
        val glass = LocalHomeGlass.current
        val wallpaper = LocalGlassWallpaper.current
        val overlayFinish = LocalOverlayGlassFinish.current
        val overlayOpacity = LocalOverlayWallpaperOpacity.current
        val placement = remember(wallpaper) { mutableStateOf<WallpaperPlacement?>(null) }
        val overlayWallpaper = rememberFrostedWallpaper(wallpaper.takeIf { overlayOpacity > 0f }, overlayFinish)
        CompositionLocalProvider(
            LocalWallpaperPlacement provides placement,
            LocalOverlayFrostedWallpaper provides overlayWallpaper
        ) {
            Box(Modifier.fillMaxSize().dayHomeBackground()) {
                HomeWallpaper(wallpaper, glass)
                content()
            }
        }
    }
}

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
    onOpenNote: (() -> Unit) -> Unit,
    onSaveNote: suspend (String) -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit
) {
    var isConnected by remember { mutableStateOf(false) }
    var secondsElapsed by remember { mutableIntStateOf(0) }
    var showNote by remember { mutableStateOf(false) }
    var noteSaved by remember { mutableStateOf(false) }
    LaunchedEffect(isConnected) {
        if (isConnected) {
            while (true) {
                delay(1000L)
                secondsElapsed++
            }
        }
    }
    val answerColor = focusEnergyColor("Light")
    val answerFill = answerColor.copy(alpha = .16f)
    val declineFill = RailRed.copy(alpha = .16f)
    Column(
        Modifier.fillMaxSize().safeDrawingPadding()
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
            Text(title, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 32.sp, lineHeight = 40.sp)
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(description, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 14.sp,
                    lineHeight = 22.sp)
            }
            Spacer(Modifier.height(12.dp))
            if (type != "PROJECT") AlertContext(type, priority, projectName, projectIcon)
        }
        if (isConnected) {
            if (noteSaved) BodyCaption("Note saved", Modifier.padding(bottom = 8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                CallAction("Replay voice", ModernIcons.Speaker, Tile, Ink, onReplayVoice)
                CallAction("Snooze", ModernIcons.Clock, Tile, Ink, onSnooze)
                CallAction("Speak", ModernIcons.Microphone, Tile, Ink) {
                    onOpenNote { noteSaved = false; showNote = true }
                }
                CallAction("End call", ModernIcons.PhoneDown, declineFill, RailRed, onDecline)
            }
            if (type == "TASK") {
                Spacer(Modifier.height(12.dp))
                AlertButton("Mark task as done", Modifier.fillMaxWidth(), primary = false, action = onComplete)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                CallAction("Decline", ModernIcons.PhoneDown, declineFill, RailRed, onDecline)
                CallAction("Answer", ModernIcons.PhoneAnswerFilled, answerFill, answerColor) {
                    isConnected = true
                    onAnswer()
                }
            }
        }
    }
    if (showNote) {
        ReminderCallNoteDialog(save = onSaveNote, dismiss = { showNote = false }, onSaved = {
            noteSaved = true
            showNote = false
        })
    }
}

@Composable
internal fun CallAvatar(connected: Boolean, projectIcon: String?) {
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
        Box(Modifier.size(54.dp).alertPanel(27.dp, Tile, CircleShape),
            contentAlignment = Alignment.Center) {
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
internal fun CallAction(label: String, icon: ImageVector, fill: Color, tint: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(64.dp).alertPanel(32.dp, fill, CircleShape)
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
        Modifier.fillMaxSize().safeDrawingPadding()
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
            Text(currentTime, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 54.sp, lineHeight = 60.sp)
            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth().alertPanel(16.dp, Tile, RoundedCornerShape(16.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AlertContext(type, priority, projectName, projectIcon)
                Text(title, color = Ink, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.Medium,
                    fontSize = 26.sp, lineHeight = 32.sp)
                if (!description.isNullOrBlank()) {
                    Text(description, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 14.sp, lineHeight = 21.sp)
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
private fun AlertButton(
    label: String, modifier: Modifier, primary: Boolean = true, action: () -> Unit
) {
    val radius = HomeControlRadius
    val shape = RoundedCornerShape(radius)
    val glass = LocalHomeGlass.current
    val fill = if (primary) ActionFill else Tile
    Button(
        onClick = action,
        modifier = modifier.heightIn(min = 48.dp)
            .then(if (glass) Modifier.alertPanel(radius, fill, shape) else Modifier),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (glass) Color.Transparent else fill,
            contentColor = if (primary) ActionLabel else Ink
        )
    ) {
        Text(label, fontFamily = PrimaryFontFamily, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Modifier.alertPanel(
    radius: androidx.compose.ui.unit.Dp, fill: Color, shape: androidx.compose.ui.graphics.Shape
): Modifier {
    val clipped = clip(shape)
    return if (LocalHomeGlass.current) clipped.threadGlassOverlay(radius, Tile, shape)
        .background(fill.copy(alpha = fill.alpha * .35f), shape)
    else clipped.background(fill, shape)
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
