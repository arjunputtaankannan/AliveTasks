package com.example.alivetasks.ui.projects

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.TaskViewMenuOption
import com.example.alivetasks.ui.library.CollectionEmptyContent
import com.example.alivetasks.ui.navigation.LibraryBack
import org.json.JSONArray
import org.json.JSONObject

internal data class ProjectType(val name: String, val milestones: List<String>, val colorHex: String? = null)

private val legacyProjectTypes = listOf(
    ProjectType("Personal goal", listOf("Define the goal", "Plan the steps", "Review progress", "Finish")),
    ProjectType("Home project", listOf("Set the scope", "Gather supplies", "Complete the work", "Final check")),
    ProjectType("Work project", listOf("Agree on scope", "Create a first draft", "Review", "Deliver")),
    ProjectType("Event", listOf("Set the date", "Confirm the plan", "Prepare", "Run the event"))
)

private val defaultProjectTypes = listOf(
    ProjectType("Personal goal", listOf("Starting point measured", "First progress target reached", "Final target reached")),
    ProjectType("Home renovation", listOf("Scope and budget agreed", "Contractor booked", "Installation complete", "Final walkthrough signed off")),
    ProjectType("Work deliverable", listOf("Brief signed off", "Draft ready for review", "Final version approved", "Deliverable handed over")),
    ProjectType("Event planning", listOf("Venue and date confirmed", "Registration opens", "Event held", "Budget reconciled"))
)

private fun typePreferences(context: Context) = context.getSharedPreferences("project_types", Context.MODE_PRIVATE)

internal fun loadProjectTypes(context: Context): List<ProjectType> {
    val stored = typePreferences(context).getString("types", null) ?: return defaultProjectTypes
    return runCatching {
        val array = JSONArray(stored)
        List(array.length()) { index ->
            val type = array.getJSONObject(index)
            val steps = type.getJSONArray("milestones")
            val saved = ProjectType(type.getString("name"), List(steps.length()) { steps.getString(it) },
                type.optString("colorHex", "").ifBlank { null })
            defaultProjectTypes.getOrNull(legacyProjectTypes.indexOf(saved.copy(colorHex = null)))
                ?.copy(colorHex = saved.colorHex) ?: saved
        }
    }.getOrDefault(defaultProjectTypes)
}

@Composable
internal fun ProjectTypesPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var types by remember(context) { mutableStateOf(loadProjectTypes(context)) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()
    fun save(updated: List<ProjectType>) {
        types = updated
        val stored = JSONArray()
        updated.forEach { type ->
            stored.put(JSONObject().put("name", type.name).put("milestones", JSONArray(type.milestones))
                .put("colorHex", type.colorHex.orEmpty()))
        }
        typePreferences(context).edit().putString("types", stored.toString()).apply()
    }
    editing?.let { index ->
        key(index) {
            ProjectTypeEditor(types.getOrNull(index), onBack = { editing = null }) { updated ->
                save(types.toMutableList().apply {
                    if (index == size) add(updated) else this[index] = updated
                })
                editing = null
            }
        }
        return
    }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 26.dp, vertical = 12.dp)) {
        LibraryBack("← SETTINGS", onBack)
        DayThreadHeading("Project types")
        if (types.isEmpty()) {
            CollectionEmptyContent("No project types yet.", Modifier.weight(1f).fillMaxWidth(),
                actionLabel = "Add project type", actionIcon = ModernIcons.RoundedPlus,
                detail = "Create a type to reuse its milestones in new projects.") { editing = types.size }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(types) { index, type ->
                    DetailCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                LinkedDetailRow(type.name, ModernIcons.RoundedFolder,
                                    colorHex = type.colorHex) { editing = index }
                            }
                            DetailOptionsMenu("Project type options", compact = true) { dismiss ->
                                TaskViewMenuOption("Edit", icon = ModernIcons.PenNib) { dismiss(); editing = index }
                                TaskViewMenuOption("Delete", icon = ModernIcons.Trash) { dismiss(); deleting = index }
                            }
                        }
                        if (type.milestones.isEmpty()) BodyCaption("No milestones")
                        else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            type.milestones.forEach { name -> ProjectMilestoneLabel(name) }
                        }
                    }
                }
            }
            FActionButton("Add project type", Modifier.fillMaxWidth(), icon = ModernIcons.RoundedPlus) { editing = types.size }
        }
    }
    deleting?.let { index ->
        ThreadAlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete project type?") },
            text = { Text(types[index].name) },
            dismissButton = { HapticTextButton(onClick = { deleting = null }) { Text("Cancel") } },
            confirmButton = {
                HapticTextButton(onClick = {
                    save(types.toMutableList().apply { removeAt(index) })
                    deleting = null
                }) { Text("Delete") }
            }
        )
    }
}
