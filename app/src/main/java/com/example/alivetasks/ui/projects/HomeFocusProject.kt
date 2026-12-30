package com.example.alivetasks.ui.projects

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectWithStats
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.TaskViewMenuOption

internal val LocalHomeFocusProject = compositionLocalOf<HomeFocusProjectState?> { null }

internal class HomeFocusProjectState(private val prefs: SharedPreferences) {
    var id by mutableStateOf(prefs.getString(Key, null))
        private set

    fun refresh() {
        id = prefs.getString(Key, null)
    }

    fun toggle(projectId: String) {
        val selected = projectId.takeUnless { it == id }
        prefs.edit().putString(Key, selected).apply()
        refresh()
    }

    companion object {
        const val Key = "home_focus_project_id"
    }
}

@Composable
internal fun rememberHomeFocusProject(): HomeFocusProjectState {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("alive_tasks_settings", Context.MODE_PRIVATE) }
    val state = remember(prefs) { HomeFocusProjectState(prefs) }
    DisposableEffect(prefs, state) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == HomeFocusProjectState.Key) state.refresh()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        state.refresh()
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

@Composable
internal fun HomeFocusProjectMenuOption(project: Project, dismiss: () -> Unit) {
    val focus = LocalHomeFocusProject.current ?: return
    val selected = focus.id == project.id
    if (project.archivedAt == null || selected) {
        TaskViewMenuOption(
            if (selected) "Clear Focus project" else "Set as Focus project",
            icon = if (selected) ModernIcons.CircledClose else ModernIcons.Project
        ) {
            focus.toggle(project.id)
            dismiss()
        }
    }
}

@Composable
internal fun HomeFocusProjectCard(entry: ProjectWithStats, vm: MainViewModel, open: () -> Unit) {
    val project = entry.project
    val allMilestones by vm.projectMilestones.collectAsStateWithLifecycle()
    val milestones = remember(allMilestones, project.id) { allMilestones.filter { it.projectId == project.id } }
    val next = milestones.filter { it.completedAt == null }.minByOrNull { it.position }
    val showTasks = entry.totalTasks > 0
    val total = if (showTasks) entry.totalTasks else milestones.size
    val done = if (showTasks) entry.completedTasks else milestones.count { it.completedAt != null }
    val radius = HomeControlRadius
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp)
            .clip(RoundedCornerShape(radius))
            .dayHomeGlass(radius, Tile, balanceReflection = true)
            .appHapticClickable(role = Role.Button, onClickLabel = "Open Focus project", onClick = open)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Caption("FOCUS PROJECT")
            if (total > 0) Caption("$done/$total ${if (showTasks) "tasks" else "milestones"}")
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RecordIcon(project.emoji, ModernIcons.Project, project.colorHex)
            Text(project.name, Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily,
                fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            ListLinkArrow(Muted)
        }
        next?.let { BodyCaption("Next milestone · ${it.title}") }
        if (total > 0) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))) {
                Meter(done, total, track = Ink.copy(alpha = .16f))
            }
        }
    }
}
