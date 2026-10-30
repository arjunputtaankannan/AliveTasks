package com.example.alivetasks.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.ui.UiConstants
import com.example.alivetasks.ui.theme.ThemePreference
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

val PRESET_ACCENT_COLORS = listOf(
    Pair("Slate Navy", "#2B4779"),
    Pair("Ocean Blue", "#2563EB"),
    Pair("Emerald Green", "#059669"),
    Pair("Deep Teal", "#0D9488"),
    Pair("Sunset Orange", "#EA580C"),
    Pair("Crimson Red", "#DC2626"),
    Pair("Royal Indigo", "#4F46E5"),
    Pair("Violet Purple", "#7C3AED"),
    Pair("Obsidian Slate", "#334155"),
    Pair("Warm Amber", "#D97706")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(mainViewModel: MainViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()
    val accentColorHex by mainViewModel.accentColorHex.collectAsStateWithLifecycle()
    val projects by mainViewModel.projects.collectAsStateWithLifecycle()
    val allTasks by mainViewModel.allTasks.collectAsStateWithLifecycle()
    val notes by mainViewModel.notes.collectAsStateWithLifecycle()
    val habits by mainViewModel.habits.collectAsStateWithLifecycle()
    val defaultLaunchTab by mainViewModel.defaultLaunchTab.collectAsStateWithLifecycle()
    val uiAnimationsEnabled by mainViewModel.uiAnimationsEnabled.collectAsStateWithLifecycle()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLaunchTabDialog by remember { mutableStateOf(false) }
    var showAddHabitDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showCustomHexDialog by remember { mutableStateOf(false) }
    var restoreJsonInput by remember { mutableStateOf("") }
    var isProcessingExport by remember { mutableStateOf(false) }

    var showExportVaultDialog by remember { mutableStateOf(false) }
    var showRestoreVaultDialog by remember { mutableStateOf(false) }
    var vaultPassphraseInput by remember { mutableStateOf("") }
    var vaultBytesToRestore by remember { mutableStateOf<ByteArray?>(null) }
    var vaultErrorMessage by remember { mutableStateOf<String?>(null) }

    val vaultFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    vaultBytesToRestore = bytes
                    vaultPassphraseInput = ""
                    vaultErrorMessage = null
                    showRestoreVaultDialog = true
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error reading file: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val todayDateStr = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Settings & Customization",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
        )

        // Offline Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(32.dp)
                )
                Column {
                    Text(
                        text = "100% Offline & Private",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "All data is securely stored on this phone in local SQLite. Zero network calls.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // --- 1. PROFILE & GREETING ---
        Text(
            text = "PROFILE & GREETING",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        val currentUserName by mainViewModel.userName.collectAsStateWithLifecycle()
        var editableName by remember(currentUserName) { mutableStateOf(currentUserName) }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Your Name",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Used to personalize your daily greetings on the Home screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = editableName,
                        onValueChange = { editableName = it },
                        placeholder = { Text("Enter your name (e.g. Arjun)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        onClick = { mainViewModel.updateUserName(editableName) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save")
                    }
                }
            }
        }

        // --- 2. LAUNCH & NAVIGATION ---
        Text(
            text = "LAUNCH & NAVIGATION",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        val defaultLaunchTab by mainViewModel.defaultLaunchTab.collectAsStateWithLifecycle()

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLaunchTabDialog = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Default Tab on App Start", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                text = when (defaultLaunchTab) {
                                    MainViewModel.ENTITY_TODOS -> "Tasks"
                                    MainViewModel.ENTITY_CALENDAR -> "Calendar"
                                    MainViewModel.ENTITY_NOTES -> "Notes"
                                    MainViewModel.ENTITY_PROJECTS -> "Projects"
                                    else -> "Home"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                    Text("Change", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // --- 3. APPEARANCE & THEME ---
        Text(
            text = "APPEARANCE & ACCENT COLOR",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Light / Dark Theme selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showThemeDialog = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Theme Mode", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                text = when (themePreference) {
                                    ThemePreference.LIGHT.value -> "Light"
                                    ThemePreference.DARK.value -> "Dark"
                                    else -> "System Default"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                    Text("Change", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                // Accent Color Selector
                Text(
                    text = "Accent Color (Select or enter Custom Hex):",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(PRESET_ACCENT_COLORS) { (name, hex) ->
                        val isSelected = accentColorHex.equals(hex, ignoreCase = true)
                        val color = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { mainViewModel.updateAccentColorHex(hex) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Custom Hex Input Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(
                                    try { Color(android.graphics.Color.parseColor(accentColorHex)) } catch (e: Exception) { MaterialTheme.colorScheme.primary }
                                )
                        )
                        Text(
                            text = "Current: $accentColorHex",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    OutlinedButton(
                        onClick = { showCustomHexDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Custom Hex", style = MaterialTheme.typography.labelSmall)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                // UI Physics & Dynamic Animations
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Sparkle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "UI Physics & Animations",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "Weighted dock tilt physics, liquid droplet squish, and responsive transitions",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = uiAnimationsEnabled,
                        onCheckedChange = { mainViewModel.updateUiAnimationsEnabled(it) }
                    )
                }
            }
        }

        // --- ZERO-KNOWLEDGE ENCRYPTED CLOUD VAULT (.alivevault) ---
        Text(
            text = "ENCRYPTED CLOUD VAULT (.alivevault)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = "Zero-Knowledge Database Backup",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "AES-256-GCM encrypted binary vault. Unreadable by Google Drive, Dropbox, or any other app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                Button(
                    onClick = {
                        vaultPassphraseInput = ""
                        vaultErrorMessage = null
                        showExportVaultDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Encrypted Cloud Vault (.alivevault)")
                }

                OutlinedButton(
                    onClick = {
                        vaultFilePicker.launch("*/*")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restore from Encrypted Vault (.alivevault)")
                }
            }
        }

        // --- 2. IMPORT & EXPORT (BACKUP & RESTORE) ---
        Text(
            text = "BACKUP, RESTORE & EXPORT",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Export Full Backup (JSON)
                Button(
                    onClick = {
                        coroutineScope.launch {
                            isProcessingExport = true
                            try {
                                val (json, file) = mainViewModel.exportBackupJson()
                                Toast.makeText(context, "Backup saved to: ${file?.name}", Toast.LENGTH_LONG).show()
                                mainViewModel.shareExport("AliveTasks Backup", json)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Export error: ${e.message}", Toast.LENGTH_LONG).show()
                            } finally {
                                isProcessingExport = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Full Backup (JSON & Share)")
                }

                // Restore from Backup (JSON)
                OutlinedButton(
                    onClick = {
                        restoreJsonInput = ""
                        showRestoreDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restore from JSON Backup")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                // Human-readable Text Export
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            isProcessingExport = true
                            try {
                                val (text, file) = mainViewModel.exportReadableText()
                                Toast.makeText(context, "Saved readable text: ${file?.name}", Toast.LENGTH_LONG).show()
                                mainViewModel.shareExport("AliveTasks Summary", text)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                            } finally {
                                isProcessingExport = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Clean Text File (.txt / Markdown)")
                }

                // Excel / CSV Export
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            isProcessingExport = true
                            try {
                                val (csv, file) = mainViewModel.exportTasksCsv()
                                Toast.makeText(context, "Saved CSV: ${file?.name}", Toast.LENGTH_LONG).show()
                                mainViewModel.shareExport("AliveTasks CSV", csv)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                            } finally {
                                isProcessingExport = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Tasks to Excel / Sheets (.csv)")
                }
            }
        }

        // --- 3. DAILY HABITS ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DAILY HABITS",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = { showAddHabitDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Habit")
            }
        }

        if (habits.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No habits tracked yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                    TextButton(onClick = { showAddHabitDialog = true }) {
                        Text("Add your first habit")
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                habits.forEach { habit ->
                    val isDoneToday = habit.lastCompletionDate == todayDateStr
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = { mainViewModel.updateHabitCompletionStatus(habit.id, !isDoneToday) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isDoneToday) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircleOutline,
                                        contentDescription = null,
                                        tint = if (isDoneToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                }

                                Column {
                                    Text(
                                        text = habit.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.LocalFireDepartment,
                                            contentDescription = "Habit streak",
                                            tint = UiConstants.SemanticColors.StreakFire,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${habit.streak} day streak (Best: ${habit.maximumStreak})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { mainViewModel.deleteHabit(habit) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Habit", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // --- 4. STORAGE STATS ---
        Text(
            text = "STORAGE STATS",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Projects", style = MaterialTheme.typography.bodyMedium)
                    Text("${projects.size}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Tasks", style = MaterialTheme.typography.bodyMedium)
                    Text("${allTasks.size} (${allTasks.count { it.task.status == "Done" }} done)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Notes", style = MaterialTheme.typography.bodyMedium)
                    Text("${notes.size}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }

    // --- Custom Hex Color Dialog ---
    if (showCustomHexDialog) {
        var inputHex by remember { mutableStateOf(accentColorHex) }
        var hexError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCustomHexDialog = false },
            title = { Text("Custom Accent Color") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Enter any valid Hex color code (e.g. #007AFF, #10B981, #FF5722):", style = MaterialTheme.typography.bodySmall)

                    OutlinedTextField(
                        value = inputHex,
                        onValueChange = {
                            inputHex = it
                            hexError = null
                        },
                        label = { Text("Color Hex") },
                        isError = hexError != null,
                        supportingText = hexError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Preview Swatch
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val previewColor = remember(inputHex) {
                            try { Color(android.graphics.Color.parseColor(inputHex.trim())) } catch (e: Exception) { Color.Transparent }
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(previewColor)
                                .border(1.dp, Color.Gray, CircleShape)
                        )
                        Text(
                            text = if (previewColor != Color.Transparent) "Live Color Preview" else "Invalid hex code",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = inputHex.trim()
                        try {
                            android.graphics.Color.parseColor(trimmed)
                            mainViewModel.updateAccentColorHex(trimmed)
                            showCustomHexDialog = false
                            Toast.makeText(context, "Theme color updated!", Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            hexError = "Please enter a valid Hex code starting with #"
                        }
                    }
                ) {
                    Text("Apply Color")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomHexDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // --- Restore Dialog ---
    if (showRestoreDialog) {
        var restoreStatus by remember { mutableStateOf<String?>(null) }
        var isRestoring by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore From JSON Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste the JSON backup text below to restore your projects, tasks, notes, and habits:",
                        style = MaterialTheme.typography.bodySmall
                    )

                    OutlinedTextField(
                        value = restoreJsonInput,
                        onValueChange = { restoreJsonInput = it },
                        placeholder = { Text("Paste JSON here...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 200.dp),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (restoreStatus != null) {
                        Text(
                            text = restoreStatus!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = restoreJsonInput.isNotBlank() && !isRestoring,
                    onClick = {
                        coroutineScope.launch {
                            isRestoring = true
                            try {
                                val result = mainViewModel.restoreFromJson(restoreJsonInput.trim())
                                restoreStatus = result
                                Toast.makeText(context, result, Toast.LENGTH_LONG).show()
                                showRestoreDialog = false
                            } catch (e: Exception) {
                                restoreStatus = "Restore failed: ${e.message}"
                            } finally {
                                isRestoring = false
                            }
                        }
                    }
                ) {
                    Text(if (isRestoring) "Restoring..." else "Restore Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // --- Theme Dialog ---
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Choose Theme Mode") },
            text = {
                Column {
                    listOf(
                        Pair(ThemePreference.SYSTEM.value, "System Default"),
                        Pair(ThemePreference.LIGHT.value, "Light"),
                        Pair(ThemePreference.DARK.value, "Dark")
                    ).forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    mainViewModel.updateThemePreference(value)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = themePreference == value,
                                onClick = {
                                    mainViewModel.updateThemePreference(value)
                                    showThemeDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Add Habit Dialog
    if (showAddHabitDialog) {
        var habitName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddHabitDialog = false },
            title = { Text("New Daily Habit") },
            text = {
                OutlinedTextField(
                    value = habitName,
                    onValueChange = { habitName = it },
                    label = { Text("Habit Name (e.g. Read 20 mins)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (habitName.isNotBlank()) {
                            mainViewModel.insertHabit(habitName.trim())
                            showAddHabitDialog = false
                        }
                    }
                ) {
                    Text("Add Habit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabitDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Default Launch Tab Dialog
    if (showLaunchTabDialog) {
        val tabOptions = listOf(
            Triple("Home", Icons.Filled.Home, MainViewModel.ENTITY_HOME),
            Triple("Tasks", Icons.Filled.CheckCircle, MainViewModel.ENTITY_TODOS),
            Triple("Calendar", Icons.Filled.CalendarMonth, MainViewModel.ENTITY_CALENDAR),
            Triple("Notes", Icons.AutoMirrored.Filled.Notes, MainViewModel.ENTITY_NOTES),
            Triple("Projects", Icons.Filled.Folder, MainViewModel.ENTITY_PROJECTS)
        )
        AlertDialog(
            onDismissRequest = { showLaunchTabDialog = false },
            title = { Text("Choose Default Tab on Launch") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tabOptions.forEach { (label, icon, route) ->
                        val isSelected = defaultLaunchTab == route
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                                .clickable {
                                    mainViewModel.setDefaultLaunchTab(route)
                                    showLaunchTabDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLaunchTabDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Export Encrypted Cloud Vault Dialog
    if (showExportVaultDialog) {
        AlertDialog(
            onDismissRequest = { showExportVaultDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Export Encrypted Cloud Vault", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a Master Passphrase to encrypt your entire database with AES-256-GCM. You will need this passphrase to restore your data on any device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    OutlinedTextField(
                        value = vaultPassphraseInput,
                        onValueChange = {
                            vaultPassphraseInput = it
                            vaultErrorMessage = null
                        },
                        label = { Text("Master Passphrase") },
                        placeholder = { Text("Enter passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (vaultErrorMessage != null) {
                        Text(
                            text = vaultErrorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (vaultPassphraseInput.length < 4) {
                            vaultErrorMessage = "Passphrase must be at least 4 characters"
                        } else {
                            coroutineScope.launch {
                                try {
                                    val (file, fileName) = mainViewModel.exportEncryptedVault(vaultPassphraseInput)
                                    showExportVaultDialog = false
                                    Toast.makeText(context, "Encrypted vault created: $fileName", Toast.LENGTH_LONG).show()
                                    if (file != null) {
                                        mainViewModel.shareVaultFile(file)
                                    }
                                } catch (e: Exception) {
                                    vaultErrorMessage = "Export failed: ${e.message}"
                                }
                            }
                        }
                    }
                ) {
                    Text("Encrypt & Export")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportVaultDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Restore Encrypted Cloud Vault Dialog
    if (showRestoreVaultDialog && vaultBytesToRestore != null) {
        AlertDialog(
            onDismissRequest = {
                showRestoreVaultDialog = false
                vaultBytesToRestore = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Decrypt & Restore Vault", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter the Master Passphrase used when creating this .alivevault backup to authenticate and restore all database contents.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    OutlinedTextField(
                        value = vaultPassphraseInput,
                        onValueChange = {
                            vaultPassphraseInput = it
                            vaultErrorMessage = null
                        },
                        label = { Text("Master Passphrase") },
                        placeholder = { Text("Enter passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (vaultErrorMessage != null) {
                        Text(
                            text = vaultErrorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (vaultPassphraseInput.isBlank()) {
                            vaultErrorMessage = "Passphrase cannot be empty"
                        } else {
                            coroutineScope.launch {
                                try {
                                    val resultMsg = mainViewModel.restoreFromEncryptedVault(
                                        vaultBytesToRestore!!,
                                        vaultPassphraseInput
                                    )
                                    showRestoreVaultDialog = false
                                    vaultBytesToRestore = null
                                    Toast.makeText(context, resultMsg, Toast.LENGTH_LONG).show()
                                } catch (e: Exception) {
                                    vaultErrorMessage = "Decryption failed: Incorrect passphrase or corrupted vault file"
                                }
                            }
                        }
                    }
                ) {
                    Text("Decrypt & Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRestoreVaultDialog = false
                    vaultBytesToRestore = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}
