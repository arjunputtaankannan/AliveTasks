package com.example.alivetasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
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
            val appearance = PinnedWidgetAppearance.read(context, appWidgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_singular_note_display)
            views.setInt(R.id.singular_note_widget_root, "setBackgroundResource", appearance.background)
            views.setViewVisibility(R.id.widget_glass_surface, if (appearance.isGlass) View.VISIBLE else View.GONE)
            if (appearance.isGlass) {
                val position = PinnedWidgetAppearance.readGlassPosition(context, appWidgetId, appearance)
                val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                val landscape = context.resources.configuration.orientation ==
                    android.content.res.Configuration.ORIENTATION_LANDSCAPE
                val widthKey = if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
                val heightKey = if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
                val width = options.getInt(widthKey, 160).coerceAtLeast(40)
                val height = options.getInt(heightKey, 160).coerceAtLeast(40)
                views.setImageViewBitmap(R.id.widget_glass_surface, glassSurface(context, width, height, position, appearance == PinnedWidgetAppearance.WHITE_GLASS, forLauncher = true))
            }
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
                Intent(context, TaskWidgetClickActivity::class.java).setData(Uri.parse("alivetasks://widget-item/$appWidgetId")),
                flags
            )
            views.setPendingIntentTemplate(R.id.widget_note_list_view, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.singular_note_widget_root,
                PendingIntent.getActivity(context, appWidgetId, openAppIntent, PendingIntent.FLAG_IMMUTABLE))

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    @Suppress("DEPRECATION")
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: android.os.Bundle) {
        updateAppWidgetView(context, manager, id)
        manager.notifyAppWidgetViewDataChanged(id, R.id.widget_note_list_view)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val edits = context.getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE).edit()
        for (id in appWidgetIds) {
            edits.remove(NoteWidgetItemFactory.PREF_SELECTED_NOTE_ID + id)
            edits.remove(NoteWidgetItemFactory.PREF_PREFIX_KEY + id)
            edits.remove(NoteWidgetItemFactory.PREF_TYPE + id)
            edits.remove(PinnedWidgetAppearance.PREF_KEY + id)
            edits.remove(PinnedWidgetAppearance.GLASS_POSITION_KEY + id)
        }
        edits.apply()
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidgetView(context, appWidgetManager, appWidgetId)
        }
        // Periodic updates must reload date-sensitive rows even if the same adapter is reused.
        @Suppress("DEPRECATION")
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_note_list_view)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action

        if (ACTION_NOTE_UPDATED == action) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    GlassShortcutWidget.refreshPinnedItems(context)
                    HomeScreenShortcuts.refreshPinnedItems(context)
                } catch (e: Exception) {
                    Log.w("NoteWidgetProvider", "Could not refresh pinned shortcuts", e)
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

// Kept registered for widgets placed before the appearance picker was introduced.
class GlassNoteWidgetProvider : NoteWidgetProvider()
