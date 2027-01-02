package com.example.alivetasks.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.profile.ProfileSocialLink
import com.example.alivetasks.data.profile.profileSocialUrl
import com.example.alivetasks.ui.common.*
import com.example.alivetasks.ui.icons.ModernIcons
import java.util.UUID

@Composable
internal fun ProfileSocialLinks(
    links: List<ProfileSocialLink>, enabled: Boolean, onChange: (List<ProfileSocialLink>) -> Unit
) {
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var label by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    fun edit(link: ProfileSocialLink?) {
        editing = link?.id ?: UUID.randomUUID().toString()
        label = link?.label.orEmpty()
        url = link?.url.orEmpty()
        error = null
    }

    ProfileSectionTitle("Social links")
    links.forEach { link ->
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .appHapticClickable(enabled = enabled, onClickLabel = "Edit " + link.label) { edit(link) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(link.label, color = Ink, fontFamily = PrimaryFontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis)
                BodyCaption(link.url)
            }
            Icon(ModernIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(16.dp))
        }
        TasksDivider()
    }
    HapticTextButton(enabled = enabled, onClick = { edit(null) }) {
        Icon(ModernIcons.Link, null, tint = Ink, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Add social link", color = Ink, fontFamily = PrimaryFontFamily)
    }

    editing?.let { id ->
        val existing = links.any { it.id == id }
        ThreadAlertDialog(
            onDismissRequest = { editing = null },
            title = { ProfileSectionTitle(if (existing) "Edit social link" else "Add social link") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProfileField("Label (e.g. Instagram)", label, true) { label = it.take(40) }
                    ProfileField("URL", url, true, KeyboardType.Uri) { url = it.take(400) }
                    error?.let { BodyCaption(it) }
                    if (existing) {
                        HapticTextButton(onClick = {
                            onChange(links.filterNot { it.id == id })
                            editing = null
                        }) { Text("Remove link", color = Ink, fontFamily = PrimaryFontFamily) }
                    }
                }
            },
            dismissButton = {
                HapticTextButton(onClick = { editing = null }) { Text("Cancel", color = Muted, fontFamily = PrimaryFontFamily) }
            },
            confirmButton = {
                HapticTextButton(primary = true, onClick = saveLink@{
                    val address = profileSocialUrl(url)
                    if (label.isBlank() || address == null) {
                        error = if (label.isBlank()) "Enter a label for the link." else "Enter a valid web address."
                        return@saveLink
                    }
                    val link = ProfileSocialLink(id, label.trim(), address)
                    onChange(if (existing) links.map { if (it.id == id) link else it } else links + link)
                    editing = null
                }) { Text("Done", color = if (LocalHomeGlass.current) ActionLabel else Ink, fontFamily = PrimaryFontFamily) }
            }
        )
    }
}
