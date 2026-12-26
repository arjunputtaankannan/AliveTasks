package com.example.alivetasks.ui.theme

import com.example.alivetasks.data.model.TaskPriority

/** Shared light and dark priority colors for Compose surfaces and Android widgets. */
internal object TaskPriorityColors {
    fun essentialMarkerArgb(dark: Boolean): Int = if (dark) 0xFFF8C84C.toInt() else 0xFFB98200.toInt()

    fun argb(priority: TaskPriority, dark: Boolean): Int = when (priority) {
        TaskPriority.Essential -> if (dark) 0xFFF3A49A.toInt() else 0xFF934C45.toInt()
        TaskPriority.ShouldDo -> if (dark) 0xFFE6B182.toInt() else 0xFF895634.toInt()
        TaskPriority.NiceToDo -> if (dark) 0xFF9ABFE7.toInt() else 0xFF375E85.toInt()
        TaskPriority.Delegate -> if (dark) 0xFFC1BFB3.toInt() else 0xFF65645F.toInt()
        TaskPriority.Eliminate -> if (dark) 0xFFA8A6A3.toInt() else 0xFF393935.toInt()
    }
}
