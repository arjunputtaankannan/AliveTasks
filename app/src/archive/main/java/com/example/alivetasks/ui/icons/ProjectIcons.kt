package com.example.alivetasks.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

data class ProjectIconOption(
    val id: String,
    val label: String,
    val icon: ImageVector
)

object ProjectIcons {
    val ALL: List<ProjectIconOption> by lazy {
        listOf(
            ProjectIconOption("folder", "Folder", ModernIcons.RoundedFolder),
            ProjectIconOption("zap", "Code & Dev", ModernIcons.Zap),
            ProjectIconOption("flame", "Fitness & Health", ModernIcons.RoundedFlame),
            ProjectIconOption("target", "Goals & Focus", ModernIcons.FocusTarget),
            ProjectIconOption("sparkle", "Design & Creative", ModernIcons.Sparkle),
            ProjectIconOption("note", "Docs & Notes", ModernIcons.RoundedNote),
            ProjectIconOption("pen", "Writing & Blog", ModernIcons.PenNib),
            ProjectIconOption("calendar", "Events & Travel", ModernIcons.RoundedCalendar),
            ProjectIconOption("lock", "Private & Vault", ModernIcons.Lock),
            ProjectIconOption("tasks", "Tasks & Ops", ModernIcons.RoundedTasks),
            ProjectIconOption("asterisk", "Sprint & Work", ModernIcons.Asterisk)
        )
    }

    fun getIcon(iconName: String?, projectName: String? = null, description: String? = null): ImageVector {
        if (!iconName.isNullOrBlank()) {
            val match = ALL.find { it.id.equals(iconName, ignoreCase = true) }
            if (match != null) return match.icon
        }

        // Smart auto-detection based on project name and description!
        val text = "${projectName.orEmpty()} ${description.orEmpty()}".lowercase()
        return when {
            text.contains("fit") || text.contains("run") || text.contains("gym") || 
            text.contains("workout") || text.contains("health") || text.contains("diet") || 
            text.contains("train") -> ModernIcons.RoundedFlame

            text.contains("code") || text.contains("dev") || text.contains("app") || 
            text.contains("mobile") || text.contains("tech") || text.contains("bug") || 
            text.contains("software") || text.contains("backend") || text.contains("frontend") -> ModernIcons.Zap

            text.contains("design") || text.contains("ui") || text.contains("ux") || 
            text.contains("art") || text.contains("style") || text.contains("brand") || 
            text.contains("creative") -> ModernIcons.Sparkle

            text.contains("goal") || text.contains("target") || text.contains("milestone") || 
            text.contains("aim") || text.contains("focus") || text.contains("mission") -> ModernIcons.FocusTarget

            text.contains("write") || text.contains("book") || text.contains("blog") || 
            text.contains("draft") || text.contains("essay") || text.contains("author") -> ModernIcons.PenNib

            text.contains("trip") || text.contains("travel") || text.contains("tour") || 
            text.contains("event") || text.contains("vacation") || text.contains("flight") -> ModernIcons.RoundedCalendar

            text.contains("finance") || text.contains("money") || text.contains("budget") || 
            text.contains("private") || text.contains("vault") || text.contains("secret") || 
            text.contains("crypto") || text.contains("bank") -> ModernIcons.Lock

            text.contains("note") || text.contains("doc") || text.contains("wiki") || 
            text.contains("spec") || text.contains("research") -> ModernIcons.RoundedNote

            text.contains("sprint") || text.contains("work") || text.contains("office") || 
            text.contains("meeting") -> ModernIcons.Asterisk

            text.contains("task") || text.contains("todo") || text.contains("ops") || 
            text.contains("checklist") -> ModernIcons.RoundedTasks

            else -> ModernIcons.RoundedFolder
        }
    }
}
