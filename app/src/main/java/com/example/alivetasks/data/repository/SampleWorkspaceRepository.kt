package com.example.alivetasks.data.repository

import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.dao.HabitDao
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.dao.normalizeIncomingPriority
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.Task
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


    private fun notifyWidgetsDataChanged() {
        widgetDataNotifier.refreshTasks()
    }

    private fun notifyNoteWidgetsChanged() {
        widgetDataNotifier.refreshNotes()
    }
}
