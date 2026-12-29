package com.example.alivetasks.ui.profile

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import com.example.alivetasks.data.profile.LocalProfile
import com.example.alivetasks.data.profile.ProfileQrField
import com.example.alivetasks.data.profile.availableQrFields
import com.example.alivetasks.data.profile.profileQrPayload
import com.example.alivetasks.data.profile.renderProfileQr
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import com.example.alivetasks.widget.ProfileQrWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun ProfileSectionTitle(title: String) {
    Text(title, color = Ink, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.Medium, fontSize = 17.sp)
}

@Composable
internal fun ProfileField(
    label: String, value: String, enabled: Boolean,
    type: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit
) {
    val glass = LocalHomeGlass.current
    val fieldShape = RoundedCornerShape(HomeControlRadius)
    val surface = if (glass) Modifier.dayHomeGlass(HomeControlRadius, Tile, shape = fieldShape) else Modifier
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth().then(surface), enabled = enabled, singleLine = true,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = type,
            capitalization = if (type == KeyboardType.Text) KeyboardCapitalization.Words else KeyboardCapitalization.None),
        shape = fieldShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Ink, unfocusedTextColor = Ink, focusedLabelColor = Accent,
            unfocusedLabelColor = Muted, focusedBorderColor = Accent,
            unfocusedBorderColor = if (glass) Color.Transparent else FBorder,
            disabledBorderColor = if (glass) Color.Transparent else Color.Unspecified
        )
    )
}

