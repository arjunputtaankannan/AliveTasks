package com.example.alivetasks.ui.screens.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.ui.text.highlightSearchMatches

@Composable
fun NotesSurfaceCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NotesTokens.CardRadius),
        color = NotesTokens.Surface,
        border = BorderStroke(NotesTokens.Space1, NotesTokens.Hairline)
    ) { Column(content = content) }
}

@Composable
fun NotesLoadingCard(modifier: Modifier = Modifier) {
    val placeholder = NotesTokens.TextTertiary.copy(alpha = .18f)
    NotesSurfaceCard(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = NotesTokens.Space13, vertical = NotesTokens.Space10),
            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space8)
        ) {
            Box(Modifier.fillMaxWidth(.64f).height(13.dp).clip(RoundedCornerShape(NotesTokens.Space6)).background(placeholder))
            Box(Modifier.fillMaxWidth(.88f).height(10.dp).clip(RoundedCornerShape(NotesTokens.Space5)).background(placeholder))
            Box(Modifier.fillMaxWidth(.72f).height(10.dp).clip(RoundedCornerShape(NotesTokens.Space5)).background(placeholder))
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.width(68.dp).height(17.dp).clip(RoundedCornerShape(NotesTokens.Space6)).background(placeholder))
                Box(Modifier.width(34.dp).height(9.dp).clip(RoundedCornerShape(NotesTokens.Space5)).background(placeholder))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesNoteCard(
    item: NoteWithRelatedNames,
    selected: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    previewText: String? = null
) {
    val note = item.note
    val cardColorHex = note.colorHex
    val tint = remember(note.id, cardColorHex) { noteTint(note.id, cardColorHex) }
    val heartTint = remember(tint, cardColorHex, note.isPinned) { noteHeartTint(if (cardColorHex != null) tint else NotesTokens.Surface, note.isPinned) }
    NotesSurfaceCard(
        modifier = modifier
            .clip(RoundedCornerShape(NotesTokens.CardRadius))
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (cardColorHex != null) tint else NotesTokens.Surface)
                .padding(horizontal = NotesTokens.Space13, vertical = NotesTokens.Space6),
            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space3)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space5)) {
                Text(
                    text = if (note.isEncrypted) note.maskedTitle() else note.title.ifBlank { "Untitled" },
                    color = NotesTokens.TextPrimary,
                    fontSize = NotesTokens.CardTitleSize,
                    lineHeight = NotesTokens.Type17,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(Modifier.size(NotesTokens.Space24), contentAlignment = Alignment.CenterEnd) {
                    IconButton(onClick = onFavorite, modifier = Modifier.size(NotesTokens.Space24)) {
                        Icon(if (note.isPinned) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (note.isPinned) "Remove from favorites" else "Add to favorites", tint = heartTint, modifier = Modifier.size(NotesTokens.Space14))
                    }
                }
            }
            if (note.isEncrypted) {
                LockedNoteSkeleton(Modifier.fillMaxWidth())
                LockedNoteFooter(note.lastEditedTime.toRelativeNoteTime())
            } else {
                val preview = previewText ?: remember(note.content) { note.content.cleanNotePreview() }
                if (preview.isNotBlank()) Text(preview, color = NotesTokens.TextSecondary, fontSize = NotesTokens.BodySize, lineHeight = NotesTokens.Type18, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Column(verticalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
                    item.projectName?.let { NoteRelationLabel(it, Icons.Filled.Folder) }
                    item.taskName?.let { NoteRelationLabel(it, isTask = true) }
                }
                NoteCardFooter(item)
            }
            if (selected) Text("Selected", color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun NotesNoteRow(
    item: NoteWithRelatedNames,
    selected: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    previewText: String? = null,
    highlightQuery: String = ""
) {
    val note = item.note
    val cardColorHex = note.colorHex
    val rowBackground = remember(note.id, cardColorHex, selected) { if (selected) NotesTokens.SurfaceHigh else if (cardColorHex != null) noteTint(note.id, cardColorHex) else NotesTokens.Surface }
    val heartTint = remember(rowBackground, note.isPinned) { noteHeartTint(rowBackground, note.isPinned) }
    Surface(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(NotesTokens.CardRadius))
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
        color = rowBackground,
        shape = RoundedCornerShape(NotesTokens.CardRadius)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = NotesTokens.Space13, vertical = NotesTokens.Space10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space11)
      ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    highlightSearchMatches(
                        if (note.isEncrypted) note.maskedTitle() else note.title.ifBlank { "Untitled" },
                        highlightQuery,
                        NotesTokens.SearchMatch.copy(alpha = .86f),
                        NotesTokens.Background
                    ),
                    color = NotesTokens.TextPrimary,
                    fontSize = NotesTokens.Type14,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space2)) {
                    IconButton(onClick = onFavorite, modifier = Modifier.size(NotesTokens.Space24)) {
                    Icon(if (note.isPinned) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (note.isPinned) "Remove from favorites" else "Add to favorites", tint = heartTint, modifier = Modifier.size(NotesTokens.Space14))
                    }
                }
            }
            if (note.isEncrypted) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
                    Icon(Icons.Filled.Lock, "Encrypted note", tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space14))
                    LockedNoteSkeleton(Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(note.lastEditedTime.toRelativeNoteTime(), color = NotesTokens.TextTertiary, fontSize = NotesTokens.TimestampSize, maxLines = 1)
                }
            } else {
                val preview = previewText ?: remember(note.content) { note.content.cleanNotePreview() }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                    Text(
                        highlightSearchMatches(
                            preview.ifBlank { "Empty note" },
                            highlightQuery,
                            NotesTokens.SearchMatch.copy(alpha = .86f),
                            NotesTokens.Background
                        ),
                        color = NotesTokens.TextSecondary,
                        fontSize = NotesTokens.BodySize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (item.projectName != null || item.taskName != null) FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space5), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
                    item.projectName?.let { NoteRelationLabel(it, Icons.Filled.Folder) }
                    item.taskName?.let { NoteRelationLabel(it, isTask = true) }
                }
                NoteCardFooter(item)
            }
        }
      }
    }
}

