package com.example.alivetasks.ui.notes
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import com.example.alivetasks.ui.icons.ModernIcons
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.alivetasks.*
import com.example.alivetasks.data.model.*
import com.example.alivetasks.data.model.CollectionBatchAction.*
import com.example.alivetasks.ui.text.NoteBodyKind
import com.example.alivetasks.ui.text.NoteBodyBlock
import com.example.alivetasks.ui.text.noteRichText
import com.example.alivetasks.ui.text.noteReadingBody
import com.example.alivetasks.ui.text.noteWebLink
import com.example.alivetasks.ui.text.parseNoteBody

@Composable
internal fun NoteBlocks(
    content: String, detailed: Boolean = false, onEdit: (() -> Unit)? = null,
    replaceTarget: ((NoteBodyBlock, String) -> Unit)? = null, replaceImages: Boolean = false,
    onToggleChecklist: ((Int) -> Unit)? = null
) {
    val reading = remember(content) { noteReadingBody(content) }
    val blocks = remember(reading) { parseNoteBody(reading.markdown) }
    val bodyFont = weightedPrimaryFont(FontWeight.Normal)
    val headingFont = weightedPrimaryFont(FontWeight.SemiBold)
    val paragraphSize = if (detailed) 19.sp else 14.sp
    val paragraphLine = if (detailed) 27.sp else 20.sp
    var showOriginal by remember(content) { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var linkProblem by remember { mutableStateOf<NoteLinkProblem?>(null) }
    var replacingImage by remember(content) { mutableStateOf<NoteBodyBlock?>(null) }
    var imageAccessError by remember(content) { mutableStateOf(false) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val block = replacingImage
        replacingImage = null
        if (uri != null && block != null) {
            val granted = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.isSuccess
            imageAccessError = !granted
            if (granted) replaceTarget?.invoke(block, uri.toString())
        }
    }
    fun openLink(target: String, block: NoteBodyBlock? = null) {
        val address = noteWebLink(target)
        if (address == null) linkProblem = NoteLinkProblem(block, invalid = true)
        else {
            val connectivity = context.getSystemService(android.net.ConnectivityManager::class.java)
            if (connectivity != null && connectivity.activeNetwork == null) {
                linkProblem = NoteLinkProblem(block, invalid = false, offlineAddress = address)
            } else if (!openNoteAddress(context, address)) linkProblem = NoteLinkProblem(block, invalid = false)
        }
    }
    if (blocks.isEmpty()) {
        BodyCaption(when {
            onEdit != null -> "This note is empty. Use Edit note to add content."
            detailed -> "This note is empty."
            else -> "Add text or a checklist to see it here."
        })
    }
    Column(verticalArrangement = Arrangement.spacedBy(if (detailed) 14.dp else 8.dp)) {
        blocks.forEach { block ->
            val rich = noteRichText(block.text, Accent, hideLooseMarkers = reading.hasDamagedFormatting) { openLink(it) }
            when (block.kind) {
                NoteBodyKind.DIVIDER -> HorizontalDivider(color = FBorder)
                NoteBodyKind.CHECKLIST -> Row(
                    Modifier.fillMaxWidth().heightIn(min = if (detailed) 48.dp else 36.dp).then(
                        if (onToggleChecklist == null) Modifier
                        else Modifier.appHapticClickable(onClickLabel = if (block.checked) "Uncheck item" else "Check item") {
                            onToggleChecklist(block.line)
                        }
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TaskCheckboxMark(block.checked, Modifier.clearAndSetSemantics {
                        contentDescription = if (block.checked) "Checked" else "Unchecked"
                    })
                    Spacer(Modifier.width(8.dp))
                    Text(rich, color = if (block.checked) Muted else Ink, fontFamily = bodyFont, fontSize = 14.sp, lineHeight = 20.sp)
                }
                NoteBodyKind.HEADING -> Text(rich, color = Ink, fontFamily = headingFont,
                    fontSize = when (block.level) { 1 -> 24.sp; 2 -> 20.sp; else -> 17.sp },
                    fontWeight = FontWeight.SemiBold)
                NoteBodyKind.QUOTE -> Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.width(3.dp).fillMaxHeight().background(Accent))
                    Text(rich, Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                        color = Muted, fontFamily = bodyFont, fontSize = if (detailed) 21.sp else 16.sp,
                        lineHeight = if (detailed) 28.sp else 22.sp)
                }
                NoteBodyKind.BULLET -> Text(noteRichText("•  ${block.text}", Accent, reading.hasDamagedFormatting) { openLink(it) }, color = Ink,
                    fontFamily = bodyFont, fontSize = paragraphSize, lineHeight = paragraphLine)
                NoteBodyKind.CODE -> ThreadGlassPanel(5.dp) {
                    Text(block.text, Modifier.fillMaxWidth().padding(8.dp), color = Ink,
                        fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
                NoteBodyKind.IMAGE -> NoteAttachment(
                    block.text, block.url,
                    onReplace = if (replaceImages && replaceTarget != null) ({
                        replacingImage = block
                        imagePicker.launch(arrayOf("image/*"))
                    }) else null,
                    onOpenLink = { openLink(it, block) }
                )
                NoteBodyKind.LINK -> NoteDetailLink(block.text, ModernIcons.Link) { openLink(block.url.orEmpty(), block) }
                NoteBodyKind.NUMBERED, NoteBodyKind.PARAGRAPH -> Text(rich, color = Ink,
                    fontFamily = bodyFont, fontSize = paragraphSize, lineHeight = paragraphLine)
            }
        }
        if (reading.hasDamagedFormatting) {
            Text(
                if (showOriginal) "Hide original formatting" else "Show original formatting",
                Modifier.appHapticClickable { showOriginal = !showOriginal }.padding(vertical = 8.dp),
                color = Accent, fontFamily = bodyFont, fontSize = 13.sp
            )
            if (showOriginal) Text(content, color = Muted, fontFamily = SecondaryFontFamily, fontSize = 12.sp, lineHeight = 18.sp)
        }
        if (imageAccessError) Text("Android didn’t grant access to that image. Choose Replace image and try a different file or folder.", color = RailRed)
    }
    linkProblem?.let { issue ->
        val block = issue.block
        val repair = issue.invalid && block?.kind == NoteBodyKind.LINK && replaceTarget != null
        var address by remember(issue) { mutableStateOf(block?.url.orEmpty()) }
        val normalized = noteWebLink(address)
        ThreadAlertDialog(
            onDismissRequest = { linkProblem = null }, containerColor = Paper,
            title = {
                Text(when {
                    issue.offlineAddress != null -> "No internet connection"
                    issue.invalid -> "Link unavailable"
                    else -> "Could not open link"
                })
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(when {
                        issue.offlineAddress != null -> "This link needs an internet connection. Connect to Wi-Fi or mobile data, then try again. Your note is still available."
                        issue.invalid -> "This link is missing a valid web address."
                        else -> "Android couldn’t find a browser for this link. Choose or install a browser, then try again."
                    })
                    if (repair) OutlinedTextField(address, { address = it }, label = { Text("Web address") }, singleLine = true)
                }
            },
            confirmButton = {
                when {
                    issue.offlineAddress != null -> HapticTextButton(primary = true, onClick = {
                        linkProblem = null
                        openLink(issue.offlineAddress, block)
                    }) { Text("Try again") }
                    repair -> ThreadTextButton(primary = true, enabled = normalized != null, onClick = {
                        if (block != null && normalized != null) replaceTarget.invoke(block, normalized)
                        linkProblem = null
                    }) { Text("Update link") }
                    issue.invalid && onEdit != null -> ThreadTextButton(primary = true, onClick = { linkProblem = null; onEdit() }) { Text("Edit note") }
                    else -> ThreadTextButton(onClick = { linkProblem = null }) { Text("Close") }
                }
            },
            dismissButton = { ThreadTextButton(onClick = { linkProblem = null }) { Text("Cancel") } }
        )
    }
}

private data class NoteLinkProblem(val block: NoteBodyBlock?, val invalid: Boolean, val offlineAddress: String? = null)
