package com.example.alivetasks.data.repository

import com.example.alivetasks.data.model.TaskNoteChange
import android.content.Context
import android.util.Log
import com.example.alivetasks.data.model.CollectionBatchAction
import com.example.alivetasks.data.model.CollectionBatchAction.*
import androidx.room.withTransaction
import com.example.alivetasks.data.dao.HabitDao
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskPriority
import com.example.alivetasks.data.dao.normalizeIncomingPriority
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.util.RecurrenceHelper
import com.example.alivetasks.widget.WidgetDataNotifier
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
    private val taskDao: TaskDao,
    private val noteDao: NoteDao,
    private val habitDao: HabitDao,
    private val widgetDataNotifier: WidgetDataNotifier,
    private val projectRepository: ProjectRepository,
    private val noteRepository: NoteRepository
) : TaskFeedRepository, HabitFeedRepository {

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
        existing.projectId?.let { projectRepository.syncMilestones(it) }
        projectId?.let { projectRepository.syncMilestones(it) }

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
        previousProjectId?.let { projectRepository.syncMilestones(it) }
        projectId?.let { projectRepository.syncMilestones(it) }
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
        existing?.projectId?.let { projectRepository.syncMilestones(it) }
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
        original.projectId?.let { projectRepository.syncMilestones(it) }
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

    suspend fun emptyAllTrash() = withContext(Dispatchers.IO) {
        taskDao.emptyTrashTasks()
        noteDao.emptyTrashNotes()
        notifyWidgetsDataChanged()
        widgetDataNotifier.refreshNotes()
    }

    // --- Habits ---
    override fun observeHabits(): Flow<List<Habit>> = habitDao.getAllHabits()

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
        widgetDataNotifier.refreshTasks()
    }

    private fun notifyNoteWidgetsChanged() {
        widgetDataNotifier.refreshNotes()
    }
}
