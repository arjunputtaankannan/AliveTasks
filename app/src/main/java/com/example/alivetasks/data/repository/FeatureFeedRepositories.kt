package com.example.alivetasks.data.repository

import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import kotlinx.coroutines.flow.Flow

interface NotesFeedRepository {
    fun observeAllNotes(): Flow<List<NoteWithRelatedNames>>
}

interface ProjectFeedRepository {
    fun observeProjects(): Flow<List<Project>>
    fun observeProjectsWithStats(): Flow<List<ProjectWithStats>>
    fun observeArchivedProjectsWithStats(): Flow<List<ProjectWithStats>>
    fun observeAllProjectMilestones(): Flow<List<ProjectMilestone>>
}

interface HabitFeedRepository {
    fun observeHabits(): Flow<List<Habit>>
}
