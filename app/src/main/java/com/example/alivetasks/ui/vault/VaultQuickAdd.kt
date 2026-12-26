package com.example.alivetasks.ui.vault

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.example.alivetasks.ui.home.popups.FloatingQuickAddAction
import com.example.alivetasks.ui.icons.ModernIcons

internal const val ShowVaultInLibrary = "show_library"
internal const val ShowSecretsInHomeSearch = "show_in_home_search"

internal enum class VaultCreationAction(val routeArgument: String, val label: String, val icon: ImageVector) {
    PAIR("new-pair", "New pair", ModernIcons.RoundedPair),
    GROUP("new-group", "New group", ModernIcons.RoundedGroup);

    val quickAction get() = FloatingQuickAddAction(routeArgument, label, icon)

    companion object {
        fun fromRoute(argument: String?) = entries.firstOrNull { it.routeArgument == argument }
    }
}

@Composable
internal fun rememberVaultDisplayPreference(preference: String): Boolean {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("vault_display", Context.MODE_PRIVATE) }
    var enabled by remember(prefs, preference) { mutableStateOf(prefs.getBoolean(preference, false)) }
    DisposableEffect(prefs, preference) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == preference || key == null) {
                enabled = prefs.getBoolean(preference, false)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return enabled
}
