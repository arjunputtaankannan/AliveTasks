package com.example.alivetasks.ui.home

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.example.alivetasks.ui.common.rememberAppHapticFeedback

@Composable
internal fun Modifier.dayThreadSwipes(onStep: (Long) -> Unit): Modifier {
    val step by rememberUpdatedState(onStep)
    val feedback by rememberUpdatedState(rememberAppHapticFeedback())
    return pointerInput(Unit) {
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f },
            onHorizontalDrag = { _, delta -> distance += delta },
            onDragEnd = {
                if (kotlin.math.abs(distance) >= 48.dp.toPx()) {
                    step(if (distance < 0) 1L else -1L)
                    feedback()
                }
            }
        )
    }
}
