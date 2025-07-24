package com.example.alivetasks.data.notion.repository

import android.util.Log
import com.example.alivetasks.BuildConfig
import com.example.alivetasks.data.dao.GoalDao
import com.example.alivetasks.data.dao.PlanDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Plan // Added for local comparison
import com.example.alivetasks.data.model.Task // Added for local comparison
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
            // Fetch and store Goals
            val goalsResponse = notionApiService.queryGoalsDatabase(
                databaseId = BuildConfig.NOTION_GOALS_DB_ID,
                authToken = notionApiKey
            )
            if (goalsResponse.isSuccessful) {
                goalsResponse.body()?.results?.forEach { notionGoalPage ->
                    val domainGoal = notionGoalPage.toDomainGoal()
                    val existingGoal = goalDao.getGoalByIdDirect(domainGoal.id) // NB: Needs new DAO method

                    if (existingGoal == null) {
                        Log.d("NotionRepository", "Inserting new Goal: ${domainGoal.goalName}")
                        goalDao.insertGoal(domainGoal)
                    } else if (domainGoal.lastEditedTime != null && existingGoal.lastEditedTime != null &&
                        domainGoal.lastEditedTime > existingGoal.lastEditedTime) {
                        Log.d("NotionRepository", "Updating existing Goal: ${domainGoal.goalName}")
                        goalDao.updateGoal(domainGoal) // Using updateGoal for clarity, could be insertGoal with OnConflictStrategy.REPLACE
                    } else if (domainGoal.lastEditedTime != null && existingGoal.lastEditedTime == null) {
                        // Case: API has lastEditedTime but local doesn't (e.g. older schema item)
                        Log.d("NotionRepository", "Updating Goal (API has timestamp, local doesn't): ${domainGoal.goalName}")
                        goalDao.updateGoal(domainGoal)
                    } else {
                        Log.d("NotionRepository", "Skipping Goal (no change or local is newer): ${domainGoal.goalName}")
                    }
                }
                Log.d("NotionRepository", "Goals sync completed. Processed ${goalsResponse.body()?.results?.size ?: 0} items.")
            } else {
                Log.e("NotionRepository", "Error fetching goals: ${goalsResponse.code()} - ${goalsResponse.message()}")
                Log.e("NotionRepository", "Error body: ${goalsResponse.errorBody()?.string()}")
            }

            // Fetch and store Plans
            val plansResponse = notionApiService.queryPlansDatabase(
                databaseId = BuildConfig.NOTION_PLANS_DB_ID,
                authToken = notionApiKey
            )
            if (plansResponse.isSuccessful) {
                plansResponse.body()?.results?.forEach { notionPlanPage ->
                    val domainPlan = notionPlanPage.toDomainPlan()
                    val existingPlan = planDao.getPlanByIdDirect(domainPlan.id) // NB: Needs new DAO method

                    if (existingPlan == null) {
                        Log.d("NotionRepository", "Inserting new Plan: ${domainPlan.planName}")
                        planDao.insertPlan(domainPlan)
                    } else if (domainPlan.lastEditedTime != null && existingPlan.lastEditedTime != null &&
                        domainPlan.lastEditedTime > existingPlan.lastEditedTime) {
                        Log.d("NotionRepository", "Updating existing Plan: ${domainPlan.planName}")
                        planDao.updatePlan(domainPlan)
                    } else if (domainPlan.lastEditedTime != null && existingPlan.lastEditedTime == null) {
                        Log.d("NotionRepository", "Updating Plan (API has timestamp, local doesn't): ${domainPlan.planName}")
                        planDao.updatePlan(domainPlan)
                    } else {
                        Log.d("NotionRepository", "Skipping Plan (no change or local is newer): ${domainPlan.planName}")
                    }
                }
                Log.d("NotionRepository", "Plans sync completed. Processed ${plansResponse.body()?.results?.size ?: 0} items.")
            } else {
                Log.e("NotionRepository", "Error fetching plans: ${plansResponse.code()} - ${plansResponse.message()}")
                Log.e("NotionRepository", "Error body: ${plansResponse.errorBody()?.string()}")
            }

            // Fetch and store Tasks
            val tasksResponse = notionApiService.queryTasksDatabase(
                databaseId = BuildConfig.NOTION_TASKS_DB_ID,
                authToken = notionApiKey
            )
            if (tasksResponse.isSuccessful) {
                tasksResponse.body()?.results?.forEach { notionTaskPage ->
                    val domainTask = notionTaskPage.toDomainTask()
                    val existingTask = taskDao.getTaskByIdDirect(domainTask.id) // NB: Needs new DAO method

                    if (existingTask == null) {
                        Log.d("NotionRepository", "Inserting new Task: ${domainTask.taskName}")
                        taskDao.insertTask(domainTask)
                    } else if (domainTask.lastEditedTime != null && existingTask.lastEditedTime != null &&
                        domainTask.lastEditedTime > existingTask.lastEditedTime) {
                        Log.d("NotionRepository", "Updating existing Task: ${domainTask.taskName}")
                        taskDao.updateTask(domainTask)
                    } else if (domainTask.lastEditedTime != null && existingTask.lastEditedTime == null) {
                        Log.d("NotionRepository", "Updating Task (API has timestamp, local doesn't): ${domainTask.taskName}")
                        taskDao.updateTask(domainTask)
                    } else {
                        Log.d("NotionRepository", "Skipping Task (no change or local is newer): ${domainTask.taskName}")
                    }
                }
                Log.d("NotionRepository", "Tasks sync completed. Processed ${tasksResponse.body()?.results?.size ?: 0} items.")
            } else {
                Log.e("NotionRepository", "Error fetching tasks: ${tasksResponse.code()} - ${tasksResponse.message()}")
                Log.e("NotionRepository", "Error body: ${tasksResponse.errorBody()?.string()}")
            }
            Log.d("NotionRepository", "Data refresh from Notion completed.")
        } catch (e: Exception) {
            Log.e("NotionRepository", "Exception during data refresh", e)
        }
    }
}