package com.example.alivetasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.repository.NotionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val notionRepository: NotionRepository
) : ViewModel() {

    // Observe data from the repository, which gets it from the DAOs
    val goals: StateFlow<List<Goal>> = notionRepository.observeGoals()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val plans: StateFlow<List<PlanWithGoalName>> = notionRepository.observePlansWithGoalName()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val tasks: StateFlow<List<TaskWithRelatedNames>> = notionRepository.observeTasksWithRelatedNames()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
//        refreshDataFromNotion()
    }

    fun refreshDataFromNotion() {
        viewModelScope.launch {
            notionRepository.refreshDataFromNotion()
            // Consider adding error handling or loading state management here
        }
    }
}