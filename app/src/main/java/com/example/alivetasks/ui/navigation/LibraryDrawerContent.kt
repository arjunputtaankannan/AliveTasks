package com.example.alivetasks.ui.navigation
import com.example.alivetasks.ui.home.popups.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*

@Composable
internal fun LibraryBack(label: String, back: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = StandardTouchTarget), verticalAlignment = Alignment.CenterVertically) {
        ThemedBackButton(label, back)
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
internal fun LibrarySearch(value: String, onValueChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Tile, shape = RoundedCornerShape(HomeControlRadius)) {
        Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            BasicTextField(value, onValueChange, modifier = Modifier.weight(1f), singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = ManropeFamily, fontSize = 12.sp),
                decorationBox = { inner ->
                    if (value.isEmpty()) Text(hint, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
                    inner()
                })
        }
    }
}


@Composable
internal fun LibraryTabs(values: List<String>, selected: String, grouped: Boolean = false, choose: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (grouped) 8.dp else 4.dp)) {
        values.forEach { value ->
            val shape = RoundedCornerShape(HomeControlRadius)
            Box(
                Modifier.weight(1f).height(if (grouped) 48.dp else 40.dp)
                    .clip(shape).appHapticClickable { choose(value) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.fillMaxWidth().height(40.dp)
                        .then(if (grouped && value != selected) Modifier else Modifier.glassAwareButtonBackground(
                            HomeControlRadius, if (value == selected) ActionFill else Tile, shape, emphasized = value == selected
                        )),
                    contentAlignment = Alignment.Center
                ) {
                    Text(value, color = if (value == selected) ActionLabel else Ink,
                        fontFamily = ManropeFamily, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun FPrimaryButton(label: String, modifier: Modifier = Modifier, action: () -> Unit) {
    Surface(
        modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .builtInGlassButtonFace(HomeControlRadius).appHapticClickable(onClick = action),
        color = glassAwareButtonContainerColor(ActionFill), shape = RoundedCornerShape(HomeControlRadius)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = ActionLabel, fontFamily = ManropeFamily, fontSize = 13.sp)
        }
    }
}

@Composable
internal fun LibrarySearchPrompt(onClick: () -> Unit) {
    val glass = LocalHomeGlass.current
    Surface(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .then(if (glass) Modifier.dayHomeGlass(HomeControlRadius, Tile, horizontalEdgeHighlights = true) else Modifier)
            .appHapticClickable(onClick = onClick),
        color = if (glass) Color.Transparent else Tile, shape = RoundedCornerShape(HomeControlRadius)
    ) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(AppLabels.SEARCH_PROMPT, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp)
        }
    }
}

internal val LibraryButtonHeight = 31.dp

@Composable
internal fun LibraryTrigger(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val radius = HomeControlRadius
    Row(
        modifier.heightIn(min = if (LocalHomeGlass.current) 32.dp else LibraryButtonHeight).clip(RoundedCornerShape(radius))
            .dayHomeGlass(radius, Tile, balanceReflection = true)
            .appHapticClickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("LIBRARY", color = Ink, fontFamily = ManropeFamily, fontSize = 11.sp, maxLines = 1)
        Icon(Icons.Outlined.Layers, contentDescription = "Library", tint = Ink, modifier = Modifier.size(17.dp))
    }
}

@Composable
internal fun LibraryCollectionRow(
    title: String,
    count: Int?,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    compact: Boolean = false,
    showDivider: Boolean = true,
    open: () -> Unit
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable(onClick = open)) {
        Row(Modifier.fillMaxWidth().heightIn(min = if (compact) 46.dp else 78.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(if (compact) 20.dp else 22.dp))
            Spacer(Modifier.width(if (compact) 12.dp else 14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 2.dp)) {
                Text(title, color = Ink, fontFamily = ManropeFamily,
                    fontSize = if (compact) 16.sp else 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(description, color = Muted, fontFamily = ManropeFamily, fontSize = 10.sp, lineHeight = 13.sp,
                    maxLines = if (compact) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
            }
            if (count != null) {
                Text(count.toString(), color = Muted, fontFamily = ManropeFamily, fontSize = 11.sp)
                Spacer(Modifier.width(8.dp))
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = Muted, modifier = Modifier.size(18.dp))
        }
        if (showDivider) {
            HorizontalDivider(color = if (compact) compactListDividerColor() else FBorder)
        }
    }
}

@Composable
internal fun LibraryDrawerContent(
    taskCount: Int,
    habitCount: Int?,
    projectCount: Int,
    noteCount: Int,
    close: () -> Unit,
    toggle: () -> Unit,
    open: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", color = Ink, fontFamily = ManropeFamily, fontSize = 24.sp,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        .appHapticClickable(role = Role.Button, onClickLabel = "Close Library", onClick = toggle)
                        .padding(top = 8.dp).semantics { heading() })
                IconButton(onClick = close) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Library", tint = Ink)
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
                LibrarySearchPrompt { open("Search") }
                Spacer(Modifier.height(4.dp))
                LibraryCollectionRow("Home", null, "Day thread", ModernIcons.RoundedHome, compact = true) { open("Day thread") }
                LibraryCollectionRow("Tasks", taskCount, "Open, completed and archived", ModernIcons.RoundedTasks, compact = true) { open("All tasks") }
                if (habitCount != null) LibraryCollectionRow("Habits", habitCount, "Routines and check-in history", HomeAddChoice.HABIT.icon, compact = true) { open("Habits") }
                LibraryCollectionRow("Projects", projectCount, "Active goals and finished work", HomeAddChoice.PROJECT.icon, compact = true) { open("Projects") }
                LibraryCollectionRow("Notes", noteCount, "Thoughts and linked context", HomeAddChoice.NOTE.icon, compact = true) { open("Notes") }
                LibraryCollectionRow("Quotes", null, "Manage books and quotes", ModernIcons.RoundedQuote, compact = true) { open("Quotes") }
                Spacer(Modifier.height(4.dp))
                if (androidx.compose.ui.platform.LocalContext.current
                        .getSharedPreferences("vault_display", android.content.Context.MODE_PRIVATE)
                        .getBoolean("show_library", false)) {
                    LibraryCollectionRow("Alive Secrets", null, "Unlock your saved pairs", Icons.Outlined.Key,
                        compact = true) { open("Secret vault") }
                }
                LibraryCollectionRow("Settings", null, "Theme, haptics and focus preferences", Icons.Outlined.Settings, compact = true, showDivider = false) { open("Settings") }
            }
        }
    }
}
