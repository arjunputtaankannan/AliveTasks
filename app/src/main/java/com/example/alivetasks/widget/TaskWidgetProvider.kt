package com.example.alivetasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.content.Intent
import android.content.res.Configuration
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
        // Widget hosts report dp, so these thresholds approximate three grid cells.
        private const val WIDE_DETAIL_DP = 180
        private const val TALL_DETAIL_DP = 245
        private const val MIN_DETAIL_WIDTH_DP = 110
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            val taskClickIntent = Intent(context, TaskWidgetClickActivity::class.java)
            val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val taskClick = PendingIntent.getActivity(context, appWidgetId, taskClickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag)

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

            val appearance = PinnedWidgetAppearance.read(context, appWidgetId)
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val width = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160)
            val height = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160)
            val shortestSide = minOf(width, height)
            val addSize = when {
                shortestSide < 85 -> 22
                shortestSide < 140 -> 28
                shortestSide < 210 -> 34
                else -> 40
            }
            val surface = if (appearance.isGlass) {
                val position = PinnedWidgetAppearance.readGlassPosition(context, appWidgetId, appearance)
                glassSurface(width.coerceIn(40, 400), height.coerceIn(40, 400), position, appearance == PinnedWidgetAppearance.WHITE_GLASS)
            } else null

            fun content(detailed: Boolean): RemoteViews {
                val layout = R.layout.widget_tasks_compact
                val serviceIntent = Intent(context, TaskWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(TaskWidgetService.EXTRA_COMPACT, !detailed)
                    putExtra(TaskWidgetService.EXTRA_DETAILED, detailed)
                    // Rebind rows only when their palette changes, including legacy widgets.
                    putExtra("task_row_palette", appearance.title.toString() + ":" + appearance.detail)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                return RemoteViews(context.packageName, layout).apply {
                    setInt(R.id.task_widget_surface, "setBackgroundResource", appearance.background)
                    setViewVisibility(R.id.widget_glass_surface, if (surface == null) android.view.View.GONE else android.view.View.VISIBLE)
                    setImageViewBitmap(R.id.widget_glass_surface, surface)
                    setRemoteAdapter(R.id.widget_list, serviceIntent)
                    setPendingIntentTemplate(R.id.widget_list, taskClick)
                    setOnClickPendingIntent(R.id.btn_add_task_fab, addTaskPendingIntent)
                    setInt(R.id.btn_add_task_fab, "setBackgroundResource", appearance.taskAddBackground)
                    setInt(R.id.widget_task_add_icon, "setColorFilter", appearance.title)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val dp = android.util.TypedValue.COMPLEX_UNIT_DIP
                        setViewLayoutWidth(R.id.btn_add_task_fab, addSize.toFloat(), dp)
                        setViewLayoutHeight(R.id.btn_add_task_fab, addSize.toFloat(), dp)
                        val iconSize = addSize * 0.56f
                        setViewLayoutWidth(R.id.widget_task_add_icon, iconSize, dp)
                        setViewLayoutHeight(R.id.widget_task_add_icon, iconSize, dp)
                        val padding = ((addSize + 6) * context.resources.displayMetrics.density).toInt()
                        setViewPadding(R.id.widget_list, 0, 0, 0, padding)
                    }
                }
            }

            val widgetViews = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                RemoteViews(mapOf(
                    SizeF(1f, 1f) to content(detailed = false),
                    SizeF(WIDE_DETAIL_DP.toFloat(), 125f) to content(detailed = true),
                    SizeF(MIN_DETAIL_WIDTH_DP.toFloat(), TALL_DETAIL_DP.toFloat()) to content(detailed = true)
                ))
            } else {
                content(detailed = (width >= WIDE_DETAIL_DP && height >= 125) ||
                    (width >= MIN_DETAIL_WIDTH_DP && height >= TALL_DETAIL_DP))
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
