package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.theme.AliveTasksTheme

class QuickWidgetConfigureActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Set the result to CANCELED. This will cause the widget host to cancel
        // out of the widget placement if the user presses the back button.
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            AliveTasksTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF1F1E23)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        WidgetConfigurationDialog(
                            onSelectMode = { mode ->
                                saveWidgetModeAndFinish(mode)
                            }
                        )
                    }
                }
            }
        }
    }

    private fun saveWidgetModeAndFinish(mode: String) {
        val context: Context = this@QuickWidgetConfigureActivity
        saveWidgetModePref(context, appWidgetId, mode)

        // It is the responsibility of the configuration activity to update the app widget
        val appWidgetManager = AppWidgetManager.getInstance(context)
        QuickActionWidgetProvider.updateAppWidget(context, appWidgetManager, appWidgetId)

        // Make sure we pass back the original appWidgetId
        val resultValue = Intent().apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        setResult(RESULT_OK, resultValue)
        finish()
    }

    companion object {
        const val PREFS_NAME = "com.example.alivetasks.widget.QuickWidgetConfig"
        const val PREF_PREFIX_KEY = "quick_widget_mode_"
        const val MODE_TASK = "TASK"
        const val MODE_NOTE = "NOTE"
        const val MODE_DUAL = "DUAL"

        fun saveWidgetModePref(context: Context, appWidgetId: Int, mode: String) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(PREF_PREFIX_KEY + appWidgetId, mode)
                .apply()
        }

        fun loadWidgetModePref(context: Context, appWidgetId: Int): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(PREF_PREFIX_KEY + appWidgetId, MODE_DUAL) ?: MODE_DUAL
        }

        fun deleteWidgetModePref(context: Context, appWidgetId: Int) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(PREF_PREFIX_KEY + appWidgetId)
                .apply()
        }
    }
}

@Composable
fun WidgetConfigurationDialog(
    onSelectMode: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2A292F)),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "⚡ Choose Widget Type",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Text(
                text = "Select what input area this widget should show on your home screen:",
                fontSize = 14.sp,
                color = Color(0xFF94A3B8)
            )

            // Option 1: Quick Add Task
            WidgetOptionCard(
                title = "📝 Quick Add Task",
                subtitle = "Input bar with (+) to instantly add tasks",
                accentColor = Color(0xFF2563EB),
                onClick = { onSelectMode(QuickWidgetConfigureActivity.MODE_TASK) }
            )

            // Option 2: Quick Add Note
            WidgetOptionCard(
                title = "📄 Quick Add Note",
                subtitle = "Input bar with (+) to instantly create notes",
                accentColor = Color(0xFF059669),
                onClick = { onSelectMode(QuickWidgetConfigureActivity.MODE_NOTE) }
            )

            // Option 3: Both (Dual)
            WidgetOptionCard(
                title = "⚡ Dual Quick Add (Both)",
                subtitle = "Shows both Task and Note input bars with (+)",
                accentColor = Color(0xFF8B5CF6),
                onClick = { onSelectMode(QuickWidgetConfigureActivity.MODE_DUAL) }
            )
        }
    }
}

@Composable
fun WidgetOptionCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1F1E23),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.2f),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+",
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            }
        }
    }
}
