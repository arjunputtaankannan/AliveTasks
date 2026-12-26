package com.example.alivetasks.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.Heading
import com.example.alivetasks.ui.icons.ModernIcons

@Composable
internal fun LibraryScreen(
    taskCount: Int,
    habitCount: Int?,
    projectCount: Int,
    noteCount: Int,
    quoteCount: Int,
    vaultPairCount: Int?,
    showVault: Boolean,
    back: () -> Unit,
    open: (String) -> Unit,
    background: @Composable () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        background()
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(start = 26.dp, end = 26.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LibraryBack("← DAY THREAD", back)
            Heading("Library")
            Spacer(Modifier.height(10.dp))
            LibraryCollectionRow("Tasks", taskCount, ModernIcons.RoundedTasks) { open("All tasks") }
            if (habitCount != null) LibraryCollectionRow("Habits", habitCount, ModernIcons.RoundedRepeat) { open("Habits") }
            LibraryCollectionRow("Projects", projectCount, ModernIcons.RoundedFolder) { open("Projects") }
            LibraryCollectionRow("Notes", noteCount, ModernIcons.RoundedChat) { open("Notes") }
            LibraryCollectionRow("Quotes", quoteCount, ModernIcons.RoundedQuote) { open("Quotes") }
            if (showVault) LibraryCollectionRow("Alive Secrets", vaultPairCount, ModernIcons.RoundedPair) { open("Secret vault") }
            LibraryCollectionRow("Settings", null, Icons.Outlined.Settings, showDivider = false) { open("Settings") }
        }
    }
}
