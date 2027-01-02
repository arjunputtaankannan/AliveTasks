package com.example.alivetasks.data.repository

import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.dao.HabitDao
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.dao.normalizeIncomingPriority
import com.example.alivetasks.data.dao.incomingProjectPriorities
import com.example.alivetasks.widget.WidgetDataNotifier
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Creates and removes the optional starter workspace as one cohesive data operation. */
@Singleton
class SampleWorkspaceRepository @Inject constructor(
    private val database: AppDatabase,
    private val projectDao: ProjectDao,
    private val taskDao: TaskDao,
    private val noteDao: NoteDao,
    private val habitDao: HabitDao,
    private val widgetDataNotifier: WidgetDataNotifier
) {
    suspend fun hasSampleWorkspace(): Boolean = withContext(Dispatchers.IO) {
        projectDao.getExistingIds(SampleWorkspaceData.projectIds).isNotEmpty() ||
            taskDao.getExistingIds(SampleWorkspaceData.taskIds).isNotEmpty() ||
            noteDao.getExistingIds(SampleWorkspaceData.noteIds).isNotEmpty() ||
            habitDao.getExistingIds(SampleWorkspaceData.habitIds).isNotEmpty()
    }

    suspend fun loadSampleWorkspace(): Boolean = withContext(Dispatchers.IO) {
        fillMissingSampleWorkspace()
    }

    /** Removes only the records whose IDs belong to the sample workspace above. */
    suspend fun clearSampleWorkspace(): Boolean = withContext(Dispatchers.IO) {
        val existed = hasSampleWorkspace()

        database.withTransaction {
            noteDao.deleteNotesByIds(SampleWorkspaceData.noteIds)
            taskDao.deleteTasksByIds(SampleWorkspaceData.taskIds)
            projectDao.deleteProjectsByIds(SampleWorkspaceData.projectIds)
            habitDao.deleteHabitsByIds(SampleWorkspaceData.habitIds)
        }
        if (existed) {
            notifyWidgetsDataChanged()
            notifyNoteWidgetsChanged()
        }
        existed
    }

    private suspend fun fillMissingSampleWorkspace(): Boolean {
        val today = LocalDate.now()
        val now = System.currentTimeMillis()
        var addedRecords = false

        database.withTransaction {
            val existingProjects = projectDao.getExistingIds(SampleWorkspaceData.projectIds).toSet()
            val projectsToAdd = SampleWorkspaceData.projects(today, now).filterNot { it.id in existingProjects }
            if (projectsToAdd.isNotEmpty()) {
                projectDao.insertProjects(incomingProjectPriorities(projectsToAdd, projectDao.essentialProject()?.id))
                addedRecords = true
            }

            val existingTasks = taskDao.getExistingIds(SampleWorkspaceData.taskIds).toSet()
            val tasksToAdd = SampleWorkspaceData.tasks(today, now).filterNot { it.id in existingTasks }
            if (tasksToAdd.isNotEmpty()) {
                tasksToAdd.forEach { taskDao.insertTask(taskDao.normalizeIncomingPriority(it)) }
                addedRecords = true
            }

            val existingNotes = noteDao.getExistingIds(SampleWorkspaceData.noteIds).toSet()
            val notesToAdd = SampleWorkspaceData.notes(today, now).filterNot { it.id in existingNotes }
            if (notesToAdd.isNotEmpty()) {
                noteDao.insertNotes(notesToAdd)
                addedRecords = true
            }

            val newProjectIds = projectsToAdd.mapTo(mutableSetOf()) { it.id }
            SampleWorkspaceData.milestones(today).filter { it.projectId in newProjectIds }.forEach {
                database.projectMilestoneDao().insert(it)
            }

            val existingHabits = habitDao.getExistingIds(SampleWorkspaceData.habitIds).toSet()
            val habitsToAdd = SampleWorkspaceData.habits(today).filterNot { it.id in existingHabits }
            if (habitsToAdd.isNotEmpty()) {
                habitDao.insertHabits(habitsToAdd)
                addedRecords = true
            }
        }
        if (addedRecords) {
            notifyWidgetsDataChanged()
            notifyNoteWidgetsChanged()
        }
        return addedRecords
    }


    private fun notifyWidgetsDataChanged() {
        widgetDataNotifier.refreshTasks()
    }

    private fun notifyNoteWidgetsChanged() {
        widgetDataNotifier.refreshNotes()
    }
}
