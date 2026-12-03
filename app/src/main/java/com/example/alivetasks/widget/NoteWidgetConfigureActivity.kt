package com.example.alivetasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.example.alivetasks.R
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.widget.HomeScreenShortcuts.Capture

class NoteWidgetConfigureActivity : PinnedItemPickerActivity() {
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var appearance by mutableStateOf(PinnedWidgetAppearance.DARK)
    private var glassPosition by mutableFloatStateOf(PinnedWidgetAppearance.DEFAULT_GLASS_POSITION)

    override val includeNotesFeed = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)

        appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)?.provider
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || provider !in NoteWidgetProvider.components(this)) {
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
            AliveTasksTheme {
                Picker {
                    AppearancePicker(
                        selected = appearance.atGlassPosition(glassPosition),
                        glassPosition = glassPosition,
                        onSelect = { appearance = it },
                        onGlassPositionChange = { glassPosition = it },
                    )
                    val styleChanged = appearance != originalAppearance ||
                        (appearance.isGlass && glassPosition != originalPosition)
                    if (hasContent && styleChanged) {
                        TextButton(onClick = { saveWidget() }) { Text("Apply appearance") }
                    }
                }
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
        NoteWidgetProvider.updateAppWidgetView(this, manager, appWidgetId)
        manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_note_list_view)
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
    selected: PinnedWidgetAppearance,
    glassPosition: Float,
    onSelect: (PinnedWidgetAppearance) -> Unit,
    onGlassPositionChange: (Float) -> Unit,
) {
    val whiteShade = selected == PinnedWidgetAppearance.WHITE_GLASS
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Appearance", style = MaterialTheme.typography.titleSmall)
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
                                Icon(painterResource(R.drawable.ic_widget_note_badge), null, Modifier.size(13.dp), tint = Color(selected.accent))
                                Text("Note", style = MaterialTheme.typography.labelSmall, color = Color(selected.accent))
                            }
                            Text("Weekend plans", style = MaterialTheme.typography.titleSmall, color = Color(selected.title))
                            Text("Bookshop and lunch", style = MaterialTheme.typography.bodySmall, color = Color(selected.detail))
                        }
                    }
                }
            }
        }
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PinnedWidgetAppearance.baseStyles.forEach { option ->
                FilterChip(selected == option, { onSelect(option) }, label = { Text(option.label) })
            }
            FilterChip(selected.isGlass && !whiteShade, { onSelect(PinnedWidgetAppearance.GLASS_NATURAL) }, label = { Text("Glass") })
            FilterChip(whiteShade, { onSelect(PinnedWidgetAppearance.WHITE_GLASS) }, label = { Text("White glass") })
        }
        if (selected.isGlass) {
            val finishes = PinnedWidgetAppearance.glassStyles
            Column {
                Slider(
                    value = glassPosition,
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
                            Text(finish.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
