package com.example.alivetasks.ui.settings

import com.example.alivetasks.ui.navigation.StandardPageTitle
import com.example.alivetasks.ui.navigation.PageHorizontalInset
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.notes.NoteBodyEditor
import com.example.alivetasks.ui.notes.NoteFormattingToolbar
import com.example.alivetasks.ui.notes.NoteInsertLinkDialog
import com.example.alivetasks.ui.notes.rememberNoteImagePicker
import com.example.alivetasks.ui.notes.replaceNoteSelection

@Composable
internal fun NoteTypeEditor(type: NoteType?, usedNames: List<String>, onBack: () -> Unit, save: (NoteType) -> Unit) {
    var emoji by rememberSaveable { mutableStateOf(type?.emoji) }
    var name by rememberSaveable { mutableStateOf(type?.name.orEmpty()) }
    var color by rememberSaveable { mutableStateOf(type?.colorHex) }
    var details by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(type?.starterDetails.orEmpty()))
    }
    var preview by rememberSaveable { mutableStateOf(false) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var showLink by rememberSaveable { mutableStateOf(false) }
    var imageError by rememberSaveable { mutableStateOf<String?>(null) }
    val pickImage = rememberNoteImagePicker(
        { details = replaceNoteSelection(details, it); imageError = null },
        { imageError = it }
    )
    val focus = LocalFocusManager.current
    val fieldShape = RoundedCornerShape(HomeControlRadius)
    val nameError = when {
        name.isBlank() -> "Enter a type name."
        usedNames.any { it.equals(name.trim(), ignoreCase = true) } -> "That type name is already in use."
        else -> null
    }
    fun leave() {
        if (emoji != type?.emoji || name != type?.name.orEmpty() || color != type?.colorHex || details.text != type?.starterDetails.orEmpty()) {
            focus.clearFocus()
            discard = true
        } else onBack()
    }

    BackHandler(onBack = ::leave)
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding, bottom = 12.dp)) {
        StandardPageTitle("← NOTE TEMPLATES", ::leave, if (type == null) "New note template" else "Edit note template")
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = it.take(24) }, Modifier.weight(1f),
                    label = { Text("Type name") }, singleLine = true, shape = fieldShape,
                    isError = attempted && nameError != null,
                    supportingText = if (attempted && nameError != null) ({ Text(nameError) }) else null
                )
                EmojiIconButton(emoji, "Note template icon", enabled = true) { emoji = it }
                CaptureColorPicker("Template color", color, enabled = true) { color = it }
            }
            BodyCaption("Starter details are copied into a new note when you choose this type.")
            DetailCard {
                Caption("STARTER DETAILS")
                if (preview && details.text.isBlank()) {
                    BodyCaption("No starter details yet.")
                } else {
                    NoteBodyEditor(details, { details = it }, preview, enabled = true,
                        insertLink = { showLink = true }, insertImage = pickImage,
                        fieldModifier = Modifier.heightIn(min = 144.dp, max = 420.dp),
                        placeholder = "Add starter details", parentScrolls = true, error = imageError)
                }
            }
        }
        if (!preview) {
            TasksDivider()
            NoteFormattingToolbar(details, { details = it }, enabled = true,
                insertLink = { showLink = true }, insertImage = pickImage)
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FActionButton(if (preview) "Edit details" else "Preview", Modifier.weight(1f), primary = false,
                icon = if (preview) ModernIcons.PenNib else ModernIcons.Preview) {
                focus.clearFocus()
                preview = !preview
            }
            FActionButton("Save note template", Modifier.weight(1f), icon = ModernIcons.Save) {
                attempted = true
                if (nameError == null) {
                    focus.clearFocus()
                    save(NoteType(name.trim(), color, details.text.trimEnd(), emoji))
                }
            }
        }
    }
    if (showLink) NoteInsertLinkDialog(details, dismiss = { showLink = false }) {
        details = it
        showLink = false
    }
    if (discard) CaptureDiscardDialog("note template", keepEditing = { discard = false }, discard = onBack)
}
