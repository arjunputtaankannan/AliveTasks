package com.example.alivetasks.ui.common

import com.example.alivetasks.ui.navigation.PageTitleTopPadding
import com.example.alivetasks.ui.navigation.PageControlsHeight
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import java.util.Locale

private val captureColors = listOf(
    "Blue" to "#5266C8", "Teal" to "#247E70", "Green" to "#51783E",
    "Amber" to "#A36B14", "Terracotta" to "#A64D3F", "Plum" to "#7B6C9B",
    "Red" to "#DC3037", "Orange" to "#F47719", "Yellow" to "#FFCA28", "Lime" to "#91C83E",
    "Sky" to "#57B8FF", "Purple" to "#8A46CC", "Pink" to "#EF689C", "Navy" to "#172A44",
    "Gray" to "#80858D", "Black" to "#151618", "White" to "#FFFFFF"
)

internal fun Color.rgbHex(): String = String.format(Locale.ROOT, "#%06X", toArgb() and 0xffffff)

internal fun recordAccent(hex: String?): Color? = hex?.let {
    runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
}

internal fun readableAccent(color: Color, surface: Color, ink: Color): Color {
    val background = surface.luminance()
    return (0..10).asSequence().map { lerp(color, ink, it / 10f) }.firstOrNull {
        val luminance = it.luminance()
        (maxOf(luminance, background) + .05f) / (minOf(luminance, background) + .05f) >= 4.5f
    } ?: ink
}

@Composable
internal fun RecordIcon(
    emoji: String?, icon: androidx.compose.ui.graphics.vector.ImageVector?, colorHex: String?,
    size: androidx.compose.ui.unit.Dp = 22.dp,
    tint: Color = Ink
) {
    if (!emoji.isNullOrBlank()) {
        EmojiIcon(emoji, tint, size = size)
    } else if (icon != null) {
        val color = recordAccent(colorHex)
        val glyph = if (color == null) icon else when (icon) {
            ModernIcons.Project -> ModernIcons.ProjectFilled
            ModernIcons.ProjectTemplate -> ModernIcons.FolderFilled
            ModernIcons.RoundedNote -> ModernIcons.NoteFilled
            ModernIcons.NoteTemplate -> ModernIcons.NoteTemplateFilled
            else -> icon
        }
        Icon(glyph, null, tint = color?.let { readableAccent(it, Tile, Ink) } ?: tint,
            modifier = Modifier.size(size))
    }
}

@Composable
internal fun CaptureColorPicker(fieldLabel: String, selected: String?, enabled: Boolean,
    emptyLabel: String = "No color", palette: List<Pair<String, String>> = captureColors,
    onDismiss: () -> Unit = {}, onSelect: (String?) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val label = palette.firstOrNull { it.second.equals(selected, ignoreCase = true) }?.first
        ?: if (selected == null) emptyLabel else "Custom color"
    HapticIconButton(enabled = enabled, onClick = { expanded = true }) {
        val color = recordAccent(selected)
        if (color == null) Icon(ModernIcons.Palette, "$fieldLabel, $label", tint = Muted, modifier = Modifier.size(22.dp))
        else ColorSwatch(color, Modifier.semantics { contentDescription = "$fieldLabel, $label" })
    }
    if (expanded) ColorPickerPage(fieldLabel, selected, emptyLabel, palette, dismiss = {
        expanded = false
        onDismiss()
    }) {
        onSelect(it)
        expanded = false
        onDismiss()
    }
}

private data class ColorChoice(val name: String, val hex: String?, val custom: Boolean = false)

