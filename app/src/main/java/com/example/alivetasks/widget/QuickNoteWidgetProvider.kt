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

class QuickNoteWidgetProvider : AppWidgetProvider() {

    companion object {
        fun getAccentColor(context: Context): Int {
            val prefs = context.getSharedPreferences("alive_tasks_prefs", Context.MODE_PRIVATE)
            val hex = prefs.getString("accent_color_hex", "#2563EB") ?: "#2563EB"
            return try {
                Color.parseColor(hex)
            } catch (e: Exception) {
                Color.parseColor("#2563EB")
            }
        }

        fun buildRemoteViews(context: Context): RemoteViews {
            val accentColor = getAccentColor(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                action = QuickActionWidgetProvider.ACTION_ADD_NOTE
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                2002,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val wideViews = RemoteViews(context.packageName, R.layout.widget_quick_note_input).apply {
                setOnClickPendingIntent(R.id.btn_quick_note_bar, pendingIntent)
                setOnClickPendingIntent(R.id.btn_plus_note, pendingIntent)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setColorStateList(R.id.btn_plus_note, "setBackgroundTintList", ColorStateList.valueOf(accentColor))
                }
            }

            val compactViews = RemoteViews(context.packageName, R.layout.widget_quick_note_compact).apply {
                setOnClickPendingIntent(R.id.btn_quick_note_bar, pendingIntent)
                setOnClickPendingIntent(R.id.btn_plus_note, pendingIntent)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setColorStateList(R.id.btn_plus_note, "setBackgroundTintList", ColorStateList.valueOf(accentColor))
                }
            }

            val iconOnlyViews = RemoteViews(context.packageName, R.layout.widget_quick_note_icon_only).apply {
                setOnClickPendingIntent(R.id.btn_quick_note_bar, pendingIntent)
                setOnClickPendingIntent(R.id.btn_plus_note, pendingIntent)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setColorStateList(R.id.btn_plus_note, "setBackgroundTintList", ColorStateList.valueOf(accentColor))
                }
            }

            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                RemoteViews(
                    mapOf(
                        SizeF(30f, 20f) to iconOnlyViews,
                        SizeF(55f, 20f) to compactViews,
                        SizeF(130f, 20f) to wideViews
                    )
                )
            } else {
                compactViews
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = buildRemoteViews(context)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        val views = buildRemoteViews(context)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
