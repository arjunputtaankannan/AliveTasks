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

internal enum class SecretKind(val label: String) {
    LOGIN("Login"), API_KEY("API key"), CUSTOM("Custom"), EMAIL("Email"), CARD("Card"),
    WEBSITE("Website"), WIFI("Wi-Fi"), DATABASE("Database"), SECURITY("Security"), PHONE("Phone")
}

internal const val NO_GROUP_COLOR = -1
internal data class SecretGroup(val id: String, val name: String, val symbol: String, val color: Int,
    val colorHex: String? = null)

internal data class VaultContents(
    val pairs: List<VaultSecret> = emptyList(),
    val groups: List<SecretGroup> = emptyList(),
    val tabOrder: List<String> = emptyList()
) {
    fun removeGroup(id: String): VaultContents {
        require(id.isNotEmpty() && groups.any { it.id == id })
        return copy(
            pairs = pairs.map { if (it.groupId == id) it.copy(groupId = "") else it },
            groups = groups.filterNot { it.id == id },
            tabOrder = tabOrder - id
        )
    }

    fun purgeExpired(now: Long) = copy(pairs = pairs.filter {
        it.deletedAt == 0L || now - it.deletedAt < SecretVaultStore.RetentionMillis
    })
}

internal enum class FieldType(val label: String) {
    USERNAME("Username"), PASSWORD("Password"), WEBSITE("Website"), NOTES("Notes"),
    KEY("Key"), VALUE("Value"), EMAIL("Email"), CONTACT("Contact");

    val sensitive get() = this == PASSWORD || this == VALUE
    val identifier get() = this == USERNAME || this == KEY

    companion object {
        fun defaults() = listOf(USERNAME, PASSWORD, WEBSITE, NOTES).map { SecretField(it) }
    }
}

internal data class SecretField(
    val type: FieldType, val value: String = "", val displayName: String = "",
    // Stable while editing, including when two identical fields trade places.
    val editorId: String = java.util.UUID.randomUUID().toString()
)

internal data class VaultSecret(
    val id: String,
    val name: String,
    val kind: SecretKind,
    val fields: List<SecretField>,
    val pinned: Boolean = false,
    val groupId: String = "",
    val deletedAt: Long = 0L
)

internal object SecretVaultStore {
    const val RetentionMillis = 30L * 86_400_000L
    const val SessionMillis = 90_000L
    private const val Provider = "AndroidKeyStore"
    private const val Alias = "AliveTasksSecretVaultV1"
    private const val CipherName = "AES/GCM/NoPadding"
    private const val Version: Byte = 1
    private const val IvSize = 12

    fun hasLegacyVault(context: Context) = legacyFile(context).baseFile.exists()

    @Synchronized
    fun read(context: Context, key: SecretKey): VaultContents {
        var migrated = false
        val all = parse(decrypt(key, vaultFile(context).readFully())) { migrated = true }
        val current = all.purgeExpired(System.currentTimeMillis())
        if (migrated || all.pairs.size != current.pairs.size) write(context, key, current)
        return current
    }

    @Synchronized
    fun readLegacy(context: Context): VaultContents =
        parse(decrypt(getLegacyKey(), legacyFile(context).readFully()))

    fun removeLegacy(context: Context) = legacyFile(context).delete()

