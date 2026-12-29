package com.example.alivetasks.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.DeviceFontFamilyName
import com.example.alivetasks.R
import com.example.alivetasks.ui.common.LocalHomeGlass
import com.example.alivetasks.ui.common.readableAccent
import java.io.File
import java.io.IOException
import java.util.UUID

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun deviceFontFamily(name: String): FontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.Bold).map { weight ->
        Font(DeviceFontFamilyName(name), weight = weight)
    }
)

internal enum class AppFont(val label: String, val family: FontFamily) {
    MANROPE("Manrope", FontFamily((2..8).map { Font(R.font.manrope_variable, FontWeight(it * 100)) })),
    IBM_PLEX_MONO("IBM Plex Mono", FontFamily(Font(R.font.ibm_plex_mono_regular))),
    SYSTEM("System sans-serif", FontFamily.SansSerif),
    SERIF("System serif", FontFamily.Serif),
    MONOSPACE("System monospace", FontFamily.Monospace),
    CONDENSED("System condensed", deviceFontFamily("sans-serif-condensed")),
    LIGHT_SANS("System light sans", deviceFontFamily("sans-serif-light")),
    SERIF_MONO("System serif mono", deviceFontFamily("serif-monospace"))
}

internal enum class AppAppearanceSlot(val key: String, val label: String, val defaultFont: AppFont) {
    PRIMARY("primary", "Primary", AppFont.MANROPE),
    SECONDARY("secondary", "Secondary", AppFont.IBM_PLEX_MONO);

    val fontKey get() = "app_font_$key"
    val colorKey get() = "app_color_$key"
}

private fun Context.appearancePreferences() = getSharedPreferences("alive_tasks_prefs", Context.MODE_PRIVATE)

private fun Context.fontFile(value: String): File? {
    val id = value.removePrefix("file:")
    if (id == value || runCatching { UUID.fromString(id).toString() }.getOrNull() != id) return null
    return File(File(filesDir, "appearance-fonts"), id)
}

internal data class AppAppearance(
    val primaryFont: String = AppFont.MANROPE.name,
    val secondaryFont: String = AppFont.IBM_PLEX_MONO.name,
    val primaryHex: String? = null,
    val secondaryHex: String? = null
) {
    fun font(slot: AppAppearanceSlot) = if (slot == AppAppearanceSlot.PRIMARY) primaryFont else secondaryFont
    fun hex(slot: AppAppearanceSlot) = if (slot == AppAppearanceSlot.PRIMARY) primaryHex else secondaryHex
    val primaryColor get() = parseAppearanceColor(primaryHex)
    val secondaryColor get() = parseAppearanceColor(secondaryHex)
}

private fun parseAppearanceColor(hex: String?): Color? =
    hex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }

internal val LocalAppAppearance = staticCompositionLocalOf { AppAppearance() }
internal val LocalPrimaryFontFamily = staticCompositionLocalOf { AppFont.MANROPE.family }
internal val LocalSecondaryFontFamily = staticCompositionLocalOf { AppFont.IBM_PLEX_MONO.family }

internal fun onAppColor(color: Color): Color =
    if (color.luminance() > .179f) Color.Black else Color.White

@Composable
internal fun ColorScheme.withAppearanceColors(): ColorScheme {
    val appearance = LocalAppAppearance.current
    val adjustContrast = LocalDarkAppearance.current || LocalHomeGlass.current
    val customPrimary = appearance.primaryColor?.let { if (adjustContrast) readableAccent(it, surface) else it }
    val customSecondary = appearance.secondaryColor?.let { if (adjustContrast) readableAccent(it, surface) else it }
    val primaryTone = customPrimary?.copy(alpha = .14f)?.compositeOver(surface)
    val secondaryTone = customSecondary?.copy(alpha = .14f)?.compositeOver(surface)
    return copy(
        primary = customPrimary ?: primary,
        onPrimary = customPrimary?.let(::onAppColor) ?: onPrimary,
        primaryContainer = primaryTone ?: primaryContainer,
        onPrimaryContainer = if (primaryTone != null && customPrimary != null) readableAccent(customPrimary, primaryTone)
            else onPrimaryContainer,
        secondary = customSecondary ?: secondary,
        onSecondary = customSecondary?.let(::onAppColor) ?: onSecondary,
        secondaryContainer = secondaryTone ?: secondaryContainer,
        onSecondaryContainer = if (secondaryTone != null && customSecondary != null) readableAccent(customSecondary, secondaryTone)
            else onSecondaryContainer
    )
}

@Composable
internal fun AppAppearanceProvider(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val preferences = remember(context) { context.appearancePreferences() }
    val primary = AppAppearanceSlot.PRIMARY
    val secondary = AppAppearanceSlot.SECONDARY
    fun read() = AppAppearance(
        preferences.getString(primary.fontKey, null) ?: primary.defaultFont.name,
        preferences.getString(secondary.fontKey, null) ?: secondary.defaultFont.name,
        preferences.getString(primary.colorKey, null), preferences.getString(secondary.colorKey, null)
    )
    var appearance by remember(preferences) { mutableStateOf(read()) }
    DisposableEffect(preferences) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key in setOf(primary.fontKey, secondary.fontKey, primary.colorKey, secondary.colorKey)) {
                appearance = read()
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        appearance = read()
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val primaryFamily = remember(context, appearance.primaryFont) { context.resolveFont(appearance.primaryFont, primary) }
    val secondaryFamily = remember(context, appearance.secondaryFont) { context.resolveFont(appearance.secondaryFont, secondary) }
    CompositionLocalProvider(
        LocalAppAppearance provides appearance,
        LocalPrimaryFontFamily provides primaryFamily,
        LocalSecondaryFontFamily provides secondaryFamily,
        content = content
    )
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun Context.resolveFont(value: String, slot: AppAppearanceSlot): FontFamily =
    AppFont.entries.firstOrNull { it.name == value }?.family
        ?: fontFile(value)?.takeIf { it.isFile }?.let { runCatching { FontFamily(Font(it)) }.getOrNull() }
        ?: slot.defaultFont.family

internal fun Context.setAppColor(slot: AppAppearanceSlot, hex: String?) {
    appearancePreferences().edit().putString(slot.colorKey, hex).apply()
}

internal fun Context.setAppFont(slot: AppAppearanceSlot, font: AppFont) {
    saveFontChoice(slot, font.name)
}

private fun Context.saveFontChoice(slot: AppAppearanceSlot, value: String) {
    val preferences = appearancePreferences()
    val oldValue = preferences.getString(slot.fontKey, null)
    check(preferences.edit().putString(slot.fontKey, value).commit())
    if (oldValue != value) oldValue?.let { fontFile(it)?.delete() }
}

// Copy the font into app storage so it still works if the original document is moved.
internal fun Context.importAppFont(slot: AppAppearanceSlot, uri: Uri) {
    val value = "file:${UUID.randomUUID()}"
    val file = checkNotNull(fontFile(value))
    check(file.parentFile?.let { it.isDirectory || it.mkdirs() } == true)
    try {
        val source = contentResolver.openInputStream(uri) ?: throw IOException("Could not read font")
        source.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(8192)
                var size = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    size += count
                    if (size > 20 * 1024 * 1024) throw IOException("Font is too large")
                    output.write(buffer, 0, count)
                }
            }
        }
        Typeface.createFromFile(file)
        saveFontChoice(slot, value)
    } catch (failure: Exception) {
        file.delete()
        throw failure
    }
}
