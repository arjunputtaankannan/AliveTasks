package com.example.alivetasks.data.model

enum class TaskPriority(val label: String, val lightColor: Int, val darkColor: Int) {
    Essential("Today’s Essential", 0xFF934C45.toInt(), 0xFFF3A49A.toInt()),
    ShouldDo("Should Do", 0xFF895634.toInt(), 0xFFE6B182.toInt()),
    NiceToDo("Nice to Do", 0xFF375E85.toInt(), 0xFF9ABFE7.toInt()),
    Delegate("Delegate", 0xFF65645F.toInt(), 0xFFC1BFB3.toInt()),
    Eliminate("Eliminate", 0xFF393935.toInt(), 0xFFA8A6A3.toInt()),
    None(Task.NO_PRIORITY, 0xFF596B7D.toInt(), 0xFFA7B8C9.toInt());

    companion object {
        fun from(value: String?): TaskPriority = when (value?.trim()?.lowercase()) {
            "high", "must do", "today's essential", "today’s essential" -> Essential
            "medium", "should do" -> ShouldDo
            "low", "nice to do" -> NiceToDo
            "delegate" -> Delegate
            "eliminate" -> Eliminate
            else -> None
        }
    }
}
