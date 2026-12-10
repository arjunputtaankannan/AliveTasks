package com.example.alivetasks

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.alivetasks.reminder.TaskReminderReceiver
import com.example.alivetasks.ui.daythread.DayThreadScreen
import com.example.alivetasks.ui.daythread.LocalUse24HourTime
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.widget.HomeScreenShortcuts
import com.example.alivetasks.widget.TaskWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal data class DayThreadIncomingShare(val title: String?, val text: String)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()
    private var initialAction by mutableStateOf<String?>(null)
    private var incomingShare by mutableStateOf<DayThreadIncomingShare?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { TaskReminderReceiver.ensureChannels(applicationContext) }
            runCatching { HomeScreenShortcuts.refreshCaptureArtwork(applicationContext) }
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
        }
        setContent {
            val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()
            AliveTasksTheme(themePreferenceString = themePreference) {
                val use24HourTime by mainViewModel.use24HourTime.collectAsStateWithLifecycle()
                CompositionLocalProvider(LocalUse24HourTime provides use24HourTime) {
                    DayThreadScreen(
                        mainViewModel = mainViewModel,
                        externalAction = initialAction,
                        onExternalActionHandled = { initialAction = null },
                        incomingShare = incomingShare,
                        onIncomingShareHandled = { incomingShare = null }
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
