package com.example.alivetasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import com.example.alivetasks.MainActivity
import com.example.alivetasks.R

class QuickActionWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_ADD_TASK = "com.example.alivetasks.widget.ACTION_ADD_TASK"
        const val ACTION_ADD_NOTE = "com.example.alivetasks.widget.ACTION_ADD_NOTE"
        const val ACTION_START_FOCUS = "com.example.alivetasks.widget.ACTION_START_FOCUS"

        fun getAccentColor(context: Context): Int {
            val prefs = context.getSharedPreferences("alive_tasks_prefs", Context.MODE_PRIVATE)
            val hex = prefs.getString("accent_color_hex", "#2563EB") ?: "#2563EB"
            return try {
                Color.parseColor(hex)
            } catch (e: Exception) {
                Color.parseColor("#2563EB")
            }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val mode = QuickWidgetConfigureActivity.loadWidgetModePref(context, appWidgetId)
            val accentColor = getAccentColor(context)

            val views = when (mode) {
                QuickWidgetConfigureActivity.MODE_TASK -> {
                    QuickTaskWidgetProvider.buildRemoteViews(context)
                }
                QuickWidgetConfigureActivity.MODE_NOTE -> {
                    QuickNoteWidgetProvider.buildRemoteViews(context)
                }
                else -> {
                    // MODE_DUAL
                    val taskPendingIntent = getActionPendingIntent(context, ACTION_ADD_TASK, 1001)
                    val notePendingIntent = getActionPendingIntent(context, ACTION_ADD_NOTE, 1002)

                    val wideViews = RemoteViews(context.packageName, R.layout.widget_quick_actions).apply {
                        setOnClickPendingIntent(R.id.btn_quick_task, taskPendingIntent)
                        setOnClickPendingIntent(R.id.btn_plus_task, taskPendingIntent)
                        setOnClickPendingIntent(R.id.btn_quick_note, notePendingIntent)
                        setOnClickPendingIntent(R.id.btn_plus_note, notePendingIntent)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            setColorStateList(R.id.btn_plus_task, "setBackgroundTintList", ColorStateList.valueOf(accentColor))
                            setColorStateList(R.id.btn_plus_note, "setBackgroundTintList", ColorStateList.valueOf(accentColor))
                        }
                    }

                    val compactViews = RemoteViews(context.packageName, R.layout.widget_quick_actions_compact).apply {
                        setOnClickPendingIntent(R.id.btn_plus_task, taskPendingIntent)
                        setOnClickPendingIntent(R.id.btn_plus_note, notePendingIntent)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            setColorStateList(R.id.btn_plus_task, "setBackgroundTintList", ColorStateList.valueOf(accentColor))
                            setColorStateList(R.id.btn_plus_note, "setBackgroundTintList", ColorStateList.valueOf(accentColor))
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        RemoteViews(
                            mapOf(
                                SizeF(30f, 20f) to compactViews,
                                SizeF(140f, 75f) to wideViews
                            )
                        )
                    } else {
                        wideViews
                    }
                }
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun getActionPendingIntent(
            context: Context,
            actionName: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = actionName
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            QuickWidgetConfigureActivity.deleteWidgetModePref(context, appWidgetId)
        }
    }
}
