package com.example.alivetasks.data.notion.service

import com.example.alivetasks.data.notion.model.NotionDatabaseQueryResponse
import com.example.alivetasks.data.notion.model.NotionGoalPage
import com.example.alivetasks.data.notion.model.NotionPlanPage
import com.example.alivetasks.data.notion.model.NotionTaskPage
import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

data class TimestampFilterDetails(
    @SerializedName("after")
    val after: String? = null,
    @SerializedName("on_or_after")
    val onOrAfter: String? = null
)

sealed class NotionFilterType

data class PropertyFilter(
    val property: String
) : NotionFilterType()

data class TimestampPageFilter(
    val timestamp: String,
    @SerializedName("last_edited_time")
    val lastEditedTimeCondition: TimestampFilterDetails? = null,
    @SerializedName("created_time")
    val createdTimeCondition: TimestampFilterDetails? = null
) : NotionFilterType()

data class NotionDatabaseQueryBody(
    val filter: NotionFilterType? = null,
)


data class NotionDatabaseTitle(
    val type: String,
    val text: TextData?,
    @SerializedName("plain_text")
    val plainText: String
)

data class NotionDatabaseListItem( // This class is used for results in NotionSearchResponse as well
    val id: String,
    val title: List<NotionDatabaseTitle> // Notion search results for databases have this structure
)

// Original response for GET /v1/databases - kept for reference if needed elsewhere or for NotionRepository mapping target
data class NotionDatabasesListResponse(
    val results: List<NotionDatabaseListItem>,
    @SerializedName("next_cursor")
    val nextCursor: String?,
    @SerializedName("has_more")
    val hasMore: Boolean
)

// --- Data classes for POST /v1/search ---
data class SearchFilter(
    val value: String,     // e.g., "database"
    val property: String // e.g., "object"
)

data class NotionSearchRequestBody(
    val query: String? = null,
    val filter: SearchFilter,
    @SerializedName("page_size")
    val pageSize: Int? = null,
    @SerializedName("start_cursor")
    val startCursor: String? = null
)

data class NotionSearchResponse(
    val results: List<NotionDatabaseListItem>, // Assuming GSON maps database objects from search to this
    @SerializedName("next_cursor")
    val nextCursor: String?,
    @SerializedName("has_more")
    val hasMore: Boolean,
    val type: String, // "list"
    @SerializedName("object") // The search response itself has an "object": "list" field
    val responseObject: String // Should be "list"
)
// --- End of data classes for POST /v1/search ---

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
        @Body body: NotionDatabaseQueryBody
    ): Response<NotionDatabaseQueryResponse<NotionGoalPage>>

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @POST("v1/databases/{databaseId}/query")
    suspend fun queryPlansDatabase(
        @Path("databaseId") databaseId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: NotionDatabaseQueryBody
    ): Response<NotionDatabaseQueryResponse<NotionPlanPage>>

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @POST("v1/databases/{databaseId}/query")
    suspend fun queryTasksDatabase(
        @Path("databaseId") databaseId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: NotionDatabaseQueryBody
    ): Response<NotionDatabaseQueryResponse<NotionTaskPage>>

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @PATCH("v1/pages/{pageId}")
    suspend fun updateTaskPageProperties(
        @Path("pageId") pageId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: GeneralPagePropertiesUpdateRequest
    ): Response<NotionTaskPage>

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @POST("v1/pages")
    suspend fun createTaskPage(
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: CreatePageRequest
    ): Response<NotionTaskPage>

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @PATCH("v1/pages/{pageId}")
    suspend fun archivePage(
        @Path("pageId") pageId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: ArchivePageRequest
    ): Response<Unit>

    @Headers("Content-Type: $CONTENT_TYPE_JSON")
    @POST("v1/search")
    suspend fun searchForDatabases(
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION,
        @Body body: NotionSearchRequestBody
    ): Response<NotionSearchResponse>
}

data class ArchivePageRequest(
    val archived: Boolean = true
)

data class SelectOptionUpdate(
    val name: String
)

data class SelectPropertyUpdate(
    val status: SelectOptionUpdate? = null,
    val select: SelectOptionUpdate? = null
)

data class TaskStatusUpdatePayload(
    @SerializedName("Status")
    val status: SelectPropertyUpdate
)

data class RichTextProperty(
    @SerializedName("rich_text")
    val richText: List<RichTextObject>
)

data class TaskGeneralUpdatePayload(
    @SerializedName("Task Name")
    val name: TitleProperty? = null,
    @SerializedName("Task Description")
    val description: RichTextProperty? = null,
    @SerializedName("Due Date")
    val startDate: DateProperty? = null,
    @SerializedName("Plans")
    val plan: RelationProperty? = null,
    @SerializedName("Status")
    val status: SelectPropertyUpdate? = null,
    @SerializedName("Priority")
    val priority: SelectPropertyUpdate? = null
)

data class GeneralPagePropertiesUpdateRequest(
    val properties: TaskGeneralUpdatePayload
)


data class TextData(
    val content: String,
    val link: String? = null
)

data class RichTextObject(
    val type: String = "text",
    val text: TextData
)

data class TitleProperty(
    val title: List<RichTextObject>
)

data class DateDetails(
    val start: String,
    val end: String? = null,
    @SerializedName("time_zone") val timeZone: String? = null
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

data class TaskPropertiesForCreate(
    @SerializedName("Task Name")
    val name: TitleProperty,
    @SerializedName("Task Description")
    val description: RichTextProperty? = null,
    @SerializedName("Due Date")
    val startDate: DateProperty?,
    @SerializedName("Plans")
    val plan: RelationProperty? = null,
    @SerializedName("Status")
    val status: SelectPropertyUpdate,
    @SerializedName("Priority")
    val priority: SelectPropertyUpdate? = null
)

data class ParentDatabase(
    @SerializedName("database_id")
    val databaseId: String
)

data class EmojiObject(
    val emoji: String
)

data class ExternalFile(
    val url: String
)

data class PageIcon(
    val type: String,
    val emoji: EmojiObject? = null,
    val external: ExternalFile? = null
)

data class CreatePageRequest(
    val parent: ParentDatabase,
    val properties: TaskPropertiesForCreate,
    val icon: PageIcon? = null
)
