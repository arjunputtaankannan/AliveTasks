package com.example.alivetasks.ui.daythread

import android.app.Activity
import android.os.SystemClock
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.onPreviewKeyEvent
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
import com.example.alivetasks.ui.theme.ActionNavy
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.withResumed
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.alivetasks.data.crypto.VaultContents
import com.example.alivetasks.data.crypto.SecretVaultAccess
import com.example.alivetasks.data.crypto.SecretVaultStore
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
import javax.crypto.SecretKey

internal tailrec fun Context.findVaultActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findVaultActivity()
    else -> null
}

internal fun safeWebsite(value: String): Uri? {
    val text = value.trim()
    if (text.isBlank()) return null
    val address = if (text.startsWith("https://", true) || text.startsWith("http://", true)) text
        else "https://$text"
    val uri = runCatching { URI(address) }.getOrNull() ?: return null
    return if ((uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) &&
        !uri.host.isNullOrBlank() && uri.userInfo == null && uri.port <= 65535 && !uri.rawAuthority.endsWith(":")) Uri.parse(uri.toASCIIString()).normalizeScheme() else null
}

private enum class VaultAuthAction { MIGRATE, ENABLE_ANDROID, UNLOCK_ANDROID }

internal fun Modifier.vaultInteraction(active: () -> Unit) =
    onPreviewKeyEvent { active(); false }.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial)
                active()
            }
        }
    }

