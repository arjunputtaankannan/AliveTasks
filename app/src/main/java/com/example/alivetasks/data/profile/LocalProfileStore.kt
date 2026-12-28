package com.example.alivetasks.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.Serializable
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

internal data class ProfileSocialLink(val id: String, val label: String, val url: String) : Serializable

internal data class LocalProfile(
    val name: String,
    val photoFile: String?,
    val setupComplete: Boolean,
    val email: String = "",
    val phone: String = "",
    val bloodGroup: String = "",
    val emergencyName: String = "",
    val emergencyPhone: String = "",
    val qrEnabled: Boolean = false,
    val socialLinks: List<ProfileSocialLink> = emptyList(),
    val qrFields: Set<String> = emptySet()
) {
    val displayName get() = name.ifBlank { "Your profile" }
}

internal class LocalProfileStore(context: Context) {
    private val context = context.applicationContext
    private val prefs = this.context.getSharedPreferences("local_profile", Context.MODE_PRIVATE)
    private val photos = File(this.context.noBackupFilesDir, "profile")

    fun read() = LocalProfile(prefs.getString("name", null).orEmpty(), prefs.getString("photo", null),
        prefs.getBoolean("setup_complete", false),
        prefs.getString("email", null).orEmpty(), prefs.getString("phone", null).orEmpty(),
        prefs.getString("blood_group", null).orEmpty(), prefs.getString("emergency_name", null).orEmpty(),
        prefs.getString("emergency_phone", null).orEmpty(), prefs.getBoolean("qr_enabled", false),
        readSocialLinks())
        .let { profile ->
            val fields = prefs.getStringSet("qr_fields", null)?.toSet()
                ?: if (profile.qrEnabled) profile.availableQrFields().keys.map { it.id }.toSet() else emptySet()
            profile.copy(qrFields = fields)
        }

    private fun readSocialLinks(): List<ProfileSocialLink> {
        val saved = prefs.getString("social_links", null)
        if (saved != null) {
            val array = JSONArray(saved)
            return List(array.length()) { index ->
                val link = array.getJSONObject(index)
                ProfileSocialLink(link.getString("id"), link.getString("label"), link.getString("url"))
            }
        }
        return listOf(
            Triple("LINKEDIN", "LinkedIn", "social_linkedin"),
            Triple("INSTAGRAM", "Instagram", "social_instagram"),
            Triple("TELEGRAM", "Telegram", "social_telegram"),
            Triple("OTHER_LINK", "Other profile", "social_other")
        ).mapNotNull { (id, label, key) ->
            prefs.getString(key, null)?.takeIf { it.isNotBlank() }?.let { ProfileSocialLink(id, label, it) }
        }
    }

    suspend fun readPhoto(profile: LocalProfile): Bitmap? = withContext(Dispatchers.IO) {
        profile.photoFile?.let { BitmapFactory.decodeFile(File(photos, it).absolutePath) }
    }

    suspend fun saveQrSelection(selection: Set<String>): LocalProfile = withContext(Dispatchers.IO) {
        val current = read()
        val ids = current.availableQrFields().keys.map { it.id }.toSet()
        val fields = selection.intersect(ids)
        val updated = current.copy(qrEnabled = fields.isNotEmpty(), qrFields = fields)
        require((updated.profileQrPayload()?.toByteArray(Charsets.UTF_8)?.size ?: 0) <= 2800) {
            "The QR code has too much information. Share fewer fields."
        }
        check(prefs.edit().putBoolean("qr_enabled", updated.qrEnabled).putStringSet("qr_fields", fields).commit())
        updated
    }

    suspend fun loadPhoto(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                val longest = maxOf(width, height)
                if (longest > PhotoSize) {
                    decoder.setTargetSize(
                        maxOf(1, (width.toLong() * PhotoSize / longest).toInt()),
                        maxOf(1, (height.toLong() * PhotoSize / longest).toInt())
                    )
                }
            }
        } else {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            val longest = maxOf(options.outWidth, options.outHeight)
            require(longest > 0)
            options.inJustDecodeBounds = false
            while (longest / options.inSampleSize.coerceAtLeast(1) > PhotoSize * 2) {
                options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
            }
            requireNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) })
        }
    }

    suspend fun save(profile: LocalProfile, photo: Bitmap?, replacePhoto: Boolean): LocalProfile = withContext(Dispatchers.IO) {
        val previous = read()
        var newFile: File? = null
        val nextName = profile.name.trim().take(40)
        val nextPhoto = try {
            if (!replacePhoto) previous.photoFile
            else photo?.let { bitmap ->
                check(photos.isDirectory || photos.mkdirs())
                val file = File(photos, "${UUID.randomUUID()}.jpg")
                newFile = file
                file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
                file.name
            }
        } catch (failure: Exception) {
            newFile?.delete()
            throw failure
        }
        if (!prefs.edit().putString("name", nextName).putString("photo", nextPhoto).putString("email", profile.email.trim()).putString("phone", profile.phone.trim())
                .putString("blood_group", profile.bloodGroup.trim()).putString("emergency_name", profile.emergencyName.trim())
                .putString("emergency_phone", profile.emergencyPhone.trim()).putBoolean("qr_enabled", profile.qrEnabled)
                .putString("social_links", JSONArray().apply {
                    profile.socialLinks.forEach { link ->
                        put(JSONObject().put("id", link.id).put("label", link.label).put("url", link.url))
                    }
                }.toString())
                .remove("social_linkedin").remove("social_instagram").remove("social_telegram").remove("social_other")
                .putStringSet("qr_fields", profile.qrFields.intersect(profile.availableQrFields().keys.map { it.id }.toSet()))
                .putBoolean("setup_complete", true).commit()) {
            newFile?.delete()
            error("Couldn’t save the profile.")
        }
        if (previous.photoFile != nextPhoto) previous.photoFile?.let { File(photos, it).delete() }
        read()
    }

    private companion object {
        const val PhotoSize = 512
    }
}
