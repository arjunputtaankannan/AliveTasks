package com.example.alivetasks

import com.example.alivetasks.data.model.TaskNoteChange
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alivetasks.data.backup.DataBackupManager
import com.example.alivetasks.domain.task.GroupByOption
import com.example.alivetasks.domain.task.TaskCollections
import com.example.alivetasks.domain.task.TaskFilter
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectAttachment
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.model.Subtask
import com.example.alivetasks.data.model.SubtaskHelper
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.repository.HabitRepository
import com.example.alivetasks.data.repository.AppRepository
import com.example.alivetasks.data.repository.SampleWorkspaceRepository
import com.example.alivetasks.data.repository.ProjectRepository
import com.example.alivetasks.data.repository.NoteRepository
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.data.repository.TaskCompletionUndo
import com.example.alivetasks.ui.tasks.TaskFeedState
import com.example.alivetasks.ui.tasks.TaskFeedStateHolder
import com.example.alivetasks.ui.notes.NotesFeedState
import com.example.alivetasks.ui.notes.NotesFeedStateHolder
import com.example.alivetasks.ui.projects.ProjectFeedStateHolder
import com.example.alivetasks.ui.habits.HabitFeedStateHolder
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

enum class CalendarViewMode {
    AGENDA, FULL_WEEK, MONTH_GRID, TIMELINE
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val habitRepository: HabitRepository,
    private val sampleWorkspaceRepository: SampleWorkspaceRepository,
    private val projectRepository: ProjectRepository,
    private val noteRepository: NoteRepository,
    private val settingsRepository: SettingsRepository,
    private val dataBackupManager: DataBackupManager
) : ViewModel() {

    companion object {
        const val ENTITY_HOME = "home"
        const val ENTITY_TODOS = "todos"
        const val ENTITY_CALENDAR = "calendar"
        const val ENTITY_NOTES = "notes"
        const val ENTITY_PROJECTS = "projects"
        const val ENTITY_SETTINGS = "settings"
        const val ENTITY_TRASH = "trash"
    }

    private val _settingsResetVersion = MutableStateFlow(0)
    internal val settingsResetVersion = _settingsResetVersion.asStateFlow()

    internal suspend fun resetSettings(context: android.content.Context) {
        com.example.alivetasks.data.repository.resetSupplementaryPreferences(context.applicationContext)
        settingsRepository.resetPreferences()
        com.example.alivetasks.focus.FocusSurfaces.get(context).timer.selectEnergy("Steady")
        _selectedEntityType.value = defaultLaunchTab.value
        _settingsResetVersion.value += 1
    }

    val defaultLaunchTab: StateFlow<String> = settingsRepository.defaultLaunchTabFlow

    private val _selectedEntityType = MutableStateFlow(settingsRepository.defaultLaunchTabFlow.value)
    val selectedEntityType: StateFlow<String> = _selectedEntityType.asStateFlow()

    fun setDefaultLaunchTab(tab: String) {
        viewModelScope.launch {
            settingsRepository.updateDefaultLaunchTab(tab)
        }
    }

    fun updateTaskStatusDirect(taskId: String, status: String) {
        viewModelScope.launch {
            appRepository.updateTaskStatus(taskId, status)
        }
    }

    private val currentDateFlow = MutableStateFlow(LocalDate.now().toString())
    private val taskFeed = TaskFeedStateHolder(appRepository, viewModelScope, currentDateFlow)

    // Task data and collection state are owned by the task feature state holder.
    internal val dayTaskFeed: StateFlow<TaskFeedState> = taskFeed.feed
    internal fun retryTaskRead() = taskFeed.retry()
    val allTasks: StateFlow<List<TaskWithRelatedNames>> = taskFeed.allTasks
    val tasksDue: StateFlow<List<TaskWithRelatedNames>> = taskFeed.dueBefore
    val todayTasks: StateFlow<List<TaskWithRelatedNames>> = taskFeed.today
    val upcomingTasks: StateFlow<List<TaskWithRelatedNames>> = taskFeed.upcoming
    val tasksNoDueDate: StateFlow<List<TaskWithRelatedNames>> = taskFeed.withoutDate
    val overdueTasks: StateFlow<List<TaskWithRelatedNames>> = taskFeed.overdue
    val overcrossedTasks: StateFlow<List<TaskWithRelatedNames>> = taskFeed.overcrossed

    // --- Focus Mode (Pomodoro) Support ---
    private val _activeFocusTask = MutableStateFlow<TaskWithRelatedNames?>(null)
    val activeFocusTask: StateFlow<TaskWithRelatedNames?> = _activeFocusTask.asStateFlow()

    fun setActiveFocusTask(task: TaskWithRelatedNames?) {
        _activeFocusTask.value = task
    }

    // --- Calendar Support ---
    private val _selectedCalendarDate = MutableStateFlow(LocalDate.now())
    val selectedCalendarDate: StateFlow<LocalDate> = _selectedCalendarDate.asStateFlow()

    val calendarViewMode: StateFlow<CalendarViewMode> = settingsRepository.calendarViewModeFlow
        .map { modeStr ->
            when (modeStr) {
                "AGENDA" -> CalendarViewMode.AGENDA
                "FULL_WEEK", "WORK_WEEK" -> CalendarViewMode.FULL_WEEK
                "TIMELINE" -> CalendarViewMode.TIMELINE
                else -> CalendarViewMode.MONTH_GRID
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CalendarViewMode.MONTH_GRID)

    val userName: StateFlow<String> = settingsRepository.userNameFlow
    val hasPromptedName: StateFlow<Boolean> = settingsRepository.hasPromptedNameFlow

    fun updateUserName(name: String) {
        viewModelScope.launch {
            settingsRepository.updateUserName(name)
        }
    }

    fun setHasPromptedName(prompted: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHasPromptedName(prompted)
        }
    }

    val datesWithTasks: StateFlow<Set<String>> = allTasks.map { list ->
        list.mapNotNull { it.task.dueStartDate }.filter { it.isNotBlank() }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val tasksForSelectedCalendarDate: StateFlow<List<TaskWithRelatedNames>> = combine(
        allTasks, _selectedCalendarDate
    ) { tasks, date ->
        val dateStr = date.toString()
        tasks.filter { it.task.dueStartDate == dateStr }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun selectCalendarDate(date: LocalDate) {
        _selectedCalendarDate.value = date
    }

    fun setCalendarViewMode(mode: CalendarViewMode) {
        viewModelScope.launch {
            settingsRepository.updateCalendarViewMode(mode.name)
        }
    }

    // --- Persistent View Preferences ---
    val todosLayoutMode: StateFlow<String> = settingsRepository.todosLayoutModeFlow
    fun updateTodosLayoutMode(mode: String) {
        viewModelScope.launch {
            settingsRepository.updateTodosLayoutMode(mode)
        }
    }

    val todosQuickFilter: StateFlow<String> = settingsRepository.todosQuickFilterFlow
    fun updateTodosQuickFilter(filter: String) {
        viewModelScope.launch {
            settingsRepository.updateTodosQuickFilter(filter)
        }
    }

    private val projectFeed = ProjectFeedStateHolder(projectRepository, viewModelScope)
    val projectsWithStats: StateFlow<List<ProjectWithStats>?> = projectFeed.withStats
    val archivedProjectsWithStats: StateFlow<List<ProjectWithStats>> = projectFeed.archived
    val projectMilestones: StateFlow<List<ProjectMilestone>> = projectFeed.milestones
    val projects: StateFlow<List<Project>> = projectFeed.projects

    // --- Notes StateFlows ---
    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery: StateFlow<String> = _globalSearchQuery.asStateFlow()
    val noteSearchQuery: StateFlow<String> = globalSearchQuery

    val notesPanelFilters: StateFlow<Set<String>> = settingsRepository.notesPanelFiltersFlow
    val notesPanelProjectFilters: StateFlow<Set<String>> = settingsRepository.notesPanelProjectFiltersFlow
    val notesSort: StateFlow<String> = settingsRepository.notesSortFlow
    val notesNewestFirst: StateFlow<Boolean> = settingsRepository.notesNewestFirstFlow
    val notesLayout: StateFlow<String> = settingsRepository.notesLayoutFlow
    val projectRelatedLayout: StateFlow<String> = settingsRepository.projectRelatedLayoutFlow
    val notesQuickFilter: StateFlow<String> = settingsRepository.notesQuickFilterFlow
    val recentSearches: StateFlow<List<String>> = settingsRepository.recentSearchesFlow
    val recentNoteSearches: StateFlow<List<String>> = recentSearches

    /** Small Home preview; keep the full Notes query scoped to screens that need every note. */
    val recentNotes: StateFlow<List<NoteWithRelatedNames>> = noteRepository.observeRecentNotes()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeNoteCount: StateFlow<Int> = noteRepository.observeActiveNoteCount()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    fun setNotesPanelFilters(filters: Set<String>) {
        settingsRepository.updateNotesPanelFilters(filters)
    }

    fun setNotesPanelProjectFilters(projectIds: Set<String>) {
        settingsRepository.updateNotesPanelProjectFilters(projectIds)
    }

    fun setNotesSort(sort: String) = settingsRepository.updateNotesSort(sort)
    fun setNotesNewestFirst(newestFirst: Boolean) = settingsRepository.updateNotesNewestFirst(newestFirst)
    fun setNotesLayout(layout: String) = settingsRepository.updateNotesLayout(layout)
    fun setProjectRelatedLayout(layout: String) = settingsRepository.updateProjectRelatedLayout(layout)
    fun setNotesQuickFilter(filter: String) = settingsRepository.updateNotesQuickFilter(filter)

    fun addRecentSearch(query: String) = settingsRepository.addRecentSearch(query)

    fun clearRecentSearches() = settingsRepository.clearRecentSearches()

    fun addRecentNoteSearch(query: String) = addRecentSearch(query)
    fun clearRecentNoteSearches() = clearRecentSearches()

    // Keep the Notes collection stable while search is open; the feature holder owns previews.
    private val noteFeed = NotesFeedStateHolder(noteRepository, viewModelScope)
    val notesFeed: StateFlow<NotesFeedState> = noteFeed.feed
    val notes: StateFlow<List<NoteWithRelatedNames>> = noteFeed.notes
    val notesLoaded: StateFlow<Boolean> = noteFeed.loaded

    private val habitFeed = HabitFeedStateHolder(habitRepository, viewModelScope)
    val habits: StateFlow<List<Habit>?> = habitFeed.habits

    // --- Recently Deleted / Trash StateFlows ---
    val deletedTasks: StateFlow<List<TaskWithRelatedNames>> = appRepository.observeDeletedTasks()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val deletedNotes: StateFlow<List<NoteWithRelatedNames>> = noteRepository.observeDeletedNotes()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val trashCount: StateFlow<Int> = combine(deletedTasks, deletedNotes) { tasks, notes ->
        tasks.size + notes.size
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    // --- Theme & Settings ---
    val themePreference: StateFlow<String> = settingsRepository.themePreferenceFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ThemePreference.SYSTEM.value
        )
    internal val glassBackground = settingsRepository.glassBackground
    internal fun updateGlassBackground(background: com.example.alivetasks.ui.theme.GlassBackground) =
        settingsRepository.updateGlassBackground(background)

    val glassFinish = settingsRepository.glassFinish
    val overlayGlassFinish = settingsRepository.overlayGlassFinish
    val overlayWallpaperOpacity = settingsRepository.overlayWallpaperOpacity

    fun updateOverlayGlassFinish(value: Float) = settingsRepository.updateOverlayGlassFinish(value)
    fun saveOverlayGlassFinish() = settingsRepository.saveOverlayGlassFinish()
    fun updateOverlayWallpaperOpacity(value: Float) = settingsRepository.updateOverlayWallpaperOpacity(value)
    fun saveOverlayWallpaperOpacity() = settingsRepository.saveOverlayWallpaperOpacity()
    fun updateGlassFinish(value: Float) = settingsRepository.updateGlassFinish(value)
    fun saveGlassFinish() = settingsRepository.saveGlassFinish()

    val wallpaperOpacity = settingsRepository.wallpaperOpacity
    fun updateWallpaperOpacity(value: Float) = settingsRepository.updateWallpaperOpacity(value)
    fun saveWallpaperOpacity() = settingsRepository.saveWallpaperOpacity()
    val homeWallpaper = settingsRepository.homeWallpaper
    fun updateHomeWallpaper(uri: String?) = settingsRepository.updateHomeWallpaper(uri)

    val dailyRitualLayout = settingsRepository.dailyRitualLayout
    fun updateDailyRitualLayout(layout: String) = settingsRepository.updateDailyRitualLayout(layout)
    val compactHome = settingsRepository.compactHome
    fun updateCompactHome(enabled: Boolean) = settingsRepository.updateCompactHome(enabled)
    val autoScrollOpenTask = settingsRepository.autoScrollOpenTask
    fun updateAutoScrollOpenTask(enabled: Boolean) = settingsRepository.updateAutoScrollOpenTask(enabled)
    val dailyRitualsEnabled = settingsRepository.dailyRitualsEnabled
    val collapseTaskGroupsByDefault = settingsRepository.collapseTaskGroupsByDefault
    fun updateCollapseTaskGroupsByDefault(enabled: Boolean) = settingsRepository.updateCollapseTaskGroupsByDefault(enabled)
    val use24HourTime = settingsRepository.use24HourTime

    val focusLayoutPreference: StateFlow<String> = settingsRepository.focusLayoutPreferenceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "D3_D4")

    private val _sampleWorkspaceAvailable = MutableStateFlow<Boolean?>(null)
    val sampleWorkspaceAvailable: StateFlow<Boolean?> = _sampleWorkspaceAvailable.asStateFlow()
    private val _sampleWorkspaceMessage = MutableStateFlow<String?>(null)
    val sampleWorkspaceMessage: StateFlow<String?> = _sampleWorkspaceMessage.asStateFlow()
    private val _sampleWorkspaceBusy = MutableStateFlow<String?>(null)
    val sampleWorkspaceBusy: StateFlow<String?> = _sampleWorkspaceBusy.asStateFlow()

    fun refreshSampleWorkspaceState() {
        viewModelScope.launch {
            if (_sampleWorkspaceAvailable.value == null) _sampleWorkspaceMessage.value = null
            try {
                _sampleWorkspaceAvailable.value = sampleWorkspaceRepository.hasSampleWorkspace()
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("MainViewModel", "Could not check sample data", error)
                _sampleWorkspaceMessage.value = "Could not check sample data. Try again."
            }
        }
    }

    fun loadSampleWorkspace() {
        viewModelScope.launch {
            _sampleWorkspaceBusy.value = "Loading sample data…"
            _sampleWorkspaceMessage.value = null
            runCatching { sampleWorkspaceRepository.loadSampleWorkspace() }
                .onSuccess { added ->
                    _sampleWorkspaceAvailable.value = sampleWorkspaceRepository.hasSampleWorkspace()
                    _sampleWorkspaceMessage.value = if (added) {
                        "Added 10 projects, 40 notes and 200 tasks, with past, today, upcoming, overdue, completed, timed and inbox examples."
                    } else {
                        "The sample workspace is already loaded."
                    }
                }
                .onFailure {
                    _sampleWorkspaceMessage.value = "Sample data could not be loaded. Please try again."
                }
            _sampleWorkspaceBusy.value = null
        }
    }

    fun clearSampleWorkspace() {
        viewModelScope.launch {
            _sampleWorkspaceBusy.value = "Removing sample data…"
            _sampleWorkspaceMessage.value = null
            runCatching { sampleWorkspaceRepository.clearSampleWorkspace() }
                .onSuccess { removed ->
                    _sampleWorkspaceAvailable.value = sampleWorkspaceRepository.hasSampleWorkspace()
                    _sampleWorkspaceMessage.value = if (removed) {
                        "Sample workspace removed. Your other records are untouched."
                    } else {
                        "There is no sample workspace to remove."
                    }
                }
                .onFailure {
                    _sampleWorkspaceMessage.value = "Sample data could not be removed. Please try again."
                }
            _sampleWorkspaceBusy.value = null
        }
    }

    val accentColorHex: StateFlow<String> = settingsRepository.accentColorHexFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = "#2563EB"
        )

    fun updateAccentColorHex(hex: String) {
        viewModelScope.launch {
            settingsRepository.updateAccentColorHex(hex)
        }
    }

    val uiAnimationsEnabled: StateFlow<Boolean> = settingsRepository.uiAnimationsEnabledFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = true
        )

    fun updateUiAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateUiAnimationsEnabled(enabled)
        }
    }

    private val _isTabFullscreenOpen = MutableStateFlow(false)
    val isTabFullscreenOpen: StateFlow<Boolean> = _isTabFullscreenOpen.asStateFlow()

    private val _projectAmbientColorArgb = MutableStateFlow<Int?>(null)
    val projectAmbientColorArgb: StateFlow<Int?> = _projectAmbientColorArgb.asStateFlow()

    fun setTabFullscreenOpen(open: Boolean) {
        _isTabFullscreenOpen.value = open
    }

    fun setProjectAmbientColor(argb: Int?) {
        _projectAmbientColorArgb.value = argb
    }

    // --- Backup & Export Helpers ---
    suspend fun exportBackupJson(): Pair<String, File?> = dataBackupManager.exportBackupJson()

    suspend fun createPortableBackup(passphrase: String): ByteArray = dataBackupManager.createPortableBackup(passphrase)

    suspend fun writePortableBackup(uri: android.net.Uri, encrypted: ByteArray) =
        dataBackupManager.writePortableBackup(uri, encrypted)

    suspend fun restorePortableBackup(uri: android.net.Uri, passphrase: String): String =
        dataBackupManager.restorePortableBackup(uri, passphrase)

    suspend fun restoreFromJson(json: String): String = dataBackupManager.restoreFromJson(json)

    suspend fun exportReadableText(): Pair<String, File?> = dataBackupManager.exportReadableText()

    suspend fun exportTasksCsv(): Pair<String, File?> = dataBackupManager.exportTasksCsv()

    suspend fun exportEncryptedVault(passphrase: String): Pair<File?, String> = dataBackupManager.exportEncryptedVault(passphrase)

    suspend fun restoreFromEncryptedVault(vaultBytes: ByteArray, passphrase: String): String = dataBackupManager.restoreFromEncryptedVault(vaultBytes, passphrase)

    fun shareVaultFile(file: File) = dataBackupManager.shareVaultFile(file)

    fun shareExport(title: String, content: String) = dataBackupManager.shareText(title, content)

    private val _filterStartDate = MutableStateFlow<Long?>(null)
    val filterStartDate: StateFlow<Long?> = _filterStartDate.asStateFlow()

    private val _filterEndDate = MutableStateFlow<Long?>(null)
    val filterEndDate: StateFlow<Long?> = _filterEndDate.asStateFlow()

    private val _filterStatus = MutableStateFlow<String?>(null)
    val filterStatus: StateFlow<String?> = _filterStatus.asStateFlow()

    private val _filterPriority = MutableStateFlow<String?>(null)
    val filterPriority: StateFlow<String?> = _filterPriority.asStateFlow()

    private val _filterProjectId = MutableStateFlow<String?>(null)
    val filterProjectId: StateFlow<String?> = _filterProjectId.asStateFlow()

    private val _groupByOption = MutableStateFlow(GroupByOption.NONE)
    val groupByOption: StateFlow<GroupByOption> = _groupByOption.asStateFlow()

    init {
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
            settingsRepository.filterProjectIdFlow.collect { _filterProjectId.value = it }
        }
        viewModelScope.launch {
            settingsRepository.groupByOptionFlow.collect { groupByOptionString ->
                _groupByOption.value = groupByOptionString?.let {
                    try { GroupByOption.valueOf(it) } catch (e: Exception) { GroupByOption.NONE }
                } ?: GroupByOption.NONE
            }
        }
    }

    val groupedAndFilteredTasks: StateFlow<Map<String, List<TaskWithRelatedNames>>> = combine(
        allTasks, _filterStartDate, _filterEndDate, _filterStatus, _filterPriority, _filterProjectId, _groupByOption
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
        val projectId = flows[5] as String?
        @Suppress("UNCHECKED_CAST")
        val groupBy = flows[6] as GroupByOption

        TaskCollections.filterAndGroup(
            tasks,
            TaskFilter(startDate, endDate, status, priority, projectId),
            groupBy
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    fun loadInitialData() {
        currentDateFlow.value = LocalDate.now().toString()
    }

    fun selectEntityType(entityType: String) {
        _selectedEntityType.value = entityType
    }

    // --- Task Actions ---
    fun updateTaskStatus(taskId: String, isDone: Boolean) {
        viewModelScope.launch {
            val newStatus = if (isDone) "Done" else "In progress"
            appRepository.updateTaskStatus(taskId, newStatus)
        }
    }

    internal fun changeTaskStatusWithUndo(taskId: String, isDone: Boolean, onChanged: (TaskCompletionUndo) -> Unit) {
        viewModelScope.launch {
            appRepository.changeTaskStatusWithUndo(taskId, isDone)?.let(onChanged)
        }
    }

    internal fun applyCollectionBatchAction(
        action: com.example.alivetasks.data.model.CollectionBatchAction,
        ids: Set<String>,
        onResult: (com.example.alivetasks.data.repository.CollectionBatchResult) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.applyCollectionBatchAction(action, ids))
        }
    }

    internal fun undoCollectionCompletion(
        receipts: List<TaskCompletionUndo>,
        onResult: (List<TaskCompletionUndo>) -> Unit
    ) {
        viewModelScope.launch {
            val restored = receipts.filter { receipt ->
                try {
                    appRepository.undoTaskCompletion(receipt)
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.e("MainViewModel", "Could not undo a task completion", error)
                    false
                }
            }
            onResult(restored)
        }
    }

    internal fun undoTaskCompletion(receipt: TaskCompletionUndo, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(appRepository.undoTaskCompletion(receipt))
        }
    }

    fun createTask(
        name: String,
        description: String?,
        startDate: String?,
        endDate: String?,
        projectId: String?,
        priority: String?,
        subtasksJson: String? = null,
        reminderTimeMillis: Long? = null,
        reminderMode: String = com.example.alivetasks.reminder.ReminderManager.MODE_NOTIFICATION,
        startTime: String? = null,
        endTime: String? = null,
        status: String = "Not started",
        recurrenceRule: String? = null,
        linkedNoteId: String? = null,
        emoji: String? = null,
        reminderRulesJson: String? = null,
        onCreated: ((String) -> Unit)? = null,
        onSaved: ((Boolean) -> Unit)? = null
    ) {
        var createdId: String? = null
        saveTask(onSaved = { saved ->
            if (saved) createdId?.let { onCreated?.invoke(it) }
            onSaved?.invoke(saved)
        }) {
            createdId = appRepository.createTask(
                name = name,
                description = description,
                startDate = startDate,
                endDate = endDate,
                projectId = projectId,
                priority = priority?.takeIf { it.isNotBlank() } ?: Task.NO_PRIORITY,
                subtasksJson = subtasksJson,
                reminderTimeMillis = reminderTimeMillis,
                reminderMode = reminderMode,
                startTime = startTime,
                endTime = endTime,
                status = status,
                recurrenceRule = recurrenceRule,
                linkedNoteId = linkedNoteId,
                emoji = emoji,
                reminderRulesJson = reminderRulesJson
            ).id
        }
    }

    fun updateTask(
        taskToUpdate: Task,
        newName: String,
        newDescription: String?,
        newStartDate: String?,
        newEndDate: String?,
        newProjectId: String?,
        newPriority: String?,
        newSubtasksJson: String? = null,
        reminderTimeMillis: Long? = null,
        reminderMode: String = taskToUpdate.reminderMode,
        startTime: String? = taskToUpdate.startTime,
        endTime: String? = taskToUpdate.endTime,
        newRecurrenceRule: String? = taskToUpdate.recurrenceRule,
        noteChange: TaskNoteChange? = null,
        reminderRulesJson: String? = null,
        onSaved: ((Boolean) -> Unit)? = null
    ) {
        saveTask(onSaved) {
            appRepository.updateTask(
                taskId = taskToUpdate.id,
                name = newName,
                description = newDescription,
                startDate = newStartDate,
                endDate = newEndDate,
                projectId = newProjectId,
                status = taskToUpdate.status,
                priority = newPriority ?: taskToUpdate.priority,
                subtasksJson = newSubtasksJson ?: taskToUpdate.subtasksJson,
                reminderTimeMillis = reminderTimeMillis,
                reminderMode = reminderMode,
                startTime = startTime,
                endTime = endTime,
                recurrenceRule = newRecurrenceRule,
                emoji = taskToUpdate.emoji,
                noteChange = noteChange,
                reminderRulesJson = reminderRulesJson
            )
        }
    }

    private val _essentialReplacement = MutableStateFlow<((Boolean) -> Unit)?>(null)
    val essentialReplacement = _essentialReplacement.asStateFlow()

    fun resolveEssentialReplacement(confirmed: Boolean) {
        val resolve = _essentialReplacement.value ?: return
        _essentialReplacement.value = null
        resolve(confirmed)
    }

    private fun saveTask(
        onSaved: ((Boolean) -> Unit)?,
        replacement: AppRepository.EssentialReplacement? = null,
        action: suspend () -> Unit
    ) {
        viewModelScope.launch {
            val saved = try {
                if (replacement == null) action() else kotlinx.coroutines.withContext(replacement) { action() }
                true
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (conflict: AppRepository.EssentialAlreadyAssigned) {
                _essentialReplacement.value?.invoke(false)
                _essentialReplacement.value = { confirmed ->
                    if (confirmed) saveTask(onSaved, AppRepository.EssentialReplacement(conflict.taskIds), action)
                    else onSaved?.invoke(false)
                }
                return@launch
            } catch (error: Exception) {
                Log.e("MainViewModel", "Could not save task", error)
                false
            }
            onSaved?.invoke(saved)
        }
    }

    fun toggleSubtaskCompletion(taskId: String, subtaskId: String) {
        saveTask(null) {
            appRepository.updateTaskSubtasks(taskId) { tasks ->
                tasks.map {
                    if (it.id == subtaskId) it.copy(
                        isDone = !it.isDone,
                        completedAt = if (it.isDone) null else System.currentTimeMillis()
                    ) else it
                }
            }
        }
    }

    fun saveSubtask(taskId: String, subtaskId: String?, title: String, onSaved: (Boolean) -> Unit) {
        val name = title.trim()
        if (name.isEmpty()) {
            onSaved(false)
            return
        }
        saveTask(onSaved) {
            appRepository.updateTaskSubtasks(taskId) { tasks ->
                if (subtaskId == null) tasks + Subtask(title = name)
                else {
                    check(tasks.any { it.id == subtaskId })
                    tasks.map { if (it.id == subtaskId) it.copy(title = name) else it }
                }
            }
        }
    }

    fun duplicateTask(task: Task, onSaved: (String?) -> Unit) {
        var copyId: String? = null
        saveTask({ saved -> onSaved(copyId.takeIf { saved }) }) {
            copyId = appRepository.createTask(
                name = task.taskName,
                description = task.taskDescription,
                projectId = task.projectId,
                priority = task.priority,
                subtasksJson = SubtaskHelper.toJson(task.subtasks.map { Subtask(title = it.title) }),
                emoji = task.emoji
            ).id
        }
    }

    fun deleteSubtask(taskId: String, subtaskId: String, onSaved: (Boolean) -> Unit) {
        saveTask(onSaved) {
            appRepository.updateTaskSubtasks(taskId) { tasks -> tasks.filterNot { it.id == subtaskId } }
        }
    }

    fun addSubtasks(taskId: String, names: List<String>, onSaved: (Boolean) -> Unit) {
        saveTask(onSaved) {
            appRepository.updateTaskSubtasks(taskId) { tasks ->
                tasks + names.map { Subtask(title = it) }
            }
        }
    }

    fun setDayThreadSchedule(
        taskId: String, date: String?, start: String?, end: String?,
        endDate: String? = null, repeatRule: String? = null, onSaved: (Boolean) -> Unit
    ) {
        saveTask(onSaved) { appRepository.setDayThreadSchedule(taskId, date, start, end, endDate, repeatRule) }
    }

    fun setTaskReminder(taskId: String, time: Long?, mode: String, rulesJson: String, onSaved: (Boolean) -> Unit) {
        saveTask(onSaved) { appRepository.setTaskReminder(taskId, time, mode, rulesJson) }
    }

    fun rescheduleTask(taskId: String, newStartDate: String, newEndDate: String? = null) {
        viewModelScope.launch {
            appRepository.rescheduleTask(taskId, newStartDate, newEndDate)
        }
    }

    fun rescheduleOverdueTasksToToday() {
        val todayStr = LocalDate.now().toString()
        viewModelScope.launch {
            overdueTasks.value.forEach { item ->
                appRepository.rescheduleTask(item.task.id, todayStr, item.task.dueEndDate)
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            appRepository.deleteTask(taskId)
        }
    }

    // --- Project Actions ---
    internal class ProjectReplacement(val previousName: String) {
        val decision = CompletableDeferred<Boolean>()
    }

    private val _projectReplacement = MutableStateFlow<ProjectReplacement?>(null)
    internal val projectReplacement = _projectReplacement.asStateFlow()

    private suspend fun <T> saveWithProjectPriority(save: suspend (String?) -> T): T {
        var replaceId: String? = null
        while (true) {
            try {
                return save(replaceId)
            } catch (conflict: ProjectRepository.EssentialConflict) {
                val request = ProjectReplacement(conflict.previous.name)
                _projectReplacement.getAndUpdate { request }?.decision?.complete(false)
                try {
                    if (!request.decision.await()) throw CancellationException("Project replacement cancelled")
                    replaceId = conflict.previous.id
                } finally {
                    _projectReplacement.compareAndSet(request, null)
                }
            }
        }
    }

    suspend fun createLinkedProject(name: String, description: String?, endDate: String?, taskIds: Set<String>, emoji: String?,
        startDate: String? = null, reminderTimeMillis: Long? = null, milestoneNames: List<String> = emptyList(),
        priority: String = TaskPriority.ShouldDo.label, reminderMode: String = com.example.alivetasks.reminder.ReminderManager.MODE_NOTIFICATION,
        reminderRulesJson: String? = null, noteIds: Set<String> = emptySet(), colorHex: String? = null, templateName: String? = null,
        milestoneDates: List<String?> = emptyList()) = saveWithProjectPriority { replaceId ->
        projectRepository.createProject(name, description, colorHex = colorHex, startDate = startDate, endDate = endDate, linkedTaskIds = taskIds,
            emoji = emoji, reminderTimeMillis = reminderTimeMillis, reminderMode = reminderMode,
            milestoneNames = milestoneNames, priority = priority, reminderRulesJson = reminderRulesJson, linkedNoteIds = noteIds,
            templateName = templateName, milestoneDates = milestoneDates, replaceId = replaceId)
    }

    fun createProject(
        name: String,
        description: String? = null,
        colorHex: String? = null,
        iconName: String? = null,
        startDate: String? = null,
        endDate: String? = null,
        startTime: String? = null,
        endTime: String? = null,
        priority: String? = "MEDIUM",
        status: String = "IN_PROGRESS"
    ) {
        viewModelScope.launch {
            saveWithProjectPriority { replaceId ->
                projectRepository.createProject(name, description, colorHex, iconName, startDate, endDate, startTime, endTime,
                    priority, status, replaceId = replaceId)
            }
        }
    }

    suspend fun saveProjectDetails(project: Project, initial: Set<String>, selected: Set<String>,
        initialNotes: Set<String> = emptySet(), selectedNotes: Set<String> = emptySet()
    ) = saveWithProjectPriority { replaceId ->
        projectRepository.saveProjectDetails(project, selected - initial, initial - selected,
            selectedNotes - initialNotes, initialNotes - selectedNotes, replaceId)
    }

    private fun changeProject(onFailure: () -> Unit, change: suspend () -> Boolean) {
        viewModelScope.launch {
            val saved = try {
                change()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("MainViewModel", "Could not update project", error)
                false
            }
            if (!saved) onFailure()
        }
    }

    fun setProjectPriority(id: String, priority: String, onFailure: () -> Unit) =
        changeProject(onFailure) { saveWithProjectPriority { projectRepository.setPriority(id, priority, it) } }

    fun setProjectArchived(id: String, archived: Boolean, onFailure: () -> Unit) =
        changeProject(onFailure) { projectRepository.setArchiveState(id, archived) }

    fun setProjectReminder(id: String, time: Long?, mode: String, rules: String, onFailure: () -> Unit) =
        changeProject(onFailure) { projectRepository.setReminder(id, time, mode, rules) }

    fun saveProject(project: Project, isNew: Boolean) {
        viewModelScope.launch {
            saveWithProjectPriority { replaceId ->
                if (isNew) projectRepository.insertProject(project, replaceId)
                else projectRepository.updateProject(project, replaceId)
            }
        }
    }

    fun saveProjectDraft(
        project: Project,
        isNew: Boolean,
        taskIds: Set<String>,
        noteIds: Set<String>,
        milestones: List<ProjectMilestone>,
        attachments: List<ProjectAttachment>,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            saveWithProjectPriority { replaceId ->
                projectRepository.saveProjectDraft(project, isNew, taskIds, noteIds, milestones, attachments, replaceId)
            }
            onSaved()
        }
    }

    fun linkNoteToTask(noteId: String, taskId: String, onSaved: (Boolean) -> Unit) {
        saveTask(onSaved) { appRepository.linkNoteToTask(noteId, taskId) }
    }

    fun changeTaskNote(taskId: String, previousId: String, newId: String, onSaved: (Boolean) -> Unit) {
        saveTask(onSaved) { appRepository.changeTaskNote(taskId, TaskNoteChange(previousId, newId)) }
    }

    fun setTaskPriority(taskId: String, priority: String, onSaved: (Boolean) -> Unit) {
        saveTask(onSaved) { appRepository.setTaskPriority(taskId, priority) }
    }

    fun setTaskProject(taskId: String, projectId: String?, onSaved: ((Boolean) -> Unit)? = null) {
        saveTask(onSaved) { appRepository.setTaskProject(taskId, projectId) }
    }

    fun observeProjectMilestones(projectId: String) = projectRepository.observeProjectMilestones(projectId)
    fun observeProjectAttachments(projectId: String) = projectRepository.observeProjectAttachments(projectId)

    suspend fun saveProjectMilestone(milestone: ProjectMilestone) = projectRepository.saveProjectMilestone(milestone)

    suspend fun updateProjectMilestone(milestone: ProjectMilestone) = projectRepository.updateProjectMilestone(milestone)

    suspend fun changeProjectDates(id: String, start: String, end: String) =
        projectRepository.changeProjectDates(id, start, end)

    fun toggleProjectMilestone(milestoneId: String, completed: Boolean, onFailure: () -> Unit) =
        changeProject(onFailure) { projectRepository.toggleProjectMilestone(milestoneId, completed) }

    suspend fun setMilestonePlannedDate(milestoneId: String, date: String?) =
        projectRepository.setMilestonePlannedDate(milestoneId, date)

    fun deleteProjectMilestone(milestoneId: String, onFailure: () -> Unit) =
        changeProject(onFailure) { projectRepository.deleteProjectMilestone(milestoneId) }

    fun saveProjectAttachment(attachment: ProjectAttachment) {
        viewModelScope.launch { projectRepository.saveProjectAttachment(attachment) }
    }

    fun deleteProjectAttachment(attachmentId: String) {
        viewModelScope.launch { projectRepository.deleteProjectAttachment(attachmentId) }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
        }
    }

    fun restoreProject(projectId: String) {
        viewModelScope.launch { projectRepository.restoreProject(projectId) }
    }

    // --- Note Actions ---
    fun setGlobalSearchQuery(query: String) {
        _globalSearchQuery.value = query
    }

    fun setSearchQuery(query: String) = setGlobalSearchQuery(query)

    fun createNote(
        title: String,
        content: String,
        projectId: String? = null,
        taskId: String? = null,
        colorHex: String? = null,
        reminderTimeMillis: Long? = null,
        reminderMode: String = com.example.alivetasks.reminder.ReminderManager.MODE_NOTIFICATION,
        isEncrypted: Boolean = false
    ) {
        viewModelScope.launch {
            noteRepository.createNote(title, content, projectId, taskId, colorHex, reminderTimeMillis, reminderMode, isEncrypted)
        }
    }

    fun updateNote(note: Note) {
        viewModelScope.launch {
            noteRepository.updateNote(note)
        }
    }

    suspend fun saveThreadNote(note: Note, isNew: Boolean, original: Note? = null) {
        if (isNew) noteRepository.upsertNoteDraft(note) else noteRepository.updateNote(note, original)
    }

    fun upsertNoteDraft(note: Note) {
        viewModelScope.launch {
            noteRepository.upsertNoteDraft(note)
        }
    }

    fun toggleNotePinned(noteId: String, isPinned: Boolean) {
        viewModelScope.launch {
            noteRepository.toggleNotePinned(noteId, isPinned)
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            noteRepository.deleteNote(noteId)
        }
    }

    // --- Trash Actions ---
    fun restoreTask(taskId: String) {
        viewModelScope.launch {
            appRepository.restoreTask(taskId)
        }
    }

    fun permanentlyDeleteTask(taskId: String) {
        viewModelScope.launch {
            appRepository.permanentlyDeleteTask(taskId)
        }
    }

    fun restoreNote(noteId: String) {
        viewModelScope.launch {
            noteRepository.restoreNote(noteId)
        }
    }

    fun permanentlyDeleteNote(noteId: String) {
        viewModelScope.launch {
            noteRepository.permanentlyDeleteNote(noteId)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            appRepository.emptyAllTrash()
        }
    }

    // --- Habit Actions ---
    fun insertHabit(habitName: String, emoji: String? = null) = habitFeed.insertHabit(habitName, emoji)

    fun updateHabit(habit: Habit) = habitFeed.updateHabit(habit)

    fun deleteHabit(habit: Habit) = habitFeed.deleteHabit(habit)

    // --- Filter & Group Options ---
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

    fun setFilterProjectId(projectId: String?) {
        _filterProjectId.value = projectId
        viewModelScope.launch {
            settingsRepository.updateFilterProjectId(projectId)
        }
    }

    fun setGroupByOption(option: GroupByOption) {
        _groupByOption.value = option
        viewModelScope.launch {
            settingsRepository.updateGroupByOption(option.name)
        }
    }

    fun clearTaskFilters() {
        _filterStartDate.value = null
        _filterEndDate.value = null
        _filterStatus.value = null
        _filterPriority.value = null
        _filterProjectId.value = null
        _groupByOption.value = GroupByOption.NONE
        viewModelScope.launch {
            settingsRepository.clearAllTaskFiltersAndGroupBy()
        }
    }

    fun updateThemePreference(themeValue: String) {
        viewModelScope.launch {
            settingsRepository.updateThemePreference(themeValue)
        }
    }

    fun updateDailyRituals(enabled: Boolean) = settingsRepository.updateDailyRituals(enabled)

    fun updateTimeFormat(use24HourTime: Boolean) = settingsRepository.updateTimeFormat(use24HourTime)

    fun updateFocusLayoutPreference(layout: String) {
        viewModelScope.launch { settingsRepository.updateFocusLayoutPreference(layout) }
    }

    // ── MOCK / SEED DATA (for quick UI testing) ──────────────────
    fun seedMockData() {
        val today     = LocalDate.now().toString()
        val yesterday = LocalDate.now().minusDays(1).toString()
        val tomorrow  = LocalDate.now().plusDays(1).toString()
        val twoDaysAgo = LocalDate.now().minusDays(2).toString()

        viewModelScope.launch {
            // Projects — create and grab the returned id
            val proj1 = projectRepository.createProject("Mobile App Redesign", "Revamp the entire UI/UX", "#6366F1")
            val proj2 = projectRepository.createProject("Fitness Goals", "30-day transformation plan", "#10B981")
            val p1 = proj1.id
            val p2 = proj2.id

            // Tasks — today
            appRepository.createTask("Design new onboarding flow", "Wireframes + prototypes", today, today, p1, "High")
            appRepository.createTask("Write unit tests for auth", null, today, today, p1, "Medium")
            appRepository.createTask("Morning run 5K", "Track pace with watch", today, today, p2, "Low")

            // Tasks — overdue
            appRepository.createTask("Submit weekly report", "Send to manager", twoDaysAgo, twoDaysAgo, null, "High")
            appRepository.createTask("Review pull requests", null, yesterday, yesterday, p1, "Medium")

            // Tasks — upcoming
            appRepository.createTask("Team sprint planning", "Q4 roadmap review", tomorrow, tomorrow, p1, "High")

            // Habits (2 done today, 2 pending)
            habitRepository.insertHabit(Habit(name = "Drink 2L water",       streak = 5,  lastCompletionDate = today))
            habitRepository.insertHabit(Habit(name = "Read 20 pages",         streak = 12, lastCompletionDate = today))
            habitRepository.insertHabit(Habit(name = "10-min meditation",      streak = 3))
            habitRepository.insertHabit(Habit(name = "No sugar after 8pm",     streak = 7))

            // Notes
            noteRepository.createNote("App design ideas",  "Consider bottom sheets for quick actions. Blur effects on modals. Micro-animations on state changes.", p1, null, "#BAE6FD")
            noteRepository.createNote("Gym plan",          "Mon: chest + triceps\nWed: back + biceps\nFri: legs", p2, null, "#BBF7D0")
            noteRepository.createNote("Shopping list",     "Milk, eggs, protein powder, bananas, oats", null, null, null)
        }
    }
}
