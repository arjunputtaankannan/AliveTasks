package com.example.alivetasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.alivetasks.MainActivity
import com.example.alivetasks.R

open class NoteWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_NOTE_UPDATED = "com.example.alivetasks.widget.ACTION_NOTE_UPDATED"

        internal fun components(context: Context) = listOf(
            ComponentName(context, NoteWidgetProvider::class.java),
            ComponentName(context, GlassNoteWidgetProvider::class.java)
        )

        internal fun widgetIds(context: Context, manager: AppWidgetManager) =
            components(context).flatMap { manager.getAppWidgetIds(it).asIterable() }.toIntArray()

        @Suppress("DEPRECATION")
        internal fun updateAppWidgetView(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val glass = appWidgetManager.getAppWidgetInfo(appWidgetId)?.provider ==
                ComponentName(context, GlassNoteWidgetProvider::class.java)
            val layout = if (glass) R.layout.widget_pinned_item_glass else R.layout.widget_singular_note_display
            val views = RemoteViews(context.packageName, layout)

            val serviceIntent = Intent(context, NoteWidgetScrollService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.widget_note_list_view, serviceIntent)

            val openAppIntent = Intent(context, MainActivity::class.java)
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openAppIntent,
                flags
            )
            views.setPendingIntentTemplate(R.id.widget_note_list_view, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.singular_note_widget_root, openAppPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val edits = context.getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE).edit()
        for (id in appWidgetIds) {
            edits.remove(NoteWidgetItemFactory.PREF_SELECTED_NOTE_ID + id)
            edits.remove(NoteWidgetItemFactory.PREF_TYPE + id)
        }
        edits.apply()
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidgetView(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action

        if (ACTION_NOTE_UPDATED == action) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    HomeScreenShortcuts.refreshNotes(context)
                } catch (e: Exception) {
                    Log.w("NoteWidgetProvider", "Could not refresh note shortcuts", e)
                } finally {
                    pending.finish()
                }
            }
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val taskWidgetIds = TaskWidgetProvider.widgetIds(context, appWidgetManager)
            if (taskWidgetIds.isNotEmpty()) {
                @Suppress("DEPRECATION")
                appWidgetManager.notifyAppWidgetViewDataChanged(taskWidgetIds, R.id.widget_list)
            }
            val appWidgetIds = widgetIds(context, appWidgetManager)
            if (appWidgetIds.isNotEmpty()) {
                @Suppress("DEPRECATION")
                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_note_list_view)
            }
        }
    }
}

class GlassNoteWidgetProvider : NoteWidgetProvider()
