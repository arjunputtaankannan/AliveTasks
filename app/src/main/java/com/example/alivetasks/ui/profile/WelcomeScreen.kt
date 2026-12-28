package com.example.alivetasks.ui.profile

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private enum class WelcomeFeature(
    val headline: String, val description: String, val previewTitle: String, val icon: ImageVector, val tint: Color
) {
    Plan("Give your day\none clear priority.", "Pick today’s essential task and give it a focus session.",
        "Today’s plan", ModernIcons.RoundedCalendar, Color(0xFFF5CB78)),
    Habits("Build habits\nthat stick.", "Check in on daily rituals and see how your streaks grow.",
        "This week’s rituals", ModernIcons.RoundedRepeat, Color(0xFF9BDFC5)),
    Projects("Keep the whole\nproject in view.", "Link tasks and notes to a project, then follow its milestones.",
        "Weekend reset", ModernIcons.RoundedFolder, Color(0xFFB7C7FF)),
    Secrets("Keep the private\nstuff private.", "Keep passwords and other sensitive details in a locked vault on your device.",
        "Alive Secrets", ModernIcons.Lock, Color(0xFFF0BCCD))
}

private val PreviewBackground = Color(0xFF17293D)
private val PreviewText = Color(0xFFF3F6FC)
private val PreviewMuted = Color(0xFFB7C3D1)

@Composable
internal fun WelcomeScreen(getStarted: () -> Unit) {
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState { WelcomeFeature.entries.size }
    val currentFeature = WelcomeFeature.entries[pager.currentPage]
    val backgroundTint by animateColorAsState(currentFeature.tint.copy(alpha = .14f), label = "Welcome tint")
    Box(Modifier.fillMaxSize().background(Paper).background(Brush.verticalGradient(listOf(backgroundTint, Paper, Paper))),
        contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize().safeDrawingPadding()
            .padding(horizontal = 26.dp, vertical = 12.dp)) {
            Row(Modifier.heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(PreviewBackground),
                    contentAlignment = Alignment.Center) {
                    Icon(ModernIcons.RoundedTasks, null, tint = PreviewText, modifier = Modifier.size(20.dp))
                }
                Text("AliveTasks", color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
            }

            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(top = 14.dp, bottom = 8.dp)) {
                HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) { index ->
                    val feature = WelcomeFeature.entries[index]
                    val offset = (pager.currentPage - index + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                    Column(Modifier.fillMaxWidth().graphicsLayer { alpha = 1f - offset * .35f },
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(feature.headline, Modifier.semantics { heading() }, color = Ink, fontFamily = ManropeFamily,
                            fontWeight = FontWeight.SemiBold, fontSize = 38.sp, lineHeight = 39.sp, letterSpacing = (-1.5).sp)
                        Text(feature.description, color = Muted, fontFamily = ManropeFamily, fontSize = 15.sp, lineHeight = 20.sp)
                        WelcomePreview(feature)
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                WelcomeFeature.entries.forEachIndexed { index, feature ->
                    val selectedPage = index == pager.currentPage
                    val width by animateDpAsState(if (selectedPage) 24.dp else 7.dp, label = "Page indicator")
                    Box(Modifier.size(48.dp).clip(CircleShape).semantics { selected = selectedPage }
                        .appHapticClickable(role = Role.Button, onClickLabel = feature.previewTitle) {
                            scope.launch { pager.animateScrollToPage(index) }
                        }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(width, 7.dp).background(if (selectedPage) Ink else FBorder, CircleShape))
                    }
                }
            }
            Box(
                Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(HomeControlRadius))
                    .background(ActionFill).appHapticClickable(role = Role.Button, onClick = getStarted),
                contentAlignment = Alignment.Center
            ) {
                Text("Get started", color = ActionLabel, fontFamily = ManropeFamily,
                    fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Icon(ModernIcons.ChevronRight, null, Modifier.align(Alignment.CenterEnd).padding(end = 16.dp).size(19.dp),
                    tint = ActionLabel)
            }
            Spacer(Modifier.height(8.dp))
            BodyCaption("No account needed", Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun WelcomePreview(feature: WelcomeFeature) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(Brush.linearGradient(listOf(PreviewBackground, Color(0xFF223C55))))
        .padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(feature.icon, null, Modifier.size(17.dp), tint = feature.tint)
            Text(feature.previewTitle, color = PreviewText, fontFamily = ManropeFamily, fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold)
        }
        when (feature) {
            WelcomeFeature.Plan -> {
                PreviewRow(ModernIcons.Flag, "Sketch the first idea", "Today’s essential", feature.tint)
                PreviewRow(ModernIcons.FocusTarget, "Focus session", "25 min · One task", feature.tint)
            }
            WelcomeFeature.Habits -> {
                PreviewRow(ModernIcons.RoundedRepeat, "Read for 10 minutes", "5-day streak", feature.tint) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(7) { index ->
                            Box(Modifier.size(6.dp).background(
                                if (index < 5) feature.tint else PreviewText.copy(alpha = .24f), CircleShape))
                        }
                    }
                }
                PreviewRow(ModernIcons.RoundedQuote, "Daily quote", "A moment to reflect", feature.tint)
            }
            WelcomeFeature.Projects -> {
                PreviewRow(ModernIcons.RoundedTasks, "Sort the spare room", "Next milestone · Saturday", feature.tint)
                PreviewRow(ModernIcons.RoundedNote, "Donation checklist", "Linked note", feature.tint)
            }
            WelcomeFeature.Secrets -> {
                PreviewRow(ModernIcons.RoundedPair, "Wi-Fi password", "••••••••", feature.tint)
                PreviewRow(ModernIcons.Lock, "Vault locked", "Stored on this device", feature.tint)
            }
        }
    }
}

@Composable
private fun PreviewRow(icon: ImageVector, title: String, detail: String, tint: Color,
    trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha = .08f), RoundedCornerShape(14.dp))
        .padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(Modifier.size(34.dp).background(tint.copy(alpha = .14f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(17.dp), tint = tint)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = PreviewText, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
                fontSize = 13.sp, lineHeight = 16.sp)
            Text(detail, color = PreviewMuted, fontFamily = ManropeFamily, fontSize = 11.sp, lineHeight = 14.sp)
        }
        trailing?.invoke()
    }
}
