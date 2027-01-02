package com.example.alivetasks.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.alivetasks.BuildConfig
import com.example.alivetasks.data.updates.AppUpdates
import com.example.alivetasks.data.updates.UpdateResult
import com.example.alivetasks.ui.common.*

internal val installedVersionLabel =
    "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${AppUpdates.source}"

@Composable
internal fun AppUpdateDialog(dismiss: () -> Unit) {
    val context = LocalContext.current
    val source = AppUpdates.source
    var result by remember { mutableStateOf<UpdateResult?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var openFailed by remember { mutableStateOf(false) }
    LaunchedEffect(attempt) {
        result = AppUpdates.check(context)
    }
    val status = result
    val retry = status == UpdateResult.Unavailable || status == UpdateResult.Limited
    val available = status is UpdateResult.Available
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text(when (status) {
            null -> "Checking for updates…"
            is UpdateResult.Available -> "Update available"
            UpdateResult.Current -> "You’re up to date"
            UpdateResult.NoRelease -> "No public release yet"
            else -> "Couldn’t check for updates"
        }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                BodyCaption(installedVersionLabel)
                when (status) {
                    null -> LinearProgressIndicator(color = PrimaryControlTint)
                    is UpdateResult.Available -> {
                        Text("AliveTasks build ${status.code} is available on $source.")
                        if (BuildConfig.BUILD_TYPE == "debug" || BuildConfig.BUILD_TYPE == "staging") {
                            BodyCaption("This is a test build. A published APK may use a different signing key or app ID.")
                        }
                    }
                    UpdateResult.Current -> Text("No newer build is available from $source.")
                    UpdateResult.NoRelease -> Text("GitHub has no public stable release with a matching AliveTasks APK.")
                    UpdateResult.Limited -> Text("GitHub is limiting requests. Please try again later.")
                    UpdateResult.Unavailable -> Text("Couldn’t reach $source. Check your connection and try again.")
                }
                if (openFailed) Text("No app could open the $source link.", color = RailRed)
            }
        },
        dismissButton = if (available || retry) {
            { HapticTextButton(onClick = dismiss) { Text("Close") } }
        } else null,
        confirmButton = {
            when {
                available -> DialogConfirmButton("Open $source") {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdates.listing)))
                        dismiss()
                    } catch (_: ActivityNotFoundException) {
                        openFailed = true
                    }
                }
                retry -> DialogConfirmButton("Try again") { result = null; attempt++ }
                else -> DialogConfirmButton(if (status == null) "Cancel" else "Close", action = dismiss)
            }
        }
    )
}
