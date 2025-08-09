package com.example.alivetasks.data.notion.repository

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.util.Log
import com.example.alivetasks.BuildConfig
import com.example.alivetasks.R
import com.example.alivetasks.data.dao.GoalDao
import com.example.alivetasks.data.dao.PlanDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Plan
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.notion.model.NotionDatabaseQueryResponse
import com.example.alivetasks.data.notion.model.NotionGoalPage
import com.example.alivetasks.data.notion.model.NotionPlanPage
import com.example.alivetasks.data.notion.model.NotionTaskPage
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import com.example.alivetasks.data.notion.model.TaskWithRelatedNames
import com.example.alivetasks.data.notion.service.NotionApiService
import com.example.alivetasks.data.notion.service.NotionDatabaseQueryBody
import com.example.alivetasks.data.notion.service.GeneralPagePropertiesUpdateRequest
import com.example.alivetasks.data.notion.service.TaskGeneralUpdatePayload
import com.example.alivetasks.data.notion.service.SelectOptionUpdate
import com.example.alivetasks.data.notion.service.SelectPropertyUpdate
import com.example.alivetasks.data.notion.service.TimestampFilterDetails
import com.example.alivetasks.data.notion.service.TimestampPageFilter
import com.example.alivetasks.data.notion.service.CreatePageRequest
import com.example.alivetasks.data.notion.service.ParentDatabase
import com.example.alivetasks.data.notion.service.TaskPropertiesForCreate
import com.example.alivetasks.data.notion.service.TitleProperty
import com.example.alivetasks.data.notion.service.RichTextProperty
import com.example.alivetasks.data.notion.service.RichTextObject
import com.example.alivetasks.data.notion.service.TextData
import com.example.alivetasks.data.notion.service.DateProperty
import com.example.alivetasks.data.notion.service.DateDetails
import com.example.alivetasks.data.notion.service.RelationProperty
import com.example.alivetasks.data.notion.service.RelationId
import com.example.alivetasks.data.notion.service.PageIcon
import com.example.alivetasks.data.notion.service.ExternalFile
import com.example.alivetasks.data.notion.service.ArchivePageRequest
import com.example.alivetasks.widget.TaskWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.core.content.edit
import retrofit2.Response

