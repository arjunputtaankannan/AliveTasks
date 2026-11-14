package com.example.alivetasks.data.repository

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.alivetasks.R
import com.example.alivetasks.data.dao.HabitDao
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.util.RecurrenceHelper
import com.example.alivetasks.widget.NoteWidgetProvider
import com.example.alivetasks.widget.TaskWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val projectDao: ProjectDao,
    private val taskDao: TaskDao,
    private val noteDao: NoteDao,
    private val habitDao: HabitDao
) {

    // --- Projects ---
    fun observeProjects(): Flow<List<Project>> = projectDao.getAllProjects()

    fun observeProjectsWithStats(): Flow<List<ProjectWithStats>> = projectDao.getAllProjectsWithStats()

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
        status: String = "IN_PROGRESS"
    ): Project {
        val project = Project(
            id = UUID.randomUUID().toString(),
            name = name,
            description = description,
            colorHex = colorHex,
            iconName = iconName,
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
            projectDao.insertProject(project)
        }
        return project
    }

    suspend fun updateProject(project: Project) = withContext(Dispatchers.IO) {
        projectDao.updateProject(project.copy(lastEditedTime = System.currentTimeMillis()))
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        projectDao.deleteProjectById(projectId)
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
        priority: String = "Medium",
        subtasksJson: String? = null,
        reminderTimeMillis: Long? = null,
        reminderMode: String = ReminderManager.MODE_NOTIFICATION,
        startTime: String? = null,
        endTime: String? = null,
        status: String = "Not started",
        recurrenceRule: String? = null
    ): Task {
        val task = Task(
            id = UUID.randomUUID().toString(),
            taskName = name,
            taskDescription = description,
            status = status,
            priority = priority,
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
            taskDao.insertTask(task)
            if (reminderTimeMillis != null) {
                val actualTrigger = if (reminderTimeMillis <= System.currentTimeMillis()) {
                    System.currentTimeMillis() + 2_000L
                } else {
                    reminderTimeMillis
                }
                val projectName = projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
                ReminderManager.scheduleReminder(
                    context = context,
                    taskId = task.id,
                    taskTitle = task.taskName,
                    priority = task.priority,
                    projectName = projectName,
                    description = description,
                    type = "TASK",
                    reminderMode = reminderMode,
                    triggerTimeMillis = actualTrigger
                )
            }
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
        recurrenceRule: String? = null
    ) = withContext(Dispatchers.IO) {
        val existing = taskDao.getTaskByIdDirect(taskId)
        val updated = Task(
            id = taskId,
            taskName = name,
            taskDescription = description,
            status = status,
            priority = priority ?: "Medium",
            dueStartDate = startDate,
            dueEndDate = endDate,
            projectId = projectId,
            createdTime = existing?.createdTime ?: System.currentTimeMillis(),
            lastEditedTime = System.currentTimeMillis(),
            subtasksJson = subtasksJson ?: existing?.subtasksJson,
            reminderTimeMillis = reminderTimeMillis,
            isMockCall = (reminderMode == ReminderManager.MODE_CALL),
            reminderMode = reminderMode,
            startTime = startTime,
            endTime = endTime,
            rescheduleCount = existing?.rescheduleCount ?: 0,
            recurrenceRule = recurrenceRule ?: existing?.recurrenceRule
        )
        taskDao.updateTask(updated)

        if (status == "Done" || reminderTimeMillis == null) {
            ReminderManager.cancelReminder(context, taskId)
        } else {
            val actualTrigger = if (reminderTimeMillis <= System.currentTimeMillis()) {
                System.currentTimeMillis() + 2_000L
            } else {
                reminderTimeMillis
            }
            val projectName = projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
            ReminderManager.scheduleReminder(
                context = context,
                taskId = taskId,
                taskTitle = name,
                priority = priority ?: "Medium",
                projectName = projectName,
                description = description,
                type = "TASK",
                reminderMode = reminderMode,
                triggerTimeMillis = actualTrigger
            )
        }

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

    suspend fun updateTaskStatus(taskId: String, status: String) = withContext(Dispatchers.IO) {
        val existing = taskDao.getTaskByIdDirect(taskId)
        if (status == "Done" && !existing?.recurrenceRule.isNullOrBlank() && existing?.recurrenceRule != RecurrenceHelper.NONE) {
            // Automatic advancement for recurring task!
            val (nextStart, nextEnd) = RecurrenceHelper.computeNextDates(
                currentStartDate = existing?.dueStartDate,
                currentEndDate = existing?.dueEndDate,
                rule = existing?.recurrenceRule
            )
            val nextReminder = RecurrenceHelper.computeNextReminder(
                currentReminderMillis = existing?.reminderTimeMillis,
                oldStartDate = existing?.dueStartDate,
                newStartDate = nextStart
            )
            val resetSubtasks = RecurrenceHelper.resetSubtasks(existing?.subtasksJson)

            val updatedRecurringTask = existing!!.copy(
                status = "Not started",
                dueStartDate = nextStart,
                dueEndDate = nextEnd,
                reminderTimeMillis = nextReminder,
                subtasksJson = resetSubtasks,
                lastEditedTime = System.currentTimeMillis()
            )
            taskDao.updateTask(updatedRecurringTask)

            if (nextReminder != null) {
                val projectName = existing.projectId?.let { projectDao.getProjectByIdDirect(it)?.name }
                ReminderManager.scheduleReminder(
                    context = context,
                    taskId = existing.id,
                    taskTitle = existing.taskName,
                    priority = existing.priority,
                    projectName = projectName,
                    description = existing.taskDescription,
                    type = "TASK",
                    reminderMode = existing.reminderMode,
                    triggerTimeMillis = nextReminder
                )
            } else {
                ReminderManager.cancelReminder(context, taskId)
            }
        } else {
            taskDao.updateTaskStatus(taskId, status, System.currentTimeMillis())
            if (status == "Done") {
                ReminderManager.cancelReminder(context, taskId)
            }
        }
        notifyWidgetsDataChanged()
    }

    suspend fun rescheduleTask(taskId: String, newStartDate: String, newEndDate: String? = null) = withContext(Dispatchers.IO) {
        val existing = taskDao.getTaskByIdDirect(taskId) ?: return@withContext
        val updated = existing.copy(
            dueStartDate = newStartDate,
            dueEndDate = newEndDate,
            rescheduleCount = existing.rescheduleCount + 1,
            lastEditedTime = System.currentTimeMillis()
        )
        taskDao.updateTask(updated)
        notifyWidgetsDataChanged()
    }

    suspend fun deleteTask(taskId: String) = withContext(Dispatchers.IO) {
        ReminderManager.cancelReminder(context, taskId)
        taskDao.softDeleteTask(taskId, System.currentTimeMillis())
        notifyWidgetsDataChanged()
    }

    fun observeDeletedTasks(): Flow<List<TaskWithRelatedNames>> = taskDao.getDeletedTasksWithRelatedNames()

    suspend fun restoreTask(taskId: String) = withContext(Dispatchers.IO) {
        taskDao.restoreTask(taskId)
        val task = taskDao.getTaskByIdDirect(taskId)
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
            val componentName = ComponentName(context, TaskWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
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