@Composable
private fun ColorPickerPage(
    title: String, selected: String?, emptyLabel: String, palette: List<Pair<String, String>>,
    dismiss: () -> Unit, choose: (String?) -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("color_picker", 0) }
    var grid by remember { mutableStateOf(preferences.getBoolean("grid", true)) }
    var editingCustom by rememberSaveable { mutableStateOf(false) }
    val choices = remember(palette, selected, emptyLabel) {
        val customHex = selected?.takeUnless { hex -> palette.any { it.second.equals(hex, true) } }
        listOf(ColorChoice(emptyLabel, null), ColorChoice("Custom color", customHex, custom = true)) +
            palette.map { (name, hex) -> ColorChoice(name, hex) }
    }
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val dark = LocalDarkAppearance.current
        LaunchedEffect(view, dark) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
        ThreadFullscreenOverlay(popup = true) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(PageTitleTopPadding)) {
                    Row(Modifier.fillMaxWidth().heightIn(min = PageControlsHeight),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        ThemedBackButton("← BACK", dismiss)
                        ThreadGlassPanel(HomeControlRadius) {
                            ThreadIconCompact(
                                if (grid) "Switch to list view" else "Switch to grid view",
                                if (grid) ModernIcons.ListView else ModernIcons.GridView
                            ) {
                                grid = !grid
                                preferences.edit().putBoolean("grid", grid).apply()
                            }
                        }
                    }
                    DayThreadHeading(title)
                }
                if (grid) LazyVerticalGrid(GridCells.Adaptive(88.dp), Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)) {
                    gridItems(choices, key = { it.name }) { option ->
                        ColorGridTile(option, option.isSelected(selected)) {
                            if (option.custom) editingCustom = true else choose(option.hex)
                        }
                    }
                } else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)) {
                    listItems(choices, key = { it.name }) { option ->
                        CaptureChoiceRow(option.name, option.hex, option.isSelected(selected), ModernIcons.Palette,
                            opensScreen = option.custom, leading = { ColorChoicePreview(option) }) {
                            if (option.custom) editingCustom = true else choose(option.hex)
                        }
                    }
                }
            }
        }
        if (editingCustom) CustomColorDialog(selected, dismiss = { editingCustom = false }, choose = choose)
    }
}

private fun ColorChoice.isSelected(selected: String?): Boolean =
    if (custom && hex == null) false else hex.equals(selected, ignoreCase = true)

@Composable
private fun ColorChoicePreview(option: ColorChoice) {
    val color = recordAccent(option.hex)
    if (color != null) ColorSwatch(color)
    else Icon(if (option.custom) ModernIcons.Palette else ModernIcons.CircledClose, null,
        tint = Muted, modifier = Modifier.size(22.dp))
}

@Composable
private fun ColorSwatch(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(22.dp).background(color, CircleShape).border(1.dp, Muted, CircleShape))
}

@Composable
private fun ColorGridTile(option: ColorChoice, selected: Boolean, choose: () -> Unit) {
    val haptic = rememberAppHapticFeedback()
    val shape = RoundedCornerShape(14.dp)
    val color = recordAccent(option.hex)
    val selectionBorder = if (selected) Modifier.border(2.dp, PrimaryControlTint, shape) else Modifier
    ThreadGlassPanel(14.dp, Modifier.fillMaxWidth().clip(shape)
        .selectable(selected, role = Role.Button, onClick = { haptic(); choose() })
        .then(selectionBorder)) {
        Column(Modifier.fillMaxWidth().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val swatchShape = RoundedCornerShape(9.dp)
            Box(Modifier.fillMaxWidth().height(44.dp).background(color ?: Paper, swatchShape)
                .border(1.dp, FBorder, swatchShape), contentAlignment = Alignment.Center) {
                if (color == null) ColorChoicePreview(option)
            }
            Caption(option.name)
        }
    }
}

@Composable
private fun ColorPickerToggle(options: List<String>, selected: String, choose: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        options.forEach { option ->
            val active = option == selected
            val shape = RoundedCornerShape(HomeControlRadius)
            val haptic = rememberAppHapticFeedback()
            Box(Modifier.heightIn(min = 48.dp).clip(shape).background(if (active) ActionFill else Tile)
                .selectable(active, role = Role.Tab, onClick = { haptic(); choose(option) })
                .padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                Text(option, color = if (active) ActionLabel else Ink, fontFamily = PrimaryFontFamily)
            }
        }
    }
}

private val rgbHexPattern = Regex("#?[0-9a-fA-F]{6}")

