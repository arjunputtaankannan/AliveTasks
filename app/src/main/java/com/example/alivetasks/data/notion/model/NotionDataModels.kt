package com.example.alivetasks.data.notion.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Plan
import com.example.alivetasks.data.model.Task
import com.google.gson.annotations.SerializedName


data class NotionDatabaseQueryResponse<T>(
    val results: List<T>,
    @SerializedName("next_cursor")
    val nextCursor: String?,
    @SerializedName("has_more")
    val hasMore: Boolean
)


data class NotionTitleProperty(
    val title: List<NotionRichTextEntry> = emptyList()
)

data class NotionStatusProperty(
    val status: NotionSelectOption?
)

data class NotionDateProperty(
    val date: NotionDateValue?
)

data class NotionRelationProperty(
    val relation: List<NotionRelationId> = emptyList()
)

data class NotionRelationId(
    val id: String
)

data class NotionRichTextEntry(
    val text: NotionTextContent?,
    @SerializedName("plain_text")
    val plainText: String?
)

data class NotionTextContent(
    val content: String
)

data class NotionSelectOption(
    val name: String
)

data class NotionDateValue(
    val start: String?,
    val end: String?
)

data class NotionRichTextProperty(
    @SerializedName("rich_text")
    val richText: List<NotionRichTextEntry> = emptyList()
)

data class NotionSelectProperty(
    val select: NotionSelectOption?
)


data class NotionGoalPage(
    val id: String,
    @SerializedName("created_time")
    val createdTime: String,
    @SerializedName("last_edited_time")
    val lastEditedTime: String,
    val properties: NotionGoalProperties
) {
    fun toDomainGoal(): Goal {
        return Goal(
            id = this.id,
            goalName = this.properties.goalName.title.firstOrNull()?.text?.content ?: "Untitled Goal",
            status = this.properties.status.status?.name ?: "Unknown",
            createdTime = this.createdTime,
            lastEditedTime = this.lastEditedTime
        )
    }
}

data class NotionGoalProperties(
    @SerializedName("Goal Name")
    val goalName: NotionTitleProperty,
    @SerializedName("Status")
    val status: NotionStatusProperty
)


data class NotionPlanPage(
    val id: String,
    @SerializedName("created_time")
    val createdTime: String,
    @SerializedName("last_edited_time")
    val lastEditedTime: String,
    val properties: NotionPlanProperties
) {
    fun toDomainPlan(): Plan {
        return Plan(
            id = this.id,
            planName = this.properties.planName.title.firstOrNull()?.text?.content ?: "Untitled Plan",
            status = this.properties.status.status?.name ?: "Unknown",
            goalId = this.properties.goalRelation?.relation?.firstOrNull()?.id,
            createdTime = this.createdTime,
            lastEditedTime = this.lastEditedTime
        )
    }
}

data class NotionPlanProperties(
    @SerializedName("Plan Name")
    val planName: NotionTitleProperty,
    @SerializedName("Status")
    val status: NotionStatusProperty,
    @SerializedName("Deadline")
    val deadline: NotionDateProperty?,
    @SerializedName("Goals")
    val goalRelation: NotionRelationProperty?
)


data class NotionTaskPage(
    val id: String,
    @SerializedName("created_time")
    val createdTime: String,
    @SerializedName("last_edited_time")
    val lastEditedTime: String,
    val properties: NotionTaskProperties
) {
    fun toDomainTask(): Task {
        return Task(
            id = this.id,
            taskName = this.properties.taskName.title.firstOrNull()?.text?.content ?: "Untitled Task",
            status = this.properties.status.status?.name ?: "Unknown",
            dueStartDate = this.properties.dueDate?.date?.start,
            dueEndDate = this.properties.dueDate?.date?.end,
            planId = this.properties.planRelation?.relation?.firstOrNull()?.id,
            createdTime = this.createdTime,
            lastEditedTime = this.lastEditedTime,
            taskDescription = this.properties.taskDescription?.richText?.firstOrNull()?.plainText,
            priority = this.properties.priority?.select?.name
        )
    }
}

data class NotionTaskProperties(
    @SerializedName("Task Name")
    val taskName: NotionTitleProperty,
    @SerializedName("Status")
    val status: NotionStatusProperty,
    @SerializedName("Due Date")
    val dueDate: NotionDateProperty?,
    @SerializedName("Plans")
    val planRelation: NotionRelationProperty?,
    @SerializedName("Task Description")
    val taskDescription: NotionRichTextProperty?,
    @SerializedName("Priority")
    val priority: NotionSelectProperty?
)

data class PlanWithGoalName(
    @Embedded
    val plan: Plan,

    @ColumnInfo(name = "goalName")
    val goalName: String?
)

data class TaskWithRelatedNames(
    @Embedded
    val task: Task,

    @ColumnInfo(name = "planName")
    val planName: String?,

    @ColumnInfo(name = "goalName")
    val goalName: String?
)