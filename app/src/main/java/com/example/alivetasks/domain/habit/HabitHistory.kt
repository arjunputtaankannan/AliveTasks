package com.example.alivetasks.domain.habit

import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.util.parseLocalDateOrNull
import java.time.LocalDate

/** Older records store only the final run of consecutive dates. */
internal fun habitHistory(habit: Habit, dates: Set<String>): Set<String> {
    val last = habit.lastCompletionDate.parseLocalDateOrNull() ?: return dates
    if (habit.streak <= 0 || habit.streak > 365_000) return dates
    return dates + (0 until habit.streak).map { last.minusDays(it.toLong()).toString() }
}

/** Today's check-in is optional until the day ends. A missed previous day breaks the run. */
internal fun currentHabitStreak(dates: Set<String>, day: LocalDate): Int {
    val latest = if (day.toString() in dates) day else day.minusDays(1)
    return generateSequence(latest) { it.minusDays(1) }
        .takeWhile { it.toString() in dates }.count()
}
