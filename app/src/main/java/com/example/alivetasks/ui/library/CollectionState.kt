package com.example.alivetasks.ui.library
import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal enum class LibraryCollectionKind(val routeName: String) {
    Tasks("All tasks"), Projects("Projects"), Notes("Notes");

    companion object {
        fun fromRoute(routeName: String): LibraryCollectionKind =
            entries.firstOrNull { it.routeName == routeName }
                ?: error("Unsupported library collection route: $routeName")
    }
}

internal enum class TaskGroup(val label: String) {
    None("None"), Date("Date"), Project("Project"), Priority("Priority"), Status("Status")
}

internal enum class CollectionSort(val label: String) {
    Name("Name A–Z"), Date("Target date"), Priority("Priority"), Recent("Recently edited"), Oldest("Oldest edited")
}

internal class CollectionFilter(selection: String = "All", date: String = "", project: String = "") {
    var date by mutableStateOf(date)
    var project by mutableStateOf(project)
    var selection by mutableStateOf(selection)
    var targetSort by mutableStateOf(false)
    var collectionSort by mutableStateOf<CollectionSort?>(null)
    var taskSort by mutableStateOf(QueueSort.Oldest)
    var taskGroup by mutableStateOf(TaskGroup.None)
    var taskProject by mutableStateOf<String?>(null)
    var taskPriority by mutableStateOf<String?>(null)
    var taskNote by mutableStateOf<String?>(null)
    var taskGroupExpansionOverrides by mutableStateOf(emptySet<Pair<TaskGroup, String>>())
    companion object {
        val saver = androidx.compose.runtime.saveable.listSaver<CollectionFilter, String>(
            save = { listOf(it.selection, it.date, it.project, it.targetSort.toString(), it.taskSort.name,
                it.taskProject?.let { project -> "project:$project" }.orEmpty(), it.taskPriority.orEmpty(), it.taskGroup.name, it.taskNote.orEmpty(), it.collectionSort?.name.orEmpty()) },
            restore = { saved ->
                val hasTaskFilters = saved.size >= 7
                val stored = if (hasTaskFilters) saved.take(5) else saved
                val sort = QueueSort.entries.firstOrNull { it.name == stored.lastOrNull() }
                val fields = if (sort == null) stored.takeLast(4) else stored.dropLast(1)
                CollectionFilter(fields[0], fields[1], fields[2]).also {
                    it.targetSort = fields[3].toBoolean()
                    it.taskSort = sort ?: QueueSort.Oldest
                    if (hasTaskFilters) {
                        it.taskProject = saved[5].takeIf(String::isNotEmpty)?.removePrefix("project:")
                        it.taskPriority = saved[6].takeIf(String::isNotEmpty)
                        it.taskGroup = TaskGroup.entries.firstOrNull { group -> group.name == saved.getOrNull(7) } ?: TaskGroup.None
                        it.taskNote = saved.getOrNull(8)?.takeIf(String::isNotEmpty)
                        it.collectionSort = CollectionSort.entries.firstOrNull { sort -> sort.name == saved.getOrNull(9) }
                    }
                }
            }
        )
    }
}
