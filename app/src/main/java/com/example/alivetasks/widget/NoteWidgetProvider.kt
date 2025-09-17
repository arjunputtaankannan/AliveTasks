package com.example.alivetasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.example.alivetasks.R
import androidx.core.net.toUri

class NoteWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_NOTE_UPDATED = "com.example.alivetasks.widget.ACTION_NOTE_UPDATED"
        const val ACTION_LAUNCH_INPUT_ACTIVITY = "com.example.alivetasks.widget.ACTION_LAUNCH_INPUT_ACTIVITY"

        internal fun updateAppWidgetView(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_singular_note_display)

            val serviceIntent = Intent(context, NoteWidgetScrollService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = toUri(Intent.URI_INTENT_SCHEME).toUri()
            }
            views.setRemoteAdapter(R.id.widget_note_list_view, serviceIntent)
            views.setEmptyView(R.id.widget_note_list_view, R.id.widget_note_list_view) 

            val launchActivityIntent = Intent(context, NoteWidgetProvider::class.java).apply {
                action = ACTION_LAUNCH_INPUT_ACTIVITY
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val launchActivityPendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId, 
                launchActivityIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_note_list_view, launchActivityPendingIntent)
            views.setOnClickPendingIntent(R.id.singular_note_widget_root, launchActivityPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidgetView(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID && ACTION_LAUNCH_INPUT_ACTIVITY != action) return

        if (ACTION_NOTE_UPDATED == action) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_note_list_view)
        } else if (ACTION_LAUNCH_INPUT_ACTIVITY == action) {
             val actualAppWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
             if (actualAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val launchIntent = Intent(context, SingularNoteInputActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, actualAppWidgetId)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(launchIntent)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE).edit()
        for (appWidgetId in appWidgetIds) {
            prefs.remove(NoteWidgetItemFactory.PREF_PREFIX_KEY + appWidgetId)
        }
        prefs.commit()
    }
}
