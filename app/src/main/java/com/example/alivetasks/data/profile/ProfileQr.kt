package com.example.alivetasks.data.profile

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

internal fun LocalProfile.profileQrPayload(): String? {
    val socialLinks = listOf(linkedIn, instagram, telegram, otherSocialLink)
        .mapNotNull(::profileSocialUrl).distinct()
    if (!qrEnabled || (socialLinks.isEmpty() &&
            listOf(name, email, phone, bloodGroup, emergencyName, emergencyPhone).all { it.isBlank() })) {
        return null
    }

    fun escape(value: String) = value.replace("\\", "\\\\").replace("\r\n", "\n")
        .replace("\r", "\n").replace("\n", "\\n").replace(";", "\\;").replace(",", "\\,")

    return buildList {
        val contactName = name.ifBlank { "Emergency profile" }
        add("BEGIN:VCARD")
        add("VERSION:3.0")
        add("FN:" + escape(contactName))
        add("N:" + escape(contactName) + ";;;;")
        if (phone.isNotBlank()) add("TEL;TYPE=CELL:" + escape(phone))
        if (email.isNotBlank()) add("EMAIL:" + escape(email))
        socialLinks.forEach { add("URL:" + it) }
        val emergency = listOf(emergencyName, emergencyPhone).filter { it.isNotBlank() }.joinToString(" · ")
        val notes = listOfNotNull(
            bloodGroup.takeIf { it.isNotBlank() }?.let { "Blood group: $it" },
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
