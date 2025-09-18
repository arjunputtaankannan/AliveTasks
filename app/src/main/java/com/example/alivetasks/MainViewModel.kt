package com.example.alivetasks

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alivetasks.data.Task
import com.example.alivetasks.data.Goal
import com.example.alivetasks.data.Plan
import com.example.alivetasks.data.Habit
import com.example.alivetasks.data.Repository
import com.example.alivetasks.data.SettingsRepository
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone


enum class GroupByOption {
    NONE, DATE, PLAN, STATUS, PRIORITY
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val localDataRepository: Repository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedEntityType = MutableStateFlow(Repository.ENTITY_HOME)
    val selectedEntityType: StateFlow<String> = _selectedEntityType.asStateFlow()

    private val currentDateMillisFlow = MutableStateFlow(DateUtils.getTodayMillis())

    val tasksDue: StateFlow<List<Task>> = currentDateMillisFlow.flatMapLatest { dateMillis ->
        localDataRepository.observeTasksDue(dateMillis)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val todayTasks: StateFlow<List<Task>> = currentDateMillisFlow.flatMapLatest { dateMillis ->
        localDataRepository.observeTodayTasks(dateMillis)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val upcomingTasks: StateFlow<List<Task>> = currentDateMillisFlow.flatMapLatest { dateMillis ->
        localDataRepository.observeUpcomingTasks(dateMillis)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasksNoDueDate: StateFlow<List<Task>> = localDataRepository.observeTasksNoDueDate()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _allTasks: StateFlow<List<Task>> = localDataRepository.observeAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val goals: StateFlow<List<Goal>> = localDataRepository.observeGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val plans: StateFlow<List<Plan>> = localDataRepository.observePlansWithGoalName()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allPlansRaw: StateFlow<List<Plan>> = localDataRepository.observePlans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val habits: StateFlow<List<Habit>> = localDataRepository.observeHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val themePreference: StateFlow<String> = settingsRepository.themePreferenceFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ThemePreference.SYSTEM.value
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

    val groupedAndFilteredTasks: StateFlow<Map<String, List<Task>>> = combine(
        _allTasks, _filterStartDate, _filterEndDate, _filterStatus, _filterPriority, _filterPlanId, _groupByOption
    ) { flows ->
        @Suppress("UNCHECKED_CAST")
        val tasks = flows[0] as List<Task>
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

        val filtered = tasks.filter { task ->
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
            GroupByOption.NONE -> mapOf("All Tasks" to filtered.sortedByDescending { DateUtils.parseUTCStringToMillis(it.dueStartDate ?: it.createdTime) })
            GroupByOption.DATE -> filtered.groupBy { DateUtils.formatMillisToDisplayDate(DateUtils.parseUTCStringToMillis(it.dueStartDate)) }
                .mapValues { entry -> entry.value.sortedByDescending { DateUtils.parseUTCStringToMillis(it.dueStartDate ?: it.createdTime) }}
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
                 .mapValues { entry -> entry.value.sortedByDescending { DateUtils.parseUTCStringToMillis(it.dueStartDate ?: it.createdTime) }}
                 .toSortedMap()
            GroupByOption.STATUS -> filtered.groupBy { it.status ?: "No Status" }
                 .mapValues { entry -> entry.value.sortedByDescending { DateUtils.parseUTCStringToMillis(it.dueStartDate ?: it.createdTime) }}
                 .toSortedMap()
            GroupByOption.PRIORITY -> filtered.groupBy { it.priority ?: "No Priority" }
                 .mapValues { entry -> entry.value.sortedByDescending { DateUtils.parseUTCStringToMillis(it.dueStartDate ?: it.createdTime) }}
                 .toSortedMap()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    init {
        viewModelScope.launch {
            currentDateMillisFlow.value = DateUtils.getTodayMillis()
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
            _isLoading.value = true
            currentDateMillisFlow.value = DateUtils.getTodayMillis()
            _isLoading.value = false
        }
    }

    fun selectEntityType(entityType: String) {
        _selectedEntityType.value = entityType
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
        _groupByOption.value = GroupByOption.NONE // Reset group by as well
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

    fun updateThemePreference(themeValue: String) {
        viewModelScope.launch {
            settingsRepository.updateThemePreference(themeValue)
        }
    }

    fun updateTaskStatus(taskId: String, isDone: Boolean) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val newStatus = if (isDone) Repository.STATUS_DONE else Repository.STATUS_IN_PROGRESS
                localDataRepository.updateTaskStatus(taskId, newStatus)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error updating task status for $taskId", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun createTask(name: String, description: String?, startDateMillis: Long?, endDateMillis: Long?, planId: String?, priority: String?) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.createTask(name, description, startDateMillis, endDateMillis, planId, Repository.STATUS_TODO, priority)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error creating task '$name'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateTask(taskToUpdate: Task, newName: String, newDescription: String?, newStartDateMillis: Long?, newEndDateMillis: Long?, newPlanId: String?, newPriority: String?) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.updateTask(
                    taskId = taskToUpdate.id,
                    name = newName,
                    description = newDescription,
                    startDateMillis = newStartDateMillis,
                    endDateMillis = newEndDateMillis,
                    planId = newPlanId,
                    statusValue = taskToUpdate.status, // Status is preserved from the original task
                    priorityValue = newPriority
                )
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error updating task '${taskToUpdate.id}'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.deleteTask(taskId)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error deleting task '$taskId'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun insertHabit(habitName: String) {
        if (habitName.isBlank()) {
            Log.w("MainViewModel", "Skipping insertHabit: Habit name is blank.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.insertHabit(habitName)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error inserting habit '$habitName'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateHabit(habit: Habit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.updateHabit(habit)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error updating habit '${habit.name}'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.deleteHabit(habit)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error deleting habit '${habit.name}'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateHabitCompletionStatus(habitId: String, isDone: Boolean) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.updateHabitCompletionStatus(habitId, isDone)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error updating habit completion for $habitId", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Goal CRUD operations
    fun createGoal(name: String, description: String?, startDateMillis: Long?, endDateMillis: Long?, priority: String?) {
        if (name.isBlank()) {
            Log.w("MainViewModel", "Skipping createGoal: Goal name is blank.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Temporary: Call with existing repository signature
                localDataRepository.createGoal(name, description)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error creating goal '$name'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateGoal(originalGoal: Goal, newName: String, newDescription: String?, newStartDateMillis: Long?, newEndDateMillis: Long?, newPriority: String?) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Temporary: Create Goal object and call existing repository signature
                val updatedGoal = originalGoal.copy(
                    goalName = newName,
                    description = newDescription,
                    startDate = DateUtils.formatMillisToUTCString(newStartDateMillis),
                    endDate = DateUtils.formatMillisToUTCString(newEndDateMillis),
                    priority = newPriority,
                    status = originalGoal.status // Keep original status
                )
                localDataRepository.updateGoal(updatedGoal)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error updating goal '${originalGoal.id}'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.deleteGoal(goalId)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error deleting goal $goalId", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Plan CRUD operations
    fun createPlan(name: String, description: String?, startDateMillis: Long?, endDateMillis: Long?, priority: String?, goalId: String?) {
        if (name.isBlank()) {
            Log.w("MainViewModel", "Skipping createPlan: Plan name is blank.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Temporary: Call with existing repository signature
                localDataRepository.createPlan(name, description, goalId)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error creating plan '$name'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updatePlan(originalPlan: Plan, newName: String, newDescription: String?, newStartDateMillis: Long?, newEndDateMillis: Long?, newPriority: String?, newGoalId: String?) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Temporary: Create Plan object and call existing repository signature
                val updatedPlan = originalPlan.copy(
                    planName = newName,
                    description = newDescription,
                    startDate = DateUtils.formatMillisToUTCString(newStartDateMillis),
                    endDate = DateUtils.formatMillisToUTCString(newEndDateMillis),
                    priority = newPriority,
                    status = originalPlan.status, // Keep original status
                    goalId = newGoalId
                )
                localDataRepository.updatePlan(updatedPlan)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error updating plan '${originalPlan.id}'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deletePlan(planId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.deletePlan(planId)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error deleting plan $planId", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
