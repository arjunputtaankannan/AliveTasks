package com.example.alivetasks

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Plan
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.PlanWithGoalName // Updated import
import com.example.alivetasks.data.model.TaskWithRelatedNames // Updated import
import com.example.alivetasks.data.repository.LocalDataRepository
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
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
    private val localDataRepository: LocalDataRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedEntityType = MutableStateFlow(LocalDataRepository.ENTITY_HOME)
    val selectedEntityType: StateFlow<String> = _selectedEntityType.asStateFlow()

    private val currentDateMillisFlow = MutableStateFlow(DateUtils.getTodayMillis())

    val tasksDue: StateFlow<List<TaskWithRelatedNames>> = currentDateMillisFlow.flatMapLatest { dateMillis ->
        localDataRepository.observeTasksDueWithRelatedNames(dateMillis)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val todayTasks: StateFlow<List<TaskWithRelatedNames>> = currentDateMillisFlow.flatMapLatest { dateMillis ->
        localDataRepository.observeTodayTasksWithRelatedNames(dateMillis)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val upcomingTasks: StateFlow<List<TaskWithRelatedNames>> = currentDateMillisFlow.flatMapLatest { dateMillis ->
        localDataRepository.observeUpcomingTasksWithRelatedNames(dateMillis)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasksNoDueDate: StateFlow<List<TaskWithRelatedNames>> = localDataRepository.observeTasksNoDueDateWithRelatedNames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _allTasks: StateFlow<List<TaskWithRelatedNames>> = localDataRepository.observeTasksWithRelatedNames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val goals: StateFlow<List<Goal>> = localDataRepository.observeGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val plans: StateFlow<List<PlanWithGoalName>> = localDataRepository.observePlansWithGoalName()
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
                val newStatus = if (isDone) LocalDataRepository.STATUS_DONE else LocalDataRepository.STATUS_IN_PROGRESS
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
                // Ensure default status is set if not provided by UI explicitly
                localDataRepository.createTask(name, description, startDateMillis, endDateMillis, planId, LocalDataRepository.STATUS_TODO, priority)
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
                    statusValue = taskToUpdate.status, // Status should be from existing task or a new one if changed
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

    fun createGoal(goalName: String, goalDescription: String?) {
        if (goalName.isBlank()) {
            Log.w("MainViewModel", "Skipping createGoal: Goal name is blank.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.createGoal(goalName, goalDescription)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error creating goal '$goalName'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateGoal(goal: Goal) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.updateGoal(goal)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error updating goal '${goal.goalName}'", e)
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

    fun createPlan(planName: String, planDescription: String?, goalId: String?) {
        if (planName.isBlank()) {
            Log.w("MainViewModel", "Skipping createPlan: Plan name is blank.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.createPlan(planName, planDescription, goalId)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error creating plan '$planName'", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updatePlan(plan: Plan) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                localDataRepository.updatePlan(plan)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error updating plan '${plan.planName}'", e)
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
