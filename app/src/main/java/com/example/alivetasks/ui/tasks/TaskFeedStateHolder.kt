package com.example.alivetasks.ui.tasks

import android.util.Log
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.data.repository.TaskFeedRepository
import com.example.alivetasks.domain.task.TaskCollections
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

internal sealed interface TaskFeedState {
    data object Loading : TaskFeedState
    data object Failed : TaskFeedState
    data class Ready(val tasks: List<TaskWithRelatedNames>) : TaskFeedState
}

/** Owns the observable task collection state used across planning and library surfaces. */
internal class TaskFeedStateHolder(
    private val repository: TaskFeedRepository,
    scope: CoroutineScope,
    private val currentDate: StateFlow<String>
) {
    private val readAttempt = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val feed: StateFlow<TaskFeedState> = readAttempt.flatMapLatest {
        repository.observeAllTasks()
            .map<List<TaskWithRelatedNames>, TaskFeedState> { TaskFeedState.Ready(it) }
            .onStart { emit(TaskFeedState.Loading) }
            .catch { error ->
                Log.e("TaskFeedStateHolder", "Could not load tasks", error)
                emit(TaskFeedState.Failed)
            }
    }.flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), TaskFeedState.Loading)

    val allTasks: StateFlow<List<TaskWithRelatedNames>> = feed
        .filterIsInstance<TaskFeedState.Ready>()
        .map { it.tasks }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dueBefore: StateFlow<List<TaskWithRelatedNames>> = combine(allTasks, currentDate, TaskCollections::dueBefore)
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val today: StateFlow<List<TaskWithRelatedNames>> = combine(allTasks, currentDate, TaskCollections::scheduledFor)
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val upcoming: StateFlow<List<TaskWithRelatedNames>> = combine(allTasks, currentDate, TaskCollections::upcoming)
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val withoutDate: StateFlow<List<TaskWithRelatedNames>> = allTasks.map(TaskCollections::withoutDate)
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val overdue: StateFlow<List<TaskWithRelatedNames>> = combine(allTasks, currentDate, TaskCollections::overdue)
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val overcrossed: StateFlow<List<TaskWithRelatedNames>> = allTasks.map(TaskCollections::overcrossed)
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun retry() { readAttempt.update { it + 1 } }
}
