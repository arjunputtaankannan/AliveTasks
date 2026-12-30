package com.example.alivetasks.ui.navigation

import androidx.compose.foundation.combinedClickable
import android.graphics.Bitmap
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
import com.example.alivetasks.ui.profile.ProfileNameRow
import com.example.alivetasks.ui.profile.ProfileQrActions
import com.example.alivetasks.data.profile.LocalProfile
import com.example.alivetasks.data.profile.profileQrPayload
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.semantics.Role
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
internal fun StandardPageTitle(backLabel: String, back: () -> Unit, title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(PageTitleTopPadding)) {
        LibraryBack(backLabel, back)
        DayThreadHeading(title)
    }
}

@Composable
internal fun LibrarySearch(value: String, onValueChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Tile, shape = RoundedCornerShape(HomeControlRadius)) {
        Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(ModernIcons.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            BasicTextField(value, onValueChange, modifier = Modifier.weight(1f), singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = PrimaryFontFamily, fontSize = 12.sp),
                decorationBox = { inner ->
                    if (value.isEmpty()) Text(hint, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 12.sp)
                    inner()
                })
        }
    }
}


@Composable
internal fun LibraryTabs(
    values: List<String>, selected: String, grouped: Boolean = false,
    icons: Map<String, ImageVector> = emptyMap(), unavailable: Set<String> = emptySet(),
    choose: (String) -> Unit
) {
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
                    val color = when {
                        value in unavailable -> Muted.copy(alpha = .65f)
                        value == selected -> ActionLabel
                        else -> Ink
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        icons[value]?.let { Icon(it, null, tint = color, modifier = Modifier.size(14.dp)) }
                        Text(value, color = color, fontFamily = PrimaryFontFamily, fontSize = 11.sp, maxLines = 1)
                    }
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
            Text(label, color = ActionLabel, fontFamily = PrimaryFontFamily, fontSize = 13.sp)
        }
    }
}

internal val PageHorizontalInset = 26.dp
internal val PageControlsHeight = StandardTouchTarget
internal val PageControlsTopPadding = 4.dp
internal val PageTitleTopPadding = 0.dp

internal val LibraryButtonHeight = 31.dp

internal val LocalHiddenVaultEntry = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun LibraryTrigger(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val radius = HomeControlRadius
    val shape = RoundedCornerShape(radius)
    Box(
        modifier.tutorialAnchor(TutorialControl.Library, onClick)
            .sizeIn(minWidth = StandardTouchTarget, minHeight = StandardTouchTarget)
            .clip(shape)
            .combinedClickable(role = Role.Button, onClick = com.example.alivetasks.ui.common.rememberAppHapticAction(onClick), onLongClick = LocalHiddenVaultEntry.current),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.heightIn(min = if (LocalHomeGlass.current) 32.dp else LibraryButtonHeight)
                .clip(shape).dayHomeGlass(radius, Tile, balanceReflection = true)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("LIBRARY", color = Ink, fontFamily = PrimaryFontFamily, fontSize = 11.sp, maxLines = 1)
            Icon(ModernIcons.Layers, contentDescription = "Library", tint = Ink, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
internal fun LibraryCollectionRow(
    title: String,
    count: Int?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    showDivider: Boolean = true,
    enabled: Boolean = true,
    open: () -> Unit
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable(enabled = enabled, onClick = open)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(title, modifier = Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily,
                fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (count != null) {
                Text(count.toString(), color = Muted, fontFamily = SecondaryFontFamily, fontSize = 11.sp)
                Spacer(Modifier.width(8.dp))
            }
            Icon(ModernIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(18.dp))
        }
        if (showDivider) {
            HorizontalDivider(color = FBorder)
        }
    }
}

@Composable
internal fun LibraryDrawerContent(
    profile: LocalProfile,
    profilePhoto: Bitmap?,
    editProfile: () -> Unit,
    saveQrSelection: suspend (Set<String>) -> Unit,
    taskCount: Int,
    habitCount: Int?,
    projectCount: Int,
    noteCount: Int,
    quoteCount: Int,
    vaultPairCount: Int?,
    showVault: Boolean,
    interactive: Boolean,
    buyCoffee: () -> Unit,
    open: (String) -> Unit
) {
    val hasQr = remember(profile) { profile.profileQrPayload() != null }
    val scope = rememberCoroutineScope()
    var savingQr by remember { mutableStateOf(false) }
    var qrError by remember { mutableStateOf<String?>(null) }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ProfileNameRow(
                    profile, profilePhoto,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(HomeControlRadius))
                        .appHapticClickable(enabled = interactive, role = Role.Button,
                            onClickLabel = "Open profile", onClick = editProfile)
                )
                ProfileQrActions(profile, profile, savingQr, qrError, clearError = { qrError = null },
                    trigger = { openQr ->
                        if (hasQr) {
                            Box(Modifier.size(StandardTouchTarget).clip(RoundedCornerShape(HomeControlRadius))
                                .appHapticClickable(enabled = interactive, role = Role.Button, onClick = openQr),
                                contentAlignment = Alignment.Center) {
                                Icon(ModernIcons.ProfileQr, "View profile QR code", tint = Ink, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                ) { fields, done ->
                    savingQr = true
                    scope.launch {
                        try {
                            saveQrSelection(fields)
                            done()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (invalid: IllegalArgumentException) {
                            qrError = invalid.message
                        } catch (_: Exception) {
                            qrError = "Couldn’t update the QR code. Try again."
                        } finally {
                            savingQr = false
                        }
                    }
                }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState(), enabled = interactive).padding(top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LibraryCollectionRow("Home", null, ModernIcons.RoundedHome, enabled = interactive) { open("Day thread") }
                LibraryCollectionRow("Tasks", taskCount, ModernIcons.RoundedTasks, enabled = interactive) { open("All tasks") }
                if (habitCount != null) LibraryCollectionRow("Rituals", habitCount, ModernIcons.Ritual, enabled = interactive) { open("Habits") }
                LibraryCollectionRow("Projects", projectCount, ModernIcons.Project, enabled = interactive) { open("Projects") }
                LibraryCollectionRow("Notes", noteCount, ModernIcons.RoundedNote, enabled = interactive) { open("Notes") }
                LibraryCollectionRow("Quotes", quoteCount, ModernIcons.RoundedQuote, enabled = interactive) { open("Quotes") }
                if (showVault) {
                    LibraryCollectionRow("Alive Secrets", vaultPairCount, ModernIcons.RoundedPair, enabled = interactive) { open("Secret vault") }
                }
                LibraryCollectionRow("Settings", null, ModernIcons.RoundedSettings, enabled = interactive) { open("Settings") }
                LibraryCollectionRow("Buy me a coffee", null, ModernIcons.Coffee, showDivider = false,
                    enabled = interactive, open = buyCoffee)
            }
        }
    }
}
