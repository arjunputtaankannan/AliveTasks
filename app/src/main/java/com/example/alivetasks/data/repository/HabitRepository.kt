package com.example.alivetasks.data.repository

import com.example.alivetasks.data.dao.HabitDao
import com.example.alivetasks.data.model.Habit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepository @Inject constructor(
    private val habitDao: HabitDao
) : HabitFeedRepository {
    override fun observeHabits(): Flow<List<Habit>> = habitDao.getAllHabits()

    suspend fun insertHabit(habit: Habit) = withContext(Dispatchers.IO) {
        habitDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: Habit) = withContext(Dispatchers.IO) {
        habitDao.updateHabit(habit)
    }

    suspend fun deleteHabit(habit: Habit) = withContext(Dispatchers.IO) {
        habitDao.deleteHabit(habit)
    }

    suspend fun updateHabitCompletionStatus(habitId: String, isDone: Boolean) = withContext(Dispatchers.IO) {
        val habit = habitDao.getHabitByIdDirect(habitId) ?: return@withContext
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val yesterdayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(
            Calendar.getInstance().apply { add(Calendar.DATE, -1) }.time
        )

        val updatedHabit = if (isDone) {
            if (habit.lastCompletionDate == todayStr) return@withContext
            val newStreak = if (habit.lastCompletionDate == yesterdayStr) habit.streak + 1 else 1
            habit.copy(
                streak = newStreak,
                maximumStreak = maxOf(newStreak, habit.maximumStreak),
                lastCompletionDate = todayStr
            )
        } else {
            if (habit.lastCompletionDate != todayStr) return@withContext
            val newStreak = maxOf(0, habit.streak - 1)
            habit.copy(
                streak = newStreak,
                lastCompletionDate = if (newStreak > 0) yesterdayStr else null
            )
        }
        habitDao.updateHabit(updatedHabit)
    }
}
