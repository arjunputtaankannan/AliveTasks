package com.example.alivetasks.ui.daythread

import android.app.Activity
import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.net.Uri
import android.os.PersistableBundle
import android.provider.Settings
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.UserNotAuthenticatedException
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.withResumed
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.alivetasks.data.crypto.SecretField
import com.example.alivetasks.data.crypto.SecretKind
import com.example.alivetasks.data.crypto.SecretVaultAccess
import com.example.alivetasks.data.crypto.SecretVaultStore
import com.example.alivetasks.data.crypto.VaultSecret
import com.example.alivetasks.data.crypto.VaultExport
import com.example.alivetasks.data.crypto.VaultExportFormat
import com.example.alivetasks.data.crypto.VaultExportResult
import com.example.alivetasks.widget.HomeScreenShortcuts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URI
import java.util.UUID
import javax.crypto.SecretKey

private val VaultShape = RoundedCornerShape(16.dp)
private tailrec fun Context.findVaultActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findVaultActivity()
    else -> null
}

private fun safeWebsite(value: String): Uri? {
    val uri = runCatching { URI(value) }.getOrNull() ?: return null
    return if ((uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) &&
        !uri.host.isNullOrBlank() && uri.userInfo == null) Uri.parse(uri.toASCIIString()) else null
}

private enum class VaultAuthAction { MIGRATE, ENABLE_ANDROID, UNLOCK_ANDROID }

