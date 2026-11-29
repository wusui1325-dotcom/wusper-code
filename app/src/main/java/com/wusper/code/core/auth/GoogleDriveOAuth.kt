package com.wusper.code.core.auth

import android.content.Context
import android.net.Uri
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

data class GoogleOAuthTokens(
    val accessToken: String,
    val refreshToken: String
)

object GoogleDriveOAuth {

    const val CLIENT_ID = "918677512083-6kiflgdtofh69k7ftg9ed248322mqcl8.apps.googleusercontent.com"
    const val REDIRECT_SCHEME = "com.googleusercontent.apps.918677512083-6kiflgdtofh69k7ftg9ed248322mqcl8"
    const val REDIRECT_URI = "$REDIRECT_SCHEME:/oauth2redirect"
    private const val SCOPE = "https://www.googleapis.com/auth/drive.readonly https://www.googleapis.com/auth/drive.file"

    private val json = Json { ignoreUnknownKeys = true }
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var pendingCodeVerifier: String? = null

    fun buildAuthUri(): Uri {
        val verifierBytes = ByteArray(48)
        SecureRandom().nextBytes(verifierBytes)
        val verifier = Base64.encodeToString(verifierBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        pendingCodeVerifier = verifier

        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

        return Uri.parse("https://accounts.google.com/o/oauth2/v2/auth")
            .buildUpon()
            .appendQueryParameter("client_id", CLIENT_ID)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("scope", SCOPE)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("access_type", "offline")
            .appendQueryParameter("prompt", "consent")
            .build()
    }

    fun isOAuthRedirect(uri: Uri?): Boolean {
        return uri != null && uri.scheme == REDIRECT_SCHEME
    }

    suspend fun exchangeCodeForTokens(redirectUri: Uri): Result<GoogleOAuthTokens> = withContext(Dispatchers.IO) {
        runCatching {
            val error = redirectUri.getQueryParameter("error")
            require(error.isNullOrBlank()) { "Google OAuth error: $error" }
            val code = redirectUri.getQueryParameter("code")
            require(!code.isNullOrBlank()) { "Missing authorization code" }
            val verifier = pendingCodeVerifier
            require(!verifier.isNullOrBlank()) { "Missing PKCE verifier; please retry Sign In" }

            val form = FormBody.Builder()
                .add("client_id", CLIENT_ID)
                .add("code", code)
                .add("code_verifier", verifier)
                .add("grant_type", "authorization_code")
                .add("redirect_uri", REDIRECT_URI)
                .build()

            val req = Request.Builder()
                .url("https://oauth2.googleapis.com/token")
                .post(form)
                .build()

            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Token exchange failed (${resp.code}): ${raw.take(240)}")
                }
                val obj = json.parseToJsonElement(raw).jsonObject
                val access = obj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val refresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                require(access.isNotBlank()) { "Empty access_token in response" }
                pendingCodeVerifier = null
                GoogleOAuthTokens(accessToken = access, refreshToken = refresh)
            }
        }
    }

    suspend fun refreshAccessToken(refreshToken: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(refreshToken.isNotBlank()) { "No refresh token available" }
            val form = FormBody.Builder()
                .add("client_id", CLIENT_ID)
                .add("refresh_token", refreshToken)
                .add("grant_type", "refresh_token")
                .build()
            val req = Request.Builder()
                .url("https://oauth2.googleapis.com/token")
                .post(form)
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Token refresh failed (${resp.code})")
                }
                val obj = json.parseToJsonElement(raw).jsonObject
                val access = obj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                require(access.isNotBlank()) { "Empty refreshed access_token" }
                access
            }
        }
    }

    /**
     * Clears any stale cached token in Google Play Services (fixes Play Services returning
     * cached expired access tokens on re-login) and requests a fresh token silently.
     */
    fun clearCachedToken(context: Context, staleToken: String) {
        if (staleToken.isBlank()) return
        runCatching { GoogleAuthUtil.clearToken(context, staleToken) }
    }

    fun clearAndRefreshPlayServicesTokenBlocking(context: Context, staleToken: String): String? {
        clearCachedToken(context, staleToken)
        return runCatching {
            val req = AuthorizationRequest.builder()
                .setRequestedScopes(
                    listOf(
                        Scope("https://www.googleapis.com/auth/drive.readonly"),
                        Scope("https://www.googleapis.com/auth/drive.file")
                    )
                )
                .build()
            val res = Tasks.await(Identity.getAuthorizationClient(context).authorize(req), 15, TimeUnit.SECONDS)
            if (!res.hasResolution()) res.accessToken?.takeIf { it.isNotBlank() } else null
        }.getOrNull()
    }
}
