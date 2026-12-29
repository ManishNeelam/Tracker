package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class SupabaseAuthResult<out T> {
    data class Success<T>(val data: T) : SupabaseAuthResult<T>()
    data class Error(val message: String, val isConfigMissing: Boolean = false) : SupabaseAuthResult<Nothing>()
}

class SupabaseAuthClient(
    private val baseUrl: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/'),
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim(),
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val isUrlConfigured: Boolean
        get() = baseUrl.startsWith("https://") && !baseUrl.contains("YOUR_SUPABASE")

    val isKeyConfigured: Boolean
        get() = anonKey.length > 10 && !anonKey.contains("YOUR_SUPABASE")

    val isConfigured: Boolean
        get() = isUrlConfigured && isKeyConfigured

    val configStatusLabel: String
        get() = when {
            isConfigured -> "Supabase Auth Connected"
            !isUrlConfigured && !isKeyConfigured -> "Supabase URL & Key Missing"
            !isUrlConfigured -> "Supabase URL Missing"
            else -> "Supabase ANON_KEY Missing"
        }

    suspend fun signIn(email: String, password: String): SupabaseAuthResult<SupabaseSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext SupabaseAuthResult.Error(
                    message = "Supabase keys aren't configured yet. Launch Demo Mode or add SUPABASE_URL and SUPABASE_ANON_KEY in Secrets.",
                    isConfigMissing = true,
                )
            }
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .toString()

            val request = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=password")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            executeSessionRequest(request, fallbackName = email.substringBefore('@'))
        }

    suspend fun signUp(fullName: String, email: String, password: String): SupabaseAuthResult<SupabaseSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext SupabaseAuthResult.Error(
                    message = "Supabase keys aren't configured yet. Launch Demo Mode or add SUPABASE_URL and SUPABASE_ANON_KEY in Secrets.",
                    isConfigMissing = true,
                )
            }
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .put("data", JSONObject().put("full_name", fullName.trim()))
                .toString()

            val request = Request.Builder()
                .url("$baseUrl/auth/v1/signup")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            executeSessionRequest(request, fallbackName = fullName.trim())
        }

    suspend fun sendPasswordReset(email: String): SupabaseAuthResult<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext SupabaseAuthResult.Error(
                    message = "Supabase keys aren't configured yet. Add SUPABASE_URL and SUPABASE_ANON_KEY in Secrets to send reset emails.",
                    isConfigMissing = true,
                )
            }
            val payload = JSONObject().put("email", email.trim()).toString()
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/recover")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            runCatching {
                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        SupabaseAuthResult.Success(Unit)
                    } else {
                        SupabaseAuthResult.Error(parseErrorMessage(response.body?.string(), response.code))
                    }
                }
            }.getOrElse { ex ->
                SupabaseAuthResult.Error(ex.localizedMessage ?: "Network error while requesting reset link.")
            }
        }

    suspend fun signOut(accessToken: String?) {
        if (!isConfigured || accessToken.isNullOrBlank()) return
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/logout")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            runCatching { httpClient.newCall(request).execute().close() }
        }
    }

    private fun executeSessionRequest(
        request: Request,
        fallbackName: String,
    ): SupabaseAuthResult<SupabaseSession> {
        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@use SupabaseAuthResult.Error(parseErrorMessage(rawBody, response.code))
                }
                val json = JSONObject(rawBody)
                val accessToken = json.optString("access_token")
                val userObj = json.optJSONObject("user")
                val userId = userObj?.optString("id").orEmpty()
                val email = userObj?.optString("email").orEmpty()
                val metaName = userObj?.optJSONObject("user_metadata")?.optString("full_name").orEmpty()

                if (accessToken.isBlank() || userId.isBlank()) {
                    SupabaseAuthResult.Error(
                        "Account created! Please check your email to confirm before signing in."
                    )
                } else {
                    SupabaseAuthResult.Success(
                        SupabaseSession(
                            accessToken = accessToken,
                            userId = userId,
                            email = email,
                            fullName = metaName.ifBlank { fallbackName },
                        )
                    )
                }
            }
        }.getOrElse { ex ->
            SupabaseAuthResult.Error(ex.localizedMessage ?: "Unable to connect to Supabase.")
        }
    }

    private fun parseErrorMessage(rawBody: String?, code: Int): String {
        if (rawBody.isNullOrBlank()) return "Authentication failed (HTTP $code)."
        return runCatching {
            val json = JSONObject(rawBody)
            json.optString("error_description")
                .ifBlank { json.optString("msg") }
                .ifBlank { json.optString("message") }
                .ifBlank { "Authentication failed (HTTP $code)." }
        }.getOrDefault("Authentication failed (HTTP $code).")
    }
}