@Composable
private fun CustomColorDialog(initial: String?, dismiss: () -> Unit, choose: (String?) -> Unit) {
    val initialColor = remember(initial) { recordAccent(initial) ?: Color(0xff5266c8) }
    val hsv = remember(initialColor) { FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor.toArgb(), it) } }
    var hue by rememberSaveable { mutableFloatStateOf(hsv[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(hsv[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(hsv[2]) }
    var mode by rememberSaveable { mutableStateOf("HEX") }
    var hex by rememberSaveable { mutableStateOf(initialColor.rgbHex()) }
    var red by rememberSaveable { mutableStateOf(android.graphics.Color.red(initialColor.toArgb()).toString()) }
    var green by rememberSaveable { mutableStateOf(android.graphics.Color.green(initialColor.toArgb()).toString()) }
    var blue by rememberSaveable { mutableStateOf(android.graphics.Color.blue(initialColor.toArgb()).toString()) }
    val color = Color.hsv(hue, saturation, brightness)
    val validHex = hex.trim().takeIf(rgbHexPattern::matches)?.let { recordAccent("#" + it.removePrefix("#")) }
    val validRgb = parseRgb(red, green, blue)
    val exactColor = if (mode == "HEX") validHex else validRgb
    fun readColor(input: Color) {
        val values = FloatArray(3)
        android.graphics.Color.colorToHSV(input.toArgb(), values)
        if (values[1] > 0f) hue = values[0]
        saturation = values[1]
        brightness = values[2]
    }
    fun writeFields(input: Color) {
        val argb = input.toArgb()
        hex = input.rgbHex()
        red = android.graphics.Color.red(argb).toString()
        green = android.graphics.Color.green(argb).toString()
        blue = android.graphics.Color.blue(argb).toString()
    }
    ThreadAlertDialog(onDismissRequest = dismiss,
        title = { Text("Custom color") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val pick by rememberUpdatedState<(Float, Float) -> Unit> { x, y ->
                    saturation = x
                    brightness = 1f - y
                    writeFields(Color.hsv(hue, saturation, brightness))
                }
                Canvas(Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp))
                    .semantics { contentDescription = "Saturation and brightness palette" }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            fun update(position: Offset) = pick(
                                (position.x / size.width).coerceIn(0f, 1f),
                                (position.y / size.height).coerceIn(0f, 1f))
                            update(down.position)
                            down.consume()
                            while (true) {
                                val movement = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                update(movement.position)
                                movement.consume()
                                if (!movement.pressed) break
                            }
                        }
                    }) {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val radius = 7.dp.toPx()
                    val point = Offset((saturation * size.width).coerceIn(radius, size.width - radius),
                        ((1f - brightness) * size.height).coerceIn(radius, size.height - radius))
                    drawCircle(Color.Black, radius, point, style = Stroke(3.dp.toPx()))
                    drawCircle(Color.White, radius, point, style = Stroke(1.5.dp.toPx()))
                }
                Slider(hue, onValueChange = {
                    hue = it
                    writeFields(Color.hsv(hue, saturation, brightness))
                }, modifier = Modifier.semantics { contentDescription = "Hue" }, valueRange = 0f..359.99f,
                    colors = SliderDefaults.colors(thumbColor = Color.hsv(hue, 1f, 1f)))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    ColorPickerToggle(listOf("HEX", "RGB"), mode) {
                        if (mode != it) {
                            writeFields(exactColor ?: color)
                            mode = it
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ColorSwatch(exactColor ?: color)
                        Caption((exactColor ?: color).rgbHex())
                    }
                }
                if (mode == "HEX") OutlinedTextField(hex, {
                    hex = it.take(7)
                    val input = hex.trim()
                    if (rgbHexPattern.matches(input)) recordAccent("#" + input.removePrefix("#"))?.let(::readColor)
                }, Modifier.fillMaxWidth(),
                    label = { Text("Hex") }, singleLine = true, isError = validHex == null,
                    supportingText = { Text("Use six hex digits, for example #5266C8") })
                else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RgbField("Red", red, Modifier.weight(1f)) { red = it; parseRgb(red, green, blue)?.let(::readColor) }
                        RgbField("Green", green, Modifier.weight(1f)) { green = it; parseRgb(red, green, blue)?.let(::readColor) }
                        RgbField("Blue", blue, Modifier.weight(1f)) { blue = it; parseRgb(red, green, blue)?.let(::readColor) }
                    }
                    BodyCaption("Enter a value from 0 to 255 for each channel")
                }
            }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } },
        confirmButton = { HapticTextButton(enabled = exactColor != null,
            onClick = { exactColor?.let { choose(it.rgbHex()) } }) { Text("Use color") } })
}

private fun parseRgb(red: String, green: String, blue: String): Color? {
    val channels = listOf(red, green, blue).map { it.toIntOrNull()?.takeIf { value -> value in 0..255 } ?: return null }
    return Color(android.graphics.Color.rgb(channels[0], channels[1], channels[2]))
}

@Composable
private fun RgbField(label: String, value: String, modifier: Modifier, change: (String) -> Unit) {
    OutlinedTextField(value, { change(it.filter(Char::isDigit).take(3)) }, modifier,
        label = { Text(label) }, singleLine = true, isError = value.toIntOrNull()?.let { it !in 0..255 } ?: true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}
