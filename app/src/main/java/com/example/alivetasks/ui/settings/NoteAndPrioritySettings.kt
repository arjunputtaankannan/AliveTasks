package com.example.alivetasks.ui.settings

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.TaskViewMenuOption
import com.example.alivetasks.ui.library.CollectionEmptyContent
import com.example.alivetasks.ui.navigation.LibraryBack
import com.example.alivetasks.ui.theme.TaskPriorityColors
import com.example.alivetasks.widget.WidgetDataNotifier
import org.json.JSONArray
import org.json.JSONObject

internal data class NoteType(val name: String, val colorHex: String?)

private val defaultNoteTypes = listOf(
    NoteType("Requirements", "#5266C8"), NoteType("Functional", "#247E70"), NoteType("Meeting", "#A36B14")
)

private fun noteTypePreferences(context: Context) = context.getSharedPreferences("note_types", Context.MODE_PRIVATE)

internal fun loadNoteTypes(context: Context): List<NoteType> {
    val stored = noteTypePreferences(context).getString("types", null) ?: return defaultNoteTypes
    return runCatching {
        val entries = JSONArray(stored)
        List(entries.length()) { index ->
            val entry = entries.getJSONObject(index)
            NoteType(entry.getString("name"), entry.optString("colorHex").ifBlank { null })
        }
    }.getOrDefault(defaultNoteTypes)
}

@Composable
internal fun NoteTypesPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var types by remember(context) { mutableStateOf(loadNoteTypes(context)) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    fun save(updated: List<NoteType>) {
        types = updated
        val stored = JSONArray()
        updated.forEach { stored.put(JSONObject().put("name", it.name).put("colorHex", it.colorHex.orEmpty())) }
        noteTypePreferences(context).edit().putString("types", stored.toString()).apply()
    }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 26.dp, vertical = 12.dp)) {
        LibraryBack("← SETTINGS", onBack)
        DayThreadHeading("Note types")
        if (types.isEmpty()) {
            CollectionEmptyContent("No note types yet.", Modifier.weight(1f).fillMaxWidth(),
                actionLabel = "Add note type", actionIcon = ModernIcons.RoundedPlus,
                detail = "Create a type with a color to identify related notes.") { editing = types.size }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(types) { index, type ->
                    DetailCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                LinkedDetailRow(type.name, ModernIcons.RoundedNote, colorHex = type.colorHex) {
                                    editing = index
                                }
                            }
                            DetailOptionsMenu("Note type options", compact = true) { dismiss ->
                                TaskViewMenuOption("Edit", icon = ModernIcons.PenNib) { dismiss(); editing = index }
                                TaskViewMenuOption("Remove", icon = ModernIcons.Trash) {
                                    dismiss()
                                    save(types.filterIndexed { item, _ -> item != index })
                                }
                            }
                        }
                    }
                }
            }
            FActionButton("Add note type", Modifier.fillMaxWidth(), icon = ModernIcons.RoundedPlus) { editing = types.size }
        }
    }
    editing?.let { index ->
        val original = types.getOrNull(index)
        var name by rememberSaveable(index) { mutableStateOf(original?.name.orEmpty()) }
        var color by rememberSaveable(index) { mutableStateOf(original?.colorHex) }
        val valid = name.isNotBlank() && types.withIndex().none { it.index != index && it.value.name.equals(name.trim(), true) }
        ThreadAlertDialog(onDismissRequest = { editing = null },
            title = { Text(if (original == null) "New note type" else "Edit note type") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(name, { name = it.take(24) }, Modifier.weight(1f), label = { Text("Name") }, singleLine = true)
                    CaptureColorPicker("Type color", color, enabled = true) { color = it }
                }
            },
            dismissButton = { HapticTextButton(onClick = { editing = null }) { Text("Cancel") } },
            confirmButton = {
                HapticTextButton(enabled = valid, onClick = {
                    save(types.toMutableList().apply {
                        val type = NoteType(name.trim(), color)
                        if (original == null) add(type) else this[index] = type
                    })
                    editing = null
                }) { Text("Save") }
            })
    }
}

@Composable
internal fun PriorityColorsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val widgets = remember(context) { WidgetDataNotifier(context.applicationContext) }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 26.dp, vertical = 12.dp)) {
        LibraryBack("← SETTINGS", onBack)
        DayThreadHeading("Priority colors")
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(TaskPriority.entries) { _, priority ->
                val color = taskPriorityColor(priority.label)
                DetailCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(ModernIcons.Flag, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                        Text(priority.label, Modifier.weight(1f), color = color, fontFamily = PrimaryFontFamily)
                        CaptureColorPicker("${priority.label} color", TaskPriorityColors.customColor(context, priority),
                            enabled = true, emptyLabel = "Default color") {
                            TaskPriorityColors.set(context, priority, it)
                            widgets.refreshTasks()
                        }
                    }
                }
            }
        }
        FActionButton("Reset to defaults", Modifier.fillMaxWidth(), icon = ModernIcons.Restore) {
            TaskPriorityColors.reset(context)
            widgets.refreshTasks()
        }
    }
}
