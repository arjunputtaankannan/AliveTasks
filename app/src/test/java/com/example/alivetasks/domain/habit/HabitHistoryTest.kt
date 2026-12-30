package com.example.alivetasks.domain.habit

import com.example.alivetasks.data.model.Habit
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HabitHistoryTest {
    private val day = LocalDate.of(2024, 3, 1)

    @Test fun streakExpiresAfterMissingYesterday() {
        val dates = setOf("2024-02-27", "2024-02-28", "2024-02-29")
        assertEquals(3, currentHabitStreak(dates, day))
        assertEquals(0, currentHabitStreak(dates, day.plusDays(1)))
        assertEquals(1, currentHabitStreak(dates + "2024-03-02", day.plusDays(1)))
    }

    @Test fun legacyRunPreservesOlderHistoryAndHandlesLeapDay() {
        val habit = Habit(name = "Read", streak = 3, lastCompletionDate = day.toString())
        val dates = habitHistory(habit, setOf("2024-01-01"))
        assertEquals(setOf("2024-01-01", "2024-02-28", "2024-02-29", "2024-03-01"), dates)
        assertEquals(3, currentHabitStreak(dates, day))
    }
}
