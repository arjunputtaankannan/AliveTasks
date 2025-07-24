package com.example.alivetasks

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.repository.NotionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedEntityType = MutableStateFlow(NotionRepository.ENTITY_HOME) // Default to Home
    val selectedEntityType: StateFlow<String> = _selectedEntityType.asStateFlow()

    init {
//        triggerFullSync() // Consider if you want a full sync on init
        // Optionally, load the default entity type data here or rely on UI to trigger first load
    }

    fun selectEntityType(entityType: String) {
        _selectedEntityType.value = entityType
        Log.d("MainViewModel", "Selected entity type: $entityType")
        // Optionally, trigger a sync for this specific entity type if needed upon selection,
        // or ensure data is already being observed/loaded. For now, we assume data is live.
    }

    fun triggerFullSync() {
        if (_isLoading.value) {
            Log.d("MainViewModel", "Full sync already in progress, skipping.")
            return // Prevent multiple simultaneous refreshes
        }
        viewModelScope.launch {
            _isLoading.value = true
            Log.d("MainViewModel", "Starting full sync from Notion...")
            try {
                notionRepository.fullSync()
                Log.d("MainViewModel", "Full sync from Notion successful.")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error during full sync from Notion", e) // Added missing error log for consistency
            } finally {
                _isLoading.value = false
                Log.d("MainViewModel", "Full sync process finished.")
            }
        }
    }

    fun triggerIncrementalSync(entityType: String) {
        if (_isLoading.value) {
            Log.d("MainViewModel", "Sync for $entityType already in progress, skipping.")
            return // Prevent multiple simultaneous syncs
        }
        viewModelScope.launch {
            _isLoading.value = true
            Log.d("MainViewModel", "Starting incremental sync for $entityType from Notion...")
            try {
                notionRepository.sync(entityType)
                Log.d("MainViewModel", "Incremental sync for $entityType from Notion successful.")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error during incremental sync for $entityType from Notion", e)
            } finally {
                _isLoading.value = false
                Log.d("MainViewModel", "Incremental sync process for $entityType finished.")
            }
        }
    }
}