@Composable
internal fun ProfileQrActions(
    profile: LocalProfile, draft: LocalProfile, busy: Boolean, error: String?,
    clearError: () -> Unit,
    trigger: (@Composable (() -> Unit) -> Unit)? = null,
    onUpdate: ((Set<String>, () -> Unit) -> Unit)? = null,
    onGenerate: (Set<String>, () -> Unit) -> Unit
) {
    val payload = remember(profile) { profile.profileQrPayload() }
    var viewing by rememberSaveable { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf(arrayListOf<String>()) }

    fun chooseFields() {
        clearError()
        pending = ArrayList(profile.qrFields)
        choosing = true
    }

    val open: () -> Unit = {
        if (!busy) {
            clearError()
            if (payload == null) chooseFields() else {
                pending = ArrayList(profile.qrFields)
                viewing = true
            }
        }
    }
    if (trigger != null) trigger(open)
    else FActionButton(if (payload == null) "Generate QR" else "View QR",
        Modifier.fillMaxWidth(), primary = false, icon = ModernIcons.ProfileQr, action = open)

    if (!choosing && !viewing) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sharing by remember { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }

    fun back() {
        if (busy) return
        clearError()
        message = null
        if (choosing) choosing = false else viewing = false
    }

    val fields = if (choosing) draft.availableQrFields() else profile.availableQrFields()
    val selection = pending.intersect(fields.keys.map { it.id }.toSet())
    if (error != null && !choosing && !busy) {
        LaunchedEffect(error, profile.qrFields) { pending = ArrayList(profile.qrFields) }
    }
    Dialog(onDismissRequest = ::back,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val dark = LocalDarkAppearance.current
        LaunchedEffect(view, dark) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
            val bars = WindowCompat.getInsetsController(window, view)
            bars.isAppearanceLightStatusBars = !dark
            bars.isAppearanceLightNavigationBars = !dark
        }
        ThreadFullscreenOverlay {
            Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 600.dp).fillMaxSize()) {
                    if (choosing) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 10.dp)) {
                            ThemedBackButton("← BACK", ::back)
                        }
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(start = 26.dp, end = 26.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Heading("Share details")
                            if (fields.isEmpty()) BodyCaption("Add a profile detail before generating a QR code.")
                            else {
                                BodyCaption("Anyone who scans the QR can read the details you select.")
                                if (draft != profile) BodyCaption("Generating also saves your profile changes.")
                            }
                            fields.entries.forEachIndexed { index, (field, value) ->
                                val checked = field.id in pending
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(HomeControlRadius))
                                        .toggleable(checked, enabled = !busy, role = Role.Checkbox, onValueChange = {
                                            pending = ArrayList(if (it) pending + field.id else pending - field.id)
                                        }).padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    profileQrIcon(field, value)?.let {
                                        Icon(it, null, tint = Muted, modifier = Modifier.size(16.dp))
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(field.label, color = Ink, fontFamily = PrimaryFontFamily)
                                        BodyCaption(value)
                                    }
                                    TaskCheckboxMark(checked)
                                }
                                if (index < fields.size - 1) TasksDivider()
                            }
                        }
                        Column(Modifier.fillMaxWidth().padding(start = 26.dp, end = 26.dp, bottom = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            error?.let { BodyCaption(it) }
                            if (selection.isNotEmpty() || payload != null) {
                                FActionButton(when {
                                    busy -> "Saving…"
                                    selection.isEmpty() -> "Turn off QR"
                                    else -> "Generate QR"
                                }, Modifier.fillMaxWidth(), icon = ModernIcons.ProfileQr, enabled = !busy) {
                                    if (!busy) onGenerate(selection) {
                                        choosing = false
                                        viewing = selection.isNotEmpty()
                                    }
                                }
                            }
                        }
                    } else {
                        val shownPayload = remember(profile, selection) {
                            profile.copy(qrEnabled = selection.isNotEmpty(), qrFields = selection).profileQrPayload()
                        }
                        val bitmap = remember(shownPayload) {
                            shownPayload?.takeIf { it.toByteArray(Charsets.UTF_8).size <= 2800 }
                                ?.let { renderProfileQr(it, 540) }
                        }
                        DetailPage(rememberLazyListState(), remember { SnackbarHostState() }, header = {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemedBackButton("← BACK", ::back)
                                ProfileQrImage(bitmap, selection.isEmpty())
                            }
                        }, footer = {
                            Column(Modifier.fillMaxWidth().padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                error?.let { BodyCaption(it) }
                                message?.let { BodyCaption(it) }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FActionButton("Add to Home", Modifier.weight(1f), primary = false,
                                        icon = ModernIcons.RoundedHome, enabled = !busy && bitmap != null) {
                                        val requested = runCatching { ProfileQrWidget.requestPin(context) }.getOrDefault(false)
                                        message = if (requested) null else "Open your launcher’s widget picker and add AliveTasks’ Profile QR code widget."
                                    }
                                    FActionButton(if (sharing) "Sharing…" else "Share QR", Modifier.weight(1f),
                                        icon = ModernIcons.Share, enabled = !busy && !sharing && bitmap != null) {
                                        if (sharing || bitmap == null) return@FActionButton
                                        sharing = true
                                        message = null
                                        scope.launch {
                                            try {
                                                shareProfileQr(context, bitmap)
                                            } catch (cancelled: CancellationException) {
                                                throw cancelled
                                            } catch (_: Exception) {
                                                message = "Couldn’t share the QR code. Try again."
                                            } finally {
                                                sharing = false
                                            }
                                        }
                                    }
                                }
                            }
                        }, clipScrollContentToSafeArea = true) {
                            profileQrGroups(fields).forEach { (heading, group) ->
                                item(key = heading) {
                                    Caption(heading.uppercase(), Modifier.padding(top = 8.dp, bottom = 4.dp))
                                }
                                group.forEach { (field, value) ->
                                    item(key = field.id) {
                                        ProfileQrFieldRow(field, value, field.id in selection, !busy,
                                            onToggle = { checked ->
                                                val next = if (checked) selection + field.id else selection - field.id
                                                clearError()
                                                message = null
                                                pending = ArrayList(next)
                                                (onUpdate ?: onGenerate)(next) {}
                                            },
                                            onOpen = { intent ->
                                                message = if (runCatching { context.startActivity(intent) }.isSuccess) null
                                                else "No app is available to open this link."
                                            })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileQrImage(bitmap: Bitmap?, emptySelection: Boolean) {
    if (bitmap == null) {
        BodyCaption(if (emptySelection) "Select a detail to show a QR code." else "Too many details for one QR code.")
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val qrSize = minOf(210.dp, maxWidth, maxHeight * 0.38f)
        Box(Modifier.size(qrSize).clip(RoundedCornerShape(24.dp)).background(Color.White).padding(10.dp)) {
            Image(remember(bitmap) { bitmap.asImageBitmap() }, "Scannable profile QR code", Modifier.fillMaxSize())
        }
    }
}

private fun profileQrGroups(fields: Map<ProfileQrField, String>): Map<String, List<Map.Entry<ProfileQrField, String>>> =
    fields.entries.groupBy { (field, _) ->
        when {
            field.website -> "Social links"
            field == ProfileQrField.BLOOD_GROUP ||
                field == ProfileQrField.EMERGENCY_NAME || field == ProfileQrField.EMERGENCY_PHONE -> "Emergency details"
            else -> "Contact details"
        }
    }

@Composable
private fun ProfileQrFieldRow(
    field: ProfileQrField, value: String, checked: Boolean, enabled: Boolean,
    onToggle: (Boolean) -> Unit, onOpen: (Intent) -> Unit
) {
    val address = when {
        field == ProfileQrField.EMAIL -> Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", value, null))
        field == ProfileQrField.PHONE || field == ProfileQrField.EMERGENCY_PHONE ->
            Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", value, null))
        field.website -> Intent(Intent.ACTION_VIEW, Uri.parse(value))
        else -> null
    }
    ProfileQrInfoRow(field.label, value, profileQrIcon(field, value), checked, enabled,
        onToggle = onToggle, onClick = address?.let { intent -> { onOpen(intent) } })
}


@Composable
private fun ProfileQrInfoRow(
    label: String, value: String, icon: ImageVector?, checked: Boolean, enabled: Boolean,
    onToggle: (Boolean) -> Unit, onClick: (() -> Unit)?
) {
    val action = if (onClick != null) Modifier.clip(RoundedCornerShape(HomeControlRadius))
        .appHapticClickable(role = Role.Button, onClick = onClick) else Modifier
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.weight(0.48f).heightIn(min = 48.dp)
            .clip(RoundedCornerShape(HomeControlRadius))
            .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onToggle),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TaskCheckboxMark(checked, size = 18.dp)
            if (icon != null) Spacer(Modifier.width(6.dp))
            if (icon != null) Icon(icon, null, tint = Muted, modifier = Modifier.size(14.dp))
            Text(label, color = if (checked) Ink else Muted, fontFamily = PrimaryFontFamily,
                fontSize = 13.sp)
        }
        val tint = if (checked) Ink else Muted
        Row(Modifier.weight(0.52f).heightIn(min = 48.dp).then(action),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, Modifier.weight(1f, fill = false), color = tint, fontFamily = PrimaryFontFamily,
                fontSize = 14.sp)
            if (onClick != null) Icon(ModernIcons.ArrowOutward, null, tint = tint, modifier = Modifier.size(10.dp))
        }
    }
}

