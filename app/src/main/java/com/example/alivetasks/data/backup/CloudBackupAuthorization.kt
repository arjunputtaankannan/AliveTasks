package com.example.alivetasks.data.backup

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.alivetasks.BuildConfig
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.common.AccountPicker
import kotlinx.coroutines.tasks.await
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest as BrowserAuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

internal class CloudBackupAuthorization(private val context: Context) {
    fun googleAccountPicker(): Intent = AccountPicker.newChooseAccountIntent(
        AccountPicker.AccountChooserOptions.Builder()
            .setAllowableAccountsTypes(listOf("com.google"))
            .setAlwaysShowAccountPicker(true)
            .build()
    )

    suspend fun authorizeGoogle(email: String? = null, activity: Activity? = null): AuthorizationResult {
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(GoogleScope)))
            .apply { if (email != null) setAccount(Account(email, "com.google")) }.build()
        val client = if (activity == null) Identity.getAuthorizationClient(context)
            else Identity.getAuthorizationClient(activity)
        return client.authorize(request).await()
    }

    fun googleResult(intent: Intent): String = googleToken(
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(intent)
    )

    fun googleToken(result: AuthorizationResult): String {
        if (result.hasResolution() || GoogleScope !in result.grantedScopes) throw DriveAuthorizationRequired()
        return result.accessToken ?: throw DriveAuthorizationRequired()
    }

    fun microsoftIntent(): Intent {
        val clientId = BuildConfig.MICROSOFT_BACKUP_CLIENT_ID
        check(clientId.isNotBlank()) { "OneDrive sign-in needs the AliveTasks Microsoft app registration." }
        val request = BrowserAuthorizationRequest.Builder(
            AuthorizationServiceConfiguration(
                Uri.parse("https://login.microsoftonline.com/consumers/oauth2/v2.0/authorize"),
                Uri.parse("https://login.microsoftonline.com/consumers/oauth2/v2.0/token")
            ),
            clientId, ResponseTypeValues.CODE, Uri.parse(BuildConfig.MICROSOFT_BACKUP_REDIRECT_URI)
        ).setScope("offline_access https://graph.microsoft.com/Files.ReadWrite.AppFolder")
            .setPrompt("select_account")
            .build()
        val service = AuthorizationService(context)
        return try { service.getAuthorizationRequestIntent(request) } finally { service.dispose() }
    }

    suspend fun microsoftResult(intent: Intent): Pair<String, String> {
        val response = AuthorizationResponse.fromIntent(intent)
            ?: throw (AuthorizationException.fromIntent(intent) ?: DriveAuthorizationRequired())
        val service = AuthorizationService(context)
        try {
            return suspendCancellableCoroutine { continuation ->
                service.performTokenRequest(response.createTokenExchangeRequest()) { token, error ->
                    if (token == null || token.accessToken == null) {
                        continuation.resumeWithException(error ?: DriveAuthorizationRequired())
                    } else {
                        val state = AuthState().apply {
                            update(response, null)
                            update(token, null)
                        }
                        continuation.resume(requireNotNull(token.accessToken) to state.jsonSerializeString())
                    }
                }
            }
        } finally {
            service.dispose()
        }
    }

    suspend fun microsoftToken(serialized: String): Pair<String, String> {
        val state = AuthState.jsonDeserialize(serialized)
        val service = AuthorizationService(context)
        try {
            return suspendCancellableCoroutine { continuation ->
                state.performActionWithFreshTokens(service) { token, _, error ->
                    if (token == null) {
                        val failure = if (error?.error == "invalid_grant" || error == null) DriveAuthorizationRequired() else error
                        continuation.resumeWithException(failure)
                    } else continuation.resume(token to state.jsonSerializeString())
                }
            }
        } finally {
            service.dispose()
        }
    }

    private companion object {
        const val GoogleScope = "https://www.googleapis.com/auth/drive.appdata"
    }
}
