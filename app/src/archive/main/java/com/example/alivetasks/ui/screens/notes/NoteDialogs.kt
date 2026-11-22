package com.example.alivetasks.ui.screens.notes

import android.widget.Toast
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alivetasks.data.crypto.VaultCryptoManager
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.TaskWithRelatedNames
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.theme.AppTheme
import java.util.Calendar

@Composable
fun NoteReminderScheduleDialog(
    reminderMode: String,
    onReminderModeChange: (String) -> Unit,
    reminderTimeMillis: Long?,
    onReminderTimeChange: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    NoteReminderTray(reminderMode, onReminderModeChange, reminderTimeMillis, onReminderTimeChange, onDismiss)
}

@Composable
private fun NoteReminderTray(
    reminderMode: String,
    onReminderModeChange: (String) -> Unit,
    reminderTimeMillis: Long?,
    onReminderTimeChange: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedPreset by remember { mutableStateOf<String?>(null) }
    var currentMode by remember { mutableStateOf(reminderMode) }
    var currentTimeMillis by remember { mutableStateOf(reminderTimeMillis) }
    val tonight8Pm = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
    }
    val presets = listOf(
        Triple("15 min", "15m", 15 * 60_000L),
        Triple("1 hour", "1h", 60 * 60_000L),
        Triple("Tonight", "tonight", 0L)
    )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(NotesTokens.Scrim), contentAlignment = Alignment.BottomCenter) {
            NotesSheetShell("Reminder", "Choose an alert and time", onDismiss, scrollable = true) {
                Text("ALERT TYPE", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(NotesTokens.Space11)).background(NotesTokens.SurfaceRaised).padding(NotesTokens.Space3), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
                    listOf(
                        Triple(ReminderManager.MODE_NOTIFICATION, "Notification", ModernIcons.Bell),
                        Triple(ReminderManager.MODE_ALARM, "Alarm", ModernIcons.Clock),
                        Triple(ReminderManager.MODE_CALL, "Call", ModernIcons.Phone)
                    ).forEach { (mode, label, icon) ->
                        val selected = currentMode == mode
                        Surface(Modifier.weight(1f).heightIn(min = NotesTokens.Space40).clip(RoundedCornerShape(NotesTokens.Space9)).clickable { currentMode = mode; onReminderModeChange(mode) }, color = if (selected) NotesTokens.TextPrimary else Color.Transparent, shape = RoundedCornerShape(NotesTokens.Space9)) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = NotesTokens.Space3, vertical = NotesTokens.Space7), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, null, tint = if (selected) NotesTokens.Background else NotesTokens.TextSecondary, modifier = Modifier.size(NotesTokens.Space13))
                                Spacer(Modifier.width(NotesTokens.Space3))
                                Text(label, color = if (selected) NotesTokens.Background else NotesTokens.TextSecondary, fontSize = NotesTokens.Type9_5, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Text("QUICK TIMES", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type10, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                    presets.forEach { (label, key, delayMillis) ->
                        val time = if (key == "tonight") tonight8Pm else System.currentTimeMillis() + delayMillis
                        val selected = selectedPreset == key
                        FilterChip(
                            selected = selected,
                            onClick = { selectedPreset = key; currentTimeMillis = time; onReminderTimeChange(time) },
                            label = { Text(label, fontSize = NotesTokens.Type10, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NotesTokens.TextPrimary, selectedLabelColor = NotesTokens.Background)
                        )
                    }
                }
                Surface(
                    Modifier.fillMaxWidth().heightIn(min = NotesTokens.Space48).clip(RoundedCornerShape(NotesTokens.Space12)).clickable {
                        val current = Calendar.getInstance().apply { currentTimeMillis?.let { timeInMillis = it } }
                        android.app.DatePickerDialog(context, { _, year, month, day ->
                            val selectedDate = Calendar.getInstance().apply { set(Calendar.YEAR, year); set(Calendar.MONTH, month); set(Calendar.DAY_OF_MONTH, day) }
                            android.app.TimePickerDialog(context, { _, hour, minute ->
                                selectedDate.set(Calendar.HOUR_OF_DAY, hour); selectedDate.set(Calendar.MINUTE, minute); selectedDate.set(Calendar.SECOND, 0); selectedDate.set(Calendar.MILLISECOND, 0)
                                if (selectedDate.timeInMillis <= System.currentTimeMillis()) Toast.makeText(context, "Choose a future date and time", Toast.LENGTH_SHORT).show()
                                else { selectedPreset = "custom"; currentTimeMillis = selectedDate.timeInMillis; onReminderTimeChange(selectedDate.timeInMillis) }
                            }, current.get(Calendar.HOUR_OF_DAY), current.get(Calendar.MINUTE), false).show()
                        }, current.get(Calendar.YEAR), current.get(Calendar.MONTH), current.get(Calendar.DAY_OF_MONTH)).apply { datePicker.minDate = System.currentTimeMillis() }.show()
                    }, color = NotesTokens.SurfaceRaised, shape = RoundedCornerShape(NotesTokens.Space12)
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = NotesTokens.Space12, vertical = NotesTokens.Space10), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8), verticalAlignment = Alignment.CenterVertically) {
                        Icon(ModernIcons.Clock, null, tint = NotesTokens.AccentBlue, modifier = Modifier.size(NotesTokens.Space16))
                        Text(currentTimeMillis?.let { java.text.SimpleDateFormat("EEE, MMM d, yyyy · h:mm a", java.util.Locale.getDefault()).format(java.util.Date(it)) } ?: "Choose date and time", color = if (currentTimeMillis == null) NotesTokens.TextSecondary else NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.KeyboardArrowDown, null, tint = NotesTokens.TextTertiary, modifier = Modifier.size(NotesTokens.Space16))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space8)) {
                    OutlinedButton(onClick = { currentTimeMillis = null; selectedPreset = null; onReminderTimeChange(null); onDismiss() }, modifier = Modifier.weight(1f).heightIn(min = NotesTokens.Space44)) { Text("Clear") }
                    Button(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = NotesTokens.Space44), colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)) { Text("Done") }
                }
            }
        }
    }
}

