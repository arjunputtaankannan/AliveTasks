package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.content.ContextCompat
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.alivetasks.R
import com.example.alivetasks.ui.common.readableAccent
import com.example.alivetasks.ui.common.recordAccent
import com.example.alivetasks.ui.theme.DarkBackground
import com.example.alivetasks.ui.theme.LightBackground

private const val WHITE_TEXT = 0xFFFFFFFF.toInt()

internal enum class PinnedWidgetAppearance(
    val label: String,
    @get:DrawableRes val background: Int,
    @get:ColorInt val title: Int,
    @get:ColorInt val accent: Int,
    @get:ColorInt val detail: Int,
    val isGlass: Boolean = false,
) {
    DARK("Dark", R.drawable.widget_pinned_item_bg, 0xfff2f5fb.toInt(), 0xffb9caff.toInt(), 0xffc5d0e5.toInt()),
    TINTED_DARK("Tinted Dark", R.drawable.widget_glass_bg, 0xfff2f5fb.toInt(), 0xffb9caff.toInt(), 0xffc5d0e5.toInt()),
    WHITE("White", R.drawable.widget_pinned_item_white_bg, 0xff151c29.toInt(), 0xff345382.toInt(), 0xff384457.toInt()),
    TINTED_WHITE("Tinted White", R.drawable.widget_pinned_item_frosted_bg, 0xff101823.toInt(), 0xff1c3154.toInt(), 0xff202e43.toInt()),
    CHARCOAL_GLASS("Charcoal glass", R.drawable.widget_catalog_glass_bg, 0xfff3f6ff.toInt(), 0xfff3f6ff.toInt(), 0xffd0d0d3.toInt()),
    GLASS_REALISTIC("Realistic", 0, WHITE_TEXT, WHITE_TEXT, WHITE_TEXT, isGlass = true),
    GLASS_NATURAL("Natural", 0, WHITE_TEXT, WHITE_TEXT, WHITE_TEXT, isGlass = true),
    GLASS_SOFT("Soft", 0, WHITE_TEXT, WHITE_TEXT, WHITE_TEXT, isGlass = true),
    WHITE_GLASS("White glass", 0, 0xff161b20.toInt(), 0xff222930.toInt(), 0xff222930.toInt(), isGlass = true);

    fun atGlassPosition(position: Float): PinnedWidgetAppearance =
        if (isGlass && this != WHITE_GLASS) glassStyles[(position + 0.5f).toInt().coerceIn(glassStyles.indices)] else this

    companion object {
        const val PREF_KEY = "pinned_widget_appearance_"
        const val GLASS_POSITION_KEY = "pinned_widget_glass_position_"
        const val DEFAULT_GLASS_POSITION = 1f
        val baseStyles = entries.filterNot { it.isGlass }
        val glassStyles = listOf(GLASS_REALISTIC, GLASS_NATURAL, GLASS_SOFT)

        fun fromStoredName(name: String?): PinnedWidgetAppearance? =
            if (name == "GLASS") TINTED_WHITE else entries.firstOrNull { it.name == name }

        fun readGlassPosition(context: Context, widgetId: Int, appearance: PinnedWidgetAppearance): Float {
            val prefs = context.getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE)
            val fallback = glassStyles.indexOf(appearance).takeIf { it >= 0 }?.toFloat() ?: DEFAULT_GLASS_POSITION
            return prefs.getFloat(GLASS_POSITION_KEY + widgetId, fallback)
                .takeIf { it.isFinite() }?.coerceIn(0f, glassStyles.lastIndex.toFloat()) ?: fallback
        }

        fun read(
            context: Context,
            widgetId: Int,
            knownProvider: ComponentName? = null,
        ): PinnedWidgetAppearance {
            val prefs = context.getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getString(PREF_KEY + widgetId, null)
            fromStoredName(saved)?.let { return it }
            val provider = knownProvider ?: AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId)?.provider
            return if (provider == ComponentName(context, GlassNoteWidgetProvider::class.java) ||
                provider == ComponentName(context, GlassTaskWidgetProvider::class.java)) TINTED_DARK else DARK
        }
    }
}

internal fun PinnedWidgetAppearance.recordTint(hex: String?): Int? {
    val color = recordAccent(hex) ?: return null
    val light = android.graphics.Color.luminance(title) < .5f
    return readableAccent(color, if (light) LightBackground else DarkBackground, Color(title)).toArgb()
}

internal fun widgetRecordLabel(label: String, tint: Int?): CharSequence {
    if (tint == null) return label
    return SpannableString("• $label").apply {
        setSpan(ForegroundColorSpan(tint), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

internal fun PinnedWidgetAppearance.recordIcon(context: Context, @DrawableRes icon: Int, hex: String?): Bitmap {
    val size = (14 * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    ContextCompat.getDrawable(context, icon)?.mutate()?.apply {
        setTint(accent)
        setBounds(0, 0, size, size)
        draw(canvas)
    }
    recordAccent(hex)?.let { color ->
        val center = size * .8f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = if (android.graphics.Color.luminance(title) < .5f) android.graphics.Color.WHITE else android.graphics.Color.BLACK
        canvas.drawCircle(center, center, size * .2f, paint)
        paint.color = color.copy(alpha = 1f).toArgb()
        canvas.drawCircle(center, center, size * .15f, paint)
    }
    return bitmap
}


@get:DrawableRes
internal val PinnedWidgetAppearance.taskAddBackground: Int
    get() = when {
        this == PinnedWidgetAppearance.CHARCOAL_GLASS -> R.drawable.widget_task_add_charcoal
        this == PinnedWidgetAppearance.WHITE_GLASS -> R.drawable.widget_task_add_white_glass
        isGlass || this == PinnedWidgetAppearance.TINTED_DARK -> R.drawable.widget_task_add_glass
        android.graphics.Color.luminance(title) < 0.5f -> R.drawable.widget_task_add_light
        else -> R.drawable.widget_task_add_dark
    }
