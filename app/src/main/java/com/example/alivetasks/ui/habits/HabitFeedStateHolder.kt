package com.example.alivetasks.ui.habits

import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.repository.HabitFeedRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

internal class HabitFeedStateHolder(repository: HabitFeedRepository, scope: CoroutineScope) {
    val habits: StateFlow<List<Habit>> = repository.observeHabits()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())
}
