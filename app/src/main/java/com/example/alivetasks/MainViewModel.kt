package com.example.alivetasks

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.repository.NotionRepository
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val notionRepository: NotionRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _todayTasks = MutableStateFlow<List<TaskWithRelatedNames>?>(null)
    val todayTasks: StateFlow<List<TaskWithRelatedNames>?> = _todayTasks.asStateFlow()

    private val _tasks = MutableStateFlow<List<TaskWithRelatedNames>?>(null)
    val tasks: StateFlow<List<TaskWithRelatedNames>?> = _tasks.asStateFlow()

    private val _goals = MutableStateFlow<List<Goal>?>(null)
    val goals: StateFlow<List<Goal>?> = _goals.asStateFlow()

    private val _plans = MutableStateFlow<List<PlanWithGoalName>?>(null)
    val plans: StateFlow<List<PlanWithGoalName>?> = _plans.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedEntityType = MutableStateFlow(NotionRepository.ENTITY_HOME)
    val selectedEntityType: StateFlow<String> = _selectedEntityType.asStateFlow()

    val themePreference: StateFlow<String> = settingsRepository.themePreferenceFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ThemePreference.SYSTEM.value
        )

    fun loadInitialData() {
        viewModelScope.launch {
            val today = LocalDate.now().toString()
            val deferredTodayTasks = async { notionRepository.observeTodayTasksWithRelatedNames(today).firstOrNull() }
            val deferredTasks = async { notionRepository.observeTasksWithRelatedNames().firstOrNull() }
            val deferredGoals = async { notionRepository.observeGoals().firstOrNull() }
            val deferredPlans = async { notionRepository.observePlansWithGoalName().firstOrNull() }

            _todayTasks.value = deferredTodayTasks.await()
            _tasks.value = deferredTasks.await()
            _goals.value = deferredGoals.await()
            _plans.value = deferredPlans.await()

            // Optional: Kick off background sync
            triggerFullSync()
        }
    }
    fun selectEntityType(entityType: String) {
        _selectedEntityType.value = entityType
        Log.d("MainViewModel", "Selected entity type: $entityType")
    }
    private fun performSyncOperation(operationName: String, syncAction: suspend () -> Unit) {
        if (_isLoading.value) {
            Log.d("MainViewModel", "$operationName already in progress, skipping.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationName from Notion...")
            try {
                syncAction()
                Log.d("MainViewModel", "$operationName from Notion successful.")
                refreshCachedData() // refresh flows from Room
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error during $operationName from Notion", e)
            } finally {
                _isLoading.value = false
                Log.d("MainViewModel", "$operationName process finished.")
            }
        }
    }
    fun triggerFullSync() {
        performSyncOperation("Full sync") {
            notionRepository.fullSync()
        }
    }
    fun triggerIncrementalSync(entityType: String) {
        performSyncOperation("Incremental sync for $entityType") {
            notionRepository.sync(entityType)
        }
    }
    private suspend fun refreshCachedData() {
        val today = LocalDate.now().toString()
        val deferredTodayTasks = viewModelScope.async { notionRepository.observeTodayTasksWithRelatedNames(today).firstOrNull() }
        val deferredTasks = viewModelScope.async { notionRepository.observeTasksWithRelatedNames().firstOrNull() }
        val deferredGoals = viewModelScope.async { notionRepository.observeGoals().firstOrNull() }
        val deferredPlans = viewModelScope.async { notionRepository.observePlansWithGoalName().firstOrNull() }

        // Await all and assign
        val results = awaitAll(deferredTodayTasks, deferredTasks, deferredGoals, deferredPlans)
        _todayTasks.value = results[0] as? List<TaskWithRelatedNames>
        _tasks.value = results[1] as? List<TaskWithRelatedNames>
        _goals.value = results[2] as? List<Goal>
        _plans.value = results[3] as? List<PlanWithGoalName>
    }
    fun updateThemePreference(themeValue: String) {
        viewModelScope.launch {
            settingsRepository.updateThemePreference(themeValue)
        }
    }
}
