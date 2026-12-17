package com.example.alivetasks.autofill

import android.app.assist.AssistStructure
import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.alivetasks.data.crypto.VaultSecret
import com.example.alivetasks.ui.daythread.ThreadTheme
import com.example.alivetasks.ui.daythread.ThreadAlertDialog
import com.example.alivetasks.ui.daythread.Paper
import com.example.alivetasks.ui.daythread.Ink
import com.example.alivetasks.ui.daythread.Muted
import com.example.alivetasks.ui.daythread.ManropeFamily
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
import com.example.alivetasks.ui.daythread.VaultInput
import com.example.alivetasks.ui.daythread.fieldLabel
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.ui.daythread.LocalHomeGlass
import com.example.alivetasks.ui.theme.ThemePreference
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
        val target = structure?.nativeFillTarget(packageName)
        val identity = target?.let { signingIdentity(it.packageName) }
        val issued = intent.getLongExtra("issued", -1L)
        if (target == null || identity == null || identity != intent.getStringExtra("signature") ||
            target.packageName != intent.getStringExtra("package") ||
            SystemClock.elapsedRealtime() - issued !in 0L until SecretVaultStore.SessionMillis
        ) {
            finish()
            return
        }
        val knownApps = getSharedPreferences("vault_autofill_apps", MODE_PRIVATE)
        val previous = knownApps.getString(target.packageName, null)
        if (previous != null && previous != identity) {
            setContent {
                AliveTasksTheme {
                    AlertDialog(onDismissRequest = ::finish, title = { Text("App signature changed") },
                        text = { Text("Alive Secrets blocked autofill for ${target.packageName}.") },
                        confirmButton = { TextButton(onClick = ::finish) { Text("Close") } })
                }
            }
            return
        }
        setContent {
            val theme by settings.themePreferenceFlow.collectAsState()
            AliveTasksTheme(themePreferenceString = theme) {
                CompositionLocalProvider(LocalHomeGlass provides (theme == ThemePreference.GLASS.value)) {
                    ThreadTheme({}) {
                        AutofillPicker(target, ::finish) { values ->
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
    private fun AutofillPicker(target: FillTarget, cancel: () -> Unit, fill: (Map<FillRole, String>) -> Unit) {
        val scope = rememberCoroutineScope()
        var pin by remember { mutableStateOf("") }
        var records by remember { mutableStateOf<List<VaultSecret>?>(null) }
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var cancellation by remember { mutableStateOf<CancellationSignal?>(null) }
        val androidEnabled = remember { SecretVaultAccess.androidEnabled(this) }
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
                    BiometricPrompt.Builder(this).setTitle("Unlock Alive Secrets")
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
            ThreadAlertDialog(onDismissRequest = cancel, containerColor = Paper,
                title = { Text("Unlock Alive Secrets", color = Ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Requested by ${target.packageName}", color = Muted)
                        VaultInput(pin, { pin = it; error = null }, "Vault PIN", singleLine = true,
                            secret = true, enabled = !busy, keyboard = androidx.compose.ui.text.input.KeyboardType.NumberPassword,
                            error = error)
                        if (androidEnabled) TextButton(enabled = !busy, onClick = ::verifyAndroid) { Text("Use Android unlock") }
                    }
                },
                dismissButton = { TextButton(onClick = cancel) { Text("Cancel") } },
                confirmButton = {
                    TextButton(enabled = pin.isNotBlank() && !busy, onClick = {
                        val entered = pin
                        pin = ""
                        unlock(entered)
                    }) { Text(if (busy) "Unlocking…" else "Unlock with PIN") }
                })
        } else {
            FillMapping(target, available, cancel, fill)
        }
    }
}

@Composable
private fun FillMapping(
    target: FillTarget, records: List<VaultSecret>, cancel: () -> Unit, fill: (Map<FillRole, String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var entry by remember { mutableStateOf<VaultSecret?>(null) }
    var assignments by remember { mutableStateOf<Map<FillRole, Int>>(emptyMap()) }
    var choosing by remember { mutableStateOf<FillRole?>(null) }
    val selected = entry
    val activeRole = choosing
    ThreadAlertDialog(onDismissRequest = cancel, containerColor = Paper,
        title = { Text(if (selected == null) "Choose an entry" else "Review what to fill", color = Ink) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(target.packageName, color = Muted)
                if (selected == null) {
                    VaultInput(query, { query = it }, "Find an entry", singleLine = true)
                    records.filter { it.name.contains(query, ignoreCase = true) }.forEach { record ->
                        OutlinedButton(onClick = {
                            assignments = target.fields.mapNotNull { field ->
                                val type = when (field.role) {
                                    FillRole.USERNAME -> FieldType.USERNAME
                                    FillRole.PASSWORD -> FieldType.PASSWORD
                                    else -> null
                                }
                                if (type == null) return@mapNotNull null
                                val matches = record.fields.indices.filter {
                                    record.fields[it].type == type && record.fields[it].value.isNotBlank()
                                }
                                matches.singleOrNull()?.let { field.role to it }
                            }.toMap()
                            entry = record
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(record.name, color = Ink, fontFamily = ManropeFamily)
                        }
                    }
                    if (records.isEmpty()) Text("There are no saved entries to fill.", color = Ink)
                } else {
                    Text(selected.name, color = Ink, fontFamily = ManropeFamily)
                    target.fields.forEach { field ->
                        val assigned = assignments[field.role]
                        OutlinedButton(onClick = { choosing = field.role }, modifier = Modifier.fillMaxWidth()) {
                            Text("${field.label} · ${assigned?.let { fieldChoice(selected, it) } ?: "Choose value"}", color = Ink)
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (entry == null) cancel() else {
                    entry = null
                    assignments = emptyMap()
                }
            }) { Text(if (selected == null) "Cancel" else "Change entry") }
        },
        confirmButton = {
            if (selected != null) TextButton(enabled = assignments.isNotEmpty(), onClick = {
                fill(assignments.mapValues { (_, index) -> selected.fields[index].value })
            }) { Text("Fill selected fields") }
        })
    if (selected != null && activeRole != null) {
        ThreadAlertDialog(onDismissRequest = { choosing = null }, containerColor = Paper,
            title = { Text("Fill ${target.fields.first { it.role == activeRole }.label}", color = Ink) },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    selected.fields.forEachIndexed { index, field ->
                        if (field.value.isNotBlank()) TextButton(onClick = {
                            assignments = assignments + (activeRole to index)
                            if (activeRole == FillRole.PASSWORD && field.type == FieldType.PASSWORD &&
                                target.fields.any { it.role == FillRole.USERNAME }) {
                                val rank = selected.fields.take(index).count { it.type == FieldType.PASSWORD }
                                val username = selected.fields.indices.filter {
                                    selected.fields[it].type == FieldType.USERNAME
                                }.getOrNull(rank)?.takeIf { selected.fields[it].value.isNotBlank() }
                                assignments = if (username == null) assignments - FillRole.USERNAME
                                    else assignments + (FillRole.USERNAME to username)
                            }
                            choosing = null
                        }) { Text(fieldChoice(selected, index), color = Ink) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { choosing = null }) { Text("Cancel") } },
            confirmButton = { TextButton(onClick = {
                assignments = assignments - activeRole
                choosing = null
            }) { Text("Leave empty") } })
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
