package com.example.alivetasks

import com.example.alivetasks.focus.FocusSurfaces
import com.example.alivetasks.focus.focusClock

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.alivetasks.reminder.TaskReminderReceiver
import com.example.alivetasks.ui.navigation.AppHost
import com.example.alivetasks.ui.common.LocalUse24HourTime
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.widget.HomeScreenShortcuts
import com.example.alivetasks.widget.TaskWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal data class DayThreadIncomingShare(val title: String?, val text: String)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()
    private var initialAction by mutableStateOf<String?>(null)
    private var incomingShare by mutableStateOf<DayThreadIncomingShare?>(null)
    private val focusSurfaces by lazy { FocusSurfaces.get(this) }
    private var inPip by mutableStateOf(false)
    private var resumed = false
    private val supportsFocusPip: Boolean
        get() = Build.VERSION.SDK_INT >= 26 && packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        inPip = Build.VERSION.SDK_INT >= 26 && isInPictureInPictureMode
        handleIntent(intent)
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { TaskReminderReceiver.ensureChannels(applicationContext) }
            runCatching { HomeScreenShortcuts.refreshCaptureArtwork(applicationContext) }
        }
        setContent {
            val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()
            AliveTasksTheme(themePreferenceString = themePreference) {
                val use24HourTime by mainViewModel.use24HourTime.collectAsStateWithLifecycle()
                CompositionLocalProvider(LocalUse24HourTime provides use24HourTime) {
                    Box(Modifier.fillMaxSize()) {
                        val resetVersion by mainViewModel.settingsResetVersion.collectAsStateWithLifecycle()
                        key(resetVersion) {
                            AppHost(
                                mainViewModel = mainViewModel,
                                timer = focusSurfaces.timer,
                                collapseFocus = if (supportsFocusPip) ::collapseFocus else null,
                                externalAction = initialAction,
                                onExternalActionHandled = { initialAction = null },
                                incomingShare = incomingShare,
                                onIncomingShareHandled = { incomingShare = null },
                                onStartupReady = ::requestNotificationPermissionIfNeeded
                            )
                        }
                        if (inPip) FocusPipTimer()
                    }
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
        }
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        focusSurfaces.setVisible(true, inPip)
    }

    override fun onPause() {
        resumed = false
        focusSurfaces.setVisible(false, inPip)
        super.onPause()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPip = isInPictureInPictureMode
        focusSurfaces.setVisible(resumed, inPip)
    }

    private fun collapseFocus() {
        if (Build.VERSION.SDK_INT < 26 || !supportsFocusPip || focusSurfaces.timer.taskId == null) return
        val params = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= 31) params.setAutoEnterEnabled(false)
        if (runCatching { enterPictureInPictureMode(params.build()) }.getOrDefault(false)) {
            inPip = true
            focusSurfaces.setVisible(resumed, true)
        } else {
            android.widget.Toast.makeText(this, "Picture-in-picture is unavailable", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    @androidx.compose.runtime.Composable
    private fun FocusPipTimer() {
        val timer = focusSurfaces.timer
        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(timer.deadline) {
            while (true) {
                now = System.currentTimeMillis()
                delay(250L)
            }
        }
        val overtime = timer.deadline > 0L && now > timer.deadline
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(when {
                        timer.taskId == null -> "Focus ended"
                        timer.deadline == 0L -> "Focus paused"
                        overtime -> "Focus overtime"
                        else -> "Focus"
                    }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (overtime) "+${focusClock(now - timer.deadline)}" else focusClock(timer.left(now)),
                        fontSize = 30.sp, maxLines = 1
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        if (intent.action == Intent.ACTION_SEND) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            if (text.isNotBlank()) incomingShare = DayThreadIncomingShare(intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim(), text)
            return
        }
        initialAction = when (intent.action) {
            FocusSurfaces.OpenFocus -> intent.getStringExtra(FocusSurfaces.TaskId)?.let { "${FocusSurfaces.OpenFocus}/$it" }
            TaskWidgetProvider.ACTION_ADD_TASK, "com.example.alivetasks.ACTION_ADD_TASK" -> TaskWidgetProvider.ACTION_ADD_TASK
            HomeScreenShortcuts.ACTION_ADD_NOTE, "com.example.alivetasks.ACTION_ADD_NOTE" -> HomeScreenShortcuts.ACTION_ADD_NOTE
            HomeScreenShortcuts.ACTION_START_FOCUS, "com.example.alivetasks.ACTION_START_FOCUS" -> HomeScreenShortcuts.ACTION_START_FOCUS
            HomeScreenShortcuts.ACTION_ADD_PROJECT,
            HomeScreenShortcuts.ACTION_ADD_HABIT,
            HomeScreenShortcuts.ACTION_QUICK_ADD,
            HomeScreenShortcuts.ACTION_OPEN_SECRET_VAULT -> intent.action
            HomeScreenShortcuts.ACTION_OPEN_ITEM -> {
                val type = HomeScreenShortcuts.Capture.entries.firstOrNull {
                    it.name == intent.getStringExtra(HomeScreenShortcuts.EXTRA_ITEM_TYPE)
                }
                val itemId = intent.getStringExtra(HomeScreenShortcuts.EXTRA_ITEM_ID)
                if (type != null && !itemId.isNullOrBlank()) {
                    "${HomeScreenShortcuts.ACTION_OPEN_ITEM}/${type.name}/$itemId"
                } else null
            }
            HomeScreenShortcuts.ACTION_OPEN_NOTE -> {
                val noteId = intent.getStringExtra(HomeScreenShortcuts.EXTRA_NOTE_ID)?.takeIf(String::isNotBlank)
                if (noteId == null) HomeScreenShortcuts.ACTION_OPEN_NOTE
                else "${HomeScreenShortcuts.ACTION_OPEN_NOTE}/$noteId"
            }
            else -> initialAction
        }
    }
}
