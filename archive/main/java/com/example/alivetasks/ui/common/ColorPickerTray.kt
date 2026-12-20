package com.example.alivetasks.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alivetasks.ui.screens.notes.NotesSheetShell
import com.example.alivetasks.ui.screens.notes.NotesTokens

data class ColorPickerOption(val label: String, val hex: String?, val color: Color?)

val AppColorPickerOptions = listOf(
    ColorPickerOption("Auto", null, null),
    ColorPickerOption("Mint", "#8FD3A6", Color(0xFF8FD3A6)),
    ColorPickerOption("Sky", "#7FB8E8", Color(0xFF7FB8E8)),
    ColorPickerOption("Lavender", "#B69CF0", Color(0xFFB69CF0)),
    ColorPickerOption("Sand", "#F2C063", Color(0xFFF2C063)),
    ColorPickerOption("Rose", "#FF6E8A", Color(0xFFFF6E8A)),
    ColorPickerOption("Slate", "#71717C", Color(0xFF71717C)),
    ColorPickerOption("Teal", "#6BCFC2", Color(0xFF6BCFC2))
)

/** Bottom tray shared by Notes and Projects for picking a standard or custom accent colour. */
@Composable
fun ColorPickerTray(
    title: String,
    subtitle: String,
    selectedHex: String?,
    previewTitle: String,
    previewBody: String,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var draftHex by remember(selectedHex) { mutableStateOf(selectedHex) }
    var customHex by remember(selectedHex) {
        mutableStateOf(selectedHex?.takeIf { value -> AppColorPickerOptions.none { it.hex.equals(value, true) } } ?: "")
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(NotesTokens.Scrim), contentAlignment = Alignment.BottomCenter) {
            NotesSheetShell(title, subtitle, onDismiss) {
                val previewTint = draftHex?.let {
                    runCatching { Color(android.graphics.Color.parseColor(it)).copy(alpha = .20f) }.getOrNull()
                } ?: NotesTokens.SurfaceRaised
                Surface(Modifier.fillMaxWidth(), color = previewTint, shape = RoundedCornerShape(NotesTokens.Space12)) {
                    Column(Modifier.padding(NotesTokens.Space12), verticalArrangement = Arrangement.spacedBy(NotesTokens.Space3)) {
                        Text(previewTitle.ifBlank { "Untitled" }, color = NotesTokens.TextPrimary, fontSize = NotesTokens.Type12, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(previewBody.ifBlank { "Preview" }, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type10, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                AppColorPickerOptions.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NotesTokens.Space6)) {
                        row.forEach { option ->
                            val selected = draftHex.equals(option.hex, true)
                            Column(
                                Modifier.weight(1f).heightIn(min = NotesTokens.Space56).clip(RoundedCornerShape(NotesTokens.Space8))
                                    .clickable { draftHex = option.hex; customHex = ""; onSelect(option.hex) }
                                    .padding(vertical = NotesTokens.Space3),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(NotesTokens.Space3)
                            ) {
                                Box(
                                    Modifier.size(NotesTokens.Space30).clip(CircleShape)
                                        .background(option.color ?: NotesTokens.SurfaceHigh)
                                        .border(if (selected) 2.dp else 1.dp, if (selected) NotesTokens.TextPrimary else NotesTokens.TextFaint, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (option.hex == null) Text("∅", color = NotesTokens.TextTertiary, fontSize = NotesTokens.Type14)
                                }
                                Text(option.label, color = NotesTokens.TextSecondary, fontSize = NotesTokens.Type9, maxLines = 1)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = customHex,
                    onValueChange = { customHex = it.take(9); if (it.isNotBlank()) draftHex = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Custom color · #RRGGBB") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NotesTokens.TextPrimary,
                        unfocusedTextColor = NotesTokens.TextPrimary,
                        focusedBorderColor = NotesTokens.AccentBlue,
                        unfocusedBorderColor = NotesTokens.Hairline,
                        focusedLabelColor = NotesTokens.AccentBlue,
                        unfocusedLabelColor = NotesTokens.TextTertiary
                    )
                )
                val validCustom = customHex.isBlank() || CUSTOM_COLOR_PATTERN.matches(customHex)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onSelect(null) }) { Text("Reset", color = NotesTokens.TextSecondary) }
                    Button(
                        onClick = { onSelect(if (customHex.isBlank()) draftHex else customHex.uppercase()) },
                        enabled = validCustom,
                        colors = ButtonDefaults.buttonColors(containerColor = NotesTokens.TextPrimary, contentColor = NotesTokens.Background)
                    ) { Text("Apply") }
                }
            }
        }
    }
}

private val CUSTOM_COLOR_PATTERN = Regex("^#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$")
