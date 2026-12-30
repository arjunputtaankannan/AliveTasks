package com.example.alivetasks.ui.notes

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.text.noteWebLink
import com.example.alivetasks.ui.text.toggleDelimitedStyle
import com.example.alivetasks.ui.text.toggleNotePrefix
import com.example.alivetasks.ui.text.toggleWrap

@Composable
internal fun NoteFormattingToolbar(
    body: TextFieldValue, onChange: (TextFieldValue) -> Unit, enabled: Boolean,
    insertLink: () -> Unit, insertImage: (() -> Unit)? = null
) {
    CommandStrip {
        NoteFormatAction(Icons.Outlined.FormatBold, "Bold", enabled) { onChange(toggleWrap(body, "**", "bold")) }
        NoteFormatAction(Icons.Outlined.FormatItalic, "Italic", enabled) { onChange(toggleWrap(body, "*", "italic")) }
        NoteFormatAction(Icons.Outlined.FormatUnderlined, "Underline", enabled) {
            onChange(toggleDelimitedStyle(body, "<u>", "</u>", "underline"))
        }
        NoteFormatAction(Icons.Outlined.StrikethroughS, "Strike", enabled) {
            onChange(toggleDelimitedStyle(body, "~~", "~~", "strikethrough"))
        }
        NoteFormatAction(Icons.Outlined.Title, "Heading", enabled) { onChange(toggleNotePrefix(body, "# ")) }
        NoteFormatAction(Icons.AutoMirrored.Outlined.FormatListBulleted, "Bullet", enabled) { onChange(toggleNotePrefix(body, "- ")) }
        NoteFormatAction(Icons.Outlined.FormatListNumbered, "Numbered", enabled) { onChange(toggleNotePrefix(body, "1. ")) }
        NoteFormatAction(ModernIcons.RoundedTasks, "Checklist", enabled) { onChange(toggleNotePrefix(body, "- [ ] ")) }
        NoteFormatAction(Icons.Outlined.FormatQuote, "Quote", enabled) { onChange(toggleNotePrefix(body, "> ")) }
        NoteFormatAction(Icons.Outlined.Code, "Code", enabled) { onChange(toggleDelimitedStyle(body, "`", "`", "code")) }
        NoteFormatAction(Icons.Outlined.HorizontalRule, "Divider", enabled) { onChange(replaceNoteSelection(body, "\n\n---\n\n")) }
        NoteFormatAction(Icons.Outlined.Link, "Link", enabled, insertLink)
        if (insertImage != null) NoteFormatAction(Icons.Outlined.Image, "Image", enabled, insertImage)
    }
}

@Composable
private fun NoteFormatAction(icon: ImageVector, label: String, enabled: Boolean, action: () -> Unit) {
    HapticIconButton(enabled = enabled, onClick = action) {
        Icon(icon, label, tint = Ink, modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun rememberNoteImagePicker(insert: (String) -> Unit, showError: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val grant = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (grant.isSuccess) insert("\n![Image]($uri)\n")
            else showError("Android didn’t grant lasting access to this image. Choose it again from a different folder or app.")
        }
    }
    return { picker.launch(arrayOf("image/*")) }
}

@Composable
internal fun NoteInsertLinkDialog(body: TextFieldValue, dismiss: () -> Unit, insert: (TextFieldValue) -> Unit) {
    var url by remember { mutableStateOf("") }
    val address = noteWebLink(url)
    ThreadAlertDialog(
        onDismissRequest = dismiss, containerColor = Paper, title = { Text("Insert link") },
        text = {
            OutlinedTextField(url, { url = it }, label = { Text("https://…") }, singleLine = true,
                shape = RoundedCornerShape(HomeControlRadius))
        },
        confirmButton = {
            DialogConfirmButton("Insert", enabled = address != null) {
                if (address != null) {
                    val label = body.text.substring(body.selection.min, body.selection.max).ifBlank { url.trim() }
                    insert(replaceNoteSelection(body, "[${label.replace("]", "")}]($address)"))
                }
            }
        },
        dismissButton = { HapticTextButton(onClick = dismiss) { Text("Cancel") } }
    )
}
