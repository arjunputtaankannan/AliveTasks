package com.example.alivetasks.reminder

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import com.example.alivetasks.ui.common.CompletionTick
import com.example.alivetasks.ui.theme.AliveTasksTheme
import kotlinx.coroutines.*
import java.util.Locale

class MockCallActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var pendingSpeechText: String? = null

    private var entityId: String = ""
    private var title: String = ""
    private var description: String? = null
    private var type: String = "TASK"
    private var priority: String = "Medium"
    private var projectName: String? = null
    private var reminderMode: String = ReminderManager.MODE_CALL
    private val ruleSlot get() = intent.getIntExtra(ReminderManager.EXTRA_RULE_SLOT, -1)
    private val ruleToken get() = intent.getStringExtra(ReminderManager.EXTRA_RULE_TOKEN)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) {
            closeAlert()
            return
        }

        // Ensure activity wakes up the device and renders on top of the lockscreen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )

        entityId = intent.getStringExtra(ReminderManager.EXTRA_ID) ?: ""
        // Once the full-screen alert is open, remove its notification so reopening the
        // app cannot launch the same call screen a second time from a stale alert.
        if (entityId.isNotBlank()) clearNotification()
        title = intent.getStringExtra(ReminderManager.EXTRA_TITLE) ?: "Task Reminder"
        description = intent.getStringExtra(ReminderManager.EXTRA_DESCRIPTION)
        type = intent.getStringExtra(ReminderManager.EXTRA_TYPE) ?: "TASK"
        val incomingPriority = intent.getStringExtra(ReminderManager.EXTRA_PRIORITY)
        priority = if (incomingPriority == "Note") incomingPriority
            else com.example.alivetasks.data.model.TaskPriority.from(incomingPriority).label
        projectName = intent.getStringExtra(ReminderManager.EXTRA_PROJECT)
        reminderMode = intent.getStringExtra(ReminderManager.EXTRA_REMINDER_MODE)
            ?: if (intent.getBooleanExtra(ReminderManager.EXTRA_IS_MOCK_CALL, true)) ReminderManager.MODE_CALL else ReminderManager.MODE_ALARM

        // Initialize Text-To-Speech for call mode
        if (reminderMode == ReminderManager.MODE_CALL) {
            try {
                tts = TextToSpeech(applicationContext, this)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Start ringing sound & vibration
        startRinging()

        setContent {
            AliveTasksTheme {
                if (reminderMode == ReminderManager.MODE_ALARM) {
                    AlarmScreen(
                        title = title,
                        description = description,
                        type = type,
                        priority = priority,
                        projectName = projectName,
                        onDismiss = {
                            stopRinging()
                            dismissCallReminder()
                            closeAlert()
                        },
                        onComplete = {
                            stopRinging()
                            dismissNotification()
                            if (type == "TASK" && entityId.isNotBlank()) {
                                sendBroadcast(Intent(this@MockCallActivity, TaskReminderReceiver::class.java).apply {
                                    action = TaskReminderReceiver.ACTION_MARK_DONE
                                    putExtra(ReminderManager.EXTRA_ID, entityId)
                                    putExtra(ReminderManager.EXTRA_RULE_SLOT, ruleSlot)
                                })
                            }
                            closeAlert()
                        },
                        onSnooze = {
                            stopRinging()
                            dismissNotification()
                            ReminderManager.scheduleReminder(
                                context = applicationContext,
                                taskId = entityId,
                                taskTitle = title,
                                priority = priority,
                                projectName = projectName,
                                description = description,
                                type = type,
                                reminderMode = ReminderManager.MODE_ALARM,
                                triggerTimeMillis = System.currentTimeMillis() + 10 * 60 * 1000L,
                                ruleSlot = ruleSlot, ruleToken = ruleToken, snoozed = ruleSlot >= 0
                            )
                            closeAlert()
                        }
                    )
                } else {
                    MockCallScreen(
                        title = title,
                        description = description,
                        type = type,
                        priority = priority,
                        projectName = projectName,
                        onAnswer = {
                            stopRinging()
                            speakReminder()
                        },
                        onDecline = {
                            stopRinging()
                            dismissCallReminder()
                            closeAlert()
                        },
                        onReplayVoice = {
                            speakReminder()
                        },
                        onComplete = {
                            stopRinging()
                            dismissNotification()
                            if (type == "TASK" && entityId.isNotBlank()) {
                                sendBroadcast(Intent(this@MockCallActivity, TaskReminderReceiver::class.java).apply {
                                    action = TaskReminderReceiver.ACTION_MARK_DONE
                                    putExtra(ReminderManager.EXTRA_ID, entityId)
                                    putExtra(ReminderManager.EXTRA_RULE_SLOT, ruleSlot)
                                })
                            }
                            closeAlert()
                        },
                        onSnooze = {
                            stopRinging()
                            dismissNotification()
                            ReminderManager.scheduleReminder(
                                context = applicationContext,
                                taskId = entityId,
                                taskTitle = title,
                                priority = priority,
                                projectName = projectName,
                                description = description,
                                type = type,
                                reminderMode = ReminderManager.MODE_CALL,
                                triggerTimeMillis = System.currentTimeMillis() + 10 * 60 * 1000L,
                                ruleSlot = ruleSlot, ruleToken = ruleToken, snoozed = ruleSlot >= 0
                            )
                            closeAlert()
                        }
                    )
                }
            }
        }
    }

    private fun closeAlert() {
        stopRinging()
        tts?.stop()
        if (isTaskRoot) finishAndRemoveTask() else finish()
    }

    private fun startRinging() {
        try {
            val ringtoneUri = if (reminderMode == ReminderManager.MODE_ALARM) {
                RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            } else {
                RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            }

            val audioUsage = if (reminderMode == ReminderManager.MODE_ALARM) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_RINGTONE
            val contentType = if (reminderMode == ReminderManager.MODE_ALARM) AudioAttributes.CONTENT_TYPE_SONIFICATION else AudioAttributes.CONTENT_TYPE_MUSIC

            mediaPlayer = MediaPlayer().apply {
                setDataSource(applicationContext, ringtoneUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(audioUsage)
                        .setContentType(contentType)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as Vibrator
            }

            val pattern = if (reminderMode == ReminderManager.MODE_ALARM) {
                longArrayOf(0, 600, 400, 600, 400, 600)
            } else {
                longArrayOf(0, 1000, 800, 1000)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopRinging() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            // Ignore
        }
        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            // Ignore
        }
    }

    private fun clearNotification() {
        getSystemService(NotificationManager::class.java)
            .cancel(ReminderManager.alertId(entityId, ruleSlot))
    }

    private fun dismissCallReminder() {
        clearNotification()
        if (entityId.isNotBlank()) sendBroadcast(Intent(this, TaskReminderReceiver::class.java).apply {
            action = "com.example.alivetasks.ACTION_DISMISS"
            putExtra(ReminderManager.EXTRA_ID, entityId)
            putExtra(ReminderManager.EXTRA_TYPE, type)
            putExtra(ReminderManager.EXTRA_RULE_SLOT, ruleSlot)
        })
        else ReminderManager.cancelReminder(this, entityId)
    }

    private fun dismissNotification() = clearNotification()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            tts?.setSpeechRate(0.92f)
            isTtsReady = true
            pendingSpeechText?.let { text ->
                speakText(text)
                pendingSpeechText = null
            }
        }
    }

    private fun speakReminder() {
        val speech = if (type == "TASK") {
            val desc = if (!description.isNullOrBlank()) " Details: $description." else ""
            val proj = if (!projectName.isNullOrBlank()) " In project: $projectName." else ""
            "Hello! This is your AliveTasks mock call reminder. You have an upcoming task: $title.$desc$proj Priority is $priority. Please make sure to get this done!"
        } else if (type == "PROJECT") {
            val details = description?.takeIf(String::isNotBlank)?.let { " Details: $it." }.orEmpty()
            "Hello! Here is your AliveTasks project reminder: $title.$details"
        } else {
            val content = if (!description.isNullOrBlank()) " Content: $description." else ""
            "Hello! Here is your AliveTasks note reminder: $title.$content"
        }

        if (isTtsReady) {
            speakText(speech)
        } else {
            pendingSpeechText = speech
        }
    }

    private fun speakText(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "alive_tasks_call_speech")
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRinging()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            // Ignore
        }
    }
}

