package com.example.alivetasks.data.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object VaultCryptoManager {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS_NOTES = "AliveTasksNotesMasterKey"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH = 128
    private const val GCM_IV_LENGTH = 12

    private const val VAULT_PREFS = "alivetasks_vault_prefs"
    private const val KEY_PIN_HASH = "vault_pin_hash"
    private const val KEY_PIN_SALT = "vault_pin_salt"

    private const val VAULT_HEADER = "ALIVEVAULT"
    private const val VAULT_VERSION: Byte = 1

    // =========================================================================
    // 1. HARDWARE-BACKED AES-256-GCM FOR NOTES
    // =========================================================================

    private fun getOrCreateNotesSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!keyStore.containsAlias(KEY_ALIAS_NOTES)) {
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS_NOTES,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }
        return (keyStore.getEntry(KEY_ALIAS_NOTES, null) as KeyStore.SecretKeyEntry).secretKey
    }

    fun encryptNoteContent(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val secretKey = getOrCreateNotesSecretKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))

            val buffer = ByteBuffer.allocate(1 + iv.size + cipherBytes.size)
            buffer.put(iv.size.toByte())
            buffer.put(iv)
            buffer.put(cipherBytes)
            Base64.encodeToString(buffer.array(), Base64.NO_WRAP)
        } catch (e: Exception) {
            plainText
        }
    }

    fun decryptNoteContent(cipherText: String): String {
        if (cipherText.isEmpty()) return ""
        return try {
            val rawBytes = Base64.decode(cipherText, Base64.NO_WRAP)
            val buffer = ByteBuffer.wrap(rawBytes)
            val ivLength = buffer.get().toInt()
            if (ivLength <= 0 || ivLength > 32 || ivLength > buffer.remaining()) {
                return cipherText // Not encrypted or old format
            }
            val iv = ByteArray(ivLength)
            buffer.get(iv)
            val cipherBytes = ByteArray(buffer.remaining())
            buffer.get(cipherBytes)

            val secretKey = getOrCreateNotesSecretKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
            val plainBytes = cipher.doFinal(cipherBytes)
            String(plainBytes, StandardCharsets.UTF_8)
        } catch (e: Exception) {
            cipherText // Fallback to raw text if not encrypted
        }
    }

    // =========================================================================
    // 2. VAULT PIN MANAGEMENT
    // =========================================================================

    fun isVaultPinSet(context: Context): Boolean {
        val prefs = context.getSharedPreferences(VAULT_PREFS, Context.MODE_PRIVATE)
        return prefs.contains(KEY_PIN_HASH) && prefs.contains(KEY_PIN_SALT)
    }

    fun setVaultPin(context: Context, pin: String) {
        val prefs = context.getSharedPreferences(VAULT_PREFS, Context.MODE_PRIVATE)
        val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val hash = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    fun verifyVaultPin(context: Context, pin: String): Boolean {
        val prefs = context.getSharedPreferences(VAULT_PREFS, Context.MODE_PRIVATE)
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val expectedHashB64 = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val actualHash = hashPin(pin, salt)
        val actualHashB64 = Base64.encodeToString(actualHash, Base64.NO_WRAP)
        return expectedHashB64 == actualHashB64
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        return md.digest(pin.toByteArray(StandardCharsets.UTF_8))
    }

    // =========================================================================
    // 3. ZERO-KNOWLEDGE .alivevault ARCHIVE (FOR CLOUD BACKUP)
    // =========================================================================

    fun encryptVaultPayload(jsonString: String, passphrase: String): ByteArray {
        // Compress JSON with GZIP first
        val byteOut = ByteArrayOutputStream()
        GZIPOutputStream(byteOut).use { gzip ->
            gzip.write(jsonString.toByteArray(StandardCharsets.UTF_8))
        }
        val compressedBytes = byteOut.toByteArray()

        val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val iv = ByteArray(GCM_IV_LENGTH).apply { SecureRandom().nextBytes(this) }

        val secretKey = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        val cipherBytes = cipher.doFinal(compressedBytes)

        val headerBytes = VAULT_HEADER.toByteArray(StandardCharsets.US_ASCII)
        val outBuffer = ByteBuffer.allocate(
            headerBytes.size + 1 + salt.size + iv.size + cipherBytes.size
        )
        outBuffer.put(headerBytes)
        outBuffer.put(VAULT_VERSION)
        outBuffer.put(salt)
        outBuffer.put(iv)
        outBuffer.put(cipherBytes)
        return outBuffer.array()
    }

    fun decryptVaultPayload(vaultBytes: ByteArray, passphrase: String): String {
        val buffer = ByteBuffer.wrap(vaultBytes)
        val headerBytes = ByteArray(VAULT_HEADER.length)
        buffer.get(headerBytes)
        val header = String(headerBytes, StandardCharsets.US_ASCII)
        if (header != VAULT_HEADER) {
            throw IllegalArgumentException("Invalid file format. Not an AliveTasks Vault file.")
        }
        val version = buffer.get()
        if (version != VAULT_VERSION) {
            throw IllegalArgumentException("Unsupported Vault version: $version")
        }

        val salt = ByteArray(16)
        buffer.get(salt)
        val iv = ByteArray(GCM_IV_LENGTH)
        buffer.get(iv)
        val cipherBytes = ByteArray(buffer.remaining())
        buffer.get(cipherBytes)

        val secretKey = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        val decompressedBytes = cipher.doFinal(cipherBytes)

        // Decompress GZIP
        val byteIn = ByteArrayInputStream(decompressedBytes)
        GZIPInputStream(byteIn).use { gzip ->
            return gzip.bufferedReader(StandardCharsets.UTF_8).readText()
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKey {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65536, 256)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }
}