@Composable
private fun NoteCardFooter(item: NoteWithRelatedNames) {
    val note = item.note
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        note.reminderTimeMillis?.let { reminder ->
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space2)
            ) {
                Icon(reminderNoteIcon(note.reminderMode), null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space10))
                Text(
                    reminder.toShortNoteDate(),
                    color = NotesTokens.TextTertiary,
                    fontSize = NotesTokens.TimestampSize,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(NotesTokens.Space6))
        } ?: run {
            Spacer(Modifier.weight(1f))
        }
        Text(
            note.lastEditedTime.toRelativeNoteTime(),
            color = NotesTokens.TextTertiary,
            fontSize = NotesTokens.TimestampSize,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun LockedNoteSkeleton(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NotesTokens.Space4)) {
        Box(Modifier.fillMaxWidth(.92f).height(7.dp).clip(RoundedCornerShape(NotesTokens.Space4)).background(NotesTokens.TextTertiary.copy(alpha = .28f)))
        Box(Modifier.fillMaxWidth(.70f).height(7.dp).clip(RoundedCornerShape(NotesTokens.Space4)).background(NotesTokens.TextTertiary.copy(alpha = .25f)))
        Box(Modifier.fillMaxWidth(.48f).height(7.dp).clip(RoundedCornerShape(NotesTokens.Space4)).background(NotesTokens.TextTertiary.copy(alpha = .22f)))
    }
}

@Composable
private fun LockedNoteFooter(timestamp: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = NotesTokens.WhiteOverlay6, shape = RoundedCornerShape(NotesTokens.Space8)) {
            Row(Modifier.padding(horizontal = NotesTokens.Space7, vertical = NotesTokens.Space4), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space4)) {
                Icon(Icons.Filled.Lock, null, tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space11))
                Text("Locked", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type9)
            }
        }
        Spacer(Modifier.weight(1f))
        Text(timestamp, color = NotesTokens.TextTertiary, fontSize = NotesTokens.TimestampSize, maxLines = 1, softWrap = false)
    }
}

@Composable
fun NotesFilterChip(label: String, count: Int, active: Boolean, onClick: () -> Unit, favorite: Boolean = false, modifier: Modifier = Modifier, showCount: Boolean = true) {
    Box(modifier.heightIn(min = NotesTokens.Space44).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(NotesTokens.Space32),
            shape = RoundedCornerShape(NotesTokens.ChipRadius),
            color = if (active) NotesTokens.TextPrimary else NotesTokens.Surface
        ) {
            Row(
                modifier = Modifier.padding(horizontal = NotesTokens.Space4),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val icon = when {
                    favorite || label == "Favorites" -> Icons.Filled.FavoriteBorder
                    label == "Vault" || label == "Locked" -> Icons.Filled.Lock
                    label == "Reminders" -> Icons.Filled.Notifications
                    else -> null
                }
                icon?.let {
                    Icon(it, null, tint = if (active) NotesTokens.Background else NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space12))
                    Spacer(Modifier.width(NotesTokens.Space6))
                }
                Text(label, color = if (active) NotesTokens.Background else NotesTokens.TextSecondary, fontSize = NotesTokens.Type10_5, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                if (showCount) {
                    Spacer(Modifier.width(NotesTokens.Space2))
                    Text(count.toString(), color = if (active) NotesTokens.Background.copy(alpha = .6f) else NotesTokens.TextTertiary, fontSize = NotesTokens.Type9, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun NotesSectionHeader(label: String, count: Int, actionLabel: String? = null, onAction: (() -> Unit)? = null, leadingIcon: ImageVector? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space30), verticalAlignment = Alignment.CenterVertically) {
        leadingIcon?.let { Icon(it, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space12).padding(end = NotesTokens.Space2)) }
        Text("$label · $count", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, letterSpacing = NotesTokens.Type1)
        Spacer(Modifier.weight(1f))
        if (actionLabel != null && onAction != null) Surface(
            modifier = Modifier.clickable(onClick = onAction),
            color = NotesTokens.Surface,
            shape = RoundedCornerShape(NotesTokens.Space9)
        ) { Row(Modifier.padding(horizontal = NotesTokens.Space9, vertical = NotesTokens.Space5), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space2)) { Text(actionLabel, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type11, fontWeight = FontWeight.SemiBold); Icon(Icons.Filled.KeyboardArrowDown, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space12)) } }
    }
}