@Composable
fun MockCallScreen(
    title: String,
    description: String?,
    type: String,
    priority: String,
    projectName: String?,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onReplayVoice: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit
) {
    var isConnected by remember { mutableStateOf(false) }
    var secondsElapsed by remember { mutableIntStateOf(0) }

    LaunchedEffect(isConnected) {
        if (isConnected) {
            while (true) {
                delay(1000L)
                secondsElapsed++
            }
        }
    }

    // Pulsing Ring Animation
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1F1E23),
                        Color(0xFF161519)
                    )
                )
            )
            .padding(horizontal = 24.dp, vertical = 36.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Call Status
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isConnected) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFF38BDF8).copy(alpha = 0.2f)
                ) {
                    Text(
                        text = if (isConnected) "CONNECTED • %02d:%02d".format(secondsElapsed / 60, secondsElapsed % 60)
                        else "INCOMING ALIVETASKS CALL 📞",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = if (isConnected) Color(0xFF34D399) else Color(0xFF38BDF8),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = when (type) {
                        "NOTE" -> "Note Voice Reminder"
                        "PROJECT" -> "Project Alarm Reminder"
                        else -> "Task Alarm Reminder"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }

            // 2. Caller Avatar & Title Info
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .scale(if (!isConnected) pulseScale else 1f)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (isConnected) listOf(Color(0xFF059669), Color(0xFF10B981))
                                else listOf(Color(0xFF2563EB), Color(0xFF38BDF8))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isConnected) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.Call,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(52.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    ),
                    textAlign = TextAlign.Center,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 3
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (projectName != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "📁 $projectName",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (type == "TASK") {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "Priority: $priority",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // In-Call Voice Card
                AnimatedVisibility(visible = isConnected) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("🗣️", fontSize = 16.sp)
                                Text(
                                    text = "AI Voice Reading Reminder Aloud...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF38BDF8)
                                )
                            }

                            FilledTonalButton(
                                onClick = onReplayVoice,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.15f),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Replay Voice 🔊", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // 3. Call Controls (Incoming vs Connected)
            if (!isConnected) {
                // Incoming Screen: Big Round Decline & Answer Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Decline Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                                .clickable { onDecline() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CallEnd,
                                contentDescription = "Decline",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text("Decline", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                    }

                    // Answer Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                                .clickable {
                                    isConnected = true
                                    onAnswer()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Answer",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Text("Answer", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFF34D399))
                    }
                }
            } else {
                // Connected Screen: In-Call Actions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (type == "TASK") {
                        Button(
                            onClick = onComplete,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                        ) {
                            CompletionTick(tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Mark Task as Completed", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSnooze,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Snooze 10m", fontSize = 13.sp)
                        }

                        Button(
                            onClick = onDecline,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("End Call", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlarmScreen(
    title: String,
    description: String?,
    type: String,
    priority: String,
    projectName: String?,
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit
) {
    val currentTime = remember {
        java.text.SimpleDateFormat("hh:mm a", Locale.getDefault()).format(java.util.Date())
    }

    // Pulsing Animation
    val infiniteTransition = rememberInfiniteTransition(label = "alarmPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2B2228),
                        Color(0xFF1F1E23),
                        Color(0xFF161519)
                    )
                )
            )
            .padding(horizontal = 24.dp, vertical = 36.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Status Badge
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFEF4444).copy(alpha = 0.25f)
            ) {
                Text(
                    text = "⏰ ALARM RINGING",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    ),
                    color = Color(0xFFF87171),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            // Center Content
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Large Digital Clock
                Text(
                    text = currentTime,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                )

                // Pulsing Alarm Icon
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(110.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFEF4444).copy(alpha = 0.35f),
                                    Color(0xFFB91C1C).copy(alpha = 0.15f)
                                )
                            )
                        )
                ) {
                    Text(
                        text = "⏰",
                        fontSize = 52.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Task / Note Title Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when (type) {
                                "NOTE" -> "📝 Note Alarm"
                                "PROJECT" -> "Project Alarm"
                                else -> "📌 Task Alarm"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        )

                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        )

                        if (!description.isNullOrBlank()) {
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center
                                ),
                                maxLines = 4
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!projectName.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "📁 $projectName",
                                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.9f)),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val priorityColor = Color(com.example.alivetasks.ui.theme.TaskPriorityColors.argb(
                                com.example.alivetasks.data.model.TaskPriority.from(priority), dark = true
                            ))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = priorityColor.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = priority,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = priorityColor,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Large Primary Dismiss Button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Dismiss Alarm",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                // Secondary Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Snooze 10m", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = onComplete,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981),
                            contentColor = Color.White
                        )
                    ) {
                        CompletionTick(tint = LocalContentColor.current)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (type == "TASK") "Mark Done" else "Dismiss", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
