package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.alivetasks.R
import com.example.alivetasks.ui.daythread.ThreadAlertDialog
import com.example.alivetasks.ui.daythread.ThreadTheme
import com.example.alivetasks.data.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class CreateCaptureShortcutActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.action != Intent.ACTION_CREATE_SHORTCUT && intent.action != AppWidgetManager.ACTION_APPWIDGET_CONFIGURE) {
            finish()
            return
        }
        setContent {
            WidgetPickerTheme(settingsRepository) {
                val dailyRitualsEnabled by settingsRepository.dailyRitualsEnabled.collectAsState()
                var error by remember { mutableStateOf(false) }
                ThreadTheme({}) {
                    ThreadAlertDialog(
                        onDismissRequest = ::finish,
                        title = { Text(stringResource(R.string.widget_quick_add)) },
                        text = {
                            Column {
                                HomeScreenShortcuts.Capture.entries.filter {
                                    dailyRitualsEnabled || it != HomeScreenShortcuts.Capture.HABIT
                                }.forEach { capture ->
                                    Row(
                                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                            try {
                                                if (intent.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE) {
                                                    GlassShortcutWidget.configure(this@CreateCaptureShortcutActivity,
                                                        HomeScreenShortcuts.widgetIntent(this@CreateCaptureShortcutActivity, capture.action),
                                                        capture, getString(capture.label))
                                                } else {
                                                    setResult(RESULT_OK, HomeScreenShortcuts.createQuickAddResult(
                                                        this@CreateCaptureShortcutActivity, capture
                                                    ))
                                                    finish()
                                                }
                                            } catch (_: Exception) {
                                                error = true
                                            }
                                        },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(painterResource(capture.itemIcon), null, Modifier.size(22.dp))
                                        Text(stringResource(capture.label))
                                    }
                                }
                                if (error) Text("Couldn’t create a shortcut. Try selecting it again.",
                                    color = MaterialTheme.colorScheme.error)
                            }
                        },
                        confirmButton = { TextButton(onClick = ::finish) { Text("Cancel") } }
                    )
                }
            }
        }
    }
}

