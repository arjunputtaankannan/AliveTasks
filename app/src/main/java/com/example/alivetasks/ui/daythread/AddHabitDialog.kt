package com.example.alivetasks.ui.daythread

import android.icu.text.BreakIterator
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp

@Composable
internal fun AddHabitDialog(onDismiss: () -> Unit, onSave: (String, String?) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var icon by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add habit", color = Ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(),
                    label = { Text("Habit name") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Tile, shape = RoundedCornerShape(12.dp)) {
                        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                            HabitGlyph(name, icon.ifBlank { null }, Accent, size = 30.dp)
                        }
                    }
                    OutlinedTextField(icon, { input ->
                        val value = input.trim()
                        val iterator = BreakIterator.getCharacterInstance().apply { setText(value) }
                        val end = iterator.next()
                        icon = if (end == BreakIterator.DONE) "" else value.substring(0, end)
                    }, Modifier.weight(1f), label = { Text("Icon (optional)") }, singleLine = true,
                        placeholder = { Text("Pick an emoji") })
                }
                Text("Open the emoji section of your keyboard to choose an icon.", color = Muted)
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim(), icon.ifBlank { null }) }) {
                Text("Save habit")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = Paper
    )
}
