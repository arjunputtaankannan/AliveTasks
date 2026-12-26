package com.example.alivetasks.ui.quotes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*

@Composable
internal fun CollectionSwipeRow(
    itemType: String,
    swiped: Boolean,
    onSwipe: (Boolean) -> Unit,
    edit: () -> Unit,
    delete: () -> Unit,
    content: @Composable () -> Unit
) {
    val radius = RoundedCornerShape(16.dp)
    val revealDistance = with(LocalDensity.current) { 128.dp.toPx() }
    var drag by remember { mutableStateOf<Float?>(null) }
    val target = drag ?: if (swiped) revealDistance else 0f
    val offset by animateFloatAsState(
        targetValue = target,
        animationSpec = if (drag == null) tween(150) else androidx.compose.animation.core.snap(),
        label = "$itemType actions"
    )
    val gesture = Modifier.pointerInput(swiped) {
        detectHorizontalDragGestures(
            onDragStart = { drag = if (swiped) revealDistance else 0f },
            onDragCancel = { drag = null },
            onDragEnd = {
                onSwipe((drag ?: 0f) > revealDistance * if (swiped) .67f else .33f)
                drag = null
            }
        ) { change, delta ->
            change.consume()
            drag = ((drag ?: 0f) - delta).coerceIn(0f, revealDistance)
        }
    }.semantics {
        customActions = listOf(
            CustomAccessibilityAction("Edit $itemType") { edit(); true },
            CustomAccessibilityAction("Delete $itemType") { delete(); true }
        )
    }
    Box(Modifier.fillMaxWidth().clip(radius).then(gesture)) {
        if (offset > 0f) Row(
            Modifier.matchParentSize().offset { IntOffset((revealDistance - offset).toInt(), 0) },
            horizontalArrangement = Arrangement.End
        ) {
            listOf(
                Triple("Edit", Icons.Outlined.Edit, Ink) to edit,
                Triple("Delete", Icons.Outlined.DeleteOutline, RailRed) to delete
            ).forEach { (action, callback) ->
                Column(Modifier.width(64.dp).fillMaxHeight().background(action.third.copy(alpha = .12f))
                    .appHapticClickable(enabled = swiped, onClick = callback),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(action.second, null, Modifier.size(18.dp), tint = action.third)
                    Text(action.first, color = action.third, fontFamily = ManropeFamily, fontSize = 11.sp)
                }
            }
        }
        ThreadGlassPanel(16.dp, modifier = Modifier.fillMaxWidth()
            .offset { IntOffset(-offset.toInt(), 0) }.clip(radius), horizontalEdgeHighlights = true) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) { content() }
        }
    }
}
