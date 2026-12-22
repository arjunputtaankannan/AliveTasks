package com.example.alivetasks

import com.example.alivetasks.data.model.TaskNoteChange
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alivetasks.data.backup.DataBackupManager
import com.example.alivetasks.util.DateUtils
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectAttachment
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.repository.AppRepository
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.data.repository.TaskCompletionUndo
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.text.ParseException
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject

enum class GroupByOption {
    NONE, DATE, PROJECT, STATUS, PRIORITY
}

enum class CalendarViewMode {
    AGENDA, FULL_WEEK, MONTH_GRID, TIMELINE
}

data class NotesFeedState(
    val notes: List<NoteWithRelatedNames> = emptyList(),
    val loaded: Boolean = false,
    val previews: Map<String, String> = emptyMap()
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val appRepository: AppRepository,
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

    // --- Tasks StateFlows (Optimized: single Room query with reactive in-memory derivation) ---
    internal sealed interface DayTaskFeed {
        data object Loading : DayTaskFeed
        data object Failed : DayTaskFeed
        data class Ready(val tasks: List<TaskWithRelatedNames>) : DayTaskFeed
    }

    private val taskReadAttempt = MutableStateFlow(0)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    internal val dayTaskFeed: StateFlow<DayTaskFeed> = taskReadAttempt.flatMapLatest {
        appRepository.observeAllTasks()
            .map<List<TaskWithRelatedNames>, DayTaskFeed> { DayTaskFeed.Ready(it) }
            .onStart { emit(DayTaskFeed.Loading) }
            .catch { error ->
                Log.e("MainViewModel", "Could not load tasks", error)
                emit(DayTaskFeed.Failed)
            }
    }.flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DayTaskFeed.Loading)

    internal fun retryTaskRead() { taskReadAttempt.update { it + 1 } }

    val allTasks: StateFlow<List<TaskWithRelatedNames>> = dayTaskFeed
        .filterIsInstance<DayTaskFeed.Ready>()
        .map { it.tasks }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasksDue: StateFlow<List<TaskWithRelatedNames>> = combine(allTasks, currentDateFlow) { tasks, today ->
        tasks.filter { item ->
            val start = item.task.dueStartDate
            val end = item.task.dueEndDate
            !start.isNullOrBlank() && if (!end.isNullOrBlank()) end < today
            else start < today
        }.sortedBy { it.task.dueStartDate }
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val todayTasks: StateFlow<List<TaskWithRelatedNames>> = combine(allTasks, currentDateFlow) { tasks, today ->
        tasks.filter { item ->
            val start = item.task.dueStartDate
            val end = item.task.dueEndDate ?: start
            !start.isNullOrBlank() && start <= today && (!end.isNullOrBlank() && today <= end)
        }.sortedBy { it.task.dueStartDate }
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val upcomingTasks: StateFlow<List<TaskWithRelatedNames>> = combine(allTasks, currentDateFlow) { tasks, today ->
        tasks.filter { item ->
            val start = item.task.dueStartDate
            !start.isNullOrBlank() && start > today
        }.sortedBy { it.task.dueStartDate }
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasksNoDueDate: StateFlow<List<TaskWithRelatedNames>> = allTasks.map { tasks ->
        tasks.filter { it.task.dueStartDate.isNullOrBlank() }
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val overdueTasks: StateFlow<List<TaskWithRelatedNames>> = combine(allTasks, currentDateFlow) { tasks, todayStr ->
        tasks.filter {
            it.task.status != "Done" &&
                    !it.task.dueStartDate.isNullOrBlank() &&
                    it.task.dueStartDate < todayStr
        }
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val overcrossedTasks: StateFlow<List<TaskWithRelatedNames>> = allTasks.map { tasks ->
        tasks.filter {
            it.task.status != "Done" && it.task.rescheduleCount >= 3
        }.sortedByDescending { it.task.rescheduleCount }
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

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

    // --- Projects StateFlows ---
    val projectsWithStats: StateFlow<List<ProjectWithStats>> = appRepository.observeProjectsWithStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val archivedProjectsWithStats: StateFlow<List<ProjectWithStats>> = appRepository.observeArchivedProjectsWithStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val projectMilestones: StateFlow<List<ProjectMilestone>> = appRepository.observeAllProjectMilestones()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val projects: StateFlow<List<Project>> = appRepository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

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
    val recentNotes: StateFlow<List<NoteWithRelatedNames>> = appRepository.observeRecentNotes()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeNoteCount: StateFlow<Int> = appRepository.observeActiveNoteCount()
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

    // Keep the Notes collection stable while search is open. Previously this feed
    // switched to a query-only Room flow for every keystroke, then briefly rendered
    // those few matches as the Notes home grid when Back cleared the query. The full
    // collection lets the search screen filter locally without replacing home data.
    val notesFeed: StateFlow<NotesFeedState> = appRepository.observeAllNotes()
        .map { rows ->
            NotesFeedState(
                notes = rows,
                loaded = true,
                previews = rows.associate { item -> item.note.id to noteListPreview(item.note.content) }
            )
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NotesFeedState())

    val notes: StateFlow<List<NoteWithRelatedNames>> = notesFeed
        .map { it.notes }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notesLoaded: StateFlow<Boolean> = notesFeed
        .map { it.loaded }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    private fun noteListPreview(content: String): String {
        content.lineSequence().forEach { raw ->
            var line = raw.trimStart()
            when {
                line.startsWith('#') -> line = line.dropWhile { it == '#' }.trimStart()
                line.startsWith("[x]", true) || line.startsWith("[ ]") -> line = line.drop(3).trimStart()
                line.startsWith('-') || line.startsWith('*') -> line = line.drop(1).trimStart()
            }
            if (line.isNotBlank()) return line.trim().take(250)
        }
        return ""
    }

    // --- Habits StateFlow ---
    val habits: StateFlow<List<Habit>> = appRepository.observeHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Recently Deleted / Trash StateFlows ---
    val deletedTasks: StateFlow<List<TaskWithRelatedNames>> = appRepository.observeDeletedTasks()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val deletedNotes: StateFlow<List<NoteWithRelatedNames>> = appRepository.observeDeletedNotes()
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
    val floatingNavEnabled = settingsRepository.floatingNavEnabled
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
                _sampleWorkspaceAvailable.value = appRepository.hasSampleWorkspace()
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
            runCatching { appRepository.loadSampleWorkspace() }
                .onSuccess { added ->
                    _sampleWorkspaceAvailable.value = appRepository.hasSampleWorkspace()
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
            runCatching { appRepository.clearSampleWorkspace() }
                .onSuccess { removed ->
                    _sampleWorkspaceAvailable.value = appRepository.hasSampleWorkspace()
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
            val matchesProject = projectId == null || task.projectId == projectId
            matchesDate && matchesStatus && matchesPriority && matchesProject
        }

        when (groupBy) {
            GroupByOption.NONE -> mapOf("All Tasks" to filtered.sortedByDescending { it.task.createdTime })
            GroupByOption.DATE -> filtered.groupBy { DateUtils.formatMillisToDisplayDate(DateUtils.parseUTCStringToMillis(it.task.dueStartDate)) }
                .mapValues { entry -> entry.value.sortedByDescending { it.task.createdTime } }
                .toSortedMap(compareByDescending { displayDateKey ->
                    if (displayDateKey == "Not set") {
                        Long.MIN_VALUE
                    } else {
                        val parser = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).apply {
                            timeZone = TimeZone.getDefault()
                        }
                        try {
                            parser.parse(displayDateKey)?.time ?: Long.MIN_VALUE
                        } catch (e: ParseException) {
                            Long.MIN_VALUE
                        }
                    }
                })
            GroupByOption.PROJECT -> filtered.groupBy { it.projectName ?: "No Project" }
                .mapValues { entry -> entry.value.sortedByDescending { it.task.createdTime } }
                .toSortedMap()
            GroupByOption.STATUS -> filtered.groupBy { it.task.status }
                .mapValues { entry -> entry.value.sortedByDescending { it.task.createdTime } }
                .toSortedMap()
            GroupByOption.PRIORITY -> filtered.groupBy { it.task.priority }
                .mapValues { entry -> entry.value.sortedByDescending { it.task.createdTime } }
                .toSortedMap()
        }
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
        onSaved: ((Boolean) -> Unit)? = null
    ) {
        saveTask(onSaved) {
            appRepository.createTask(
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
                emoji = emoji
            )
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
                noteChange = noteChange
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
        viewModelScope.launch {
            val task = allTasks.value.find { it.task.id == taskId }?.task ?: return@launch
            val currentSubtasks = task.subtasks
            val updatedSubtasks = currentSubtasks.map {
                if (it.id == subtaskId) it.copy(isDone = !it.isDone) else it
            }
            appRepository.updateTaskSubtasks(
                taskId = taskId,
                subtasksJson = com.example.alivetasks.data.model.SubtaskHelper.toJson(updatedSubtasks)
            )
        }
    }

    fun setDayThreadSchedule(
        taskId: String, date: String?, start: String?, end: String?,
        endDate: String? = null, repeatRule: String? = null, onSaved: (Boolean) -> Unit
    ) {
        saveTask(onSaved) { appRepository.setDayThreadSchedule(taskId, date, start, end, endDate, repeatRule) }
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
    suspend fun createLinkedProject(name: String, description: String?, endDate: String?, taskIds: Set<String>, emoji: String?) {
        appRepository.createProject(name, description, endDate = endDate, linkedTaskIds = taskIds, emoji = emoji)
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
            appRepository.createProject(name, description, colorHex, iconName, startDate, endDate, startTime, endTime, priority, status)
        }
    }

    suspend fun saveProjectDetails(project: Project, initial: Set<String>, selected: Set<String>) =
        appRepository.saveProjectDetails(project, selected - initial, initial - selected)

    fun updateProject(project: Project) {
        viewModelScope.launch {
            appRepository.updateProject(project)
        }
    }

    fun saveProject(project: Project, isNew: Boolean) {
        viewModelScope.launch {
            if (isNew) appRepository.insertProject(project) else appRepository.updateProject(project)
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
            appRepository.saveProjectDraft(project, isNew, taskIds, noteIds, milestones, attachments)
            onSaved()
        }
    }

    fun linkNoteToTask(noteId: String, taskId: String, onSaved: (Boolean) -> Unit) {
        saveTask(onSaved) { appRepository.linkNoteToTask(noteId, taskId) }
    }

    fun setTaskPriority(taskId: String, priority: String, onSaved: (Boolean) -> Unit) {
        saveTask(onSaved) { appRepository.setTaskPriority(taskId, priority) }
    }

    fun setTaskProject(taskId: String, projectId: String?, onSaved: ((Boolean) -> Unit)? = null) {
        saveTask(onSaved) { appRepository.setTaskProject(taskId, projectId) }
    }

    fun observeProjectMilestones(projectId: String) = appRepository.observeProjectMilestones(projectId)
    fun observeProjectAttachments(projectId: String) = appRepository.observeProjectAttachments(projectId)

    fun saveProjectMilestone(milestone: ProjectMilestone) {
        viewModelScope.launch { appRepository.saveProjectMilestone(milestone) }
    }

    fun updateProjectMilestone(milestone: ProjectMilestone) {
        viewModelScope.launch { appRepository.updateProjectMilestone(milestone) }
    }

    fun toggleProjectMilestone(milestoneId: String, completed: Boolean) {
        viewModelScope.launch { appRepository.toggleProjectMilestone(milestoneId, completed) }
    }

    fun deleteProjectMilestone(milestoneId: String) {
        viewModelScope.launch { appRepository.deleteProjectMilestone(milestoneId) }
    }

    fun saveProjectAttachment(attachment: ProjectAttachment) {
        viewModelScope.launch { appRepository.saveProjectAttachment(attachment) }
    }

    fun deleteProjectAttachment(attachmentId: String) {
        viewModelScope.launch { appRepository.deleteProjectAttachment(attachmentId) }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            appRepository.deleteProject(projectId)
        }
    }

    fun restoreProject(projectId: String) {
        viewModelScope.launch { appRepository.restoreProject(projectId) }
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
            appRepository.createNote(title, content, projectId, taskId, colorHex, reminderTimeMillis, reminderMode, isEncrypted)
        }
    }

    fun updateNote(note: Note) {
        viewModelScope.launch {
            appRepository.updateNote(note)
        }
    }

    suspend fun saveThreadNote(note: Note, isNew: Boolean) {
        if (isNew) appRepository.upsertNoteDraft(note) else appRepository.updateNote(note)
    }

    fun upsertNoteDraft(note: Note) {
        viewModelScope.launch {
            appRepository.upsertNoteDraft(note)
        }
    }

    fun toggleNotePinned(noteId: String, isPinned: Boolean) {
        viewModelScope.launch {
            appRepository.toggleNotePinned(noteId, isPinned)
        }
    }

    fun toggleNoteEncrypted(noteId: String, isEncrypted: Boolean) {
        viewModelScope.launch {
            appRepository.toggleNoteEncrypted(noteId, isEncrypted)
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            appRepository.deleteNote(noteId)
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
            appRepository.restoreNote(noteId)
        }
    }

    fun permanentlyDeleteNote(noteId: String) {
        viewModelScope.launch {
            appRepository.permanentlyDeleteNote(noteId)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            appRepository.emptyAllTrash()
        }
    }

    // --- Habit Actions ---
    fun insertHabit(habitName: String, emoji: String? = null) {
        if (habitName.isBlank()) return
        viewModelScope.launch {
            appRepository.insertHabit(Habit(id = UUID.randomUUID().toString(), name = habitName, emoji = emoji))
        }
    }

    fun updateHabit(habit: Habit) {
        viewModelScope.launch {
            appRepository.updateHabit(habit)
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            appRepository.deleteHabit(habit)
        }
    }

    fun updateHabitCompletionStatus(habitId: String, isDone: Boolean) {
        viewModelScope.launch {
            appRepository.updateHabitCompletionStatus(habitId, isDone)
        }
    }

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
    fun updateFloatingNav(enabled: Boolean) = settingsRepository.updateFloatingNav(enabled)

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
            val proj1 = appRepository.createProject("Mobile App Redesign", "Revamp the entire UI/UX", "#6366F1")
            val proj2 = appRepository.createProject("Fitness Goals", "30-day transformation plan", "#10B981")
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
            appRepository.insertHabit(Habit(name = "Drink 2L water",       streak = 5,  lastCompletionDate = today))
            appRepository.insertHabit(Habit(name = "Read 20 pages",         streak = 12, lastCompletionDate = today))
            appRepository.insertHabit(Habit(name = "10-min meditation",      streak = 3))
            appRepository.insertHabit(Habit(name = "No sugar after 8pm",     streak = 7))

            // Notes
            appRepository.createNote("App design ideas",  "Consider bottom sheets for quick actions. Blur effects on modals. Micro-animations on state changes.", p1, null, "#BAE6FD")
            appRepository.createNote("Gym plan",          "Mon: chest + triceps\nWed: back + biceps\nFri: legs", p2, null, "#BBF7D0")
            appRepository.createNote("Shopping list",     "Milk, eggs, protein powder, bananas, oats", null, null, null)
        }
    }
}
