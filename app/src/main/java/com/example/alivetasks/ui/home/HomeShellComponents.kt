package com.example.alivetasks.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.alivetasks.ui.common.Accent
import com.example.alivetasks.ui.common.Ink
import com.example.alivetasks.ui.common.Paper
import com.example.alivetasks.ui.common.HomeControlRadius
import com.example.alivetasks.ui.common.appHapticClickable

@Composable
internal fun Modifier.homeBackdrop(backdrop: GraphicsLayer?, backdropCoordinates: LayoutCoordinates?): Modifier {
    if (backdrop == null) return background(Paper)
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    return onGloballyPositioned { coordinates ->
        origin = backdropCoordinates?.takeIf { it.isAttached }
            ?.localPositionOf(coordinates, androidx.compose.ui.geometry.Offset.Zero)
            ?: androidx.compose.ui.geometry.Offset.Zero
    }.drawBehind {
        clipRect { translate(-origin.x, -origin.y) { drawLayer(backdrop) } }
    }
}

@Composable
internal fun DayToolbarAction(
    label: String,
    icon: ImageVector,
    width: Dp,
    count: Int? = null,
    countColor: Color = Accent,
    pulse: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier.width(width).fillMaxHeight().clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val pulseModifier = if (pulse) {
            val scale by rememberInfiniteTransition(label = "Overdue pulse")
                .animateFloat(1f, 1.18f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "Overdue badge and icon")
            Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
        } else Modifier
        Icon(icon, if (count == null) label else "$label, $count tasks",
            tint = if (count == null) Ink else countColor, modifier = Modifier.size(19.dp).then(pulseModifier))
        if (count != null && count > 0) {
            Text(
                if (count > 99) "99+" else count.toString(),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 2.dp)
                    .then(pulseModifier).background(Paper, CircleShape).padding(horizontal = 3.dp)
                    .clearAndSetSemantics {},
                color = countColor, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1
            )
        }
    }
}
