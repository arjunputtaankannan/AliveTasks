package com.example.alivetasks.data.repository

import android.content.Context
import com.example.alivetasks.data.backup.CloudBackups
import com.example.alivetasks.data.crypto.SecretVaultAccess
import com.example.alivetasks.ui.home.CalendarEndHourKey
import com.example.alivetasks.ui.home.CalendarStartHourKey
import com.example.alivetasks.ui.vault.VaultPairCount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun resetSupplementaryPreferences(context: Context) = withContext(Dispatchers.IO) {
    CloudBackups(context).disconnect()
    if (SecretVaultAccess.hasPin(context) && SecretVaultAccess.androidEnabled(context)) {
        SecretVaultAccess.disableAndroid(context)
    }

    listOf(
        "collection_views",
        "priority_colors",
        "alive_tasks_settings",
        "color_picker",
        "daily_backup_reminder",
        "vault_autofill_apps"
    ).forEach { store ->
        check(context.getSharedPreferences(store, Context.MODE_PRIVATE).edit().clear().commit())
    }

    val vaultDisplay = context.getSharedPreferences("vault_display", Context.MODE_PRIVATE)
    val vaultEditor = vaultDisplay.edit()
    vaultDisplay.all.keys.filterNot { it == VaultPairCount }.forEach { vaultEditor.remove(it) }
    check(vaultEditor.commit())

    // The day planner also stores task completion, ritual history, and focus sessions.
    check(context.getSharedPreferences("day_thread", Context.MODE_PRIVATE).edit()
        .remove("timelineMode")
        .remove(CalendarStartHourKey)
        .remove(CalendarEndHourKey)
        .remove("focus.energy")
        .commit())
}
