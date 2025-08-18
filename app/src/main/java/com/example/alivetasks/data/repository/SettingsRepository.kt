package com.example.alivetasks.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.alivetasks.GroupByOption
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private object PreferencesKeys {
        val APP_THEME = stringPreferencesKey("app_theme")
        val LAST_SETTINGS_FULL_SYNC_TIMESTAMP = longPreferencesKey("last_settings_full_sync_timestamp")
        val FILTER_START_DATE = longPreferencesKey("filter_start_date")
        val FILTER_END_DATE = longPreferencesKey("filter_end_date")
        val FILTER_STATUS = stringPreferencesKey("filter_status")
        val FILTER_PRIORITY = stringPreferencesKey("filter_priority")
        val FILTER_PLAN_ID = stringPreferencesKey("filter_plan_id")
        val GROUP_BY_OPTION = stringPreferencesKey("group_by_option")
    }

    val themePreferenceFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.APP_THEME] ?: ThemePreference.SYSTEM.value
        }

    val lastSettingsFullSyncTimeFlow: Flow<Long?> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.LAST_SETTINGS_FULL_SYNC_TIMESTAMP]
        }

    val filterStartDateFlow: Flow<Long?> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.FILTER_START_DATE]
        }

    val filterEndDateFlow: Flow<Long?> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.FILTER_END_DATE]
        }

    val filterStatusFlow: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.FILTER_STATUS]
        }

    val filterPriorityFlow: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.FILTER_PRIORITY]
        }

    val filterPlanIdFlow: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.FILTER_PLAN_ID]
        }

    val groupByOptionFlow: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.GROUP_BY_OPTION]
        }

    suspend fun updateThemePreference(themePreference: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.APP_THEME] = themePreference
        }
    }

    suspend fun updateLastSettingsFullSyncTime(time: Long) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_SETTINGS_FULL_SYNC_TIMESTAMP] = time
        }
    }

    suspend fun clearLastSettingsFullSyncTime() {
        context.dataStore.edit {
            it.remove(PreferencesKeys.LAST_SETTINGS_FULL_SYNC_TIMESTAMP)
        }
    }

    suspend fun updateFilterStartDate(startDate: Long?) {
        context.dataStore.edit { preferences ->
            if (startDate == null) preferences.remove(PreferencesKeys.FILTER_START_DATE)
            else preferences[PreferencesKeys.FILTER_START_DATE] = startDate
        }
    }

    suspend fun updateFilterEndDate(endDate: Long?) {
        context.dataStore.edit { preferences ->
            if (endDate == null) preferences.remove(PreferencesKeys.FILTER_END_DATE)
            else preferences[PreferencesKeys.FILTER_END_DATE] = endDate
        }
    }

    suspend fun updateFilterStatus(status: String?) {
        context.dataStore.edit { preferences ->
            if (status == null) preferences.remove(PreferencesKeys.FILTER_STATUS)
            else preferences[PreferencesKeys.FILTER_STATUS] = status
        }
    }

    suspend fun updateFilterPriority(priority: String?) {
        context.dataStore.edit { preferences ->
            if (priority == null) preferences.remove(PreferencesKeys.FILTER_PRIORITY)
            else preferences[PreferencesKeys.FILTER_PRIORITY] = priority
        }
    }

    suspend fun updateFilterPlanId(planId: String?) {
        context.dataStore.edit { preferences ->
            if (planId == null) preferences.remove(PreferencesKeys.FILTER_PLAN_ID)
            else preferences[PreferencesKeys.FILTER_PLAN_ID] = planId
        }
    }

    suspend fun updateGroupByOption(groupByOption: String?) {
        context.dataStore.edit { preferences ->
            if (groupByOption == null) preferences.remove(PreferencesKeys.GROUP_BY_OPTION)
            else preferences[PreferencesKeys.GROUP_BY_OPTION] = groupByOption
        }
    }

    suspend fun clearAllTaskFiltersAndGroupBy() {
        context.dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.FILTER_START_DATE)
            preferences.remove(PreferencesKeys.FILTER_END_DATE)
            preferences.remove(PreferencesKeys.FILTER_STATUS)
            preferences.remove(PreferencesKeys.FILTER_PRIORITY)
            preferences.remove(PreferencesKeys.FILTER_PLAN_ID)
            preferences.remove(PreferencesKeys.GROUP_BY_OPTION)
        }
    }
}
