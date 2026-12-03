package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.data.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.example.alivetasks.R
import com.example.alivetasks.ui.daythread.Accent
import com.example.alivetasks.ui.daythread.Caption
import com.example.alivetasks.ui.daythread.CaptureSave
import com.example.alivetasks.ui.daythread.Ink
import com.example.alivetasks.ui.daythread.Paper
import com.example.alivetasks.ui.daythread.Tile
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.widget.HomeScreenShortcuts.Capture

@AndroidEntryPoint
class NoteWidgetConfigureActivity : PinnedItemPickerActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var appearance by mutableStateOf(PinnedWidgetAppearance.DARK)
    private var glassPosition by mutableFloatStateOf(PinnedWidgetAppearance.DEFAULT_GLASS_POSITION)

    private var taskList = false

    override val includeNotesFeed = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)

        appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)?.provider
        taskList = provider in TaskWidgetProvider.components(this)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || (!taskList && provider !in NoteWidgetProvider.components(this))) {
            finish()
            return
        }

        val originalAppearance = PinnedWidgetAppearance.read(this, appWidgetId)
        val prefs = getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE)
        val hasContent = prefs.contains(NoteWidgetItemFactory.PREF_SELECTED_NOTE_ID + appWidgetId)
        val initialAppearance = savedInstanceState?.getString(STATE_APPEARANCE)
        appearance = PinnedWidgetAppearance.fromStoredName(initialAppearance) ?: originalAppearance
        val originalPosition = PinnedWidgetAppearance.readGlassPosition(this, appWidgetId, originalAppearance)
        glassPosition = savedInstanceState?.getFloat(STATE_GLASS_POSITION, originalPosition) ?: originalPosition
        setContent {
            val theme by settingsRepository.themePreferenceFlow.collectAsStateWithLifecycle()
            AliveTasksTheme(themePreferenceString = theme) {
                val controls: @Composable () -> Unit = {
                    AppearancePicker(
                        taskList = taskList,
                        selected = appearance.atGlassPosition(glassPosition),
                        glassPosition = glassPosition,
                        onSelect = { appearance = it },
                        onGlassPositionChange = { glassPosition = it },
                    )
                    val styleChanged = appearance != originalAppearance ||
                        (appearance.isGlass && glassPosition != originalPosition)
                    if (taskList || (hasContent && styleChanged)) {
                        CaptureSave(true, "Apply appearance") { saveWidget() }
                    }
                }
                if (taskList) {
                    Surface(Modifier.fillMaxSize(), color = Paper) {
                        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            WidgetSetupHeading("Tasks list", ::finish)
                            controls()
                        }
                    }
                } else Picker { controls() }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_APPEARANCE, appearance.name)
        outState.putFloat(STATE_GLASS_POSITION, glassPosition)
    }

    internal override fun selectItem(type: Capture, item: Entry, bitmap: Bitmap?, emoji: String?) {
        saveWidget(type, item.id)
    }

    @Suppress("DEPRECATION")
    private fun saveWidget(type: Capture? = null, itemId: String? = null) {
        val prefs = getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString(PinnedWidgetAppearance.PREF_KEY + appWidgetId, appearance.atGlassPosition(glassPosition).name)
            putFloat(PinnedWidgetAppearance.GLASS_POSITION_KEY + appWidgetId, glassPosition)
            if (type != null && itemId != null) {
                putString(NoteWidgetItemFactory.PREF_SELECTED_NOTE_ID + appWidgetId, itemId)
                putString(NoteWidgetItemFactory.PREF_TYPE + appWidgetId, type.name)
            }
        }.apply()

        val manager = AppWidgetManager.getInstance(this)
        if (taskList) {
            TaskWidgetProvider().onUpdate(this, manager, intArrayOf(appWidgetId))
            manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_list)
        } else {
            NoteWidgetProvider.updateAppWidgetView(this, manager, appWidgetId)
            manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_note_list_view)
        }
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        finish()
    }

    private companion object {
        const val STATE_APPEARANCE = "appearance"
        const val STATE_GLASS_POSITION = "glass_position"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearancePicker(
    taskList: Boolean,
    selected: PinnedWidgetAppearance,
    glassPosition: Float,
    onSelect: (PinnedWidgetAppearance) -> Unit,
    onGlassPositionChange: (Float) -> Unit,
) {
    val whiteShade = selected == PinnedWidgetAppearance.WHITE_GLASS
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Caption("APPEARANCE")
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 220.dp && LocalConfiguration.current.screenHeightDp >= 480) {
                Box(
                    Modifier.fillMaxWidth().height(104.dp).background(
                        Brush.linearGradient(listOf(Color(0xff40315d), Color(0xff2b7c86), Color(0xffd69460), Color(0xff8f4571))),
                        RoundedCornerShape(22.dp)
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(178.dp).height(82.dp)) {
                        if (selected.isGlass) {
                            val surface = remember(glassPosition, whiteShade) { glassSurface(178, 82, glassPosition, whiteShade) }
                            androidx.compose.foundation.Image(surface.asImageBitmap(), null, Modifier.matchParentSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.FillBounds)
                        } else {
                            AndroidView(factory = { View(it) }, update = { it.setBackgroundResource(selected.background) },
                                modifier = Modifier.matchParentSize())
                        }
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(painterResource(if (taskList) R.drawable.ic_widget_task_badge else R.drawable.ic_widget_note_badge), null, Modifier.size(13.dp), tint = Color(selected.accent))
                                Text(if (taskList) "Tasks" else "Note", style = MaterialTheme.typography.labelSmall, color = Color(selected.accent))
                            }
                            Text(if (taskList) "Today" else "Weekend plans", style = MaterialTheme.typography.titleSmall, color = Color(selected.title))
                            Text(if (taskList) "Pick up groceries" else "Bookshop and lunch", style = MaterialTheme.typography.bodySmall, color = Color(selected.detail))
                        }
                    }
                }
            }
        }
        val chipColors = FilterChipDefaults.filterChipColors(
            containerColor = Tile,
            labelColor = Ink,
            selectedContainerColor = Accent.copy(alpha = 0.17f),
            selectedLabelColor = Accent,
        )
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PinnedWidgetAppearance.baseStyles.forEach { option ->
                FilterChip(selected == option, { onSelect(option) }, label = { Text(option.label) }, colors = chipColors)
            }
            FilterChip(selected.isGlass && !whiteShade, { onSelect(PinnedWidgetAppearance.GLASS_NATURAL) }, label = { Text("Glass") }, colors = chipColors)
            FilterChip(whiteShade, { onSelect(PinnedWidgetAppearance.WHITE_GLASS) }, label = { Text("White glass") }, colors = chipColors)
        }
        if (selected.isGlass) {
            val finishes = PinnedWidgetAppearance.glassStyles
            Column {
                Slider(
                    value = glassPosition,
                    colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent, inactiveTrackColor = Tile),
                    onValueChange = onGlassPositionChange,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Glass finish" },
                    valueRange = 0f..finishes.lastIndex.toFloat(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (index in finishes.indices) {
                        val finish = finishes[index]
                        TextButton(
                            onClick = { onGlassPositionChange(index.toFloat()) },
                            contentPadding = PaddingValues(horizontal = 6.dp),
                        ) {
                            Text(finish.label, color = Ink, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
