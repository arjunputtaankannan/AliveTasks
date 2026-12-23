package com.example.alivetasks.ui.common

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.unit.dp

@Composable
internal fun Modifier.calendarSwipes(navigate: (vertical: Boolean, step: Long) -> Boolean): Modifier {
    val currentNavigate by rememberUpdatedState(navigate)
    val feedback = rememberAppHapticFeedback()
    return pointerInput(feedback) {
        val threshold = 48.dp.toPx()
        var drag = Offset.Zero
        detectDragGestures(
            onDragStart = { drag = Offset.Zero },
            onDrag = { change, delta -> change.consume(); drag += delta },
            onDragEnd = {
                val vertical = kotlin.math.abs(drag.y) >= kotlin.math.abs(drag.x)
                val distance = if (vertical) drag.y else drag.x
                if (kotlin.math.abs(distance) >= threshold && currentNavigate(vertical, if (distance < 0) 1 else -1)) feedback()
            }
        )
    }
}