@Suppress("DEPRECATION")
@Composable
internal fun SecretVaultScreen(back: () -> Unit) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val appContext = context.applicationContext
    val credentials = remember(context) { context.getSystemService(KeyguardManager::class.java) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val canPinShortcut = remember(context) { HomeScreenShortcuts.canPinVault(context) }
    var entries by remember { mutableStateOf<List<VaultSecret>?>(null) }
    var selected by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var chooseExport by remember { mutableStateOf(false) }
    var destination by remember { mutableStateOf<Pair<VaultExportFormat, Uri>?>(null) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    // Only the destination survives the picker pause. The existing lock clears all records and keys.
    val textPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(VaultExportFormat.TEXT.mime)) { uri ->
        destination = uri?.let { VaultExportFormat.TEXT to it }
    }
    val excelPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(VaultExportFormat.EXCEL.mime)) { uri ->
        destination = uri?.let { VaultExportFormat.EXCEL to it }
    }
    var confirmingDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var showProgress by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<SecretKind?>(null) }
    var fieldIndex by remember { mutableStateOf<Int?>(null) }
    val display = remember { appContext.getSharedPreferences("vault_display", Context.MODE_PRIVATE) }
    var showValues by remember { mutableStateOf(display.getBoolean("show_values", true)) }
    var generation by remember { mutableIntStateOf(0) }

    var sessionKey by remember { mutableStateOf<SecretKey?>(null) }
    var hasPin by remember { mutableStateOf(SecretVaultAccess.hasPin(appContext)) }
    var androidEnabled by remember { mutableStateOf(SecretVaultAccess.androidEnabled(appContext)) }
    var needsMigration by remember { mutableStateOf(!hasPin && SecretVaultStore.hasLegacyVault(appContext)) }
    var migrationApproved by remember { mutableStateOf(false) }
    var unlockOptions by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var promptAction by remember { mutableStateOf<VaultAuthAction?>(null) }
    var pendingKey by remember { mutableStateOf<SecretKey?>(null) }
    var biometricCancellation by remember { mutableStateOf<CancellationSignal?>(null) }

    val androidAvailable = if (Build.VERSION.SDK_INT >= 30) {
        context.getSystemService(BiometricManager::class.java).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == BiometricManager.BIOMETRIC_SUCCESS
    } else credentials.isDeviceSecure

    fun lock(message: String? = null) {
        generation++
        chooseExport = false
        exportMessage = null
        if (entries != null) destination = null
        fieldIndex = null
        entries = null
        sessionKey = null
        unlockOptions = false
        pin = ""
        confirmPin = ""
        migrationApproved = false
        selected = null
        editing = false
        confirmingDelete = false
        query = ""
        filter = null
        error = message
        snackbar.currentSnackbarData?.dismiss()
    }

    DisposableEffect(lifecycle, context) {
        val window = context.findVaultActivity()?.window
        val previouslySecure = window?.attributes?.flags?.and(WindowManager.LayoutParams.FLAG_SECURE) != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) lock()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            biometricCancellation?.cancel()
            pendingKey = null
            if (!previouslySecure) window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun reportFailure(failure: Exception) {
        when (failure) {
            is SecretVaultAccess.IncorrectPin -> error =
                if (failure.waitSeconds > 0) "Incorrect PIN. Try again in ${failure.waitSeconds} seconds."
                else "Incorrect vault PIN."
            is SecretVaultAccess.RetryLater -> error = "Try again in ${failure.seconds} seconds."
            is UserNotAuthenticatedException -> lock("Android verification expired. Try again or use your vault PIN.")
            is KeyPermanentlyInvalidatedException -> lock("Android unlock changed. Use your vault PIN to open the vault.")
            else -> error = if (entries == null) "Couldn’t open the vault. Try again." else "Couldn’t save the change. Try again."
        }
    }

    fun <T> runVault(operation: () -> T, complete: (T) -> Unit) {
        busy = true
        error = null
        val attempt = generation
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { operation() }
                if (attempt == generation) complete(result)
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
                if (attempt == generation) reportFailure(failure)
            } finally {
                hasPin = SecretVaultAccess.hasPin(appContext)
                androidEnabled = SecretVaultAccess.androidEnabled(appContext)
                needsMigration = !hasPin && SecretVaultStore.hasLegacyVault(appContext)
                busy = false
            }
        }
    }

    fun openVault(key: SecretKey, records: List<VaultSecret>) {
        sessionKey = key
        entries = records
        pin = ""
        confirmPin = ""
    }

    fun finishAndroidAuth(accepted: Boolean) {
        val action = promptAction ?: return
        val key = pendingKey
        promptAction = null
        pendingKey = null
        biometricCancellation = null
        busy = false
        if (!accepted) return
        when (action) {
            VaultAuthAction.MIGRATE -> migrationApproved = true
            VaultAuthAction.ENABLE_ANDROID -> if (key != null) runVault({
                SecretVaultAccess.enableAndroid(appContext, key)
                SecretVaultStore.read(appContext, key)
            }) { records ->
                androidEnabled = true
                openVault(key, records)
                unlockOptions = true
            }
            VaultAuthAction.UNLOCK_ANDROID -> runVault({
                val activeKey = SecretVaultAccess.unlockAndroid(appContext)
                activeKey to SecretVaultStore.read(appContext, activeKey)
            }) { (activeKey, records) -> openVault(activeKey, records) }
        }
    }

    val credentialPrompt = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        finishAndroidAuth(it.resultCode == Activity.RESULT_OK)
    }

    fun promptAndroid(action: VaultAuthAction) {
        if (busy) return
        promptAction = action
        pendingKey = if (action == VaultAuthAction.ENABLE_ANDROID) sessionKey else null
        busy = true
        error = null
        try {
            if (Build.VERSION.SDK_INT >= 30 && action != VaultAuthAction.MIGRATE) {
                val cancellation = CancellationSignal()
                biometricCancellation = cancellation
                BiometricPrompt.Builder(context)
                    .setTitle("Verify with Android")
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    .build().authenticate(cancellation, context.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            finishAndroidAuth(true)
                        }
                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            finishAndroidAuth(false)
                        }
                    })
            } else {
                val intent = credentials.createConfirmDeviceCredentialIntent("Unlock Secret Vault", "Confirm your Android screen lock")
                if (intent != null) credentialPrompt.launch(intent)
                else {
                    finishAndroidAuth(false)
                    error = "Set an Android screen lock to continue."
                }
            }
        } catch (_: Exception) {
            finishAndroidAuth(false)
            error = "Android verification is unavailable."
        }
    }

    // Prompt once per visit. Cancellation leaves the vault PIN and Android retry available.
    LaunchedEffect(lifecycle) {
        if (hasPin && androidEnabled && androidAvailable) {
            lifecycle.withResumed { promptAndroid(VaultAuthAction.UNLOCK_ANDROID) }
        }
    }

    LaunchedEffect(promptAction) {
        if (promptAction != null) {
            delay(60_000L)
            biometricCancellation?.cancel()
            finishAndroidAuth(false)
        }
    }

    LaunchedEffect(busy) {
        showProgress = false
        if (busy) {
            delay(200L)
            showProgress = true
        }
    }

    fun submitPin() {
        if (busy || pin.length < 6) return
        val input = pin
        keyboard?.hide()
        if (hasPin) {
            pin = ""
            runVault({
                val key = SecretVaultAccess.unlockPin(appContext, input)
                key to SecretVaultStore.read(appContext, key)
            }) { (key, records) -> openVault(key, records) }
        } else {
            if (input != confirmPin) {
                error = "The PINs don’t match."
                return
            }
            val migrate = needsMigration
            runVault({
                val records = if (migrate) SecretVaultStore.readLegacy(appContext) else emptyList()
                val key = SecretVaultAccess.create(appContext, input, records)
                if (migrate) SecretVaultStore.removeLegacy(appContext)
                key to records
            }) { (key, records) ->
                hasPin = true
                needsMigration = false
                migrationApproved = false
                openVault(key, records)
            }
        }
    }

    LaunchedEffect(entries != null, generation) {
        if (entries != null) {
            delay(SecretVaultStore.SessionMillis)
            lock("The vault locked automatically.")
        }
    }

    fun persist(values: List<VaultSecret>, saved: () -> Unit) {
        val key = sessionKey ?: return
        if (busy) return
        runVault({ SecretVaultStore.write(appContext, key, values) }) {
            entries = values
            saved()
        }
    }

    fun copy(value: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val clip = ClipData.newPlainText("Vault secret", value)
        clip.description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
        clipboard.setPrimaryClip(clip)
        if (android.os.Build.VERSION.SDK_INT < 33) {
            snackbar.currentSnackbarData?.dismiss()
            scope.launch { snackbar.showSnackbar("Copied", duration = SnackbarDuration.Short) }
        }
    }

    fun returnFromPage() {
        error = null
        when {
            editing -> { editing = false; fieldIndex = null }
            unlockOptions -> unlockOptions = false
            selected != null -> {
                fieldIndex = null
                selected = null
            }
            else -> { lock(); back() }
        }
    }

    BackHandler { if (!busy) returnFromPage() }
    val values = entries
    val item = values?.firstOrNull { it.id == selected }
    val vaultHome = values != null && item == null && !editing && !unlockOptions
    val backLabel = when {
        editing -> "← CANCEL"
        item != null || unlockOptions -> "← VAULT"
        else -> "← DAY THREAD"
    }
    Box(Modifier.fillMaxSize().background(if (LocalHomeGlass.current) Color.Transparent else Paper).statusBarsPadding().navigationBarsPadding().imePadding()) {
        key(values != null, selected, editing, unlockOptions) {
            val scroll = rememberScrollState()
            Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    ThemedBackButton(backLabel, onClick = { if (!busy) returnFromPage() })
                    if (values != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        if (vaultHome) {
                            if (canPinShortcut) {
                                VaultIconAction(Icons.Outlined.PushPin, "Add home screen shortcut", enabled = !busy) {
                                    if (!HomeScreenShortcuts.pinSecretVault(context)) {
                                        scope.launch { snackbar.showSnackbar("Could not add shortcut", duration = SnackbarDuration.Short) }
                                    }
                                }
                            }
                            VaultIconAction(Icons.Outlined.Settings, "Unlock options", enabled = !busy) {
                                error = null
                                unlockOptions = true
                            }
                        }
                        VaultIconAction(Icons.Outlined.Lock, "Lock vault", enabled = !busy) { lock() }
                    }
                }
                if (values != null && !unlockOptions) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("Show passwords", Modifier.weight(1f), color = Ink,
                            fontFamily = ManropeFamily, fontSize = 14.sp)
                        Switch(checked = showValues, onCheckedChange = {
                            showValues = it
                            display.edit().putBoolean("show_values", it).apply()
                        }, modifier = Modifier.semantics { contentDescription = "Show passwords" })
                    }
                }
                if (editing && values != null) {
                    SecretVaultEditor(item, busy, error, Modifier.weight(1f), showValues, fieldIndex) { updated ->
                            persist(if (item == null) values + updated else values.map { if (it.id == updated.id) updated else it }) {
                                selected = updated.id
                                fieldIndex = null
                                editing = false
                            }
                        }
                    } else Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll)
                    .padding(top = 14.dp, bottom = if (vaultHome) 90.dp else 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (showProgress && values != null) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Accent, trackColor = Tile)
                    error?.let { message ->
                        Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = RailRed)
                    }
                    when {
                        values == null -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Caption("LOCKED")
                                DayThreadHeading("Secret vault")
                                if (destination != null) {
                                    BodyCaption("Unlock again to confirm your export. No secrets have been written yet.")
                                    HapticTextButton(onClick = { destination = null }) { Text("Cancel export") }
                                }
                            }
                            ThreadGlassPanel(16.dp) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Lock, null, tint = Accent, modifier = Modifier.size(19.dp))
                                        Text(if (hasPin) "Unlock your vault" else "Create a vault PIN",
                                            fontFamily = ManropeFamily, fontSize = 18.sp, color = Ink)
                                    }
                                    if (needsMigration && !migrationApproved) {
                                        BodyCaption("Confirm your Android screen lock once to bring your existing secrets into the PIN-protected vault.")
                                        VaultAction("Verify existing vault", filled = true, enabled = !busy) { promptAndroid(VaultAuthAction.MIGRATE) }
                                    } else {
                                        BodyCaption(if (hasPin) "Enter your separate vault PIN." else "Choose 6 to 16 digits. Keep your PIN safe. There’s no PIN reset.")
                                        VaultInput(pin, { pin = it.filter { digit -> digit in '0'..'9' }.take(16) },
                                            "Vault PIN", singleLine = true, secret = true, enabled = !busy, keyboard = KeyboardType.NumberPassword)
                                        if (!hasPin) VaultInput(confirmPin, { confirmPin = it.filter { digit -> digit in '0'..'9' }.take(16) },
                                            "Confirm vault PIN", singleLine = true, secret = true, enabled = !busy, keyboard = KeyboardType.NumberPassword)
                                        if (hasPin && androidEnabled) VaultAction("Use Android unlock", enabled = !busy && androidAvailable) {
                                            promptAndroid(VaultAuthAction.UNLOCK_ANDROID)
                                        }
                                    }
                                }
                            }
                        }
                        unlockOptions -> {
                            DayThreadHeading("Unlock options")
                            ThreadGlassPanel(16.dp) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Caption("VAULT PIN")
                                    BodyCaption("Your separate PIN is always available.")
                                    HorizontalDivider(color = Muted.copy(alpha = 0.25f))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Android unlock", color = Ink, fontFamily = ManropeFamily, fontSize = 16.sp)
                                            BodyCaption(if (androidAvailable) "Use a supported face, fingerprint, or device screen lock."
                                                else "Set a secure screen lock to enable Android unlock.")
                                        }
                                        Switch(checked = androidEnabled, enabled = !busy && (androidAvailable || androidEnabled),
                                            modifier = Modifier.semantics { contentDescription = "Android unlock" },
                                            onCheckedChange = { enable ->
                                                if (enable) promptAndroid(VaultAuthAction.ENABLE_ANDROID)
                                                else runVault({ SecretVaultAccess.disableAndroid(appContext) }) { androidEnabled = false }
                                            })
                                    }
                                    if (!androidAvailable && !androidEnabled) VaultAction("Open device security settings") {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                                    }
                                }
                            }
                        }
                        item != null -> SecretVaultDetail(
                            item, busy, showValues, copy = ::copy,
                            editField = { fieldIndex = it; error = null; editing = true },
                            pin = { persist(values.map { if (it.id == item.id) it.copy(pinned = !it.pinned) else it }) {} },
                            edit = { fieldIndex = null; error = null; editing = true },
                            delete = { confirmingDelete = true },
                            openSite = { uri ->
                                try { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)) }
                                catch (_: ActivityNotFoundException) { error = "No browser is available to open this link." }
                            }
                        )
                        else -> {
                            SecretVaultList(values, query, { query = it }, filter, { filter = it },
                                export = if (values.isEmpty() || busy) null else ({ chooseExport = true }),
                                open = { selected = it.id }, copy = ::copy, showValues = showValues,
                                editField = { entry, index ->
                                    selected = entry.id
                                    fieldIndex = index
                                    error = null
                                    editing = true
                                })
                        }
                    }
                }
                if (values == null && (!needsMigration || migrationApproved)) {
                    VaultFooter(
                        label = when {
                            showProgress && hasPin -> "Unlocking…"
                            showProgress -> "Creating…"
                            hasPin -> "Unlock vault"
                            else -> "Create vault"
                        },
                        enabled = !busy && pin.length >= 6 && (hasPin || confirmPin.length >= 6),
                        onClick = ::submitPin
                    )
                }
            }
            if (vaultHome) {
                FloatingActionButton(
                    onClick = rememberAppHapticAction { error = null; editing = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp)
                        .then(if (LocalHomeGlass.current) Modifier.dayHomeGlass(17.dp, Paper) else Modifier),
                    shape = if (LocalHomeGlass.current) RoundedCornerShape(17.dp) else CircleShape,
                    containerColor = overlayContainerColor(ActionFill.copy(alpha = if (com.example.alivetasks.ui.theme.LocalDarkAppearance.current) 1f else 0.60f)),
                    contentColor = if (LocalHomeGlass.current) Ink else ActionLabel,
                    elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
                ) {
                    Icon(Icons.Outlined.Add, "Add secret", modifier = Modifier.size(25.dp))
                }
            }
        }
        ThreadFeedbackHost(state = snackbar, modifier = Modifier.align(Alignment.BottomCenter)
            .padding(horizontal = 12.dp, vertical = if (vaultHome) 82.dp else 12.dp))
    }
    if (vaultHome && values != null && !busy) {
        val target = destination
        if (chooseExport) {
            val excelAvailable = remember(values) { VaultExport.fitsExcel(values) }
            ThreadAlertDialog(
                onDismissRequest = { chooseExport = false }, containerColor = Paper,
                title = { Text("Export all secrets?", color = Ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BodyCaption("Includes all ${values.size} entries, even those hidden by filters.")
                        Text("Both files are unencrypted. Anyone with the file can read your passwords and keys.",
                            color = RailRed, fontSize = 14.sp)
                        BodyCaption("Choose a private location, then unlock again to confirm.")
                        VaultExportFormat.entries.forEach { format ->
                            VaultAction("${format.label} (.${format.extension})", modifier = Modifier.fillMaxWidth(),
                                enabled = format != VaultExportFormat.EXCEL || excelAvailable) {
                                chooseExport = false
                                val picker = if (format == VaultExportFormat.TEXT) textPicker else excelPicker
                                try {
                                    picker.launch("Vault-${System.currentTimeMillis()}.${format.extension}")
                                } catch (_: ActivityNotFoundException) {
                                    exportMessage = "No document picker is available. Your vault is unchanged."
                                }
                            }
                        }
                        if (!excelAvailable) BodyCaption("These entries exceed Excel’s limits. Use Text to keep every value.")
                    }
                },
                confirmButton = { TextButton(onClick = { chooseExport = false }) { Text("Cancel") } }
            )
        } else if (target != null) {
            val (format, uri) = target
            ThreadAlertDialog(
                onDismissRequest = { destination = null }, containerColor = Paper,
                title = { Text("Save unencrypted ${format.label} file?", color = Ink) },
                text = { BodyCaption("Write all ${values.size} entries to the location you chose? The exported file has no PIN protection. Your vault will stay unchanged.") },
                dismissButton = { TextButton(onClick = { destination = null }) { Text("Cancel") } },
                confirmButton = {
                    TextButton(onClick = {
                        destination = null
                        val total = values.size
                        val fields = values.sumOf { it.fields.size }
                        runVault({
                            try {
                                VaultExport.write(appContext.contentResolver, uri, format, values)
                            } catch (cancel: CancellationException) {
                                throw cancel
                            } catch (_: Exception) {
                                VaultExportResult.FAILED
                            }
                        }) { result ->
                            exportMessage = when (result) {
                                VaultExportResult.VERIFIED -> "Saved and verified $total entries ($fields fields). Open the file and check it before deleting anything."
                                VaultExportResult.UNVERIFIED -> "File written, but this location did not allow verification. Check the file before deleting anything."
                                VaultExportResult.FAILED -> "Export failed. The file may be incomplete. Keep your vault entries and try a new file in a private local folder."
                            }
                        }
                    }) { Text("Export all") }
                }
            )
        }
        exportMessage?.let { message ->
            ThreadAlertDialog(onDismissRequest = { exportMessage = null }, containerColor = Paper,
                title = { Text("Vault export", color = Ink) }, text = { BodyCaption(message) },
                confirmButton = { TextButton(onClick = { exportMessage = null }) { Text("Close") } })
        }
    }
    if (confirmingDelete && item != null && values != null) {
        ThreadAlertDialog(onDismissRequest = { confirmingDelete = false }, containerColor = Paper,
            title = { Text("Delete secret?", color = Ink) },
            text = { BodyCaption("This entry will be permanently removed from your vault.") },
            confirmButton = { TextButton(onClick = {
                confirmingDelete = false
                persist(values.filterNot { it.id == item.id }) { selected = null }
            }) { Text("Delete secret", color = RailRed) } },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("Cancel", color = Accent) } })
    }
}

