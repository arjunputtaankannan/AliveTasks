package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.alivetasks.MainActivity
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.Note

internal object HomeScreenShortcuts {
    const val ACTION_ADD_NOTE = "com.example.alivetasks.widget.ACTION_ADD_NOTE"
    const val ACTION_ADD_PROJECT = "com.example.alivetasks.widget.ACTION_ADD_PROJECT"
    const val ACTION_ADD_HABIT = "com.example.alivetasks.widget.ACTION_ADD_HABIT"
    const val ACTION_START_FOCUS = "com.example.alivetasks.widget.ACTION_START_FOCUS"
    const val ACTION_QUICK_ADD = "com.example.alivetasks.widget.ACTION_QUICK_ADD"
    const val ACTION_OPEN_ITEM = "com.example.alivetasks.widget.ACTION_OPEN_ITEM"
    const val EXTRA_ITEM_TYPE = "com.example.alivetasks.widget.EXTRA_ITEM_TYPE"
    const val EXTRA_ITEM_ID = "com.example.alivetasks.widget.EXTRA_ITEM_ID"
    const val ACTION_OPEN_SECRET_VAULT = "com.example.alivetasks.widget.ACTION_OPEN_SECRET_VAULT"
    const val ACTION_OPEN_NOTE = "com.example.alivetasks.widget.ACTION_OPEN_NOTE"
    const val EXTRA_NOTE_ID = "com.example.alivetasks.widget.EXTRA_NOTE_ID"

    enum class Capture(val type: String, val label: Int, val action: String, val icon: Int, val itemIcon: Int) {
        TASK("Task", R.string.shortcut_new_task, TaskWidgetProvider.ACTION_ADD_TASK, R.mipmap.ic_capture_task, R.drawable.ic_widget_task_badge),
        NOTE("Note", R.string.shortcut_new_note, ACTION_ADD_NOTE, R.mipmap.ic_capture_note, R.drawable.ic_widget_note_badge),
        PROJECT("Project", R.string.shortcut_new_project, ACTION_ADD_PROJECT, R.mipmap.ic_capture_project, R.drawable.ic_widget_project_badge),
        HABIT("Ritual", R.string.shortcut_new_habit, ACTION_ADD_HABIT, R.mipmap.ic_capture_habit, R.drawable.ic_widget_habit_badge)
    }

    fun isSupported(context: Context) = ShortcutManagerCompat.isRequestPinShortcutSupported(context)

    fun createQuickAddResult(context: Context, capture: Capture): Intent =
        ShortcutManagerCompat.createShortcutResultIntent(context, captureShortcut(context, capture))

    fun createItemResult(context: Context, type: Capture, id: String, title: String, customIcon: Bitmap?, emoji: String?): Intent {
        val shortcut = if (type == Capture.NOTE) noteShortcut(context, id, title, emoji) else {
            ShortcutInfoCompat.Builder(context, "${type.name.lowercase()}-home-$id")
                .setShortLabel(title)
                .setIcon(shortcutIcon(context, type, customIcon, emoji))
                .setIntent(widgetIntent(context, ACTION_OPEN_ITEM)
                    .putExtra(EXTRA_ITEM_TYPE, type.name)
                    .putExtra(EXTRA_ITEM_ID, id))
                .build()
        }
        return ShortcutManagerCompat.createShortcutResultIntent(context, shortcut)
    }

    private fun Capture.shortcutId() = "capture-${name.lowercase()}"

    private fun captureShortcut(context: Context, capture: Capture): ShortcutInfoCompat =
        ShortcutInfoCompat.Builder(context, capture.shortcutId())
            .setShortLabel(context.getString(capture.label))
            .setIcon(IconCompat.createWithResource(context, capture.icon))
            .setIntent(widgetIntent(context, capture.action))
            .build()

    fun refreshCaptureArtwork(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val prefs = context.getSharedPreferences("home_screen_shortcuts", Context.MODE_PRIVATE)
        val refreshCapture = !prefs.getBoolean("capture_artwork_vault_glass_v1", false)
        val refreshVault = !prefs.getBoolean("vault_launcher_artwork_v1", false)
        if (!refreshCapture && !refreshVault) return
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        val pinned = manager.pinnedShortcuts.mapTo(hashSetOf()) { it.id }
        val updates = buildList {
            if (refreshCapture) {
                Capture.entries.filter { it.shortcutId() in pinned }.mapTo(this) { captureShortcut(context, it) }
            }
            if (refreshVault && "secret-vault-home" in pinned) add(vaultShortcut(context))
        }
        if (updates.isEmpty() || ShortcutManagerCompat.updateShortcuts(context, updates)) {
            prefs.edit()
                .putBoolean("capture_artwork_vault_glass_v1", true)
                .putBoolean("vault_launcher_artwork_v1", true)
                .apply()
        }
    }

