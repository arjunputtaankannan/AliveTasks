package com.example.alivetasks.autofill

import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.library.CollectionEmptyState

import android.app.assist.AssistStructure
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.vault.*
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.alivetasks.data.crypto.VaultSecret
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.service.autofill.Dataset
import android.view.View
import android.view.WindowManager
import android.view.autofill.AutofillManager
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.crypto.FieldType
import com.example.alivetasks.data.crypto.SecretVaultAccess
import com.example.alivetasks.data.crypto.SecretVaultStore
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@RequiresApi(Build.VERSION_CODES.O)
@AndroidEntryPoint
class VaultAutofillActivity : ComponentActivity() {
    @Inject lateinit var settings: SettingsRepository
    private var verifyingAndroid = false
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        val structure = intent.getParcelableExtra<AssistStructure>(AutofillManager.EXTRA_ASSIST_STRUCTURE)
        val target = structure?.fillTarget(packageName, intent.getParcelableExtra("focus"))
        val identity = target?.let { signingIdentity(it.packageName) }
        val issued = intent.getLongExtra("issued", -1L)
        if (target == null || identity == null || !target.accepts(identity) ||
            target.host != intent.getStringExtra("host") || identity != intent.getStringExtra("signature") ||
            target.packageName != intent.getStringExtra("package") ||
            SystemClock.elapsedRealtime() - issued !in 0L until SecretVaultStore.SessionMillis
        ) {
            finish()
            return
        }
        val knownApps = getSharedPreferences("vault_autofill_apps", MODE_PRIVATE)
        val previous = knownApps.getString(target.packageName, null)
        val signatureChanged = previous != null && previous != identity
        setContent {
            val theme by settings.themePreferenceFlow.collectAsState()
            AliveTasksTheme(themePreferenceString = theme) {
                val glass = theme == ThemePreference.GLASS.value
                val preset by settings.glassBackground.collectAsState()
                val finishLevel by settings.glassFinish.collectAsState()
                val opacity by settings.wallpaperOpacity.collectAsState()
                val wallpaper by settings.homeWallpaper.collectAsState()
                val image = rememberWallpaper(wallpaper.takeIf { glass })
                val dark = if (glass) useDarkGlass(image, opacity, wallpaper != null || preset.dark)
                    else LocalDarkAppearance.current
                val overlayFinish by settings.overlayGlassFinish.collectAsState()
                val overlayOpacity by settings.overlayWallpaperOpacity.collectAsState()
                val placement = remember(image) { mutableStateOf<WallpaperPlacement?>(null) }
                CompositionLocalProvider(
                    LocalHomeGlass provides glass, LocalGlassBackground provides preset,
                    LocalGlassFinish provides finishLevel, LocalDarkAppearance provides dark,
                    LocalGlassWallpaper provides image, LocalWallpaperOpacity provides opacity,
                    LocalGlassWallpaperSelected provides (glass && wallpaper != null),
                    LocalWallpaperPlacement provides placement,
                    LocalOverlayGlassFinish provides overlayFinish,
                    LocalOverlayWallpaperOpacity provides overlayOpacity,
                    LocalOverlayFrostedWallpaper provides rememberFrostedWallpaper(
                        image.takeIf { overlayOpacity > 0f }, overlayFinish
                    ),
                    LocalFrostedWallpaper provides rememberFrostedWallpaper(image, finishLevel)
                ) {
                    ThreadTheme({}) {
                        Box(Modifier.fillMaxSize().dayHomeBackground(), contentAlignment = Alignment.TopCenter) {
                            HomeWallpaper(image, glass)
                            Column(Modifier.vaultViewportPadding(compactWithKeyboard = true).widthIn(max = 600.dp)
                                .fillMaxSize().padding(horizontal = 20.dp).padding(top = 8.dp)) {
                                if (signatureChanged) {
                                    ThreadAlertDialog(
                                        onDismissRequest = ::finish,
                                        title = { Text("App signature changed") },
                                        text = { Text("Alive Secrets blocked autofill for ${target.packageName}.") },
                                        confirmButton = { TextButton(onClick = ::finish) { Text("Close") } }
                                    )
                                } else AutofillPicker(target, ::finish) { values ->
                                    if (signingIdentity(target.packageName) != identity) {
                                        finish()
                                    } else {
                                        knownApps.edit().putString(target.packageName, identity).apply()
                                        fill(target, values)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!verifyingAndroid) finish()
    }

    @Suppress("DEPRECATION")
    private fun fill(target: FillTarget, values: Map<FillRole, String>) {
        val presentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "Alive Secrets")
        }
        val dataset = Dataset.Builder(presentation)
        target.fields.forEach { field ->
            values[field.role]?.let { dataset.setValue(field.id, AutofillValue.forText(it)) }
        }
        setResult(RESULT_OK, Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT,
            dataset.build()))
        finish()
    }

    @Suppress("DEPRECATION")
    @Composable
    private fun ColumnScope.AutofillPicker(target: FillTarget, cancel: () -> Unit, fill: (Map<FillRole, String>) -> Unit) {
        val scope = rememberCoroutineScope()
        var pin by remember { mutableStateOf("") }
        var records by remember { mutableStateOf<List<VaultSecret>?>(null) }
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var cancellation by remember { mutableStateOf<CancellationSignal?>(null) }
        val androidEnabled = remember { SecretVaultAccess.androidEnabled(this@VaultAutofillActivity) }
        fun unlock(entered: String?) {
            busy = true
            error = null
            scope.launch {
                try {
                    records = withContext(Dispatchers.IO) {
                        val key = if (entered == null) SecretVaultAccess.unlockAndroid(this@VaultAutofillActivity)
                            else SecretVaultAccess.unlockPin(this@VaultAutofillActivity, entered)
                        SecretVaultStore.read(this@VaultAutofillActivity, key).pairs
                            .filter { pair -> pair.deletedAt == 0L && pair.fields.any { it.value.isNotBlank() } }
                    }
                } catch (failure: Exception) {
                    if (failure is CancellationException) throw failure
                    error = when (failure) {
                        is SecretVaultAccess.RetryLater -> "Try again in ${failure.seconds} seconds."
                        is SecretVaultAccess.IncorrectPin -> if (failure.waitSeconds > 0)
                            "Try again in ${failure.waitSeconds} seconds." else "Incorrect PIN."
                        else -> "Could not unlock. Try your vault PIN."
                    }
                } finally {
                    busy = false
                }
            }
        }
        fun finishAndroid(ok: Boolean) {
            verifyingAndroid = false
            busy = false
            if (ok) unlock(null)
        }
        val credential = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            finishAndroid(it.resultCode == RESULT_OK)
        }
        fun verifyAndroid() {
            if (busy) return
            verifyingAndroid = true
            busy = true
            error = null
            try {
                if (Build.VERSION.SDK_INT >= 30) {
                    val signal = CancellationSignal()
                    cancellation = signal
                    BiometricPrompt.Builder(this@VaultAutofillActivity).setTitle("Unlock Alive Secrets")
                        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                        .build().authenticate(signal, mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                finishAndroid(true)
                            }
                            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                finishAndroid(false)
                            }
                        })
                } else {
                    val request = getSystemService(KeyguardManager::class.java)
                        .createConfirmDeviceCredentialIntent("Unlock Alive Secrets", "Confirm your screen lock")
                    if (request == null) finishAndroid(false) else credential.launch(request)
                }
            } catch (_: Exception) {
                finishAndroid(false)
                error = "Android verification is unavailable. Use your vault PIN."
            }
        }
        DisposableEffect(Unit) { onDispose { cancellation?.cancel() } }
        LaunchedEffect(Unit) {
            if (androidEnabled) verifyAndroid()
            delay(SecretVaultStore.SessionMillis)
            cancel()
        }

