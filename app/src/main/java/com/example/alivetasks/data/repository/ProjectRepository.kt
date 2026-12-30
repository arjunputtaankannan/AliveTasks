package com.example.alivetasks.data.repository

import androidx.room.withTransaction
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectAttachmentDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.dao.ProjectMilestoneDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectAttachment
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.widget.WidgetDataNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val projectDao: ProjectDao,
    private val projectMilestoneDao: ProjectMilestoneDao,
    private val projectAttachmentDao: ProjectAttachmentDao,
    private val taskDao: TaskDao,
    private val noteDao: NoteDao,
    private val widgetDataNotifier: WidgetDataNotifier
) : ProjectFeedRepository {
    // --- Projects ---
    override fun observeProjects(): Flow<List<Project>> = projectDao.getAllProjects()

    override fun observeProjectsWithStats(): Flow<List<ProjectWithStats>> = projectDao.getAllProjectsWithStats()

    override fun observeArchivedProjectsWithStats(): Flow<List<ProjectWithStats>> = projectDao.getArchivedProjectsWithStats()

    fun observeProjectMilestones(projectId: String): Flow<List<ProjectMilestone>> =
        projectMilestoneDao.observeForProject(projectId)

    override fun observeAllProjectMilestones(): Flow<List<ProjectMilestone>> = projectMilestoneDao.observeAll()

    fun observeProjectAttachments(projectId: String): Flow<List<ProjectAttachment>> =
        projectAttachmentDao.observeForProject(projectId)

    suspend fun insertProject(project: Project) = withContext(Dispatchers.IO) {
        projectDao.insertProject(project)
    }

    suspend fun saveProjectDraft(
        project: Project,
        isNew: Boolean,
        taskIds: Set<String>,
        noteIds: Set<String>,
        milestones: List<ProjectMilestone>,
        attachments: List<ProjectAttachment>
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            if (isNew) projectDao.insertProject(project) else projectDao.updateProject(project)

            taskDao.getAllTasksWithRelatedNamesDirect().forEach { related ->
                val task = related.task
                val shouldLink = task.id in taskIds
                if ((shouldLink && task.projectId != project.id) || (!shouldLink && task.projectId == project.id)) {
                    taskDao.updateTask(task.copy(projectId = if (shouldLink) project.id else null, lastEditedTime = System.currentTimeMillis()))
                }
            }

            noteDao.getAllNotesWithRelatedNamesDirect().forEach { related ->
                val note = related.note
                val shouldLink = note.id in noteIds
                if ((shouldLink && note.projectId != project.id) || (!shouldLink && note.projectId == project.id)) {
                    noteDao.updateNote(note.copy(projectId = if (shouldLink) project.id else null, lastEditedTime = System.currentTimeMillis()))
                }
            }

            val existingMilestones = projectMilestoneDao.getForProject(project.id)
            val savedMilestoneIds = milestones.mapTo(mutableSetOf()) { it.id }
            existingMilestones.filterNot { it.id in savedMilestoneIds }.forEach { projectMilestoneDao.delete(it.id) }
            milestones.forEach { projectMilestoneDao.insert(it.copy(projectId = project.id)) }

            val existingAttachments = projectAttachmentDao.getForProject(project.id)
            val savedAttachmentIds = attachments.mapTo(mutableSetOf()) { it.id }
            existingAttachments.filterNot { it.id in savedAttachmentIds }.forEach { projectAttachmentDao.delete(it.id) }
            attachments.forEach { projectAttachmentDao.insert(it.copy(projectId = project.id)) }
        }
        syncProjectMilestones(project.id)
    }

    suspend fun saveProjectMilestone(milestone: ProjectMilestone) = withContext(Dispatchers.IO) {
        projectMilestoneDao.insert(milestone)
        syncProjectMilestones(milestone.projectId)
    }

    suspend fun updateProjectMilestone(milestone: ProjectMilestone) = withContext(Dispatchers.IO) {
        projectMilestoneDao.update(milestone)
    }

    suspend fun setMilestonePlannedDate(milestoneId: String, date: String?) = withContext(Dispatchers.IO) {
        projectMilestoneDao.setPlannedDate(milestoneId, date)
    }

    suspend fun toggleProjectMilestone(milestoneId: String, completed: Boolean) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val milestone = projectMilestoneDao.getById(milestoneId) ?: return@withTransaction
            if (completed) {
                val next = projectMilestoneDao.getForProject(milestone.projectId).firstOrNull { it.completedAt == null }
                if (next?.id != milestoneId) return@withTransaction
            }
            projectMilestoneDao.update(
                milestone.copy(completedAt = if (completed) System.currentTimeMillis() else null, autoCompleted = false)
            )
        }
    }

    suspend fun deleteProjectMilestone(milestoneId: String) = withContext(Dispatchers.IO) {
        projectMilestoneDao.delete(milestoneId)
    }

    suspend fun saveProjectAttachment(attachment: ProjectAttachment) = withContext(Dispatchers.IO) {
        projectAttachmentDao.insert(attachment)
    }

    suspend fun deleteProjectAttachment(attachmentId: String) = withContext(Dispatchers.IO) {
        projectAttachmentDao.delete(attachmentId)
    }

    private suspend fun syncProjectMilestones(projectId: String) {
        val milestones = projectMilestoneDao.getForProject(projectId)
        if (milestones.none { !it.linkedTaskIdsJson.isNullOrBlank() }) return
        val tasksById = taskDao.getAllTasksWithRelatedNamesDirect().associateBy { it.task.id }
        milestones.forEach { milestone ->
            val linkedIds = runCatching {
                JSONArray(milestone.linkedTaskIdsJson ?: "[]").let { array ->
                    (0 until array.length()).map { array.getString(it) }
                }
            }.getOrDefault(emptyList())
            if (linkedIds.isEmpty()) return@forEach
            val allLinkedTasksDone = linkedIds.all { id -> tasksById[id]?.task?.status == "Done" }
            when {
                allLinkedTasksDone && milestone.completedAt == null -> projectMilestoneDao.update(
                    milestone.copy(completedAt = System.currentTimeMillis(), autoCompleted = true)
                )
                !allLinkedTasksDone && milestone.autoCompleted -> projectMilestoneDao.update(
                    milestone.copy(completedAt = null, autoCompleted = false)
                )
            }
        }
    }

    suspend fun createProject(
        name: String,
        description: String? = null,
        colorHex: String? = null,
        iconName: String? = null,
        startDate: String? = null,
        endDate: String? = null,
        startTime: String? = null,
        endTime: String? = null,
        priority: String? = "MEDIUM",
        status: String = "IN_PROGRESS",
        linkedTaskIds: Set<String> = emptySet(),
        emoji: String? = null,
        reminderTimeMillis: Long? = null,
        reminderMode: String = ReminderManager.MODE_NOTIFICATION,
        reminderRulesJson: String? = null,
        milestoneNames: List<String> = emptyList(),
        linkedNoteIds: Set<String> = emptySet(),
        templateName: String? = null
    ): Project {
        val project = Project(
            id = UUID.randomUUID().toString(),
            name = name,
            description = description,
            colorHex = colorHex,
            iconName = iconName,
            templateName = templateName,
            emoji = emoji,
            reminderTimeMillis = reminderTimeMillis,
            reminderMode = reminderMode,
            reminderRulesJson = reminderRulesJson,
            startDate = startDate,
            endDate = endDate,
            startTime = startTime,
            endTime = endTime,
            priority = priority ?: "MEDIUM",
            status = status,
            createdTime = System.currentTimeMillis(),
            lastEditedTime = System.currentTimeMillis()
        )
        withContext<Unit>(Dispatchers.IO) {
            database.withTransaction {
                projectDao.insertProject(project)
                milestoneNames.forEachIndexed { index, title ->
                    projectMilestoneDao.insert(ProjectMilestone(projectId = project.id, title = title, position = index))
                }
                linkedTaskIds.forEach { id ->
                    val task = checkNotNull(taskDao.getTaskByIdDirect(id))
                    check(task.deletedAt == null && task.projectId == null)
                    taskDao.updateTask(task.copy(projectId = project.id, lastEditedTime = System.currentTimeMillis()))
                }
                updateProjectNoteLinks(project.id, linkedNoteIds, emptySet(), System.currentTimeMillis())
            }
            ReminderManager.syncProjectReminder(context, project)
            if (linkedNoteIds.isNotEmpty()) widgetDataNotifier.refreshNotes()
        }
        return project
    }

    suspend fun saveProjectDetails(project: Project, add: Set<String>, remove: Set<String>,
        addNotes: Set<String> = emptySet(), removeNotes: Set<String> = emptySet()
    ): Unit = withContext(Dispatchers.IO) {
        database.withTransaction {
            val current = checkNotNull(projectDao.getProjectByIdDirect(project.id))
            check(current.deletedAt == null)
            val now = System.currentTimeMillis()
            projectDao.updateProject(current.copy(name = project.name, description = project.description,
                emoji = project.emoji, colorHex = project.colorHex, startDate = project.startDate, endDate = project.endDate,
                reminderTimeMillis = project.reminderTimeMillis, reminderMode = project.reminderMode,
                reminderRulesJson = project.reminderRulesJson,
                priority = project.priority, lastEditedTime = now))
            // Only touch links the user changed. Never take a task from another project.
            for (id in add + remove) {
                val task = checkNotNull(taskDao.getTaskByIdDirect(id))
                check(task.deletedAt == null && (task.projectId == null || task.projectId == project.id))
                taskDao.updateTask(task.copy(projectId = if (id in add) project.id else null, lastEditedTime = now))
            }
            if (add.isNotEmpty() || remove.isNotEmpty()) syncProjectMilestones(project.id)
            updateProjectNoteLinks(project.id, addNotes, removeNotes, now)
        }
        projectDao.getProjectByIdDirect(project.id)?.let { ReminderManager.syncProjectReminder(context, it) }
        notifyWidgetsDataChanged()
        widgetDataNotifier.refreshNotes()
    }

    private suspend fun updateProjectNoteLinks(projectId: String, add: Set<String>, remove: Set<String>, modified: Long) {
        add.forEach { id ->
            val note = checkNotNull(noteDao.getNoteByIdDirect(id))
            check(note.deletedAt == null && (note.projectId == null || note.projectId == projectId))
            noteDao.updateNote(note.copy(projectId = projectId, lastEditedTime = modified))
        }
        remove.forEach { id ->
            val note = noteDao.getNoteByIdDirect(id)
            if (note?.projectId == projectId && note.deletedAt == null) {
                noteDao.updateNote(note.copy(projectId = null, lastEditedTime = modified))
            }
        }
    }

    suspend fun updateProject(project: Project) = withContext(Dispatchers.IO) {
        projectDao.updateProject(project.copy(lastEditedTime = System.currentTimeMillis()))
        ReminderManager.syncProjectReminder(context, project)
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        projectDao.getProjectByIdOnce(projectId)?.let { project ->
            projectDao.updateProject(project.copy(deletedAt = System.currentTimeMillis(), lastEditedTime = System.currentTimeMillis()))
            ReminderManager.cancelReminder(context, projectId)
        }
    }

    suspend fun restoreProject(projectId: String) = withContext(Dispatchers.IO) {
        projectDao.getProjectByIdOnce(projectId)?.let { project ->
            val restored = project.copy(deletedAt = null, archivedAt = null, lastEditedTime = System.currentTimeMillis())
            projectDao.updateProject(restored)
            ReminderManager.syncProjectReminder(context, restored)
        }
    }


    internal suspend fun syncMilestones(projectId: String) {
        syncProjectMilestones(projectId)
    }

    internal suspend fun setArchiveState(projectId: String, archived: Boolean): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val changed = projectDao.setProjectArchiveState(projectId, now.takeIf { archived }, now) > 0
        if (changed) projectDao.getProjectByIdDirect(projectId)?.let { ReminderManager.syncProjectReminder(context, it) }
        changed
    }

    private fun notifyWidgetsDataChanged() = widgetDataNotifier.refreshTasks()
}