@Composable
private fun VaultAction(
    label: String, filled: Boolean = false, enabled: Boolean = true,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val glass = LocalHomeGlass.current
    val background = when {
        !filled || !enabled -> Tile
        glass -> ActionFill
        else -> Ink
    }
    val foreground = when {
        !enabled -> Muted
        filled && glass -> ActionLabel
        filled -> Paper
        else -> Ink
    }
    Box(
        modifier.heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .glassAwareButtonBackground(12.dp, background, emphasized = filled && enabled)
            .appHapticClickable(
                enabled = enabled,
                role = androidx.compose.ui.semantics.Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = foreground, fontFamily = ManropeFamily, fontSize = 14.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun VaultIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    background: Boolean = true,
    onClick: () -> Unit
) {
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
        .semantics { contentDescription = label }
        .appHapticClickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(34.dp).then(if (background) Modifier.background(Tile, RoundedCornerShape(10.dp)) else Modifier),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (enabled) Accent else Muted, modifier = Modifier.size(17.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecretVaultList(
    entries: List<VaultSecret>, query: String, search: (String) -> Unit,
    filter: SecretKind?, chooseFilter: (SecretKind?) -> Unit,
    export: (() -> Unit)?, open: (VaultSecret) -> Unit, copy: (String) -> Unit,
    showValues: Boolean, editField: (VaultSecret, Int) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) { DayThreadHeading("Secret vault") }
        if (export != null) VaultAction("Export", onClick = export)
    }
    BasicTextField(
        value = query, onValueChange = search, singleLine = true,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Search secrets" },
        textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 13.sp, fontFamily = ManropeFamily),
        cursorBrush = SolidColor(Accent),
        decorationBox = { input ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(Tile, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) BodyCaption("Find a name, username or website")
                    input()
                }
            }
        }
    )
    VaultTypePills(filter, includeAll = true, choose = chooseFilter)
    val (pinned, others) = remember(entries, filter, query) {
        val search = query.trim()
        entries.asSequence()
            .filter { (filter == null || it.kind == filter) &&
                (it.name.contains(search, ignoreCase = true) || it.fields.any { pair ->
                    pair.label.contains(search, ignoreCase = true) || pair.website.contains(search, ignoreCase = true)
                }) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            .partition { it.pinned }
    }
    if (pinned.isEmpty() && others.isEmpty()) {
        ThreadGlassPanel(16.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (entries.isEmpty()) "Your vault is empty" else "No matching secrets", color = Ink, fontFamily = ManropeFamily)
                BodyCaption(if (entries.isEmpty()) "Add a login, API key, or custom secret." else "Try another name or choose All.")
            }
        }
    }
    if (pinned.isNotEmpty()) VaultSection("PINNED", pinned, open, copy, showValues, editField)
    if (others.isNotEmpty()) VaultSection(if (pinned.isEmpty()) "SECRETS" else "OTHER SECRETS", others, open, copy, showValues, editField)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultTypePills(selected: SecretKind?, includeAll: Boolean, enabled: Boolean = true, choose: (SecretKind?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val kinds = if (includeAll) listOf(null) + SecretKind.entries else SecretKind.entries
        kinds.forEach { kind ->
            FilterChip(selected = selected == kind, enabled = enabled, onClick = { choose(kind) },
                label = { Text(kind?.label ?: "All", fontFamily = PlexMonoFamily, fontSize = 10.sp) },
                shape = RoundedCornerShape(12.dp),
                border = null,
                colors = FilterChipDefaults.filterChipColors(containerColor = Tile, labelColor = Ink,
                    selectedContainerColor = ActionFill, selectedLabelColor = ActionLabel))
        }
    }
}

