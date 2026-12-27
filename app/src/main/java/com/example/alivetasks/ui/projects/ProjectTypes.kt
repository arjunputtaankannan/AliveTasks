package com.example.alivetasks.ui.projects

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.TaskViewMenuOption
import com.example.alivetasks.ui.navigation.LibraryBack
import org.json.JSONArray
import org.json.JSONObject

internal data class ProjectType(val name: String, val milestones: List<String>)

private val defaultProjectTypes = listOf(
    ProjectType("Personal goal", listOf("Define the goal", "Plan the steps", "Review progress", "Finish")),
    ProjectType("Home project", listOf("Set the scope", "Gather supplies", "Complete the work", "Final check")),
    ProjectType("Work project", listOf("Agree on scope", "Create a first draft", "Review", "Deliver")),
    ProjectType("Event", listOf("Set the date", "Confirm the plan", "Prepare", "Run the event"))
)

private fun typePreferences(context: Context) = context.getSharedPreferences("project_types", Context.MODE_PRIVATE)

internal fun loadProjectTypes(context: Context): List<ProjectType> {
    val stored = typePreferences(context).getString("types", null) ?: return defaultProjectTypes
    return runCatching {
        val array = JSONArray(stored)
        List(array.length()) { index ->
            val type = array.getJSONObject(index)
            val steps = type.getJSONArray("milestones")
            ProjectType(type.getString("name"), List(steps.length()) { steps.getString(it) })
        }
    }.getOrDefault(defaultProjectTypes)
}

@Composable
internal fun ProjectTypesPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var types by remember(context) { mutableStateOf(loadProjectTypes(context)) }
    var editing by remember { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf<Int?>(null) }
    fun save(updated: List<ProjectType>) {
        types = updated
        val stored = JSONArray()
        updated.forEach { type -> stored.put(JSONObject().put("name", type.name).put("milestones", JSONArray(type.milestones))) }
        typePreferences(context).edit().putString("types", stored.toString()).apply()
    }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 26.dp, vertical = 12.dp)) {
        LibraryBack("← SETTINGS", onBack)
        DayThreadHeading("Project types")
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(types) { index, type ->
                DetailCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            LinkedDetailRow(type.name, ModernIcons.RoundedFolder) { editing = index }
                        }
                        DetailOptionsMenu("Project type options", compact = true) { dismiss ->
                            TaskViewMenuOption("Edit", icon = ModernIcons.PenNib) { dismiss(); editing = index }
                            TaskViewMenuOption("Delete", icon = ModernIcons.Trash) { dismiss(); deleting = index }
                        }
                    }
                    BodyCaption(type.milestones.joinToString(" · ").ifBlank { "No milestones" })
                }
            }
        }
        FActionButton("Add project type", Modifier.fillMaxWidth()) { editing = types.size }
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
    editing?.let { index ->
        val type = types.getOrNull(index)
        var name by remember(index) { mutableStateOf(type?.name.orEmpty()) }
        var steps by remember(index) { mutableStateOf(type?.milestones?.joinToString("\n").orEmpty()) }
        ThreadAlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (type == null) "Add project type" else "Edit project type") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Type name") }, shape = RoundedCornerShape(HomeControlRadius))
                    OutlinedTextField(steps, { steps = it }, Modifier.fillMaxWidth(), minLines = 3, maxLines = 6,
                        label = { Text("Milestones, one per line") }, shape = RoundedCornerShape(HomeControlRadius))
                }
            },
            dismissButton = { HapticTextButton(onClick = { editing = null }) { Text("Cancel") } },
            confirmButton = {
                HapticTextButton(enabled = name.isNotBlank(), onClick = {
                    val updated = ProjectType(name.trim(), steps.lines().map(String::trim).filter(String::isNotEmpty))
                    save(types.toMutableList().apply {
                        if (type == null) add(updated) else this[index] = updated
                    })
                    editing = null
                }) { Text("Save") }
            }
        )
    }
}
