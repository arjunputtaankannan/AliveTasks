package com.example.alivetasks.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
    }

    val themePreferenceFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.APP_THEME] ?: ThemePreference.SYSTEM.value
        }

    val lastSettingsFullSyncTimeFlow: Flow<Long?> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.LAST_SETTINGS_FULL_SYNC_TIMESTAMP]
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
}
