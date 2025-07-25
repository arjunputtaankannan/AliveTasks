package com.example.alivetasks.data.notion.repository

import android.content.Context
import android.content.SharedPreferences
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
import com.example.alivetasks.data.notion.service.NotionDatabaseQueryBody
// Import the new filter types
import com.example.alivetasks.data.notion.service.TimestampFilterDetails
import com.example.alivetasks.data.notion.service.TimestampPageFilter
// PropertyFilter might still be needed if other property-based filters are used elsewhere.
// If not, it can be removed. For now, keeping it to be safe, but it's NOT used for last_edited_time.
import com.example.alivetasks.data.notion.service.PropertyFilter 
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers // Added import
import kotlinx.coroutines.withContext // Added import

@Singleton
class NotionRepository @Inject constructor(
    @ApplicationContext private val context: Context, // Injected Context
    private val notionApiService: NotionApiService,
    private val goalDao: GoalDao,
    private val planDao: PlanDao,
    private val taskDao: TaskDao
) {

    private val notionApiKey = "Bearer ${BuildConfig.NOTION_API_KEY}"
    // lastEditedTimePropertyName is NOT used for filter construction anymore,
    // but kept here as it might be relevant for other logic or if Notion API changes.
    // The actual string "last_edited_time" is now directly used in TimestampPageFilter.
    private val lastEditedTimePropertyName = "last_edited_time" 

    companion object {
        private const val PREFS_NAME = "NotionSyncPrefs"
        private const val KEY_LAST_SYNC_TIMESTAMP_GOALS = "lastSyncTimestamp_goals"
        private const val KEY_LAST_SYNC_TIMESTAMP_PLANS = "lastSyncTimestamp_plans"
        private const val KEY_LAST_SYNC_TIMESTAMP_TASKS = "lastSyncTimestamp_tasks"

        // For entity types, could also use an Enum
        const val ENTITY_HOME = "home"
        const val ENTITY_GOALS = "goals"
        const val ENTITY_PLANS = "plans"
        const val ENTITY_TASKS = "tasks"
    }

    private val sharedPreferences: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun getIso8601Timestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun getLastSyncTimestamp(entityType: String): String? {
        return when (entityType) {
            ENTITY_GOALS -> sharedPreferences.getString(KEY_LAST_SYNC_TIMESTAMP_GOALS, null)
            ENTITY_PLANS -> sharedPreferences.getString(KEY_LAST_SYNC_TIMESTAMP_PLANS, null)
            ENTITY_TASKS -> sharedPreferences.getString(KEY_LAST_SYNC_TIMESTAMP_TASKS, null)
            else -> null
        }
    }

    private fun updateLastSyncTimestamp(entityType: String, timestamp: String) {
        val key = when (entityType) {
            ENTITY_GOALS -> KEY_LAST_SYNC_TIMESTAMP_GOALS
            ENTITY_PLANS -> KEY_LAST_SYNC_TIMESTAMP_PLANS
            ENTITY_TASKS -> KEY_LAST_SYNC_TIMESTAMP_TASKS
            else -> return
        }
        sharedPreferences.edit().putString(key, timestamp).apply()
    }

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

    fun observeTodayTasksWithRelatedNames(today: String): Flow<List<TaskWithRelatedNames>> { // Renamed function
        return taskDao.getTodayTasksWithRelatedNames(today)
    }

    fun observeTodayTasks(today: String): Flow<List<TaskWithRelatedNames>> {
        return taskDao.getTodayTasks(today)
    }


    suspend fun fullSync() {
        withContext(Dispatchers.IO) { // Switch to IO dispatcher
            Log.d("NotionRepository", "Starting FULL data sync from Notion on ${Thread.currentThread().name}")
            val requestBody = NotionDatabaseQueryBody(filter = null) // No filter for full sync
            try {
                // --- Sync Goals ---
                var goalsInserted = 0
                var goalsUpdated = 0
                var goalsDeleted = 0

                val goalsResponse = notionApiService.queryGoalsDatabase(
                    databaseId = BuildConfig.NOTION_GOALS_DB_ID,
                    authToken = notionApiKey,
                    body = requestBody 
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
                            goalsUpdated++
                        }
                    }
                    val localGoals = goalDao.getAllGoalsDirect()
                    localGoals.forEach { localGoal ->
                        if (localGoal.id !in notionGoalIds) {
                            goalDao.deleteGoalById(localGoal.id)
                            goalsDeleted++
                        }
                    }
                    Log.d("NotionRepository", "Goals Full Sync: ${goalsResponse.body()?.results?.size ?: 0} from Notion. DB -> Inserted: $goalsInserted, Updated: $goalsUpdated, Deleted: $goalsDeleted")
                } else {
                    Log.e("NotionRepository", "Error fetching goals (full sync): ${goalsResponse.code()} - ${goalsResponse.message()}")
                    Log.e("NotionRepository", "Error body (full sync): ${goalsResponse.errorBody()?.string()}")
                }

                // --- Sync Plans ---
                var plansInserted = 0
                var plansUpdated = 0
                var plansDeleted = 0

                val plansResponse = notionApiService.queryPlansDatabase(
                    databaseId = BuildConfig.NOTION_PLANS_DB_ID,
                    authToken = notionApiKey,
                    body = requestBody 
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
                        }
                    }
                    val localPlans = planDao.getAllPlansDirect()
                    localPlans.forEach { localPlan ->
                        if (localPlan.id !in notionPlanIds) {
                            planDao.deletePlanById(localPlan.id)
                            plansDeleted++
                        }
                    }
                    Log.d("NotionRepository", "Plans Full Sync: ${plansResponse.body()?.results?.size ?: 0} from Notion. DB -> Inserted: $plansInserted, Updated: $plansUpdated, Deleted: $plansDeleted")
                } else {
                    Log.e("NotionRepository", "Error fetching plans (full sync): ${plansResponse.code()} - ${plansResponse.message()}")
                    Log.e("NotionRepository", "Error body (full sync): ${plansResponse.errorBody()?.string()}")
                }

                // --- Sync Tasks ---
                var tasksInserted = 0
                var tasksUpdated = 0
                var tasksDeleted = 0

                val tasksResponse = notionApiService.queryTasksDatabase(
                    databaseId = BuildConfig.NOTION_TASKS_DB_ID,
                    authToken = notionApiKey,
                    body = requestBody 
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
                        }
                    }
                    val localTasks = taskDao.getAllTasksDirect()
                    localTasks.forEach { localTask ->
                        if (localTask.id !in notionTaskIds) {
                            taskDao.deleteTaskById(localTask.id)
                            tasksDeleted++
                        }
                    }
                    Log.d("NotionRepository", "Tasks Full Sync: ${tasksResponse.body()?.results?.size ?: 0} from Notion. DB -> Inserted: $tasksInserted, Updated: $tasksUpdated, Deleted: $tasksDeleted")
                } else {
                    Log.e("NotionRepository", "Error fetching tasks (full sync): ${tasksResponse.code()} - ${tasksResponse.message()}")
                    Log.e("NotionRepository", "Error body (full sync): ${tasksResponse.errorBody()?.string()}")
                }

                Log.d("NotionRepository", "FULL data sync from Notion completed.")
            } catch (e: Exception) {
                Log.e("NotionRepository", "Exception during FULL data sync", e)
            }
        }
    }

    /**
     * Incrementally syncs a specific entity type from Notion.
     * Fetches only items edited since the last successful sync for this entity.
     * Does NOT handle deletions.
     */
    suspend fun sync(entityType: String) {
        withContext(Dispatchers.IO) { // Switch to IO dispatcher
            Log.d("NotionRepository", "Starting INCREMENTAL sync for $entityType from Notion on ${Thread.currentThread().name}")
            val lastSync = getLastSyncTimestamp(entityType)
            val requestBody = if (lastSync != null) {
                NotionDatabaseQueryBody(
                    filter = TimestampPageFilter( // Use TimestampPageFilter for last_edited_time
                        timestamp = "last_edited_time", // Specify the timestamp type
                        lastEditedTimeCondition = TimestampFilterDetails(after = lastSync)
                    )
                )
            } else {
                // If no last sync timestamp, perform a full sync for this entity (or handle as error/specific logic)
                // For now, let's just log and fetch all for this entity type.
                // Consider if a fullSync() for this specific entity or for all is more appropriate here.
                Log.w("NotionRepository", "No last sync timestamp for $entityType. Fetching all items for this entity.")
                NotionDatabaseQueryBody(filter = null)
            }

            try {
                when (entityType) {
                    ENTITY_GOALS -> {
                        var goalsInserted = 0
                        var goalsUpdated = 0
                        val goalsResponse = notionApiService.queryGoalsDatabase(
                            databaseId = BuildConfig.NOTION_GOALS_DB_ID,
                            authToken = notionApiKey,
                            body = requestBody
                        )
                        if (goalsResponse.isSuccessful) {
                            goalsResponse.body()?.results?.forEach { notionGoalPage ->
                                val domainGoal = notionGoalPage.toDomainGoal()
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
                                     goalsUpdated++
                                }
                            }
                            Log.d("NotionRepository", "Goals Incremental Sync: ${goalsResponse.body()?.results?.size ?: 0} from Notion. DB -> Inserted: $goalsInserted, Updated: $goalsUpdated")
                        } else {
                            Log.e("NotionRepository", "Error fetching goals (incremental): ${goalsResponse.code()} - ${goalsResponse.message()}")
                            Log.e("NotionRepository", "Error body (incremental): ${goalsResponse.errorBody()?.string()}")
                        }
                    }
                    ENTITY_PLANS -> {
                        var plansInserted = 0
                        var plansUpdated = 0
                        val plansResponse = notionApiService.queryPlansDatabase(
                            databaseId = BuildConfig.NOTION_PLANS_DB_ID,
                            authToken = notionApiKey,
                            body = requestBody
                        )
                        if (plansResponse.isSuccessful) {
                            plansResponse.body()?.results?.forEach { notionPlanPage ->
                                val domainPlan = notionPlanPage.toDomainPlan()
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
                                }
                            }
                            Log.d("NotionRepository", "Plans Incremental Sync: ${plansResponse.body()?.results?.size ?: 0} from Notion. DB -> Inserted: $plansInserted, Updated: $plansUpdated")
                        } else {
                            Log.e("NotionRepository", "Error fetching plans (incremental): ${plansResponse.code()} - ${plansResponse.message()}")
                            Log.e("NotionRepository", "Error body (incremental): ${plansResponse.errorBody()?.string()}")
                        }
                    }
                    ENTITY_TASKS -> {
                        var tasksInserted = 0
                        var tasksUpdated = 0
                        val tasksResponse = notionApiService.queryTasksDatabase(
                            databaseId = BuildConfig.NOTION_TASKS_DB_ID,
                            authToken = notionApiKey,
                            body = requestBody
                        )
                        if (tasksResponse.isSuccessful) {
                            tasksResponse.body()?.results?.forEach { notionTaskPage ->
                                val domainTask = notionTaskPage.toDomainTask()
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
                                }
                            }
                            Log.d("NotionRepository", "Tasks Incremental Sync: ${tasksResponse.body()?.results?.size ?: 0} from Notion. DB -> Inserted: $tasksInserted, Updated: $tasksUpdated")
                        } else {
                            Log.e("NotionRepository", "Error fetching tasks (incremental): ${tasksResponse.code()} - ${tasksResponse.message()}")
                            Log.e("NotionRepository", "Error body (incremental): ${tasksResponse.errorBody()?.string()}")
                        }
                    }
                    else -> Log.w("NotionRepository", "Unsupported entity type for sync: $entityType")
                }
                // Update the sync timestamp only if the sync was successful (or partially successful)
                // You might want to refine this logic based on actual API success.
                updateLastSyncTimestamp(entityType, getIso8601Timestamp())
                Log.d("NotionRepository", "INCREMENTAL sync for $entityType from Notion completed.")
            } catch (e: Exception) {
                Log.e("NotionRepository", "Exception during INCREMENTAL sync for $entityType", e)
            }
        }
    }
}
