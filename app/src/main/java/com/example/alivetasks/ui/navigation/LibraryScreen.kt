package com.example.alivetasks.ui.navigation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.profile.LocalProfile
import com.example.alivetasks.ui.common.appHapticClickable
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.profile.ProfileNameRow

@Composable
internal fun LibraryScreen(
    profile: LocalProfile,
    profilePhoto: Bitmap?,
    editProfile: () -> Unit,
    taskCount: Int,
    habitCount: Int?,
    projectCount: Int,
    noteCount: Int,
    quoteCount: Int,
    vaultPairCount: Int?,
    showVault: Boolean,
    back: () -> Unit,
    buyCoffee: () -> Unit,
    open: (String) -> Unit,
    background: @Composable () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        background()
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LibraryBack("← DAY THREAD", back)
            ProfileNameRow(profile, profilePhoto, Modifier.fillMaxWidth()
                .appHapticClickable(onClickLabel = "Edit profile", onClick = editProfile))
            Spacer(Modifier.height(10.dp))
            LibraryCollectionRow("Tasks", taskCount, ModernIcons.RoundedTasks) { open("All tasks") }
            if (habitCount != null) LibraryCollectionRow("Rituals", habitCount, ModernIcons.Ritual) { open("Habits") }
            LibraryCollectionRow("Projects", projectCount, ModernIcons.Project) { open("Projects") }
            LibraryCollectionRow("Notes", noteCount, ModernIcons.RoundedNote) { open("Notes") }
            LibraryCollectionRow("Quotes", quoteCount, ModernIcons.RoundedQuote) { open("Quotes") }
            if (showVault) LibraryCollectionRow("Alive Secrets", vaultPairCount, ModernIcons.RoundedPair) { open("Secret vault") }
            LibraryCollectionRow("Settings", null, ModernIcons.RoundedSettings) { open("Settings") }
            LibraryCollectionRow("Buy me a coffee", null, ModernIcons.Coffee, showDivider = false, open = buyCoffee)
        }
    }
}
