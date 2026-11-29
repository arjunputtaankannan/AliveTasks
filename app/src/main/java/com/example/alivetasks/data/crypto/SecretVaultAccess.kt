package com.example.alivetasks.data.crypto

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.ceil

internal object SecretVaultAccess {
    private const val Provider = "AndroidKeyStore"
    private const val PinAlias = "AliveTasksVaultPinBindingV2"
    private const val AndroidAlias = "AliveTasksVaultAndroidUnlockV2"
    private const val PinWrap = "pin_wrap"
    private const val AndroidWrap = "android_wrap"
    private const val Failures = "pin_failures"
    private const val RetryAt = "pin_retry_at"
    private val random = SecureRandom()

    class IncorrectPin(val waitSeconds: Int) : Exception()
    class RetryLater(val seconds: Int) : Exception()

    private fun prefs(context: Context) = context.getSharedPreferences("secret_vault_access_v2", Context.MODE_PRIVATE)
    fun hasPin(context: Context) = prefs(context).contains(PinWrap)
    fun androidEnabled(context: Context) = prefs(context).contains(AndroidWrap)

    @Synchronized
    fun create(context: Context, pin: String, entries: List<VaultSecret>): SecretKey {
        require(pin.length in 6..16 && pin.all { it in '0'..'9' })
        check(!hasPin(context))
        val raw = ByteArray(32).also(random::nextBytes)
        try {
            val key = SecretKeySpec(raw, "AES")
            val salt = ByteArray(16).also(random::nextBytes)
            val useSha256 = Build.VERSION.SDK_INT >= 26
            val wrap = SecretVaultStore.encrypt(pinKey(pin, salt, useSha256, create = true), raw)
            SecretVaultStore.write(context, key, entries)
            val envelope = JSONObject().put("salt", encode(salt)).put("sha256", useSha256).put("wrap", encode(wrap))
            check(prefs(context).edit().putString(PinWrap, envelope.toString()).commit())
            return key
        } finally { raw.fill(0) }
    }

    @Synchronized
    fun unlockPin(context: Context, pin: String): SecretKey {
        val prefs = prefs(context)
        val seconds = ceil((prefs.getLong(RetryAt, 0L) - System.currentTimeMillis()) / 1000.0).toInt()
        if (seconds > 0) throw RetryLater(seconds)
        val data = JSONObject(checkNotNull(prefs.getString(PinWrap, null)))
        val pinKey = pinKey(pin, decode(data.getString("salt")), data.getBoolean("sha256"), create = false)
        val raw = try {
            SecretVaultStore.decrypt(pinKey, decode(data.getString("wrap")))
        } catch (_: AEADBadTagException) {
            val count = (prefs.getInt(Failures, 0) + 1).coerceAtMost(12)
            val wait = if (count < 5) 0 else (30 shl (count - 5)).coerceAtMost(3600)
            check(prefs.edit().putInt(Failures, count).putLong(RetryAt, System.currentTimeMillis() + wait * 1000L).commit())
            throw IncorrectPin(wait)
        }
        try {
            clearFailures(context)
            return SecretKeySpec(raw, "AES")
        } finally { raw.fill(0) }
    }

    @Synchronized
    fun enableAndroid(context: Context, key: SecretKey) {
        val raw = key.encoded
        try {
            val wrap = SecretVaultStore.encrypt(androidKey(create = true), raw)
            check(prefs(context).edit().putString(AndroidWrap, encode(wrap)).commit())
        } finally { raw.fill(0) }
    }

    @Synchronized
    fun disableAndroid(context: Context) {
        check(prefs(context).edit().remove(AndroidWrap).commit())
        keyStore().deleteEntry(AndroidAlias)
    }

    @Synchronized
    fun unlockAndroid(context: Context): SecretKey {
        val wrap = checkNotNull(prefs(context).getString(AndroidWrap, null))
        val raw = SecretVaultStore.decrypt(androidKey(create = false), decode(wrap))
        try {
            clearFailures(context)
            return SecretKeySpec(raw, "AES")
        } finally { raw.fill(0) }
    }

    private fun clearFailures(context: Context) {
        val prefs = prefs(context)
        if (prefs.contains(Failures) || prefs.contains(RetryAt)) {
            check(prefs.edit().remove(Failures).remove(RetryAt).commit())
        }
    }

    private fun pinKey(pin: String, salt: ByteArray, sha256: Boolean, create: Boolean): SecretKey {
        val derived = if (sha256) deriveVaultPinSha256(pin, salt, 600_000) else {
            val chars = pin.toCharArray()
            val spec = PBEKeySpec(chars, salt, 1_300_000, 256)
            chars.fill('\u0000')
            try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
            } finally { spec.clearPassword() }
        }
        try {
            val binding = getKey(PinAlias, create, KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
                KeyGenParameterSpec.Builder(PinAlias, KeyProperties.PURPOSE_SIGN).setKeySize(256))
            val mac = Mac.getInstance("HmacSHA256").apply { init(binding) }
            val bound = mac.doFinal(derived)
            try { return SecretKeySpec(bound, "AES") } finally { bound.fill(0) }
        } finally { derived.fill(0) }
    }

    @Suppress("DEPRECATION")
    private fun androidKey(create: Boolean): SecretKey {
        val spec = KeyGenParameterSpec.Builder(AndroidAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
        if (Build.VERSION.SDK_INT >= 30) {
            spec.setUserAuthenticationParameters(30, KeyProperties.AUTH_DEVICE_CREDENTIAL or KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else spec.setUserAuthenticationValidityDurationSeconds(30)
        return getKey(AndroidAlias, create, KeyProperties.KEY_ALGORITHM_AES, spec)
    }

    private fun keyStore() = KeyStore.getInstance(Provider).apply { load(null) }

    private fun getKey(alias: String, create: Boolean, algorithm: String, builder: KeyGenParameterSpec.Builder): SecretKey {
        (keyStore().getKey(alias, null) as? SecretKey)?.let { return it }
        check(create) { "Vault key is unavailable" }
        return KeyGenerator.getInstance(algorithm, Provider).apply { init(builder.build()) }.generateKey()
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(value: String) = Base64.decode(value, Base64.NO_WRAP)
}


// The vault derives 32 bytes, exactly one PBKDF2-HMAC-SHA256 block.
// Reuse Android's HMAC and its buffers to preserve existing PIN envelopes.
internal fun deriveVaultPinSha256(pin: String, salt: ByteArray, rounds: Int): ByteArray {
    require(rounds > 0)
    val password = pin.toByteArray(Charsets.UTF_8)
    val mac = Mac.getInstance("HmacSHA256")
    try {
        mac.init(SecretKeySpec(password, "HmacSHA256"))
    } finally { password.fill(0) }

    val firstBlock = salt.copyOf(salt.size + 4).apply { this[lastIndex] = 1 }
    val previous = mac.doFinal(firstBlock)
    val derived = previous.copyOf()
    try {
        repeat(rounds - 1) {
            mac.update(previous)
            mac.doFinal(previous, 0)
            for (index in derived.indices) {
                derived[index] = (derived[index].toInt() xor previous[index].toInt()).toByte()
            }
        }
        return derived
    } catch (failure: Exception) {
        derived.fill(0)
        throw failure
    } finally {
        previous.fill(0)
        firstBlock.fill(0)
    }
}
