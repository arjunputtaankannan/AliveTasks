package com.example.alivetasks.ui.common

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.ui.icons.ModernIcons

internal val ListTitleIconWidth = 28.sp

@Composable
internal fun ReminderTitle(
    title: String,
    reminderMode: String?,
    modifier: Modifier = Modifier,
    color: Color = Ink,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    leadingEmoji: String? = null,
    leadingIcon: ImageVector? = null,
    leadingColorHex: String? = null
) {
    val inlineId = "reminder"
    val hasLeadingIcon = !leadingEmoji.isNullOrBlank() || leadingIcon != null
    val titleText = buildAnnotatedString {
        if (hasLeadingIcon) appendInlineContent("recordIcon", "\u00a0")
        append(title)
        if (reminderMode != null) appendInlineContent(inlineId, "\u00a0\uFFFC")
    }
    val inlineContent = buildMap {
        if (hasLeadingIcon) {
            put("recordIcon", InlineTextContent(Placeholder(ListTitleIconWidth, 22.sp, PlaceholderVerticalAlign.TextCenter)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                    RecordIcon(leadingEmoji, leadingIcon, leadingColorHex, size = 22.dp)
                }
            })
        }
        if (reminderMode != null) {
            put(inlineId, InlineTextContent(Placeholder(21.sp, 18.sp, PlaceholderVerticalAlign.TextCenter)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
                    RingingReminderIcon(reminderMode)
                }
            })
        }
    }
    Text(titleText, modifier, color = color, fontFamily = fontFamily, fontWeight = fontWeight,
        fontSize = fontSize, lineHeight = lineHeight, maxLines = maxLines, overflow = overflow,
        inlineContent = inlineContent, onTextLayout = onTextLayout)
}

@Composable
private fun RingingReminderIcon(mode: String) {
    val label = when (mode) {
        ReminderManager.MODE_ALARM -> "Alarm set"
        ReminderManager.MODE_CALL -> "Call reminder set"
        else -> "Notification reminder set"
    }
    val transition = rememberInfiniteTransition(label = "Reminder ringing")
    val rotation = transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4000
                0f at 0
                -14f at 90
                14f at 180
                -9f at 270
                7f at 360
                0f at 460
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "Reminder rotation"
    )
    Icon(reminderModeIcon(mode), label, tint = Muted, modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = rotation.value })
}

internal fun reminderModeIcon(mode: String) = when (mode) {
    ReminderManager.MODE_ALARM -> ModernIcons.AlarmClock
    ReminderManager.MODE_CALL -> ModernIcons.Phone
    else -> ModernIcons.Bell
}
