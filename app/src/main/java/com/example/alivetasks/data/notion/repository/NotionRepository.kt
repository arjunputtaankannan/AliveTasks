package com.example.alivetasks.data.notion.repository

import android.util.Log
import com.example.alivetasks.BuildConfig
import com.example.alivetasks.data.dao.GoalDao
import com.example.alivetasks.data.dao.PlanDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.notion.model.PlanWithGoalName // Correct import
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames // Correct import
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
                goalsResponse.body()?.results?.map { it.toDomainGoal() }?.let { goals ->
                    Log.d("NotionRepository", "Fetched ${goals.size} goals. Storing...")
                    goalDao.insertGoals(goals)
                }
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
                plansResponse.body()?.results?.map { it.toDomainPlan() }?.let { plans ->
                    Log.d("NotionRepository", "Fetched ${plans.size} plans. Storing...")
                    planDao.insertPlans(plans)
                }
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
                tasksResponse.body()?.results?.map { it.toDomainTask() }?.let { tasks ->
                    Log.d("NotionRepository", "Fetched ${tasks.size} tasks. Storing...")
                    taskDao.insertTasks(tasks)
                }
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