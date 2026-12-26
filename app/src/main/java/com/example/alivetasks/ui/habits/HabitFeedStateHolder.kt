package com.example.alivetasks.ui.habits

import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.UUID
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

internal class HabitFeedStateHolder(private val repository: HabitRepository, private val scope: CoroutineScope) {
    val habits: StateFlow<List<Habit>> = repository.observeHabits()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun insertHabit(habitName: String, emoji: String? = null) {
        if (habitName.isBlank()) return
        scope.launch {
            repository.insertHabit(Habit(id = UUID.randomUUID().toString(), name = habitName, emoji = emoji))
        }
    }

    fun updateHabit(habit: Habit) {
        scope.launch {
            repository.updateHabit(habit)
        }
    }

    fun deleteHabit(habit: Habit) {
        scope.launch {
            repository.deleteHabit(habit)
        }
    }

    fun updateHabitCompletionStatus(habitId: String, isDone: Boolean) {
        scope.launch {
            repository.updateHabitCompletionStatus(habitId, isDone)
        }
    }
}