@Composable
private fun VaultSection(
    label: String, entries: List<VaultSecret>, open: (VaultSecret) -> Unit,
    copy: (String) -> Unit, showValues: Boolean, editField: (VaultSecret, Int) -> Unit
) {
    Caption(label)
    entries.forEach { item ->
        ThreadGlassPanel(16.dp) {
            Column(Modifier.fillMaxWidth().padding(8.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(VaultShape)
                    .appHapticClickable { open(item) }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(if (item.pinned) Icons.Outlined.PushPin else Icons.Outlined.Key, null,
                        tint = Accent, modifier = Modifier.size(18.dp))
                    Text(item.name.ifBlank { item.kind.label }, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily,
                        fontSize = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Open secret", tint = Muted)
                }
                VaultFields(item, showValues, copy) { editField(item, it) }
            }
        }
    }
}

@Composable
private fun VaultFields(
    item: VaultSecret, showValues: Boolean, copy: (String) -> Unit,
    openSite: ((Uri) -> Unit)? = null, editField: (Int) -> Unit
) {
    val compact = openSite == null
    item.fields.forEachIndexed { index, field ->
        if (compact || index > 0) HorizontalDivider(color = Muted.copy(alpha = 0.18f))
        val login = item.kind == SecretKind.LOGIN && !field.legacyField
        val keyLabel = if (login) "Username or email" else "Key"
        val valueLabel = if (login) "Password" else "Value"
        VaultPairRow(keyLabel, field.label, compact, { editField(index) }) {
            copy(field.label)
        }
        VaultPairRow(valueLabel, if (showValues) field.value else "••••••••", compact,
            { editField(index) }) { copy(field.value) }
        if (openSite != null) {
            safeWebsite(field.website)?.let { uri ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(VaultShape)
                    .appHapticClickable { openSite(uri) }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(uri.host.orEmpty(), Modifier.weight(1f), color = Ink, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Outlined.OpenInNew, "Open website", tint = Accent, modifier = Modifier.size(18.dp))
                }
            }
            if (field.notes.isNotBlank()) BodyCaption(field.notes)
        }
    }
}

