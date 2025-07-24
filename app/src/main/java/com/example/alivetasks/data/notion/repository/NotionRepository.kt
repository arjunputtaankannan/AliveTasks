package com.example.alivetasks.data.notion.repository

import android.util.Log
import com.example.alivetasks.BuildConfig
import com.example.alivetasks.data.dao.GoalDao
import com.example.alivetasks.data.dao.PlanDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Plan
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.service.NotionApiService
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotionRepository @Inject constructor(
    private val notionApiService: NotionApiService,
    private val goalDao: GoalDao,
    private val planDao: PlanDao,
    private val taskDao: TaskDao
) {

    private val notionApiKey = "Bearer ${BuildConfig.NOTION_API_KEY}"

    // --- Flows to observe data from the local database ---

    fun observeGoals(): Flow<List<Goal>> {
        return goalDao.getAllGoals()
    }

    fun observePlansWithGoalName(): Flow<List<PlanWithGoalName>> {
        return planDao.getAllPlansWithGoalName()
    }

    fun observeTasksWithRelatedNames(): Flow<List<TaskWithRelatedNames>> {
        return taskDao.getAllTasksWithRelatedNames()
    }

    // --- Function to refresh data from Notion and store in local DB ---

    suspend fun refreshDataFromNotion() {
        Log.d("NotionRepository", "Starting data refresh from Notion...")
        try {
            // --- Sync Goals ---
            var goalsInserted = 0
            var goalsUpdated = 0
            var goalsDeleted = 0

            val goalsResponse = notionApiService.queryGoalsDatabase(
                databaseId = BuildConfig.NOTION_GOALS_DB_ID,
                authToken = notionApiKey
            )
            val notionGoalIds = mutableSetOf<String>()
            if (goalsResponse.isSuccessful) {
                goalsResponse.body()?.results?.forEach { notionGoalPage ->
                    val domainGoal = notionGoalPage.toDomainGoal()
                    notionGoalIds.add(domainGoal.id)
                    val existingGoal = goalDao.getGoalByIdDirect(domainGoal.id)

                    if (existingGoal == null) {
                        goalDao.insertGoal(domainGoal)
                        goalsInserted++
                    } else if (domainGoal.lastEditedTime != null && existingGoal.lastEditedTime != null &&
                               domainGoal.lastEditedTime > existingGoal.lastEditedTime) {
                        goalDao.updateGoal(domainGoal)
                        goalsUpdated++
                    } else if (domainGoal.lastEditedTime != null && existingGoal.lastEditedTime == null) {
                        goalDao.updateGoal(domainGoal)
                        goalsUpdated++ // Count as update if local timestamp was null
                    } else {
                        // Item is skipped, no action needed
                    }
                }

                // Handle Deletions for Goals
                val localGoals = goalDao.getAllGoalsDirect()
                localGoals.forEach { localGoal ->
                    if (localGoal.id !in notionGoalIds) {
                        goalDao.deleteGoalById(localGoal.id)
                        goalsDeleted++
                    }
                }
                Log.d("NotionRepository", "Goals Sync: ${goalsResponse.body()?.results?.size ?: 0} from Notion. DB -> Inserted: $goalsInserted, Updated: $goalsUpdated, Deleted: $goalsDeleted")

            } else {
                Log.e("NotionRepository", "Error fetching goals: ${goalsResponse.code()} - ${goalsResponse.message()}")
                Log.e("NotionRepository", "Error body: ${goalsResponse.errorBody()?.string()}")
            }

            // --- Sync Plans ---
            var plansInserted = 0
            var plansUpdated = 0
            var plansDeleted = 0

            val plansResponse = notionApiService.queryPlansDatabase(
                databaseId = BuildConfig.NOTION_PLANS_DB_ID,
                authToken = notionApiKey
            )
            val notionPlanIds = mutableSetOf<String>()
            if (plansResponse.isSuccessful) {
                plansResponse.body()?.results?.forEach { notionPlanPage ->
                    val domainPlan = notionPlanPage.toDomainPlan()
                    notionPlanIds.add(domainPlan.id)
                    val existingPlan = planDao.getPlanByIdDirect(domainPlan.id)

                    if (existingPlan == null) {
                        planDao.insertPlan(domainPlan)
                        plansInserted++
                    } else if (domainPlan.lastEditedTime != null && existingPlan.lastEditedTime != null &&
                               domainPlan.lastEditedTime > existingPlan.lastEditedTime) {
                        planDao.updatePlan(domainPlan)
                        plansUpdated++
                    } else if (domainPlan.lastEditedTime != null && existingPlan.lastEditedTime == null) {
                        planDao.updatePlan(domainPlan)
                        plansUpdated++
                    } else {
                        // Item is skipped, no action needed
                    }
                }

                // Handle Deletions for Plans
                val localPlans = planDao.getAllPlansDirect()
                localPlans.forEach { localPlan ->
                    if (localPlan.id !in notionPlanIds) {
                        planDao.deletePlanById(localPlan.id)
                        plansDeleted++
                    }
                }
                Log.d("NotionRepository", "Plans Sync: ${plansResponse.body()?.results?.size ?: 0} from Notion. DB -> Inserted: $plansInserted, Updated: $plansUpdated, Deleted: $plansDeleted")

            } else {
                Log.e("NotionRepository", "Error fetching plans: ${plansResponse.code()} - ${plansResponse.message()}")
                Log.e("NotionRepository", "Error body: ${plansResponse.errorBody()?.string()}")
            }

            // --- Sync Tasks ---
            var tasksInserted = 0
            var tasksUpdated = 0
            var tasksDeleted = 0

            val tasksResponse = notionApiService.queryTasksDatabase(
                databaseId = BuildConfig.NOTION_TASKS_DB_ID,
                authToken = notionApiKey
            )
            val notionTaskIds = mutableSetOf<String>()
            if (tasksResponse.isSuccessful) {
                tasksResponse.body()?.results?.forEach { notionTaskPage ->
                    val domainTask = notionTaskPage.toDomainTask()
                    notionTaskIds.add(domainTask.id)
                    val existingTask = taskDao.getTaskByIdDirect(domainTask.id)

                    if (existingTask == null) {
                        taskDao.insertTask(domainTask)
                        tasksInserted++
                    } else if (domainTask.lastEditedTime != null && existingTask.lastEditedTime != null &&
                               domainTask.lastEditedTime > existingTask.lastEditedTime) {
                        taskDao.updateTask(domainTask)
                        tasksUpdated++
                    } else if (domainTask.lastEditedTime != null && existingTask.lastEditedTime == null) {
                        taskDao.updateTask(domainTask)
                        tasksUpdated++
                    } else {
                        // Item is skipped, no action needed
                    }
                }

                // Handle Deletions for Tasks
                val localTasks = taskDao.getAllTasksDirect()
                localTasks.forEach { localTask ->
                    if (localTask.id !in notionTaskIds) {
                        taskDao.deleteTaskById(localTask.id)
                        tasksDeleted++
                    }
                }
                Log.d("NotionRepository", "Tasks Sync: ${tasksResponse.body()?.results?.size ?: 0} from Notion. DB -> Inserted: $tasksInserted, Updated: $tasksUpdated, Deleted: $tasksDeleted")
            } else {
                Log.e("NotionRepository", "Error fetching tasks: ${tasksResponse.code()} - ${tasksResponse.message()}")
                Log.e("NotionRepository", "Error body: ${tasksResponse.errorBody()?.string()}")
            }

            Log.d("NotionRepository", "Data refresh from Notion completed (including deletion checks).")
        } catch (e: Exception) {
            Log.e("NotionRepository", "Exception during data refresh", e)
        }
    }
}
