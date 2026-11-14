package com.example.alivetasks.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppColors
import com.example.alivetasks.ui.theme.AppTheme
import com.example.alivetasks.ui.theme.ThemePreference
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(mainViewModel: MainViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val colors = AppTheme.colors

    // System back press goes back to Home
    BackHandler {
        mainViewModel.selectEntityType(MainViewModel.ENTITY_HOME)
    }

    val currentUserName by mainViewModel.userName.collectAsStateWithLifecycle()
    val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()
    val projects by mainViewModel.projects.collectAsStateWithLifecycle()
    val allTasks by mainViewModel.allTasks.collectAsStateWithLifecycle()
    val activeNoteCount by mainViewModel.activeNoteCount.collectAsStateWithLifecycle()
    val defaultLaunchTab by mainViewModel.defaultLaunchTab.collectAsStateWithLifecycle()
    val uiAnimationsEnabled by mainViewModel.uiAnimationsEnabled.collectAsStateWithLifecycle()
    val trashCount by mainViewModel.trashCount.collectAsStateWithLifecycle()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showLaunchTabDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreJsonInput by remember { mutableStateOf("") }
    var isProcessingExport by remember { mutableStateOf(false) }

    // Encrypted Cloud Vault states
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

    // Calculate database size / storage string
    val dbSizeFormatted = remember(allTasks.size, activeNoteCount, projects.size) {
        try {
            val dbFile = context.getDatabasePath("alive_tasks_database")
            if (dbFile != null && dbFile.exists()) {
                val bytes = dbFile.length()
                if (bytes > 1024 * 1024) {
                    String.format("%.1f MB", bytes / (1024.0 * 1024.0))
                } else {
                    "${bytes / 1024} KB"
                }
            } else {
                "${allTasks.size + activeNoteCount} Items"
            }
        } catch (e: Exception) {
            "${allTasks.size + activeNoteCount} Items"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // --- Header with Back Button ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(colors.cardSurfaceSubtle, CircleShape)
                    .clip(CircleShape)
                    .clickable { mainViewModel.selectEntityType(MainViewModel.ENTITY_HOME) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ModernIcons.ArrowLeft,
                    contentDescription = "Back to Home",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "Settings",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = colors.textPrimary
            )
        }

        // --- 1. INSTAGRAM / GOOGLE PROFILE HEADER CARD ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
            border = colors.cardBorder
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top row: Avatar + Name & Info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Profile Avatar Container with Unclipped Edit Badge
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clickable { showEditProfileDialog = true }
                    ) {
                        // Avatar Circle (72dp)
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(colors.cardSurfaceSubtle)
                                .border(1.5.dp, colors.cardBorder.brush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (currentUserName.isNotBlank()) {
                                Text(
                                    text = currentUserName.trim().take(1).uppercase(),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Profile Avatar",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        // Prominent, unclipped edit pencil badge at bottom right
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .align(Alignment.BottomEnd)
                                .background(colors.actionPillBackground, CircleShape)
                                .border(2.dp, colors.cardBackground, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = ModernIcons.PenNib,
                                contentDescription = "Edit Profile",
                                tint = colors.actionPillContent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // Profile Details Column
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (currentUserName.isNotBlank()) currentUserName else "Alive User",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Verified Local",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Text(
                            text = if (currentUserName.isNotBlank()) {
                                "@${currentUserName.trim().lowercase().replace(" ", "_")}"
                            } else {
                                "@alivetasks"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textMuted
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryPillBackground,
                            border = colors.secondaryPillBorder
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Lock,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "100% Local • Private",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }

                // Edit Profile Button (Instagram profile style)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable { showEditProfileDialog = true },
                    shape = CircleShape,
                    color = colors.secondaryPillBackground,
                    border = colors.secondaryPillBorder
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = ModernIcons.PenNib,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Edit Profile Name",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                }

                HorizontalDivider(color = colors.dividerColor)

                // 3-Column Profile Stats Strip (Instagram style: Tasks Done | Projects | Storage)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Stat 1: Tasks Done
                    ProfileStatItem(
                        value = "${allTasks.count { it.task.status == "Done" }}",
                        label = "Tasks Done",
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )

                    // Vertical divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(colors.dividerColor)
                    )

                    // Stat 2: Projects
                    ProfileStatItem(
                        value = "${projects.size}",
                        label = "Projects",
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )

                    // Vertical divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(colors.dividerColor)
                    )

                    // Stat 3: Storage
                    ProfileStatItem(
                        value = dbSizeFormatted,
                        label = "Local Storage",
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // --- 2. APPEARANCE & DISPLAY ---
        Text(
            text = "APPEARANCE & DISPLAY",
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
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Theme Mode Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Theme Mode",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("System", ThemePreference.SYSTEM.value, Icons.Default.BrightnessAuto),
                            Triple("Light", ThemePreference.LIGHT.value, Icons.Default.LightMode),
                            Triple("Dark", ThemePreference.DARK.value, Icons.Default.DarkMode)
                        ).forEach { (label, value, icon) ->
                            val isSelected = themePreference == value
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable { mainViewModel.updateThemePreference(value) },
                                shape = CircleShape,
                                color = if (isSelected) colors.actionPillBackground else colors.secondaryPillBackground,
                                border = if (isSelected) null else colors.secondaryPillBorder
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) colors.actionPillContent else colors.textPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) colors.actionPillContent else colors.textPrimary
                                    )
                                }
                            }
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
                                text = "Weighted dock tilt physics, liquid droplet squish, and transitions",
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

                HorizontalDivider(color = colors.dividerColor)

                // Default Launch Tab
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
                            Icon(
                                imageVector = ModernIcons.RoundedHome,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Default Tab on App Start",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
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

        // --- 3. DATA & BACKUP ---
        Text(
            text = "DATA & BACKUP",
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
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Primary: Encrypted Vault
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(colors.cardSurfaceSubtle, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ModernIcons.Lock,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Encrypted Vault",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "AES-256-GCM Encryption",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                }

                // Primary Vault Action Buttons: Export Vault & Restore Vault
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Export Encrypted Vault
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                vaultPassphraseInput = ""
                                vaultErrorMessage = null
                                showExportVaultDialog = true
                            },
                        shape = CircleShape,
                        color = colors.actionPillBackground
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = ModernIcons.Lock,
                                contentDescription = null,
                                tint = colors.actionPillContent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Export Vault",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.actionPillContent
                            )
                        }
                    }

                    // Restore Encrypted Vault
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                vaultFilePicker.launch("*/*")
                            },
                        shape = CircleShape,
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Restore Vault",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.dividerColor)

                // Secondary: Other Export Formats (JSON, CSV, Plain Text)
                Text(
                    text = "OTHER EXPORT FORMATS (UNENCRYPTED)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = colors.textMuted
                )

                // JSON Backup & Restore Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Export JSON
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                coroutineScope.launch {
                                    isProcessingExport = true
                                    try {
                                        val (json, file) = mainViewModel.exportBackupJson()
                                        Toast.makeText(context, "Backup saved: ${file?.name}", Toast.LENGTH_LONG).show()
                                        mainViewModel.shareExport("AliveTasks Backup", json)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Export error: ${e.message}", Toast.LENGTH_LONG).show()
                                    } finally {
                                        isProcessingExport = false
                                    }
                                }
                            },
                        shape = CircleShape,
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isProcessingExport) "Exporting..." else "Export JSON",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                        }
                    }

                    // Restore JSON
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                restoreJsonInput = ""
                                showRestoreDialog = true
                            },
                        shape = CircleShape,
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Restore JSON",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                // Excel CSV & Plain Text Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                coroutineScope.launch {
                                    try {
                                        val (csv, file) = mainViewModel.exportTasksCsv()
                                        Toast.makeText(context, "Saved CSV: ${file?.name}", Toast.LENGTH_SHORT).show()
                                        mainViewModel.shareExport("AliveTasks CSV", csv)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                        shape = CircleShape,
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Excel / CSV", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                coroutineScope.launch {
                                    try {
                                        val (text, file) = mainViewModel.exportReadableText()
                                        Toast.makeText(context, "Saved text: ${file?.name}", Toast.LENGTH_SHORT).show()
                                        mainViewModel.shareExport("AliveTasks Summary", text)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                        shape = CircleShape,
                        color = colors.secondaryPillBackground,
                        border = colors.secondaryPillBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Plain Text (.txt)", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                        }
                    }
                }

                HorizontalDivider(color = colors.dividerColor)

                // Recently Deleted / Trash Entry
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { mainViewModel.selectEntityType(MainViewModel.ENTITY_TRASH) },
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
                                .size(38.dp)
                                .background(colors.cardSurfaceSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = ModernIcons.Trash,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Recently Deleted",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (trashCount == 0) "Trash is empty" else "$trashCount item${if (trashCount > 1) "s" else ""} ready to restore",
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (trashCount > 0) colors.actionPillBackground else colors.secondaryPillBackground,
                        border = if (trashCount > 0) null else colors.secondaryPillBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (trashCount > 0) "$trashCount" else "View",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (trashCount > 0) colors.actionPillContent else colors.textPrimary
                            )
                            Icon(
                                imageVector = ModernIcons.ChevronRight,
                                contentDescription = null,
                                tint = if (trashCount > 0) colors.actionPillContent else colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // --- 4. ABOUT & SYSTEM INFO ---
        Text(
            text = "SYSTEM & ABOUT",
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
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AliveTasks Edition", fontSize = 13.sp, color = colors.textSecondary)
                    Text("Editorial v1.0", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }

                HorizontalDivider(color = colors.dividerColor)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Database Storage", fontSize = 13.sp, color = colors.textSecondary)
                    Text("Room SQLite (v12)", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }

    // --- Edit Profile Dialog ---
    if (showEditProfileDialog) {
        var tempName by remember { mutableStateOf(currentUserName) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = {
                Text(
                    text = "Edit Profile",
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Live Avatar Preview
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(colors.cardSurfaceSubtle)
                            .border(1.5.dp, colors.cardBorder.brush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (tempName.isNotBlank()) {
                            Text(
                                text = tempName.trim().take(1).uppercase(),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        label = { Text("Display Name") },
                        placeholder = { Text("Enter your name (e.g. Arjun)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Used to personalize your daily greetings and profile across AliveTasks.",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.actionPillBackground,
                        contentColor = colors.actionPillContent
                    ),
                    onClick = {
                        val trimmed = tempName.trim()
                        mainViewModel.updateUserName(trimmed)
                        showEditProfileDialog = false
                        Toast.makeText(context, "Profile updated!", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // --- Export Encrypted Cloud Vault Dialog ---
    if (showExportVaultDialog) {
        var isExporting by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isExporting) showExportVaultDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(ModernIcons.Lock, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    Text("Export Encrypted Vault", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = colors.textPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a Master Passphrase to encrypt your database with AES-256-GCM. You will need this exact passphrase to restore your data.",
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
                        placeholder = { Text("Enter passphrase (min 4 chars)") },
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.actionPillBackground,
                        contentColor = colors.actionPillContent
                    ),
                    enabled = !isExporting,
                    onClick = {
                        if (vaultPassphraseInput.length < 4) {
                            vaultErrorMessage = "Passphrase must be at least 4 characters"
                        } else {
                            coroutineScope.launch {
                                isExporting = true
                                try {
                                    val (file, fileName) = mainViewModel.exportEncryptedVault(vaultPassphraseInput)
                                    showExportVaultDialog = false
                                    Toast.makeText(context, "Encrypted vault created: $fileName", Toast.LENGTH_LONG).show()
                                    if (file != null) {
                                        mainViewModel.shareVaultFile(file)
                                    }
                                } catch (e: Exception) {
                                    vaultErrorMessage = "Export failed: ${e.message}"
                                } finally {
                                    isExporting = false
                                }
                            }
                        }
                    }
                ) {
                    Text(if (isExporting) "Encrypting..." else "Encrypt & Export", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isExporting,
                    onClick = { showExportVaultDialog = false }
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // --- Restore Encrypted Cloud Vault Dialog ---
    if (showRestoreVaultDialog && vaultBytesToRestore != null) {
        var isRestoring by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                if (!isRestoring) {
                    showRestoreVaultDialog = false
                    vaultBytesToRestore = null
                }
            },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(ModernIcons.Lock, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    Text("Decrypt & Restore Vault", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = colors.textPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter the Master Passphrase used when creating this vault file to authenticate and restore all database contents.",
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.actionPillBackground,
                        contentColor = colors.actionPillContent
                    ),
                    enabled = !isRestoring,
                    onClick = {
                        if (vaultPassphraseInput.isBlank()) {
                            vaultErrorMessage = "Passphrase cannot be empty"
                        } else {
                            coroutineScope.launch {
                                isRestoring = true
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
                                } finally {
                                    isRestoring = false
                                }
                            }
                        }
                    }
                ) {
                    Text(if (isRestoring) "Decrypting..." else "Decrypt & Restore", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isRestoring,
                    onClick = {
                        showRestoreVaultDialog = false
                        vaultBytesToRestore = null
                    }
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // --- Restore From JSON Dialog ---
    if (showRestoreDialog) {
        var restoreStatus by remember { mutableStateOf<String?>(null) }
        var isRestoring by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardBackground,
            title = {
                Text(
                    text = "Restore From JSON Backup",
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste the JSON backup text below to restore your projects, tasks, and notes:",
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.actionPillBackground,
                        contentColor = colors.actionPillContent
                    ),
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

    // --- Default Launch Tab Dialog ---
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
            title = {
                Text(
                    text = "Choose Default Tab on Launch",
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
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
                                    Icon(
                                        imageVector = ModernIcons.Check,
                                        contentDescription = null,
                                        tint = colors.actionPillContent,
                                        modifier = Modifier.size(16.dp)
                                    )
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
}

@Composable
private fun ProfileStatItem(
    value: String,
    label: String,
    colors: AppColors,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textMuted
        )
    }
}
