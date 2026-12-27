package com.example.alivetasks.ui.projects

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.*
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
internal fun ProjectTypesSettings() {
    val context = LocalContext.current
    var types by remember(context) { mutableStateOf(loadProjectTypes(context)) }
    var editing by remember { mutableStateOf<Int?>(null) }
    types.forEachIndexed { index, type ->
        DetailProperty(type.name, "${type.milestones.size} milestones") { editing = index }
    }
    editing?.let { index ->
        var name by remember(index) { mutableStateOf(types[index].name) }
        var steps by remember(index) { mutableStateOf(types[index].milestones.joinToString("\n")) }
        ThreadAlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit project type") },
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
                    types = types.toMutableList().apply {
                        this[index] = ProjectType(name.trim(), steps.lines().map(String::trim).filter(String::isNotEmpty))
                    }
                    val stored = JSONArray()
                    types.forEach { type -> stored.put(JSONObject().put("name", type.name).put("milestones", JSONArray(type.milestones))) }
                    typePreferences(context).edit().putString("types", stored.toString()).apply()
                    editing = null
                }) { Text("Save") }
            }
        )
    }
}
