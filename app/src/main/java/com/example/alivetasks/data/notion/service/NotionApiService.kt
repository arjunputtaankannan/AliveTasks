package com.example.alivetasks.data.notion.service

import com.example.alivetasks.data.notion.model.NotionDatabaseQueryResponse
import com.example.alivetasks.data.notion.model.NotionGoalPage
import com.example.alivetasks.data.notion.model.NotionPlanPage
import com.example.alivetasks.data.notion.model.NotionTaskPage
import com.google.gson.annotations.SerializedName // Needed for @SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH // Added for PATCH
import retrofit2.http.POST
import retrofit2.http.Path

// --- Request Body Models for Notion API Query ---

/**
 * Represents the details for a 'last_edited_time' or 'created_time' filter condition.
 * @param after ISO 8601 date string.
 * @param onOrAfter ISO 8601 date string. // MODIFIED: Added onOrAfter
 */
data class TimestampFilterDetails( // Renamed from LastEditedTimeFilterDetails for broader use
    @SerializedName("after") // Ensure GSON uses the correct field name
    val after: String? = null, // MODIFIED: Made nullable
    @SerializedName("on_or_after") // Ensure GSON uses the correct field name for Notion API
    val onOrAfter: String? = null // MODIFIED: Added new field
)

// Sealed class to represent different types of filters Notion API accepts
sealed class NotionFilterType

/**
 * Represents a filter targeting a specific property in Notion.
 * This is for filtering based on the *content* or attributes of a database property.
 * Example: Filter by a "Status" property being "Done".
 * @param property The name of the Notion property to filter on.
 * // Future specific property filter conditions can be added here, e.g.:
 * // val title: TextFilterDetails? = null,
 * // val status: SelectFilterDetails? = null,
 */
data class PropertyFilter( // Was the original PropertyFilter, now part of the sealed class hierarchy
    val property: String
    // Add specific filter conditions based on property type, e.g.,
    // @SerializedName("title") val titleFilter: SomeTitleFilterType? = null,
    // @SerializedName("status") val statusFilter: SomeStatusFilterType? = null,
    // Note: The original 'last_edited_time: LastEditedTimeFilterDetails?' here was causing confusion.
    // If a specific *property type* (e.g., a "Last Modified By User" property) had its own
    // 'last_edited_time' sub-field to filter on, it would be modeled here.
    // However, the current issue is about the page's global 'last_edited_time' timestamp.
) : NotionFilterType()


/**
 * Represents a filter based on a page's timestamp (e.g., 'last_edited_time' or 'created_time').
 * This is for filtering based on when the page itself was created or edited.
 * @param timestamp The type of timestamp to filter on (e.g., "last_edited_time", "created_time").
 * @param lastEditedTimeCondition The condition if timestamp is 'last_edited_time'.
 * @param createdTimeCondition The condition if timestamp is 'created_time'.
 */
data class TimestampPageFilter(
    val timestamp: String, // Value will be "last_edited_time" or "created_time"
    @SerializedName("last_edited_time")
    val lastEditedTimeCondition: TimestampFilterDetails? = null,
    @SerializedName("created_time")
    val createdTimeCondition: TimestampFilterDetails? = null
    // Other timestamp conditions like 'before', 'on_or_after' could be added here.
) : NotionFilterType()

/**
 * Represents the main request body for a Notion database query.
 * @param filter An optional filter to apply to the query. Can be a PropertyFilter or TimestampPageFilter.
 */
data class NotionDatabaseQueryBody(
    val filter: NotionFilterType? = null,
    // val sorts: List<NotionSort>? = null, // Example for future extension
    // @SerializedName("page_size")
    // val pageSize: Int? = null,
    // @SerializedName("start_cursor")
    // val startCursor: String? = null
)

interface NotionApiService {

    companion object {
        const val NOTION_API_VERSION = "2022-06-28"
        const val CONTENT_TYPE_JSON = "application/json"
    }

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @POST("v1/databases/{databaseId}/query")
    suspend fun queryGoalsDatabase(
        @Path("databaseId") databaseId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: NotionDatabaseQueryBody // Type updated
    ): Response<NotionDatabaseQueryResponse<NotionGoalPage>>

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @POST("v1/databases/{databaseId}/query")
    suspend fun queryPlansDatabase(
        @Path("databaseId") databaseId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: NotionDatabaseQueryBody // Type updated
    ): Response<NotionDatabaseQueryResponse<NotionPlanPage>>

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @POST("v1/databases/{databaseId}/query")
    suspend fun queryTasksDatabase(
        @Path("databaseId") databaseId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: NotionDatabaseQueryBody // Type updated
    ): Response<NotionDatabaseQueryResponse<NotionTaskPage>>

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @PATCH("v1/pages/{pageId}")
    suspend fun updateTaskPageProperties(
        @Path("pageId") pageId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: GeneralPagePropertiesUpdateRequest // MODIFIED HERE
    ): Response<NotionTaskPage> // Assuming the response includes the updated page details

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @POST("v1/pages")
    suspend fun createTaskPage(
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: CreatePageRequest
    ): Response<NotionTaskPage>
}

