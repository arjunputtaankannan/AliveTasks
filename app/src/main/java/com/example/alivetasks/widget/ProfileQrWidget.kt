package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.alivetasks.R
import com.example.alivetasks.data.profile.LocalProfileStore
import com.example.alivetasks.data.profile.profileQrPayload
import com.example.alivetasks.data.profile.renderProfileQr

class ProfileQrWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val payload = LocalProfileStore(context).read().profileQrPayload()
        val bitmap = payload?.let { renderProfileQr(it, 320) }
        val views = RemoteViews(context.packageName, R.layout.profile_qr_widget).apply {
            if (bitmap == null) setImageViewResource(R.id.profile_qr_image, 0)
            else setImageViewBitmap(R.id.profile_qr_image, bitmap)
            setViewVisibility(R.id.profile_qr_image, if (bitmap == null) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.profile_qr_empty, if (bitmap == null) View.VISIBLE else View.GONE)
        }
        if (appWidgetIds.isNotEmpty()) manager.updateAppWidget(appWidgetIds, views)
    }

    internal companion object {
        private fun component(context: Context) = ComponentName(context, ProfileQrWidget::class.java)

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(component(context))
            if (ids.isNotEmpty()) ProfileQrWidget().onUpdate(context, manager, ids)
        }

        fun requestPin(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            return manager.isRequestPinAppWidgetSupported &&
                manager.requestPinAppWidget(component(context), null, null)
        }
    }
}
