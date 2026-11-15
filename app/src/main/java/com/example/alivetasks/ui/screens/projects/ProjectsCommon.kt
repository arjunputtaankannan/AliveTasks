package com.example.alivetasks.ui.screens.projects

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.UiConstants
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class ProjectFilterType {
    ALL,
    ACTIVE,
    ON_TRACK,
    AT_RISK,
    COMPLETED,
    SCHEDULED,
    NOTES
}

data class ProjectCapsuleItem(
    val id: String,
    val title: String,
    val count: Int,
    val subLabel: String,
    val icon: ImageVector,
    val type: ProjectFilterType
)

enum class ProjectStatus(val id: String, val displayName: String, val colorLong: Long) {
    NOT_STARTED("NOT_STARTED", "Not Started", 0xFF94A3B8),
    IN_PROGRESS("IN_PROGRESS", "In Progress", 0xFF3B82F6),
    ON_HOLD("ON_HOLD", "On Hold", 0xFFF59E0B),
    DONE("DONE", "Done", 0xFF10B981)
}

enum class ProjectHealth(val label: String) {
    BEHIND("Behind"),
    AT_RISK("At Risk"),
    ON_TRACK("On Track"),
    PAUSED("Paused"),
    COMPLETED("Completed")
}

enum class ProjectSortOption(val displayName: String) {
    NEAREST_DEADLINE("Nearest Deadline"),
    HEALTH_AT_RISK_FIRST("At Risk First"),
    PROGRESS_DESC("Progress (High ➔ Low)"),
    PROGRESS_ASC("Progress (Low ➔ High)"),
    NAME_AZ("Alphabetical (A-Z)")
}

enum class ProjectGroupOption(val displayName: String) {
    TIMELINE("Timeline / Due Date"),
    HEALTH("Health Status"),
    STATUS("Project Status"),
    PRIORITY("Priority Level"),
    NONE("None (Flat List)")
}

enum class ProjectViewMode {
    LIST,
    GRID,
    BOARD
}

enum class ProjectBoardStage(val title: String, val colorLong: Long) {
    PLANNING("Idea & Planning", 0xFF3B82F6),
    IN_PROGRESS("In Progress", 0xFFF59E0B),
    REVIEW("Review & At Risk", 0xFFEF4444),
    COMPLETED("Done", 0xFF10B981)
}

object ProjectProductivityHelper {

    data class Metrics(
        val progress: Float,
        val elapsed: Float,
        val daysLeft: Long?,
        val daysBehind: Int?
    )

    fun metrics(
        projectWithStats: ProjectWithStats,
        todayDateStr: String,
        milestoneCount: Int = 0,
        completedMilestoneCount: Int = 0
    ): Metrics {
        val total = projectWithStats.totalTasks
        val progress = when {
            total > 0 -> projectWithStats.completedTasks.toFloat() / total
            milestoneCount > 0 -> completedMilestoneCount.toFloat() / milestoneCount
            else -> 0f
        }
        val elapsed = runCatching {
            val start = LocalDate.parse(projectWithStats.project.startDate)
            val end = LocalDate.parse(projectWithStats.project.endDate)
            val today = LocalDate.parse(todayDateStr)
            val span = ChronoUnit.DAYS.between(start, end)
            if (span <= 0) 1f else (ChronoUnit.DAYS.between(start, today).toFloat() / span).coerceIn(0f, 1f)
        }.getOrDefault(0f)
        val daysLeft = runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(todayDateStr), LocalDate.parse(projectWithStats.project.endDate))
        }.getOrNull()
        val behind = ((elapsed - progress) * 100).toInt().takeIf { it > 10 }
        return Metrics(progress, elapsed, daysLeft, behind)
    }

    fun computeHealth(
        projectWithStats: ProjectWithStats,
        projectTasks: List<TaskWithRelatedNames>,
        todayDateStr: String,
        milestoneCount: Int = 0,
        completedMilestoneCount: Int = 0
    ): ProjectHealth {
        val total = projectWithStats.totalTasks
        val completed = projectWithStats.completedTasks
        val project = projectWithStats.project

        if (project.status.equals("DONE", ignoreCase = true) ||
            (milestoneCount > 0 && completedMilestoneCount == milestoneCount)) {
            return ProjectHealth.COMPLETED
        }
        if (project.status.equals("ON_HOLD", ignoreCase = true)) return ProjectHealth.PAUSED

        val hasOverdueTask = projectTasks.any {
            it.task.status != UiConstants.TaskStatus.DONE &&
            (it.task.dueEndDate ?: it.task.dueStartDate)?.let { due -> due < todayDateStr } == true
        }

        val metrics = metrics(projectWithStats, todayDateStr, milestoneCount, completedMilestoneCount)
        // Any overdue task or a lead greater than ten percentage points puts the goal behind.
        if (hasOverdueTask || metrics.daysBehind != null) return ProjectHealth.BEHIND

        if ((metrics.daysLeft != null && metrics.daysLeft in 0..7 && metrics.progress < .70f) ||
            metrics.elapsed > metrics.progress) {
            return ProjectHealth.AT_RISK
        }

        return ProjectHealth.ON_TRACK
    }

    fun computeEffectivePriority(projectTasks: List<TaskWithRelatedNames>, projectPriority: String? = null): String {
        if (!projectPriority.isNullOrBlank()) {
            return when {
                projectPriority.equals("High", ignoreCase = true) -> UiConstants.Priority.HIGH
                projectPriority.equals("Low", ignoreCase = true) -> UiConstants.Priority.LOW
                else -> UiConstants.Priority.MEDIUM
            }
        }
        return when {
            projectTasks.any { it.task.priority.equals(UiConstants.Priority.HIGH, ignoreCase = true) } -> UiConstants.Priority.HIGH
            projectTasks.any { it.task.priority.equals(UiConstants.Priority.MEDIUM, ignoreCase = true) } -> UiConstants.Priority.MEDIUM
            else -> UiConstants.Priority.LOW
        }
    }

    fun computeBoardStage(
        projectWithStats: ProjectWithStats,
        health: ProjectHealth
    ): ProjectBoardStage {
        return when {
            health == ProjectHealth.COMPLETED -> ProjectBoardStage.COMPLETED
            health == ProjectHealth.AT_RISK || health == ProjectHealth.BEHIND -> ProjectBoardStage.REVIEW
            health == ProjectHealth.PAUSED -> ProjectBoardStage.PLANNING
            projectWithStats.completedTasks > 0 || (projectWithStats.totalTasks > 0 && !projectWithStats.project.startDate.isNullOrBlank()) -> ProjectBoardStage.IN_PROGRESS
            else -> ProjectBoardStage.PLANNING
        }
    }

    fun formatRelativeTargetDate(endDateStr: String?, today: LocalDate): String? {
        if (endDateStr.isNullOrBlank()) return null
        return try {
            val target = LocalDate.parse(endDateStr)
            val diff = ChronoUnit.DAYS.between(today, target)
            when {
                diff < -1 -> "${-diff}d Overdue"
                diff == -1L -> "Yesterday"
                diff == 0L -> "Due Today"
                diff == 1L -> "Tomorrow"
                diff in 2..7 -> "${diff}d left"
                else -> {
                    val month = target.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
                    "$month ${target.dayOfMonth}"
                }
            }
        } catch (_: Exception) {
            endDateStr
        }
    }
}
