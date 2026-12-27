package com.example.alivetasks.ui.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.example.alivetasks.data.crypto.SecretGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.*

@Composable
internal fun VaultSettingsPage(
    activity: () -> Unit,
    feedbackHost: SnackbarHostState,
    back: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(Modifier.fillMaxSize().vaultInteraction(activity)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ThemedBackButton("← ALIVE SECRETS", back)
            DayThreadHeading("Alive Secrets settings")
            content()
        }
        ThreadFeedbackHost(feedbackHost, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
internal fun VaultSettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Caption(title, Modifier.padding(horizontal = 12.dp))
        ThreadGlassPanel(16.dp, Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), content = content)
        }
    }
}

@Composable
internal fun VaultManageGroupsPage(
    groups: List<SecretGroup>, busy: Boolean, error: String?, activity: () -> Unit,
    back: () -> Unit, newGroup: () -> Unit, edit: (SecretGroup) -> Unit, delete: (SecretGroup) -> Unit,
    reorder: (List<SecretGroup>) -> Unit
) {
    Column(Modifier.fillMaxSize().vaultInteraction(activity).padding(horizontal = 24.dp)
        .padding(top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ThemedBackButton("← SETTINGS", back)
        DayThreadHeading("Manage groups")
        if (error != null) Text(error, color = RailRed)
        VaultGroupOrder(groups, busy, edit, delete, reorder, modifier = Modifier.weight(1f))
        VaultAction(VaultCreationAction.GROUP.label, filled = true, enabled = !busy,
            modifier = Modifier.fillMaxWidth(), onClick = newGroup)
    }
}