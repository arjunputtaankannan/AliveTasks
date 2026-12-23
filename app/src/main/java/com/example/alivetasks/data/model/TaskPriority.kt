package com.example.alivetasks.data.model

enum class TaskPriority(val label: String) {
    Essential("Essential"),
    ShouldDo("Should Do"),
    NiceToDo("Nice to Do"),
    Delegate("Delegate"),
    Eliminate("Eliminate");

    companion object {
        fun from(value: String?): TaskPriority = when (value?.trim()?.lowercase()) {
            "essential", "high", "must do", "today's essential", "today’s essential" -> Essential
            "medium", "should do" -> ShouldDo
            "low", "nice to do" -> NiceToDo
            "delegate" -> Delegate
            "eliminate" -> Eliminate
            else -> NiceToDo
        }
    }
}
