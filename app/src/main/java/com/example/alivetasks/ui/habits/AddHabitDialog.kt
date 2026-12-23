package com.example.alivetasks.ui.habits
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddHabitSheet(onDismiss: () -> Unit, onSave: (String, String?) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var name by rememberSaveable { mutableStateOf("") }
    var icon by rememberSaveable { mutableStateOf<String?>(null) }
    FocusCreationTitle(state, titleFocus)
    CreationTray(state, onDismiss) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            IconTitleRow(icon, "Habit icon", onIconChange = { icon = it }) {
                CaptureInput(name, { name = it }, "New habit", true, Modifier.focusRequester(titleFocus), true)
            }
        }
        HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 4.dp), color = FBorder)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            CaptureSave(name.isNotBlank()) {
                keyboard?.hide()
                onSave(name.trim(), icon)
            }
        }
    }
}