@Composable
private fun VaultPairRow(label: String, value: String, compact: Boolean, edit: () -> Unit, copy: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).heightIn(min = 56.dp).clip(VaultShape)
            .appHapticClickable(onClick = edit).padding(8.dp),
            verticalArrangement = Arrangement.Center) {
            Caption("$label ↗")
            Text(value, color = Ink, fontFamily = PlexMonoFamily, fontSize = 14.sp,
                maxLines = if (compact) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
        }
        VaultIconAction(Icons.Outlined.ContentCopy, "Copy $label", onClick = copy)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecretVaultDetail(
    item: VaultSecret, busy: Boolean, showValues: Boolean, editField: (Int) -> Unit,
    copy: (String) -> Unit, pin: () -> Unit, edit: () -> Unit, delete: () -> Unit, openSite: (Uri) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Caption(item.kind.label.uppercase())
        DayThreadHeading(item.name.ifBlank { item.kind.label })
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VaultAction("Edit secret", filled = true, enabled = !busy, onClick = edit)
        VaultAction(if (item.pinned) "Unpin" else "Pin", enabled = !busy, onClick = pin)
    }
    safeWebsite(item.website)?.let { uri ->
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(VaultShape).background(Tile)
            .appHapticClickable { openSite(uri) }.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(uri.host.orEmpty(), Modifier.weight(1f), color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Icon(Icons.Outlined.OpenInNew, "Open website", tint = Accent, modifier = Modifier.size(18.dp))
        }
    }

    Caption("SECRET FIELDS")
    ThreadGlassPanel(16.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            VaultFields(item, showValues, copy, openSite, editField)
        }
    }
    if (item.notes.isNotBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Caption("NOTES")
            BodyCaption(item.notes)
        }
    }
    HorizontalDivider(color = Muted.copy(alpha = 0.25f))
    HapticTextButton(onClick = delete, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
        Text("Delete secret", color = RailRed)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecretVaultEditor(
    item: VaultSecret?, busy: Boolean, error: String?, modifier: Modifier,
    showValues: Boolean, fieldIndex: Int?, save: (VaultSecret) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var name by remember(item?.id) { mutableStateOf(item?.name.orEmpty()) }
    var kind by remember(item?.id) { mutableStateOf(item?.kind ?: SecretKind.LOGIN) }
    var website by remember(item?.id) { mutableStateOf(item?.website.orEmpty()) }
    var notes by remember(item?.id) { mutableStateOf(item?.notes.orEmpty()) }
    var fields by remember(item?.id) { mutableStateOf(item?.fields ?: kind.fields.map { SecretField(it) }) }
    var attempted by remember(item?.id) { mutableStateOf(false) }
    val websiteInvalid = website.isNotBlank() && safeWebsite(website.trim()) == null
    var expanded by remember { mutableStateOf(setOf<Int>()) }
    fun changeField(index: Int, field: SecretField) {
        fields = fields.toMutableList().apply { set(index, field) }
    }

    Column(modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(top = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Accent, trackColor = Tile)
            error?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = RailRed) }
            DayThreadHeading(when {
                fieldIndex != null -> "Pair details"
                item == null -> "Add secret"
                else -> "Edit secret"
            })
            if (fieldIndex == null) {
                VaultTypePills(kind, includeAll = false, enabled = !busy) { option ->
                    if (option != null) {
                        if (item == null && fields == kind.fields.map { SecretField(it) }) {
                            fields = option.fields.map { SecretField(it) }
                        }
                        kind = option
                    }
                }
                VaultInput(name, { name = it }, "Name (optional)", singleLine = true, enabled = !busy)
            }
            fields.forEachIndexed { index, field ->
                if (fieldIndex != null && index != fieldIndex) return@forEachIndexed
                val login = kind == SecretKind.LOGIN && !field.legacyField
                val invalid = field.website.isNotBlank() && safeWebsite(field.website.trim()) == null
                ThreadGlassPanel(16.dp) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VaultInput(field.label, { changeField(index, field.copy(label = it)) },
                            if (login) "Username or email" else "Key", singleLine = true, enabled = !busy,
                            error = (if (login) "Enter a username or email." else "Enter a key.")
                                .takeIf { attempted && field.label.isBlank() })
                        VaultInput(field.value, { changeField(index, field.copy(value = it)) },
                            if (login) "Password" else "Value", secret = true, reveal = showValues,
                            enabled = !busy, error = (if (login) "Enter a password." else "Enter a value.")
                                .takeIf { attempted && field.value.isBlank() })
                        if (fieldIndex == null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VaultAction(if (index in expanded) "Hide details" else "Website & notes",
                                    enabled = !busy, modifier = Modifier.weight(1f)) {
                                    expanded = if (index in expanded) expanded - index else expanded + index
                                }
                                if (fields.size > 1) VaultIconAction(Icons.Outlined.RemoveCircleOutline,
                                    "Remove pair ${index + 1}", enabled = !busy, background = false) {
                                    fields = fields.toMutableList().apply { removeAt(index) }
                                    expanded = emptySet()
                                }
                            }
                        }
                        if (fieldIndex != null || index in expanded || (attempted && invalid)) {
                            VaultInput(field.website, { changeField(index, field.copy(website = it)) },
                                "Website (optional)", singleLine = true, keyboard = KeyboardType.Uri, enabled = !busy,
                                error = "Enter a full link starting with https:// or http://.".takeIf { attempted && invalid })
                            VaultInput(field.notes, { changeField(index, field.copy(notes = it)) },
                                "Notes (optional)", enabled = !busy)
                        }
                    }
                }
            }
            if (fieldIndex == null) VaultAction("+ Add pair", enabled = !busy) { fields = fields + SecretField("") }
            if (fieldIndex == null && (item?.website?.isNotBlank() == true || item?.notes?.isNotBlank() == true)) {
                Caption("SECRET DETAILS")
                VaultInput(website, { website = it }, "Website (optional)", singleLine = true, keyboard = KeyboardType.Uri,
                    enabled = !busy, error = "Enter a valid link.".takeIf { attempted && websiteInvalid })
                VaultInput(notes, { notes = it }, "Notes (optional)", enabled = !busy)
            }
        }
        VaultFooter(label = if (fieldIndex == null) "Save secret" else "Save pair", enabled = !busy) {
            attempted = true
            if ((fieldIndex != null || !websiteInvalid) && fields.all {
                    it.label.isNotBlank() && it.value.isNotBlank() &&
                        (it.website.isBlank() || safeWebsite(it.website.trim()) != null)
                }) {
                keyboard?.hide()
                save(VaultSecret(item?.id ?: UUID.randomUUID().toString(), name.trim(), kind,
                    fields.map { it.copy(website = it.website.trim()) }, website.trim(), notes, item?.pinned ?: false))
            }
        }
    }
}