@Composable
fun NotesSheetShell(title: String, subtitle: String? = null, onDismiss: () -> Unit, scrollable: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = NotesTokens.SheetRadius, topEnd = NotesTokens.SheetRadius))
            .background(NotesTokens.Surface).then(if (scrollable) Modifier.heightIn(max = 820.dp).verticalScroll(rememberScrollState()) else Modifier)
            .padding(start = NotesTokens.Space16, end = NotesTokens.Space16, top = NotesTokens.Space8, bottom = NotesTokens.Space20),
        verticalArrangement = Arrangement.spacedBy(NotesTokens.Space12)
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = NotesTokens.Space4).size(width = NotesTokens.Space36, height = NotesTokens.Space4).clip(CircleShape).background(NotesTokens.TextFaint))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type17, fontWeight = FontWeight.Bold)
        if (subtitle != null) Text(subtitle, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type12)
            }
            TextButton(onClick = onDismiss) { Text("×", color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type20) }
        }
        content()
    }
}

@Composable
private fun NoteRelationLabel(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    isTask: Boolean = false
) {
    Surface(color = NotesTokens.WhiteOverlay6, shape = RoundedCornerShape(NotesTokens.Space7)) {
        Row(Modifier.padding(horizontal = NotesTokens.Space6, vertical = NotesTokens.Space3), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space4)) {
            if (isTask) {
                val checkboxShape = RoundedCornerShape(4.dp)
                Box(
                    Modifier.size(NotesTokens.Space12)
                        .clip(checkboxShape)
                        .background(NotesTokens.TextSecondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Check, null, tint = NotesTokens.Surface, modifier = Modifier.size(8.dp))
                }
            } else {
                icon?.let { Icon(it, null, tint = NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space10)) }
            }
            Text(text, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type9, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun Long.toShortNoteDate(): String = java.text.SimpleDateFormat("MMM d, yyyy · h:mm a", java.util.Locale.getDefault()).format(java.util.Date(this))

fun reminderNoteIcon(mode: String): androidx.compose.ui.graphics.vector.ImageVector = when (mode) {
    com.example.alivetasks.reminder.ReminderManager.MODE_CALL -> Icons.Filled.Call
    com.example.alivetasks.reminder.ReminderManager.MODE_ALARM -> Icons.Filled.Alarm
    else -> Icons.Filled.Notifications
}

fun String.cleanNotePreview(): String {
    lineSequence().forEach { rawLine ->
        var line = rawLine.trimStart()
        when {
            line.startsWith('#') -> {
                val markerCount = line.takeWhile { it == '#' }.length.coerceAtMost(6)
                line = line.drop(markerCount).trimStart()
            }
            line.startsWith('-') || line.startsWith('*') -> line = line.drop(1).trimStart()
            line.startsWith("[x]") || line.startsWith("[ ]") -> line = line.drop(3).trimStart()
        }
        line = line.trim()
        if (line.isNotBlank()) return line.take(250)
    }
    return ""
}

private fun com.example.alivetasks.data.model.Note.maskedTitle(): String = title.takeIf { it.isNotBlank() }?.take(2)?.plus(" •••••") ?: "•••••"

fun Long.toRelativeNoteTime(): String {
    val minutes = ((System.currentTimeMillis() - this).coerceAtLeast(0L) / 60_000L)
    return when {
        minutes < 1 -> "now"
        minutes < 60 -> "${minutes}m ago"
        minutes < 1440 -> "${minutes / 60}h ago"
        else -> "${minutes / 1440}d ago"
    }
}

fun noteTint(id: String, colorHex: String?): Color = colorHex?.let { hex ->
    runCatching {
        val picked = Color(android.graphics.Color.parseColor(hex))
        Color(
            red = NotesTokens.Surface.red + (picked.red - NotesTokens.Surface.red) * .34f,
            green = NotesTokens.Surface.green + (picked.green - NotesTokens.Surface.green) * .34f,
            blue = NotesTokens.Surface.blue + (picked.blue - NotesTokens.Surface.blue) * .34f,
            alpha = 1f
        )
    }.getOrNull()
} ?: if (colorHex.isNullOrBlank()) NotesTokens.NeutralRail
else listOf(NotesTokens.NoteBlue, NotesTokens.NoteGreen, NotesTokens.NotePurple)[(id.hashCode().absoluteValue) % 3]

private val Int.absoluteValue: Int get() = if (this == Int.MIN_VALUE) Int.MAX_VALUE else kotlin.math.abs(this)

private fun noteHeartTint(background: Color, isPinned: Boolean): Color = when {
    background.luminance() > .28f -> if (isPinned) Color(0xFFB4234A) else Color(0xFF555762)
    isPinned -> NotesTokens.HeartActive
    else -> Color(0xFF9294A0)
}
