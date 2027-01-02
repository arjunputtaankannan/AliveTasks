package com.example.alivetasks.data.dao

import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.model.isEssential

// Older versions stored a separate Home pin and allowed several priorities equivalent to Essential.
internal fun upgradedProjectPriorities(
    newestFirst: List<Pair<String, String?>>, focusId: String?
): Map<String, String> {
    val selected = focusId?.takeIf { id -> newestFirst.any { it.first == id } }
        ?: newestFirst.firstOrNull { TaskPriority.from(it.second) == TaskPriority.Essential }?.first
    return buildMap {
        for ((id, priority) in newestFirst) {
            if (id == selected) put(id, TaskPriority.Essential.label)
            else if (TaskPriority.from(priority) == TaskPriority.Essential) put(id, TaskPriority.ShouldDo.label)
        }
    }
}

// A restore or sample import must never take Home away from an existing Essential.
internal fun incomingProjectPriorities(projects: List<Project>, existingId: String?): List<Project> {
    val retained = existingId?.takeUnless { id -> projects.any { it.id == id && !it.isEssential } }
    val selected = retained ?: projects.asSequence().filter { it.isEssential }
        .minWithOrNull(compareByDescending<Project> { it.lastEditedTime }.thenBy { it.id })?.id
    return projects.map { project ->
        if (!project.isEssential) project
        else project.copy(priority = if (project.id == selected) TaskPriority.Essential.label else TaskPriority.ShouldDo.label)
    }
}
