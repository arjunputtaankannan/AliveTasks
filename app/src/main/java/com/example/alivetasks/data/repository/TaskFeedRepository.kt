package com.example.alivetasks.data.repository

import com.example.alivetasks.data.model.TaskWithRelatedNames
import kotlinx.coroutines.flow.Flow

/** Read boundary for task feed state; keeps the feature state holder independent of the CRUD repository. */
interface TaskFeedRepository {
    fun observeAllTasks(): Flow<List<TaskWithRelatedNames>>
}
