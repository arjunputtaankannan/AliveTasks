package com.example.alivetasks.ui.common
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.compose.ui.graphics.vector.ImageVector

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import com.example.alivetasks.ui.navigation.PageTitleTopPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun DetailCard(
    topPadding: androidx.compose.ui.unit.Dp = 16.dp,
    bottomPadding: androidx.compose.ui.unit.Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    ThreadGlassPanel(16.dp) {
        Column(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = content
        )
    }
}

@Composable
internal fun DetailRecordHeader(
    label: String,
    title: String,
    emoji: String?,
    icon: ImageVector,
    colorHex: String? = null,
    titleGap: androidx.compose.ui.unit.Dp = 8.dp,
    metadata: @Composable () -> Unit = {},
    titleAction: @Composable () -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(titleGap)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Caption(label, Modifier.weight(1f))
            metadata()
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.weight(1f)) {
                DayThreadHeading(
                    buildAnnotatedString {
                        appendInlineContent("recordIcon", "\u00a0")
                        append(title)
                    },
                    inlineContent = mapOf(
                        "recordIcon" to InlineTextContent(Placeholder(38.sp, 30.sp, PlaceholderVerticalAlign.TextCenter)) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                RecordIcon(emoji, icon, colorHex, size = 30.dp)
                            }
                        }
                    )
                )
            }
            titleAction()
        }
    }
}

@Composable
internal fun DetailDates(created: Long, modified: Long) {
    val use24 = LocalUse24HourTime.current
    DetailProperty("Created", taskDetailTimestamp(created, use24), enabled = false,
        leadingIcon = ModernIcons.RoundedCalendar) {}
    TasksDivider()
    DetailProperty("Last modified", taskDetailTimestamp(modified, use24), enabled = false,
        leadingIcon = ModernIcons.PenNib) {}
}

@Composable
internal fun FActionButton(
    label: String, modifier: Modifier = Modifier, primary: Boolean = true,
    icon: ImageVector? = null, enabled: Boolean = true, action: () -> Unit
) {
    val emphasized = primary && enabled
    Surface(
        modifier.height(StandardTouchTarget).clip(RoundedCornerShape(HomeControlRadius))
            .glassButtonFace(HomeControlRadius, emphasized = emphasized)
            .appHapticClickable(enabled = enabled, onClick = action),
        color = glassAwareButtonContainerColor(if (emphasized) ActionFill else Tile),
        shape = RoundedCornerShape(HomeControlRadius)
    ) {
        Box(contentAlignment = Alignment.Center) {
            val tint = if (!enabled) Muted else if (emphasized) ActionLabel else supportingAccent(Tile)
            Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                icon?.let { Icon(it, null, tint = tint, modifier = Modifier.size(16.dp)) }
                Text(label, color = tint, fontFamily = PrimaryFontFamily, fontSize = 13.sp)
            }
        }
    }
}

@Composable
internal fun DialogConfirmButton(label: String, enabled: Boolean = true, icon: ImageVector? = null, action: () -> Unit) {
    HapticTextButton(onClick = action, enabled = enabled, primary = true) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(label)
    }
}

@Composable
internal fun DialogCancelButton(dismiss: () -> Unit) {
    HapticTextButton(onClick = dismiss) { Text("Cancel") }
}

@Composable
internal fun DetailOptionsMenu(
    label: String, enabled: Boolean = true, compact: Boolean = false,
    options: @Composable (dismiss: () -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Box(Modifier.size(width = if (compact) StandardTouchTarget else 56.dp, height = StandardTouchTarget)
            .clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(enabled = enabled, role = Role.Button, onClickLabel = label) { expanded = true },
            contentAlignment = Alignment.Center) {
            GlassIconFace(enabled, width = if (compact) GlassControlHeight else 48.dp) {
                if (compact) {
                    Icon(ModernIcons.CompactMore, null, tint = Muted, modifier = Modifier.size(22.dp))
                } else {
                    Icon(ModernIcons.More, null, tint = Muted, modifier = Modifier.size(30.dp))
                }
            }
        }
        ThreadDropdownMenu(expanded, { expanded = false }, containerColor = Paper, radius = 16.dp) {
            options { expanded = false }
        }
    }
}

