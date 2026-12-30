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
import android.content.Context
import org.json.JSONArray
import java.time.LocalDate

internal enum class LibraryCollectionKind(val routeName: String) {
    Home("Day thread"), Tasks("All tasks"), Projects("Projects"), Notes("Notes");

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
    var endDate by mutableStateOf("")
    var project by mutableStateOf(project)
    var selection by mutableStateOf(selection)
    var targetSort by mutableStateOf(false)
    var collectionSort by mutableStateOf<CollectionSort?>(null)
    var taskSort by mutableStateOf(QueueSort.Oldest)
    var homeSort by mutableStateOf<QueueSort?>(null)
    var taskGroup by mutableStateOf(TaskGroup.None)
    var collapseGroups by mutableStateOf<Boolean?>(null)
    var taskProject by mutableStateOf<String?>(null)
    var taskPriority by mutableStateOf<String?>(null)
    var taskNote by mutableStateOf<String?>(null)
    var taskGroupExpansionOverrides by mutableStateOf(emptySet<Pair<TaskGroup, String>>())
    fun matchesDate(start: String?, end: String? = start): Boolean =
        date.isEmpty() || (!start.isNullOrBlank() && start <= endDate.ifEmpty { date } && (end ?: start) >= date)

    fun setDates(start: LocalDate?, end: LocalDate? = null) {
        date = start?.toString().orEmpty()
        endDate = end?.takeIf { it != start }?.toString().orEmpty()
    }

    fun dateLabel(): String? = date.takeIf(String::isNotEmpty)?.let { start ->
        if (endDate.isEmpty()) shortDate(start) else "${shortDate(start)} – ${shortDate(endDate)}"
    }

    fun encodeView(includeDates: Boolean = true): String = JSONArray(fields(includeDates)).toString()

    fun applyView(view: CollectionFilter, includeDates: Boolean = true) {
        selection = view.selection
        if (includeDates) {
            date = view.date
            endDate = view.endDate
        }
        project = view.project
        targetSort = view.targetSort
        collectionSort = view.collectionSort
        taskSort = view.taskSort
        homeSort = view.homeSort
        taskGroup = view.taskGroup
        collapseGroups = view.collapseGroups
        taskProject = view.taskProject
        taskPriority = view.taskPriority
        taskNote = view.taskNote
        taskGroupExpansionOverrides = emptySet()
    }

    private fun fields(includeDates: Boolean = true): List<String> = listOf(
        selection, if (includeDates) date else "", project, targetSort.toString(), taskSort.name,
        taskProject?.let { "project:$it" }.orEmpty(), taskPriority.orEmpty(), taskGroup.name,
        taskNote.orEmpty(), collectionSort?.name.orEmpty(), if (includeDates) endDate else "", collapseGroups?.toString().orEmpty(),
        homeSort?.name.orEmpty()
    )

    companion object {
        fun viewSlots(context: Context, kind: LibraryCollectionKind) =
            SavedViewSlots(context.getSharedPreferences("collection_views", Context.MODE_PRIVATE), kind.name)

        fun defaultView(kind: LibraryCollectionKind) =
            CollectionFilter(selection = if (kind == LibraryCollectionKind.Tasks) "Today" else "All")

        fun decodeView(stored: String): CollectionFilter? = runCatching {
            val json = JSONArray(stored)
            fromFields(List(json.length()) { json.getString(it) })
        }.getOrNull()

        fun decodeSavedView(stored: String, kind: LibraryCollectionKind): CollectionFilter? =
            decodeView(stored)?.also { view ->
                if (kind != LibraryCollectionKind.Home && kind.viewTabs().none { it.id == view.selection }) {
                    view.selection = defaultView(kind).selection
                }
                view.setDates(null)
            }

        fun savedView(context: Context, kind: LibraryCollectionKind): CollectionFilter =
            viewSlots(context, kind).entries.values.firstNotNullOfOrNull { decodeSavedView(it.value, kind) }
                ?: defaultView(kind)

        val saver = androidx.compose.runtime.saveable.listSaver<CollectionFilter, String>(
            save = { it.fields() },
            restore = ::fromFields
        )

        private fun fromFields(saved: List<String>): CollectionFilter {
            val hasTaskFilters = saved.size >= 7
            val stored = if (hasTaskFilters) saved.take(5) else saved
            val sort = QueueSort.entries.firstOrNull { it.name == stored.lastOrNull() }
            val fields = if (hasTaskFilters || sort != null) stored.take(4) else stored.takeLast(4)
            return CollectionFilter(fields[0], fields[1], fields[2]).also {
                it.targetSort = fields[3].toBoolean()
                it.taskSort = sort ?: QueueSort.Oldest
                if (hasTaskFilters) {
                    it.taskProject = saved[5].takeIf(String::isNotEmpty)?.removePrefix("project:")
                    it.taskPriority = saved[6].takeIf(String::isNotEmpty)
                    it.taskGroup = TaskGroup.entries.firstOrNull { group -> group.name == saved.getOrNull(7) } ?: TaskGroup.None
                    it.taskNote = saved.getOrNull(8)?.takeIf(String::isNotEmpty)
                    it.collectionSort = CollectionSort.entries.firstOrNull { sort -> sort.name == saved.getOrNull(9) }
                    it.endDate = saved.getOrNull(10).orEmpty()
                    it.collapseGroups = saved.getOrNull(11)?.toBooleanStrictOrNull()
                    it.homeSort = QueueSort.entries.firstOrNull { sort -> sort.name == saved.getOrNull(12) }
                }
            }
        }
    }
}
