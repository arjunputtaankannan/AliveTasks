package com.example.alivetasks.ui.profile

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.profile.LocalProfile
import com.example.alivetasks.data.profile.LocalProfileStore
import com.example.alivetasks.data.profile.profileSocialUrl
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.navigation.LibraryBack
import com.example.alivetasks.widget.ProfileQrWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ProfileAvatar(name: String, photo: Bitmap?, avatarSize: Dp, modifier: Modifier = Modifier) {
    val initials = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }
    Box(modifier.size(avatarSize).clip(CircleShape).background(Tile), contentAlignment = Alignment.Center) {
        if (photo != null) {
            Image(remember(photo) { photo.asImageBitmap() }, contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else if (initials.isNotEmpty()) {
            Text(initials, color = Accent, fontFamily = ManropeFamily, fontWeight = FontWeight.Medium,
                fontSize = (avatarSize.value * .34f).sp, maxLines = 1, overflow = TextOverflow.Clip)
        } else {
            Icon(ModernIcons.Profile, null, tint = Accent, modifier = Modifier.size(avatarSize * .48f))
        }
    }
}

@Composable
internal fun ProfileNameRow(
    profile: LocalProfile, photo: Bitmap?, modifier: Modifier = Modifier, avatarSize: Dp = 42.dp
) {
    Row(modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ProfileAvatar(profile.name, photo, avatarSize)
        Text(profile.displayName, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily,
            fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun ProfileScreen(
    store: LocalProfileStore, profile: LocalProfile, savedPhoto: Bitmap?, intro: Boolean,
    onSave: (LocalProfile) -> Unit, onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var name by rememberSaveable(profile.name) { mutableStateOf(profile.name) }
    var email by rememberSaveable { mutableStateOf(profile.email) }
    var phone by rememberSaveable { mutableStateOf(profile.phone) }
    var bloodGroup by rememberSaveable { mutableStateOf(profile.bloodGroup) }
    var emergencyName by rememberSaveable { mutableStateOf(profile.emergencyName) }
    var emergencyPhone by rememberSaveable { mutableStateOf(profile.emergencyPhone) }
    var qrEnabled by rememberSaveable { mutableStateOf(profile.qrEnabled) }
    var linkedIn by rememberSaveable { mutableStateOf(profile.linkedIn) }
    var instagram by rememberSaveable { mutableStateOf(profile.instagram) }
    var telegram by rememberSaveable { mutableStateOf(profile.telegram) }
    var otherSocialLink by rememberSaveable { mutableStateOf(profile.otherSocialLink) }
    var bloodMenu by remember { mutableStateOf(false) }
    var replacement by remember { mutableStateOf<Bitmap?>(null) }
    var photoChanged by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val photo = if (photoChanged) replacement else savedPhoto
    var visible by remember { mutableStateOf(!intro) }
    LaunchedEffect(Unit) { visible = true }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            busy = true
            error = null
            scope.launch {
                try {
                    replacement = store.loadPhoto(uri)
                    photoChanged = true
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    error = "Couldn’t open that photo. Try another one."
                } finally {
                    busy = false
                }
            }
        }
    }

    fun choosePhoto() {
        focus.clearFocus()
        try {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: android.content.ActivityNotFoundException) {
            error = "The photo picker is unavailable on this device."
        }
    }

    fun save(skip: Boolean = false) {
        if (busy) return
        if (!skip && listOf(linkedIn, instagram, telegram, otherSocialLink)
                .any { it.isNotBlank() && profileSocialUrl(it) == null }) {
            error = "Use a valid web address of up to 400 characters for each social link."
            return
        }
        focus.clearFocus()
        busy = true
        error = null
        scope.launch {
            try {
                val draft = profile.copy(name = name, email = email, phone = phone, bloodGroup = bloodGroup,
                    emergencyName = emergencyName, emergencyPhone = emergencyPhone, qrEnabled = qrEnabled,
                    linkedIn = linkedIn, instagram = instagram, telegram = telegram, otherSocialLink = otherSocialLink)
                val saved = store.save(if (skip) profile else draft, replacement, !skip && photoChanged)
                runCatching { ProfileQrWidget.refresh(context) }
                onSave(saved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "Couldn’t save your profile. Try again."
            } finally {
                busy = false
            }
        }
    }

    BackHandler { if (!busy) onBack() }
    Box(Modifier.fillMaxSize().background(Paper).safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(visible, enter = fadeIn() + slideInVertically { it / 12 }) {
            Column(
                Modifier.widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 26.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LibraryBack(if (intro) "← WELCOME" else "← BACK", { if (!busy) onBack() }) {
                    if (intro) HapticTextButton(enabled = !busy, onClick = { save(skip = true) }) {
                        Text("Skip for now", color = Muted)
                    }
                }
                Heading(if (intro) "Make it yours" else "Your profile")
                BodyCaption("Personalize your Library. All fields are optional and stored on this device.")
                DetailCard {
                    Crossfade(targetState = photo, label = "Profile photo preview") { preview ->
                        ProfileNameRow(LocalProfile(name, null, true), preview)
                    }
                    HorizontalDivider(color = FBorder)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HapticTextButton(onClick = ::choosePhoto, enabled = !busy) {
                            Icon(ModernIcons.Image, null, Modifier.size(17.dp), tint = Accent)
                            Spacer(Modifier.width(6.dp))
                            Text(if (photo == null) "Choose photo" else "Change photo", color = Ink)
                        }
                        if (photo != null) HapticTextButton(enabled = !busy, onClick = {
                            replacement = null
                            photoChanged = true
                        }) { Text("Remove", color = Muted) }
                    }
                }
                DetailCard {
                    ProfileSectionTitle("Personal details")
                    ProfileField("Display name", name, !busy) { name = it.take(40) }
                    ProfileField("Email", email, !busy, KeyboardType.Email) { email = it.take(120) }
                    ProfileField("Cell number", phone, !busy, KeyboardType.Phone) { phone = it.take(32) }
                }
                DetailCard {
                    ProfileSectionTitle("Emergency information")
                    Box {
                        HapticTextButton(enabled = !busy, onClick = {
                            focus.clearFocus()
                            bloodMenu = true
                        }) { Text("Blood group · " + bloodGroup.ifBlank { "Choose" }, color = Ink) }
                        DropdownMenu(expanded = bloodMenu, onDismissRequest = { bloodMenu = false }) {
                            listOf("", "A+", "A−", "B+", "B−", "AB+", "AB−", "O+", "O−").forEach { group ->
                                DropdownMenuItem(text = { Text(group.ifBlank { "Unspecified" }) }, onClick = {
                                    bloodGroup = group
                                    bloodMenu = false
                                })
                            }
                        }
                    }
                    ProfileField("Emergency contact name", emergencyName, !busy) { emergencyName = it.take(60) }
                    ProfileField("Emergency contact number", emergencyPhone, !busy, KeyboardType.Phone) {
                        emergencyPhone = it.take(32)
                    }
                }
                if (!intro) {
                    DetailCard {
                        ProfileSectionTitle("Social links")
                        BodyCaption("Enter profile URLs. They’re included when you share your Contact QR.")
                        ProfileField("LinkedIn URL", linkedIn, !busy, KeyboardType.Uri) { linkedIn = it.take(512) }
                        ProfileField("Instagram URL", instagram, !busy, KeyboardType.Uri) { instagram = it.take(512) }
                        ProfileField("Telegram URL", telegram, !busy, KeyboardType.Uri) { telegram = it.take(512) }
                        ProfileField("Other profile URL", otherSocialLink, !busy, KeyboardType.Uri) {
                            otherSocialLink = it.take(512)
                        }
                    }
                }
                DetailCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ProfileSectionTitle("Profile QR code")
                            BodyCaption("Anyone who scans it can read your saved contact details, emergency information, and social links.")
                        }
                        Switch(checked = qrEnabled, onCheckedChange = { qrEnabled = it }, enabled = !busy,
                            modifier = Modifier.semantics { contentDescription = "Enable profile QR code" })
                    }
                    if (qrEnabled) {
                        val hasUnsavedDetails = name.trim() != profile.name || email.trim() != profile.email ||
                            phone.trim() != profile.phone || bloodGroup != profile.bloodGroup ||
                            emergencyName.trim() != profile.emergencyName || emergencyPhone.trim() != profile.emergencyPhone ||
                            linkedIn.trim() != profile.linkedIn || instagram.trim() != profile.instagram ||
                            telegram.trim() != profile.telegram || otherSocialLink.trim() != profile.otherSocialLink
                        if (!intro && profile.qrEnabled && !hasUnsavedDetails) ProfileQrActions(profile)
                        else BodyCaption("Save your profile to preview, share, or add the QR code to your home screen.")
                    }
                }
                error?.let { BodyCaption(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Accent)
                else FActionButton(if (intro) "Continue" else "Save profile", Modifier.fillMaxWidth()) { save() }
            }
        }
    }
}
