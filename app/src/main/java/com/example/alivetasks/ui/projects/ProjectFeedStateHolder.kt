package com.example.alivetasks.ui.projects

import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.repository.ProjectFeedRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

internal class ProjectFeedStateHolder(repository: ProjectFeedRepository, scope: CoroutineScope) {
    val projects: StateFlow<List<Project>> = repository.observeProjects()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val withStats: StateFlow<List<ProjectWithStats>> = repository.observeProjectsWithStats()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val archived: StateFlow<List<ProjectWithStats>> = repository.observeArchivedProjectsWithStats()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val milestones: StateFlow<List<ProjectMilestone>> = repository.observeAllProjectMilestones()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())
}
