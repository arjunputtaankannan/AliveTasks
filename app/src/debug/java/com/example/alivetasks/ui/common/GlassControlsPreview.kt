package com.example.alivetasks.ui.common

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.projects.ProjectAddActions
import com.example.alivetasks.ui.projects.ProjectMilestoneTrail
import com.example.alivetasks.ui.theme.AppAppearance
import com.example.alivetasks.ui.theme.GlassBackground
import com.example.alivetasks.ui.theme.LocalAppAppearance

// Compare the actual controls in every preset without changing the device's saved appearance.
@Preview(widthDp = 390, heightDp = 760)
@Composable
fun GlassControlsPreview() {
    MaterialTheme {
        Column(Modifier.fillMaxWidth().safeDrawingPadding().verticalScroll(rememberScrollState())) {
            GlassBackground.entries.forEach { preset ->
                GlassAppearance(
                    enabled = true, background = preset, wallpaper = null, wallpaperSelected = false,
                    finish = 1f, opacity = 1f, overlayFinish = 1f, overlayOpacity = .67f
                ) {
                    Row(
                        Modifier.fillMaxWidth().dayHomeBackground().padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(preset.label, Modifier.weight(1f), color = Ink, fontSize = 13.sp)
                        FActionButton("Save", Modifier.width(74.dp)) {}
                        Spacer(Modifier.width(6.dp))
                        FActionButton("Cancel", Modifier.width(74.dp), primary = false) {}
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { TaskCheckboxMark(true) }
                        HapticIconButton(onClick = {}) { CaptureToolbarIcon(ModernIcons.RoundedCalendar, "Schedule", true) }
                        HapticIconButton(onClick = {}) { CaptureToolbarIcon(ModernIcons.Bell, "Reminder", false) }
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 390)
@Composable
fun GlassProgressPreview() {
    MaterialTheme {
        Column(Modifier.fillMaxWidth().safeDrawingPadding().verticalScroll(rememberScrollState())) {
            for (preset in listOf(GlassBackground.OCEAN, GlassBackground.SEA_GLASS)) {
                GlassAppearance(
                    enabled = true, background = preset, wallpaper = null, wallpaperSelected = false,
                    finish = 1f, opacity = 1f, overlayFinish = 1f, overlayOpacity = .67f
                ) {
                    Column(Modifier.fillMaxWidth().dayHomeBackground().padding(horizontal = 24.dp, vertical = 12.dp)) {
                        DetailCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                CompletionProgressRing("Early", 1, 4)
                                CompletionProgressRing("Half", 2, 4)
                                CompletionProgressRing("Done", 4, 4)
                            }
                        }
                        ProjectAddActions({}, {}, {})
                        Box(Modifier.width(268.dp)) { ProjectAddActions({}, {}, {}) }
                        Spacer(Modifier.height(12.dp))
                        val primary = if (preset.dark) "#78E8AE" else "#5844AA"
                        CompositionLocalProvider(LocalAppAppearance provides AppAppearance(primaryHex = primary)) {
                            ProjectMilestoneTrail(
                                milestones = listOf(
                                    ProjectMilestone(projectId = "preview", title = "Plan", completedAt = 1L),
                                    ProjectMilestone(projectId = "preview", title = "Build")
                                ),
                                enabled = true, openFull = {}, toggle = {}
                            )
                        }
                    }
                }
            }
        }
    }
}
