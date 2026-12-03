package com.example.alivetasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import com.example.alivetasks.MainActivity
import com.example.alivetasks.R

open class TaskWidgetProvider : AppWidgetProvider() {

    companion object {
        internal fun components(context: Context) = listOf(
            ComponentName(context, TaskWidgetProvider::class.java),
            ComponentName(context, GlassTaskWidgetProvider::class.java)
        )

        internal fun widgetIds(context: Context, manager: AppWidgetManager) =
            components(context).flatMap { manager.getAppWidgetIds(it).asIterable() }.toIntArray()

        const val ACTION_ADD_TASK = "com.example.alivetasks.widget.ACTION_ADD_TASK"
        private const val COMPACT_WIDTH_DP = 78
        private const val COMPACT_HEIGHT_DP = 125
        private const val DETAIL_WIDTH_DP = 148
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            val taskClickIntent = Intent(context, TaskWidgetClickActivity::class.java)
            val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val taskClick = PendingIntent.getActivity(context, appWidgetId, taskClickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag)

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 2, 
                openAppIntent,
                openAppPendingIntentFlags
            )

            val addTaskIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_ADD_TASK
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val addTaskPendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val addTaskPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 3, 
                addTaskIntent,
                addTaskPendingIntentFlags
            )

            val prefs = context.getSharedPreferences("alive_tasks_prefs", Context.MODE_PRIVATE)
            val accentColor = try {
                Color.parseColor(prefs.getString("accent_color_hex", "#2563EB") ?: "#2563EB")
            } catch (_: IllegalArgumentException) {
                Color.parseColor("#2563EB")
            }
            val appearance = PinnedWidgetAppearance.read(context, appWidgetId)
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val width = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160)
            val height = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160)
            val surface = if (appearance.isGlass) {
                val position = PinnedWidgetAppearance.readGlassPosition(context, appWidgetId, appearance)
                glassSurface(width.coerceIn(40, 400), height.coerceIn(40, 400), position, appearance == PinnedWidgetAppearance.WHITE_GLASS)
            } else null

            fun content(compact: Boolean, detailed: Boolean = false): RemoteViews {
                val layout = if (compact) R.layout.widget_tasks_compact else R.layout.widget_layout
                val serviceIntent = Intent(context, TaskWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(TaskWidgetService.EXTRA_COMPACT, compact)
                    putExtra(TaskWidgetService.EXTRA_DETAILED, detailed)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                return RemoteViews(context.packageName, layout).apply {
                    setInt(R.id.task_widget_surface, "setBackgroundResource", appearance.background)
                    setViewVisibility(R.id.widget_glass_surface, if (surface == null) android.view.View.GONE else android.view.View.VISIBLE)
                    setImageViewBitmap(R.id.widget_glass_surface, surface)
                    if (!compact) setTextColor(R.id.tv_widget_title, appearance.title)
                    setRemoteAdapter(R.id.widget_list, serviceIntent)
                    setPendingIntentTemplate(R.id.widget_list, taskClick)
                    if (!compact) setOnClickPendingIntent(R.id.tv_widget_title, openAppPendingIntent)
                    setOnClickPendingIntent(R.id.btn_add_task_fab, addTaskPendingIntent)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setColorStateList(R.id.btn_add_task_fab, "setBackgroundTintList",
                            android.content.res.ColorStateList.valueOf(accentColor))
                    }
                }
            }

            val widgetViews = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                RemoteViews(mapOf(
                    SizeF(1f, 1f) to content(compact = true),
                    SizeF(COMPACT_WIDTH_DP.toFloat(), COMPACT_HEIGHT_DP.toFloat()) to content(compact = false),
                    SizeF(DETAIL_WIDTH_DP.toFloat(), COMPACT_HEIGHT_DP.toFloat()) to content(compact = false, detailed = true)
                ))
            } else {
                val compact = width in 1 until COMPACT_WIDTH_DP || height in 1 until COMPACT_HEIGHT_DP
                content(compact, detailed = !compact && width >= DETAIL_WIDTH_DP)
            }
            appWidgetManager.updateAppWidget(appWidgetId, widgetViews)
        }
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val editor = context.getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE).edit()
        for (id in appWidgetIds) {
            editor.remove(PinnedWidgetAppearance.PREF_KEY + id)
            editor.remove(PinnedWidgetAppearance.GLASS_POSITION_KEY + id)
        }
        editor.apply()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, javaClass))
            onUpdate(context, manager, ids)
        }
    }
}

class GlassTaskWidgetProvider : TaskWidgetProvider()
