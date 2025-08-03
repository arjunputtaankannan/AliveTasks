package com.example.alivetasks.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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

@Composable
fun SettingsScreen(mainViewModel: MainViewModel) {
    val currentTheme by mainViewModel.themePreference.collectAsStateWithLifecycle()
    val themeOptions = listOf(ThemePreference.LIGHT, ThemePreference.DARK, ThemePreference.SYSTEM)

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
    }
}

