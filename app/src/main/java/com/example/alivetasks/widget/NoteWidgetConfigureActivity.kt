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
import androidx.compose.ui.platform.LocalContext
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
import com.example.alivetasks.ui.daythread.FPrimaryButton
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    private var setupReady by mutableStateOf(false)
    private var saving by mutableStateOf(false)

    override val includeNotesFeed = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)

        appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setContent {
            val theme by settingsRepository.themePreferenceFlow.collectAsStateWithLifecycle()
            AliveTasksTheme(themePreferenceString = theme) {
                if (!setupReady) {
                    Surface(Modifier.fillMaxSize(), color = Paper) {
                        Column(Modifier.safeDrawingPadding().padding(horizontal = 26.dp, vertical = 8.dp)) {
                            WidgetSetupHeading("Widget setup", ::finish)
                        }
                    }
                    return@AliveTasksTheme
                }
                val controls: @Composable () -> Unit = {
                    AppearancePicker(
                        taskList = taskList,
                        selected = appearance.atGlassPosition(glassPosition),
                        glassPosition = glassPosition,
                        onSelect = { appearance = it },
                        onGlassPositionChange = { glassPosition = it },
                    )
                }
                if (taskList) {
                    Surface(Modifier.fillMaxSize(), color = Paper) {
                        Column(Modifier.safeDrawingPadding().padding(horizontal = 26.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                WidgetSetupHeading("Tasks list", ::finish)
                                controls()
                                FPrimaryButton(if (saving) "Applying…" else "Apply appearance") { saveWidget() }
                            }
                        }
                    }
                } else {
                    Picker(appearanceOptions = controls)
                }
            }
        }
        lifecycleScope.launch {
            val setup = withContext(Dispatchers.IO) {
                val provider = AppWidgetManager.getInstance(applicationContext)
                    .getAppWidgetInfo(appWidgetId)?.provider
                val isTasks = provider in TaskWidgetProvider.components(applicationContext)
                if (!isTasks && provider !in NoteWidgetProvider.components(applicationContext)) {
                    return@withContext null
                }
                val savedAppearance = PinnedWidgetAppearance.read(applicationContext, appWidgetId, provider)
                val savedPosition = PinnedWidgetAppearance.readGlassPosition(applicationContext, appWidgetId, savedAppearance)
                Triple(isTasks, savedAppearance, savedPosition)
            }
            if (setup == null) {
                finish()
                return@launch
            }
            val (isTasks, savedAppearance, savedPosition) = setup
            taskList = isTasks
            appearance = PinnedWidgetAppearance.fromStoredName(savedInstanceState?.getString(STATE_APPEARANCE))
                ?: savedAppearance
            glassPosition = savedInstanceState?.getFloat(STATE_GLASS_POSITION, savedPosition) ?: savedPosition
            setupReady = true
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!setupReady) return
        outState.putString(STATE_APPEARANCE, appearance.name)
        outState.putFloat(STATE_GLASS_POSITION, glassPosition)
    }

    internal override fun selectItem(type: Capture, item: Entry, bitmap: Bitmap?, emoji: String?) {
        saveWidget(type, item.id)
    }

    @Suppress("DEPRECATION")
    private fun saveWidget(type: Capture? = null, itemId: String? = null) {
        if (saving) return
        saving = true
        val prefs = getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE)
        val alreadyConfigured = prefs.contains(PinnedWidgetAppearance.PREF_KEY + appWidgetId) ||
            prefs.contains(NoteWidgetItemFactory.PREF_SELECTED_NOTE_ID + appWidgetId)
        prefs.edit().apply {
            putString(PinnedWidgetAppearance.PREF_KEY + appWidgetId, appearance.atGlassPosition(glassPosition).name)
            putFloat(PinnedWidgetAppearance.GLASS_POSITION_KEY + appWidgetId, glassPosition)
            if (type != null && itemId != null) {
                putString(NoteWidgetItemFactory.PREF_SELECTED_NOTE_ID + appWidgetId, itemId)
                putString(NoteWidgetItemFactory.PREF_TYPE + appWidgetId, type.name)
            }
        }.apply()

        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val manager = AppWidgetManager.getInstance(this@NoteWidgetConfigureActivity)
                if (taskList) {
                    TaskWidgetProvider().onUpdate(applicationContext, manager, intArrayOf(appWidgetId))
                } else {
                    NoteWidgetProvider.updateAppWidgetView(applicationContext, manager, appWidgetId)
                    if (alreadyConfigured) manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_note_list_view)
                }
            }
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            finish()
        }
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
    val context = LocalContext.current
    val whiteShade = selected == PinnedWidgetAppearance.WHITE_GLASS
    var previewReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // Let the heading and controls draw before inflating or rendering the preview.
        withFrameNanos { }
        withFrameNanos { }
        previewReady = true
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Caption("APPEARANCE")
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 220.dp && LocalConfiguration.current.screenHeightDp >= 480) {
                val stageHeight = if (taskList) 208.dp else 104.dp
                if (!previewReady) {
                    Spacer(Modifier.fillMaxWidth().height(stageHeight))
                    return@BoxWithConstraints
                }
                Box(
                    Modifier.fillMaxWidth().height(stageHeight).background(
                        Brush.linearGradient(
                            listOf(Color(0xff40315d), Color(0xff2b7c86), Color(0xffd69460), Color(0xff8f4571))
                        ),
                        RoundedCornerShape(22.dp)
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    val previewWidth = (this@BoxWithConstraints.maxWidth.value * 0.78f).toInt()
                    val previewHeight = if (taskList) 146 else 82
                    Box(Modifier.width(previewWidth.dp).height(previewHeight.dp)) {
                        if (selected.isGlass) {
                            val surface = remember(previewWidth, previewHeight, glassPosition, whiteShade) {
                                glassSurface(context, previewWidth, previewHeight, glassPosition, whiteShade)
                            }
                            androidx.compose.foundation.Image(surface.asImageBitmap(), null, Modifier.matchParentSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.FillBounds)
                        } else {
                            AndroidView(factory = { View(it) }, update = { it.setBackgroundResource(selected.background) },
                                modifier = Modifier.matchParentSize())
                        }
                        if (taskList) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Today", color = Color(selected.detail), style = MaterialTheme.typography.labelSmall)
                                for (title in listOf("Pick up groceries", "Review client proposal", "Send project update")) {
                                    Row(verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AndroidView(
                                            factory = { View(it).apply { setBackgroundResource(R.drawable.ic_widget_checkbox_unchecked) } },
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(title, maxLines = 1, color = Color(selected.title),
                                            style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            AndroidView(
                                factory = { context ->
                                    android.view.LayoutInflater.from(context)
                                        .inflate(R.layout.widget_task_add_button, null)
                                },
                                update = { button ->
                                    button.findViewById<android.widget.ImageView>(R.id.widget_task_add_surface)
                                        .setImageResource(selected.taskAddBackground)
                                    button.findViewById<android.widget.ImageView>(R.id.widget_task_add_icon)
                                        .setColorFilter(selected.title)
                                },
                                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(28.dp),
                            )
                        } else {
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
