package com.example.alivetasks

import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Habit // Added Habit import
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.repository.NotionRepository
import com.example.alivetasks.data.notion.service.NotionDatabaseListItem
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
import java.util.UUID // Added UUID import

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

    val tasksNoDueDate: StateFlow<List<TaskWithRelatedNames>> = notionRepository.observeTasksNoDueDateWithRelatedNames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _allTasks: StateFlow<List<TaskWithRelatedNames>> = notionRepository.observeTasksWithRelatedNames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val goals: StateFlow<List<Goal>> = notionRepository.observeGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val plans: StateFlow<List<PlanWithGoalName>> = notionRepository.observePlansWithGoalName()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Added Habits StateFlow
    val habits: StateFlow<List<Habit>> = notionRepository.observeHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val themePreference: StateFlow<String> = settingsRepository.themePreferenceFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ThemePreference.SYSTEM.value
        )

    val lastSyncTime: StateFlow<Long?> = settingsRepository.lastSettingsFullSyncTimeFlow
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

    private val _notionApiToken = MutableStateFlow(notionRepository.getNotionApiToken())
    val notionApiToken: StateFlow<String?> = _notionApiToken.asStateFlow()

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

    private val _isNotionTokenAvailable = MutableStateFlow(notionRepository.isTokenAvailable())
    val isNotionTokenAvailable: StateFlow<Boolean> = _isNotionTokenAvailable.asStateFlow()

    private val _availableDatabases = MutableStateFlow<List<NotionDatabaseListItem>>(emptyList())
    val availableDatabases: StateFlow<List<NotionDatabaseListItem>> = _availableDatabases.asStateFlow()

    val goalsDatabaseId: StateFlow<String?> = notionRepository.goalsDatabaseId
    val plansDatabaseId: StateFlow<String?> = notionRepository.plansDatabaseId
    val tasksDatabaseId: StateFlow<String?> = notionRepository.tasksDatabaseId

    private val _areAllDatabasesConfigured = MutableStateFlow(notionRepository.areAllDatabasesConfigured())
    val areAllDatabasesConfigured: StateFlow<Boolean> = _areAllDatabasesConfigured.asStateFlow()


    init {
        _notionApiToken.value = notionRepository.getNotionApiToken()
        _isNotionTokenAvailable.value = notionRepository.isTokenAvailable()
        viewModelScope.launch {
            notionRepository.goalsDatabaseId.collect { _areAllDatabasesConfigured.value = notionRepository.areAllDatabasesConfigured() }
        }
        viewModelScope.launch {
            notionRepository.plansDatabaseId.collect { _areAllDatabasesConfigured.value = notionRepository.areAllDatabasesConfigured() }
        }
        viewModelScope.launch {
            notionRepository.tasksDatabaseId.collect { _areAllDatabasesConfigured.value = notionRepository.areAllDatabasesConfigured() }
        }
        viewModelScope.launch {
            settingsRepository.filterStartDateFlow.collect { _filterStartDate.value = it }
        }
        viewModelScope.launch {
            settingsRepository.filterEndDateFlow.collect { _filterEndDate.value = it }
        }
        viewModelScope.launch {
            settingsRepository.filterStatusFlow.collect { _filterStatus.value = it }
        }
        viewModelScope.launch {
            settingsRepository.filterPriorityFlow.collect { _filterPriority.value = it }
        }
        viewModelScope.launch {
            settingsRepository.filterPlanIdFlow.collect { _filterPlanId.value = it }
        }
        viewModelScope.launch {
            settingsRepository.groupByOptionFlow.collect { groupByOptionString ->
                _groupByOption.value = groupByOptionString?.let { GroupByOption.valueOf(it) } ?: GroupByOption.NONE
            }
        }
    }

    fun loadInitialData() {
        viewModelScope.launch {
            currentDateFlow.value = LocalDate.now().toString() // Ensure this is the format expected by your date utils
            _notionApiToken.value = notionRepository.getNotionApiToken()
            _isNotionTokenAvailable.value = notionRepository.isTokenAvailable()
            _areAllDatabasesConfigured.value = notionRepository.areAllDatabasesConfigured()
            if (_isNotionTokenAvailable.value) {
                fetchAvailableDatabases()
            }
        }
    }

    fun selectEntityType(entityType: String) {
        _selectedEntityType.value = entityType
    }

    fun setNotionApiToken(token: String?) {
        val oldToken = _notionApiToken.value
        notionRepository.setNotionApiToken(token)
        _notionApiToken.value = notionRepository.getNotionApiToken()
        _isNotionTokenAvailable.value = notionRepository.isTokenAvailable()
        _areAllDatabasesConfigured.value = notionRepository.areAllDatabasesConfigured()

        viewModelScope.launch { 
            if (_notionApiToken.value != null && _notionApiToken.value != oldToken) {
                fetchAvailableDatabases() 
            } else if (_notionApiToken.value == null && oldToken != null) { 
                _isLoading.value = true
                _availableDatabases.value = emptyList()
                settingsRepository.clearLastSettingsFullSyncTime()
                settingsRepository.clearAllTaskFiltersAndGroupBy()
                _isLoading.value = false
            }
        }
    }

    fun fetchAvailableDatabases() {
        viewModelScope.launch {
            if (!_isNotionTokenAvailable.value) {
                _availableDatabases.value = emptyList()
                return@launch
            }
            _isLoading.value = true
            try {
                val response = notionRepository.listDatabases()
                if (response.isSuccessful) {
                    _availableDatabases.value = response.body()?.results ?: emptyList()
                } else {
                    _availableDatabases.value = emptyList()
                    val errorBody = response.errorBody()?.string()
                    Log.e("MainViewModel", "Error fetching databases: ${response.code()} - ${response.message()} - Error Body: $errorBody")
                }
            } catch (e: Exception) {
                _availableDatabases.value = emptyList()
                Log.e("MainViewModel", "Exception fetching databases", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun setGoalsDatabase(id: String?) {
        notionRepository.setGoalsDatabaseId(id)
        _areAllDatabasesConfigured.value = notionRepository.areAllDatabasesConfigured()
    }

    fun setPlansDatabase(id: String?) {
        notionRepository.setPlansDatabaseId(id)
        _areAllDatabasesConfigured.value = notionRepository.areAllDatabasesConfigured()
    }

    fun setTasksDatabase(id: String?) {
        notionRepository.setTasksDatabaseId(id)
        _areAllDatabasesConfigured.value = notionRepository.areAllDatabasesConfigured()
    }

    fun setFilterDateRange(startDateMillis: Long?, endDateMillis: Long?) {
        _filterStartDate.value = startDateMillis
        _filterEndDate.value = endDateMillis
        viewModelScope.launch {
            settingsRepository.updateFilterStartDate(startDateMillis)
            settingsRepository.updateFilterEndDate(endDateMillis)
        }
    }

    fun setFilterStatus(status: String?) {
        _filterStatus.value = status
        viewModelScope.launch {
            settingsRepository.updateFilterStatus(status)
        }
    }

    fun setFilterPriority(priority: String?) {
        _filterPriority.value = priority
        viewModelScope.launch {
            settingsRepository.updateFilterPriority(priority)
        }
    }

    fun setFilterPlanId(planId: String?) {
        _filterPlanId.value = planId
        viewModelScope.launch {
            settingsRepository.updateFilterPlanId(planId)
        }
    }

    fun clearTaskFilters() {
        _filterStartDate.value = null
        _filterEndDate.value = null
        _filterStatus.value = null
        _filterPriority.value = null
        _filterPlanId.value = null
        _groupByOption.value = GroupByOption.NONE
        viewModelScope.launch {
            settingsRepository.clearAllTaskFiltersAndGroupBy()
        }
    }

    fun setGroupByOption(option: GroupByOption) {
        _groupByOption.value = option
        viewModelScope.launch {
            settingsRepository.updateGroupByOption(option.name)
        }
    }

    private suspend fun executeOperation(operationName: String, action: suspend () -> Unit) {
        // For Notion specific operations, keep the checks
        if (operationName.contains("Notion", ignoreCase = true) || 
            operationName.startsWith("Full sync") || 
            operationName.startsWith("Incremental sync") ||
            operationName.contains("task", ignoreCase = true)) { // Assuming task operations are Notion related
            if (!_isNotionTokenAvailable.value) {
                Log.w("MainViewModel", "Skipping $operationName: Notion API Token not available.")
                // Potentially show a user-facing error or guidance
                return
            }
            if (operationName != "Update task status" && // Status update can happen without full DB config for optimistic update
                !operationName.startsWith("Create task") && // Create task might also be attempted optimistically or with specific checks
                !operationName.startsWith("Update task") &&
                !operationName.startsWith("Delete task") &&
                !_areAllDatabasesConfigured.value) {
                Log.w("MainViewModel", "Skipping $operationName: Databases not configured.")
                // Potentially show a user-facing error or guidance
                return
            }
        }
        Log.d("MainViewModel", "Executing $operationName...")
        try {
            action()
            Log.d("MainViewModel", "$operationName execution successful.")
        } catch (e: Exception) {
            Log.e("MainViewModel", "Error executing $operationName", e)
            // Potentially show a user-facing error or guidance based on exception type
        }
    }

    fun triggerFullSync() {
        val operationDescription = "Full sync"
        viewModelScope.launch {
            if (_isLoading.value) {
                Log.d("MainViewModel", "$operationDescription operation skipped, another operation in progress.")
                return@launch
            }
            if (!_isNotionTokenAvailable.value || !_areAllDatabasesConfigured.value) {
                 Log.w("MainViewModel", "$operationDescription operation skipped: Notion API Token not available or databases not configured.")
                return@launch
            }
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.fullSync()
                }
                settingsRepository.updateLastSettingsFullSyncTime(System.currentTimeMillis())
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
             if (!_isNotionTokenAvailable.value || notionRepository.goalsDatabaseId.value.isNullOrBlank()) {
                 Log.w("MainViewModel", "$operationDescription operation skipped: Notion API Token not available or Goals DB not configured.")
                return@launch
            }
            _isSyncingGoals.value = true
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.fullSyncGoals()
                }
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
            if (!_isNotionTokenAvailable.value || notionRepository.plansDatabaseId.value.isNullOrBlank()) {
                 Log.w("MainViewModel", "$operationDescription operation skipped: Notion API Token not available or Plans DB not configured.")
                return@launch
            }
            _isSyncingPlans.value = true
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.fullSyncPlans()
                }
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
             if (!_isNotionTokenAvailable.value || notionRepository.tasksDatabaseId.value.isNullOrBlank()) {
                 Log.w("MainViewModel", "$operationDescription operation skipped: Notion API Token not available or Tasks DB not configured.")
                return@launch
            }
            _isSyncingTasks.value = true
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.fullSyncTasks()
                }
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
             if (!_isNotionTokenAvailable.value || notionRepository.tasksDatabaseId.value.isNullOrBlank()) {
                 Log.w("MainViewModel", "$operationDescription operation skipped: Notion API Token not available or Tasks DB not configured.")
                return@launch
            }
            _isSyncingTasks.value = true
            _isLoading.value = true
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            try {
                executeOperation(operationDescription) {
                    notionRepository.incrementalSyncTasks()
                }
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
             // Specific check for create task
            if (!_isNotionTokenAvailable.value || notionRepository.tasksDatabaseId.value.isNullOrBlank()) {
                 Log.w("MainViewModel", "$operationDescription operation skipped: Notion API Token not available or Tasks DB not configured.")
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
            if (!_isNotionTokenAvailable.value || notionRepository.tasksDatabaseId.value.isNullOrBlank()) {
                 Log.w("MainViewModel", "$operationDescription operation skipped: Notion API Token not available or Tasks DB not configured.")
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
            if (!_isNotionTokenAvailable.value || notionRepository.tasksDatabaseId.value.isNullOrBlank()) {
                 Log.w("MainViewModel", "$operationDescription operation skipped: Notion API Token not available or Tasks DB not configured.")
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

    // Habit specific methods
    fun insertHabit(habitName: String) {
        if (habitName.isBlank()) {
            Log.w("MainViewModel", "Skipping insertHabit: Habit name is blank.")
            return
        }
        val operationDescription = "Insert habit '$habitName'"
        viewModelScope.launch {
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            val newHabit = Habit(id = UUID.randomUUID().toString(), name = habitName)
            executeOperation(operationDescription) { // Removed Notion checks for local op
                notionRepository.insertHabit(newHabit)
            }
            Log.d("MainViewModel", "$operationDescription operation finished.")
        }
    }

    fun updateHabit(habit: Habit) {
        val operationDescription = "Update habit '${habit.name}' (ID: ${habit.id})"
        viewModelScope.launch {
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            executeOperation(operationDescription) { // Removed Notion checks for local op
                notionRepository.updateHabit(habit)
            }
            Log.d("MainViewModel", "$operationDescription operation finished.")
        }
    }

    fun deleteHabit(habit: Habit) { // Added deleteHabit function
        val operationDescription = "Delete habit '${habit.name}' (ID: ${habit.id})"
        viewModelScope.launch {
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            executeOperation(operationDescription) { // Removed Notion checks for local op
                notionRepository.deleteHabit(habit)
            }
            Log.d("MainViewModel", "$operationDescription operation finished.")
        }
    }

    fun updateHabitCompletionStatus(habitId: String, isDone: Boolean) { // Renamed from markHabitAsDoneToday
        val operationDescription = "Mark habit $habitId as ${if (isDone) "done" else "not done"} for today"
        viewModelScope.launch {
            Log.d("MainViewModel", "Starting $operationDescription operation.")
            executeOperation(operationDescription) { // Removed Notion checks for local op
                notionRepository.updateHabitCompletionStatus(habitId, isDone)
            }
            Log.d("MainViewModel", "$operationDescription operation finished.")
        }
    }
}
