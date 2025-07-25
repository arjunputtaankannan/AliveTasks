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
import kotlinx.coroutines.Dispatchers // Ensure this is imported
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first // Ensure this is imported
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val notionRepository: NotionRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    // TASKS: For Home Screen (Today's Tasks) and the dedicated "All Tasks" screen.
    // This flow is activated when MainScreen collects it. Room handles DB query on a background thread.
    val tasks: StateFlow<List<TaskWithRelatedNames>> = notionRepository.observeTasksWithRelatedNames()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // GOALS: For the dedicated "Goals" screen.
    // Will be proactively loaded in the background by the init block.
    val goals: StateFlow<List<Goal>> = notionRepository.observeGoals()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // PLANS: For the dedicated "Plans" screen.
    // Will be proactively loaded in the background by the init block.
    val plans: StateFlow<List<PlanWithGoalName>> = notionRepository.observePlansWithGoalName()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedEntityType = MutableStateFlow(NotionRepository.ENTITY_HOME) // Default to Home
    val selectedEntityType: StateFlow<String> = _selectedEntityType.asStateFlow()

    val themePreference: StateFlow<String> = settingsRepository.themePreferenceFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ThemePreference.SYSTEM.value
        )

    init {
        Log.d("MainViewModel", "Initializing ViewModel.")
        Log.d("MainViewModel", "Home screen (Tasks) will load when UI collects.")
        Log.d("MainViewModel", "Starting background priming of Goals and Plans data from local DB...")

        // Proactively load Goals data in the background.
        // This does NOT block the main thread or the loading of 'tasks' for the home screen.
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Log.d("MainViewModel", "Background: Priming Goals data...")
                goals.first() // Collects the first emission, triggering DB load into StateFlow's cache.
                Log.d("MainViewModel", "Background: Goals data primed.")
            } catch (e: Exception) {
                Log.w("MainViewModel", "Background: Exception while priming Goals data: ${e.message}", e)
            }
        }

        // Proactively load Plans data in the background.
        // This does NOT block the main thread or the loading of 'tasks' for the home screen.
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Log.d("MainViewModel", "Background: Priming Plans data...")
                plans.first() // Collects the first emission, triggering DB load into StateFlow's cache.
                Log.d("MainViewModel", "Background: Plans data primed.")
            } catch (e: Exception) {
                Log.w("MainViewModel", "Background: Exception while priming Plans data: ${e.message}", e)
            }
        }
        Log.d("MainViewModel", "Background priming tasks for Goals and Plans have been launched.")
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

    fun updateThemePreference(themeValue: String) {
        viewModelScope.launch {
            settingsRepository.updateThemePreference(themeValue)
        }
    }
}