@Composable
internal fun LinkedDetailRow(
    title: String, icon: ImageVector, emoji: String? = null, enabled: Boolean = true,
    colorHex: String? = null, open: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(enabled = enabled, role = Role.Button, onClick = open),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        RecordIcon(emoji, icon, colorHex, size = 20.dp, tint = Accent)
        Text(title, Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp)
        if (enabled) DetailRowArrow()
    }
}

@Composable
internal fun DetailPage(
    scroll: LazyListState, feedbackHost: SnackbarHostState, header: @Composable () -> Unit,
    footer: @Composable ColumnScope.() -> Unit,
    clipScrollContentToSafeArea: Boolean = false,
    content: LazyListScope.() -> Unit
) {
    val pageModifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
        .then(if (clipScrollContentToSafeArea) Modifier.clipToBounds() else Modifier)
    Column(pageModifier) {
        Box(Modifier.fillMaxWidth().padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding)) { header() }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), state = scroll,
                contentPadding = PaddingValues(start = PageHorizontalInset, end = PageHorizontalInset, top = PageTitleTopPadding, bottom = 14.dp),
                content = content)
            ThreadFeedbackHost(feedbackHost, Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 12.dp))
        }
        Column(Modifier.fillMaxWidth().padding(start = 26.dp, end = 26.dp, bottom = 22.dp), content = footer)
    }
}

@Composable
internal fun DetailProperty(
    label: String, value: String, enabled: Boolean = true, preview: String? = null,
    leadingIcon: ImageVector? = null, leadingEmoji: String? = null,
    actionIcon: ImageVector = ModernIcons.ArrowOutward,
    actionBesideValue: Boolean = false,
    iconColorHex: String? = null,
    metadata: Boolean = false,
    action: () -> Unit
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
        .then(if (enabled) Modifier.appHapticClickable(role = Role.Button, onClick = action) else Modifier)
        .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (leadingIcon != null || !leadingEmoji.isNullOrBlank()) {
            Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                RecordIcon(leadingEmoji, leadingIcon, iconColorHex, size = 18.dp, tint = Muted)
            }
        }
        Text(label, Modifier.width(68.dp), color = Muted, fontFamily = PrimaryFontFamily, fontSize = 13.sp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (metadata) {
                    Caption(value, Modifier.weight(1f, fill = false), color = supportingAccent(Tile, Accent),
                        fontSize = 12.sp, lineHeight = 18.sp)
                } else {
                    Text(value, Modifier.weight(1f, fill = false), color = Ink,
                        fontSize = 14.sp, fontFamily = PrimaryFontFamily, lineHeight = 20.sp)
                }
                if (enabled && actionBesideValue) DetailRowArrow(actionIcon)
            }
            if (!preview.isNullOrBlank()) Text(preview, color = Muted, fontSize = 12.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp)
        }
        if (enabled && !actionBesideValue) DetailRowArrow(actionIcon)
    }
}

@Composable
private fun DetailRowArrow(icon: ImageVector = ModernIcons.ArrowOutward) {
    Icon(icon, null, tint = supportingAccent(Tile, Muted),
        modifier = Modifier.size(if (icon == ModernIcons.ArrowOutward) 12.dp else 16.dp))
}

@Composable
internal fun DetailReminderRow(
    value: String?, enabled: Boolean, reminderCount: Int, clear: () -> Unit,
    leadingIcon: ImageVector? = null, edit: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) {
            DetailProperty("Reminder", value ?: "Set reminder", enabled, leadingIcon = leadingIcon,
                actionBesideValue = reminderCount > 0, action = edit)
        }
        if (value != null && enabled) {
            ReminderClearButton("Clear reminders", iconAlignment = Alignment.CenterEnd, onClick = clear)
        }
    }
}

@Composable
internal fun ReminderClearButton(
    label: String, iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    iconAlignment: Alignment = Alignment.Center, onClick: () -> Unit
) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .appHapticClickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = iconAlignment
    ) {
        GlassIconFace {
            Icon(ModernIcons.CircledClose, label, tint = Muted, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
internal fun DetailEditAction(label: String, icon: ImageVector = ModernIcons.PenNib, edit: () -> Unit) {
    Spacer(Modifier.height(16.dp))
    FActionButton(label, Modifier.fillMaxWidth(), icon = icon, action = edit)
}

@Composable
internal fun TasksDivider(modifier: Modifier = Modifier, color: Color = compactListDividerColor()) {
    HorizontalDivider(modifier, thickness = with(LocalDensity.current) { 1.toDp() }, color = color)
}
