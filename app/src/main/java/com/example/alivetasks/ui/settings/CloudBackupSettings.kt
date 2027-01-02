package com.example.alivetasks.ui.settings

import com.example.alivetasks.ui.navigation.StandardPageTitle
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import android.app.Activity
import android.accounts.AccountManager
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.alivetasks.BuildConfig
import com.example.alivetasks.MainViewModel
import com.example.alivetasks.data.backup.BackupDrive
import com.example.alivetasks.data.backup.BackupNotifications
import com.example.alivetasks.data.backup.CloudBackups
import com.example.alivetasks.data.backup.DriveAuthorizationRequired
import com.example.alivetasks.data.backup.DriveBackupFile
import com.example.alivetasks.data.backup.DriveRequestFailed
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.vault.VaultInput
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class BackupAction { Backup, Daily, Restore }

@Composable
internal fun BackupSettingsPage(vm: MainViewModel, onBack: () -> Unit) {
    var local by rememberSaveable { mutableStateOf(false) }
    if (local) {
        LocalBackupSettingsPage(vm) { local = false }
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backups = remember(context) { CloudBackups(context) }
    val notifications = remember(context) { BackupNotifications(context) }
    var settings by remember(backups) { mutableStateOf(backups.store.settings()) }
    val work by remember(context) {
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(CloudBackups.WorkName)
    }.collectAsState(initial = emptyList())
    val runningDaily = work.any { it.state == WorkInfo.State.RUNNING }
    DisposableEffect(backups) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> settings = backups.store.settings() }
        backups.store.preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { backups.store.preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    var progress by remember { mutableStateOf<String?>(null) }
    var authorizing by rememberSaveable { mutableStateOf(false) }
    var googleEmail by rememberSaveable { mutableStateOf<String?>(null) }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    var action by remember { mutableStateOf<BackupAction?>(null) }
    var files by remember { mutableStateOf<List<DriveBackupFile>?>(null) }
    var file by remember { mutableStateOf<DriveBackupFile?>(null) }
    val available = progress == null && !runningDaily && !authorizing
    val back: () -> Unit = { if (progress == null && !authorizing) onBack() }
    BackHandler(onBack = back)

    fun run(message: String, failure: String, googleConnection: Boolean = false, operation: suspend () -> Unit) {
        status = null
        progress = message
        scope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                status = if (googleConnection) googleConnectionError(error, failure)
                else if (error is DriveAuthorizationRequired) "Reconnect the drive to continue." else failure
            } finally {
                progress = null
            }
        }
    }

    val google = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        authorizing = false
        val email = googleEmail
        googleEmail = null
        val data = result.data
        if (data == null) {
            status = "Google Drive didn’t return authorization. Try connecting again."
        } else {
            run("Connecting Google Drive…", "Couldn’t finish connecting Google Drive.", googleConnection = true) {
                val token = backups.auth.googleResult(data)
                check(result.resultCode == Activity.RESULT_OK)
                backups.connect(BackupDrive.Google, token, googleEmail = email)
            }
        }
    }
    val googleAccount = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { picker ->
        authorizing = false
        val email = picker.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (picker.resultCode == Activity.RESULT_OK && !email.isNullOrBlank()) {
            run("Connecting Google Drive…", "Couldn’t connect Google Drive.", googleConnection = true) {
                val result = backups.auth.authorizeGoogle(email, context.findActivity())
                val resolution = result.pendingIntent
                if (result.hasResolution() && resolution != null) {
                    googleEmail = email
                    authorizing = true
                    try {
                        google.launch(IntentSenderRequest.Builder(resolution.intentSender).build())
                    } catch (failure: Exception) {
                        authorizing = false
                        googleEmail = null
                        throw failure
                    }
                } else backups.connect(BackupDrive.Google, backups.auth.googleToken(result), googleEmail = email)
            }
        } else if (picker.resultCode == Activity.RESULT_OK) {
            status = "Google didn’t return the selected account. Open the account chooser and try again."
        }
    }
    val microsoft = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        authorizing = false
        if (result.resultCode == Activity.RESULT_OK) {
            run("Connecting OneDrive…", "Couldn’t connect OneDrive. Check the Microsoft account and app registration.") {
                val (token, authorization) = backups.auth.microsoftResult(requireNotNull(result.data))
                backups.connect(BackupDrive.Microsoft, token, authorization)
            }
        }
    }
    fun connect(drive: BackupDrive) {
        when (drive) {
            BackupDrive.Google -> run("Opening Google account chooser…", "Couldn’t open the Google account chooser.") {
                try {
                    authorizing = true
                    googleAccount.launch(backups.auth.googleAccountPicker())
                } catch (failure: Exception) {
                    authorizing = false
                    throw failure
                }
            }
            BackupDrive.Microsoft -> {
                if (BuildConfig.MICROSOFT_BACKUP_CLIENT_ID.isBlank()) {
                    status = "This build needs a Microsoft Entra app client ID before it can connect to OneDrive."
                    return
                }
                run("Opening Microsoft sign-in…", "Couldn’t open Microsoft sign-in.") {
                    val request = backups.auth.microsoftIntent()
                    authorizing = true
                    try {
                        microsoft.launch(request)
                    } catch (failure: Exception) {
                        authorizing = false
                        throw failure
                    }
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
            .padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StandardPageTitle("← SETTINGS", back, "Backup & restore")
        SettingsSection("Cloud backups") {
            BackupDrive.entries.forEach { drive ->
                val current = settings?.takeIf { it.drive == drive }
                SettingsItemRow(
                    if (current == null) "Connect ${drive.label}" else drive.label,
                    ModernIcons.EncryptedBackup,
                    modifier = Modifier.appHapticClickable(enabled = available) { connect(drive) },
                    description = current?.let { "Connected as ${it.account.label}. Tap to reconnect." }
                        ?: "Requires a personal Microsoft account.".takeIf { drive == BackupDrive.Microsoft }
                )
            }
        }
        val message = progress ?: if (runningDaily) "Running daily backup…" else status ?: settings?.message
        if (message != null) {
            Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyCaption(message)
                if (progress != null || runningDaily) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Accent)
            }
        }
        settings?.let { connected ->
            SettingsSection(connected.drive.label) {
                SettingsItemRow("Back up now", ModernIcons.EncryptedBackup,
                    modifier = Modifier.appHapticClickable(enabled = available) { action = BackupAction.Backup },
                    description = connected.lastBackup?.let { "Last successful backup · ${backupDate(Instant.ofEpochMilli(it))}" }
                        ?: "No successful backup yet.")
                SettingsItemRow("Restore backup", ModernIcons.BackupImport,
                    modifier = Modifier.appHapticClickable(enabled = available) {
                        run("Finding backups…", "Couldn’t list the cloud backups.") { files = backups.list() }
                    })
                VaultBackupDailySwitch(connected.daily, available) { checked ->
                    if (checked) action = BackupAction.Daily
                    else run("Turning off daily backups…", "Couldn’t turn off daily backups.") { backups.setDaily(null) }
                }
                SettingsItemRow("Disconnect drive", ModernIcons.Lock,
                    modifier = Modifier.appHapticClickable(enabled = available) {
                        run("Disconnecting drive…", "Couldn’t disconnect the drive.") { backups.disconnect() }
                    },
                    description = "Stops cloud backup on this phone. Existing backup files stay in your drive.")
            }
        }
        SettingsSection("Local files") {
            SettingsItemRow("Local backup and restore", ModernIcons.BackupImport,
                modifier = Modifier.appHapticClickable(enabled = available) { local = true },
                description = "Save or restore an encrypted file without connecting an account.")
        }
    }

    files?.let { snapshots ->
        ThreadAlertDialog(
            onDismissRequest = { files = null },
            title = { Text("Choose a cloud backup") },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    if (snapshots.isEmpty()) BodyCaption("This account has no backups to restore. Create an encrypted backup first.")
                    snapshots.forEach { snapshot ->
                        SettingsItemRow(backupDate(snapshot.date), ModernIcons.BackupImport,
                            modifier = Modifier.appHapticClickable {
                                files = null
                                file = snapshot
                                action = BackupAction.Restore
                            })
                    }
                }
            },
            confirmButton = {
                if (snapshots.isEmpty()) {
                    HapticTextButton(primary = true, onClick = { files = null; action = BackupAction.Backup }) {
                        Icon(ModernIcons.EncryptedBackup, null, tint = if (LocalHomeGlass.current) ActionLabel else Ink, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create backup")
                    }
                } else HapticTextButton(onClick = { files = null }) { Text("Close") }
            },
            dismissButton = if (snapshots.isEmpty()) {
                { HapticTextButton(onClick = { files = null }) { Text("Close") } }
            } else null
        )
    }
    action?.let { selected ->
        val restoring = selected == BackupAction.Restore
        var passphrase by remember(selected) { mutableStateOf("") }
        var confirmation by remember(selected) { mutableStateOf("") }
        val title = when (selected) {
            BackupAction.Backup -> "Back up to ${settings?.drive?.label.orEmpty()}"
            BackupAction.Daily -> "Enable daily backup"
            BackupAction.Restore -> "Restore cloud backup"
        }
        ThreadAlertDialog(
            onDismissRequest = { action = null },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BodyCaption(when (selected) {
                        BackupAction.Backup -> "Choose a passphrase with at least 12 characters. You’ll need it to restore this backup."
                        BackupAction.Daily -> "Backs up app data about once a day. This phone saves the passphrase with Android Keystore protection so backups can run automatically."
                        BackupAction.Restore -> "Records with matching IDs are replaced by this backup. Other records stay on this phone."
                    })
                    VaultInput(passphrase, { passphrase = it }, "Backup passphrase", singleLine = true, secret = true)
                    if (!restoring) VaultInput(confirmation, { confirmation = it }, "Confirm passphrase",
                        singleLine = true, secret = true)
                }
            },
            dismissButton = { HapticTextButton(onClick = { action = null }) { Text("Cancel") } },
            confirmButton = {
                DialogConfirmButton(
                    if (restoring) "Restore" else if (selected == BackupAction.Daily) "Enable" else "Back up",
                    enabled = passphrase.isNotBlank() && (restoring || (passphrase.length >= 12 && passphrase == confirmation))
                ) {
                    val password = passphrase
                    val snapshot = file
                    action = null
                    when (selected) {
                        BackupAction.Backup -> run("Backing up to cloud…", "Couldn’t upload the backup.") { backups.backup(password) }
                        BackupAction.Daily -> run("Enabling daily backup…", "Couldn’t enable daily backup.") { backups.setDaily(password) }
                        BackupAction.Restore -> if (snapshot != null) {
                            run("Restoring cloud backup…", "Couldn’t restore the backup. Check the passphrase and try again.") {
                                notifications.progress("Restoring encrypted backup…")
                                try {
                                    status = backups.restore(snapshot, password)
                                    notifications.complete("Backup restored.")
                                } catch (cancelled: CancellationException) {
                                    notifications.clear()
                                    throw cancelled
                                } catch (failure: Exception) {
                                    notifications.complete("Restore failed.")
                                    throw failure
                                }
                            }
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun VaultBackupDailySwitch(checked: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    SettingsItemRow("Daily automatic backup", ModernIcons.RoundedRepeat,
        description = "Runs when Android allows background work and a network is available.") {
        ThreadSwitch(checked, change, enabled = enabled)
    }
}

private fun backupDate(instant: Instant): String =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault()).format(instant)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun googleConnectionError(error: Exception, fallback: String): String = when (error) {
    is ApiException -> when (error.statusCode) {
        CommonStatusCodes.DEVELOPER_ERROR ->
            "Google rejected this build (error 10). Check the Android OAuth client’s package name and SHA-1 signing fingerprint."
        CommonStatusCodes.INTERNAL_ERROR ->
            "Google Drive authorization failed (error 8). Check that this build’s package name and signing SHA-1 are registered in its Google OAuth project."
        CommonStatusCodes.NETWORK_ERROR -> "Google Drive couldn’t connect. Check your network and try again."
        CommonStatusCodes.CANCELED, 12501 -> "Google Drive permission was canceled. Connect again to grant access."
        CommonStatusCodes.SIGN_IN_REQUIRED, CommonStatusCodes.INVALID_ACCOUNT ->
            "Google couldn’t use that account. Choose another account or sign in again."
        else -> "$fallback (Google error ${error.statusCode})"
    }
    is DriveRequestFailed -> if (error.status == 403) {
        "Google signed in, but Drive denied access (403). Check that the Drive API is enabled for AliveTasks and that this account can use it."
    } else "$fallback (Drive error ${error.status})"
    is DriveAuthorizationRequired -> "Google didn’t grant access to the backup folder. Connect again and allow Drive access."
    else -> fallback
}
