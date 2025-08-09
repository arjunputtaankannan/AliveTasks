package com.example.alivetasks

import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.repository.NotionRepository
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import com.example.alivetasks.DateUtils
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class GroupByOption {
    NONE, DATE, PLAN, STATUS, PRIORITY
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val notionRepository: NotionRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSyncingGoals = mutableStateOf(false)
    val isSyncingGoals: State<Boolean> = _isSyncingGoals

    private val _isSyncingTasks = mutableStateOf(false)
    val isSyncingTasks: State<Boolean> = _isSyncingTasks

    private val _isSyncingPlans = mutableStateOf(false)
    val isSyncingPlans: State<Boolean> = _isSyncingPlans

    private val _selectedEntityType = MutableStateFlow(NotionRepository.ENTITY_HOME)
    val selectedEntityType: StateFlow<String> = _selectedEntityType.asStateFlow()

    private val currentDateFlow = MutableStateFlow(LocalDate.now().toString())

    val tasksDue: StateFlow<List<TaskWithRelatedNames>> = currentDateFlow.flatMapLatest { date ->
        notionRepository.observeTasksDueWithRelatedNames(date)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val todayTasks: StateFlow<List<TaskWithRelatedNames>> = currentDateFlow.flatMapLatest { date ->
        notionRepository.observeTodayTasksWithRelatedNames(date)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val upcomingTasks: StateFlow<List<TaskWithRelatedNames>> = currentDateFlow.flatMapLatest { date ->
        notionRepository.observeUpcomingTasksWithRelatedNames(date)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _allTasks: StateFlow<List<TaskWithRelatedNames>> = notionRepository.observeTasksWithRelatedNames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val goals: StateFlow<List<Goal>> = notionRepository.observeGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val plans: StateFlow<List<PlanWithGoalName>> = notionRepository.observePlansWithGoalName()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val themePreference: StateFlow<String> = settingsRepository.themePreferenceFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ThemePreference.SYSTEM.value
        )

    val lastSyncTime: StateFlow<Long?> = settingsRepository.lastSyncTimeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    private val _filterStartDate = MutableStateFlow<Long?>(null)
    val filterStartDate: StateFlow<Long?> = _filterStartDate.asStateFlow()

    private val _filterEndDate = MutableStateFlow<Long?>(null)
    val filterEndDate: StateFlow<Long?> = _filterEndDate.asStateFlow()

    private val _filterStatus = MutableStateFlow<String?>(null)
    val filterStatus: StateFlow<String?> = _filterStatus.asStateFlow()

    private val _filterPriority = MutableStateFlow<String?>(null)
    val filterPriority: StateFlow<String?> = _filterPriority.asStateFlow()

    private val _filterPlanId = MutableStateFlow<String?>(null)
    val filterPlanId: StateFlow<String?> = _filterPlanId.asStateFlow()

    private val _groupByOption = MutableStateFlow(GroupByOption.NONE)
    val groupByOption: StateFlow<GroupByOption> = _groupByOption.asStateFlow()

    val groupedAndFilteredTasks: StateFlow<Map<String, List<TaskWithRelatedNames>>> = combine(
        _allTasks, _filterStartDate, _filterEndDate, _filterStatus, _filterPriority, _filterPlanId, _groupByOption
    ) { flows ->
        @Suppress("UNCHECKED_CAST")
        val tasks = flows[0] as List<TaskWithRelatedNames>
        @Suppress("UNCHECKED_CAST")
        val startDate = flows[1] as Long?
        @Suppress("UNCHECKED_CAST")
        val endDate = flows[2] as Long?
        @Suppress("UNCHECKED_CAST")
        val status = flows[3] as String?
        @Suppress("UNCHECKED_CAST")
        val priority = flows[4] as String?
        @Suppress("UNCHECKED_CAST")
        val planId = flows[5] as String?
        @Suppress("UNCHECKED_CAST")
        val groupBy = flows[6] as GroupByOption

        val filtered = tasks.filter { taskWithNames ->
            val task = taskWithNames.task
            val taskStartDateMillis = DateUtils.parseUTCStringToMillis(task.dueStartDate)
            val taskEndDateMillis = DateUtils.parseUTCStringToMillis(task.dueEndDate)

            val matchesDate = when {
                startDate != null && endDate != null ->
                    (taskStartDateMillis != null && taskStartDateMillis >= startDate && taskStartDateMillis <= endDate) ||
                            (taskEndDateMillis != null && taskEndDateMillis >= startDate && taskEndDateMillis <= endDate) ||
                            (taskStartDateMillis != null && taskEndDateMillis != null && taskStartDateMillis < startDate && taskEndDateMillis > endDate)
                startDate != null -> (taskStartDateMillis != null && taskStartDateMillis >= startDate) || (taskEndDateMillis != null && taskEndDateMillis >= startDate)
                endDate != null -> (taskStartDateMillis != null && taskStartDateMillis <= endDate) || (taskEndDateMillis != null && taskEndDateMillis <= endDate)
                else -> true
            }
            val matchesStatus = status == null || task.status == status
            val matchesPriority = priority == null || task.priority == priority
            val matchesPlan = planId == null || task.planId == planId
            matchesDate && matchesStatus && matchesPriority && matchesPlan
        }

        when (groupBy) {
            GroupByOption.NONE -> mapOf("All Tasks" to filtered.sortedByDescending { DateUtils.parseUTCStringToMillis(it.task.dueStartDate ?: it.task.createdTime) })
            GroupByOption.DATE -> filtered.groupBy { DateUtils.formatMillisToDisplayDate(DateUtils.parseUTCStringToMillis(it.task.dueStartDate)) }
                .mapValues { entry -> entry.value.sortedByDescending { DateUtils.parseUTCStringToMillis(it.task.dueStartDate ?: it.task.createdTime) }}
                .toSortedMap(compareByDescending { displayDateKey ->
                    if (displayDateKey == "Not set") {
                        Long.MAX_VALUE
                    } else {
                        val parser = SimpleDateFormat("MMM dd, yyyy", Locale.US).apply {
                            timeZone = TimeZone.getDefault()
                        }
                        try {
                            parser.parse(displayDateKey)?.time ?: Long.MIN_VALUE
                        } catch (e: ParseException) {
                            Log.e("MainViewModel", "Error parsing display date key for sorting: $displayDateKey", e)
                            Long.MIN_VALUE
                        }
                    }
                })
            GroupByOption.PLAN -> filtered.groupBy { it.planName ?: "No Plan" }
                 .mapValues { entry -> entry.value.sortedByDescending { DateUtils.parseUTCStringToMillis(it.task.dueStartDate ?: it.task.createdTime) }}
                 .toSortedMap()
            GroupByOption.STATUS -> filtered.groupBy { it.task.status ?: "No Status" }
                 .mapValues { entry -> entry.value.sortedByDescending { DateUtils.parseUTCStringToMillis(it.task.dueStartDate ?: it.task.createdTime) }}
                 .toSortedMap()
            GroupByOption.PRIORITY -> filtered.groupBy { it.task.priority ?: "No Priority" }
                 .mapValues { entry -> entry.value.sortedByDescending { DateUtils.parseUTCStringToMillis(it.task.dueStartDate ?: it.task.createdTime) }}
                 .toSortedMap()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())


    fun loadInitialData() {
        viewModelScope.launch {
            currentDateFlow.value = LocalDate.now().toString()
        }
    }

    fun selectEntityType(entityType: String) {
        _selectedEntityType.value = entityType
    }

    fun setFilterDateRange(startDateMillis: Long?, endDateMillis: Long?) {
        _filterStartDate.value = startDateMillis
        _filterEndDate.value = endDateMillis
    }

    fun setFilterStatus(status: String?) {
        _filterStatus.value = status
    }

    fun setFilterPriority(priority: String?) {
        _filterPriority.value = priority
    }

    fun setFilterPlanId(planId: String?) {
        _filterPlanId.value = planId
    }

    fun clearTaskFilters() {
        _filterStartDate.value = null
        _filterEndDate.value = null
        _filterStatus.value = null
        _filterPriority.value = null
        _filterPlanId.value = null
        _groupByOption.value = GroupByOption.NONE
    }

    fun setGroupByOption(option: GroupByOption) {
        _groupByOption.value = option
    }

    private suspend fun executeOperation(operationName: String, action: suspend () -> Unit) {
        Log.d("MainViewModel", "Executing $operationName...")
        try {
            action()
            Log.d("MainViewModel", "$operationName execution successful.")
        } catch (e: Exception) {
            Log.e("MainViewModel", "Error executing $operationName", e)
        }
    }

    fun triggerFullSync() {
        val operationDescription = "Full sync"
        viewModelScope.launch {
            if (_isLoading.value) {
                Log.d("MainViewModel", "$operationDescription operation skipped, another operation in progress.")
                return@launch
            }
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.fullSync()
                }
                settingsRepository.updateLastSyncTime(System.currentTimeMillis())
            } finally {
                _isLoading.value = false
                Log.d("MainViewModel", "$operationDescription operation finished.")
            }
        }
    }

    fun triggerFullSyncGoals() {
        val operationDescription = "Full sync for Goals"
        viewModelScope.launch {
            if (_isSyncingGoals.value || _isLoading.value) {
                Log.d("MainViewModel", "$operationDescription operation skipped, another operation in progress.")
                return@launch
            }
            _isSyncingGoals.value = true
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.fullSyncGoals()
                }
                settingsRepository.updateLastSyncTime(System.currentTimeMillis())
            } finally {
                _isLoading.value = false
                _isSyncingGoals.value = false
                Log.d("MainViewModel", "$operationDescription operation finished.")
            }
        }
    }

    fun triggerFullSyncPlans() {
        val operationDescription = "Full sync for Plans"
        viewModelScope.launch {
            if (_isSyncingPlans.value || _isLoading.value) {
                Log.d("MainViewModel", "$operationDescription operation skipped, another operation in progress.")
                return@launch
            }
            _isSyncingPlans.value = true
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.fullSyncPlans()
                }
                settingsRepository.updateLastSyncTime(System.currentTimeMillis())
            } finally {
                _isLoading.value = false
                _isSyncingPlans.value = false
                Log.d("MainViewModel", "$operationDescription operation finished.")
            }
        }
    }

    fun triggerFullSyncTasks() {
        val operationDescription = "Full sync for Tasks"
        viewModelScope.launch {
            if (_isSyncingTasks.value || _isLoading.value) {
                Log.d("MainViewModel", "$operationDescription operation skipped, another operation in progress.")
                return@launch
            }
            _isSyncingTasks.value = true
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.fullSyncTasks()
                }
                settingsRepository.updateLastSyncTime(System.currentTimeMillis())
            } finally {
                _isLoading.value = false
                _isSyncingTasks.value = false
                Log.d("MainViewModel", "$operationDescription operation finished.")
            }
        }
    }

    fun triggerIncrementalSyncTasks() {
        val operationDescription = "Incremental sync for Tasks"
        viewModelScope.launch {
            if (_isSyncingTasks.value || _isLoading.value) {
                Log.d("MainViewModel", "$operationDescription operation skipped, another operation in progress.")
                return@launch
            }
            _isSyncingTasks.value = true
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.incrementalSyncTasks()
                }
                settingsRepository.updateLastSyncTime(System.currentTimeMillis())
            } finally {
                _isLoading.value = false
                _isSyncingTasks.value = false
                Log.d("MainViewModel", "$operationDescription operation finished.")
            }
        }
    }

    fun updateThemePreference(themeValue: String) {
        viewModelScope.launch {
            settingsRepository.updateThemePreference(themeValue)
        }
    }

    fun updateTaskStatus(taskId: String, isDone: Boolean) {
        val operationDescription = "Update task status for $taskId"
        viewModelScope.launch {
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            val newStatus = if (isDone) "Done" else "In progress"
            executeOperation(operationDescription) {
                 notionRepository.updateTaskStatus(taskId, newStatus)
            }
            Log.d("MainViewModel", "$operationDescription operation finished.")
        }
    }

    fun createTask(name: String, description: String?, startDate: String?, endDate: String?, planId: String?, priority: String?) {
        val operationDescription = "Create task '$name'"
        viewModelScope.launch {
            if (_isLoading.value) {
                Log.d("MainViewModel", "$operationDescription operation skipped, another operation in progress.")
                return@launch
            }
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.createTask(name, description, startDate, endDate, planId, "Not started", priority)
                }
            } finally {
                _isLoading.value = false
                Log.d("MainViewModel", "$operationDescription operation finished.")
            }
        }
    }

    fun updateTask(taskToUpdate: Task, newName: String, newDescription: String?, newStartDate: String?, newEndDate: String?, newPlanId: String?, newPriority: String?) {
        val operationDescription = "Update task '${taskToUpdate.id}'"
        viewModelScope.launch {
            if (_isLoading.value) {
                Log.d("MainViewModel", "$operationDescription operation skipped, another operation in progress.")
                return@launch
            }
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    val status = taskToUpdate.status ?: "Not started"
                    notionRepository.updateTask(taskId = taskToUpdate.id, name = newName, description = newDescription, startDate = newStartDate, endDate = newEndDate, planId = newPlanId, statusValue = status, priorityValue = newPriority)
                }
            } finally {
                _isLoading.value = false
                Log.d("MainViewModel", "$operationDescription operation finished.")
            }
        }
    }

    fun deleteTask(taskId: String) {
        val operationDescription = "Delete task '$taskId'"
        viewModelScope.launch {
            if (_isLoading.value) {
                Log.d("MainViewModel", "$operationDescription operation skipped, another operation in progress.")
                return@launch
            }
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.deleteTask(taskId)
                }
            } finally {
                _isLoading.value = false
                Log.d("MainViewModel", "$operationDescription operation finished.")
            }
        }
    }


}
