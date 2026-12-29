package com.example.alivetasks.ui.settings

import com.example.alivetasks.ui.navigation.StandardPageTitle
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.TaskPriorityColors
import com.example.alivetasks.widget.WidgetDataNotifier
import org.json.JSONArray
import org.json.JSONObject

internal data class NoteType(val name: String, val colorHex: String?, val starterDetails: String = "", val emoji: String? = null)

private val defaultNoteTypes = listOf(
    NoteType("Requirements", "#5266C8", """
        ## Goal and user need
        Who needs this, and what are they trying to do?

        ## Scope
        In scope:
        Out of scope:

        ## Requirements
        - Must have:
        - Nice to have:

        ## Acceptance checklist
        - [ ] Verify the required outcome
        - [ ] Check the main edge case
        - [ ] Record evidence or a test result

        ## Open questions and dependencies
    """.trimIndent()),
    NoteType("Functional", "#247E70", """
        ## Overview
        What should this feature do?

        ## User flow
        1. Starting point
        2. User action
        3. Expected result

        ## Rules and dependencies
        Inputs, permissions, and required data:

        ## Edge cases and errors
        What happens when data is missing or an action fails?

        ## Verification checklist
        - [ ] Complete the normal flow
        - [ ] Verify empty and invalid inputs
        - [ ] Verify failure and retry behavior
    """.trimIndent()),
    NoteType("Meeting", "#A36B14", """
        ## Meeting details
        Date:
        Attendees:
        Goal:

        ## Agenda and discussion
        - Topic:
        - Key points:

        ## Decisions
        - Decision and reason:

        ## Follow-up checklist
        - [ ] Assign an owner and due date to each action
        - [ ] Share the decisions with anyone affected
        - [ ] Schedule the next check-in if needed

        ## Open questions
    """.trimIndent())
)

private val previousBuiltInDetails = mapOf(
    "Requirements" to "## Goal\n\n## Requirements\n\n## Acceptance criteria\n\n## Open questions",
    "Functional" to "## Overview\n\n## Expected behavior\n\n## Edge cases\n\n## Dependencies",
    "Meeting" to "## Attendees\n\n## Agenda\n\n## Decisions\n\n## Action items"
)

private fun noteTypePreferences(context: Context) = context.getSharedPreferences("note_types", Context.MODE_PRIVATE)

internal fun loadNoteTypes(context: Context): List<NoteType> {
    val stored = noteTypePreferences(context).getString("types", null) ?: return defaultNoteTypes
    return runCatching {
        val entries = JSONArray(stored)
        List(entries.length()) { index ->
            val entry = entries.getJSONObject(index)
            val name = entry.getString("name")
            val color = entry.optString("colorHex").ifBlank { null }
            val savedStarter = entry.optString("starterDetails").takeIf { entry.has("starterDetails") }
            val builtIn = defaultNoteTypes.firstOrNull { it.name == name && it.colorHex == color }
            val starter = if (builtIn != null && (savedStarter == null || savedStarter == previousBuiltInDetails[name])) {
                builtIn.starterDetails
            } else savedStarter.orEmpty()
            NoteType(name, color, starter, entry.optString("emoji").ifBlank { null })
        }
    }.getOrDefault(defaultNoteTypes)
}

internal fun saveNoteTypes(context: Context, types: List<NoteType>) {
    val stored = JSONArray()
    types.forEach { type ->
        stored.put(JSONObject().put("name", type.name).put("colorHex", type.colorHex.orEmpty())
            .put("starterDetails", type.starterDetails).put("emoji", type.emoji.orEmpty()))
    }
    noteTypePreferences(context).edit().putString("types", stored.toString()).apply()
}

@Composable
internal fun PriorityColorsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val widgets = remember(context) { WidgetDataNotifier(context.applicationContext) }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding, bottom = 12.dp)) {
        StandardPageTitle("← SETTINGS", onBack, "Priority colors")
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