@Composable
private fun VaultFooter(label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Paper).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = Muted.copy(alpha = 0.25f))
        VaultAction(label, filled = true, enabled = enabled, modifier = Modifier.fillMaxWidth(), onClick = onClick)
    }
}

@Composable
private fun VaultInput(
    value: String, change: (String) -> Unit, label: String,
    singleLine: Boolean = false, secret: Boolean = false, enabled: Boolean = true,
    keyboard: KeyboardType = KeyboardType.Text, error: String? = null,
    modifier: Modifier = Modifier.fillMaxWidth(), reveal: Boolean = false
) {
    OutlinedTextField(value, change, modifier, enabled = enabled, singleLine = singleLine,
        maxLines = if (singleLine) 1 else 5, label = { Text(label) }, shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (secret && keyboard == KeyboardType.Text) KeyboardType.Password else keyboard, autoCorrectEnabled = !secret),
        visualTransformation = if (secret && !reveal) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        isError = error != null, supportingText = error?.let { { Text(it) } },
        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink, unfocusedTextColor = Ink,
            focusedBorderColor = Accent, unfocusedBorderColor = Muted.copy(alpha = 0.65f), cursorColor = Accent,
            focusedLabelColor = Accent, unfocusedLabelColor = Muted, errorBorderColor = RailRed,
            errorLabelColor = RailRed, errorSupportingTextColor = RailRed))
}