private const val VaultTimeoutMessage = "Alive Secrets locked after 90 seconds of inactivity."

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
    var entries by remember { mutableStateOf<VaultContents?>(null) }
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
    var busy by remember { mutableStateOf(false) }
    var showProgress by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val display = remember { appContext.getSharedPreferences("vault_display", Context.MODE_PRIVATE) }
    var showValues by remember { mutableStateOf(display.getBoolean("show_values", true)) }
    var editing by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var lastInput by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    fun active() {
        lastInput = SystemClock.elapsedRealtime()
        secondsLeft = 0
    }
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
        editing = false
        secondsLeft = 0
        chooseExport = false
        exportMessage = null
        if (entries != null) destination = null
        entries = null
        sessionKey = null
        unlockOptions = false
        pin = ""
        confirmPin = ""
        migrationApproved = false
        error = message
        snackbar.currentSnackbarData?.dismiss()
    }

    DisposableEffect(lifecycle, context) {
        val window = context.findVaultActivity()?.window
        val previouslySecure = window?.attributes?.flags?.and(WindowManager.LayoutParams.FLAG_SECURE) != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        // Compose reserves IME space. Android's automatic pan would lift the search row twice.
        val oldMode = window?.attributes?.softInputMode
        if (window != null && oldMode != null) {
            val adjustment = if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                else WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            window.setSoftInputMode((oldMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or adjustment)
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) lock()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            biometricCancellation?.cancel()
            pendingKey = null
            if (oldMode != null) window?.setSoftInputMode(oldMode)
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

    fun openVault(key: SecretKey, records: VaultContents) {
        sessionKey = key
        active()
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
                val records = if (migrate) SecretVaultStore.readLegacy(appContext) else VaultContents()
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

    LaunchedEffect(entries != null, generation, editing) {
        if (entries == null || editing) return@LaunchedEffect
        active()
        while (true) {
            val remaining = SecretVaultStore.SessionMillis - (SystemClock.elapsedRealtime() - lastInput)
            when {
                remaining <= 0 -> {
                    lock(VaultTimeoutMessage)
                    break
                }
                remaining <= 15_000 -> {
                    secondsLeft = ((remaining + 999) / 1000).toInt()
                    delay(remaining.coerceAtMost(1000))
                }
                else -> delay(remaining - 15_000)
            }
        }
    }

    fun persist(values: VaultContents, saved: () -> Unit) {
        val key = sessionKey ?: return
        if (busy) return
        runVault({ SecretVaultStore.write(appContext, key, values) }) {
            entries = values
            saved()
        }
    }

    fun copy(value: String, label: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val clip = ClipData.newPlainText("Vault secret", value)
        clip.description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
        clipboard.setPrimaryClip(clip)
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar("$label copied", duration = SnackbarDuration.Short) }
    }

    fun returnFromPage() {
        error = null
        if (unlockOptions) unlockOptions = false else { lock(); back() }
    }

    BackHandler { if (!busy) returnFromPage() }
    val contents = entries
    val vaultHome = contents != null && !unlockOptions
    Box(Modifier.fillMaxSize().background(if (LocalHomeGlass.current) Color.Transparent else Paper)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(bottom = if (vaultHome && !editing &&
            WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0) 4.dp else 16.dp)
        .vaultInteraction(::active)) {
        if (contents != null && !unlockOptions) {
            VaultBrowser(contents, busy, showValues, error, ::persist, ::copy,
                back = ::returnFromPage, lock = { lock() }, activity = ::active,
                onEditing = { editing = it; active() },
                toggleVisibility = {
                    showValues = it
                    display.edit().putBoolean("show_values", it).apply()
                },
                unlockSettings = { unlockOptions = true },
                shortcut = if (!canPinShortcut) null else ({
                    if (!HomeScreenShortcuts.pinSecretVault(context)) {
                        scope.launch { snackbar.showSnackbar("Could not add shortcut", duration = SnackbarDuration.Short) }
                    }
                }),
                export = { chooseExport = true },
                openSite = { uri ->
                    val action = when (uri.scheme) {
                        "mailto" -> Intent.ACTION_SENDTO
                        "tel" -> Intent.ACTION_DIAL
                        else -> Intent.ACTION_VIEW
                    }
                    try {
                        context.startActivity(Intent(action, uri).apply {
                            if (action == Intent.ACTION_VIEW) addCategory(Intent.CATEGORY_BROWSABLE)
                        })
                    } catch (_: ActivityNotFoundException) {
                        error = "No app is available to open this link."
                    }
                })
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
                ThemedBackButton(if (unlockOptions) "← VAULT" else "← DAY THREAD",
                    onClick = { if (!busy) returnFromPage() }, modifier = Modifier.padding(top = 8.dp))
                Column(Modifier.weight(1f).fillMaxWidth()
                    .wrapContentHeight(if (contents == null) Alignment.CenterVertically else Alignment.Top)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (showProgress && contents != null) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Accent, trackColor = Tile)
                    error?.takeUnless { it == VaultTimeoutMessage }?.let { message ->
                        Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = RailRed)
                    }
                    when {
                        contents == null -> {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(56.dp).background(Ink.copy(alpha = .08f), RoundedCornerShape(18.dp)),
                                    contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Lock, "Locked", tint = Ink, modifier = Modifier.size(26.dp))
                                }
                                DayThreadHeading("Alive Secrets")
                                if (destination != null) {
                                    BodyCaption("Unlock again to confirm your export. No secrets have been written yet.")
                                    HapticTextButton(onClick = { destination = null }) { Text("Cancel export") }
                                }
                            }
                            ThreadGlassPanel(16.dp) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (needsMigration && !migrationApproved) {
                                        BodyCaption("Confirm your Android screen lock once to bring your existing secrets into the PIN-protected vault.")
                                        VaultAction("Verify existing vault", filled = true, enabled = !busy) { promptAndroid(VaultAuthAction.MIGRATE) }
                                    } else {
                                        if (!hasPin) BodyCaption("Choose 6 to 16 digits. Keep your PIN safe. There’s no PIN reset.")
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
                                        Switch(checked = androidEnabled, colors = appSwitchColors(), enabled = !busy && (androidAvailable || androidEnabled),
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
                    }
                }
                if (error == VaultTimeoutMessage) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        .background(Ink.copy(alpha = .08f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.Schedule, null, Modifier.size(20.dp), Ink)
                        Text(VaultTimeoutMessage, color = Ink, fontFamily = ManropeFamily,
                            fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }
                if (contents == null && (!needsMigration || migrationApproved)) {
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
        }
        if (secondsLeft > 0 && contents != null && !editing) {
            Surface(Modifier.align(Alignment.TopCenter).padding(8.dp), shape = RoundedCornerShape(16.dp),
                color = Paper, shadowElevation = 4.dp) {
                Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Idle · Locking in ${secondsLeft}s", Modifier.weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite }, color = Ink)
                    TextButton(onClick = ::active) { Text("Stay unlocked", color = Ink) }
                }
            }
        }
        ThreadFeedbackHost(state = snackbar, modifier = Modifier.align(Alignment.BottomCenter)
            .padding(horizontal = 12.dp, vertical = if (vaultHome) 120.dp else 12.dp))
    }
    if (vaultHome && !busy) {
        val values = remember(contents) {
            val names = contents.groups.associate { it.id to it.name }
            contents.pairs.filter { it.deletedAt == 0L }.map { it.copy(groupId = names[it.groupId].orEmpty()) }
        }
        val target = destination
        if (chooseExport) {
            val excelAvailable = remember(values) { VaultExport.fitsExcel(values) }
            ThreadAlertDialog(
                onDismissRequest = { chooseExport = false }, containerColor = Paper,
                title = { Text("Export all secrets?", color = Ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BodyCaption("Includes all ${values.size} entries, including filtered pairs. Deleted pairs are excluded.")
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
}

@Composable
internal fun VaultAction(
    label: String, filled: Boolean = false, enabled: Boolean = true,
    modifier: Modifier = Modifier, pinAction: Boolean = false, onClick: () -> Unit
) {
    val navy = pinAction && LocalHomeGlass.current && LocalGlassWallpaperSelected.current
    val background = when {
        !filled || (!enabled && !pinAction) -> Tile
        navy -> ActionNavy
        else -> ActionFill
    }
    val foreground = when {
        !enabled && !pinAction -> Muted
        navy -> Color.White
        filled -> ActionLabel
        else -> Ink
    }
    Box(
        modifier.heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .glassAwareButtonBackground(12.dp,
                if (pinAction && !enabled) background.copy(alpha = .68f) else background,
                emphasized = filled && enabled)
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
internal fun VaultIconAction(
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

@Composable
private fun VaultFooter(label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = Muted.copy(alpha = 0.25f))
        VaultAction(label, filled = true, enabled = enabled, modifier = Modifier.fillMaxWidth(),
            pinAction = true, onClick = onClick)
    }
}

@Composable
internal fun VaultInput(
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

