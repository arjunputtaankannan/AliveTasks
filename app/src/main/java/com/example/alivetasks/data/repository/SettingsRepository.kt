package com.example.alivetasks.data.repository

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import com.example.alivetasks.ui.theme.GlassBackground
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

private fun normalizeTaskLayoutMode(mode: String?): String = when (mode?.uppercase()) {
    "EISENHOWER" -> "EISENHOWER"
    "CALENDAR" -> "CALENDAR"
    else -> "LIST"
}

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("alive_tasks_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_APP_THEME = "app_theme"
        private const val KEY_DAILY_RITUALS = "daily_rituals_enabled"
        private const val KEY_AUTO_SCROLL_OPEN_TASK = "auto_scroll_open_task"

        internal fun dailyRitualsEnabled(context: Context): Boolean =
            context.getSharedPreferences("alive_tasks_prefs", Context.MODE_PRIVATE).getBoolean(KEY_DAILY_RITUALS, true)

        private const val KEY_USE_24_HOUR_TIME = "use_24_hour_time"
        private const val KEY_FOCUS_LAYOUT = "focus_layout"
        private const val KEY_ACCENT_COLOR_HEX = "accent_color_hex"
        private const val KEY_FILTER_START_DATE = "filter_start_date"
        private const val KEY_FILTER_END_DATE = "filter_end_date"
        private const val KEY_FILTER_STATUS = "filter_status"
        private const val KEY_FILTER_PRIORITY = "filter_priority"
        private const val KEY_FILTER_PROJECT_ID = "filter_project_id"
        private const val KEY_GROUP_BY_OPTION = "group_by_option"
        private const val KEY_TODOS_LAYOUT_MODE = "todos_layout_mode"
        private const val KEY_TODOS_QUICK_FILTER = "todos_quick_filter"
        private const val KEY_CALENDAR_VIEW_MODE = "calendar_view_mode"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_HAS_PROMPTED_NAME = "has_prompted_name"
        private const val KEY_DEFAULT_LAUNCH_TAB = "default_launch_tab"
        private const val KEY_UI_ANIMATIONS_ENABLED = "ui_animations_enabled"
        private const val KEY_NOTES_PANEL_FILTERS = "notes_panel_filters"
        private const val KEY_NOTES_PANEL_PROJECT_FILTERS = "notes_panel_project_filters"
        private const val KEY_RECENT_NOTE_SEARCHES = "recent_note_searches"
        private const val KEY_NOTES_SORT = "notes_sort"
        private const val KEY_NOTES_NEWEST_FIRST = "notes_newest_first"
        private const val KEY_NOTES_LAYOUT = "notes_layout"
        private const val KEY_PROJECT_RELATED_LAYOUT = "project_related_layout"
        private const val KEY_NOTES_QUICK_FILTER = "notes_quick_filter"
    }

    private val _uiAnimationsEnabledFlow = MutableStateFlow(
        prefs.getBoolean(KEY_UI_ANIMATIONS_ENABLED, true)
    )
    val uiAnimationsEnabledFlow: StateFlow<Boolean> = _uiAnimationsEnabledFlow.asStateFlow()

    private val _defaultLaunchTabFlow = MutableStateFlow(
        prefs.getString(KEY_DEFAULT_LAUNCH_TAB, "home") ?: "home"
    )
    val defaultLaunchTabFlow: StateFlow<String> = _defaultLaunchTabFlow.asStateFlow()

    private val _userNameFlow = MutableStateFlow(
        prefs.getString(KEY_USER_NAME, "") ?: ""
    )
    val userNameFlow: StateFlow<String> = _userNameFlow.asStateFlow()

    private val _hasPromptedNameFlow = MutableStateFlow(
        prefs.getBoolean(KEY_HAS_PROMPTED_NAME, false)
    )
    val hasPromptedNameFlow: StateFlow<Boolean> = _hasPromptedNameFlow.asStateFlow()

    private val _themePreferenceFlow = MutableStateFlow(
        prefs.getString(KEY_APP_THEME, ThemePreference.SYSTEM.value) ?: ThemePreference.SYSTEM.value
    )
    val themePreferenceFlow: StateFlow<String> = _themePreferenceFlow.asStateFlow()
    private val _homeWallpaper = MutableStateFlow(prefs.getString("home_wallpaper", null))
    val homeWallpaper = _homeWallpaper.asStateFlow()

    private val _glassBackground = MutableStateFlow(GlassBackground.fromKey(prefs.getString("glass_background", null)))
    internal val glassBackground = _glassBackground.asStateFlow()

    internal fun updateGlassBackground(background: GlassBackground) {
        prefs.edit().putString("glass_background", background.name).apply()
        _glassBackground.value = background
    }

    private val _glassFinish = MutableStateFlow((prefs.all["glass_finish"] as? Number)?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 2f) ?: 1f)
    val glassFinish = _glassFinish.asStateFlow()

    fun updateGlassFinish(value: Float) {
        _glassFinish.value = value.coerceIn(0f, 2f)
    }

    fun saveGlassFinish() {
        prefs.edit().putFloat("glass_finish", _glassFinish.value).apply()
    }

    private val _wallpaperOpacity = MutableStateFlow(prefs.getFloat("wallpaper_opacity", 1f).coerceIn(0f, 1f))
    val wallpaperOpacity = _wallpaperOpacity.asStateFlow()

    fun updateWallpaperOpacity(value: Float) {
        _wallpaperOpacity.value = value.coerceIn(0f, 1f)
    }

    fun saveWallpaperOpacity() {
        prefs.edit().putFloat("wallpaper_opacity", _wallpaperOpacity.value).apply()
    }

    private val _overlayGlassFinish = MutableStateFlow(prefs.getFloat("overlay_glass_finish", 2f).coerceIn(0f, 2f))
    val overlayGlassFinish = _overlayGlassFinish.asStateFlow()

    fun updateOverlayGlassFinish(value: Float) {
        _overlayGlassFinish.value = value.coerceIn(0f, 2f)
    }

    fun saveOverlayGlassFinish() {
        prefs.edit().putFloat("overlay_glass_finish", _overlayGlassFinish.value).apply()
    }

    private val _overlayWallpaperOpacity = MutableStateFlow(prefs.getFloat("overlay_wallpaper_opacity", .10f).coerceIn(0f, 1f))
    val overlayWallpaperOpacity = _overlayWallpaperOpacity.asStateFlow()

    fun updateOverlayWallpaperOpacity(value: Float) {
        _overlayWallpaperOpacity.value = value.coerceIn(0f, 1f)
    }

    fun saveOverlayWallpaperOpacity() {
        prefs.edit().putFloat("overlay_wallpaper_opacity", _overlayWallpaperOpacity.value).apply()
    }

    fun updateHomeWallpaper(uri: String?) {
        prefs.edit().putString("home_wallpaper", uri).apply()
        _homeWallpaper.value = uri
    }

    private val _dailyRitualLayout = MutableStateFlow(if (prefs.getString("daily_ritual_layout", "Cards") == "List") "List" else "Cards")
    val dailyRitualLayout = _dailyRitualLayout.asStateFlow()

    private val _compactHome = MutableStateFlow(prefs.getBoolean("compact_home", false))
    val compactHome = _compactHome.asStateFlow()

    fun updateCompactHome(enabled: Boolean) {
        prefs.edit().putBoolean("compact_home", enabled).apply()
        _compactHome.value = enabled
    }

    private val _autoScrollOpenTask = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SCROLL_OPEN_TASK, true))
    val autoScrollOpenTask = _autoScrollOpenTask.asStateFlow()

    fun updateAutoScrollOpenTask(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SCROLL_OPEN_TASK, enabled).apply()
        _autoScrollOpenTask.value = enabled
    }

    private val _dailyRitualsEnabled: MutableStateFlow<Boolean> =
        MutableStateFlow(SettingsRepository.dailyRitualsEnabled(context))
    val dailyRitualsEnabled: StateFlow<Boolean> = _dailyRitualsEnabled.asStateFlow()

    private val _collapseTaskGroupsByDefault = MutableStateFlow(prefs.getBoolean("collapse_task_groups_by_default", false))
    val collapseTaskGroupsByDefault = _collapseTaskGroupsByDefault.asStateFlow()

    fun updateCollapseTaskGroupsByDefault(enabled: Boolean) {
        prefs.edit().putBoolean("collapse_task_groups_by_default", enabled).apply()
        _collapseTaskGroupsByDefault.value = enabled
    }

    private val _use24HourTime = MutableStateFlow(prefs.getBoolean(KEY_USE_24_HOUR_TIME, true))
    val use24HourTime = _use24HourTime.asStateFlow()

    private val _focusLayoutPreferenceFlow = MutableStateFlow(prefs.getString(KEY_FOCUS_LAYOUT, "D3_D4") ?: "D3_D4")
    val focusLayoutPreferenceFlow: StateFlow<String> = _focusLayoutPreferenceFlow.asStateFlow()

    private val _accentColorHexFlow = MutableStateFlow(
        prefs.getString(KEY_ACCENT_COLOR_HEX, "#2563EB") ?: "#2563EB"
    )
    val accentColorHexFlow: StateFlow<String> = _accentColorHexFlow.asStateFlow()

    private val _filterStartDateFlow = MutableStateFlow<Long?>(
        if (prefs.contains(KEY_FILTER_START_DATE)) prefs.getLong(KEY_FILTER_START_DATE, 0L) else null
    )
    val filterStartDateFlow: StateFlow<Long?> = _filterStartDateFlow.asStateFlow()

    private val _filterEndDateFlow = MutableStateFlow<Long?>(
        if (prefs.contains(KEY_FILTER_END_DATE)) prefs.getLong(KEY_FILTER_END_DATE, 0L) else null
    )
    val filterEndDateFlow: StateFlow<Long?> = _filterEndDateFlow.asStateFlow()

    private val _filterStatusFlow = MutableStateFlow(prefs.getString(KEY_FILTER_STATUS, null))
    val filterStatusFlow: StateFlow<String?> = _filterStatusFlow.asStateFlow()

    private val _filterPriorityFlow = MutableStateFlow(prefs.getString(KEY_FILTER_PRIORITY, null))
    val filterPriorityFlow: StateFlow<String?> = _filterPriorityFlow.asStateFlow()

    private val _filterProjectIdFlow = MutableStateFlow(prefs.getString(KEY_FILTER_PROJECT_ID, null))
    val filterProjectIdFlow: StateFlow<String?> = _filterProjectIdFlow.asStateFlow()

    private val _groupByOptionFlow = MutableStateFlow(prefs.getString(KEY_GROUP_BY_OPTION, null))
    val groupByOptionFlow: StateFlow<String?> = _groupByOptionFlow.asStateFlow()

    private val rawTodosLayoutMode = prefs.getString(KEY_TODOS_LAYOUT_MODE, "LIST") ?: "LIST"
    private val _todosLayoutModeFlow = MutableStateFlow(normalizeTaskLayoutMode(rawTodosLayoutMode))
    val todosLayoutModeFlow: StateFlow<String> = _todosLayoutModeFlow.asStateFlow()

    init {
        // Older builds persisted KANBAN. Migrate it to the retained List view.
        if (rawTodosLayoutMode != _todosLayoutModeFlow.value) {
            prefs.edit().putString(KEY_TODOS_LAYOUT_MODE, _todosLayoutModeFlow.value).apply()
        }
    }

    private val _todosQuickFilterFlow = MutableStateFlow(
        prefs.getString(KEY_TODOS_QUICK_FILTER, "ALL") ?: "ALL"
    )
    val todosQuickFilterFlow: StateFlow<String> = _todosQuickFilterFlow.asStateFlow()

    private val _notesPanelFiltersFlow = MutableStateFlow(
        prefs.getStringSet(KEY_NOTES_PANEL_FILTERS, setOf("Favorites", "No project"))?.toSet()
            ?: setOf("Favorites", "No project")
    )
    val notesPanelFiltersFlow: StateFlow<Set<String>> = _notesPanelFiltersFlow.asStateFlow()

    private val _notesPanelProjectFiltersFlow = MutableStateFlow(
        prefs.getStringSet(KEY_NOTES_PANEL_PROJECT_FILTERS, emptySet())?.toSet() ?: emptySet()
    )
    val notesPanelProjectFiltersFlow: StateFlow<Set<String>> = _notesPanelProjectFiltersFlow.asStateFlow()

    private val _notesSortFlow = MutableStateFlow(prefs.getString(KEY_NOTES_SORT, "Updated") ?: "Updated")
    val notesSortFlow: StateFlow<String> = _notesSortFlow.asStateFlow()

    private val _notesNewestFirstFlow = MutableStateFlow(prefs.getBoolean(KEY_NOTES_NEWEST_FIRST, true))
    val notesNewestFirstFlow: StateFlow<Boolean> = _notesNewestFirstFlow.asStateFlow()

    private val _notesLayoutFlow = MutableStateFlow(prefs.getString(KEY_NOTES_LAYOUT, "GRID") ?: "GRID")
    val notesLayoutFlow: StateFlow<String> = _notesLayoutFlow.asStateFlow()

    private val _projectRelatedLayoutFlow = MutableStateFlow(
        prefs.getString(KEY_PROJECT_RELATED_LAYOUT, "LIST") ?: "LIST"
    )
    val projectRelatedLayoutFlow: StateFlow<String> = _projectRelatedLayoutFlow.asStateFlow()

    private val _notesQuickFilterFlow = MutableStateFlow(prefs.getString(KEY_NOTES_QUICK_FILTER, "All") ?: "All")
    val notesQuickFilterFlow: StateFlow<String> = _notesQuickFilterFlow.asStateFlow()

    private val _recentSearchesFlow = MutableStateFlow(
        prefs.getString(KEY_RECENT_NOTE_SEARCHES, null)?.split('\n')?.filter(String::isNotBlank).orEmpty()
    )
    val recentSearchesFlow: StateFlow<List<String>> = _recentSearchesFlow.asStateFlow()

    fun updateNotesPanelFilters(filters: Set<String>) {
        val safeFilters = filters.toSet()
        prefs.edit().putStringSet(KEY_NOTES_PANEL_FILTERS, safeFilters).apply()
        _notesPanelFiltersFlow.value = safeFilters
    }

    fun updateNotesPanelProjectFilters(projectIds: Set<String>) {
        val safeProjectIds = projectIds.toSet()
        prefs.edit().putStringSet(KEY_NOTES_PANEL_PROJECT_FILTERS, safeProjectIds).apply()
        _notesPanelProjectFiltersFlow.value = safeProjectIds
    }

    fun updateNotesSort(sort: String) {
        val safeSort = sort.takeIf { it in setOf("Updated", "Created", "Title", "Project") } ?: "Updated"
        prefs.edit().putString(KEY_NOTES_SORT, safeSort).apply()
        _notesSortFlow.value = safeSort
    }

    fun updateNotesNewestFirst(newestFirst: Boolean) {
        prefs.edit().putBoolean(KEY_NOTES_NEWEST_FIRST, newestFirst).apply()
        _notesNewestFirstFlow.value = newestFirst
    }

    fun updateNotesLayout(layout: String) {
        val safeLayout = layout.takeIf { it == "GRID" || it == "LIST" } ?: "GRID"
        prefs.edit().putString(KEY_NOTES_LAYOUT, safeLayout).apply()
        _notesLayoutFlow.value = safeLayout
    }

    fun updateProjectRelatedLayout(layout: String) {
        val safeLayout = layout.takeIf { it == "GRID" || it == "LIST" } ?: "LIST"
        prefs.edit().putString(KEY_PROJECT_RELATED_LAYOUT, safeLayout).apply()
        _projectRelatedLayoutFlow.value = safeLayout
    }

    fun updateNotesQuickFilter(filter: String) {
        val safeFilter = filter.takeIf { it in setOf("All", "Favorites", "Vault", "Locked", "Reminders") } ?: "All"
        prefs.edit().putString(KEY_NOTES_QUICK_FILTER, safeFilter).apply()
        _notesQuickFilterFlow.value = safeFilter
    }

    fun addRecentSearch(query: String) {
        val normalized = query.trim().replace('\n', ' ').take(100)
        if (normalized.length < 2) return
        val updated = (_recentSearchesFlow.value.filterNot { it.equals(normalized, ignoreCase = true) } + normalized).takeLast(8)
        prefs.edit().putString(KEY_RECENT_NOTE_SEARCHES, updated.joinToString("\n")).apply()
        _recentSearchesFlow.value = updated
    }

    fun clearRecentSearches() {
        prefs.edit().remove(KEY_RECENT_NOTE_SEARCHES).apply()
        _recentSearchesFlow.value = emptyList()
    }

    /** Compatibility aliases for callers compiled against the old Notes-only search names. */
    val recentNoteSearchesFlow: StateFlow<List<String>> get() = recentSearchesFlow
    fun addRecentNoteSearch(query: String) = addRecentSearch(query)
    fun clearRecentNoteSearches() = clearRecentSearches()

    private val _calendarViewModeFlow = MutableStateFlow(
        prefs.getString(KEY_CALENDAR_VIEW_MODE, "MONTH_GRID") ?: "MONTH_GRID"
    )
    val calendarViewModeFlow: StateFlow<String> = _calendarViewModeFlow.asStateFlow()

    suspend fun updateTodosLayoutMode(mode: String) {
        val normalized = normalizeTaskLayoutMode(mode)
        prefs.edit().putString(KEY_TODOS_LAYOUT_MODE, normalized).apply()
        _todosLayoutModeFlow.value = normalized
    }

    suspend fun updateTodosQuickFilter(filter: String) {
        prefs.edit().putString(KEY_TODOS_QUICK_FILTER, filter).apply()
        _todosQuickFilterFlow.value = filter
    }

    suspend fun updateDefaultLaunchTab(tab: String) {
        prefs.edit().putString(KEY_DEFAULT_LAUNCH_TAB, tab).apply()
        _defaultLaunchTabFlow.value = tab
    }

    suspend fun updateCalendarViewMode(mode: String) {
        prefs.edit().putString(KEY_CALENDAR_VIEW_MODE, mode).apply()
        _calendarViewModeFlow.value = mode
    }

    suspend fun updateUserName(name: String) {
        val trimmed = name.trim()
        prefs.edit().putString(KEY_USER_NAME, trimmed).apply()
        _userNameFlow.value = trimmed
    }

    suspend fun setHasPromptedName(prompted: Boolean) {
        prefs.edit().putBoolean(KEY_HAS_PROMPTED_NAME, prompted).apply()
        _hasPromptedNameFlow.value = prompted
    }

    suspend fun updateUiAnimationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_UI_ANIMATIONS_ENABLED, enabled).apply()
        _uiAnimationsEnabledFlow.value = enabled
    }

    suspend fun updateThemePreference(themePreference: String) {
        prefs.edit().putString(KEY_APP_THEME, themePreference).apply()
        _themePreferenceFlow.value = themePreference
    }

    fun updateDailyRitualLayout(layout: String) {
        val value = if (layout == "List") "List" else "Cards"
        prefs.edit().putString("daily_ritual_layout", value).apply()
        _dailyRitualLayout.value = value
    }

    fun updateDailyRituals(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DAILY_RITUALS, enabled).apply()
        _dailyRitualsEnabled.value = enabled
        val manager = AppWidgetManager.getInstance(context)
        val ids = com.example.alivetasks.widget.NoteWidgetProvider.widgetIds(context, manager)
        if (ids.isNotEmpty()) manager.notifyAppWidgetViewDataChanged(ids, com.example.alivetasks.R.id.widget_note_list_view)
    }

    fun updateTimeFormat(use24HourTime: Boolean) {
        prefs.edit().putBoolean(KEY_USE_24_HOUR_TIME, use24HourTime).apply()
        _use24HourTime.value = use24HourTime
    }

    suspend fun updateFocusLayoutPreference(layout: String) {
        prefs.edit().putString(KEY_FOCUS_LAYOUT, layout).apply()
        _focusLayoutPreferenceFlow.value = layout
    }

    suspend fun updateAccentColorHex(hex: String) {
        prefs.edit().putString(KEY_ACCENT_COLOR_HEX, hex).apply()
        _accentColorHexFlow.value = hex
        notifyWidgets()
    }

    internal fun resetPreferences() {
        val editor = prefs.edit()
        prefs.all.keys.filterNot { it == KEY_USER_NAME || it == KEY_HAS_PROMPTED_NAME }
            .forEach { editor.remove(it) }
        editor.apply()

        _uiAnimationsEnabledFlow.value = true
        _defaultLaunchTabFlow.value = "home"
        _themePreferenceFlow.value = ThemePreference.SYSTEM.value
        _homeWallpaper.value = null
        _glassBackground.value = GlassBackground.fromKey(null)
        _glassFinish.value = 1f
        _wallpaperOpacity.value = 1f
        _overlayGlassFinish.value = 2f
        _overlayWallpaperOpacity.value = .10f
        _dailyRitualLayout.value = "Cards"
        _compactHome.value = false
        _autoScrollOpenTask.value = true
        _dailyRitualsEnabled.value = true
        _collapseTaskGroupsByDefault.value = false
        _use24HourTime.value = true
        _focusLayoutPreferenceFlow.value = "D3_D4"
        _accentColorHexFlow.value = "#2563EB"
        _filterStartDateFlow.value = null
        _filterEndDateFlow.value = null
        _filterStatusFlow.value = null
        _filterPriorityFlow.value = null
        _filterProjectIdFlow.value = null
        _groupByOptionFlow.value = null
        _todosLayoutModeFlow.value = "LIST"
        _todosQuickFilterFlow.value = "ALL"
        _notesPanelFiltersFlow.value = setOf("Favorites", "No project")
        _notesPanelProjectFiltersFlow.value = emptySet()
        _notesSortFlow.value = "Updated"
        _notesNewestFirstFlow.value = true
        _notesLayoutFlow.value = "GRID"
        _projectRelatedLayoutFlow.value = "LIST"
        _notesQuickFilterFlow.value = "All"
        _recentSearchesFlow.value = emptyList()
        _calendarViewModeFlow.value = "MONTH_GRID"
        notifyWidgets()
    }

    private fun notifyWidgets() {
        try {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            for (component in com.example.alivetasks.widget.TaskWidgetProvider.components(context)) {
                val ids = appWidgetManager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    context.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .setComponent(component).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids))
                }
            }
        } catch (e: Exception) {}
    }

    suspend fun updateFilterStartDate(startDate: Long?) {
        if (startDate == null) prefs.edit().remove(KEY_FILTER_START_DATE).apply()
        else prefs.edit().putLong(KEY_FILTER_START_DATE, startDate).apply()
        _filterStartDateFlow.value = startDate
    }

    suspend fun updateFilterEndDate(endDate: Long?) {
        if (endDate == null) prefs.edit().remove(KEY_FILTER_END_DATE).apply()
        else prefs.edit().putLong(KEY_FILTER_END_DATE, endDate).apply()
        _filterEndDateFlow.value = endDate
    }

    suspend fun updateFilterStatus(status: String?) {
        if (status == null) prefs.edit().remove(KEY_FILTER_STATUS).apply()
        else prefs.edit().putString(KEY_FILTER_STATUS, status).apply()
        _filterStatusFlow.value = status
    }

    suspend fun updateFilterPriority(priority: String?) {
        if (priority == null) prefs.edit().remove(KEY_FILTER_PRIORITY).apply()
        else prefs.edit().putString(KEY_FILTER_PRIORITY, priority).apply()
        _filterPriorityFlow.value = priority
    }

    suspend fun updateFilterProjectId(projectId: String?) {
        if (projectId == null) prefs.edit().remove(KEY_FILTER_PROJECT_ID).apply()
        else prefs.edit().putString(KEY_FILTER_PROJECT_ID, projectId).apply()
        _filterProjectIdFlow.value = projectId
    }

    suspend fun updateGroupByOption(groupByOption: String?) {
        if (groupByOption == null) prefs.edit().remove(KEY_GROUP_BY_OPTION).apply()
        else prefs.edit().putString(KEY_GROUP_BY_OPTION, groupByOption).apply()
        _groupByOptionFlow.value = groupByOption
    }

    suspend fun clearAllTaskFiltersAndGroupBy() {
        prefs.edit()
            .remove(KEY_FILTER_START_DATE)
            .remove(KEY_FILTER_END_DATE)
            .remove(KEY_FILTER_STATUS)
            .remove(KEY_FILTER_PRIORITY)
            .remove(KEY_FILTER_PROJECT_ID)
            .remove(KEY_GROUP_BY_OPTION)
            .apply()
        _filterStartDateFlow.value = null
        _filterEndDateFlow.value = null
        _filterStatusFlow.value = null
        _filterPriorityFlow.value = null
        _filterProjectIdFlow.value = null
        _groupByOptionFlow.value = null
    }
}
