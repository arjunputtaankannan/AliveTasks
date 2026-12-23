package com.example.alivetasks.ui.navigation
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

internal enum class ThreadDestination(val routeName: String) {
    HOME("Day thread"), LIBRARY("Library"), SETTINGS("Settings"), QUOTES("Quotes"),
    TASKS("All tasks"), PROJECTS("Projects"), NOTES("Notes"), HABITS("Habits"),
    SECRET_VAULT("Secret vault"), SEARCH("Search"), TASK("Task"), PROJECT("Project"),
    NOTE("Note"), FOCUS("Focus"), ENERGY("Energy"), TIMELINE("Timeline"),
    SCHEDULE("Schedule"), CREATE_TASK("Create task"), CREATE_DATED_TASK("Create dated task"),
    CREATE_PROJECT("Create project"), CREATE_NOTE("Create note"),
    CREATE_PROJECT_TASK("Create project task"), CREATE_PROJECT_NOTE("Create project note"),
    CREATE_TASK_NOTE("Create task note"), CREATE_TASK_PROJECT("Create task project"),
    EDIT_TASK("Edit task"), ASSIGN_PROJECT("Assign project"), TASK_NOTES("Task notes"),
    TIME_BUDGET("Time budget")
}

internal data class ThreadRoute(
    val destination: ThreadDestination?,
    val argument: String? = null,
    private val unknownName: String? = null
) {
    val routeName: String get() = destination?.routeName ?: unknownName.orEmpty()
    val encoded: String get() = argument?.let { "$routeName/$it" } ?: routeName

    companion object {
        fun of(destination: ThreadDestination, argument: String? = null) = ThreadRoute(destination, argument)

        fun parse(path: String): ThreadRoute {
            val separator = path.indexOf('/')
            val name = if (separator < 0) path else path.substring(0, separator)
            val argument = if (separator < 0) null else path.substring(separator + 1)
            return ThreadRoute(ThreadDestination.entries.firstOrNull { it.routeName == name }, argument,
                name.takeIf { ThreadDestination.entries.none { destination -> destination.routeName == it } })
        }
    }
}

internal data class ThreadRouteStack(val entries: List<ThreadRoute>) {
    val current: ThreadRoute get() = entries.last()
    val encoded: String get() = current.encoded
    val size: Int get() = entries.size

    fun push(route: ThreadRoute) = copy(entries = entries + route)
    fun pop() = copy(entries = entries.dropLast(1))
    fun removeHabits() = copy(entries = entries.filterNot { it.destination == ThreadDestination.HABITS })

    companion object {
        val Saver: Saver<ThreadRouteStack, Any> = listSaver(
            save = { stack -> stack.entries.map { it.encoded } },
            restore = { saved -> ThreadRouteStack(saved.map(ThreadRoute::parse)) }
        )

        fun home() = ThreadRouteStack(listOf(ThreadRoute.of(ThreadDestination.HOME)))
        fun of(vararg routes: ThreadRoute) = ThreadRouteStack(routes.toList())
    }
}
