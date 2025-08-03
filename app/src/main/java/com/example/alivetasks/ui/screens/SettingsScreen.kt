package com.example.alivetasks.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.ui.theme.ThemePreference
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SettingsScreen(mainViewModel: MainViewModel) {
    val currentTheme by mainViewModel.themePreference.collectAsStateWithLifecycle()
    val themeOptions = listOf(ThemePreference.LIGHT, ThemePreference.DARK, ThemePreference.SYSTEM)
    val lastSyncTime by mainViewModel.lastSyncTime.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 24.dp)
    ) {
        Text(
            text = "Set App Theme",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        themeOptions.forEach { theme ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { mainViewModel.updateThemePreference(theme.value) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = (currentTheme == theme.value),
                    onClick = null // handled by Row click
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = theme.value,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = "Sync Icon",
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Full Sync",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Perform a full synchronization with your Notion database. This will update all your tasks, goals, and plans.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { mainViewModel.triggerFullSync() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sync Now")
                }
                Spacer(modifier = Modifier.height(8.dp))
                lastSyncTime?.let {
                    val formattedTime =
                        SimpleDateFormat("MMM dd, yyyy, hh:mm:ss a", Locale.getDefault()).format(
                            Date(it)
                        )
                    Text(
                        text = "Last synced: $formattedTime",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