    fun canPinVault(context: Context): Boolean =
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported) ||
            isSupported(context)

    fun pinSecretVault(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            return manager.requestPinAppWidget(ComponentName(context, GlassVaultWidget::class.java), null, null)
        }
        return request(context, vaultShortcut(context))
    }

    private fun vaultShortcut(context: Context): ShortcutInfoCompat =
        ShortcutInfoCompat.Builder(context, "secret-vault-home")
            .setShortLabel(context.getString(R.string.shortcut_secret_vault))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.alive_secrets_shortcut))
            .setIntent(widgetIntent(context, ACTION_OPEN_SECRET_VAULT))
            .build()

    fun pin(context: Context, note: Note): Boolean = request(context, noteShortcut(
        context, note.id, note.shortcutTitle(context), note.emoji.takeUnless { note.isEncrypted }
    ))

    internal data class ItemLabel(val title: String, val emoji: String? = null)

    /** Resolve the current label on refresh so deleted or locked records cannot retain an old title. */
    internal suspend fun itemLabel(context: Context, type: Capture, id: String): ItemLabel? {
        val db = AppDatabase.getDatabase(context)
        return when (type) {
            Capture.NOTE -> db.noteDao().getNoteByIdDirect(id)?.takeIf { it.deletedAt == null }?.let { note ->
                ItemLabel(note.shortcutTitle(context), note.emoji.takeUnless { note.isEncrypted })
            }
            Capture.TASK -> db.taskDao().getTaskByIdDirect(id)?.takeIf { it.deletedAt == null }?.let {
                ItemLabel(it.taskName, it.emoji)
            }
            Capture.PROJECT -> db.projectDao().getProjectByIdDirect(id)?.takeIf { it.deletedAt == null }?.let {
                ItemLabel(it.name, it.emoji)
            }
            Capture.HABIT -> db.habitDao().getHabitByIdDirect(id)?.let { ItemLabel(it.name) }
        }
    }

    suspend fun refreshPinnedItems(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        val updates = manager.pinnedShortcuts.mapNotNull { shortcut ->
            val type = Capture.entries.firstOrNull { shortcut.id.startsWith("${it.name.lowercase()}-home-") }
                ?: return@mapNotNull null
            val id = shortcut.id.substringAfter("-home-")
            val item = itemLabel(context, type, id)
            val title = item?.title?.takeIf(String::isNotBlank)
                ?: if (type == Capture.NOTE) context.getString(R.string.widget_note_shortcut) else type.type
            if (type == Capture.NOTE) {
                if (shortcut.shortLabel == title && shortcut.intent?.getStringExtra(EXTRA_NOTE_ICON) == item?.emoji) null
                else noteShortcut(context, id, title, item?.emoji)
            } else if (shortcut.shortLabel != title) {
                // Omit the icon to preserve artwork selected by the user.
                ShortcutInfoCompat.Builder(context, shortcut.id).setShortLabel(title)
                    .setIntent(widgetIntent(context, ACTION_OPEN_ITEM)
                        .putExtra(EXTRA_ITEM_TYPE, type.name).putExtra(EXTRA_ITEM_ID, id))
                    .build()
            } else null
        }
        if (updates.isNotEmpty()) ShortcutManagerCompat.updateShortcuts(context, updates)
    }

    private fun Note.shortcutTitle(context: Context): String = if (isEncrypted) {
        context.getString(R.string.widget_locked_note)
    } else title.trim().ifBlank { context.getString(R.string.widget_untitled_note) }

    private fun noteShortcut(context: Context, id: String, title: String, emoji: String?): ShortcutInfoCompat =
        ShortcutInfoCompat.Builder(context, NOTE_PREFIX + id)
            .setShortLabel(title)
            .setIcon(shortcutIcon(context, Capture.NOTE, emoji = emoji))
            .setIntent(widgetIntent(context, ACTION_OPEN_NOTE)
                .putExtra(EXTRA_NOTE_ID, id).putExtra(EXTRA_NOTE_ICON, emoji))
            .build()

    private fun request(context: Context, shortcut: ShortcutInfoCompat): Boolean =
        runCatching { ShortcutManagerCompat.requestPinShortcut(context, shortcut, null) }.getOrDefault(false)

    private fun appIconTile(context: Context, draw: (Canvas) -> Unit): IconCompat {
        val bitmap = Bitmap.createBitmap(216, 216, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap).apply { scale(2f, 2f) }
        drawTile(context, canvas, R.drawable.widget_shortcut_realistic_glass)
        draw(canvas)
        return IconCompat.createWithAdaptiveBitmap(bitmap)
    }

    private fun drawTile(context: Context, canvas: Canvas, artwork: Int) {
        context.getDrawable(artwork)?.apply {
            setBounds(0, 0, 108, 108)
            draw(canvas)
        }
    }

    private fun shortcutIcon(context: Context, type: Capture, customIcon: Bitmap? = null, emoji: String? = null): IconCompat =
        appIconTile(context) { canvas ->
            if (customIcon != null) {
                canvas.drawBitmap(customIcon, null, Rect(38, 38, 70, 70), Paint(Paint.FILTER_BITMAP_FLAG))
            } else if (!emoji.isNullOrBlank()) {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xfff3f6ff.toInt()
                    textSize = 42f
                    colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                }
                val bounds = Rect()
                paint.getTextBounds(emoji, 0, emoji.length, bounds)
                if (bounds.width() > 0 && bounds.height() > 0) {
                    val scale = minOf(1f, 32f / maxOf(bounds.width(), bounds.height()))
                    canvas.save()
                    canvas.translate(54f, 54f)
                    canvas.scale(scale, scale)
                    canvas.drawText(emoji, -bounds.exactCenterX(), -bounds.exactCenterY(), paint)
                    canvas.restore()
                }
            } else {
                val outline = when (type) {
                    Capture.TASK -> R.drawable.ic_pinned_task_outline
                    Capture.NOTE -> R.drawable.ic_pinned_note_outline
                    Capture.PROJECT -> R.drawable.ic_pinned_project_outline
                    Capture.HABIT -> R.drawable.ic_pinned_habit_outline
                }
                context.getDrawable(outline)?.apply {
                    setBounds(0, 0, 108, 108)
                    draw(canvas)
                }
            }
        }

    internal fun widgetIntent(context: Context, action: String) = Intent(context, MainActivity::class.java).apply {
        this.action = action
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }

    private const val NOTE_PREFIX = "note-home-"
    private const val EXTRA_NOTE_ICON = "com.example.alivetasks.widget.EXTRA_NOTE_ICON"
}
