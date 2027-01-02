package com.example.alivetasks.data.updates

import android.content.Context
import com.example.alivetasks.BuildConfig
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val REPOSITORY = "arjunputtaankannan/AliveTasks"

internal object AppUpdates {
    val source = if (BuildConfig.PLAY_UPDATES) "Google Play" else "GitHub"
    val listing = if (BuildConfig.PLAY_UPDATES) {
        "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
    } else "https://github.com/$REPOSITORY/releases/latest"

    suspend fun check(context: Context): UpdateResult = try {
        withTimeoutOrNull(15_000) {
            if (BuildConfig.PLAY_UPDATES) {
                val info = AppUpdateManagerFactory.create(context.applicationContext).appUpdateInfo.await()
                when (info.updateAvailability()) {
                    UpdateAvailability.UPDATE_AVAILABLE,
                    UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> UpdateResult.Available(info.availableVersionCode())
                    UpdateAvailability.UPDATE_NOT_AVAILABLE -> UpdateResult.Current
                    else -> UpdateResult.Unavailable
                }
            } else withContext(Dispatchers.IO) { checkGitHub() }
        } ?: UpdateResult.Unavailable
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        UpdateResult.Unavailable
    }

    private fun checkGitHub(): UpdateResult {
        val url = URL("https://api.github.com/repos/$REPOSITORY/releases/latest")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5_000
            connection.readTimeout = 7_000
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "AliveTasks/${BuildConfig.VERSION_NAME}")
            return when (connection.responseCode) {
                200 -> connection.inputStream.bufferedReader().use {
                    githubUpdate(JSONObject(it.readText()), BuildConfig.VERSION_CODE)
                }
                404 -> UpdateResult.NoRelease
                403, 429 -> UpdateResult.Limited
                else -> UpdateResult.Unavailable
            }
        } finally {
            connection.disconnect()
        }
    }
}

internal sealed interface UpdateResult {
    data class Available(val code: Int) : UpdateResult
    data object Current : UpdateResult
    data object NoRelease : UpdateResult
    data object Limited : UpdateResult
    data object Unavailable : UpdateResult
}

private val signedApkName = Regex("""AliveTasks-([1-9][0-9]*)\.apk""")

internal fun githubUpdate(release: JSONObject, installed: Int): UpdateResult {
    if (release.optBoolean("draft") || release.optBoolean("prerelease")) return UpdateResult.NoRelease
    val assets = release.optJSONArray("assets") ?: return UpdateResult.Unavailable
    val code = (0 until assets.length()).mapNotNull { index ->
        val asset = assets.optJSONObject(index) ?: return@mapNotNull null
        if (asset.optString("state") != "uploaded" || asset.optLong("size") <= 0) return@mapNotNull null
        signedApkName.matchEntire(asset.optString("name"))?.groupValues?.get(1)?.toIntOrNull()
    }.maxOrNull() ?: return UpdateResult.NoRelease
    return if (code > installed) UpdateResult.Available(code) else UpdateResult.Current
}
