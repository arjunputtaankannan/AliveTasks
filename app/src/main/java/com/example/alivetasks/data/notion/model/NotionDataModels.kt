package com.example.alivetasks.data.notion.model

import com.google.gson.annotations.SerializedName

// --- Generic Notion API Structures ---

/**
 * A generic wrapper for Notion API responses that return a list of objects (e.g., database query results).
 * @param T The type of object in the results list.
 */
data class NotionDatabaseQueryResponse<T>(
    val results: List<T>,
    @SerializedName("next_cursor")
    val nextCursor: String?,
    @SerializedName("has_more")
    val hasMore: Boolean
)

// --- Common Property Types & Sub-structures ---

/**
 * Represents a Notion "title" property.
 * Example: "Goal Name": { "type": "title", "title": [ { "text": { "content": "..." } } ] }
 */
data class NotionTitleProperty(
    val title: List<NotionRichTextEntry> = emptyList()
)

/**
 * Represents a Notion "status" property.
 * Example: "Status": { "type": "status", "status": { "name": "Todo" } }
 */
data class NotionStatusProperty(
    val status: NotionSelectOption?
)

/**
 * Represents a Notion "date" property.
 * Example: "Due Date": { "type": "date", "date": { "start": "2025-04-28" } }
 */
data class NotionDateProperty(
    val date: NotionDateValue?
)

/**
 * Represents a Notion "relation" property.
 * Example: "Goal": { "type": "relation", "relation": [ { "id": "..." } ] }
 */
data class NotionRelationProperty(
    val relation: List<NotionRelationId> = emptyList()
)

/**
 * Represents a single ID within a relation property.
 */
data class NotionRelationId(
    val id: String
)

/**
 * Represents a single rich text entry within a Notion property (e.g., in a title or rich_text field).
 */
data class NotionRichTextEntry(
    val text: NotionTextContent?,
    @SerializedName("plain_text")
    val plainText: String?
)

/**
 * The actual text content part of a rich text entry.
 */
data class NotionTextContent(
    val content: String
)

/**
 * Represents a select option, typically used in "status" or "select" properties.
 */
data class NotionSelectOption(
    val name: String
)

/**
 * Represents the value of a Notion "date" property.
 */
data class NotionDateValue(
    val start: String?,
    val end: String?
)

/**
 * Represents a Notion "rich_text" property.
 */
data class NotionRichTextProperty(
    @SerializedName("rich_text")
    val richText: List<NotionRichTextEntry> = emptyList()
)

/**
 * Represents a Notion "select" property.
 */
data class NotionSelectProperty(
    val select: NotionSelectOption?
)

// --- Goal Specific Data Structures ---

/**
 * Represents a "page" object from your Notion Goals database.
 */
data class NotionGoalPage(
    val id: String,
    @SerializedName("created_time") // Added
    val createdTime: String,      // Added
    @SerializedName("last_edited_time")
    val lastEditedTime: String,
    val properties: NotionGoalProperties
) {
    /**
     * Converts this Notion API Goal object to your application's domain/Room model.
     */
    fun toDomainGoal(): com.example.alivetasks.data.model.Goal {
        return com.example.alivetasks.data.model.Goal(
            id = this.id,
            goalName = this.properties.goalName.title.firstOrNull()?.text?.content ?: "Untitled Goal",
            status = this.properties.status.status?.name ?: "Unknown",
            createdTime = this.createdTime, // Mapped
            lastEditedTime = this.lastEditedTime // Mapped
        )
    }
}

/**
 * Defines the structure of the 'properties' field for a Goal page.
 * Property names must match exactly those in your Notion database (case-sensitive).
 */
data class NotionGoalProperties(
    @SerializedName("Goal Name")
    val goalName: NotionTitleProperty,
    @SerializedName("Status")
    val status: NotionStatusProperty
)

// --- Plan Specific Data Structures ---

/**
 * Represents a "page" object from your Notion Plans database.
 */
data class NotionPlanPage(
    val id: String,
    @SerializedName("created_time") // Added
    val createdTime: String,      // Added
    @SerializedName("last_edited_time")
    val lastEditedTime: String,
    val properties: NotionPlanProperties
) {
    /**
     * Converts this Notion API Plan object to your application's domain/Room model.
     */
    fun toDomainPlan(): com.example.alivetasks.data.model.Plan {
        return com.example.alivetasks.data.model.Plan(
            id = this.id,
            planName = this.properties.planName.title.firstOrNull()?.text?.content ?: "Untitled Plan",
            status = this.properties.status.status?.name ?: "Unknown",
            goalId = this.properties.goalRelation?.relation?.firstOrNull()?.id, // Extract Goal ID
            createdTime = this.createdTime, // Mapped
            lastEditedTime = this.lastEditedTime // Mapped
        )
    }
}

/**
 * Defines the structure of the 'properties' field for a Plan page.
 */
data class NotionPlanProperties(
    @SerializedName("Plan Name")
    val planName: NotionTitleProperty,
    @SerializedName("Status")
    val status: NotionStatusProperty,
    @SerializedName("Deadline")
    val deadline: NotionDateProperty?,
    @SerializedName("Goals") // Assuming the relation property in Notion is named "Goals"
    val goalRelation: NotionRelationProperty? // Added Goal relation property
)

// --- Task Specific Data Structures ---

/**
 * Represents a "page" object from your Notion Tasks database.
 */
data class NotionTaskPage(
    val id: String,
    @SerializedName("created_time") // Added
    val createdTime: String,      // Added
    @SerializedName("last_edited_time")
    val lastEditedTime: String,
    val properties: NotionTaskProperties
) {
    /**
     * Converts this Notion API Task object to your application's domain/Room model.
     */
    fun toDomainTask(): com.example.alivetasks.data.model.Task {
        return com.example.alivetasks.data.model.Task(
            id = this.id,
            taskName = this.properties.taskName.title.firstOrNull()?.text?.content ?: "Untitled Task",
            status = this.properties.status.status?.name ?: "Unknown",
            dueStartDate = this.properties.dueDate?.date?.start, // Mapped to dueStartDate
            dueEndDate = this.properties.dueDate?.date?.end,     // Mapped to dueEndDate
            planId = this.properties.planRelation?.relation?.firstOrNull()?.id, // Extract Plan ID
            createdTime = this.createdTime, // Mapped
            lastEditedTime = this.lastEditedTime,
            taskDescription = this.properties.taskDescription?.richText?.firstOrNull()?.plainText,
            priority = this.properties.priority?.select?.name
        )
    }
}

/**
 * Defines the structure of the 'properties' field for a Task page.
 */
data class NotionTaskProperties(
    @SerializedName("Task Name")
    val taskName: NotionTitleProperty,
    @SerializedName("Status")
    val status: NotionStatusProperty,
    @SerializedName("Due Date") // This name must match the Notion property name
    val dueDate: NotionDateProperty?,
    @SerializedName("Plans")
    val planRelation: NotionRelationProperty?,
    @SerializedName("Task Description")
    val taskDescription: NotionRichTextProperty?,
    @SerializedName("Priority")
    val priority: NotionSelectProperty?
)
