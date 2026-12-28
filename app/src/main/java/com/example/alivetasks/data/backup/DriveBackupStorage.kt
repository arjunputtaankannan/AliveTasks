package com.example.alivetasks.data.backup

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

internal enum class BackupDrive(val label: String) {
    Google("Google Drive"), Microsoft("OneDrive")
}

internal data class DriveAccount(val id: String, val label: String)
internal data class DriveBackupFile(val id: String, val name: String, val date: Instant)
internal class DriveAuthorizationRequired : Exception()
internal class DriveRequestFailed(val status: Int) : IOException("Drive request failed ($status).")

internal class DriveBackupStorage(private val drive: BackupDrive, private val token: String) {
    private val google = drive == BackupDrive.Google
    private data class Response(val bytes: ByteArray, val location: String?) {
        fun json() = JSONObject(bytes.toString(Charsets.UTF_8))
    }

    suspend fun account(): DriveAccount {
        if (google) {
            val user = request("$GoogleApi/about?fields=user(permissionId,emailAddress,displayName)").json().getJSONObject("user")
            return DriveAccount(user.getString("permissionId"), user.optString("emailAddress").ifBlank {
                user.optString("displayName", drive.label)
            })
        }
        val root = root()
        val id = root.optJSONObject("parentReference")?.optString("driveId").orEmpty().ifBlank { root.getString("id") }
        val label = root.optJSONObject("createdBy")?.optJSONObject("user")?.optString("displayName").orEmpty()
        return DriveAccount(id, label.ifBlank { drive.label })
    }

    suspend fun list(prefix: String = FilePrefix): List<DriveBackupFile> {
        val files = mutableListOf<DriveBackupFile>()
        val googleList = "$GoogleApi/files?spaces=appDataFolder&pageSize=100" +
            "&fields=nextPageToken,files(id,name,createdTime)&q=" +
            Uri.encode("name contains '$prefix' and trashed = false")
        var next: String? = if (google) googleList
        else "$Graph/me/drive/items/${Uri.encode(rootId())}/children?%24select=id,name,createdDateTime,file"
        while (next != null) {
            val page = request(next).json()
            val entries = page.getJSONArray(if (google) "files" else "value")
            for (index in 0 until entries.length()) {
                val entry = entries.getJSONObject(index)
                val name = entry.getString("name")
                if (!name.startsWith(prefix) || !name.endsWith(".alivevault")) continue
                if (!google && !entry.has("file")) continue
                val date = Instant.parse(entry.getString(if (google) "createdTime" else "createdDateTime"))
                files += DriveBackupFile(entry.getString("id"), name, date)
            }
            next = if (google) page.optString("nextPageToken").takeIf { it.isNotBlank() }
                ?.let { "$googleList&pageToken=${Uri.encode(it)}" }
            else page.optString("@odata.nextLink").takeIf { it.isNotBlank() }
        }
        return files.sortedByDescending { it.date }
    }

    suspend fun upload(name: String, bytes: ByteArray) {
        if (google) {
            val metadata = JSONObject().put("name", name).put("parents", org.json.JSONArray().put("appDataFolder"))
            val session = request(
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable",
                "POST", metadata.toString().toByteArray(), "application/json",
                headers = mapOf("X-Upload-Content-Type" to "application/octet-stream",
                    "X-Upload-Content-Length" to bytes.size.toString())
            )
            request(requireNotNull(session.location), "PUT", bytes, "application/octet-stream")
        } else {
            request("$Graph/me/drive/items/${Uri.encode(rootId())}:/${Uri.encode(name)}:/content",
                "PUT", bytes, "application/octet-stream")
        }
    }

    suspend fun download(file: DriveBackupFile): ByteArray {
        val id = Uri.encode(file.id)
        if (google) return request("$GoogleApi/files/$id?alt=media").bytes
        val response = request("$Graph/me/drive/items/$id/content", allowRedirect = true)
        return response.location?.let { request(it, authenticated = false).bytes } ?: response.bytes
    }

    suspend fun delete(file: DriveBackupFile) {
        val id = Uri.encode(file.id)
        request(if (google) "$GoogleApi/files/$id" else "$Graph/me/drive/items/$id", "DELETE")
    }

    private suspend fun root() =
        request("$Graph/me/drive/special/approot?%24select=id,parentReference,createdBy").json()

    private suspend fun rootId() = root().getString("id")

    private suspend fun request(
        url: String, method: String = "GET", body: ByteArray? = null, type: String? = null,
        headers: Map<String, String> = emptyMap(), authenticated: Boolean = true, allowRedirect: Boolean = false
    ): Response = withContext(Dispatchers.IO) {
        val endpoint = URL(url)
        require(endpoint.protocol == "https" && endpoint.userInfo == null)
        if (authenticated) {
            val host = endpoint.host
            require(if (google) host == "www.googleapis.com" else host == "graph.microsoft.com")
        }
        val connection = endpoint.openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.requestMethod = method
            connection.connectTimeout = 20_000
            connection.readTimeout = 60_000
            if (authenticated) connection.setRequestProperty("Authorization", "Bearer $token")
            headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", requireNotNull(type))
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
            }
            val code = connection.responseCode
            val location = connection.getHeaderField("Location")
            if (allowRedirect && code in 300..399 && location != null) return@withContext Response(byteArrayOf(), location)
            if (code == 401 && authenticated) throw DriveAuthorizationRequired()
            if (code !in 200..299) throw DriveRequestFailed(code)
            val bytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(output.size() + count <= 32 * 1024 * 1024)
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            Response(bytes, location)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val FilePrefix = "AliveTasks_Backup_"
        private const val GoogleApi = "https://www.googleapis.com/drive/v3"
        private const val Graph = "https://graph.microsoft.com/v1.0"
    }
}