        val available = records
        if (available == null) {
            PickerHeader("Unlock vault", target, cancel)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(vertical = 16.dp)
                    .dayHomeGlass(24.dp, Tile).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Icon(ModernIcons.Lock, null, Modifier.size(32.dp))
                    Text("Alive Secrets", style = MaterialTheme.typography.headlineMedium)
                    VaultInput(pin, { pin = it; error = null }, "Vault PIN", singleLine = true,
                        secret = true, enabled = !busy, keyboard = androidx.compose.ui.text.input.KeyboardType.NumberPassword,
                        error = error)
                    PrimaryAction(if (busy) "Unlocking…" else "Unlock with PIN", pin.isNotBlank() && !busy) {
                        val entered = pin
                        pin = ""
                        unlock(entered)
                    }
                    if (androidEnabled) TextButton(onClick = ::verifyAndroid, enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.Fingerprint, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Use Android unlock")
                    }
                }
            }
        } else {
            FillMapping(target, available, cancel, fill)
        }
    }
}

@Composable
private fun PickerHeader(title: String, target: FillTarget, back: () -> Unit, nested: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        IconButton(onClick = back, modifier = Modifier.size(48.dp).dayHomeGlass(16.dp, Tile)) {
            if (nested) Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back")
            else Icon(ModernIcons.Close, "Cancel autofill")
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(target.host?.let { "Chrome · https://$it" } ?: target.packageName,
                style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

@Composable
private fun PrimaryAction(label: String, enabled: Boolean, click: () -> Unit) {
    val background = if (enabled) ActionFill else Tile.copy(alpha = 1f)
    val labelColor = if (background.luminance() > 0.179f) Color.Black else Color.White
    Button(onClick = click, enabled = enabled, shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = background, contentColor = labelColor,
            disabledContainerColor = background, disabledContentColor = labelColor),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Text(label, color = labelColor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PickRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean = false, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().dayHomeGlass(16.dp, Tile)
        .clip(RoundedCornerShape(16.dp)).clickable(onClick = click).heightIn(min = 56.dp).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(icon, null, tint = Ink)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) Text(subtitle, color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
        if (checked) Icon(Icons.Outlined.Check, "Selected") else Icon(ModernIcons.ChevronRight, null)
    }
}

private fun VaultSecret.identityLabel() = fields.firstOrNull {
    it.type in listOf(FieldType.USERNAME, FieldType.EMAIL) && it.value.isNotBlank()
}?.value ?: kind.label

@Composable
private fun ColumnScope.FillMapping(
    target: FillTarget, records: List<VaultSecret>, cancel: () -> Unit, fill: (Map<FillRole, String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var entry by remember { mutableStateOf<VaultSecret?>(null) }
    var assignments by remember { mutableStateOf<Map<FillRole, Int>>(emptyMap()) }
    var choosing by remember { mutableStateOf<FillRole?>(null) }
    val listState = rememberLazyListState()
    val selected = entry
    val activeRole = choosing
    fun back() {
        when {
            choosing != null -> choosing = null
            entry != null -> { entry = null; assignments = emptyMap() }
            else -> cancel()
        }
    }
    BackHandler { back() }
    PickerHeader(when {
        selected == null -> "Choose an entry"
        activeRole != null -> "Choose a value"
        else -> "Review autofill"
    }, target, ::back, selected != null)
    if (selected == null) {
        val matches = remember(records, query) {
            val term = query.trim()
            records.filter { record ->
                record.name.contains(term, true) || record.fields.any {
                    (it.type == FieldType.USERNAME || it.type == FieldType.EMAIL) && it.value.contains(term, true)
                }
            }
                .sortedByDescending { it.pinned }
        }
        val focus = LocalFocusManager.current

        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(top = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (matches.isEmpty()) item {
                val hasEntries = records.isNotEmpty()
                CollectionEmptyState(if (hasEntries) "No matching entries." else "No saved entries.",
                    actionLabel = if (hasEntries) "Clear search" else null, viewportFraction = 1f,
                    actionIcon = ModernIcons.CircledClose,
                    detail = if (hasEntries) "Try a different name or email."
                        else "Save an entry in Alive Secrets, then try autofill again.") { query = "" }
            }
            items(matches, key = { it.id }) { record ->
                PickRow(record.kind.symbol, record.name, record.identityLabel()) {
                    assignments = target.fields.mapNotNull { field ->
                        val type = when (field.role) {
                            FillRole.USERNAME -> FieldType.USERNAME
                            FillRole.PASSWORD -> FieldType.PASSWORD
                            else -> return@mapNotNull null
                        }
                        record.fields.indices.singleOrNull {
                            record.fields[it].type == type && record.fields[it].value.isNotBlank()
                        }?.let { field.role to it }
                    }.toMap()
                    focus.clearFocus()
                    entry = record
                }
            }
        }
        VaultBottomControls {
            VaultSearchBar(query, { query = it; listState.requestScrollToItem(0) }, Modifier.fillMaxWidth())
        }
        return
    }
    val fields = target.fields
    key(activeRole) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(selected.name, style = MaterialTheme.typography.headlineMedium)
                Text(if (activeRole == null && assignments.isEmpty()) "Choose a value below to enable autofill." else if (activeRole == null) "Tap a field to change what gets filled."
                    else "Fill " + fields.first { it.role == activeRole }.label,
                    color = Muted, modifier = Modifier.padding(bottom = 16.dp))
            }
            if (activeRole == null) {
                items(fields) { field ->
                    val assigned = assignments[field.role]
                    PickRow(if (field.role == FillRole.PASSWORD) ModernIcons.Lock else Icons.Outlined.Edit,
                        field.label, assigned?.let { fieldChoice(selected, it) } ?: "Choose a value") {
                        choosing = field.role
                    }
                }
            } else {
                items(selected.fields.indices.filter { selected.fields[it].value.isNotBlank() }) { index ->
                    val field = selected.fields[index]
                    PickRow(if (field.type.sensitive) ModernIcons.Lock else Icons.Outlined.Key,
                        fieldChoice(selected, index), "", assignments[activeRole] == index) {
                        assignments = assignments + (activeRole to index)
                        if (activeRole == FillRole.PASSWORD && field.type == FieldType.PASSWORD &&
                            fields.any { it.role == FillRole.USERNAME }) {
                            val rank = selected.fields.take(index).count { it.type == FieldType.PASSWORD }
                            val username = selected.fields.indices.filter {
                                selected.fields[it].type == FieldType.USERNAME
                            }.getOrNull(rank)?.takeIf { selected.fields[it].value.isNotBlank() }
                            assignments = if (username == null) assignments - FillRole.USERNAME
                                else assignments + (FillRole.USERNAME to username)
                        }
                        choosing = null
                    }
                }
            }
        }
    }
    if (activeRole == null) {
        PrimaryAction(if (assignments.size == 1) "Fill 1 field" else "Fill selected fields", assignments.isNotEmpty()) {
            fill(assignments.mapValues { (_, index) -> selected.fields[index].value })
        }
    } else {
        TextButton(onClick = { assignments = assignments - activeRole; choosing = null },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Leave empty") }
    }
}


private fun fieldChoice(entry: VaultSecret, index: Int): String {
    val field = entry.fields[index]
    val label = entry.fieldLabel(index)
    val description = when (field.type) {
        FieldType.USERNAME, FieldType.EMAIL, FieldType.KEY -> field.value.take(60)
        FieldType.VALUE -> {
            val rank = entry.fields.take(index).count { it.type == FieldType.VALUE }
            entry.fields.filter { it.type == FieldType.KEY }.getOrNull(rank)?.value?.take(60).orEmpty()
        }
        else -> field.displayName.take(60)
    }
    return if (description.isBlank()) label else "$label · $description"
}
