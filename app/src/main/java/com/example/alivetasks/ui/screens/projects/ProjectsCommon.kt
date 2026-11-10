package com.example.alivetasks.ui.screens.projects

import androidx.compose.ui.graphics.vector.ImageVector

enum class ProjectFilterType {
    ALL,
    ACTIVE,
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
