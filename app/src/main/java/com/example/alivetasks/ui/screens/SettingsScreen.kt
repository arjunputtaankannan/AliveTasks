package com.example.alivetasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.R
import com.example.alivetasks.data.notion.service.NotionDatabaseListItem
import com.example.alivetasks.ui.theme.ThemePreference
import java.text.SimpleDateFormat
import java.util.*
import android.util.Log

@Composable
fun NotionApiTokenInfoDialog(onDismissRequest: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Notion API Token", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                "To get your Notion API token:\n" +
                        "1. Go to www.notion.so/my-integrations.\n" +
                        "2. Click 'New integration'.\n" +
                        "3. Give it a name, select associated workspace.\n" +
                        "4. Ensure 'Read content', 'Update content', and 'Insert content' capabilities are selected.\n" +
                        "5. Submit and copy the 'Internal Integration Token'.\n" +
                        "6. Share the integration with the databases you want to use.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(onClick = onDismissRequest) {
                Text("OK")
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(mainViewModel: MainViewModel) {
    val currentTheme by mainViewModel.themePreference.collectAsStateWithLifecycle()
    val themeOptions = listOf(ThemePreference.LIGHT, ThemePreference.DARK, ThemePreference.SYSTEM)
    val lastSyncTime by mainViewModel.lastSyncTime.collectAsStateWithLifecycle()
    val isLoadingOverall by mainViewModel.isLoading.collectAsStateWithLifecycle()
    val isTokenAvailable by mainViewModel.isNotionTokenAvailable.collectAsStateWithLifecycle()
    val currentNotionToken by mainViewModel.notionApiToken.collectAsStateWithLifecycle()
    val areAllDbsConfigured by mainViewModel.areAllDatabasesConfigured.collectAsStateWithLifecycle()

    var notionTokenFieldDisplay by remember { mutableStateOf("") }
    var tokenInputVisible by remember { mutableStateOf(false) }
    var isTokenFieldFocused by remember { mutableStateOf(false) }
    var showNotionApiTokenInfoDialog by remember { mutableStateOf(false) }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    fun getRawToken(token: String?): String {
        return token?.removePrefix("Bearer ") ?: ""
    }

    LaunchedEffect(Unit) { 
        notionTokenFieldDisplay = getRawToken(currentNotionToken)
    }

    LaunchedEffect(currentNotionToken, isTokenFieldFocused) {
        if (!isTokenFieldFocused) {
            val rawTokenFromVm = getRawToken(currentNotionToken)
            if (notionTokenFieldDisplay != rawTokenFromVm) {
                 notionTokenFieldDisplay = rawTokenFromVm
            }
        }
    }

    if (showNotionApiTokenInfoDialog) {
        NotionApiTokenInfoDialog { showNotionApiTokenInfoDialog = false }
    }

    val availableDatabases by mainViewModel.availableDatabases.collectAsStateWithLifecycle()
    val goalsDbId by mainViewModel.goalsDatabaseId.collectAsStateWithLifecycle()
    val plansDbId by mainViewModel.plansDatabaseId.collectAsStateWithLifecycle()
    val tasksDbId by mainViewModel.tasksDatabaseId.collectAsStateWithLifecycle()

    var showDatabaseSheet by remember { mutableStateOf(false) }
    val databaseSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(isTokenAvailable, Unit) {
        if (isTokenAvailable && availableDatabases.isEmpty() && !isLoadingOverall) {
            mainViewModel.fetchAvailableDatabases()
        }
    }
    
    LaunchedEffect(showDatabaseSheet, databaseSheetState) {
        if (showDatabaseSheet) {
            try {
                databaseSheetState.show()
            } catch (e: Exception) {
                Log.e("SettingsScreen", "Error calling databaseSheetState.show()", e)
            }
        } else {
            if (databaseSheetState.isVisible) {
                try {
                    databaseSheetState.hide()
                } catch (e: Exception) {
                    Log.e("SettingsScreen", "Error calling databaseSheetState.hide()", e)
                }
            }
        }
    }

    if (showDatabaseSheet && isTokenAvailable) {
        ModalBottomSheet(
            onDismissRequest = { showDatabaseSheet = false },
            sheetState = databaseSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
            dragHandle = null
        ) {
            DatabaseSelectionSheetContent(
                availableDatabases = availableDatabases,
                currentGoalsDbId = goalsDbId,
                currentPlansDbId = plansDbId,
                currentTasksDbId = tasksDbId,
                onDismissRequest = { showDatabaseSheet = false },
                onSave = { goals, plans, tasks ->
                    mainViewModel.setGoalsDatabase(goals)
                    mainViewModel.setPlansDatabase(plans)
                    mainViewModel.setTasksDatabase(tasks)
                    showDatabaseSheet = false
                },
                isLoading = isLoadingOverall && availableDatabases.isEmpty(),
                onFetchDatabases = { mainViewModel.fetchAvailableDatabases() }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = com.example.alivetasks.R.drawable.notion_logo),
                        contentDescription = "Notion Settings Icon",
                        modifier = Modifier.size(28.dp),
                        tint = Color.Unspecified
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Integrate with Notion",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = { showNotionApiTokenInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Notion API Token Help",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = notionTokenFieldDisplay,
                    onValueChange = {
                        notionTokenFieldDisplay = it
                    },
                    label = { Text("Notion API Token") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            isTokenFieldFocused = focusState.isFocused
                            if (!focusState.isFocused) {
                                val rawTokenFromVm = getRawToken(currentNotionToken)
                                if (notionTokenFieldDisplay.isBlank() && rawTokenFromVm.isNotBlank()) {
                                    notionTokenFieldDisplay = rawTokenFromVm
                                }
                            }
                        },
                    singleLine = true,
                    visualTransformation = if (tokenInputVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }
                    ),
                    trailingIcon = {
                        val image = if (tokenInputVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                        IconButton(onClick = { tokenInputVisible = !tokenInputVisible }) {
                            Icon(imageVector = image, contentDescription = if (tokenInputVisible) "Hide token" else "Show token")
                        }
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isTokenAvailable) Arrangement.SpaceBetween else Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isTokenAvailable) {
                        Button(
                            onClick = {
                                mainViewModel.setNotionApiToken(null)
                                notionTokenFieldDisplay = ""
                                tokenInputVisible = false
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Clear Token")
                        }
                    }
                    Button(
                        onClick = {
                            val tokenToSubmitRaw = notionTokenFieldDisplay.trim()
                            val tokenForViewModel = if (tokenToSubmitRaw.isNotBlank()) "Bearer $tokenToSubmitRaw" else null
                            mainViewModel.setNotionApiToken(tokenForViewModel)
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            if (!tokenForViewModel.isNullOrBlank()) {
                                tokenInputVisible = false
                            }
                        },
                        enabled = {
                            val typedValueTrimmed = notionTokenFieldDisplay.trim()
                            val actualCurrentRawToken = getRawToken(currentNotionToken)
                            (typedValueTrimmed.isNotBlank() && (typedValueTrimmed != actualCurrentRawToken || !isTokenAvailable)) ||
                            (typedValueTrimmed.isBlank() && isTokenAvailable)
                        }(),
                    ) {
                        Icon(Icons.Default.Key, contentDescription = "Save Token Icon", modifier = Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        val typedValue = notionTokenFieldDisplay.trim()
                        val actualCurrentRawToken = getRawToken(currentNotionToken)
                        val buttonText = if (isTokenAvailable && typedValue.isNotBlank() && typedValue != actualCurrentRawToken) {
                            "Update Token"
                        } else {
                            "Save Token"
                        }
                        Text(buttonText)
                    }
                }

                if (isTokenAvailable) {
                    OutlinedButton(
                        onClick = { showDatabaseSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isTokenAvailable
                    ) {
                        Icon(Icons.Default.Storage, contentDescription = "Configure Databases Icon", modifier = Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text("Configure Databases")
                    }

                    Button(
                        onClick = { mainViewModel.triggerFullSync() },
                        enabled = !isLoadingOverall && areAllDbsConfigured,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isLoadingOverall) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(ButtonDefaults.IconSize),
                                color = LocalContentColor.current,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                            Text("Fetching latest data...")
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = "Sync Icon", modifier = Modifier.size(ButtonDefaults.IconSize))
                            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                            Text("Get Latest From Notion")
                        }
                    }
                    lastSyncTime?.let {
                        val formattedTime =
                            SimpleDateFormat("MMM dd, yyyy, hh:mm:ss a", Locale.getDefault()).format(Date(it))
                        Text(
                            text = "Last full sync: $formattedTime",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    } ?: Text(
                        text = "No full sync performed yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = "Theme Icon",
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "App Theme",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                themeOptions.forEach { theme ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mainViewModel.updateThemePreference(theme.value) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (currentTheme == theme.value),
                            onClick = { mainViewModel.updateThemePreference(theme.value) }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = theme.value,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatabaseSelectionSheetContent(
    availableDatabases: List<NotionDatabaseListItem>,
    currentGoalsDbId: String?,
    currentPlansDbId: String?,
    currentTasksDbId: String?,
    onDismissRequest: () -> Unit,
    onSave: (goalsDbId: String?, plansDbId: String?, tasksDbId: String?) -> Unit,
    isLoading: Boolean,
    onFetchDatabases: () -> Unit
) {
    var tempGoalsDbId by remember { mutableStateOf(currentGoalsDbId) }
    var tempPlansDbId by remember { mutableStateOf(currentPlansDbId) }
    var tempTasksDbId by remember { mutableStateOf(currentTasksDbId) }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)
            .imePadding()
    ) {
        Text(
            "Select Notion Databases",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 20.dp),
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isLoading && availableDatabases.isEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }
                Text("Fetching databases...", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top=8.dp))
            } else if (availableDatabases.isEmpty() && !isLoading) {
                Text("No databases found or failed to fetch. Ensure your token is correct and try fetching again.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onFetchDatabases, modifier = Modifier.fillMaxWidth().padding(top=8.dp)) {
                    Text("Retry Fetching Databases")
                }
            } else {
                DatabaseSelector(availableDatabases, tempGoalsDbId, "Goals Database") { db -> tempGoalsDbId = db?.id }
                DatabaseSelector(availableDatabases, tempPlansDbId, "Plans Database") { db -> tempPlansDbId = db?.id }
                DatabaseSelector(availableDatabases, tempTasksDbId, "Tasks Database") { db -> tempTasksDbId = db?.id }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                 onClick = onDismissRequest,
                 shape = RoundedCornerShape(12.dp),
                 border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                 colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                onClick = { onSave(tempGoalsDbId, tempPlansDbId, tempTasksDbId) },
                enabled = !isLoading || availableDatabases.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) {
                Text("Save")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatabaseSelector(
    databases: List<NotionDatabaseListItem>,
    selectedDbId: String?,
    label: String,
    onDatabaseSelected: (NotionDatabaseListItem?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedDb = databases.find { it.id == selectedDbId }
    val selectedDbTitle = selectedDb?.title?.firstOrNull()?.plainText ?: "Not Selected"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedDbTitle,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            shape = RoundedCornerShape(12.dp),
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                disabledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
                unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                focusedLabelColor = MaterialTheme.colorScheme.primary, 
                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceColorAtElevation(8.dp)).exposedDropdownSize(true).clip(RoundedCornerShape(12.dp))
        ) {
            databases.forEach { database ->
                DropdownMenuItem(
                    text = { Text(database.title.firstOrNull()?.plainText ?: database.id, style = MaterialTheme.typography.bodyLarge) },
                    onClick = {
                        onDatabaseSelected(database)
                        expanded = false
                    },
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)),
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
            if (selectedDb != null) {
                DropdownMenuItem(
                    text = { Text("Clear Selection", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge) },
                    onClick = {
                        onDatabaseSelected(null)
                        expanded = false
                    },
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)),
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
