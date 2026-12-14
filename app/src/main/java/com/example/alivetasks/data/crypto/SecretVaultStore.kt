package com.example.alivetasks.data.crypto

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal enum class SecretKind(val label: String, val fields: List<String>) {
    LOGIN("Login", listOf("")),
    API_KEY("API key", listOf("API key")),
    CUSTOM("Custom", listOf(""))
}

internal data class SecretField(val label: String, val value: String = "", val website: String = "", val notes: String = "",
    val legacyField: Boolean = false)

internal data class VaultSecret(
    val id: String,
    val name: String,
    val kind: SecretKind,
    val fields: List<SecretField>,
    val website: String = "",
    val notes: String = "",
    val pinned: Boolean = false
)

internal object SecretVaultStore {
    const val SessionMillis = 90_000L
    private const val Provider = "AndroidKeyStore"
    private const val Alias = "AliveTasksSecretVaultV1"
    private const val CipherName = "AES/GCM/NoPadding"
    private const val Version: Byte = 1
    private const val IvSize = 12

    fun hasLegacyVault(context: Context) = legacyFile(context).baseFile.exists()

    @Synchronized
    fun read(context: Context, key: SecretKey): List<VaultSecret> =
        parse(decrypt(key, vaultFile(context).readFully()))

    @Synchronized
    fun readLegacy(context: Context): List<VaultSecret> =
        parse(decrypt(getLegacyKey(), legacyFile(context).readFully()))

    fun removeLegacy(context: Context) = legacyFile(context).delete()

    private fun parse(bytes: ByteArray): List<VaultSecret> {
        val records = try { JSONArray(bytes.toString(Charsets.UTF_8)) } finally { bytes.fill(0) }
        return List(records.length()) { index ->
            val record = records.getJSONObject(index)
            val fields = record.getJSONArray("fields")
            require(fields.length() > 0)
            VaultSecret(
                id = record.getString("id"), name = record.getString("name"),
                kind = SecretKind.valueOf(record.getString("kind")),
                fields = List(fields.length()) { i ->
                    val field = fields.getJSONObject(i)
                    SecretField(field.getString("label"), field.getString("value"),
                        field.optString("website"), field.optString("notes"),
                        legacyField = !field.optBoolean("pair", false))
                },
                website = record.optString("website"), notes = record.optString("notes"),
                pinned = record.optBoolean("pinned")
            )
        }
    }

    @Synchronized
    fun write(context: Context, key: SecretKey, entries: List<VaultSecret>) {
        val records = JSONArray()
        entries.forEach { entry ->
            val fields = JSONArray()
            entry.fields.forEach { field ->
                fields.put(JSONObject().put("label", field.label).put("value", field.value)
                    .put("pair", !field.legacyField).put("website", field.website).put("notes", field.notes))
            }
            records.put(JSONObject().put("id", entry.id).put("name", entry.name)
                .put("kind", entry.kind.name).put("fields", fields).put("website", entry.website)
                .put("notes", entry.notes).put("pinned", entry.pinned))
        }
        val bytes = records.toString().toByteArray(Charsets.UTF_8)
        val encoded = try { encrypt(key, bytes) } finally { bytes.fill(0) }
        val file = vaultFile(context)
        val stream = file.startWrite()
        try {
            stream.write(encoded)
            stream.fd.sync()
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }

    fun encrypt(key: SecretKey, bytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(CipherName)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(byteArrayOf(Version))
        check(cipher.iv.size == IvSize)
        return byteArrayOf(Version) + cipher.iv + cipher.doFinal(bytes)
    }

    fun decrypt(key: SecretKey, data: ByteArray): ByteArray {
        require(data.size >= 1 + IvSize + 16 && data[0] == Version)
        val cipher = Cipher.getInstance(CipherName)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, data, 1, IvSize))
        cipher.updateAAD(byteArrayOf(Version))
        return cipher.doFinal(data, 1 + IvSize, data.size - 1 - IvSize)
    }

    private fun vaultFile(context: Context) = AtomicFile(File(context.noBackupFilesDir, "secret-vault.v2"))
    private fun legacyFile(context: Context) = AtomicFile(File(context.noBackupFilesDir, "secret-vault.v1"))

    private fun getLegacyKey(): SecretKey {
        val store = KeyStore.getInstance(Provider).apply { load(null) }
        return store.getKey(Alias, null) as? SecretKey ?: error("Previous vault key is unavailable")
    }
}
