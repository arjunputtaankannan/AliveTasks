package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.data.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.example.alivetasks.R
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.ui.daythread.Accent
import com.example.alivetasks.ui.daythread.Caption
import com.example.alivetasks.ui.daythread.Heading
import com.example.alivetasks.ui.daythread.LibrarySearch
import com.example.alivetasks.ui.daythread.LibraryTabs
import com.example.alivetasks.ui.daythread.Ink
import com.example.alivetasks.ui.daythread.ManropeFamily
import com.example.alivetasks.ui.daythread.Paper
import com.example.alivetasks.ui.daythread.ThemedBackButton
import com.example.alivetasks.ui.daythread.Tile
import com.example.alivetasks.ui.daythread.EmojiIcon
import com.example.alivetasks.ui.daythread.savedHabitVector
import com.example.alivetasks.ui.icons.ProjectIcons
import com.example.alivetasks.ui.daythread.ThreadFullscreenOverlay
import com.example.alivetasks.widget.HomeScreenShortcuts.Capture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class PinItemShortcutActivity : PinnedItemPickerActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.action != Intent.ACTION_CREATE_SHORTCUT && intent.action != AppWidgetManager.ACTION_APPWIDGET_CONFIGURE) {
            finish()
            return
        }
        setContent {
            WidgetPickerTheme(settingsRepository) { Picker() }
        }
    }

    override fun selectItem(type: Capture, item: Entry, bitmap: android.graphics.Bitmap?, emoji: String?) {
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE) {
            val target = HomeScreenShortcuts.widgetIntent(this, HomeScreenShortcuts.ACTION_OPEN_ITEM)
                .putExtra(HomeScreenShortcuts.EXTRA_ITEM_TYPE, type.name)
                .putExtra(HomeScreenShortcuts.EXTRA_ITEM_ID, item.id)
            GlassShortcutWidget.configure(this, target, type, item.title, bitmap, emoji)
            return
        }
        setResult(RESULT_OK, HomeScreenShortcuts.createItemResult(this, type, item.id, item.title, bitmap, emoji))
        finish()
    }
}

abstract class PinnedItemPickerActivity : ComponentActivity() {
    data class Entry(
        val id: String, val title: String, val context: String? = null,
        val icon: String? = null, val emoji: String? = null
    )

    internal abstract fun selectItem(type: Capture, item: Entry, bitmap: android.graphics.Bitmap?, emoji: String?)
    protected open val includeNotesFeed = false

