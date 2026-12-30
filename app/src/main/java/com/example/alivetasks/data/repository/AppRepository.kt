package com.example.alivetasks.data.repository

import com.example.alivetasks.data.model.TaskNoteChange
import android.content.Context
import android.util.Log
import com.example.alivetasks.data.model.CollectionBatchAction
import com.example.alivetasks.data.model.CollectionBatchAction.*
import androidx.room.withTransaction
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.Subtask
import com.example.alivetasks.data.model.SubtaskHelper
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.dao.normalizeIncomingPriority
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.reminder.shiftReminderRules
import com.example.alivetasks.util.RecurrenceHelper
import com.example.alivetasks.widget.WidgetDataNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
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
    private val taskDao: TaskDao,
    private val noteDao: NoteDao,
    private val widgetDataNotifier: WidgetDataNotifier,
    private val projectRepository: ProjectRepository,
    private val noteRepository: NoteRepository
) : TaskFeedRepository {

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
                if (archive) noteRepository.deleteNote(id) else noteRepository.restoreNote(id)
                true
            }
            FavoriteNotes, UnfavoriteNotes -> {
                val note = noteDao.getNoteByIdDirect(id) ?: return false
                val favorite = action == FavoriteNotes
                if (note.deletedAt != null || note.isPinned == favorite) return false
                noteRepository.toggleNotePinned(id, favorite)
                true
            }
            ArchiveProjects, RestoreProjects -> {
                projectRepository.setArchiveState(id, archived = action == ArchiveProjects)
            }
        }
    }

    // --- Tasks ---
    override fun observeAllTasks(): Flow<List<TaskWithRelatedNames>> = taskDao.getAllTasksWithRelatedNames()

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
        emoji: String? = null,
        reminderRulesJson: String? = null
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
            reminderRulesJson = reminderRulesJson,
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
        noteChange: TaskNoteChange? = null,
        reminderRulesJson: String? = null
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
            reminderRulesJson = reminderRulesJson ?: existing.reminderRulesJson,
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
                replaceTaskNoteLink(taskId, noteChange)
            }
        }
        existing.projectId?.let { projectRepository.syncMilestones(it) }
        projectId?.let { projectRepository.syncMilestones(it) }

        syncTaskReminder(updated)
        notifyWidgetsDataChanged()
    }

    suspend fun updateTaskSubtasks(taskId: String, change: (List<Subtask>) -> List<Subtask>) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val task = checkNotNull(taskDao.getTaskByIdDirect(taskId))
            check(task.deletedAt == null && task.status != "Done")
            taskDao.updateTask(task.copy(
                subtasksJson = SubtaskHelper.toJson(change(task.subtasks)),
                lastEditedTime = System.currentTimeMillis()
            ))
        }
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

    suspend fun changeTaskNote(taskId: String, change: TaskNoteChange) = withContext(Dispatchers.IO) {
        database.withTransaction {
            check(checkNotNull(taskDao.getTaskByIdDirect(taskId)).deletedAt == null)
            replaceTaskNoteLink(taskId, change)
        }
        notifyWidgetsDataChanged()
    }

    private suspend fun replaceTaskNoteLink(taskId: String, change: TaskNoteChange) {
        if (change.previousId == change.newId) return
        change.previousId?.let { id ->
            val note = checkNotNull(noteDao.getNoteByIdDirect(id))
            noteDao.updateNote(note.withoutTaskLink(taskId))
        }
        change.newId?.let { appendTaskLink(it, taskId) }
    }

    private suspend fun appendTaskLink(noteId: String, taskId: String) {
        val note = checkNotNull(noteDao.getNoteByIdDirect(noteId))
        check(note.deletedAt == null)
        noteDao.detachTaskFromOtherNotes(taskId, noteId)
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
        val changed = database.withTransaction {
            val task = checkNotNull(taskDao.getTaskByIdDirect(taskId))
            check(task.deletedAt == null)
            if (task.projectId == projectId) return@withTransaction false
            if (projectId != null) {
                val project = checkNotNull(projectDao.getProjectByIdDirect(projectId))
                check(project.deletedAt == null && project.archivedAt == null)
            }
            taskDao.updateTask(task.copy(projectId = projectId, lastEditedTime = System.currentTimeMillis()))
            task.projectId?.let { projectRepository.syncMilestones(it) }
            projectId?.let { projectRepository.syncMilestones(it) }
            true
        }
        if (changed) notifyWidgetsDataChanged()
    }

    suspend fun updateTaskStatus(taskId: String, status: String) {
        changeTaskStatus(taskId, status)
    }

    suspend fun clearTaskReminder(taskId: String) = withContext(Dispatchers.IO) {
        taskDao.getTaskByIdDirect(taskId)?.let { task ->
            if (task.reminderRulesJson != null) return@let
            taskDao.updateTask(task.copy(reminderTimeMillis = null, lastEditedTime = System.currentTimeMillis()))
            ReminderManager.cancelReminder(context, taskId)
        }
    }

    suspend fun setTaskReminder(taskId: String, time: Long?, mode: String, rulesJson: String) = withContext(Dispatchers.IO) {
        val updated = database.withTransaction {
            val task = checkNotNull(taskDao.getTaskByIdDirect(taskId))
            check(task.deletedAt == null && task.status != "Done")
            task.copy(reminderTimeMillis = time, reminderMode = mode, reminderRulesJson = rulesJson,
                isMockCall = mode == ReminderManager.MODE_CALL,
                lastEditedTime = System.currentTimeMillis()).also { taskDao.updateTask(it) }
        }
        syncTaskReminder(updated)
        notifyWidgetsDataChanged()
    }

    internal suspend fun changeTaskStatusWithUndo(taskId: String, isDone: Boolean): TaskCompletionUndo? =
        changeTaskStatus(taskId, if (isDone) "Done" else "In progress")

    private suspend fun changeTaskStatus(taskId: String, status: String): TaskCompletionUndo? = withContext(Dispatchers.IO) {
        val receipt = database.withTransaction {
            val existing = taskDao.getTaskByIdDirect(taskId) ?: return@withTransaction null
            if (existing.deletedAt != null || existing.status == status) return@withTransaction null
            val updatedAt = System.currentTimeMillis()
            val completedAt = updatedAt.takeIf { status == "Done" }
            taskDao.updateTaskStatus(taskId, status, updatedAt, completedAt)
            existing.projectId?.let { projectRepository.syncMilestones(it) }
            TaskCompletionUndo(existing, existing.copy(
                status = status, lastEditedTime = updatedAt, completedAt = completedAt
            ))
        } ?: return@withContext null
        if (status == "Done") ReminderManager.cancelReminder(context, taskId)
        else if (receipt.before.status == "Done") syncTaskReminder(receipt.after)
        notifyWidgetsDataChanged()
        receipt
    }

    /** Creates each due occurrence once, preserving every previous occurrence as its own task row. */
    suspend fun generateDueRecurringOccurrences(today: LocalDate = LocalDate.now()): Int = withContext(Dispatchers.IO) {
        val created = mutableListOf<Task>()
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
                        reminderRulesJson = shiftReminderRules(current.reminderRulesJson, current.dueStartDate, nextStart, nextEnd),
                        completedAt = null,
                        deletedAt = null,
                        recurrenceNextGenerated = false
                    ))
                    taskDao.insertTask(occurrence)
                    taskDao.updateTask(current.copy(recurrenceNextGenerated = true, lastEditedTime = System.currentTimeMillis()))
                    current = occurrence
                    created += occurrence
                }
            }
        }
        created.filter { it.reminderRulesJson != null || it.reminderTimeMillis != null }.forEach { syncTaskReminder(it) }
        Log.i("RecurringTasks", "Generated ${created.size} occurrence(s) through $today")
        if (created.isNotEmpty()) notifyWidgetsDataChanged()
        created.size
    }

    internal suspend fun undoTaskCompletion(receipt: TaskCompletionUndo): Boolean = withContext(Dispatchers.IO) {
        val original = receipt.before
        val restored = database.withTransaction {
            if (taskDao.getTaskByIdDirect(original.id) != receipt.after) return@withTransaction null
            val task = taskDao.normalizeIncomingPriority(original).copy(lastEditedTime = System.currentTimeMillis())
            taskDao.updateTask(task)
            task.projectId?.let { projectRepository.syncMilestones(it) }
            task
        } ?: return@withContext false

        syncTaskReminder(restored)
        notifyWidgetsDataChanged()
        true
    }

    private suspend fun syncTaskReminder(task: Task) {
        val projectName = task.projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
        ReminderManager.syncTaskReminder(context, task, projectName)
    }

    suspend fun setDayThreadSchedule(
        taskId: String, date: String?, start: String?, end: String?, endDate: String?, repeatRule: String?
    ) = withContext(Dispatchers.IO) {
        val updated = database.withTransaction {
            val task = checkNotNull(taskDao.getTaskByIdDirect(taskId))
            check(task.deletedAt == null && task.status != "Done")
            val next = task.copy(
                dueStartDate = date,
                reminderRulesJson = if (date == null) "[]" else shiftReminderRules(task.reminderRulesJson,
                    task.dueStartDate, date, endDate ?: task.dueEndDate?.takeIf { task.dueStartDate == date }),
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
            reminderRulesJson = shiftReminderRules(existing.reminderRulesJson, existing.dueStartDate, newStartDate, newEndDate),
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
        database.withTransaction {
            val task = taskDao.getTaskByIdDirect(taskId) ?: return@withTransaction
            taskDao.softDeleteTask(taskId, System.currentTimeMillis())
            task.projectId?.let { projectRepository.syncMilestones(it) }
        }
        ReminderManager.cancelReminder(context, taskId)
        notifyWidgetsDataChanged()
    }

    fun observeDeletedTasks(): Flow<List<TaskWithRelatedNames>> = taskDao.getDeletedTasksWithRelatedNames()

    suspend fun restoreTask(taskId: String) = withContext(Dispatchers.IO) {
        val task = database.withTransaction {
            val archived = taskDao.getTaskByIdDirect(taskId) ?: return@withTransaction null
            taskDao.restoreTask(taskId)
            val restored = taskDao.normalizeIncomingPriority(archived.copy(deletedAt = null))
            if (restored.priority != archived.priority) taskDao.updatePriority(taskId, restored.priority)
            restored.projectId?.let { projectRepository.syncMilestones(it) }
            taskDao.getTaskByIdDirect(taskId)
        }
        if (task != null) syncTaskReminder(task)
        notifyWidgetsDataChanged()
    }

    suspend fun permanentlyDeleteTask(taskId: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val task = taskDao.getTaskByIdDirect(taskId) ?: return@withTransaction
            taskDao.deleteTaskById(taskId)
            task.projectId?.let { projectRepository.syncMilestones(it) }
        }
        ReminderManager.cancelReminder(context, taskId)
        notifyWidgetsDataChanged()
    }

    suspend fun emptyTrashTasks() = withContext(Dispatchers.IO) {
        taskDao.emptyTrashTasks()
        notifyWidgetsDataChanged()
    }

    suspend fun emptyAllTrash() = withContext(Dispatchers.IO) {
        taskDao.emptyTrashTasks()
        noteDao.emptyTrashNotes()
        notifyWidgetsDataChanged()
        widgetDataNotifier.refreshNotes()
    }

    // --- Widget Helpers ---
    private fun notifyWidgetsDataChanged() {
        widgetDataNotifier.refreshTasks()
    }

    private fun notifyNoteWidgetsChanged() {
        widgetDataNotifier.refreshNotes()
    }
}
