package com.example.alivetasks.reminder

import android.app.NotificationManager
import android.app.KeyguardManager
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
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.data.repository.NoteRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MockCallActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var notes: NoteRepository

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
            val projectIcon by produceState<String?>(null, entityId, type, projectName) {
                value = withContext(Dispatchers.IO) {
                    if (type != "PROJECT" && (type != "TASK" || projectName.isNullOrBlank())) return@withContext null
                    val db = AppDatabase.getDatabase(applicationContext)
                    val projectId = if (type == "PROJECT") entityId else db.taskDao().getTaskByIdDirect(entityId)?.projectId
                    projectId?.let { db.projectDao().getProjectByIdDirect(it)?.emoji }
                }
            }
            ReminderAlertTheme(settings) {
                if (reminderMode == ReminderManager.MODE_ALARM) {
                    AlarmScreen(
                        title = title,
                        description = description,
                        type = type,
                        priority = priority,
                        projectName = projectName,
                        projectIcon = projectIcon,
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
                        projectIcon = projectIcon,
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
                        onOpenNote = ::openReminderNote,
                        onSaveNote = { text ->
                            check(!getSystemService(KeyguardManager::class.java).isDeviceLocked)
                            notes.saveReminderCallNote(entityId, type, title, text)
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

    private fun openReminderNote(open: () -> Unit) {
        pendingSpeechText = null
        tts?.stop()
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (!keyguard.isDeviceLocked) {
            open()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    if (!isFinishing && !isDestroyed) open()
                }

                override fun onDismissError() {
                    Toast.makeText(this@MockCallActivity, "Unlock your phone to write a note.", Toast.LENGTH_SHORT).show()
                }
            })
        } else {
            Toast.makeText(this, "Unlock your phone to write a note.", Toast.LENGTH_SHORT).show()
        }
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
