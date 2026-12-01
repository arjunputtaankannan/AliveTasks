package com.example.alivetasks.ui.daythread

import android.icu.text.BreakIterator
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEmotions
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
    var icon by rememberSaveable { mutableStateOf("") }
    var showIcon by rememberSaveable { mutableStateOf(false) }
    FocusCreationTitle(state, titleFocus)
    CreationTray(state, onDismiss) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            CaptureInput(name, { name = it }, "New habit", true, Modifier.focusRequester(titleFocus), true)
            if (showIcon) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HabitGlyph(name, icon.ifBlank { null }, Accent, size = 26.dp)
                    CaptureInput(icon, { input ->
                        val value = input.trim()
                        val iterator = BreakIterator.getCharacterInstance().apply { setText(value) }
                        val end = iterator.next()
                        icon = if (end == BreakIterator.DONE) "" else value.substring(0, end)
                    }, "Choose an emoji", true, Modifier.weight(1f), true)
                }
                BodyCaption("Use the emoji key on your keyboard.")
            }
        }
        HorizontalDivider(Modifier.padding(top = 6.dp, bottom = 4.dp), color = FBorder)
        Row(verticalAlignment = Alignment.CenterVertically) {
            HapticIconButton(onClick = { showIcon = !showIcon }) {
                Icon(Icons.Outlined.EmojiEmotions, "Habit icon", tint = if (showIcon || icon.isNotBlank()) Accent else Muted)
            }
            Spacer(Modifier.weight(1f))
            CaptureSave(name.isNotBlank()) {
                keyboard?.hide()
                onSave(name.trim(), icon.ifBlank { null })
            }
        }
    }
}
