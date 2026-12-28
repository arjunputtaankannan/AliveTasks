package com.example.alivetasks.data.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.crypto.SecretVaultStore
import com.example.alivetasks.data.crypto.VaultContents
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit

internal class CloudBackups(context: Context) {
    private val context = context.applicationContext
    val store = CloudBackupStore(this.context)
    val auth = CloudBackupAuthorization(this.context)
    private val manager by lazy { DataBackupManager(this.context, AppDatabase.getDatabase(this.context)) }
    private val notifications = BackupNotifications(this.context)

    suspend fun connect(
        drive: BackupDrive, token: String, authorization: String? = null, googleEmail: String? = null
    ) = transaction {
        val account = DriveBackupStorage(drive, token).account()
        store.connect(drive, if (googleEmail == null) account else account.copy(label = googleEmail), authorization)
        schedule(store.settings()?.daily == true)
    }

    suspend fun disconnect() = transaction {
        store.clear()
        schedule(false)
    }

    suspend fun setDaily(passphrase: String?) = transaction {
        if (passphrase != null) checkNotNull(store.settings())
        store.setDailyPassphrase(passphrase)
        schedule(passphrase != null)
    }

    suspend fun list(): List<DriveBackupFile> = transaction { storage().list() }

    suspend fun restore(file: DriveBackupFile, passphrase: String): String = transaction {
        val storage = storage()
        val bytes = storage.download(file)
        manager.restorePortableBackup(bytes, passphrase)
    }

    suspend fun listSecrets(): List<DriveBackupFile> = transaction { storage().list(SecretsPrefix) }

    suspend fun backupSecrets(contents: VaultContents, passphrase: String) = transaction {
        val storage = storage()
        val encrypted = SecretVaultStore.createBackup(contents, passphrase)
        storage.upload(backupName(SecretsPrefix), encrypted)
        prune(storage, SecretsPrefix)
    }

    suspend fun restoreSecrets(file: DriveBackupFile, passphrase: String): VaultContents = transaction {
        SecretVaultStore.readBackup(storage().download(file), passphrase)
    }

    suspend fun backup(passphrase: String? = null) = transaction {
        val password = passphrase ?: store.dailyPassphrase() ?: return@transaction
        val settings = checkNotNull(store.settings())
        try {
            notifications.progress("Preparing encrypted backup…")
            val storage = storage()
            val encrypted = manager.createPortableBackup(password)
            notifications.progress("Uploading to ${settings.drive.label}…")
            storage.upload(backupName(DriveBackupStorage.FilePrefix), encrypted)
            store.record("Backup uploaded to ${settings.drive.label}.", backedUp = true)
            notifications.complete("Backup uploaded to ${settings.drive.label}.")
            prune(storage, DriveBackupStorage.FilePrefix)
        } catch (cancelled: CancellationException) {
            notifications.clear()
            throw cancelled
        } catch (failure: Exception) {
            val message = if (failure is DriveAuthorizationRequired) "Reconnect ${settings.drive.label} to resume backups."
                else "Backup couldn’t reach ${settings.drive.label} or save the file. Try again."
            store.record(message)
            notifications.complete(message)
            throw failure
        }
    }

    private fun backupName(prefix: String) =
        "$prefix${Instant.now().toEpochMilli()}_${UUID.randomUUID()}.alivevault"

    private suspend fun prune(storage: DriveBackupStorage, prefix: String) {
        try {
            storage.list(prefix).drop(3).forEach { storage.delete(it) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Retention can be retried later. The newly uploaded backup is already available.
        }
    }

    private suspend fun storage(): DriveBackupStorage {
        val settings = store.settings() ?: throw DriveAuthorizationRequired()
        val token = when (settings.drive) {
            BackupDrive.Google -> {
                try {
                    auth.googleToken(auth.authorizeGoogle(settings.account.label.takeIf { '@' in it }))
                } catch (failure: ApiException) {
                    if (failure.statusCode in setOf(4, 10, 17)) throw DriveAuthorizationRequired()
                    throw failure
                }
            }
            BackupDrive.Microsoft -> {
                val persisted = store.microsoftAuth() ?: throw DriveAuthorizationRequired()
                val (accessToken, updated) = auth.microsoftToken(persisted)
                if (updated != persisted) store.updateMicrosoftAuth(updated)
                accessToken
            }
        }
        return DriveBackupStorage(settings.drive, token).also {
            if (it.account().id != settings.account.id) throw DriveAuthorizationRequired()
        }
    }

    fun restoreDailySchedule() {
        if (store.settings()?.daily == true) schedule(true)
    }

    private fun schedule(enabled: Boolean) {
        val work = WorkManager.getInstance(context)
        if (!enabled) {
            work.cancelUniqueWork(WorkName)
            return
        }
        val request = PeriodicWorkRequestBuilder<DailyCloudBackupWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        work.enqueueUniquePeriodicWork(WorkName, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private suspend fun <T> transaction(block: suspend () -> T): T =
        withContext(Dispatchers.IO) { operations.withLock { block() } }

    companion object {
        const val WorkName = "alive_daily_cloud_backup"
        private const val SecretsPrefix = "AliveSecrets_Backup_"
        private val operations = Mutex()
    }
}

class DailyCloudBackupWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val backups = CloudBackups(applicationContext)
        return try {
            backups.backup()
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: DriveRequestFailed) {
            if (failure.status == 429 || failure.status >= 500) Result.retry() else Result.failure()
        } catch (_: IOException) {
            Result.retry()
        } catch (_: Exception) {
            Result.failure()
        }
    }
}
