package com.example.alivetasks.data.repository

import androidx.room.withTransaction
import com.example.alivetasks.domain.project.isMilestoneDateValid
import com.example.alivetasks.reminder.shiftReminderRules
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectAttachmentDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.dao.incomingProjectPriorities
import com.example.alivetasks.data.dao.ProjectMilestoneDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectAttachment
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.model.isEssential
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

    class EssentialConflict(val previous: Project) : IllegalStateException()

    // Check the confirmed ID inside the same transaction as the write. A different
    // project may have become Essential while the replacement dialog was open.
    private suspend fun reserveEssential(id: String, replaceId: String?) {
        val previous = projectDao.essentialProject() ?: return
        if (previous.id == id) return
        if (previous.id != replaceId) throw EssentialConflict(previous)
        check(projectDao.setPriority(previous.id, TaskPriority.ShouldDo.label, System.currentTimeMillis()) == 1)
    }

    private suspend fun writeProject(project: Project, isNew: Boolean, replaceId: String?) {
        val saved = if (project.isEssential) {
            if (!isNew) check(isActiveProject(project.id))
            reserveEssential(project.id, replaceId)
            project.copy(priority = TaskPriority.Essential.label)
        } else project
        if (isNew) projectDao.insertProject(saved) else projectDao.updateProject(saved)
    }

    suspend fun insertProject(project: Project, replaceId: String? = null) = database.withTransaction {
        writeProject(project, true, replaceId)
    }

    suspend fun saveProjectDraft(
        project: Project,
        isNew: Boolean,
        taskIds: Set<String>,
        noteIds: Set<String>,
        milestones: List<ProjectMilestone>,
        attachments: List<ProjectAttachment>,
        replaceId: String? = null
    ) = withContext(Dispatchers.IO) {
        require(milestones.all { it.title.isNotBlank() && isMilestoneDateValid(it.plannedAt, project.startDate, project.endDate) })
        database.withTransaction {
            writeProject(project, isNew, replaceId)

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
            syncProjectMilestones(project.id)
        }
    }

    private suspend fun isActiveProject(id: String): Boolean =
        projectDao.getProjectByIdDirect(id)?.let { it.deletedAt == null && it.archivedAt == null } == true

    suspend fun setPriority(id: String, priority: String, replaceId: String? = null): Boolean =
        database.withTransaction {
            val choice = TaskPriority.from(priority)
            if (choice == TaskPriority.Essential) {
                if (!isActiveProject(id)) return@withTransaction false
                reserveEssential(id, replaceId)
            }
            projectDao.setPriority(id, choice.label, System.currentTimeMillis()) > 0
        }

    suspend fun setReminder(id: String, time: Long?, mode: String, rules: String): Boolean = withContext(Dispatchers.IO) {
        if (projectDao.setReminder(id, time, mode, rules, System.currentTimeMillis()) == 0) return@withContext false
        projectDao.getProjectByIdDirect(id)?.let { ReminderManager.syncProjectReminder(context, it) }
        true
    }

    private suspend fun validateTarget(projectId: String, date: String?) {
        val project = checkNotNull(projectDao.getProjectByIdDirect(projectId))
        check(project.deletedAt == null && project.archivedAt == null)
        require(isMilestoneDateValid(date, project.startDate, project.endDate))
    }

    private suspend fun fitsTimeline(id: String, start: String?, end: String?) =
        projectMilestoneDao.getForProject(id).all { isMilestoneDateValid(it.plannedAt, start, end) }

    suspend fun changeProjectDates(id: String, start: String, end: String): Boolean = withContext(Dispatchers.IO) {
        val updated = database.withTransaction {
            val current = projectDao.getProjectByIdDirect(id) ?: return@withTransaction null
            if (current.archivedAt != null || current.deletedAt != null || start > end ||
                !fitsTimeline(id, start, end)) return@withTransaction null
            val next = current.copy(startDate = start, endDate = end, lastEditedTime = System.currentTimeMillis(),
                reminderRulesJson = shiftReminderRules(current.reminderRulesJson, current.startDate ?: current.endDate, start, end))
            projectDao.updateProject(next)
            next
        } ?: return@withContext false
        ReminderManager.syncProjectReminder(context, updated)
        true
    }

    suspend fun saveProjectMilestone(milestone: ProjectMilestone) = database.withTransaction {
        validateTarget(milestone.projectId, milestone.plannedAt)
        require(milestone.title.isNotBlank())
        val last = projectMilestoneDao.getForProject(milestone.projectId).maxOfOrNull { it.position } ?: -1
        projectMilestoneDao.insert(milestone.copy(position = last + 1))
        syncProjectMilestones(milestone.projectId)
    }

    suspend fun updateProjectMilestone(milestone: ProjectMilestone) = database.withTransaction {
        val current = checkNotNull(projectMilestoneDao.getById(milestone.id))
        validateTarget(current.projectId, milestone.plannedAt)
        require(milestone.title.isNotBlank())
        projectMilestoneDao.update(current.copy(title = milestone.title, plannedAt = milestone.plannedAt))
    }

    suspend fun setMilestonePlannedDate(milestoneId: String, date: String?) = database.withTransaction {
        val current = checkNotNull(projectMilestoneDao.getById(milestoneId))
        validateTarget(current.projectId, date)
        projectMilestoneDao.setPlannedDate(milestoneId, date)
    }

    suspend fun toggleProjectMilestone(milestoneId: String, completed: Boolean): Boolean = database.withTransaction {
        val milestone = projectMilestoneDao.getById(milestoneId) ?: return@withTransaction false
        if (!isActiveProject(milestone.projectId)) return@withTransaction false
        if ((milestone.completedAt != null) == completed) return@withTransaction true
        if (completed) {
            val next = projectMilestoneDao.getForProject(milestone.projectId).firstOrNull { it.completedAt == null }
            if (next?.id != milestoneId) return@withTransaction false
        }
        projectMilestoneDao.update(
            milestone.copy(completedAt = if (completed) System.currentTimeMillis() else null, autoCompleted = false)
        )
        true
    }

    suspend fun deleteProjectMilestone(milestoneId: String): Boolean = database.withTransaction {
        val milestone = projectMilestoneDao.getById(milestoneId) ?: return@withTransaction false
        if (!isActiveProject(milestone.projectId)) return@withTransaction false
        projectMilestoneDao.delete(milestoneId)
        true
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
        val completedIds = projectMilestoneDao.completedTaskIds(projectId).toSet()
        milestones.forEach { milestone ->
            val linkedIds = runCatching {
                JSONArray(milestone.linkedTaskIdsJson ?: "[]").let { array ->
                    (0 until array.length()).map { array.getString(it) }
                }
            }.getOrDefault(emptyList())
            if (linkedIds.isEmpty()) return@forEach
            val allLinkedTasksDone = completedIds.containsAll(linkedIds)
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
        templateName: String? = null,
        milestoneDates: List<String?> = emptyList(),
        replaceId: String? = null
    ): Project {
        require(milestoneDates.isEmpty() || milestoneDates.size == milestoneNames.size)
        require(milestoneDates.all { isMilestoneDateValid(it, startDate, endDate) })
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
                writeProject(project, true, replaceId)
                milestoneNames.forEachIndexed { index, title ->
                    projectMilestoneDao.insert(ProjectMilestone(projectId = project.id, title = title,
                        plannedAt = milestoneDates.getOrNull(index), position = index))
                }
                linkedTaskIds.forEach { id ->
                    val task = checkNotNull(taskDao.getTaskByIdDirect(id))
                    check(task.deletedAt == null && task.projectId == null)
                    taskDao.updateTask(task.copy(projectId = project.id, lastEditedTime = System.currentTimeMillis()))
                }
                updateProjectNoteLinks(project.id, linkedNoteIds, emptySet(), System.currentTimeMillis())
            }
            ReminderManager.syncProjectReminder(context, project)
            if (linkedTaskIds.isNotEmpty()) widgetDataNotifier.refreshTasks()
            if (linkedNoteIds.isNotEmpty()) widgetDataNotifier.refreshNotes()
        }
        return project
    }

    suspend fun saveProjectDetails(project: Project, add: Set<String>, remove: Set<String>,
        addNotes: Set<String> = emptySet(), removeNotes: Set<String> = emptySet(),
        replaceId: String? = null
    ): Unit = withContext(Dispatchers.IO) {
        database.withTransaction {
            val current = checkNotNull(projectDao.getProjectByIdDirect(project.id))
            check(current.deletedAt == null && current.archivedAt == null)
            if (current.startDate != project.startDate || current.endDate != project.endDate) {
                require(fitsTimeline(project.id, project.startDate, project.endDate))
            }
            val now = System.currentTimeMillis()
            writeProject(current.copy(name = project.name, description = project.description,
                templateName = project.templateName,
                emoji = project.emoji, colorHex = project.colorHex, startDate = project.startDate, endDate = project.endDate,
                reminderTimeMillis = project.reminderTimeMillis, reminderMode = project.reminderMode,
                reminderRulesJson = project.reminderRulesJson,
                priority = project.priority, lastEditedTime = now), false, replaceId)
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

    suspend fun updateProject(project: Project, replaceId: String? = null) = withContext(Dispatchers.IO) {
        database.withTransaction {
            writeProject(project.copy(lastEditedTime = System.currentTimeMillis()), false, replaceId)
        }
        ReminderManager.syncProjectReminder(context, project)
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        projectDao.getProjectByIdOnce(projectId)?.let { project ->
            projectDao.updateProject(project.copy(deletedAt = System.currentTimeMillis(), lastEditedTime = System.currentTimeMillis()))
            ReminderManager.cancelReminder(context, projectId)
        }
    }

    private suspend fun restorePriority(project: Project): Project =
        incomingProjectPriorities(listOf(project), projectDao.essentialProject()?.id).single()

    suspend fun restoreProject(projectId: String) = withContext(Dispatchers.IO) {
        val restored = database.withTransaction {
            val project = projectDao.getProjectByIdOnce(projectId) ?: return@withTransaction null
            restorePriority(project.copy(deletedAt = null, archivedAt = null, lastEditedTime = System.currentTimeMillis()))
                .also { projectDao.updateProject(it) }
        }
        if (restored != null) ReminderManager.syncProjectReminder(context, restored)
    }


    internal suspend fun syncMilestones(projectId: String) {
        database.withTransaction { syncProjectMilestones(projectId) }
    }

    internal suspend fun setArchiveState(projectId: String, archived: Boolean): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val changed = database.withTransaction {
            if (archived) return@withTransaction projectDao.setProjectArchiveState(projectId, now, now) > 0
            val project = projectDao.getProjectByIdDirect(projectId) ?: return@withTransaction false
            if (project.archivedAt == null || project.deletedAt != null) return@withTransaction false
            projectDao.updateProject(restorePriority(project.copy(archivedAt = null, lastEditedTime = now)))
            true
        }
        if (changed) projectDao.getProjectByIdDirect(projectId)?.let { ReminderManager.syncProjectReminder(context, it) }
        changed
    }

    private fun notifyWidgetsDataChanged() = widgetDataNotifier.refreshTasks()
}