@Singleton
class NotionRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val notionApiService: NotionApiService,
    private val goalDao: GoalDao,
    private val planDao: PlanDao,
    private val taskDao: TaskDao
) {

    private val notionApiKey = "Bearer ${BuildConfig.NOTION_API_KEY}"
    private val lastEditedTimePropertyName = "last_edited_time"

    companion object {
        private const val PREFS_NAME = "NotionSyncPrefs"
        private const val KEY_LAST_SYNC_TIMESTAMP_GOALS = "lastSyncTimestamp_goals"
        private const val KEY_LAST_SYNC_TIMESTAMP_PLANS = "lastSyncTimestamp_plans"
        private const val KEY_LAST_SYNC_TIMESTAMP_TASKS = "lastSyncTimestamp_tasks"

        const val ENTITY_HOME = "home"
        const val ENTITY_GOALS = "goals"
        const val ENTITY_PLANS = "plans"
        const val ENTITY_TASKS = "tasks"
    }

    private val sharedPreferences: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun notifyWidgetDataChanged() {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val componentName = ComponentName(context, TaskWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
        if (appWidgetIds.isNotEmpty()) {
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list)
            for (appWidgetId in appWidgetIds) {
                val resetUIIntent = Intent(context, TaskWidgetProvider::class.java).apply {
                    action = TaskWidgetProvider.ACTION_RESET_REFRESH_UI
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    component = componentName
                }
                context.sendBroadcast(resetUIIntent)
            }
        }
    }

    private fun getIso8601Timestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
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
        sharedPreferences.edit { putString(key, timestamp) }
    }


    fun observeGoals(): Flow<List<Goal>> {
        return goalDao.getAllGoals()
    }

    fun observePlansWithGoalName(): Flow<List<PlanWithGoalName>> {
        return planDao.getAllPlansWithGoalName()
    }

    fun observeTasksWithRelatedNames(): Flow<List<TaskWithRelatedNames>> {
        return taskDao.getAllTasksWithRelatedNames()
    }

    fun observeTodayTasksWithRelatedNames(today: String): Flow<List<TaskWithRelatedNames>> {
        return taskDao.getTodayTasksWithRelatedNames(today)
    }

    fun observeTasksDueWithRelatedNames(today: String): Flow<List<TaskWithRelatedNames>> {
        return taskDao.getTasksDueWithRelatedNames(today)
    }

    fun observeUpcomingTasksWithRelatedNames(today: String): Flow<List<TaskWithRelatedNames>> {
        return taskDao.getUpcomingTasksWithRelatedNames(today)
    }

    private suspend fun <N : Any, D : Any> fullSyncEntityType(
        entityName: String,
        fetchNotionData: suspend () -> Response<NotionDatabaseQueryResponse<N>>,
        mapToDomain: (N) -> D,
        getLocalData: suspend () -> List<D>,
        getLocalItemById: suspend (String) -> D?,
        insertLocalItem: suspend (D) -> Unit,
        updateLocalItem: suspend (D) -> Unit,
        deleteLocalItemById: suspend (String) -> Unit,
        getItemId: (D) -> String,
        getItemLastEditedTime: (D) -> String?
    ) {
        var itemsInserted = 0
        var itemsUpdated = 0
        var itemsDeleted = 0
        val notionItemIds = mutableSetOf<String>()

        Log.d("NotionRepository", "Starting full sync for $entityName...")

        val response = try {
            fetchNotionData()
        } catch (e: Exception) {
            Log.e("NotionRepository", "Exception fetching $entityName (full sync): ${e.message}", e)
            return
        }

        if (response.isSuccessful) {
            response.body()?.results?.forEach { notionPage ->
                val domainItem = mapToDomain(notionPage)
                val domainItemId = getItemId(domainItem)
                notionItemIds.add(domainItemId)
                val existingItem = getLocalItemById(domainItemId)
                val notionLastEditedTime = getItemLastEditedTime(domainItem)

                if (existingItem == null) {
                    insertLocalItem(domainItem)
                    itemsInserted++
                } else {
                    val existingLastEditedTime = getItemLastEditedTime(existingItem)
                    if (notionLastEditedTime != null && (existingLastEditedTime == null || notionLastEditedTime > existingLastEditedTime)) {
                        updateLocalItem(domainItem)
                        itemsUpdated++
                    }
                }
            }

            val localItems = getLocalData()
            localItems.forEach { localItem ->
                val localItemId = getItemId(localItem)
                if (localItemId !in notionItemIds) {
                    deleteLocalItemById(localItemId)
                    itemsDeleted++
                }
            }
            Log.d("NotionRepository", "$entityName Full Sync: ${response.body()?.results?.size ?: 0} from Notion. DB -> Inserted: $itemsInserted, Updated: $itemsUpdated, Deleted: $itemsDeleted")
        } else {
            Log.e("NotionRepository", "Error fetching $entityName (full sync): ${response.code()} - ${response.message()}")
            Log.e("NotionRepository", "Error body (full sync): ${response.errorBody()?.string()}")
        }
    }

    suspend fun fullSync() {
        withContext(Dispatchers.IO) {
            Log.d("NotionRepository", "Starting FULL data sync from Notion on ${Thread.currentThread().name}")
            fullSyncGoals()
            fullSyncPlans()
            fullSyncTasks()
            val currentTimestamp = getIso8601Timestamp()
            updateLastSyncTimestamp(ENTITY_GOALS, currentTimestamp)
            updateLastSyncTimestamp(ENTITY_PLANS, currentTimestamp)
            updateLastSyncTimestamp(ENTITY_TASKS, currentTimestamp)
            Log.d("NotionRepository", "Full sync completed. Updated all last sync timestamps to $currentTimestamp")
            notifyWidgetDataChanged()
        }
    }

    suspend fun fullSyncGoals() {
        val requestBody = NotionDatabaseQueryBody(filter = null)
        fullSyncEntityType<NotionGoalPage, Goal>(
            entityName = "Goals",
            fetchNotionData = { notionApiService.queryGoalsDatabase(BuildConfig.NOTION_GOALS_DB_ID, notionApiKey, body = requestBody) },
            mapToDomain = { it.toDomainGoal() },
            getLocalData = { goalDao.getAllGoalsDirect() },
            getLocalItemById = { goalDao.getGoalByIdDirect(it) },
            insertLocalItem = { goalDao.insertGoal(it) },
            updateLocalItem = { goalDao.updateGoal(it) },
            deleteLocalItemById = { goalDao.deleteGoalById(it) },
            getItemId = { it.id },
            getItemLastEditedTime = { it.lastEditedTime }
        )
    }

    suspend fun fullSyncPlans() {
        val requestBody = NotionDatabaseQueryBody(filter = null)
        fullSyncEntityType<NotionPlanPage, Plan>(
            entityName = "Plans",
            fetchNotionData = { notionApiService.queryPlansDatabase(BuildConfig.NOTION_PLANS_DB_ID, notionApiKey, body = requestBody) },
            mapToDomain = { it.toDomainPlan() },
            getLocalData = { planDao.getAllPlansDirect() },
            getLocalItemById = { planDao.getPlanByIdDirect(it) },
            insertLocalItem = { planDao.insertPlan(it) },
            updateLocalItem = { planDao.updatePlan(it) },
            deleteLocalItemById = { planDao.deletePlanById(it) },
            getItemId = { it.id },
            getItemLastEditedTime = { it.lastEditedTime }
        )
    }

    suspend fun fullSyncTasks() {
        val requestBody = NotionDatabaseQueryBody(filter = null)
        fullSyncEntityType<NotionTaskPage, Task>(
            entityName = "Tasks",
            fetchNotionData = { notionApiService.queryTasksDatabase(BuildConfig.NOTION_TASKS_DB_ID, notionApiKey, body = requestBody) },
            mapToDomain = { it.toDomainTask() },
            getLocalData = { taskDao.getAllTasksDirect() },
            getLocalItemById = { taskDao.getTaskByIdDirect(it) },
            insertLocalItem = { taskDao.insertTask(it) },
            updateLocalItem = { taskDao.updateTask(it) },
            deleteLocalItemById = { taskDao.deleteTaskById(it) },
            getItemId = { it.id },
            getItemLastEditedTime = { it.lastEditedTime }
        )
    }

    suspend fun incrementalSyncTasks() {
        withContext(Dispatchers.IO) {
            Log.d("NotionRepository", "Starting INCREMENTAL sync for tasks from Notion on ${Thread.currentThread().name}")
            val lastSync = getLastSyncTimestamp(ENTITY_TASKS)
            val filter = lastSync?.let { timestamp ->
                TimestampPageFilter(
                    timestamp = lastEditedTimePropertyName,
                    lastEditedTimeCondition = TimestampFilterDetails(onOrAfter = timestamp)
                )
            }
            val requestBody = NotionDatabaseQueryBody(filter = filter)
            val currentTimestamp = getIso8601Timestamp()
            var itemsFetched = 0
            var itemsInserted = 0
            var itemsUpdated = 0
            var dataChanged = false

            try {
                val response = notionApiService.queryTasksDatabase(BuildConfig.NOTION_TASKS_DB_ID, notionApiKey, body = requestBody)
                if (response.isSuccessful) {
                    itemsFetched = response.body()?.results?.size ?: 0
                    response.body()?.results?.forEach { notionTaskPage ->
                        val domainTask = notionTaskPage.toDomainTask()
                        val existingTask = taskDao.getTaskByIdDirect(domainTask.id)
                        if (existingTask == null) {
                            taskDao.insertTask(domainTask); itemsInserted++; dataChanged = true
                        } else if (domainTask.lastEditedTime != null &&
                                   (existingTask.lastEditedTime == null || domainTask.lastEditedTime >= existingTask.lastEditedTime)) {
                            taskDao.updateTask(domainTask); itemsUpdated++; dataChanged = true
                        }
                    }
                    updateLastSyncTimestamp(ENTITY_TASKS, currentTimestamp)
                } else {
                    Log.e("NotionRepository", "Error fetching tasks (incremental): ${response.code()} - ${response.message()} - ${response.errorBody()?.string()}"); return@withContext
                }
                Log.d("NotionRepository", "Tasks Incremental Sync: $itemsFetched from Notion. DB -> Inserted: $itemsInserted, Updated: $itemsUpdated. Last sync timestamp updated to $currentTimestamp.")
                if (dataChanged) notifyWidgetDataChanged()
            } catch (e: Exception) {
                Log.e("NotionRepository", "Exception during incremental sync for tasks: ${e.message}", e)
            }
        }
    }

    suspend fun updateTaskStatus(taskId: String, newStatus: String) {
        withContext(Dispatchers.IO) {
            Log.d("NotionRepository", "Attempting to update task $taskId to status '$newStatus'. Local first.")
            val currentTask = taskDao.getTaskByIdDirect(taskId)
            if (currentTask == null) {
                Log.e("NotionRepository", "Task $taskId not found in local DB for status update.")
                throw Exception("Task $taskId not found locally, cannot update status.")
            }

            val optimisticLastEditedTime = getIso8601Timestamp()
            val locallyUpdatedTask = currentTask.copy(status = newStatus, lastEditedTime = optimisticLastEditedTime)
            taskDao.updateTask(locallyUpdatedTask)
            notifyWidgetDataChanged()
            Log.d("NotionRepository", "Local task $taskId status updated to '$newStatus' (optimistic lastEditedTime: $optimisticLastEditedTime). Syncing with Notion.")

            val propertiesPayload = TaskGeneralUpdatePayload(
                status = SelectPropertyUpdate(status = SelectOptionUpdate(name = newStatus))
            )
            val request = GeneralPagePropertiesUpdateRequest(properties = propertiesPayload)

            try {
                val response = notionApiService.updateTaskPageProperties(
                    pageId = taskId,
                    authToken = notionApiKey,
                    body = request
                )
                if (response.isSuccessful) {
                    response.body()?.let { notionPage ->
                        val notionConfirmedTask = notionPage.toDomainTask()
                        Log.d("NotionRepository", "Notion response for $taskId: status='${notionConfirmedTask.status}', notionLastEditedTime='${notionConfirmedTask.lastEditedTime}'")
                        taskDao.updateTask(notionConfirmedTask)
                        notifyWidgetDataChanged() 
                        Log.i("NotionRepository", "Successfully synced task $taskId status to '${notionConfirmedTask.status}' with Notion. Local DB updated with Notion response.")
                    } ?: run {
                        Log.w("NotionRepository", "Notion status update for $taskId successful, but response body was null. Local DB reflects optimistic update with lastEditedTime: $optimisticLastEditedTime.")
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("NotionRepository", "Error updating task $taskId status in Notion: ${response.code()} - ${response.message()}. Error body: $errorBody. Local change (optimistic) persists.")
                    throw Exception("Failed to update task $taskId status in Notion (Code: ${response.code()}). Local change was applied with lastEditedTime: $optimisticLastEditedTime.")
                }
            } catch (e: Exception) {
                if (!e.message.orEmpty().contains("Failed to update task")) { 
                    Log.e("NotionRepository", "Exception while syncing task $taskId status update to Notion: ${e.message}. Local change (optimistic) persists.", e)
                }
                throw e
            }
        }
    }

    suspend fun updateTask(taskId: String, name: String, description: String?, startDate: String?, endDate: String?, planId: String?, statusValue: String, priorityValue: String?) {
        withContext(Dispatchers.IO) {
            Log.d("NotionRepository", "Updating task '$name' (ID: $taskId). Local first. Plan: $planId")
            val currentTask = taskDao.getTaskByIdDirect(taskId)
            if (currentTask == null) {
                Log.e("NotionRepository", "Task $taskId not found in local DB for update.")
                throw Exception("Task $taskId not found locally, cannot update.")
            }

            val optimisticLastEditedTime = getIso8601Timestamp()
            val locallyUpdatedTask = currentTask.copy(
                taskName = name,
                taskDescription = description,
                dueStartDate = startDate,
                dueEndDate = endDate,
                planId = planId,
                status = statusValue,
                priority = priorityValue,
                lastEditedTime = optimisticLastEditedTime
            )
            taskDao.updateTask(locallyUpdatedTask)
            notifyWidgetDataChanged()
            Log.d("NotionRepository", "Local task '$name' (ID: $taskId) updated (optimistic lastEditedTime: $optimisticLastEditedTime). Syncing with Notion.")

            val titleProperty = TitleProperty(title = listOf(RichTextObject(text = TextData(content = name))))
            val descriptionProperty = description?.let {
                if (it.isNotEmpty()) RichTextProperty(richText = listOf(RichTextObject(text = TextData(content = it)))) else null
            }
            val dateProperty = startDate?.let { DateProperty(date = DateDetails(start = it, end = endDate)) }
            val planRelationProperty = planId?.let { RelationProperty(relation = listOf(RelationId(id = it))) }
            val statusProperty = SelectPropertyUpdate(status = SelectOptionUpdate(name = statusValue))
            val priorityForPayload = priorityValue?.let { SelectPropertyUpdate(select = SelectOptionUpdate(name = it)) }

            val taskPropertiesPayload = TaskGeneralUpdatePayload(
                name = titleProperty,
                description = descriptionProperty,
                startDate = dateProperty,
                plan = planRelationProperty,
                status = statusProperty,
                priority = priorityForPayload
            )
            val request = GeneralPagePropertiesUpdateRequest(properties = taskPropertiesPayload)

            try {
                val response = notionApiService.updateTaskPageProperties(
                    pageId = taskId,
                    authToken = notionApiKey,
                    body = request
                )
                if (response.isSuccessful) {
                    response.body()?.let { notionPage ->
                        val updatedTaskFromNotion = notionPage.toDomainTask()
                         Log.d("NotionRepository", "Notion response for updateTask $taskId: notionLastEditedTime='${updatedTaskFromNotion.lastEditedTime}'")
                        taskDao.updateTask(updatedTaskFromNotion)
                        notifyWidgetDataChanged()
                        Log.d("NotionRepository", "Task '$name' (ID: $taskId) updated successfully in Notion and local DB with Notion's data.")
                    } ?: run {
                         Log.w("NotionRepository", "Notion update for task '$name' (ID: $taskId) successful, but response body was null. Local DB reflects optimistic update with lastEditedTime: $optimisticLastEditedTime.")
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("NotionRepository", "Error updating task '$name' (ID: $taskId) in Notion: ${response.code()} - $errorBody. Local change (optimistic) persists.")
                    throw Exception("Failed to update task '$name' (ID: $taskId) in Notion (Code: ${response.code()}). Local change was applied with lastEditedTime: $optimisticLastEditedTime.")
                }
            } catch (e: Exception) {
                 if (!e.message.orEmpty().contains("Failed to update task")) {
                    Log.e("NotionRepository", "Exception syncing task '$name' (ID: $taskId) update to Notion: ${e.message}. Local change (optimistic) persists.", e)
                 }
                throw e 
            }
        }
    }

    suspend fun createTask(name: String, description: String?, startDate: String?, endDate: String?, planId: String?, statusValue: String, priorityValue: String?): Task {
        return withContext(Dispatchers.IO) {
            Log.d("NotionRepository", "Creating task '$name' in Notion first. Plan: $planId")

            val taskPropertiesForCreate = TaskPropertiesForCreate(
                name = TitleProperty(title = listOf(RichTextObject(text = TextData(content = name)))),
                description = description?.let {
                    if (it.isNotEmpty()) RichTextProperty(richText = listOf(RichTextObject(text = TextData(content = it)))) else null
                },
                startDate = startDate?.let { DateProperty(date = DateDetails(start = it, end = endDate)) },
                plan = planId?.let { RelationProperty(relation = listOf(RelationId(id = it))) },
                status = SelectPropertyUpdate(status = SelectOptionUpdate(name = statusValue)),
                priority = priorityValue?.let { SelectPropertyUpdate(select = SelectOptionUpdate(name = it)) }
            )

            val defaultTaskIconUrl = "https://s3-us-west-2.amazonaws.com/public.notion-static.com/c3d61a89-d3fc-43ef-8bb2-b84602bdc511/check_(1).png"
            val taskIcon = PageIcon(
                type = "external",
                external = ExternalFile(url = defaultTaskIconUrl)
            )

            val createPageRequest = CreatePageRequest(
                parent = ParentDatabase(databaseId = BuildConfig.NOTION_TASKS_DB_ID),
                properties = taskPropertiesForCreate,
                icon = taskIcon
            )

            try {
                val response = notionApiService.createTaskPage(notionApiKey, body = createPageRequest)
                if (response.isSuccessful) {
                    response.body()?.let {
                        val newTaskDomain = it.toDomainTask()
                        taskDao.insertTask(newTaskDomain)
                        notifyWidgetDataChanged()
                        Log.d("NotionRepository", "Task '$name' created successfully in Notion and inserted into local DB. ID: ${newTaskDomain.id}")
                        return@withContext newTaskDomain
                    } ?: run {
                        Log.e("NotionRepository", "Error creating task '$name': Notion response body was null despite success code.")
                        throw Exception("Failed to create task '$name' in Notion (null response body): ${response.code()}")
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("NotionRepository", "Error creating task '$name' in Notion: ${response.code()} - $errorBody")
                    throw Exception("Failed to create task '$name' in Notion: ${response.code()} - $errorBody")
                }
            } catch (e: Exception) {
                Log.e("NotionRepository", "Exception creating task '$name' in Notion: ${e.message}", e)
                throw e
            }
        }
    }

    suspend fun deleteTask(taskId: String) {
        withContext(Dispatchers.IO) {
            Log.d("NotionRepository", "Attempting to delete task $taskId. Local first.")
            
            val taskToDelete = taskDao.getTaskByIdDirect(taskId)
            if (taskToDelete == null) {
                Log.w("NotionRepository", "Task $taskId not found in local DB. Cannot delete.")
                return@withContext 
            }

            taskDao.deleteTaskById(taskId)
            notifyWidgetDataChanged()
            Log.d("NotionRepository", "Local task $taskId deleted. Syncing deletion with Notion (archiving page).")

            try {
                val response = notionApiService.archivePage(
                    pageId = taskId,
                    authToken = notionApiKey,
                    body = ArchivePageRequest(archived = true) 
                )
                if (response.isSuccessful) {
                    Log.i("NotionRepository", "Successfully archived task $taskId in Notion.")
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("NotionRepository", "Error archiving task $taskId in Notion: ${response.code()} - ${response.message()}. Error body: $errorBody. Local deletion persists.")
                    throw Exception("Failed to archive task $taskId in Notion (Code: ${response.code()}). Local task was deleted.")
                }
            } catch (e: Exception) {
                Log.e("NotionRepository", "Exception while archiving task $taskId in Notion: ${e.message}. Local task was deleted.", e)
                throw e
            }
        }
    }
}