    private fun parse(bytes: ByteArray, onMigration: () -> Unit = {}): VaultContents {
        val json = try { bytes.toString(Charsets.UTF_8) } finally { bytes.fill(0) }
        // Earlier versions stored the records directly in an array.
        val root = if (json.trimStart().startsWith("[")) null else JSONObject(json)
        val records = root?.getJSONArray("pairs") ?: JSONArray(json)
        val groups = root?.getJSONArray("groups") ?: JSONArray()
        val pairs = buildList {
            for (index in 0 until records.length()) {
                val record = records.getJSONObject(index)
                // Only remove examples explicitly marked by older vault versions.
                if (record.optBoolean("sample")) {
                    onMigration()
                    continue
                }
                val kind = SecretKind.valueOf(record.getString("kind"))
                val entry = VaultSecret(
                    id = record.getString("id"), name = record.getString("name").ifBlank { kind.label },
                    kind = kind, fields = emptyList(), pinned = record.optBoolean("pinned"),
                    groupId = record.optString("groupId"), deletedAt = record.optLong("deletedAt")
                )
                if (record.has("orderedFields")) {
                    val ordered = record.getJSONArray("orderedFields")
                    add(entry.copy(fields = List(ordered.length()) { i ->
                        val f = ordered.getJSONObject(i)
                        SecretField(FieldType.valueOf(f.getString("type")), f.getString("value"), f.optString("displayName"))
                    }))
                    continue
                }
                // Old arrays hold a set of pairs, not a sequence of fields in one pair.
                val old = record.getJSONArray("fields")
                require(old.length() > 0)
                for (i in 0 until old.length()) {
                    val f = old.getJSONObject(i)
                    val login = f.optBoolean("pair") && kind in listOf(SecretKind.LOGIN, SecretKind.EMAIL, SecretKind.WEBSITE)
                    val fields = listOf(
                        SecretField(if (login) FieldType.USERNAME else FieldType.KEY, f.getString("label")),
                        SecretField(if (login) FieldType.PASSWORD else FieldType.VALUE, f.getString("value")),
                        SecretField(FieldType.WEBSITE, f.optString("website")),
                        SecretField(FieldType.NOTES, f.optString("notes")),
                        SecretField(FieldType.WEBSITE, record.optString("website")),
                        SecretField(FieldType.NOTES, record.optString("notes"))
                    ).filter { it.value.isNotEmpty() }
                    add(entry.copy(id = if (i == 0) entry.id else "${entry.id}/$i", fields = fields,
                        name = if (old.length() == 1) entry.name else "${entry.name} · ${i + 1}"))
                }
            }
        }
        val tabs = root?.optJSONArray("tabOrder") ?: JSONArray()
        val removed = mutableSetOf<String>()
        val retained = buildList {
            for (index in 0 until groups.length()) {
                val g = groups.getJSONObject(index)
                val id = g.getString("id")
                if (g.optBoolean("sample")) {
                    onMigration()
                    // Personal pairs, including those in the bin, keep their group.
                    if (pairs.none { it.groupId == id }) {
                        removed.add(id)
                        continue
                    }
                }
                add(SecretGroup(id, g.getString("name"), g.optString("symbol"), g.optInt("color", NO_GROUP_COLOR),
                    g.optString("colorHex", "").ifBlank { null }))
            }
        }
        return VaultContents(pairs, retained, List(tabs.length()) { tabs.getString(it) }.filterNot { it in removed })
    }

    private fun serialize(contents: VaultContents): String {
        val records = JSONArray()
        val groups = JSONArray()
        contents.groups.forEach { group ->
            groups.put(JSONObject().put("id", group.id).put("name", group.name)
                .put("symbol", group.symbol).put("color", group.color).put("colorHex", group.colorHex))
        }
        contents.pairs.forEach { entry ->
            val fields = JSONArray()
            entry.fields.forEach { field ->
                fields.put(JSONObject().put("type", field.type.name).put("value", field.value)
                    .put("displayName", field.displayName))
            }
            records.put(JSONObject().put("id", entry.id).put("name", entry.name)
                .put("kind", entry.kind.name).put("orderedFields", fields)
                .put("pinned", entry.pinned)
                .put("groupId", entry.groupId).put("deletedAt", entry.deletedAt))
        }
        return JSONObject().put("format", "alive-secrets-v1").put("pairs", records).put("groups", groups)
            .put("tabOrder", JSONArray(contents.tabOrder)).toString()
    }

    fun createBackup(contents: VaultContents, passphrase: String): ByteArray =
        VaultCryptoManager.encryptVaultPayload(serialize(contents), passphrase)

    fun readBackup(encrypted: ByteArray, passphrase: String): VaultContents {
        val json = VaultCryptoManager.decryptVaultPayload(encrypted, passphrase)
        require(JSONObject(json).optString("format") == "alive-secrets-v1")
        return parse(json.toByteArray(Charsets.UTF_8))
    }

    @Synchronized
    fun write(context: Context, key: SecretKey, contents: VaultContents) {
        val bytes = serialize(contents).toByteArray(Charsets.UTF_8)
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
