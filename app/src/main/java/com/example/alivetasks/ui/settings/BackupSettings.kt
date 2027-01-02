package com.example.alivetasks.ui.settings

import com.example.alivetasks.ui.navigation.StandardPageTitle
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.backup.BackupNotifications
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.vault.VaultInput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
internal fun LocalBackupSettingsPage(vm: MainViewModel, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val notifications = remember(context) { BackupNotifications(context) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var restoreUri by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingBackup by remember { mutableStateOf<ByteArray?>(null) }
    var progress by remember { mutableStateOf<String?>(null) }
    val busy = progress != null
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    fun showProgress(message: String) {
        progress = message
        notifications.progress(message)
    }
    fun finish(message: String, notification: String = message) {
        status = message
        notifications.complete(notification)
    }

    val savePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val encrypted = pendingBackup
        pendingBackup = null
        if (uri != null) {
            if (encrypted == null) {
                status = "The backup was interrupted. Create a new backup."
            } else {
                showProgress("Saving encrypted backup…")
                scope.launch {
                    try {
                        vm.writePortableBackup(uri, encrypted)
                        finish("Encrypted backup file saved. If you chose a cloud drive, check its app for upload status.",
                            "Encrypted backup file saved.")
                    } catch (cancelled: CancellationException) {
                        notifications.clear()
                        throw cancelled
                    } catch (_: Exception) {
                        finish("Couldn’t write the backup. Check the selected location and try again.", "Backup failed.")
                    } finally {
                        progress = null
                    }
                }
            }
        }
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        restoreUri = uri?.toString()
    }
    val available = !busy && pendingBackup == null
    val back: () -> Unit = { if (available) onBack() }
    BackHandler(onBack = back)
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
            .padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StandardPageTitle("← BACKUP & RESTORE", back, "Local backup")
        BodyCaption("Save an encrypted file using Android’s file picker. If your cloud drive isn’t listed, save the file locally and upload it from the drive app.")
        SettingsSection("App data") {
            SettingsItemRow("Create encrypted backup", ModernIcons.EncryptedBackup,
                modifier = Modifier.appHapticClickable(enabled = available) {
                    status = null
                    creating = true
                },
                description = "Back up tasks, projects, notes, and rituals. Files linked by attachments are stored separately.")
            SettingsItemRow("Restore encrypted backup", ModernIcons.BackupImport,
                modifier = Modifier.appHapticClickable(enabled = available) {
                    status = null
                    restorePicker.launch(arrayOf("*/*"))
                },
                description = "Choose a backup file and enter its passphrase.")
        }
        BodyCaption("For secret pairs and groups, use the encrypted backup in Alive Secrets settings.")
        if (busy || status != null) {
            Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyCaption(progress ?: status.orEmpty())
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Accent)
            }
        }
    }
    if (creating || restoreUri != null) {
        val restoring = restoreUri != null
        var passphrase by remember(restoring) { mutableStateOf("") }
        var confirmPassphrase by remember(restoring) { mutableStateOf("") }
        val dismiss = {
            creating = false
            restoreUri = null
        }
        ThreadAlertDialog(
            onDismissRequest = dismiss,
            title = { Text(if (restoring) "Restore app data" else "Create encrypted backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BodyCaption(if (restoring) "Records with matching IDs will be replaced by the backup. Other records stay on this device."
                        else "Choose a passphrase with at least 12 characters. Keep it somewhere safe so you can restore this backup.")
                    VaultInput(passphrase, { passphrase = it }, "Backup passphrase", singleLine = true, secret = true)
                    if (!restoring) {
                        VaultInput(confirmPassphrase, { confirmPassphrase = it }, "Confirm passphrase",
                            singleLine = true, secret = true)
                    }
                }
            },
            dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } },
            confirmButton = {
                HapticTextButton(
                    primary = true,
                    enabled = passphrase.isNotBlank() && (restoring || (passphrase.length >= 12 && passphrase == confirmPassphrase)),
                    onClick = {
                        val password = passphrase
                        val source = restoreUri?.let(Uri::parse)
                        dismiss()
                        showProgress(if (source == null) "Preparing encrypted backup…" else "Restoring encrypted backup…")
                        scope.launch {
                            try {
                                if (source == null) {
                                    pendingBackup = vm.createPortableBackup(password)
                                    val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"))
                                    notifications.clear()
                                    savePicker.launch("AliveTasks_$timestamp.alivevault")
                                } else {
                                    finish(vm.restorePortableBackup(source, password), "Backup restored.")
                                }
                            } catch (cancelled: CancellationException) {
                                notifications.clear()
                                throw cancelled
                            } catch (_: Exception) {
                                pendingBackup = null
                                if (source == null) finish("Couldn’t create the backup.", "Backup failed.")
                                else finish("Couldn’t restore the backup. Check the file and passphrase.", "Restore failed.")
                            } finally {
                                progress = null
                            }
                        }
                    }
                ) { Text(if (restoring) "Restore" else "Choose location") }
            }
        )
    }
}
