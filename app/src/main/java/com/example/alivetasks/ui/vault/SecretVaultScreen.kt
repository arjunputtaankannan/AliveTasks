package com.example.alivetasks.ui.vault

import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.navigation.*

import com.example.alivetasks.ui.common.*
import android.app.Activity
import android.os.SystemClock
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.onPreviewKeyEvent
import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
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
import com.example.alivetasks.data.backup.CloudBackups
import com.example.alivetasks.data.backup.DriveBackupFile
import com.example.alivetasks.data.backup.DriveAuthorizationRequired
import com.example.alivetasks.ui.search.ThreadSearchMatch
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

private enum class VaultAuthAction { MIGRATE, ENABLE_ANDROID, UNLOCK_ANDROID, VERIFY_OPERATION }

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
internal fun SecretVaultScreen(
    back: () -> Unit,
    searchContent: (@Composable (VaultHomeSearch) -> Unit)? = null,
    initialCreation: VaultCreationAction? = null,
    openLibrary: (() -> Unit)? = null,
    foregroundSession: VaultForegroundSession? = null
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val appContext = context.applicationContext
    val credentials = remember(context) { context.getSystemService(KeyguardManager::class.java) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var pendingCreation by remember(initialCreation) { mutableStateOf(initialCreation) }
    var copyFeedback by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var passwordOnReturn by remember { mutableStateOf<String?>(null) }
    var backupTarget by remember { mutableStateOf<Pair<Uri, Boolean>?>(null) }
    val cloudBackups = remember(appContext) { CloudBackups(appContext) }
    var chooseBackupLocation by remember { mutableStateOf<Boolean?>(null) }
    var cloudBackupPrompt by remember { mutableStateOf(false) }
    var cloudBackupFiles by remember { mutableStateOf<List<DriveBackupFile>?>(null) }
    var cloudRestoreFile by remember { mutableStateOf<DriveBackupFile?>(null) }
    var restorePreview by remember { mutableStateOf<VaultContents?>(null) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var backupPickerOpen by remember { mutableStateOf(false) }
    var backupVerification by remember { mutableStateOf<(() -> Unit)?>(null) }
    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
        uri ->
        backupPickerOpen = false
        if (uri != null) backupTarget = uri to false
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        uri ->
        backupPickerOpen = false
        if (uri != null) backupTarget = uri to true
    }
    val canPinShortcut = remember(context) { HomeScreenShortcuts.canPinVault(context) }
    var entries by remember { mutableStateOf<VaultContents?>(null) }
    var chooseExport by remember { mutableStateOf(false) }
    var exportVerification by remember { mutableStateOf<VaultExportFormat?>(null) }
    var exportPickerFormat by remember { mutableStateOf<VaultExportFormat?>(null) }
    var verificationPin by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf<Pair<VaultExportFormat, Uri>?>(null) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    // The system picker can stay open while the vault inactivity timer runs.
    val textPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(VaultExportFormat.TEXT.mime)) { uri ->
        if (exportPickerFormat == VaultExportFormat.TEXT) {
            exportPickerFormat = null
            destination = uri?.let { VaultExportFormat.TEXT to it }
        }
    }
    val excelPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(VaultExportFormat.EXCEL.mime)) { uri ->
        if (exportPickerFormat == VaultExportFormat.EXCEL) {
            exportPickerFormat = null
            destination = uri?.let { VaultExportFormat.EXCEL to it }
        }
    }
    var busy by remember { mutableStateOf(false) }
    var showProgress by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val display = remember { appContext.getSharedPreferences("vault_display", Context.MODE_PRIVATE) }
    var keepUnlocked by remember {
        mutableStateOf(foregroundSession != null && display.getBoolean("keep_unlocked_in_app", false))
    }
    val browse = remember(display) { VaultBrowseState(display) }
    var showValues by remember { mutableStateOf(display.getBoolean("show_values", true)) }
    var editing by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var lastInput by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    fun active() {
        lastInput = SystemClock.elapsedRealtime()
        secondsLeft = 0
    }
    var generation by remember { mutableIntStateOf(0) }
    var requestDefaultUnlock by remember { mutableStateOf(true) }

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

    fun lock(message: String? = null, preserveFileSelection: Boolean = false, promptOnReturn: Boolean = true) {
        requestDefaultUnlock = promptOnReturn
        foregroundSession?.key = null
        generation++
        editing = false
        secondsLeft = 0
        chooseExport = false
        backupVerification = null
        if (promptAction == VaultAuthAction.VERIFY_OPERATION) {
            promptAction = null
            biometricCancellation?.cancel()
            biometricCancellation = null
            busy = false
        }
        if (!preserveFileSelection) {
            exportVerification = null
            exportPickerFormat = null
            destination = null
            backupTarget = null
        }
        verificationPin = ""
        exportMessage = null
        chooseBackupLocation = null
        cloudBackupPrompt = false
        cloudBackupFiles = null
        cloudRestoreFile = null
        restorePreview = null
        backupMessage = null
        copyFeedback?.cancel()
        passwordOnReturn = null
        entries = null
        sessionKey = null
        pendingKey = null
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
        // Edge-to-edge resize delivers updated IME insets when the keyboard changes height.
        val oldMode = window?.attributes?.softInputMode
        if (window != null && oldMode != null) {
            window.setSoftInputMode((oldMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && keepUnlocked && (entries != null || busy) &&
                !backupPickerOpen && exportPickerFormat == null && promptAction != VaultAuthAction.VERIFY_OPERATION) {
                // Keep the pending file selection so it can resume after the next unlock.
                lock(preserveFileSelection = true)
            } else if (event == Lifecycle.Event.ON_RESUME && !keepUnlocked && entries != null && !editing &&
                SystemClock.elapsedRealtime() - lastInput >= SecretVaultStore.SessionMillis
            ) lock(VaultTimeoutMessage)
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            biometricCancellation?.cancel()
            pendingKey = null
            entries = null
            sessionKey = null
            if (oldMode != null) window.setSoftInputMode(oldMode)
            if (!previouslySecure) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun reportFailure(failure: Exception) {
        when (failure) {
            is SecretVaultAccess.IncorrectPin -> error =
                if (failure.waitSeconds > 0) "Incorrect PIN. Try again in ${failure.waitSeconds} seconds."
                else "Incorrect vault PIN."
            is SecretVaultAccess.RetryLater -> error = "Try again in ${failure.seconds} seconds."
            is UserNotAuthenticatedException -> lock("Android verification expired. Try again or use your vault PIN.", promptOnReturn = false)
            is KeyPermanentlyInvalidatedException -> lock("Android unlock changed. Use your vault PIN to open the vault.", promptOnReturn = false)
            else -> error = if (entries == null) "Couldn’t open the vault. Try again." else "Couldn’t save the change. Try again."
        }
    }

    fun <T> runVault(operation: suspend () -> T, complete: (T) -> Unit) {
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

    fun publishPairCount(records: VaultContents) {
        val count = records.pairs.count { it.deletedAt == 0L }
        if (display.getInt(VaultPairCount, -1) != count) {
            display.edit().putInt(VaultPairCount, count).apply()
        }
    }

    fun openVault(key: SecretKey, records: VaultContents) {
        if (keepUnlocked && !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        if (keepUnlocked) foregroundSession?.key = key
        sessionKey = key
        active()
        entries = records
        publishPairCount(records)
        pin = ""
        confirmPin = ""
    }

    fun launchVerifiedExport() {
        val format = exportVerification ?: return
        if (entries == null || sessionKey == null) return
        exportVerification = null
        verificationPin = ""
        exportPickerFormat = format
        active()
        val picker = if (format == VaultExportFormat.TEXT) textPicker else excelPicker
        try {
            picker.launch("Vault-${System.currentTimeMillis()}.${format.extension}")
        } catch (_: ActivityNotFoundException) {
            exportPickerFormat = null
            exportMessage = "No document picker is available."
        }
    }

    fun completeVerification() {
        val backup = backupVerification
        backupVerification = null
        if (backup != null) backup() else launchVerifiedExport()
    }

    fun verifyOperationPin() {
        if (busy || (exportVerification == null && backupVerification == null) || verificationPin.length < 6) return
        val input = verificationPin
        verificationPin = ""
        keyboard?.hide()
        active()
        runVault({ SecretVaultAccess.unlockPin(appContext, input) }) { completeVerification() }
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
            VaultAuthAction.VERIFY_OPERATION -> completeVerification()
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

    // Ask once per locked session, with a PIN fallback after cancellation.
    LaunchedEffect(lifecycle, requestDefaultUnlock, busy) {
        if (!requestDefaultUnlock || busy) return@LaunchedEffect
        lifecycle.withResumed {
            requestDefaultUnlock = false
            if (entries != null) return@withResumed
            val key = foregroundSession?.key
            if (keepUnlocked && key != null) {
                runVault({ SecretVaultStore.read(appContext, key) }) { openVault(key, it) }
            } else if (hasPin && androidEnabled && androidAvailable) {
                promptAndroid(VaultAuthAction.UNLOCK_ANDROID)
            }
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

    val verifyingOutsideVault = backupPickerOpen || exportPickerFormat != null ||
        promptAction == VaultAuthAction.VERIFY_OPERATION
    LaunchedEffect(entries != null, generation, editing, keepUnlocked, verifyingOutsideVault) {
        if (entries == null || editing || (keepUnlocked && !verifyingOutsideVault)) return@LaunchedEffect
        if (!verifyingOutsideVault) active()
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
            publishPairCount(values)
            saved()
        }
    }

    fun putOnClipboard(value: String) {
        active()
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val clip = ClipData.newPlainText("Vault secret", value)
        clip.description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
        clipboard.setPrimaryClip(clip)
    }

    fun showCopyFeedback(message: String, password: String?) {
        copyFeedback?.cancel()
        copyFeedback = scope.launch {
            val result = snackbar.showSnackbar(
                message,
                actionLabel = password?.let { "Copy password" },
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && password != null) {
                passwordOnReturn = null
                putOnClipboard(password)
            }
        }
    }

    fun copy(value: String, label: String, password: String?) {
        putOnClipboard(value)
        passwordOnReturn = password
        copyFeedback?.cancel()
        if (password != null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            showCopyFeedback("$label copied", password)
        }
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> copyFeedback?.cancel()
                Lifecycle.Event.ON_RESUME -> {
                    val password = passwordOnReturn
                    passwordOnReturn = null
                    if (password != null && entries != null &&
                        SystemClock.elapsedRealtime() - lastInput < SecretVaultStore.SessionMillis
                    ) showCopyFeedback("Password ready to copy", password)
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    fun returnFromPage() {
        error = null
        if (unlockOptions) {
            unlockOptions = false
        } else {
            if (!keepUnlocked) lock(promptOnReturn = false)
            back()
        }
    }

    BackHandler { if (!busy) returnFromPage() }
    val contents = entries
    val vaultHome = contents != null && !unlockOptions
    // The unlock screen covers the search results and uses the same page backdrop as the vault.
    if (searchContent != null && !vaultHome && LocalHomeGlass.current) ThreadFullscreenOverlay {}
    val viewport = if (searchContent != null && vaultHome) Modifier else Modifier
        .then(if (LocalHomeGlass.current) Modifier else Modifier.background(Paper))
        .vaultViewportPadding(
            compactWithKeyboard = vaultHome && !editing,
            addBottomPadding = !vaultHome || editing
        )
    Box(Modifier.fillMaxSize()
        .then(viewport)
        .then(if (searchContent != null && !vaultHome) {
            Modifier.clickable(interactionSource = null, indication = null, onClick = {})
        } else Modifier)
        .vaultInteraction(::active)) {
        if (contents != null && searchContent != null) {
            searchContent(VaultHomeSearch(
                matches = { query ->
                    val term = query.trim()
                    val current = entries
                    val groups = current?.groups.orEmpty().associate { it.id to it.name }
                    current?.pairs.orEmpty().filter {
                        it.deletedAt == 0L &&
                            (it.name.contains(term, ignoreCase = true) ||
                                groups[it.groupId]?.contains(term, ignoreCase = true) == true)
                    }.map {
                        ThreadSearchMatch(it.name, "Vault", it.id, copyable = it.homeSearchCopyField() != null)
                    }
                },
                copy = { id ->
                    entries?.pairs?.firstOrNull { it.id == id && it.deletedAt == 0L }
                        ?.homeSearchCopyField()?.let { copy(it.value, it.type.label, null) }
                }
            ))
            ThreadFeedbackHost(snackbar, Modifier.align(Alignment.TopCenter).safeDrawingPadding())
        } else if (contents != null && !unlockOptions) {
            VaultBrowser(contents, browse, busy, showValues, error, ::persist, ::copy, feedbackHost = snackbar,
                back = ::returnFromPage, logOut = { lock(promptOnReturn = false); back() }, activity = ::active,
                initialCreation = pendingCreation, onCreationOpened = { pendingCreation = null }, openLibrary = openLibrary,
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
                backup = { chooseBackupLocation = false },
                restoreBackup = { chooseBackupLocation = true },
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
            Column(Modifier.fillMaxSize().padding(horizontal = PageHorizontalInset)) {
                if (!unlockOptions && openLibrary != null) {
                    LibraryTrigger(onClick = { if (!busy) openLibrary() }, modifier = Modifier.padding(top = PageControlsTopPadding))
                } else {
                    ThemedBackButton(if (unlockOptions) "← VAULT" else "← DAY THREAD",
                        onClick = { if (!busy) returnFromPage() }, modifier = Modifier.padding(top = PageControlsTopPadding))
                }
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
                                    Icon(ModernIcons.Lock, "Locked", tint = Ink, modifier = Modifier.size(26.dp))
                                }
                                DayThreadHeading("Alive Secrets")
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
                                            Text("Android unlock", color = Ink, fontFamily = PrimaryFontFamily, fontSize = 16.sp)
                                            BodyCaption(if (androidAvailable) "Use a supported face, fingerprint, or device screen lock."
                                                else "Set a secure screen lock to enable Android unlock.")
                                        }
                                        ThreadSwitch(checked = androidEnabled, enabled = !busy && (androidAvailable || androidEnabled),
                                            modifier = Modifier.semantics { contentDescription = "Android unlock" },
                                            onCheckedChange = { enable ->
                                                if (enable) promptAndroid(VaultAuthAction.ENABLE_ANDROID)
                                                else runVault({ SecretVaultAccess.disableAndroid(appContext) }) { androidEnabled = false }
                                            })
                                    }
                                    if (!androidAvailable && !androidEnabled) VaultAction("Open device security settings") {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                                    }
                                    if (foregroundSession != null) {
                                        HorizontalDivider(color = Muted.copy(alpha = 0.25f))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("Keep unlocked while the app is open", color = Ink,
                                                    fontFamily = PrimaryFontFamily, fontSize = 16.sp)
                                                BodyCaption("Unlock once per app session. Alive Secrets locks when you leave the app or log out.")
                                            }
                                            ThreadSwitch(checked = keepUnlocked, enabled = !busy,
                                                modifier = Modifier.semantics { contentDescription = "Keep unlocked while the app is open" },
                                                onCheckedChange = { enabled ->
                                                    keepUnlocked = enabled
                                                    active()
                                                    foregroundSession.key = if (enabled) sessionKey else null
                                                    display.edit().putBoolean("keep_unlocked_in_app", enabled).apply()
                                                })
                                        }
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
                        Icon(ModernIcons.Clock, null, Modifier.size(20.dp), Ink)
                        Text(VaultTimeoutMessage, color = Ink, fontFamily = PrimaryFontFamily,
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
            ThreadOverlaySurface(Modifier.align(Alignment.TopCenter).padding(8.dp), radius = 16.dp,
                color = Paper, shadowElevation = 4.dp) {
                Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Idle · Locking in ${secondsLeft}s", Modifier.weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite }, color = Ink)
                    ThreadTextButton(onClick = ::active) { Text("Stay unlocked", color = Ink) }
                }
            }
        }
    }
    if (vaultHome && !busy && searchContent == null) {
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
                        BodyCaption("Verify before choosing where to save the file.")
                        VaultExportFormat.entries.forEach { format ->
                            VaultAction("${format.label} (.${format.extension})", modifier = Modifier.fillMaxWidth(),
                                enabled = format != VaultExportFormat.EXCEL || excelAvailable) {
                                chooseExport = false
                                exportVerification = format
                                verificationPin = ""
                                error = null
                                active()
                            }
                        }
                        if (!excelAvailable) BodyCaption("These entries exceed Excel’s limits. Use Text to keep every value.")
                    }
                },
                confirmButton = { ThreadTextButton(onClick = { chooseExport = false }) { Text("Cancel") } }
            )
        } else if (exportVerification != null || backupVerification != null) {
            val cancel = {
                backupVerification = null
                exportVerification = null
                verificationPin = ""
                error = null
            }
            ThreadAlertDialog(
                onDismissRequest = cancel, containerColor = Paper,
                title = { Text(if (backupVerification != null) "Verify backup access" else "Verify export", color = Ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VaultInput(verificationPin, { value -> verificationPin = value.filter { it in '0'..'9' }.take(16); active() },
                            "Vault PIN", singleLine = true, secret = true, keyboard = KeyboardType.NumberPassword,
                            error = error)
                        if (androidEnabled && androidAvailable) {
                            VaultAction("Use Android verification", enabled = !busy) { promptAndroid(VaultAuthAction.VERIFY_OPERATION) }
                        }
                    }
                },
                dismissButton = { ThreadTextButton(onClick = cancel) { Text("Cancel") } },
                confirmButton = {
                    ThreadTextButton(primary = true, onClick = ::verifyOperationPin, enabled = !busy && verificationPin.length >= 6) { Text("Continue") }
                }
            )
        } else if (target != null) {
            val (format, uri) = target
            ThreadAlertDialog(
                onDismissRequest = { destination = null }, containerColor = Paper,
                title = { Text("Save unencrypted ${format.label} file?", color = Ink) },
                text = { BodyCaption("Write all ${values.size} entries to the location you chose? The exported file has no PIN protection. Your vault will stay unchanged.") },
                dismissButton = { ThreadTextButton(onClick = { destination = null }) { Text("Cancel") } },
                confirmButton = {
                    ThreadTextButton(onClick = {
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
        chooseBackupLocation?.let { restoring ->
            val drive = cloudBackups.store.settings()?.drive
            ThreadAlertDialog(
                onDismissRequest = { chooseBackupLocation = null },
                title = { Text(if (restoring) "Restore Alive Secrets" else "Back up Alive Secrets") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (drive != null) {
                            VaultOption(drive.label, icon = ModernIcons.EncryptedBackup) {
                                chooseBackupLocation = null
                                active()
                                error = null
                                backupVerification = {
                                    if (restoring) runVault({ cloudBackups.listSecrets() }) { cloudBackupFiles = it }
                                    else cloudBackupPrompt = true
                                }
                            }
                        } else BodyCaption("Connect Google Drive or OneDrive in AliveTasks Backup & restore to use cloud backup.")
                        VaultOption("Local file", icon = ModernIcons.BackupImport) {
                            chooseBackupLocation = null
                            error = null
                            backupVerification = {
                                active()
                                backupPickerOpen = true
                                try {
                                    if (restoring) restorePicker.launch(arrayOf("*/*"))
                                    else backupPicker.launch("Alive-Secrets-${System.currentTimeMillis()}.alivevault")
                                } catch (_: ActivityNotFoundException) {
                                    backupPickerOpen = false
                                    backupMessage = "No document picker is available."
                                }
                            }
                        }
                    }
                },
                confirmButton = { HapticTextButton(onClick = { chooseBackupLocation = null }) { Text("Cancel") } }
            )
        }
        cloudBackupFiles?.let { files ->
            ThreadAlertDialog(
                onDismissRequest = { cloudBackupFiles = null },
                title = { Text("Choose an encrypted backup") },
                text = {
                    Column {
                        if (files.isEmpty()) BodyCaption("This drive has no Alive Secrets backups to restore. Use Create encrypted backup to save one.")
                        files.forEach { file ->
                            VaultOption(taskDetailTimestamp(file.date.toEpochMilli(), LocalUse24HourTime.current),
                                icon = ModernIcons.BackupImport) {
                                cloudBackupFiles = null
                                cloudRestoreFile = file
                                cloudBackupPrompt = true
                            }
                        }
                    }
                },
                confirmButton = { HapticTextButton(onClick = { cloudBackupFiles = null }) { Text("Cancel") } }
            )
        }
        if (cloudBackupPrompt) {
            val file = cloudRestoreFile
            val dismiss = { cloudBackupPrompt = false; cloudRestoreFile = null }
            VaultBackupDialog(file != null, activity = ::active, dismiss = dismiss) { passphrase ->
                dismiss()
                runVault({
                    try {
                        Result.success(if (file == null) {
                            cloudBackups.backupSecrets(contents, passphrase)
                            null
                        } else cloudBackups.restoreSecrets(file, passphrase))
                    } catch (failure: Exception) {
                        if (failure is CancellationException) throw failure
                        Result.failure(failure)
                    }
                }) { result ->
                    when {
                        result.exceptionOrNull() is DriveAuthorizationRequired ->
                            backupMessage = "Reconnect the drive in AliveTasks Backup & restore."
                        result.isFailure -> backupMessage = if (file == null) "Could not upload the encrypted backup."
                            else "Could not restore the backup. Check the file and passphrase."
                        file == null -> backupMessage = "Encrypted backup uploaded."
                        else -> restorePreview = result.getOrNull()
                    }
                }
            }
        }
        backupTarget?.let { (uri, restoring) ->
            key(uri, restoring) {
                VaultBackupDialog(restoring, activity = ::active, dismiss = { backupTarget = null }) { passphrase ->
                    backupTarget = null
                    runVault({
                        try {
                            Result.success(transferVaultBackup(appContext, uri, restoring, contents, passphrase))
                        } catch (failure: Exception) {
                            if (failure is CancellationException) throw failure
                            Result.failure(failure)
                        }
                    }) { result ->
                        val restored = result.getOrNull()
                        backupMessage = when {
                            result.isFailure && restoring -> "Could not restore the backup. Check the file and passphrase."
                            result.isFailure -> "Could not save the backup. Choose another location."
                            restored != null -> {
                                restorePreview = restored
                                null
                            }
                            else -> "Encrypted backup saved."
                        }
                    }
                }
            }
        }
        restorePreview?.let { incoming ->
            VaultRestorePreview(contents, incoming, activity = ::active, dismiss = { restorePreview = null }) { pairIds, groupIds ->
                val merged = mergeVaultBackup(contents, incoming, pairIds, groupIds)
                val binCount = merged.pairs.count { restored -> restored.deletedAt != 0L && contents.pairs.none { it.id == restored.id } }
                val restoredCount = merged.pairs.count { it.deletedAt == 0L } - contents.pairs.count { it.deletedAt == 0L }
                restorePreview = null
                persist(merged) {
                    backupMessage = "Restored $restoredCount entries. Replaced ${pairIds.size} entries and ${groupIds.size} groups." +
                        if (binCount > 0) " Added $binCount to the recycle bin." else ""
                }
            }
        }
        backupMessage?.let { message ->
            ThreadAlertDialog(onDismissRequest = { backupMessage = null }, containerColor = Paper,
                title = { Text("Vault backup", color = Ink) }, text = { BodyCaption(message) },
                confirmButton = { ThreadTextButton(onClick = { backupMessage = null }) { Text("Close") } })
        }
        exportMessage?.let { message ->
            ThreadAlertDialog(onDismissRequest = { exportMessage = null }, containerColor = Paper,
                title = { Text("Vault export", color = Ink) }, text = { BodyCaption(message) },
                confirmButton = { ThreadTextButton(onClick = { exportMessage = null }) { Text("Close") } })
        }
    }
}

private fun transferVaultBackup(
    context: Context, uri: Uri, restoring: Boolean, contents: VaultContents,
    passphrase: String
): VaultContents? {
    val resolver = context.contentResolver
    if (!restoring) {
        val encrypted = SecretVaultStore.createBackup(contents, passphrase)
        checkNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(encrypted) }
        return null
    }
    val encrypted = checkNotNull(resolver.openInputStream(uri)).use { input ->
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(output.size() + count <= 32 * 1024 * 1024)
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    }
    return SecretVaultStore.readBackup(encrypted, passphrase)
}

private fun mergeVaultBackup(
    current: VaultContents, backup: VaultContents, replacePairs: Set<String>, replaceGroups: Set<String>
): VaultContents {
    val active = backup.pairs.filter { it.deletedAt == 0L }.associateBy { it.id }
    val groups = backup.groups.associateBy { it.id }
    val currentPairs = current.pairs.map { pair ->
        val saved = active[pair.id]
        when {
            saved == null -> pair
            pair.deletedAt != 0L || pair.id in replacePairs -> saved
            else -> pair
        }
    }
    return current.copy(
        pairs = (currentPairs + backup.pairs.filter { it.deletedAt == 0L ||
            System.currentTimeMillis() - it.deletedAt < SecretVaultStore.RetentionMillis }).distinctBy { it.id },
        groups = (current.groups.map { if (it.id in replaceGroups) groups[it.id] ?: it else it } +
            backup.groups).distinctBy { it.id },
        tabOrder = (current.tabOrder + backup.tabOrder).distinct()
    )
}

@Composable
private fun VaultRestorePreview(
    current: VaultContents, backup: VaultContents, activity: () -> Unit, dismiss: () -> Unit,
    confirm: (Set<String>, Set<String>) -> Unit
) {
    val currentPairs = remember(current) { current.pairs.associateBy { it.id } }
    val currentGroups = remember(current) { current.groups.associateBy { it.id } }
    val activePairs = remember(backup) { backup.pairs.filter { it.deletedAt == 0L } }
    val existingPairs = activePairs.filter { currentPairs[it.id]?.deletedAt == 0L }
    val existingGroups = backup.groups.filter { it.id in currentGroups }
    val newPairs = activePairs.count { it.id !in currentPairs }
    val recovered = activePairs.size - existingPairs.size - newPairs
    val newBin = backup.pairs.count { it.id !in currentPairs && it.deletedAt != 0L &&
        System.currentTimeMillis() - it.deletedAt < SecretVaultStore.RetentionMillis }
    var replacePairs by remember { mutableStateOf(emptySet<String>()) }
    var replaceGroups by remember { mutableStateOf(emptySet<String>()) }
    ThreadAlertDialog(
        onDismissRequest = dismiss, containerColor = Paper,
        title = { Text("Review backup restore", color = Ink) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyCaption("$newPairs new entries · $recovered from recycle bin · ${backup.groups.size - existingGroups.size} new groups")
                if (newBin > 0) BodyCaption("$newBin deleted entries will be added to the recycle bin.")
                if (existingPairs.isNotEmpty() || existingGroups.isNotEmpty()) {
                    BodyCaption("Choose what to replace. Unchecked items keep their current version.")
                }
                existingPairs.forEach { saved ->
                    RestoreConflict("Entry", currentPairs.getValue(saved.id).name, saved.name, saved.id in replacePairs) {
                        activity()
                        replacePairs = if (it) replacePairs + saved.id else replacePairs - saved.id
                    }
                }
                existingGroups.forEach { saved ->
                    RestoreConflict("Group", currentGroups.getValue(saved.id).name, saved.name, saved.id in replaceGroups) {
                        activity()
                        replaceGroups = if (it) replaceGroups + saved.id else replaceGroups - saved.id
                    }
                }
            }
        },
        dismissButton = { ThreadTextButton(onClick = dismiss) { Text("Cancel") } },
        confirmButton = {
            ThreadTextButton(primary = true, onClick = { confirm(replacePairs, replaceGroups) }) { Text("Restore") }
        }
    )
}

@Composable
private fun RestoreConflict(kind: String, current: String, saved: String, selected: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("$kind · $current", color = Ink)
            if (saved != current) BodyCaption("In backup · $saved")
        }
        if (LocalHomeGlass.current) {
            Box(Modifier.size(StandardTouchTarget).toggleable(selected, role = Role.Checkbox, onValueChange = change),
                contentAlignment = Alignment.Center) {
                TaskCheckboxMark(selected)
            }
        } else Checkbox(checked = selected, onCheckedChange = change)
    }
}

@Composable
private fun VaultBackupDialog(restoring: Boolean, activity: () -> Unit, dismiss: () -> Unit, submit: (String) -> Unit) {
    var passphrase by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        containerColor = Paper,
        title = { Text(if (restoring) "Restore from backup" else "Back up Alive Secrets", color = Ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyCaption(if (restoring) "Adds missing entries and groups and recovers entries deleted since the backup. Existing entries keep their current values."
                    else "Use a separate passphrase of at least 12 characters. You’ll need it to restore this file.")
                VaultInput(passphrase, { passphrase = it; activity() }, "Backup passphrase", singleLine = true, secret = true)
                if (!restoring) VaultInput(confirmation, { confirmation = it; activity() }, "Confirm passphrase",
                    singleLine = true, secret = true)
            }
        },
        dismissButton = { ThreadTextButton(onClick = dismiss) { Text("Cancel") } },
        confirmButton = {
            ThreadTextButton(
                primary = true,
                enabled = if (restoring) passphrase.isNotBlank() else passphrase.length >= 12 &&
                    passphrase.isNotBlank() && passphrase == confirmation,
                onClick = { submit(passphrase) }
            ) { Text(if (restoring) "Restore" else "Save backup") }
        }
    )
}

@Composable
internal fun VaultAction(
    label: String, filled: Boolean = false, enabled: Boolean = true,
    modifier: Modifier = Modifier, pinAction: Boolean = false, onClick: () -> Unit
) {
    val emphasized = filled && (enabled || (pinAction && !LocalHomeGlass.current))
    val background = if (emphasized) ActionFill else Tile
    val foreground = when {
        !enabled && !emphasized -> Muted
        emphasized -> ActionLabel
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
        Text(label, color = foreground, fontFamily = PrimaryFontFamily, fontSize = 14.sp,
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
        GlassIconFace(enabled) {
            val face = if (background && !LocalHomeGlass.current) {
                Modifier.size(34.dp).background(Tile, RoundedCornerShape(10.dp))
            } else Modifier
            Box(face, contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = if (enabled) Accent else Muted, modifier = Modifier.size(17.dp))
            }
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
    var revealed by remember(secret, reveal) { mutableStateOf(reveal) }
    OutlinedTextField(value, change, modifier, enabled = enabled, singleLine = singleLine,
        maxLines = if (singleLine) 1 else 5, label = { Text(label) }, shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (secret && keyboard == KeyboardType.Text) KeyboardType.Password else keyboard, autoCorrectEnabled = !secret),
        visualTransformation = if (secret && !revealed) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        trailingIcon = if (secret) {
            {
                VaultIconAction(
                    if (revealed) ModernIcons.Preview else ModernIcons.HidePreview,
                    if (revealed) "Hide $label" else "Show $label",
                    enabled = enabled, background = false
                ) { revealed = !revealed }
            }
        } else null,
        isError = error != null, supportingText = error?.let { { Text(it) } },
        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink, unfocusedTextColor = Ink,
            focusedBorderColor = Accent, unfocusedBorderColor = Muted.copy(alpha = 0.65f), cursorColor = Accent,
            focusedLabelColor = Accent, unfocusedLabelColor = Muted, errorBorderColor = RailRed,
            errorLabelColor = RailRed, errorSupportingTextColor = RailRed))
}

@Composable
internal fun Modifier.vaultViewportPadding(
    compactWithKeyboard: Boolean,
    addBottomPadding: Boolean = true
): Modifier {
    val context = LocalContext.current
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    var viewportBottom by remember { mutableIntStateOf(0) }
    val windowBottom = if (Build.VERSION.SDK_INT >= 30)
        context.findVaultActivity()?.windowManager?.currentWindowMetrics?.bounds?.bottom else null
    val measuredIme = if (windowBottom != null && viewportBottom > 0 && imeBottom > 0)
        (viewportBottom - (windowBottom - imeBottom)).coerceIn(0, imeBottom) else null
    val safeInsets = WindowInsets.safeDrawing
    val viewportInsets = if (measuredIme == null) safeInsets else
        safeInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
            .union(WindowInsets(left = 0, top = 0, right = 0, bottom = measuredIme))
    val bottomPadding = when {
        !addBottomPadding -> 0.dp
        compactWithKeyboard && imeBottom > 0 -> 12.dp
        else -> 16.dp
    }
    return this
        .onGloballyPositioned { coordinates ->
            val bottom = coordinates.localToScreen(Offset(0f, coordinates.size.height.toFloat())).y
            if (bottom.isFinite()) viewportBottom = bottom.roundToInt()
        }
        .windowInsetsPadding(viewportInsets)
        .padding(bottom = bottomPadding)
}
