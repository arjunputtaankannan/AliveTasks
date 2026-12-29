package com.example.alivetasks.ui.projects

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class ProjectType(val name: String, val milestones: List<String>, val colorHex: String? = null, val emoji: String? = null)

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
                type.optString("colorHex", "").ifBlank { null }, type.optString("emoji").ifBlank { null })
            defaultProjectTypes.getOrNull(legacyProjectTypes.indexOf(saved.copy(colorHex = null, emoji = null)))
                ?.copy(colorHex = saved.colorHex, emoji = saved.emoji) ?: saved
        }
    }.getOrDefault(defaultProjectTypes)
}

internal fun saveProjectTypes(context: Context, types: List<ProjectType>) {
    val stored = JSONArray()
    types.forEach { type ->
        stored.put(JSONObject().put("name", type.name).put("milestones", JSONArray(type.milestones))
            .put("colorHex", type.colorHex.orEmpty()).put("emoji", type.emoji.orEmpty()))
    }
    typePreferences(context).edit().putString("types", stored.toString()).apply()
}
