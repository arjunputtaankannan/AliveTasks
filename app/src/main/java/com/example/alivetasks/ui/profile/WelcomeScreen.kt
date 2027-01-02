package com.example.alivetasks.ui.profile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.ui.theme.ThemePreference
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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

internal enum class WelcomeFeature(val headline: String, val previewTitle: String) {
    Plan("One clear priority", "Day thread"),
    Reminders("A reminder that fits", "Reminders"),
    Habits("Build a daily rhythm", "Rituals"),
    Projects("See the whole project", "Projects"),
    ProjectDetail("Track each milestone", "Project detail"),
    Notes("Keep the details handy", "Notes"),
    Quotes("Keep lines worth saving", "Quotes"),
    Drawer("Find your way around", "Library drawer"),
    Templates("Start from a template", "Templates"),
    QuickAdd("Add a task in seconds", "Task Quick Add"),
    Secrets("Keep private details safe", "Alive Secrets")
}

@Composable
internal fun WelcomeScreen(getStarted: (ThemePreference?) -> Unit) {
    var selection by rememberSaveable { mutableStateOf<String?>(null) }
    val theme = ThemePreference.entries.firstOrNull { it.value == selection } ?: ThemePreference.GLASS
    val body: @Composable () -> Unit = {
        WelcomeCarousel(theme, chooseTheme = { selection = it.value },
            getStarted = { getStarted(theme.takeIf { selection != null }) })
    }
    AliveTasksTheme(theme.value) {
        if (theme == ThemePreference.GLASS) WelcomeGlassAppearance(body)
        else CompositionLocalProvider(LocalHomeGlass provides false, content = body)
    }
}

@Composable
private fun WelcomeCarousel(theme: ThemePreference, chooseTheme: (ThemePreference) -> Unit, getStarted: () -> Unit) {
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState { WelcomeFeature.entries.size }
    val dragging by pager.interactionSource.collectIsDraggedAsState()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val progress = remember(pager.settledPage) { Animatable(0f) }
    var previewHeld by remember { mutableStateOf(false) }
    var themeMenuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(pager.settledPage, dragging, previewHeld, themeMenuOpen, lifecycleState) {
        if (dragging || previewHeld || themeMenuOpen || lifecycleState != Lifecycle.State.RESUMED) return@LaunchedEffect
        val remaining = ((1f - progress.value) * 6500).toInt()
        progress.animateTo(1f, tween(durationMillis = remaining, easing = LinearEasing))
        if (pager.settledPage == pager.pageCount - 1) pager.scrollToPage(0)
        else pager.animateScrollToPage(pager.settledPage + 1)
    }
    Box(Modifier.fillMaxSize().dayHomeBackground(), contentAlignment = Alignment.Center) {
        if (LocalHomeGlass.current) HomeWallpaper(LocalGlassWallpaper.current, glassHome = true)
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize().safeDrawingPadding()
            .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 28.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                WelcomeFeature.entries.forEachIndexed { index, feature ->
                    val selectedPage = index == pager.currentPage
                    Box(Modifier.weight(1f).height(32.dp).clip(CircleShape).semantics { selected = selectedPage }
                        .appHapticClickable(role = Role.Button, onClickLabel = feature.previewTitle) {
                            scope.launch { pager.animateScrollToPage(index) }
                        }, contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Muted.copy(alpha = .25f))) {
                            val segment = when {
                                index < pager.currentPage -> 1f
                                index == pager.settledPage -> progress.value
                                else -> 0f
                            }
                            Box(Modifier.fillMaxWidth(segment).fillMaxHeight().background(Ink))
                        }
                    }
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
                verticalAlignment = Alignment.Top) { index ->
                val feature = WelcomeFeature.entries[index]
                Column(Modifier.fillMaxSize()) {
                    WelcomePreview(feature, Modifier.weight(1f).fillMaxWidth(), onHoldChanged = { previewHeld = it })
                    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                        Text(feature.headline, Modifier.semantics { heading() }, color = Ink, fontFamily = PrimaryFontFamily,
                            fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 17.sp)
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(ActionFill),
                        contentAlignment = Alignment.Center) {
                        Icon(ModernIcons.RoundedTasks, null, tint = ActionLabel, modifier = Modifier.size(14.dp))
                    }
                    Text("AliveTasks", color = Ink, fontFamily = PrimaryFontFamily,
                        fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                Box {
                    Row(Modifier.clip(RoundedCornerShape(HomeControlRadius))
                        .dayHomeGlass(HomeControlRadius, Tile, balanceReflection = true)
                        .appHapticClickable(role = Role.Button, onClickLabel = "Choose theme") { themeMenuOpen = true }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(theme.value, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 13.sp)
                        Icon(ModernIcons.ChevronDown, null, Modifier.size(14.dp), tint = Ink)
                    }
                    ThreadDropdownMenu(themeMenuOpen, onDismissRequest = { themeMenuOpen = false }) {
                        listOf(ThemePreference.LIGHT, ThemePreference.DARK, ThemePreference.GLASS).forEach { option ->
                            HapticDropdownMenuItem(text = { Text(option.value, color = Ink) }) {
                                chooseTheme(option)
                                themeMenuOpen = false
                            }
                        }
                    }
                }
            }
            Box(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(HomeControlRadius))
                    .glassAwareButtonBackground(HomeControlRadius, ActionFill)
                    .appHapticClickable(role = Role.Button, onClick = getStarted),
                contentAlignment = Alignment.Center
            ) {
                Text("Get started", Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = ActionLabel, fontFamily = PrimaryFontFamily,
                    fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
            Text("100% offline", Modifier.align(Alignment.CenterHorizontally),
                color = Muted, fontFamily = PrimaryFontFamily, fontSize = 12.sp)
        }
    }
}
