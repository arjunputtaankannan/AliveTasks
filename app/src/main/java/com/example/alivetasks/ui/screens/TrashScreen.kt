package com.example.alivetasks.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.model.NoteWithRelatedNames
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TrashTab {
    TASKS,
    NOTES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    mainViewModel: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = AppTheme.colors

    BackHandler {
        onBack()
    }

    val deletedTasks by mainViewModel.deletedTasks.collectAsStateWithLifecycle()
    val deletedNotes by mainViewModel.deletedNotes.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(TrashTab.TASKS) }
    var showEmptyTrashDialog by remember { mutableStateOf(false) }
    var itemToDeleteForever by remember { mutableStateOf<Any?>(null) }

    val totalCount = deletedTasks.size + deletedNotes.size

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.cardBackground)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { onBack() },
                            shape = CircleShape,
                            color = colors.cardSurfaceSubtle,
                            border = colors.secondaryPillBorder
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = ModernIcons.ArrowLeft,
                                    contentDescription = "Back",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "Recently Deleted",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (totalCount == 0) "Trash is empty" else "$totalCount items in trash",
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                    }

                    if (totalCount > 0) {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showEmptyTrashDialog = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            border = null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Trash,
                                    contentDescription = "Empty Trash",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Empty",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // Segmented Tabs Pill Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Tasks Tab
                    val isTasksSelected = selectedTab == TrashTab.TASKS
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable { selectedTab = TrashTab.TASKS },
                        shape = CircleShape,
                        color = if (isTasksSelected) colors.actionPillBackground else colors.secondaryPillBackground,
                        border = if (isTasksSelected) null else colors.secondaryPillBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedTasks,
                                contentDescription = null,
                                tint = if (isTasksSelected) colors.actionPillContent else colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tasks (${deletedTasks.size})",
                                fontSize = 13.sp,
                                fontWeight = if (isTasksSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isTasksSelected) colors.actionPillContent else colors.textPrimary
                            )
                        }
                    }

                    // Notes Tab
                    val isNotesSelected = selectedTab == TrashTab.NOTES
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable { selectedTab = TrashTab.NOTES },
                        shape = CircleShape,
                        color = if (isNotesSelected) colors.actionPillBackground else colors.secondaryPillBackground,
                        border = if (isNotesSelected) null else colors.secondaryPillBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = ModernIcons.RoundedChat,
                                contentDescription = null,
                                tint = if (isNotesSelected) colors.actionPillContent else colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Notes (${deletedNotes.size})",
                                fontSize = 13.sp,
                                fontWeight = if (isNotesSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isNotesSelected) colors.actionPillContent else colors.textPrimary
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.dividerColor)
            }
        },
        containerColor = colors.cardSurfaceSubtle
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                TrashTab.TASKS -> {
                    if (deletedTasks.isEmpty()) {
                        EmptyTrashView(
                            title = "No Deleted Tasks",
                            subtitle = "Tasks you delete will be kept here for recovery.",
                            colors = colors
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(deletedTasks, key = { it.task.id }) { taskItem ->
                                TrashedTaskCard(
                                    taskItem = taskItem,
                                    onRestore = {
                                        mainViewModel.restoreTask(taskItem.task.id)
                                        Toast.makeText(context, "Task restored", Toast.LENGTH_SHORT).show()
                                    },
                                    onDeleteForever = {
                                        itemToDeleteForever = taskItem
                                    }
                                )
                            }
                        }
                    }
                }
                TrashTab.NOTES -> {
                    if (deletedNotes.isEmpty()) {
                        EmptyTrashView(
                            title = "No Deleted Notes",
                            subtitle = "Notes you delete will be kept here for recovery.",
                            colors = colors
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(deletedNotes, key = { it.note.id }) { noteItem ->
                                TrashedNoteCard(
                                    noteItem = noteItem,
                                    onRestore = {
                                        mainViewModel.restoreNote(noteItem.note.id)
                                        Toast.makeText(context, "Note restored", Toast.LENGTH_SHORT).show()
                                    },
                                    onDeleteForever = {
                                        itemToDeleteForever = noteItem
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: Empty Entire Trash
    if (showEmptyTrashDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashDialog = false },
            title = {
                Text(
                    text = "Empty Trash?",
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = "All $totalCount items in trash will be permanently deleted. This action cannot be reversed.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mainViewModel.emptyTrash()
                        showEmptyTrashDialog = false
                        Toast.makeText(context, "Trash emptied", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Forever", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashDialog = false }) {
                    Text("Cancel", color = colors.textPrimary)
                }
            },
            containerColor = colors.cardBackground
        )
    }

    // Dialog: Delete Single Item Forever
    if (itemToDeleteForever != null) {
        val target = itemToDeleteForever
        val itemName = when (target) {
            is TaskWithRelatedNames -> target.task.taskName
            is NoteWithRelatedNames -> target.note.title.ifBlank { "Untitled Note" }
            else -> "this item"
        }

        AlertDialog(
            onDismissRequest = { itemToDeleteForever = null },
            title = {
                Text(
                    text = "Delete Forever?",
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = "\"$itemName\" will be permanently erased. You cannot recover it.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (target) {
                            is TaskWithRelatedNames -> mainViewModel.permanentlyDeleteTask(target.task.id)
                            is NoteWithRelatedNames -> mainViewModel.permanentlyDeleteNote(target.note.id)
                        }
                        itemToDeleteForever = null
                        Toast.makeText(context, "Permanently deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDeleteForever = null }) {
                    Text("Cancel", color = colors.textPrimary)
                }
            },
            containerColor = colors.cardBackground
        )
    }
}

@Composable
private fun TrashedTaskCard(
    taskItem: TaskWithRelatedNames,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val colors = AppTheme.colors
    val task = taskItem.task

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
        border = colors.cardBorder
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = task.taskName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!task.taskDescription.isNullOrBlank()) {
                        Text(
                            text = task.taskDescription,
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Badges row: Project, Recurrence, Deleted date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!taskItem.projectName.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = colors.cardSurfaceSubtle,
                        border = colors.secondaryPillBorder
                    ) {
                        Text(
                            text = taskItem.projectName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = "Deleted ${formatDeletedTimestamp(task.deletedAt)}",
                    fontSize = 11.sp,
                    color = colors.textMuted
                )
            }

            HorizontalDivider(color = colors.dividerColor)

            // Actions: 1-Tap Restore and Delete Forever
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Delete Forever button
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onDeleteForever() },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Trash,
                            contentDescription = "Delete Forever",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Delete Forever",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // 1-Tap Restore button
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onRestore() },
                    shape = CircleShape,
                    color = colors.actionPillBackground
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Restore,
                            contentDescription = "Restore",
                            tint = colors.actionPillContent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Restore",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.actionPillContent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashedNoteCard(
    noteItem: NoteWithRelatedNames,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val colors = AppTheme.colors
    val note = noteItem.note

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
        border = colors.cardBorder
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = note.title.ifBlank { "Untitled Note" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (note.content.isNotBlank()) {
                    Text(
                        text = note.content,
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Badges row: Project, Task relation, Deleted date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!noteItem.projectName.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = colors.cardSurfaceSubtle,
                        border = colors.secondaryPillBorder
                    ) {
                        Text(
                            text = noteItem.projectName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = "Deleted ${formatDeletedTimestamp(note.deletedAt)}",
                    fontSize = 11.sp,
                    color = colors.textMuted
                )
            }

            HorizontalDivider(color = colors.dividerColor)

            // Actions: 1-Tap Restore and Delete Forever
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Delete Forever button
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onDeleteForever() },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Trash,
                            contentDescription = "Delete Forever",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Delete Forever",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // 1-Tap Restore button
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onRestore() },
                    shape = CircleShape,
                    color = colors.actionPillBackground
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Restore,
                            contentDescription = "Restore",
                            tint = colors.actionPillContent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Restore",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.actionPillContent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTrashView(
    title: String,
    subtitle: String,
    colors: com.example.alivetasks.ui.theme.AppColors
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .background(colors.cardSurfaceSubtle, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ModernIcons.Trash,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

private fun formatDeletedTimestamp(timestamp: Long?): String {
    if (timestamp == null) return "recently"
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / (60 * 1000)
    val hours = minutes / 60
    val days = hours / 24

    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days == 1L -> "yesterday"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}
