package com.example.alivetasks.data.profile

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

internal data class ProfileQrField(val id: String, val label: String, val website: Boolean = false) {
    companion object {
        val NAME = ProfileQrField("NAME", "Name")
        val EMAIL = ProfileQrField("EMAIL", "Email")
        val PHONE = ProfileQrField("PHONE", "Cell number")
        val BLOOD_GROUP = ProfileQrField("BLOOD_GROUP", "Blood group")
        val EMERGENCY_NAME = ProfileQrField("EMERGENCY_NAME", "Emergency contact name")
        val EMERGENCY_PHONE = ProfileQrField("EMERGENCY_PHONE", "Emergency contact number")
    }
}

internal fun LocalProfile.availableQrFields(): Map<ProfileQrField, String> = linkedMapOf(
    ProfileQrField.NAME to name.trim(),
    ProfileQrField.EMAIL to email.trim(),
    ProfileQrField.PHONE to phone.trim(),
    ProfileQrField.BLOOD_GROUP to bloodGroup.trim(),
    ProfileQrField.EMERGENCY_NAME to emergencyName.trim(),
    ProfileQrField.EMERGENCY_PHONE to emergencyPhone.trim()
).apply {
    socialLinks.forEach { link ->
        profileSocialUrl(link.url)?.let { put(ProfileQrField(link.id, link.label, website = true), it) }
    }
}.filterValues { it.isNotEmpty() }

internal fun LocalProfile.sharedQrFields(): Map<ProfileQrField, String> =
    availableQrFields().filterKeys { it.id in qrFields }

internal fun LocalProfile.profileQrPayload(): String? {
    val fields = sharedQrFields()
    if (!qrEnabled || fields.isEmpty()) return null

    fun escape(value: String) = value.replace("\\", "\\\\").replace("\r\n", "\n")
        .replace("\r", "\n").replace("\n", "\\n").replace(";", "\\;").replace(",", "\\,")

    return buildList {
        val contactName = fields[ProfileQrField.NAME] ?: "Shared profile"
        add("BEGIN:VCARD")
        add("VERSION:3.0")
        add("FN:" + escape(contactName))
        add("N:" + escape(contactName) + ";;;;")
        fields[ProfileQrField.PHONE]?.let { add("TEL;TYPE=CELL:" + escape(it)) }
        fields[ProfileQrField.EMAIL]?.let { add("EMAIL:" + escape(it)) }
        fields.filterKeys { it.website }.values.distinct().forEach { add("URL:" + it) }
        val emergency = listOfNotNull(fields[ProfileQrField.EMERGENCY_NAME], fields[ProfileQrField.EMERGENCY_PHONE])
            .joinToString(" · ")
        val notes = listOfNotNull(
            fields[ProfileQrField.BLOOD_GROUP]?.let { "Blood group: $it" },
            emergency.takeIf { it.isNotEmpty() }?.let { "Emergency contact: $it" }
        )
        if (notes.isNotEmpty()) add("NOTE:" + escape(notes.joinToString("\n")))
        add("END:VCARD")
    }.joinToString("\r\n", postfix = "\r\n")
}

internal fun profileSocialUrl(value: String): String? {
    val text = value.trim()
    if (text.isEmpty()) return null
    val uri = runCatching { java.net.URI(if ("://" in text) text else "https://$text") }.getOrNull()
        ?: return null
    if (uri.host == null || !uri.scheme.equals("https", ignoreCase = true) &&
        !uri.scheme.equals("http", ignoreCase = true)) return null
    return uri.toASCIIString().takeIf { it.length <= 400 }
}

internal fun renderProfileQr(payload: String, size: Int): Bitmap {
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size,
        mapOf(EncodeHintType.CHARACTER_SET to "UTF-8"))
    val pixels = IntArray(matrix.width * matrix.height) { index ->
        if (matrix[index % matrix.width, index / matrix.width]) Color.BLACK else Color.WHITE
    }
    return Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
}
