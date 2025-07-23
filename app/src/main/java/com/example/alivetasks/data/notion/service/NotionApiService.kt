package com.example.alivetasks.data.notion.service

import com.example.alivetasks.data.notion.model.NotionDatabaseQueryResponse
import com.example.alivetasks.data.notion.model.NotionGoalPage
import com.example.alivetasks.data.notion.model.NotionPlanPage
import com.example.alivetasks.data.notion.model.NotionTaskPage
import retrofit2.Response
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path

interface NotionApiService {

    companion object {
        const val NOTION_API_VERSION = "2022-06-28"
        const val CONTENT_TYPE_JSON = "application/json"
    }

    @Headers(
        "Content-Type: $CONTENT_TYPE_JSON"
        // Notion-Version can also be added here if it's static for all requests in this interface,
        // or kept per-method if it might vary. Keeping it per-method for now.
    )
    @POST("v1/databases/{databaseId}/query")
    suspend fun queryGoalsDatabase(
        @Path("databaseId") databaseId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION
        // @Body queryBody: YourQueryBodyClass // Optional: for sending filters or sort orders
    ): Response<NotionDatabaseQueryResponse<NotionGoalPage>>

    @Headers(
        "Content-Type: $CONTENT_TYPE_JSON"
    )
    @POST("v1/databases/{databaseId}/query")
    suspend fun queryPlansDatabase(
        @Path("databaseId") databaseId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION
        // @Body queryBody: YourQueryBodyClass
    ): Response<NotionDatabaseQueryResponse<NotionPlanPage>>

    @Headers(
        "Content-Type: $CONTENT_TYPE_JSON"
    )
    @POST("v1/databases/{databaseId}/query")
    suspend fun queryTasksDatabase(
        @Path("databaseId") databaseId: String,
        @Header("Authorization") authToken: String,
        @Header("Notion-Version") notionVersion: String = NOTION_API_VERSION
        // @Body queryBody: YourQueryBodyClass
    ): Response<NotionDatabaseQueryResponse<NotionTaskPage>>

    // Future methods for creating/updating pages can be added here, e.g.:
    // @Headers("Content-Type: $CONTENT_TYPE_JSON")
    // @POST("v1/pages")
    // suspend fun createPageInDatabase(@Body createPageRequest: CreatePageRequest): Response<NotionPage>
    //
    // @Headers("Content-Type: $CONTENT_TYPE_JSON")
    // @PATCH("v1/pages/{pageId}")
    // suspend fun updatePageProperties(@Path("pageId") pageId: String, @Body updatePropertiesRequest: UpdatePagePropertiesRequest): Response<NotionPage>
}