@Composable
private fun NoteReminderScheduleDialogLegacy(
    reminderMode: String,
    onReminderModeChange: (String) -> Unit,
    reminderTimeMillis: Long?,
    onReminderTimeChange: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val reminderDialogView = LocalView.current
    val colors = AppTheme.colors
    var selectedPreset by remember { mutableStateOf<String?>(null) }
    var currentMode by remember { mutableStateOf(reminderMode) }
    var currentTimeMillis by remember { mutableStateOf(reminderTimeMillis) }

    val in5Seconds = remember { System.currentTimeMillis() + 5_000L }
    val in15Minutes = remember { System.currentTimeMillis() + 15 * 60_000L }
    val in1Hour = remember { System.currentTimeMillis() + 60 * 60 * 1000L }
    val tonight8Pm = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis
    }

    AlertDialog(
        modifier = Modifier.fillMaxWidth(),
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = NotesTokens.Surface,
        tonalElevation = 0.dp,
        title = {
            SideEffect {
                (reminderDialogView.parent as? DialogWindowProvider)?.window?.let { window ->
                    window.setGravity(Gravity.BOTTOM)
                    window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val dialogIcon = when (currentMode) {
                    ReminderManager.MODE_ALARM -> ModernIcons.Clock
                    ReminderManager.MODE_CALL -> ModernIcons.Phone
                    else -> ModernIcons.Bell
                }
                Icon(
                    imageVector = dialogIcon,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text("Note Reminder & Alert", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "ALERT TYPE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.outline
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val modes = listOf(
                            Triple(ReminderManager.MODE_NOTIFICATION, "Notification", ModernIcons.Bell),
                            Triple(ReminderManager.MODE_ALARM, "Alarm", ModernIcons.Clock),
                            Triple(ReminderManager.MODE_CALL, "Call Alert", ModernIcons.Phone)
                        )

                        modes.forEach { (mode, label, icon) ->
                            val isSelected = currentMode == mode
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable {
                                        currentMode = mode
                                        onReminderModeChange(mode)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 7.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "QUICK PRESETS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.outline
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val is5sSelected = selectedPreset == "5s" || (currentTimeMillis != null && Math.abs(currentTimeMillis!! - in5Seconds) < 4_000L)
                    FilterChip(
                        selected = is5sSelected,
                        onClick = {
                            selectedPreset = "5s"
                            val time = System.currentTimeMillis() + 5_000L
                            currentTimeMillis = time
                            onReminderTimeChange(time)
                        },
                        label = { Text("In 5s", fontSize = 11.sp) }
                    )
                    val is15mSelected = selectedPreset == "15m" || (currentTimeMillis != null && Math.abs(currentTimeMillis!! - in15Minutes) < 60_000L)
                    FilterChip(
                        selected = is15mSelected,
                        onClick = {
                            selectedPreset = "15m"
                            val time = System.currentTimeMillis() + 15 * 60_000L
                            currentTimeMillis = time
                            onReminderTimeChange(time)
                        },
                        label = { Text("15m", fontSize = 11.sp) }
                    )
                    val is1HourSelected = selectedPreset == "1h" || (currentTimeMillis != null && Math.abs(currentTimeMillis!! - in1Hour) < 120_000L)
                    FilterChip(
                        selected = is1HourSelected,
                        onClick = {
                            selectedPreset = "1h"
                            val time = System.currentTimeMillis() + 3600_000L
                            currentTimeMillis = time
                            onReminderTimeChange(time)
                        },
                        label = { Text("1h", fontSize = 11.sp) }
                    )
                    val isTonightSelected = selectedPreset == "tonight" || (currentTimeMillis != null && currentTimeMillis == tonight8Pm)
                    FilterChip(
                        selected = isTonightSelected,
                        onClick = {
                            selectedPreset = "tonight"
                            currentTimeMillis = tonight8Pm
                            onReminderTimeChange(tonight8Pm)
                        },
                        label = { Text("Tonight", fontSize = 11.sp) }
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val current = Calendar.getInstance().apply {
                                currentTimeMillis?.let { timeInMillis = it }
                            }
                            android.app.DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    val selectedDate = Calendar.getInstance().apply {
                                        set(Calendar.YEAR, year)
                                        set(Calendar.MONTH, month)
                                        set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    }
                                    android.app.TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            selectedDate.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                            selectedDate.set(Calendar.MINUTE, minute)
                                            selectedDate.set(Calendar.SECOND, 0)
                                            selectedDate.set(Calendar.MILLISECOND, 0)
                                            if (selectedDate.timeInMillis <= System.currentTimeMillis()) {
                                                Toast.makeText(context, "Choose a future date and time", Toast.LENGTH_SHORT).show()
                                            } else {
                                                selectedPreset = "custom"
                                                currentTimeMillis = selectedDate.timeInMillis
                                                onReminderTimeChange(selectedDate.timeInMillis)
                                            }
                                        },
                                        current.get(Calendar.HOUR_OF_DAY),
                                        current.get(Calendar.MINUTE),
                                        false
                                    ).show()
                                },
                                current.get(Calendar.YEAR),
                                current.get(Calendar.MONTH),
                                current.get(Calendar.DAY_OF_MONTH)
                            ).apply {
                                datePicker.minDate = System.currentTimeMillis()
                            }.show()
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (currentTimeMillis != null) {
                                java.text.SimpleDateFormat("EEE, MMM d, yyyy • h:mm a", java.util.Locale.getDefault())
                                    .format(java.util.Date(currentTimeMillis!!))
                            } else "Pick custom time...",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (currentTimeMillis != null) FontWeight.Bold else FontWeight.Normal,
                                color = if (currentTimeMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        )
                        Icon(
                            imageVector = ModernIcons.Clock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                currentTimeMillis = null
                selectedPreset = null
                onReminderTimeChange(null)
                onDismiss()
            }) {
                Text("Clear", color = MaterialTheme.colorScheme.error)
            }
        }
    )
}

@Composable
fun ProjectPickerDialog(
    projects: List<Project>,
    allTasks: List<TaskWithRelatedNames>,
    selectedProjectId: String?,
    onSelectProject: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var projectSearchQuery by remember { mutableStateOf("") }
    val filteredProjects = remember(projects, projectSearchQuery) {
        if (projectSearchQuery.isBlank()) projects
        else projects.filter {
            it.name.contains(projectSearchQuery, ignoreCase = true) ||
            (it.description?.contains(projectSearchQuery, ignoreCase = true) == true)
        }
    }
    val projectListState = rememberLazyListState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = ModernIcons.RoundedFolder,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Link Project",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.textPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (projects.size >= 4) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Search,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = colors.textSecondary
                            )
                            BasicTextField(
                                value = projectSearchQuery,
                                onValueChange = { projectSearchQuery = it },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.textPrimary),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { innerTextField ->
                                    if (projectSearchQuery.isEmpty()) {
                                        Text(
                                            "Search projects...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textMuted
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                        }
                    }
                }

                LazyColumn(
                    state = projectListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .simpleVerticalScrollbar(
                            state = projectListState,
                            color = colors.textSecondary.copy(alpha = 0.4f)
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Modernized Independent Note Card
                    item {
                        val isSelected = selectedProjectId == null
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) colors.cardSurfaceSubtle else colors.secondaryPillBackground,
                            border = if (isSelected) colors.cardBorder else colors.secondaryPillBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectProject(null)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Sparkle,
                                    contentDescription = null,
                                    tint = if (isSelected) colors.textPrimary else colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Independent Note",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "General note not linked to any project",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = ModernIcons.Check,
                                        contentDescription = "Selected",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Project Items
                    items(filteredProjects, key = { it.id }) { proj ->
                        val isSelected = selectedProjectId == proj.id
                        val projTaskCount = allTasks.count { it.task.projectId == proj.id }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) colors.actionPillBackground else colors.secondaryPillBackground,
                            border = if (isSelected) null else colors.secondaryPillBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectProject(proj.id)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = ProjectIcons.getIcon(proj.iconName, proj.name, proj.description),
                                    contentDescription = null,
                                    tint = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = proj.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (!proj.description.isNullOrBlank()) proj.description else "$projTaskCount tasks",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) colors.actionPillMutedContent else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = ModernIcons.Check,
                                        contentDescription = "Selected",
                                        tint = colors.actionPillContent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        },
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun TaskPickerDialog(
    allTasks: List<TaskWithRelatedNames>,
    selectedTaskId: String?,
    onSelectTask: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var taskSearchQuery by remember { mutableStateOf("") }
    val filteredTasks = remember(allTasks, taskSearchQuery) {
        if (taskSearchQuery.isBlank()) allTasks
        else allTasks.filter {
            it.task.taskName.contains(taskSearchQuery, ignoreCase = true) ||
            (it.projectName?.contains(taskSearchQuery, ignoreCase = true) == true)
        }
    }
    val taskListState = rememberLazyListState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = ModernIcons.RoundedTasks,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Link Task",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.textPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (allTasks.size >= 4) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Search,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = colors.textSecondary
                            )
                            BasicTextField(
                                value = taskSearchQuery,
                                onValueChange = { taskSearchQuery = it },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.textPrimary),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { innerTextField ->
                                    if (taskSearchQuery.isEmpty()) {
                                        Text(
                                            "Search tasks...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textMuted
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                        }
                    }
                }

                LazyColumn(
                    state = taskListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .simpleVerticalScrollbar(
                            state = taskListState,
                            color = colors.textSecondary.copy(alpha = 0.4f)
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Modernized Independent Note Card
                    item {
                        val isSelected = selectedTaskId == null
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) colors.cardSurfaceSubtle else colors.secondaryPillBackground,
                            border = if (isSelected) colors.cardBorder else colors.secondaryPillBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectTask(null)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.RoundedNote,
                                    contentDescription = null,
                                    tint = if (isSelected) colors.textPrimary else colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Standalone Note",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "General note not linked to any task",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = ModernIcons.Check,
                                        contentDescription = "Selected",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Task Items
                    items(filteredTasks, key = { it.task.id }) { t ->
                        val isSelected = selectedTaskId == t.task.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) colors.actionPillBackground else colors.secondaryPillBackground,
                            border = if (isSelected) null else colors.secondaryPillBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectTask(t.task.id)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.RoundedTasks,
                                    contentDescription = null,
                                    tint = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t.task.taskName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subtext = if (!t.projectName.isNullOrBlank()) {
                                        "${t.projectName} • ${t.task.dueStartDate ?: "No date"}"
                                    } else {
                                        t.task.dueStartDate ?: "No due date"
                                    }
                                    Text(
                                        text = subtext,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) colors.actionPillMutedContent else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = ModernIcons.Check,
                                        contentDescription = "Selected",
                                        tint = colors.actionPillContent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        },
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun SetVaultPinDialog(
    onDismiss: () -> Unit,
    onPinSet: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(ModernIcons.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Set Vault PIN", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Create a 4-digit PIN to protect private notes. You’ll use it whenever you open a locked note.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) { pin = it; errorText = null } },
                    label = { Text("Enter 4-digit PIN") },
                    placeholder = { Text("••••") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) { confirmPin = it; errorText = null } },
                    label = { Text("Confirm PIN") },
                    placeholder = { Text("••••") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pin.length < 4) {
                        errorText = "PIN must be at least 4 digits"
                    } else if (pin != confirmPin) {
                        errorText = "PINs do not match"
                    } else {
                        VaultCryptoManager.setVaultPin(context, pin)
                        Toast.makeText(context, "Vault PIN created successfully!", Toast.LENGTH_SHORT).show()
                        onPinSet()
                    }
                }
            ) {
                Text("Set PIN & Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun UnlockVaultPinDialog(
    title: String = "Open locked note",
    description: String = "Enter your PIN to open this note.",
    confirmLabel: String = "Open note",
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(ModernIcons.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                            pin = it
                            errorText = null
                        }
                    },
                    label = { Text("PIN") },
                    placeholder = { Text("••••") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (VaultCryptoManager.verifyVaultPin(context, pin)) {
                        onUnlocked()
                    } else {
                        errorText = "Incorrect PIN. Try again."
                    }
                }
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
