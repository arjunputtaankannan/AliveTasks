package com.example.alivetasks.ui.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.BodyCaption
import com.example.alivetasks.ui.common.CaptureColorPicker
import com.example.alivetasks.ui.common.SettingsItemRow
import com.example.alivetasks.ui.common.SettingsSection
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.AppAppearanceSlot
import com.example.alivetasks.ui.theme.AppFont
import com.example.alivetasks.ui.theme.LocalAppAppearance
import com.example.alivetasks.ui.theme.importAppFont
import com.example.alivetasks.ui.theme.setAppColor
import com.example.alivetasks.ui.theme.setAppFont
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AppAppearanceSettings() {
    val context = LocalContext.current.applicationContext
    val appearance = LocalAppAppearance.current
    SettingsSection("App fonts") {
        AppAppearanceSlot.entries.forEach { slot ->
            AppFontSetting(slot, appearance.font(slot))
        }
    }
    SettingsSection("App colors") {
        AppAppearanceSlot.entries.forEach { slot ->
            val title = "${slot.label} color"
            SettingsItemRow(title, ModernIcons.Palette,
                description = if (slot == AppAppearanceSlot.PRIMARY) "Main buttons and selected controls."
                    else "Links, icons, and other accents.") {
                CaptureColorPicker(title, appearance.hex(slot), enabled = true, emptyLabel = "Theme default") {
                    context.setAppColor(slot, it)
                }
            }
        }
    }
}

@Composable
private fun AppFontSetting(slot: AppAppearanceSlot, selected: String) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            error = null
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { context.importAppFont(slot, uri) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    error = "Couldn’t import the font. Try a valid TTF or OTF file under 20 MB."
                } finally {
                    busy = false
                }
            }
        }
    }
    val importLabel = "Import font file…"
    val currentLabel = AppFont.entries.firstOrNull { it.name == selected }?.label ?: "Imported font"
    SettingsChoices("${slot.label} font", ModernIcons.Description, AppFont.entries.map { it.label } + importLabel,
        if (busy) "Importing…" else currentLabel,
        optionFont = { label -> AppFont.entries.firstOrNull { it.label == label }?.family }) { choice ->
        if (!busy) {
            error = null
            if (choice == importLabel) {
                try {
                    picker.launch(arrayOf("font/*", "application/font-sfnt", "application/octet-stream",
                        "application/x-font-ttf", "application/x-font-opentype"))
                } catch (_: ActivityNotFoundException) {
                    error = "The file picker is unavailable on this device."
                }
            } else {
                AppFont.entries.firstOrNull { it.label == choice }?.let { font ->
                    busy = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { context.setAppFont(slot, font) }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            error = "Couldn’t save the font choice. Try again."
                        } finally {
                            busy = false
                        }
                    }
                }
            }
        }
    }
    error?.let { BodyCaption(it, Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
}
