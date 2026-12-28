package com.example.alivetasks.ui.theme

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.example.alivetasks.data.model.TaskPriority

/** Shared light and dark priority colors for Compose surfaces and Android widgets. */
internal object TaskPriorityColors {
    private val revision = mutableIntStateOf(0)

    private fun preferences(context: Context) = context.getSharedPreferences("priority_colors", Context.MODE_PRIVATE)

    fun customColor(context: Context, priority: TaskPriority): String? {
        revision.intValue // Refresh Compose callers after a settings edit.
        return preferences(context).getString(priority.name, null)
    }

    fun set(context: Context, priority: TaskPriority, hex: String?) {
        preferences(context).edit().putString(priority.name, hex).apply()
        revision.intValue++
    }

    fun reset(context: Context) {
        preferences(context).edit().clear().apply()
        revision.intValue++
    }

    fun argb(context: Context, priority: TaskPriority, dark: Boolean): Int {
        val hex = customColor(context, priority) ?: return argb(priority, dark)
        val custom = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
            ?: return argb(priority, dark)
        val background = (if (dark) DarkBackground else LightBackground).luminance()
        val ink = if (dark) Color.White else Color.Black
        return (0..10).asSequence().map { lerp(custom, ink, it / 10f) }.firstOrNull {
            val luminance = it.luminance()
            (maxOf(luminance, background) + .05f) / (minOf(luminance, background) + .05f) >= 4.5f
        }?.toArgb() ?: ink.toArgb()
    }

    fun essentialMarkerArgb(dark: Boolean): Int = if (dark) 0xFFF8C84C.toInt() else 0xFFB98200.toInt()

    fun argb(priority: TaskPriority, dark: Boolean): Int = when (priority) {
        TaskPriority.Essential -> essentialMarkerArgb(dark)
        TaskPriority.ShouldDo -> if (dark) 0xFFE6B182.toInt() else 0xFF895634.toInt()
        TaskPriority.NiceToDo -> if (dark) 0xFF9ABFE7.toInt() else 0xFF375E85.toInt()
        TaskPriority.Delegate -> if (dark) 0xFFC1BFB3.toInt() else 0xFF65645F.toInt()
        TaskPriority.Eliminate -> if (dark) 0xFFA8A6A3.toInt() else 0xFF393935.toInt()
    }
}