private fun profileQrIcon(field: ProfileQrField, value: String): ImageVector? {
    if (field.website) {
        val host = Uri.parse(value).host.orEmpty().lowercase().trimEnd('.')
        fun matches(domain: String) = host == domain || host.endsWith(".$domain")
        return when {
            matches("instagram.com") -> ModernIcons.Instagram
            matches("linkedin.com") -> ModernIcons.LinkedIn
            matches("t.me") || matches("telegram.me") || matches("telegram.org") -> ModernIcons.Telegram
            matches("youtube.com") || matches("youtu.be") -> ModernIcons.YouTube
            matches("facebook.com") || matches("fb.com") -> ModernIcons.Facebook
            matches("whatsapp.com") || matches("wa.me") -> ModernIcons.WhatsApp
            else -> null
        }
    }
    return when (field) {
        ProfileQrField.NAME -> ModernIcons.Profile
        ProfileQrField.EMAIL -> ModernIcons.ProfileEmail
        ProfileQrField.PHONE, ProfileQrField.EMERGENCY_PHONE -> ModernIcons.Phone
        ProfileQrField.BLOOD_GROUP -> ModernIcons.ProfileBloodGroup
        ProfileQrField.EMERGENCY_NAME -> ModernIcons.ProfileEmergency
        else -> null
    }
}


private suspend fun shareProfileQr(context: Context, bitmap: Bitmap) {
    val uri = withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "profile-qr-shares")
        check(folder.isDirectory || folder.mkdirs())
        val expiresBefore = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        folder.listFiles()?.filter { it.lastModified() < expiresBefore }?.forEach { it.delete() }
        val file = File.createTempFile("profile-", ".png", folder)
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("Profile QR code", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share profile QR code"))
}