    @Composable
    protected fun Picker(appearanceOptions: (@Composable () -> Unit)? = null) {
        val dailyRitualsEnabled = SettingsRepository.dailyRitualsEnabled(this)
        val availableTypes = remember(dailyRitualsEnabled) { Capture.entries.filter { dailyRitualsEnabled || it != Capture.HABIT } }
        var savedType by rememberSaveable { mutableStateOf(Capture.NOTE) }
        val type = savedType.takeIf { it in availableTypes } ?: Capture.NOTE
        var query by rememberSaveable { mutableStateOf("") }
        var retry by remember { mutableIntStateOf(0) }
        var entries by remember(type) { mutableStateOf<List<Entry>?>(null) }
        var loadError by remember(type) { mutableStateOf(false) }
        var pinError by remember { mutableStateOf(false) }
        var pinning by remember { mutableStateOf(false) }
        LaunchedEffect(type, retry) {
            loadError = false
            try {
                entries = withContext(Dispatchers.IO) { load(type) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                loadError = true
            }
        }
        val results = remember(entries, query) {
            val term = query.trim()
            entries.orEmpty().filter { it.title.contains(term, true) || it.context?.contains(term, true) == true }
        }
        ThreadFullscreenOverlay {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                    .padding(horizontal = 26.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WidgetSetupHeading(getString(if (includeNotesFeed) R.string.widget_pinned_item else R.string.widget_pin_item), ::finish)
                if (WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
                    appearanceOptions?.invoke()
                }
                LibraryTabs(availableTypes.map { it.type }, type.type) { label ->
                    val option = availableTypes.first { it.type == label }
                    if (!pinning && type != option) {
                        query = ""
                        pinError = false
                        savedType = option
                    }
                }
                LibrarySearch(query, { if (!pinning) query = it }, "Search ${type.type.lowercase()} titles",
                    Modifier.fillMaxWidth())
                Column(Modifier.weight(1f)) {
                if (pinError) Text("Couldnâ€™t create a shortcut. Try choosing the item again.", color = MaterialTheme.colorScheme.error)
                when {
                    loadError -> {
                        Text("Couldnâ€™t load saved items.")
                        TextButton(onClick = { retry++ }) { Text("Retry") }
                    }
                    entries == null -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                    results.isEmpty() -> Text(if (query.isBlank()) "No saved items in this section." else "No matches. Try another search.")
                    else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)) {
                        items(results, key = { it.id }) { item ->
                            val vector = item.icon?.let { name ->
                                when (type) {
                                    Capture.PROJECT -> ProjectIcons.getIcon(name)
                                    Capture.HABIT -> savedHabitVector(name)
                                    else -> null
                                }
                            }
                            val painter = vector?.let { rememberVectorPainter(it) }
                            val density = LocalDensity.current
                            val layoutDirection = LocalLayoutDirection.current
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(RoundedCornerShape(14.dp))
                                    .background(Tile).clickable(enabled = !pinning) {
                                    val selectedType = type
                                    pinning = true
                                    try {
                                        val bitmap = painter?.takeUnless { includeNotesFeed }?.let {
                                            val size = Size(92f, 92f)
                                            val image = ImageBitmap(size.width.toInt(), size.height.toInt())
                                            CanvasDrawScope().draw(density, layoutDirection, Canvas(image), size) {
                                                with(it) { draw(size, colorFilter = ColorFilter.tint(Color(0xffb9caff))) }
                                            }
                                            image.asAndroidBitmap()
                                        }
                                        val emoji = item.emoji ?: item.icon.takeIf { selectedType == Capture.HABIT && painter == null }
                                        selectItem(selectedType, item, bitmap, emoji)
                                    } catch (error: Exception) {
                                        android.util.Log.w("PinItemShortcut", "Could not create launcher shortcut", error)
                                        pinError = true
                                        pinning = false
                                    }
                                }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val tint = Accent
                                Box(Modifier.size(31.dp), contentAlignment = Alignment.Center) {
                                    when {
                                        item.emoji != null -> EmojiIcon(item.emoji, tint, size = 26.dp)
                                        item.icon != null && type == Capture.HABIT && painter == null -> EmojiIcon(item.icon, tint, size = 26.dp)
                                        painter != null -> Icon(painter, null, Modifier.size(26.dp), tint = tint)
                                        else -> Icon(painterResource(type.itemIcon), null, Modifier.size(23.dp), tint = tint)
                                    }
                                }
                                Column {
                                    Text(item.title, color = Ink, fontFamily = ManropeFamily, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    item.context?.let { Caption(it) }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    private suspend fun load(type: Capture): List<Entry> {
        val db = AppDatabase.getDatabase(applicationContext)
        return when (type) {
            Capture.NOTE -> db.noteDao().getAllNotesWithRelatedNamesDirect().map {
                val note = it.note
                val title = if (note.isEncrypted) getString(R.string.widget_locked_note)
                    else note.title.ifBlank { getString(R.string.widget_untitled_note) }
                Entry(note.id, title, if (note.isEncrypted) null else it.projectName, emoji = note.emoji.takeUnless { note.isEncrypted })
            }
            Capture.TASK -> db.taskDao().getAllTasksWithRelatedNamesDirect().filter { it.task.deletedAt == null }
                .map { Entry(it.task.id, it.task.taskName, it.projectName, emoji = it.task.emoji) }
            Capture.PROJECT -> db.projectDao().getAllProjectsDirect().filter { it.deletedAt == null }
                .map { project ->
                    val icon = ProjectIcons.ALL.firstOrNull { it.id.equals(project.iconName, ignoreCase = true) }
                    Entry(project.id, project.name, icon = icon?.id.takeIf { project.emoji == null }, emoji = project.emoji)
                }
            Capture.HABIT -> db.habitDao().getAllHabitsDirect()
                .map { Entry(it.id, it.name, icon = it.emoji?.takeIf(String::isNotBlank)) }
        }
    }
}



@Composable
internal fun WidgetSetupHeading(title: String, back: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemedBackButton("← BACK", back)
        Heading(title)
    }
}
