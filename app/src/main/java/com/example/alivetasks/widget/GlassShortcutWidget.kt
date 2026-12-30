package com.example.alivetasks.widget

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.widget.RemoteViews
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Shader
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.util.Base64
import android.util.SizeF
import android.util.TypedValue
import android.os.Build
import java.io.ByteArrayOutputStream
import com.example.alivetasks.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

open class GlassShortcutWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ids.forEach { updateSafely(context, manager, it) }
            } finally {
                pending?.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val manager = AppWidgetManager.getInstance(context)
            onUpdate(context, manager, manager.getAppWidgetIds(ComponentName(context, javaClass)))
        }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val editor = prefs(context).edit()
        ids.forEach { editor.remove(it.toString()).remove("icon_$it") }
        editor.apply()
    }

    companion object {
        private fun prefs(context: Context) =
            context.getSharedPreferences("glass_shortcut_widgets", Context.MODE_PRIVATE)

        internal fun configure(activity: Activity, target: Intent, type: HomeScreenShortcuts.Capture, label: String,
            bitmap: Bitmap? = null, emoji: String? = null) {
            val id = activity.intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
            val pinned = target.hasExtra(HomeScreenShortcuts.EXTRA_ITEM_ID)
            target.putExtra("glass_type", type.name)
            if (!pinned) target.putExtra("glass_label", label)
            val editor = prefs(activity).edit().putString(id.toString(), target.toUri(Intent.URI_INTENT_SCHEME))
            val artwork = if (pinned && type == HomeScreenShortcuts.Capture.NOTE) null else bitmap ?: emojiBitmap(emoji)
            if (artwork != null) {
                val bytes = ByteArrayOutputStream()
                artwork.compress(Bitmap.CompressFormat.PNG, 100, bytes)
                editor.putString("icon_$id", Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP))
            } else editor.remove("icon_$id")
            editor.apply()
            CoroutineScope(Dispatchers.IO).launch {
                updateSafely(activity.applicationContext, AppWidgetManager.getInstance(activity), id)
            }
            activity.setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
            activity.finish()
        }

        private fun emojiBitmap(emoji: String?): Bitmap? =
            emoji?.takeIf(String::isNotBlank)?.let { glyph ->
                Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).apply {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 70f
                        textAlign = Paint.Align.CENTER
                    }
                    Canvas(this).drawText(glyph, 48f, 48f - (paint.ascent() + paint.descent()) / 2, paint)
                }
            }

        internal suspend fun refreshPinnedItems(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, GlassPinItemWidget::class.java)).forEach { id ->
                updateSafely(context, manager, id)
            }
        }

        private suspend fun updateSafely(context: Context, manager: AppWidgetManager, id: Int) {
            try {
                update(context, manager, id)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.w("GlassShortcutWidget", "Could not refresh item", error)
            }
        }

        private suspend fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val uri = prefs(context).getString(id.toString(), null) ?: return
            val target = Intent.parseUri(uri, Intent.URI_INTENT_SCHEME)
            val type = HomeScreenShortcuts.Capture.valueOf(target.getStringExtra("glass_type") ?: return)
            val itemId = target.getStringExtra(HomeScreenShortcuts.EXTRA_ITEM_ID)
            val item = itemId?.let { HomeScreenShortcuts.itemLabel(context, type, it) }
            val label = if (itemId == null) target.getStringExtra("glass_label") else item?.title ?: type.type
            val legacyLabel = target.hasExtra("glass_label")
            target.removeExtra("glass_type")
            target.removeExtra("glass_label")
            if (itemId != null && legacyLabel && type == HomeScreenShortcuts.Capture.NOTE) {
                val stored = Intent(target).putExtra("glass_type", type.name)
                prefs(context).edit().remove("icon_$id")
                    .putString(id.toString(), stored.toUri(Intent.URI_INTENT_SCHEME)).apply()
            }
            val views = shortcutViews(context, id, target, label)
            val artwork = if (itemId != null && (item == null || type == HomeScreenShortcuts.Capture.TASK ||
                    type == HomeScreenShortcuts.Capture.NOTE || item.emoji != null)) {
                emojiBitmap(item?.emoji)
            } else prefs(context).getString("icon_$id", null)?.let { encoded ->
                val bytes = Base64.decode(encoded, Base64.NO_WRAP)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            if (target.action == type.action && itemId == null) {
                val foreground = when (type) {
                    HomeScreenShortcuts.Capture.TASK -> R.drawable.ic_capture_task_foreground
                    HomeScreenShortcuts.Capture.NOTE -> R.drawable.ic_capture_note_foreground
                    HomeScreenShortcuts.Capture.PROJECT -> R.drawable.ic_capture_project_foreground
                    HomeScreenShortcuts.Capture.HABIT -> R.drawable.ic_capture_habit_foreground
                }
                val icon = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(icon)
                canvas.translate(icon.width / 2f, icon.height / 2f)
                canvas.scale(2.6f, 2.6f)
                canvas.translate(-54f, -54f)
                context.getDrawable(foreground)?.apply {
                    setBounds(0, 0, 108, 108)
                    draw(canvas)
                }
                views.setImageViewBitmap(R.id.glass_shortcut_icon, icon)
            } else {
                val icon = artwork ?: context.getDrawable(type.itemIcon)?.let { drawable ->
                    Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).apply {
                        drawable.setTint(0xffdedede.toInt())
                        drawable.setBounds(0, 0, width, height)
                        drawable.draw(Canvas(this))
                    }
                }
                if (icon != null) {
                    val grayscale = Bitmap.createBitmap(icon.width, icon.height, Bitmap.Config.ARGB_8888)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply {
                            setSaturation(0f)
                            if (artwork != null) {
                                postConcat(ColorMatrix().apply { setScale(1.12f, 1.12f, 1.12f, 1f) })
                            }
                        })
                    }
                    Canvas(grayscale).drawBitmap(icon, 0f, 0f, paint)
                    views.setImageViewBitmap(R.id.glass_shortcut_icon, grayscale)
                }
            }
            manager.updateAppWidget(id, views.forLauncherCell())
        }

        internal fun shortcutViews(context: Context, id: Int, target: Intent, label: String?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_glass_shortcut)
            views.setImageViewBitmap(R.id.glass_shortcut_background, shortcutGlass(context))
            views.setTextViewText(R.id.glass_shortcut_label, label)
            views.setOnClickPendingIntent(R.id.glass_shortcut_root,
                PendingIntent.getActivity(context, id, target, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            return views
        }

        internal fun shortcutGlass(context: Context): Bitmap =
            glassSurface(context, 54, 54, 0f, false, cornerOverrideDp = 14f, shortcutRim = true)
    }
}

class GlassVaultWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val target = HomeScreenShortcuts.widgetIntent(context, HomeScreenShortcuts.ACTION_OPEN_SECRET_VAULT)
        val edge = 144
        val artwork = Bitmap.createBitmap(edge, edge, Bitmap.Config.ARGB_8888)
        val artworkCanvas = Canvas(artwork)
        context.getDrawable(R.mipmap.alive_secrets_shortcut)?.apply {
            setBounds(0, 0, edge, edge)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && this is AdaptiveIconDrawable) {
                background.draw(artworkCanvas)
                foreground.draw(artworkCanvas)
            } else {
                draw(artworkCanvas)
            }
        }
        val rounded = Bitmap.createBitmap(edge, edge, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(artwork, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = edge * .35f
        Canvas(rounded).drawRoundRect(0f, 0f, edge.toFloat(), edge.toFloat(), radius, radius, paint)
        ids.forEach { id ->
            val views = GlassShortcutWidget.shortcutViews(context, id, target, context.getString(R.string.shortcut_secret_vault))
            views.setImageViewBitmap(R.id.glass_shortcut_background, rounded)
            views.setViewVisibility(R.id.glass_shortcut_icon, android.view.View.GONE)
            manager.updateAppWidget(id, views.forLauncherCell())
        }
    }
}

private fun RemoteViews.forLauncherCell(): RemoteViews {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    val dp = TypedValue.COMPLEX_UNIT_DIP
    val layouts = linkedMapOf(SizeF(54f, 70f) to this)
    for (edge in listOf(64f, 76f, 90f)) {
        val labelSp = 10f * edge / 54f
        val sized = RemoteViews(this).apply {
            setViewLayoutWidth(R.id.glass_shortcut_tile, edge, dp)
            setViewLayoutHeight(R.id.glass_shortcut_tile, edge, dp)
            val glyph = 32f * edge / 54f
            setViewLayoutWidth(R.id.glass_shortcut_icon, glyph, dp)
            setViewLayoutHeight(R.id.glass_shortcut_icon, glyph, dp)
            setViewLayoutMargin(R.id.glass_shortcut_label, RemoteViews.MARGIN_TOP, edge + 3f, dp)
            setTextViewTextSize(R.id.glass_shortcut_label, TypedValue.COMPLEX_UNIT_SP, labelSp)
        }
        layouts[SizeF(edge, edge + 4f + labelSp * 1.4f)] = sized
    }
    return RemoteViews(layouts)
}

class GlassPinItemWidget : GlassShortcutWidget()
