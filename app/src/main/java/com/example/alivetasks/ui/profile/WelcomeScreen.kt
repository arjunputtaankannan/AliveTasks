package com.example.alivetasks.ui.profile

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
import androidx.compose.ui.graphics.graphicsLayer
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

internal enum class WelcomeFeature(val headline: String, val description: String, val previewTitle: String) {
    Plan("One clear priority", "Pick today’s essential task and give it a focus session.", "Day thread"),
    Reminders("A reminder that fits", "Choose a notification, an alarm, or a call-style reminder.", "Reminders"),
    Glass("Make it feel like yours", "Try the Glass theme with a built-in background or use your own photo as wallpaper.", "Glass theme"),
    Habits("Build a daily rhythm", "Check in from your week. See streaks, calendar history, and trends for each ritual, plus a heatmap of your overall activity.", "Rituals"),
    Projects("See the whole project", "Keep tasks, notes, and milestones together.", "Projects"),
    Notes("Keep the details handy", "Save checklists and notes, then link them to your work.", "Notes"),
    Quotes("Keep lines worth saving", "Save quotes on their own or organize them by book.", "Quotes and books"),
    QuickAdd("Capture it in a tap", "Add tasks, notes, books, and more from Home, or search for something you already saved.", "Quick Add"),
    Secrets("Keep private details safe", "Keep passwords and other sensitive details in a locked vault on your device.", "Alive Secrets")
}

@Composable
internal fun WelcomeScreen(getStarted: () -> Unit) {
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState { WelcomeFeature.entries.size }
    Box(Modifier.fillMaxSize().dayHomeBackground(),
        contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize().safeDrawingPadding()
            .padding(start = 26.dp, end = 26.dp, top = 12.dp, bottom = 24.dp)) {
            Row(Modifier.heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(ActionFill),
                    contentAlignment = Alignment.Center) {
                    Icon(ModernIcons.RoundedTasks, null, tint = ActionLabel, modifier = Modifier.size(20.dp))
                }
                Text("AliveTasks", color = Ink, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
            }

            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(top = 14.dp, bottom = 8.dp)) {
                HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) { index ->
                    val feature = WelcomeFeature.entries[index]
                    val offset = (pager.currentPage - index + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                    Column(Modifier.fillMaxWidth().graphicsLayer { alpha = 1f - offset * .35f },
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(feature.headline, Modifier.semantics { heading() }, color = Ink, fontFamily = PrimaryFontFamily,
                            fontWeight = FontWeight.SemiBold, fontSize = 38.sp, lineHeight = 39.sp, letterSpacing = (-1.5).sp)
                        Text(feature.description, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 15.sp, lineHeight = 20.sp)
                        WelcomePreview(feature)
                    }
                }
            }

            Row(Modifier.align(Alignment.CenterHorizontally)
                .widthIn(max = 30.dp * WelcomeFeature.entries.size).fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                WelcomeFeature.entries.forEachIndexed { index, feature ->
                    val selectedPage = index == pager.currentPage
                    val width by animateDpAsState(if (selectedPage) 16.dp else 6.dp, label = "Page indicator")
                    Box(Modifier.weight(1f).height(48.dp).clip(CircleShape).semantics { selected = selectedPage }
                        .appHapticClickable(role = Role.Button, onClickLabel = feature.previewTitle) {
                            scope.launch { pager.animateScrollToPage(index) }
                        }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(width, 6.dp).background(if (selectedPage) Ink else Muted, CircleShape))
                    }
                }
            }
            Text("Works offline. No account needed.",
                Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp),
                color = Ink, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Box(
                Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(HomeControlRadius))
                    .background(ActionFill).appHapticClickable(role = Role.Button, onClick = getStarted),
                contentAlignment = Alignment.Center
            ) {
                Text("Get started", color = ActionLabel, fontFamily = PrimaryFontFamily,
                    fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
    }
}
