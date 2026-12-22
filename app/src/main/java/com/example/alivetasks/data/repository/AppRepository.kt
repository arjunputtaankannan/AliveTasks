package com.example.alivetasks.data.repository

import com.example.alivetasks.data.model.TaskNoteChange
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.alivetasks.data.model.CollectionBatchAction
import com.example.alivetasks.data.model.CollectionBatchAction.*
import androidx.room.withTransaction
import com.example.alivetasks.R
import com.example.alivetasks.data.dao.HabitDao
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.dao.ProjectAttachmentDao
import com.example.alivetasks.data.dao.ProjectMilestoneDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectAttachment
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.dao.normalizeIncomingPriority
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.util.RecurrenceHelper
import com.example.alivetasks.widget.NoteWidgetProvider
import com.example.alivetasks.widget.TaskWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

internal data class TaskCompletionUndo(val before: Task, val after: Task)

internal data class CollectionBatchResult(
    val changedIds: Set<String>,
    val completionReceipts: List<TaskCompletionUndo>,
    val failedCount: Int
)

@Singleton
class AppRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val projectDao: ProjectDao,
    private val projectMilestoneDao: ProjectMilestoneDao,
    private val projectAttachmentDao: ProjectAttachmentDao,
    private val taskDao: TaskDao,
    private val noteDao: NoteDao,
    private val habitDao: HabitDao
) {

    suspend fun hasSampleWorkspace(): Boolean = withContext(Dispatchers.IO) {
        projectDao.getExistingIds(SampleWorkspaceData.projectIds).isNotEmpty() ||
            taskDao.getExistingIds(SampleWorkspaceData.taskIds).isNotEmpty() ||
            noteDao.getExistingIds(SampleWorkspaceData.noteIds).isNotEmpty() ||
            habitDao.getExistingIds(SampleWorkspaceData.habitIds).isNotEmpty()
    }

    suspend fun loadSampleWorkspace(): Boolean = withContext(Dispatchers.IO) {
        if (hasSampleWorkspace()) return@withContext fillMissingSampleWorkspace()

        val today = LocalDate.now()
        val pastDay = today.minusDays(2).toString()
        val yesterday = today.minusDays(1).toString()
        val todayString = today.toString()
        val tomorrow = today.plusDays(1).toString()
        val nextWeek = today.plusDays(6).toString()
        val now = System.currentTimeMillis()
        val homeProjectId = "sample_project_home_refresh"
        val learningProjectId = "sample_project_learning_plan"
        val taskPlanRoom = "sample_task_plan_room"
        val taskChoosePaint = "sample_task_choose_paint"
        val taskSendInvite = "sample_task_send_invite"
        val taskReviewLaunch = "sample_task_review_launch"
        val taskBookDentist = "sample_task_book_dentist"
        val taskReading = "sample_task_reading_list"
        val taskUnscheduled = "sample_task_unscheduled_idea"

        database.withTransaction {
            projectDao.insertProject(
                Project(
                    id = homeProjectId,
                    name = "Make the new place feel like home",
                    description = "A practical plan for settling into the apartment.",
                    colorHex = "#5266C8",
                    iconName = "home",
                    startDate = pastDay,
                    endDate = nextWeek,
                    priority = "HIGH",
                    createdTime = now,
                    lastEditedTime = now,
                    isPinned = true
                )
            )
            projectDao.insertProject(
                Project(
                    id = learningProjectId,
                    name = "Build a steady reading habit",
                    description = "Make room for focused reading during the week.",
                    colorHex = "#7B6C9B",
                    iconName = "book",
                    startDate = todayString,
                    endDate = nextWeek,
                    priority = "MEDIUM",
                    createdTime = now,
                    lastEditedTime = now
                )
            )

            val tasks = listOf(
                Task(id = taskPlanRoom, taskName = "Measure the living room for the sofa", taskDescription = "Check the doorway width too before ordering.", priority = "High", dueStartDate = pastDay, dueEndDate = pastDay, projectId = homeProjectId, createdTime = now, lastEditedTime = now, status = "Done", completedAt = now - 86_400_000, startTime = "10:00", endTime = "10:30"),
                Task(id = taskChoosePaint, taskName = "Compare warm white paint samples", taskDescription = "Look at the samples in morning and evening light.", priority = "Medium", dueStartDate = yesterday, dueEndDate = yesterday, projectId = homeProjectId, createdTime = now, lastEditedTime = now, status = "Not started", startTime = "16:00", endTime = "16:30"),
                Task(id = taskSendInvite, taskName = "Send the housewarming details", taskDescription = "Share the address and ask about dietary needs.", priority = "Medium", dueStartDate = todayString, dueEndDate = todayString, projectId = homeProjectId, createdTime = now, lastEditedTime = now, startTime = "18:00", endTime = "18:20"),
                Task(id = taskReviewLaunch, taskName = "Review the moving checklist", taskDescription = "Confirm what still needs to be packed and who is bringing the boxes.", priority = "High", dueStartDate = todayString, dueEndDate = todayString, projectId = homeProjectId, createdTime = now, lastEditedTime = now, status = "In progress", startTime = "09:30", endTime = "10:15"),
                Task(id = taskBookDentist, taskName = "Book a dentist appointment", taskDescription = "Ask for an appointment after school.", priority = "Low", dueStartDate = tomorrow, dueEndDate = tomorrow, projectId = null, createdTime = now, lastEditedTime = now),
                Task(id = taskReading, taskName = "Read the next chapter", taskDescription = "Continue the book before the weekend.", priority = "Medium", dueStartDate = nextWeek, dueEndDate = nextWeek, projectId = learningProjectId, createdTime = now, lastEditedTime = now, startTime = "19:00", endTime = "19:30"),
                Task(id = taskUnscheduled, taskName = "Look into a small entryway shoe rack", taskDescription = "Save a few options that fit the space.", priority = "Low", projectId = homeProjectId, createdTime = now, lastEditedTime = now)
            )
            tasks.forEach { taskDao.insertTask(taskDao.normalizeIncomingPriority(it)) }

            noteDao.insertNote(
                Note(
                    id = "sample_note_room_measurements",
                    title = "Living room measurements",
                    content = "Wall by the window: 312 cm\nDoorway clearance: 84 cm\nLeave space for the radiator.",
                    projectId = homeProjectId,
                    taskId = taskPlanRoom,
                    taskIdsJson = "[\"$taskPlanRoom\"]",
                    createdTime = now,
                    lastEditedTime = now
                )
            )
            noteDao.insertNote(
                Note(
                    id = "sample_note_housewarming_list",
                    title = "Housewarming list",
                    content = "Drinks and snacks\nExtra chairs from the community room\nSend directions with the invite.",
                    projectId = homeProjectId,
                    taskId = taskSendInvite,
                    taskIdsJson = "[\"$taskSendInvite\"]",
                    createdTime = now,
                    lastEditedTime = now
                )
            )
            noteDao.insertNote(
                Note(
                    id = "sample_note_reading_queue",
                    title = "Reading queue",
                    content = "Finish the current chapter, then choose one short book for next week.",
                    projectId = learningProjectId,
                    taskId = taskReading,
                    taskIdsJson = "[\"$taskReading\"]",
                    createdTime = now,
                    lastEditedTime = now
                )
            )
            habitDao.insertHabit(Habit(id = "sample_habit_morning_walk", name = "Take a morning walk", streak = 4, maximumStreak = 9, lastCompletionDate = yesterday))
            habitDao.insertHabit(Habit(id = "sample_habit_reading", name = "Read for 20 minutes", streak = 2, maximumStreak = 6, lastCompletionDate = yesterday))
            habitDao.insertHabit(Habit(id = "sample_habit_water", name = "Fill the water bottle", streak = 0, maximumStreak = 5))
        }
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
                projectDao.insertProjects(projectsToAdd)
                addedRecords = true
            }

            val existingTasks = taskDao.getExistingIds(SampleWorkspaceData.taskIds).toSet()
            val tasksToAdd = SampleWorkspaceData.tasks(today, now).filterNot { it.id in existingTasks }
            if (tasksToAdd.isNotEmpty()) {
                tasksToAdd.forEach { taskDao.insertTask(taskDao.normalizeIncomingPriority(it)) }
                addedRecords = true
            }

            val existingNotes = noteDao.getExistingIds(SampleWorkspaceData.noteIds).toSet()
            val notesToAdd = SampleWorkspaceData.notes(now).filterNot { it.id in existingNotes }
            if (notesToAdd.isNotEmpty()) {
                noteDao.insertNotes(notesToAdd)
                addedRecords = true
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

    // --- Projects ---
    fun observeProjects(): Flow<List<Project>> = projectDao.getAllProjects()

    fun observeProjectsWithStats(): Flow<List<ProjectWithStats>> = projectDao.getAllProjectsWithStats()

    fun observeArchivedProjectsWithStats(): Flow<List<ProjectWithStats>> = projectDao.getArchivedProjectsWithStats()

    fun observeProjectMilestones(projectId: String): Flow<List<ProjectMilestone>> =
        projectMilestoneDao.observeForProject(projectId)

    fun observeAllProjectMilestones(): Flow<List<ProjectMilestone>> = projectMilestoneDao.observeAll()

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

    suspend fun toggleProjectMilestone(milestoneId: String, completed: Boolean) = withContext(Dispatchers.IO) {
        val milestone = projectMilestoneDao.getById(milestoneId) ?: return@withContext
        projectMilestoneDao.update(
            milestone.copy(completedAt = if (completed) System.currentTimeMillis() else null, autoCompleted = false)
        )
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
        emoji: String? = null
    ): Project {
        val project = Project(
            id = UUID.randomUUID().toString(),
            name = name,
            description = description,
            colorHex = colorHex,
            iconName = iconName,
            emoji = emoji,
            startDate = startDate,
            endDate = endDate,
            startTime = startTime,
            endTime = endTime,
            priority = priority ?: "MEDIUM",
            status = status,
            createdTime = System.currentTimeMillis(),
            lastEditedTime = System.currentTimeMillis()
        )
        withContext(Dispatchers.IO) {
            database.withTransaction {
                projectDao.insertProject(project)
                linkedTaskIds.forEach { id ->
                    val task = checkNotNull(taskDao.getTaskByIdDirect(id))
                    check(task.deletedAt == null && task.projectId == null)
                    taskDao.updateTask(task.copy(projectId = project.id, lastEditedTime = System.currentTimeMillis()))
                }
            }
        }
        return project
    }

    internal suspend fun applyCollectionBatchAction(
        action: CollectionBatchAction,
        ids: Set<String>
    ): CollectionBatchResult = withContext(Dispatchers.IO) {
        val changed = mutableSetOf<String>()
        val receipts = mutableListOf<TaskCompletionUndo>()
        var failed = 0
        for (id in ids) {
            try {
                if (applyCollectionAction(action, id, receipts)) changed += id
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("AppRepository", "Collection action failed: $action", error)
                failed++
            }
        }
        CollectionBatchResult(changed, receipts, failed)
    }

    private suspend fun applyCollectionAction(
        action: CollectionBatchAction,
        id: String,
        receipts: MutableList<TaskCompletionUndo>
    ): Boolean {
        return when (action) {
            CompleteTasks, ReopenTasks -> {
                val task = taskDao.getTaskByIdDirect(id) ?: return false
                val done = action == CompleteTasks
                if (task.deletedAt != null || (task.status == "Done") == done) return false
                val receipt = changeTaskStatusWithUndo(id, done) ?: return false
                receipts += receipt
                true
            }
            ArchiveTasks, RestoreTasks -> {
                val task = taskDao.getTaskByIdDirect(id) ?: return false
                val archive = action == ArchiveTasks
                if ((task.deletedAt != null) == archive) return false
                if (archive) deleteTask(id) else restoreTask(id)
                true
            }
            ArchiveNotes, RestoreNotes -> {
                val note = noteDao.getNoteByIdDirect(id) ?: return false
                val archive = action == ArchiveNotes
                if ((note.deletedAt != null) == archive) return false
                if (archive) deleteNote(id) else restoreNote(id)
                true
            }
            FavoriteNotes, UnfavoriteNotes -> {
                val note = noteDao.getNoteByIdDirect(id) ?: return false
                val favorite = action == FavoriteNotes
                if (note.deletedAt != null || note.isPinned == favorite) return false
                toggleNotePinned(id, favorite)
                true
            }
            ArchiveProjects, RestoreProjects -> {
                val now = System.currentTimeMillis()
                projectDao.setProjectArchiveState(id, now.takeIf { action == ArchiveProjects }, now) > 0
            }
        }
    }

    suspend fun saveProjectDetails(project: Project, add: Set<String>, remove: Set<String>) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val current = checkNotNull(projectDao.getProjectByIdDirect(project.id))
            check(current.deletedAt == null)
            val now = System.currentTimeMillis()
            projectDao.updateProject(current.copy(name = project.name, description = project.description,
                emoji = project.emoji, endDate = project.endDate, lastEditedTime = now))
            // Only touch links the user changed. Never take a task from another project.
            for (id in add + remove) {
                val task = checkNotNull(taskDao.getTaskByIdDirect(id))
                check(task.deletedAt == null && (task.projectId == null || task.projectId == project.id))
                taskDao.updateTask(task.copy(projectId = if (id in add) project.id else null, lastEditedTime = now))
            }
            if (add.isNotEmpty() || remove.isNotEmpty()) syncProjectMilestones(project.id)
        }
        notifyWidgetsDataChanged()
    }

    suspend fun updateProject(project: Project) = withContext(Dispatchers.IO) {
        projectDao.updateProject(project.copy(lastEditedTime = System.currentTimeMillis()))
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        projectDao.getProjectByIdOnce(projectId)?.let { project ->
            projectDao.updateProject(project.copy(deletedAt = System.currentTimeMillis(), lastEditedTime = System.currentTimeMillis()))
        }
    }

    suspend fun restoreProject(projectId: String) = withContext(Dispatchers.IO) {
        projectDao.getProjectByIdOnce(projectId)?.let { project ->
            projectDao.updateProject(project.copy(deletedAt = null, archivedAt = null, lastEditedTime = System.currentTimeMillis()))
        }
    }

    // --- Tasks ---
    fun observeAllTasks(): Flow<List<TaskWithRelatedNames>> = taskDao.getAllTasksWithRelatedNames()

    fun observeTodayTasks(todayDate: String): Flow<List<TaskWithRelatedNames>> =
        taskDao.getTodayTasksWithRelatedNames(todayDate)

    fun observeTasksDue(todayDate: String): Flow<List<TaskWithRelatedNames>> =
        taskDao.getTasksDueWithRelatedNames(todayDate)

    fun observeUpcomingTasks(todayDate: String): Flow<List<TaskWithRelatedNames>> =
        taskDao.getUpcomingTasksWithRelatedNames(todayDate)

    fun observeTasksNoDueDate(): Flow<List<TaskWithRelatedNames>> =
        taskDao.observeTasksNoDueDateWithRelatedNames()

    fun observeTasksForProject(projectId: String): Flow<List<TaskWithRelatedNames>> =
        taskDao.getTasksWithProjectByProjectId(projectId)

    suspend fun createTask(
        name: String,
        description: String? = null,
        startDate: String? = null,
        endDate: String? = null,
        projectId: String? = null,
        priority: String = Task.NO_PRIORITY,
        subtasksJson: String? = null,
        reminderTimeMillis: Long? = null,
        reminderMode: String = ReminderManager.MODE_NOTIFICATION,
        startTime: String? = null,
        endTime: String? = null,
        status: String = "Not started",
        recurrenceRule: String? = null,
        linkedNoteId: String? = null,
        emoji: String? = null
    ): Task {
        val task = Task(
            id = UUID.randomUUID().toString(),
            taskName = name,
            taskDescription = description,
            emoji = emoji,
            status = status,
            priority = TaskPriority.from(priority).label,
            dueStartDate = startDate,
            dueEndDate = endDate,
            projectId = projectId,
            createdTime = System.currentTimeMillis(),
            lastEditedTime = System.currentTimeMillis(),
            subtasksJson = subtasksJson,
            reminderTimeMillis = reminderTimeMillis,
            isMockCall = (reminderMode == ReminderManager.MODE_CALL),
            reminderMode = reminderMode,
            startTime = startTime,
            endTime = endTime,
            rescheduleCount = 0,
            recurrenceRule = recurrenceRule
        )
        withContext(Dispatchers.IO) {
            database.withTransaction {
                requireAvailableEssential(task)
                taskDao.insertTask(task)
                linkedNoteId?.let { appendTaskLink(it, task.id) }
            }
            syncTaskReminder(task)
            notifyWidgetsDataChanged()
        }
        return task
    }

    suspend fun updateTask(
        taskId: String,
        name: String,
        description: String?,
        startDate: String?,
        endDate: String?,
        projectId: String?,
        status: String,
        priority: String?,
        subtasksJson: String? = null,
        reminderTimeMillis: Long? = null,
        reminderMode: String = ReminderManager.MODE_NOTIFICATION,
        startTime: String? = null,
        endTime: String? = null,
        recurrenceRule: String? = null,
        emoji: String?,
        noteChange: TaskNoteChange? = null
    ) = withContext(Dispatchers.IO) {
        val existing = checkNotNull(taskDao.getTaskByIdDirect(taskId)) { "Task no longer exists." }
        val updated = Task(
            id = taskId,
            taskName = name,
            taskDescription = description,
            status = status,
            priority = TaskPriority.from(priority ?: existing.priority).label,
            dueStartDate = startDate,
            dueEndDate = endDate,
            projectId = projectId,
            createdTime = existing.createdTime,
            lastEditedTime = System.currentTimeMillis(),
            subtasksJson = subtasksJson ?: existing.subtasksJson,
            reminderTimeMillis = reminderTimeMillis,
            isMockCall = (reminderMode == ReminderManager.MODE_CALL),
            reminderMode = reminderMode,
            startTime = startTime,
            endTime = endTime,
            rescheduleCount = existing.rescheduleCount,
            recurrenceRule = recurrenceRule ?: existing.recurrenceRule,
            recurrenceNextGenerated = existing.recurrenceNextGenerated,
            completedAt = existing.completedAt.takeIf { status == "Done" },
            deletedAt = existing.deletedAt,
            emoji = emoji
        )
        database.withTransaction {
            requireAvailableEssential(updated)
            taskDao.updateTask(updated)
            if (noteChange != null) {
                noteChange.previousId?.let { id ->
                    val note = checkNotNull(noteDao.getNoteByIdDirect(id))
                    val ids = JSONArray(note.taskIdsJson ?: "[]")
                    for (i in ids.length() - 1 downTo 0) {
                        if (ids.optString(i) == taskId) ids.remove(i)
                    }
                    noteDao.updateNote(note.copy(taskId = note.taskId?.takeUnless { it == taskId },
                        taskIdsJson = ids.toString()))
                }
                noteChange.newId?.let { appendTaskLink(it, taskId) }
            }
        }
        existing.projectId?.let { syncProjectMilestones(it) }
        projectId?.let { syncProjectMilestones(it) }

        syncTaskReminder(updated)
        notifyWidgetsDataChanged()
    }

    suspend fun updateTaskSubtasks(taskId: String, subtasksJson: String) = withContext(Dispatchers.IO) {
        val existing = taskDao.getTaskByIdDirect(taskId) ?: return@withContext
        val updated = existing.copy(
            subtasksJson = subtasksJson,
            lastEditedTime = System.currentTimeMillis()
        )
        taskDao.updateTask(updated)
        notifyWidgetsDataChanged()
    }

    suspend fun linkNoteToTask(noteId: String, taskId: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val task = checkNotNull(taskDao.getTaskByIdDirect(taskId))
            check(task.deletedAt == null)
            appendTaskLink(noteId, taskId)
        }
        notifyWidgetsDataChanged()
    }

    private suspend fun appendTaskLink(noteId: String, taskId: String) {
        val note = checkNotNull(noteDao.getNoteByIdDirect(noteId))
        check(note.deletedAt == null)
        val links = JSONArray(note.taskIdsJson ?: "[]")
        if (note.taskId != taskId && (0 until links.length()).none { links.optString(it) == taskId }) {
            noteDao.updateNote(note.copy(taskIdsJson = links.put(taskId).toString()))
        }
    }

    suspend fun setTaskPriority(taskId: String, priority: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val task = checkNotNull(taskDao.getTaskByIdDirect(taskId))
            val updated = task.copy(priority = TaskPriority.from(priority).label)
            requireAvailableEssential(updated)
            check(taskDao.updatePriority(taskId, updated.priority) == 1) { "Task no longer available" }
        }
        notifyWidgetsDataChanged()
    }

    private suspend fun requireAvailableEssential(task: Task) {
        val start = task.dueStartDate?.takeIf(String::isNotBlank) ?: return
        if (task.deletedAt == null && TaskPriority.from(task.priority) == TaskPriority.Essential) {
            val end = task.dueEndDate?.takeIf(String::isNotBlank) ?: start
            val conflicts = taskDao.essentialsInRange(task.id, start, end)
            if (conflicts.isEmpty()) return
            if (!coroutineContext[EssentialReplacement]?.taskIds.orEmpty().containsAll(conflicts)) {
                throw EssentialAlreadyAssigned(conflicts)
            }
            taskDao.updatePriorities(conflicts, TaskPriority.ShouldDo.label, System.currentTimeMillis())
        }
    }

    class EssentialAlreadyAssigned(val taskIds: List<String>) : IllegalStateException()

    class EssentialReplacement(val taskIds: List<String>) : AbstractCoroutineContextElement(Key) {
        companion object Key : CoroutineContext.Key<EssentialReplacement>
    }

    suspend fun setTaskProject(taskId: String, projectId: String?) = withContext(Dispatchers.IO) {
        val task = taskDao.getTaskByIdDirect(taskId) ?: return@withContext
        val previousProjectId = task.projectId
        taskDao.updateTask(task.copy(projectId = projectId, lastEditedTime = System.currentTimeMillis()))
        previousProjectId?.let { syncProjectMilestones(it) }
        projectId?.let { syncProjectMilestones(it) }
        notifyWidgetsDataChanged()
    }

    suspend fun updateTaskStatus(taskId: String, status: String) {
        changeTaskStatus(taskId, status)
    }

    suspend fun clearTaskReminder(taskId: String) = withContext(Dispatchers.IO) {
        taskDao.getTaskByIdDirect(taskId)?.let { task ->
            taskDao.updateTask(task.copy(reminderTimeMillis = null, lastEditedTime = System.currentTimeMillis()))
            ReminderManager.cancelReminder(context, taskId)
        }
    }

    internal suspend fun changeTaskStatusWithUndo(taskId: String, isDone: Boolean): TaskCompletionUndo? =
        changeTaskStatus(taskId, if (isDone) "Done" else "In progress")

    private suspend fun changeTaskStatus(taskId: String, status: String): TaskCompletionUndo? = withContext(Dispatchers.IO) {
        val existing = taskDao.getTaskByIdDirect(taskId)
        val updatedAt = System.currentTimeMillis()
        taskDao.updateTaskStatus(taskId, status, updatedAt, updatedAt.takeIf { status == "Done" })
        if (status == "Done") ReminderManager.cancelReminder(context, taskId)
        else if (existing?.status == "Done") syncTaskReminder(existing.copy(status = status))
        val updated = existing?.copy(status = status, lastEditedTime = updatedAt, completedAt = updatedAt.takeIf { status == "Done" })
        existing?.projectId?.let { syncProjectMilestones(it) }
        notifyWidgetsDataChanged()
        if (existing != null && existing.status != status && updated != null) {
            TaskCompletionUndo(existing, updated)
        } else null
    }

    /** Creates each due occurrence once, preserving every previous occurrence as its own task row. */
    suspend fun generateDueRecurringOccurrences(today: LocalDate = LocalDate.now()): Int = withContext(Dispatchers.IO) {
        var created = 0
        database.withTransaction {
            val recurring = taskDao.getRecurringTasksNeedingOccurrence()
            recurring.forEach { original ->
                var current = original
                while (!current.recurrenceRule.isNullOrBlank() && current.recurrenceRule != RecurrenceHelper.NONE) {
                    val (nextStart, nextEnd) = RecurrenceHelper.nextDatesFromScheduledDate(
                        current.dueStartDate, current.dueEndDate, current.recurrenceRule
                    )
                    if (LocalDate.parse(nextStart).isAfter(today)) break
                    val nextReminder = RecurrenceHelper.computeNextReminder(
                        current.reminderTimeMillis, current.dueStartDate, nextStart
                    )
                    val occurrence = taskDao.normalizeIncomingPriority(current.copy(
                        id = UUID.randomUUID().toString(),
                        status = "Not started",
                        dueStartDate = nextStart,
                        dueEndDate = nextEnd,
                        createdTime = System.currentTimeMillis(),
                        lastEditedTime = System.currentTimeMillis(),
                        subtasksJson = RecurrenceHelper.resetSubtasks(current.subtasksJson),
                        reminderTimeMillis = nextReminder,
                        completedAt = null,
                        deletedAt = null,
                        recurrenceNextGenerated = false
                    ))
                    taskDao.insertTask(occurrence)
                    taskDao.updateTask(current.copy(recurrenceNextGenerated = true, lastEditedTime = System.currentTimeMillis()))
                    current = occurrence
                    created++
                }
            }
        }
        Log.i("RecurringTasks", "Generated $created occurrence(s) through $today")
        if (created > 0) notifyWidgetsDataChanged()
        created
    }

    internal suspend fun undoTaskCompletion(receipt: TaskCompletionUndo): Boolean = withContext(Dispatchers.IO) {
        val original = receipt.before
        val restored = database.withTransaction {
            if (taskDao.getTaskByIdDirect(original.id) != receipt.after) return@withTransaction false
            taskDao.updateTask(taskDao.normalizeIncomingPriority(original).copy(lastEditedTime = System.currentTimeMillis()))
            true
        }
        if (!restored) return@withContext false

        syncTaskReminder(original)
        original.projectId?.let { syncProjectMilestones(it) }
        notifyWidgetsDataChanged()
        true
    }

    private suspend fun syncTaskReminder(task: Task) {
        val trigger = task.reminderTimeMillis
        if (task.deletedAt != null || task.status == "Done" || trigger == null || trigger <= System.currentTimeMillis()) {
            ReminderManager.cancelReminder(context, task.id)
            return
        }
        ReminderManager.scheduleReminder(
            context, task.id, task.taskName, task.priority,
            projectName = task.projectId?.let { projectDao.getProjectByIdDirect(it)?.name },
            description = task.taskDescription, reminderMode = task.reminderMode, triggerTimeMillis = trigger
        )
    }

    suspend fun setDayThreadSchedule(
        taskId: String, date: String?, start: String?, end: String?, endDate: String?, repeatRule: String?
    ) = withContext(Dispatchers.IO) {
        val updated = database.withTransaction {
            val task = checkNotNull(taskDao.getTaskByIdDirect(taskId))
            check(task.deletedAt == null && task.status != "Done")
            val next = task.copy(
                dueStartDate = date,
                dueEndDate = if (date == null) null else endDate ?: task.dueEndDate?.takeIf { task.dueStartDate == date },
                recurrenceRule = repeatRule ?: task.recurrenceRule,
                recurrenceNextGenerated = task.recurrenceNextGenerated,
                startTime = start,
                endTime = end,
                reminderTimeMillis = if (date == null) null else ReminderManager.shiftReminder(
                    task.reminderTimeMillis, task.dueStartDate, task.startTime, date, start),
                lastEditedTime = System.currentTimeMillis()
            )
            requireAvailableEssential(next)
            taskDao.updateTask(next)
            next
        }
        syncTaskReminder(updated)
        notifyWidgetsDataChanged()
    }

    suspend fun rescheduleTask(taskId: String, newStartDate: String, newEndDate: String? = null) = withContext(Dispatchers.IO) {
        val existing = taskDao.getTaskByIdDirect(taskId) ?: return@withContext
        val updated = existing.copy(
            dueStartDate = newStartDate,
            dueEndDate = newEndDate,
            reminderTimeMillis = ReminderManager.shiftReminder(existing.reminderTimeMillis,
                existing.dueStartDate, existing.startTime, newStartDate, existing.startTime),
            rescheduleCount = existing.rescheduleCount + 1,
            lastEditedTime = System.currentTimeMillis()
        )
        database.withTransaction {
            requireAvailableEssential(updated)
            taskDao.updateTask(updated)
        }
        syncTaskReminder(updated)
        notifyWidgetsDataChanged()
    }

    suspend fun deleteTask(taskId: String) = withContext(Dispatchers.IO) {
        ReminderManager.cancelReminder(context, taskId)
        taskDao.softDeleteTask(taskId, System.currentTimeMillis())
        notifyWidgetsDataChanged()
    }

    fun observeDeletedTasks(): Flow<List<TaskWithRelatedNames>> = taskDao.getDeletedTasksWithRelatedNames()

    suspend fun restoreTask(taskId: String) = withContext(Dispatchers.IO) {
        val task = database.withTransaction {
            val archived = taskDao.getTaskByIdDirect(taskId) ?: return@withTransaction null
            taskDao.restoreTask(taskId)
            val restored = taskDao.normalizeIncomingPriority(archived.copy(deletedAt = null))
            if (restored.priority != archived.priority) taskDao.updatePriority(taskId, restored.priority)
            taskDao.getTaskByIdDirect(taskId)
        }
        if (task != null && task.reminderTimeMillis != null && task.reminderTimeMillis > System.currentTimeMillis() && task.status != "Done") {
            val projectName = task.projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
            ReminderManager.scheduleReminder(
                context = context,
                taskId = task.id,
                taskTitle = task.taskName,
                priority = task.priority,
                projectName = projectName,
                description = task.taskDescription,
                type = "TASK",
                reminderMode = task.reminderMode,
                triggerTimeMillis = task.reminderTimeMillis
            )
        }
        notifyWidgetsDataChanged()
    }

    suspend fun permanentlyDeleteTask(taskId: String) = withContext(Dispatchers.IO) {
        ReminderManager.cancelReminder(context, taskId)
        taskDao.deleteTaskById(taskId)
        notifyWidgetsDataChanged()
    }

    suspend fun emptyTrashTasks() = withContext(Dispatchers.IO) {
        taskDao.emptyTrashTasks()
        notifyWidgetsDataChanged()
    }

    // --- Notes ---
    fun observeAllNotes(): Flow<List<NoteWithRelatedNames>> = noteDao.getAllNotesWithRelatedNames()

    fun observeRecentNotes(): Flow<List<NoteWithRelatedNames>> = noteDao.getRecentNotesWithRelatedNames()

    fun observeActiveNoteCount(): Flow<Int> = noteDao.observeActiveNoteCount()

    fun observeNotesForProject(projectId: String): Flow<List<NoteWithRelatedNames>> =
        noteDao.getNotesByProjectId(projectId)

    fun observeNotesForTask(taskId: String): Flow<List<NoteWithRelatedNames>> =
        noteDao.getNotesByTaskId(taskId)

    fun searchNotes(query: String): Flow<List<NoteWithRelatedNames>> =
        noteDao.searchNotes(query)

    suspend fun createNote(
        title: String,
        content: String,
        projectId: String? = null,
        taskId: String? = null,
        colorHex: String? = null,
        reminderTimeMillis: Long? = null,
        reminderMode: String = ReminderManager.MODE_NOTIFICATION,
        isEncrypted: Boolean = false
    ): Note {
        val note = Note(
            id = UUID.randomUUID().toString(),
            title = title,
            content = content,
            projectId = projectId,
            taskId = taskId,
            colorHex = colorHex,
            isPinned = false,
            isEncrypted = isEncrypted,
            createdTime = System.currentTimeMillis(),
            lastEditedTime = System.currentTimeMillis(),
            reminderTimeMillis = reminderTimeMillis,
            isMockCall = (reminderMode == ReminderManager.MODE_CALL),
            reminderMode = reminderMode
        )
        withContext(Dispatchers.IO) {
            noteDao.insertNote(note)
            if (reminderTimeMillis != null) {
                val actualTrigger = if (reminderTimeMillis <= System.currentTimeMillis()) {
                    System.currentTimeMillis() + 2_000L
                } else {
                    reminderTimeMillis
                }
                val projectName = projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
                ReminderManager.scheduleReminder(
                    context = context,
                    taskId = note.id,
                    taskTitle = note.title,
                    priority = "Note",
                    projectName = projectName,
                    description = note.content,
                    type = "NOTE",
                    reminderMode = reminderMode,
                    triggerTimeMillis = actualTrigger
                )
            }
            notifyNoteWidgetsChanged()
        }
        return note
    }

    suspend fun updateNote(note: Note) = withContext(Dispatchers.IO) {
        noteDao.updateNote(note.copy(lastEditedTime = System.currentTimeMillis()))
        if (note.reminderTimeMillis != null) {
            val actualTrigger = if (note.reminderTimeMillis <= System.currentTimeMillis()) {
                System.currentTimeMillis() + 2_000L
            } else {
                note.reminderTimeMillis
            }
            val projectName = note.projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
            ReminderManager.scheduleReminder(
                context = context,
                taskId = note.id,
                taskTitle = note.title,
                priority = "Note",
                projectName = projectName,
                description = note.content,
                type = "NOTE",
                reminderMode = note.reminderMode,
                triggerTimeMillis = actualTrigger
            )
        } else if (note.reminderTimeMillis == null) {
            ReminderManager.cancelReminder(context, note.id)
        }
        notifyNoteWidgetsChanged()
    }

    suspend fun upsertNoteDraft(note: Note) = withContext(Dispatchers.IO) {
        val saved = note.copy(lastEditedTime = System.currentTimeMillis())
        if (noteDao.getNoteByIdDirect(saved.id) == null) noteDao.insertNote(saved) else noteDao.updateNote(saved)
        if (saved.reminderTimeMillis != null) {
            val projectName = saved.projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
            ReminderManager.scheduleReminder(
                context = context,
                taskId = saved.id,
                taskTitle = saved.title,
                priority = "Note",
                projectName = projectName,
                description = saved.content,
                type = "NOTE",
                reminderMode = saved.reminderMode,
                triggerTimeMillis = saved.reminderTimeMillis.coerceAtLeast(System.currentTimeMillis() + 2_000L)
            )
        } else ReminderManager.cancelReminder(context, saved.id)
        notifyNoteWidgetsChanged()
    }

    suspend fun toggleNotePinned(noteId: String, isPinned: Boolean) = withContext(Dispatchers.IO) {
        noteDao.updatePinStatus(noteId, isPinned, System.currentTimeMillis())
    }

    suspend fun toggleNoteEncrypted(noteId: String, isEncrypted: Boolean) = withContext(Dispatchers.IO) {
        noteDao.updateEncryptionStatus(noteId, isEncrypted, System.currentTimeMillis())
        notifyNoteWidgetsChanged()
    }

    suspend fun deleteNote(noteId: String) = withContext(Dispatchers.IO) {
        ReminderManager.cancelReminder(context, noteId)
        noteDao.softDeleteNote(noteId, System.currentTimeMillis())
        notifyNoteWidgetsChanged()
    }

    fun observeDeletedNotes(): Flow<List<NoteWithRelatedNames>> = noteDao.getDeletedNotesWithRelatedNames()

    suspend fun restoreNote(noteId: String) = withContext(Dispatchers.IO) {
        noteDao.restoreNote(noteId)
        val note = noteDao.getNoteByIdDirect(noteId)
        if (note != null && note.reminderTimeMillis != null && note.reminderTimeMillis > System.currentTimeMillis()) {
            val projectName = note.projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
            ReminderManager.scheduleReminder(
                context = context,
                taskId = note.id,
                taskTitle = note.title,
                priority = "Note",
                projectName = projectName,
                description = note.content,
                type = "NOTE",
                reminderMode = note.reminderMode,
                triggerTimeMillis = note.reminderTimeMillis
            )
        }
        notifyNoteWidgetsChanged()
    }

    suspend fun permanentlyDeleteNote(noteId: String) = withContext(Dispatchers.IO) {
        ReminderManager.cancelReminder(context, noteId)
        noteDao.deleteNoteById(noteId)
        notifyNoteWidgetsChanged()
    }

    suspend fun emptyTrashNotes() = withContext(Dispatchers.IO) {
        noteDao.emptyTrashNotes()
        notifyNoteWidgetsChanged()
    }

    suspend fun emptyAllTrash() = withContext(Dispatchers.IO) {
        taskDao.emptyTrashTasks()
        noteDao.emptyTrashNotes()
        notifyWidgetsDataChanged()
        notifyNoteWidgetsChanged()
    }

    // --- Habits ---
    fun observeHabits(): Flow<List<Habit>> = habitDao.getAllHabits()

    suspend fun insertHabit(habit: Habit) = withContext(Dispatchers.IO) {
        habitDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: Habit) = withContext(Dispatchers.IO) {
        habitDao.updateHabit(habit)
    }

    suspend fun deleteHabit(habit: Habit) = withContext(Dispatchers.IO) {
        habitDao.deleteHabit(habit)
    }

    suspend fun updateHabitCompletionStatus(habitId: String, isDone: Boolean) = withContext(Dispatchers.IO) {
        val habit = habitDao.getHabitByIdDirect(habitId) ?: return@withContext
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val yesterdayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(
            Calendar.getInstance().apply { add(Calendar.DATE, -1) }.time
        )

        val updatedHabit = if (isDone) {
            if (habit.lastCompletionDate == todayStr) return@withContext
            val newStreak = if (habit.lastCompletionDate == yesterdayStr) habit.streak + 1 else 1
            habit.copy(
                streak = newStreak,
                maximumStreak = maxOf(newStreak, habit.maximumStreak),
                lastCompletionDate = todayStr
            )
        } else {
            if (habit.lastCompletionDate != todayStr) return@withContext
            val newStreak = maxOf(0, habit.streak - 1)
            habit.copy(
                streak = newStreak,
                lastCompletionDate = if (newStreak > 0) yesterdayStr else null
            )
        }
        habitDao.updateHabit(updatedHabit)
    }

    // --- Widget Helpers ---
    private fun notifyWidgetsDataChanged() {
        try {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = TaskWidgetProvider.widgetIds(context, appWidgetManager)
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list)
        } catch (e: Exception) {
            Log.e("AppRepository", "Error updating task widgets", e)
        }
    }

    private fun notifyNoteWidgetsChanged() {
        try {
            val updateIntent = Intent(context, NoteWidgetProvider::class.java).apply {
                action = NoteWidgetProvider.ACTION_NOTE_UPDATED
            }
            context.sendBroadcast(updateIntent)
        } catch (e: Exception) {
            Log.e("AppRepository", "Error updating note widgets", e)
        }
    }
}