// --- Request Body Models for Notion Page Update ---

/**
 * Represents the value for a "select" property option.
 * @param name The name of the select option.
 */
data class SelectOptionUpdate(
    val name: String
)

/**
 * Represents the "status" or "select" property to be updated.
 * For "status", the key in the payload is "status". For a generic "select" property, it's "select".
 */
data class SelectPropertyUpdate(
    val status: SelectOptionUpdate? = null, // Used for Status property
    val select: SelectOptionUpdate? = null  // Used for general Select properties like Priority
)

/**
 * Contains the specific property to be updated. The key "Status" matches your Notion property name.
 * If you need to update other properties, you would add them here.
 * For example:
 * @SerializedName("Another Property") val anotherProperty: SomeOtherPropertyType? = null
 */
data class TaskStatusUpdatePayload( // This class might be reused by TaskGeneralUpdatePayload or become part of it
    @SerializedName("Status")
    val status: SelectPropertyUpdate
)

/**
 * Represents a rich text property payload for Notion API.
 */
data class RichTextProperty(
    @SerializedName("rich_text")
    val richText: List<RichTextObject>
)

/**
 * Properties for updating an existing task page.
 * Property names must match your Notion database schema exactly.
 * All properties are optional, allowing for partial updates.
 */
data class TaskGeneralUpdatePayload(
    @SerializedName("Task Name")
    val name: TitleProperty? = null,
    @SerializedName("Task Description")
    val description: RichTextProperty? = null, // ADDED
    @SerializedName("Due Date")
    val startDate: DateProperty? = null,
    @SerializedName("Plans")
    val plan: RelationProperty? = null,
    @SerializedName("Status")
    val status: SelectPropertyUpdate? = null,
    @SerializedName("Priority")
    val priority: SelectPropertyUpdate? = null // ADDED
)

/**
 * Represents the main request body for updating page properties.
 * @param properties The properties object containing the fields to update.
 */
data class GeneralPagePropertiesUpdateRequest( // RENAMED from PagePropertiesUpdateRequest
    val properties: TaskGeneralUpdatePayload // MODIFIED to use new payload
)

// --- Request Body Models for Notion Page Create ---

data class TextData(
    val content: String,
    val link: String? = null // Optional: for future use if text can be a link
)

data class RichTextObject(
    val type: String = "text", // Default to "text" as it's the most common for titles
    val text: TextData
    // Could add other types like 'mention', 'equation' if needed for title
)

data class TitleProperty(
    val title: List<RichTextObject> // Changed from List<TextPropertyContent>
)

data class DateDetails(
    val start: String,
    val end: String? = null,
    @SerializedName("time_zone") val timeZone: String? = null // Notion API recommends including time_zone if time is included
)

data class DateProperty(
    val date: DateDetails?
)

data class RelationId(
    val id: String
)

data class RelationProperty(
    val relation: List<RelationId>
)

/**
 * Properties for creating a new task page.
 * Note: Property names ("Task Name", "Due Date", "Plan", "Status", "Task Description", "Priority") must match your Notion database schema exactly.
 */
data class TaskPropertiesForCreate(
    @SerializedName("Task Name")
    val name: TitleProperty,
    @SerializedName("Task Description")
    val description: RichTextProperty? = null, // ADDED
    @SerializedName("Due Date") // Assuming the date property is named "Due Date"
    val startDate: DateProperty?, // Changed from dueDate to startDate, made nullable
    @SerializedName("Plans") // Assuming the relation property for Plan is named "Plans"
    val plan: RelationProperty? = null, // Optional property
    @SerializedName("Status") // Assuming the select property for Status is named "Status"
    val status: SelectPropertyUpdate, // Changed from SelectOptionUpdate
    @SerializedName("Priority")
    val priority: SelectPropertyUpdate? = null // ADDED
)

data class ParentDatabase(
    @SerializedName("database_id")
    val databaseId: String
)

// --- Icon DTOs ---
data class EmojiObject(
    val emoji: String
)

data class ExternalFile(
    val url: String
)

data class PageIcon(
    val type: String, // "emoji" or "external"
    val emoji: EmojiObject? = null,
    val external: ExternalFile? = null
)

/**
 * Represents the main request body for creating a new page in Notion.
 */
data class CreatePageRequest(
    val parent: ParentDatabase,
    val properties: TaskPropertiesForCreate,
    val icon: PageIcon? = null
)
