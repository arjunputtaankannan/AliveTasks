package com.example.alivetasks.reminder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ReminderCallNoteDialog(
    save: suspend (String) -> Unit, dismiss: () -> Unit, onSaved: () -> Unit
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var partial by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun releaseRecognizer() {
        val active = recognizer
        recognizer = null
        listening = false
        partial = ""
        active?.destroy()
    }

    fun startDictation() {
        if (listening || saving) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            message = "Speech recognition is unavailable on this device. You can type your note."
            return
        }
        message = null
        try {
            val active = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            recognizer = active
            active.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit

                override fun onPartialResults(partialResults: Bundle?) {
                    if (recognizer === active) partial = partialResults.firstTranscript().orEmpty()
                }

                override fun onResults(results: Bundle?) {
                    if (recognizer !== active) return
                    val transcript = results.firstTranscript()
                    if (transcript == null) message = "No speech was recognized. Try again or type the note."
                    else {
                        draft = listOf(draft.trimEnd(), transcript).filter(String::isNotEmpty).joinToString(" ")
                    }
                    releaseRecognizer()
                }

                override fun onError(error: Int) {
                    if (recognizer !== active) return
                    message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "No speech was recognized. Try again or type the note."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Allow microphone access to speak, or type your note."
                        else -> "Couldn’t capture speech. Try again or type your note."
                    }
                    releaseRecognizer()
                }
            })
            listening = true
            active.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            })
        } catch (_: RuntimeException) {
            releaseRecognizer()
            message = "Couldn’t start listening. You can still type your note."
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startDictation()
        else message = "Microphone access was declined. You can still type the note."
    }
    fun requestDictation() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            message = "Speech recognition is unavailable on this device. You can type your note."
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startDictation()
        } else {
            permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(Unit) { requestDictation() }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) releaseRecognizer()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            releaseRecognizer()
        }
    }

    ThreadAlertDialog(
        onDismissRequest = { if (!saving) dismiss() },
        title = { Text("Call note", fontFamily = PrimaryFontFamily) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(draft, {
                    if (listening) releaseRecognizer()
                    draft = it
                }, Modifier.fillMaxWidth(), enabled = !saving,
                    label = { Text("Write a note") }, minLines = 3, maxLines = 6,
                    shape = RoundedCornerShape(HomeControlRadius))
                if (listening) BodyCaption(partial.ifBlank { "Listening…" })
                message?.let { BodyCaption(it) }
                HapticTextButton(enabled = !saving, onClick = {
                    if (listening) recognizer?.stopListening() else requestDictation()
                }) {
                    Icon(if (listening) ModernIcons.Close else ModernIcons.Microphone, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (listening) "Stop" else "Speak")
                }
            }
        },
        dismissButton = { HapticTextButton(enabled = !saving, onClick = dismiss) { Text("Cancel") } },
        confirmButton = {
            HapticTextButton(primary = true, enabled = draft.isNotBlank() && !listening && !saving, onClick = {
                saving = true
                message = null
                val text = draft.trim()
                scope.launch {
                    try {
                        save(text)
                        onSaved()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        message = "Couldn’t save the note. Your draft is still here."
                    } finally {
                        saving = false
                    }
                }
            }) { Text(if (saving) "Saving…" else "Save note") }
        }
    )
}

private fun Bundle?.firstTranscript(): String? =
    this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()?.takeIf(String::isNotEmpty)
