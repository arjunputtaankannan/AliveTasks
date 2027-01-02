package com.example.alivetasks.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.theme.LocalDarkAppearance

// Alpha alone can make both halves look alike over a translucent card.
internal fun glassProgressGreen(fraction: Float, dark: Boolean): Color = when {
    fraction < .5f -> if (dark) Color(0xffb0f3df) else Color(0xff25816f)
    else -> if (dark) Color(0xff46c397) else Color(0xff095443)
}

@Composable
internal fun completionProgressFill(fraction: Float): Color = when {
    fraction >= 1f -> focusEnergyColor("Deep")
    LocalHomeGlass.current -> glassProgressGreen(fraction, LocalDarkAppearance.current)
    else -> focusEnergyColor("Light").copy(alpha = .25f + .75f * (fraction * 2f).coerceAtMost(1f))
}

@Composable
internal fun CompletionCount(
    count: Int,
    total: Int,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 15.sp,
    countColor: Color = Ink,
    prefix: String = "",
    suffix: String = ""
) {
    val secondary = SpanStyle(color = Muted, fontSize = fontSize * (11f / 15f))
    Text(
        buildAnnotatedString {
            if (prefix.isNotEmpty()) withStyle(secondary) { append(prefix) }
            withStyle(SpanStyle(color = countColor, fontWeight = FontWeight.SemiBold)) { append(count.toString()) }
            withStyle(secondary) { append("/$total"); append(suffix) }
        },
        modifier = modifier,
        fontFamily = SecondaryFontFamily,
        fontSize = fontSize,
        lineHeight = fontSize * (17f / 15f),
        maxLines = 1
    )
}

@Composable
internal fun CompletionProgressRing(
    label: String,
    count: Int,
    total: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val fraction = if (total > 0) (count.toFloat() / total).coerceIn(0f, 1f) else 0f
    val progress by animateFloatAsState(fraction, label = "Ritual progress")
    val fill = completionProgressFill(fraction)
    val track = Ink.copy(alpha = .14f)
    Row(
        modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
    ) {
        Column(
            modifier = if (compact) Modifier.weight(1f, fill = false) else Modifier,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BodyCaption(label)
            CompletionCount(count, total)
        }
        Canvas(Modifier.size(if (compact) 30.dp else 34.dp)) {
            val stroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val topLeft = Offset(inset, inset)
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            if (progress < 1f) {
                drawArc(track, -90f + 360f * progress, 360f * (1f - progress), false, topLeft, arcSize, style = stroke)
            }
            if (progress > 0f) {
                drawArc(fill, -90f, 360f * progress, false, topLeft, arcSize, style = stroke)
            }
        }
    }
}

