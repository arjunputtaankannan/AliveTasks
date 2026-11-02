package com.example.alivetasks.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import com.example.alivetasks.ui.theme.AppTheme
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

    val colors = AppTheme.colors
    val todayDateStr = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "Settings",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            color = colors.textPrimary
        )

        // Offline Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
            border = colors.cardBorder
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(colors.cardSurfaceSubtle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "100% Offline & Private",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "All data is securely stored on this phone in local SQLite. Zero network calls.",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // --- 1. PROFILE & GREETING ---
        Text(
            text = "PROFILE & GREETING",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = colors.textMuted
        )

        val currentUserName by mainViewModel.userName.collectAsStateWithLifecycle()
        var editableName by remember(currentUserName) { mutableStateOf(currentUserName) }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
            border = colors.cardBorder
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Your Name",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Used to personalize your daily greetings on the Home screen.",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier.weight(1f)
                    ) {
                        TextField(
                            value = editableName,
                            onValueChange = { editableName = it },
                            placeholder = { Text("Enter your name (e.g. Arjun)", fontSize = 13.sp, color = colors.textMuted) },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.actionPillBackground,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { mainViewModel.updateUserName(editableName) }
                    ) {
                        Text(
                            text = "Save",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.actionPillContent,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // --- 2. LAUNCH & NAVIGATION ---
        Text(
            text = "LAUNCH & NAVIGATION",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = colors.textMuted
        )

        val defaultLaunchTab by mainViewModel.defaultLaunchTab.collectAsStateWithLifecycle()

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
            border = colors.cardBorder
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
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
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(colors.cardSurfaceSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(ModernIcons.RoundedHome, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text("Default Tab on App Start", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                            Text(
                                text = when (defaultLaunchTab) {
                                    MainViewModel.ENTITY_TODOS -> "Tasks"
                                    MainViewModel.ENTITY_CALENDAR -> "Calendar"
                                    MainViewModel.ENTITY_NOTES -> "Notes"
                                    MainViewModel.ENTITY_PROJECTS -> "Projects"
                                    else -> "Home"
                                },
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder
                    ) {
                        Text(
                            text = "Change",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // --- 3. APPEARANCE & THEME ---
        Text(
            text = "APPEARANCE & ACCENT COLOR",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = colors.textMuted
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
            border = colors.cardBorder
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
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(colors.cardSurfaceSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text("Theme Mode", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                            Text(
                                text = when (themePreference) {
                                    ThemePreference.LIGHT.value -> "Light"
                                    ThemePreference.DARK.value -> "Dark"
                                    else -> "System Default"
                                },
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder
                    ) {
                        Text(
                            text = "Change",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                HorizontalDivider(color = colors.dividerColor)

                // Accent Color Selector
                Text(
                    text = "Accent Color (Select or enter Custom Hex):",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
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
                                    color = if (isSelected) colors.textPrimary else Color.Transparent,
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
                                    try { Color(android.graphics.Color.parseColor(accentColorHex)) } catch (e: Exception) { colors.actionPillBackground }
                                )
                        )
                        Text(
                            text = "Current: $accentColorHex",
                            fontSize = 12.sp,
                            color = colors.textMuted
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showCustomHexDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.textPrimary)
                            Text("Custom Hex", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        }
                    }
                }

                HorizontalDivider(color = colors.dividerColor)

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
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(colors.cardSurfaceSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = ModernIcons.Sparkle,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "UI Physics & Animations",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Weighted dock tilt physics, liquid droplet squish, and responsive transitions",
                                fontSize = 12.sp,
                                color = colors.textSecondary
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
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = colors.textMuted
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
            border = colors.cardBorder
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(colors.cardSurfaceSubtle, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Zero-Knowledge Database Backup",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "AES-256-GCM encrypted binary vault. Unreadable by cloud drives.",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                }

                HorizontalDivider(color = colors.dividerColor)

                Surface(
                    shape = CircleShape,
                    color = colors.actionPillBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable {
                            vaultPassphraseInput = ""
                            vaultErrorMessage = null
                            showExportVaultDialog = true
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(ModernIcons.Lock, contentDescription = null, tint = colors.actionPillContent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export Encrypted Cloud Vault (.alivevault)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.actionPillContent
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colors.secondaryPillBackground,
                    border = colors.secondaryPillBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable {
                            vaultFilePicker.launch("*/*")
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Restore from Encrypted Vault (.alivevault)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        // --- 2. IMPORT & EXPORT (BACKUP & RESTORE) ---
        Text(
            text = "BACKUP, RESTORE & EXPORT",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = colors.textMuted
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
            border = colors.cardBorder
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Export Full Backup (JSON)
                Surface(
                    shape = CircleShape,
                    color = colors.actionPillBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable {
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
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = colors.actionPillContent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export Full Backup (JSON & Share)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.actionPillContent
                        )
                    }
                }

                // Restore from Backup (JSON)
                Surface(
                    shape = CircleShape,
                    color = colors.secondaryPillBackground,
                    border = colors.secondaryPillBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable {
                            restoreJsonInput = ""
                            showRestoreDialog = true
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Restore from JSON Backup",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                }

                HorizontalDivider(color = colors.dividerColor)

                // Human-readable Text Export
                Surface(
                    shape = CircleShape,
                    color = colors.secondaryPillBackground,
                    border = colors.secondaryPillBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable {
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
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export Clean Text File (.txt / Markdown)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                }

                // Excel / CSV Export
                Surface(
                    shape = CircleShape,
                    color = colors.secondaryPillBackground,
                    border = colors.secondaryPillBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable {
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
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export Tasks to Excel / Sheets (.csv)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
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
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = colors.textMuted
            )
            Surface(
                shape = CircleShape,
                color = colors.actionPillBackground,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { showAddHabitDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(ModernIcons.RoundedPlus, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.actionPillContent)
                    Text("New Habit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.actionPillContent)
                }
            }
        }

        if (habits.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
                border = colors.cardBorder
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("No habits tracked yet", fontSize = 13.sp, color = colors.textMuted)
                    Surface(
                        shape = CircleShape,
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showAddHabitDialog = true }
                    ) {
                        Text(
                            text = "Add your first habit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                habits.forEach { habit ->
                    val isDoneToday = habit.lastCompletionDate == todayDateStr
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
                        border = colors.cardBorder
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
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(if (isDoneToday) colors.actionPillBackground else colors.cardSurfaceSubtle, CircleShape)
                                        .clip(CircleShape)
                                        .clickable { mainViewModel.updateHabitCompletionStatus(habit.id, !isDoneToday) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isDoneToday) ModernIcons.Check else ModernIcons.RoundedFlame,
                                        contentDescription = null,
                                        tint = if (isDoneToday) colors.actionPillContent else colors.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = habit.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            ModernIcons.RoundedFlame,
                                            contentDescription = "Habit streak",
                                            tint = UiConstants.SemanticColors.StreakFire,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${habit.streak} day streak (Best: ${habit.maximumStreak})",
                                            fontSize = 11.sp,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(colors.cardSurfaceSubtle, CircleShape)
                                    .clip(CircleShape)
                                    .clickable { mainViewModel.deleteHabit(habit) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(ModernIcons.Trash, contentDescription = "Delete Habit", tint = colors.textMuted, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // --- 4. STORAGE STATS ---
        Text(
            text = "STORAGE STATS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = colors.textMuted
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
            border = colors.cardBorder
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Projects", fontSize = 13.sp, color = colors.textSecondary)
                    Text("${projects.size}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }
                HorizontalDivider(color = colors.dividerColor)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Tasks", fontSize = 13.sp, color = colors.textSecondary)
                    Text("${allTasks.size} (${allTasks.count { it.task.status == "Done" }} done)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }
                HorizontalDivider(color = colors.dividerColor)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Notes", fontSize = 13.sp, color = colors.textSecondary)
                    Text("${notes.size}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── DEV: Load Mock Data ─────────────────────────────────
        var seedDone by remember { mutableStateOf(false) }
        Text(
            text = "DEVELOPER",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colors.cardBackground,
            border = colors.cardBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        if (!seedDone) {
                            mainViewModel.seedMockData()
                            seedDone = true
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = ModernIcons.Sparkle,
                    contentDescription = null,
                    tint = if (seedDone) Color(0xFF10B981) else colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (seedDone) "Mock data added!" else "Load mock data",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (seedDone) Color(0xFF10B981) else colors.textPrimary
                    )
                    Text(
                        text = "Adds sample tasks, habits, projects & notes",
                        fontSize = 12.sp,
                        color = colors.textMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }

    // --- Custom Hex Color Dialog ---
    if (showCustomHexDialog) {
        var inputHex by remember { mutableStateOf(accentColorHex) }
        var hexError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCustomHexDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = { Text("Custom Accent Color", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Enter any valid Hex color code (e.g. #007AFF, #10B981, #FF5722):", fontSize = 12.sp, color = colors.textSecondary)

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
                        shape = RoundedCornerShape(14.dp),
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
                                .border(1.dp, colors.cardBorder.brush, CircleShape)
                        )
                        Text(
                            text = if (previewColor != Color.Transparent) "Live Color Preview" else "Invalid hex code",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.actionPillBackground, contentColor = colors.actionPillContent),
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
                    Text("Apply Color", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomHexDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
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
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = { Text("Restore From JSON Backup", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste the JSON backup text below to restore your projects, tasks, notes, and habits:",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )

                    OutlinedTextField(
                        value = restoreJsonInput,
                        onValueChange = { restoreJsonInput = it },
                        placeholder = { Text("Paste JSON here...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 200.dp),
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (restoreStatus != null) {
                        Text(
                            text = restoreStatus!!,
                            fontSize = 12.sp,
                            color = colors.textPrimary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.actionPillBackground, contentColor = colors.actionPillContent),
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
                    Text(if (isRestoring) "Restoring..." else "Restore Data", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // --- Theme Dialog ---
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = { Text("Choose Theme Mode", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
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
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    mainViewModel.updateThemePreference(value)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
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
                            Text(label, fontSize = 14.sp, fontWeight = if (themePreference == value) FontWeight.Bold else FontWeight.Normal, color = colors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = colors.textSecondary)
                }
            }
        )
    }

    // Add Habit Dialog
    if (showAddHabitDialog) {
        var habitName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddHabitDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = { Text("New Daily Habit", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = habitName,
                    onValueChange = { habitName = it },
                    label = { Text("Habit Name (e.g. Read 20 mins)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.actionPillBackground, contentColor = colors.actionPillContent),
                    onClick = {
                        if (habitName.isNotBlank()) {
                            mainViewModel.insertHabit(habitName.trim())
                            showAddHabitDialog = false
                        }
                    }
                ) {
                    Text("Add Habit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabitDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Default Launch Tab Dialog
    if (showLaunchTabDialog) {
        val tabOptions = listOf(
            Triple("Home", ModernIcons.RoundedHome, MainViewModel.ENTITY_HOME),
            Triple("Tasks", ModernIcons.RoundedTasks, MainViewModel.ENTITY_TODOS),
            Triple("Calendar", ModernIcons.RoundedCalendar, MainViewModel.ENTITY_CALENDAR),
            Triple("Notes", ModernIcons.RoundedNote, MainViewModel.ENTITY_NOTES),
            Triple("Projects", ModernIcons.RoundedFolder, MainViewModel.ENTITY_PROJECTS)
        )
        AlertDialog(
            onDismissRequest = { showLaunchTabDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = { Text("Choose Default Tab on Launch", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tabOptions.forEach { (label, icon, route) ->
                        val isSelected = defaultLaunchTab == route
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) colors.actionPillBackground else colors.secondaryPillBackground,
                            border = if (isSelected) null else colors.secondaryPillBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable {
                                    mainViewModel.setDefaultLaunchTab(route)
                                    showLaunchTabDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) colors.actionPillContent else colors.textPrimary
                                    )
                                }
                                if (isSelected) {
                                    Icon(ModernIcons.Check, contentDescription = null, tint = colors.actionPillContent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLaunchTabDialog = false }) {
                    Text("Close", color = colors.textSecondary)
                }
            }
        )
    }

    // Export Encrypted Cloud Vault Dialog
    if (showExportVaultDialog) {
        AlertDialog(
            onDismissRequest = { showExportVaultDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(ModernIcons.Lock, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    Text("Export Encrypted Cloud Vault", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = colors.textPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a Master Passphrase to encrypt your entire database with AES-256-GCM. You will need this passphrase to restore your data on any device.",
                        fontSize = 12.sp,
                        color = colors.textSecondary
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (vaultErrorMessage != null) {
                        Text(
                            text = vaultErrorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.actionPillBackground, contentColor = colors.actionPillContent),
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
                    Text("Encrypt & Export", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportVaultDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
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
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    Text("Decrypt & Restore Vault", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = colors.textPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter the Master Passphrase used when creating this .alivevault backup to authenticate and restore all database contents.",
                        fontSize = 12.sp,
                        color = colors.textSecondary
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (vaultErrorMessage != null) {
                        Text(
                            text = vaultErrorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.actionPillBackground, contentColor = colors.actionPillContent),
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
                    Text("Decrypt & Restore", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRestoreVaultDialog = false
                    vaultBytesToRestore = null
                }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
