package com.example.alivetasks.data.backup

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.alivetasks.data.crypto.SecretVaultStore
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

internal data class CloudBackupSettings(
    val drive: BackupDrive,
    val account: DriveAccount,
    val daily: Boolean,
    val lastBackup: Long?,
    val message: String?
)

internal class CloudBackupStore(context: Context) {
    val preferences = context.getSharedPreferences("cloud_backup", Context.MODE_PRIVATE)

    fun settings(): CloudBackupSettings? {
        val drive = BackupDrive.entries.firstOrNull { it.name == preferences.getString("drive", null) } ?: return null
        val id = preferences.getString("account_id", null) ?: return null
        return CloudBackupSettings(drive, DriveAccount(id, preferences.getString("account_label", null) ?: drive.label),
            preferences.contains("daily_passphrase"), preferences.getLong("last_backup", 0L).takeIf { it > 0L },
            preferences.getString("message", null))
    }

    fun connect(drive: BackupDrive, account: DriveAccount, auth: String?) {
        val edit = preferences.edit()
        if (settings()?.let { it.drive == drive && it.account.id == account.id } != true) edit.clear()
        edit.putString("drive", drive.name).putString("account_id", account.id).putString("account_label", account.label)
        edit.putString("microsoft_auth", auth?.let(::seal)).remove("message")
        check(edit.commit())
    }

    fun microsoftAuth(): String? = read("microsoft_auth")
    fun updateMicrosoftAuth(value: String) {
        check(preferences.edit().putString("microsoft_auth", seal(value)).commit())
    }

    fun dailyPassphrase(): String? = read("daily_passphrase")
    fun setDailyPassphrase(value: String?) {
        check(preferences.edit().putString("daily_passphrase", value?.let(::seal)).commit())
    }

    fun record(message: String, backedUp: Boolean = false) {
        val edit = preferences.edit().putString("message", message)
        if (backedUp) edit.putLong("last_backup", System.currentTimeMillis())
        edit.apply()
    }

    fun clear() {
        check(preferences.edit().clear().commit())
    }

    private fun seal(value: String) = Base64.encodeToString(
        SecretVaultStore.encrypt(key(), value.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP
    )

    private fun read(field: String): String? = preferences.getString(field, null)?.let {
        SecretVaultStore.decrypt(key(), Base64.decode(it, Base64.NO_WRAP)).toString(Charsets.UTF_8)
    }

    private fun key(): SecretKey = synchronized(KeyAlias) {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KeyAlias, null) as? SecretKey) ?: KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
        ).run {
            init(KeyGenParameterSpec.Builder(KeyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
            generateKey()
        }
    }

    private companion object {
        const val KeyAlias = "alivetasks_cloud_backup_credentials"
    }
}
