package com.example.alivetasks.ui.profile

import com.example.alivetasks.ui.navigation.StandardPageTitle
import com.example.alivetasks.ui.navigation.PageControlsTopPadding
import com.example.alivetasks.ui.navigation.PageHorizontalInset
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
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
import com.example.alivetasks.data.profile.profileQrPayload
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.widget.ProfileQrWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ProfileAvatar(name: String, photo: Bitmap?, avatarSize: Dp, modifier: Modifier = Modifier) {
    val initials = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }
    val avatarTint = supportingAccent(Tile, Accent)
    Box(modifier.size(avatarSize).clip(CircleShape).background(Tile), contentAlignment = Alignment.Center) {
        if (photo != null) {
            Image(remember(photo) { photo.asImageBitmap() }, contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else if (initials.isNotEmpty()) {
            Text(initials, color = avatarTint, fontFamily = PrimaryFontFamily, fontWeight = FontWeight.Medium,
                fontSize = (avatarSize.value * .34f).sp, maxLines = 1, overflow = TextOverflow.Clip)
        } else {
            Icon(ModernIcons.Profile, null, tint = avatarTint, modifier = Modifier.size(avatarSize * .48f))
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
        Text(profile.displayName, Modifier.weight(1f), color = Ink, fontFamily = PrimaryFontFamily,
            fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun ProfileScreen(
    store: LocalProfileStore, profile: LocalProfile, savedPhoto: Bitmap?, intro: Boolean,
    onSave: (LocalProfile, Boolean) -> Unit, onBack: () -> Unit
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
    var socialLinks by rememberSaveable { mutableStateOf(ArrayList(profile.socialLinks)) }
    var bloodMenu by remember { mutableStateOf(false) }
    var replacement by remember { mutableStateOf<Bitmap?>(null) }
    var photoChanged by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val feedback = remember { SnackbarHostState() }
    val photo = if (photoChanged) replacement else savedPhoto
    var visible by remember { mutableStateOf(!intro) }
    val draft = profile.copy(name = name, email = email, phone = phone, bloodGroup = bloodGroup,
        emergencyName = emergencyName, emergencyPhone = emergencyPhone, socialLinks = socialLinks)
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

    fun save(skip: Boolean = false, qrSelection: Set<String>? = null, qrOnly: Boolean = false, onSaved: () -> Unit = {}) {
        if (busy) return
        val source = if (qrOnly) profile else draft
        val updated = if (qrSelection == null) source else source.copy(
            qrEnabled = qrSelection.isNotEmpty(), qrFields = qrSelection
        )
        if (!skip && (updated.profileQrPayload()?.toByteArray(Charsets.UTF_8)?.size ?: 0) > 2800) {
            error = "The QR code has too much information. Share fewer fields or shorter links."
            return
        }
        focus.clearFocus()
        busy = true
        feedback.currentSnackbarData?.dismiss()
        error = null
        scope.launch {
            try {
                val saved = if (qrOnly && qrSelection != null) store.saveQrSelection(qrSelection)
                else store.save(if (skip) profile else updated, replacement, !skip && photoChanged)
                runCatching { ProfileQrWidget.refresh(context) }
                if (!qrOnly) {
                    photoChanged = false
                    replacement = null
                }
                onSave(saved, intro && qrSelection == null)
                if (!intro && qrSelection == null) scope.launch {
                    feedback.showSnackbar("Profile saved", duration = SnackbarDuration.Short)
                }
                onSaved()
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
    val glass = LocalHomeGlass.current
    Box(Modifier.fillMaxSize().dayHomeBackground(), contentAlignment = Alignment.TopCenter) {
        if (glass) {
            Box(Modifier.matchParentSize()) { HomeWallpaper(LocalGlassWallpaper.current, glassHome = true) }
        }
        AnimatedVisibility(
            visible,
            modifier = Modifier.safeDrawingPadding().imePadding(),
            enter = fadeIn() + slideInVertically { it / 12 }
        ) {
            Column(Modifier.widthIn(max = 440.dp).fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(start = PageHorizontalInset, end = PageHorizontalInset, top = PageControlsTopPadding, bottom = 14.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StandardPageTitle(
                            if (intro) "← WELCOME" else "← BACK",
                            { if (!busy) onBack() },
                            if (intro) "Make it yours" else "Your profile"
                        )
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
                                ThreadDropdownMenu(expanded = bloodMenu, onDismissRequest = { bloodMenu = false }) {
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
                                ProfileSocialLinks(socialLinks, !busy) { socialLinks = ArrayList(it) }
                            }
                        }
                    }
                    ThreadFeedbackHost(feedback,
                        Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 12.dp))
                }
                Column(Modifier.fillMaxWidth().padding(start = 26.dp, end = 26.dp, top = 14.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    error?.let { BodyCaption(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Accent)
                    if (intro) {
                        FActionButton("Continue", Modifier.fillMaxWidth(), enabled = !busy) { save() }
                        HapticTextButton(enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally),
                            onClick = { save(skip = true) }) {
                            Text("Skip for now", color = Muted, fontFamily = PrimaryFontFamily, fontSize = 13.sp)
                        }
                    } else {
                        val hasQr = remember(profile) { profile.profileQrPayload() != null }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ProfileQrActions(profile, draft, busy, error, clearError = { error = null },
                                trigger = { openQr ->
                                    FActionButton(if (hasQr) "View QR" else "Generate QR", Modifier.weight(1f),
                                        primary = false, icon = ModernIcons.ProfileQr, enabled = !busy) {
                                        focus.clearFocus()
                                        openQr()
                                    }
                                },
                                onUpdate = { fields, done -> save(qrSelection = fields, qrOnly = true, onSaved = done) }
                            ) { fields, done -> save(qrSelection = fields, onSaved = done) }
                            FActionButton("Save profile", Modifier.weight(1f), icon = ModernIcons.Save,
                                enabled = !busy) { save() }
                        }
                    }
                }
            }
        }
    }
}
