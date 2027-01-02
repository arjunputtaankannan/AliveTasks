package com.example.alivetasks.ui.settings

import com.example.alivetasks.ui.common.ThreadTextButton
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.alivetasks.data.backup.CloudBackupStore
import com.example.alivetasks.ui.common.Ink
import com.example.alivetasks.ui.common.ThreadAlertDialog
import com.example.alivetasks.ui.icons.ModernIcons
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay

internal const val BackupSettingsArgument = "backup"

@Composable
internal fun DailyBackupReminder(eligible: Boolean, openBackupSettings: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preferences = remember(context) { context.getSharedPreferences("daily_backup_reminder", Context.MODE_PRIVATE) }
    val backups = remember(context) { CloudBackupStore(context) }
    var visible by remember { mutableStateOf(false) }

    fun remindLater() {
        preferences.edit().putLong("next_prompt_at", nextBackupPrompt(7..10)).apply()
        visible = false
    }

    LaunchedEffect(eligible, lifecycle, preferences, backups) {
        if (!eligible) {
            visible = false
            return@LaunchedEffect
        }
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(2_000)
            if (preferences.getBoolean("dismissed", false) || backups.settings()?.daily == true) {
                visible = false
                return@repeatOnLifecycle
            }
            val nextPromptAt = preferences.getLong("next_prompt_at", 0)
            if (nextPromptAt == 0L) {
                preferences.edit().putLong("next_prompt_at", nextBackupPrompt(3..5)).apply()
            } else if (System.currentTimeMillis() >= nextPromptAt) {
                // Reserve the next date even if the app closes before the user picks an action.
                preferences.edit().putLong("next_prompt_at", nextBackupPrompt(7..10)).apply()
                visible = true
            }
        }
    }

    if (visible && eligible) {
        ThreadAlertDialog(
            onDismissRequest = ::remindLater,
            title = { Text("Set up daily backups") },
            text = { Text("Save an encrypted copy of your AliveTasks data to Google Drive or OneDrive each day.") },
            confirmButton = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ThreadTextButton(primary = true, modifier = Modifier.fillMaxWidth(), onClick = {
                        remindLater()
                        openBackupSettings()
                    }) {
                        Icon(ModernIcons.EncryptedBackup, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Set up backup")
                    }
                    ThreadTextButton(onClick = ::remindLater, modifier = Modifier.fillMaxWidth()) {
                        Text("Remind me later", color = Ink)
                    }
                    ThreadTextButton(
                        onClick = {
                            preferences.edit().putBoolean("dismissed", true).apply()
                            visible = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Don’t remind me again", color = Ink)
                    }
                }
            }
        )
    }
}

private fun nextBackupPrompt(days: IntRange): Long =
    System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days.random().toLong())
