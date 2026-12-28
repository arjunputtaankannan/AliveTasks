package com.example.alivetasks.ui.profile

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.alivetasks.data.profile.LocalProfile
import com.example.alivetasks.data.profile.profileQrPayload
import com.example.alivetasks.data.profile.renderProfileQr
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.widget.ProfileQrWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun ProfileSectionTitle(title: String) {
    Text(title, color = Ink, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium, fontSize = 17.sp)
}

@Composable
internal fun ProfileField(
    label: String, value: String, enabled: Boolean,
    type: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit
) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = type,
            capitalization = if (type == KeyboardType.Text) KeyboardCapitalization.Words else KeyboardCapitalization.None),
        shape = RoundedCornerShape(HomeControlRadius),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Ink, unfocusedTextColor = Ink, focusedLabelColor = Accent,
            unfocusedLabelColor = Muted, focusedBorderColor = Accent, unfocusedBorderColor = FBorder
        )
    )
}

@Composable
internal fun ProfileQrActions(profile: LocalProfile) {
    val payload = remember(profile) { profile.profileQrPayload() }
    if (payload == null) {
        BodyCaption("Add at least one profile detail to create a QR code.")
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by rememberSaveable { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    FActionButton("View QR code", Modifier.fillMaxWidth(), primary = false) { preview = true }

    if (preview) {
        val bitmap = remember(payload) { renderProfileQr(payload, 540) }
        Dialog(onDismissRequest = { preview = false; message = null }) {
            Surface(color = Paper, shape = RoundedCornerShape(HomeControlRadius)) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileSectionTitle("Profile QR code")
                    Image(remember(bitmap) { bitmap.asImageBitmap() }, "Scannable profile QR code",
                        Modifier.fillMaxWidth().aspectRatio(1f))
                    BodyCaption("Share this only with people you want to have your contact and emergency information.")
                    HapticTextButton(enabled = !sharing, onClick = {
                        sharing = true
                        message = null
                        scope.launch {
                            try {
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
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                message = "Couldn’t share the QR code. Try again."
                            } finally {
                                sharing = false
                            }
                        }
                    }) {
                        Icon(ModernIcons.Share, null, Modifier.size(18.dp), tint = Accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Share QR code", color = Ink)
                    }
                    FActionButton("Add to home screen", Modifier.fillMaxWidth(), primary = false) {
                        val requested = runCatching { ProfileQrWidget.requestPin(context) }.getOrDefault(false)
                        message = if (requested) null else "Open your launcher’s widget picker and add AliveTasks’ Profile QR code widget."
                    }
                    message?.let { BodyCaption(it) }
                }
            }
        }
    }
}
