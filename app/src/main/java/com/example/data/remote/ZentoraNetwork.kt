package com.example.data.remote

import android.content.Context
import com.example.BuildConfig
import com.example.data.local.SessionManager
import com.example.data.model.ApiErrorResponse
import com.example.data.model.CheckUsernameRequest
import com.example.data.model.CheckUsernameResponse
import com.example.data.model.LoginOutcome
import com.example.data.model.LoginRequest
import com.example.data.model.MailItem
import com.example.data.model.MarkReadRequest
import com.example.data.model.RegisterRequest
import com.example.data.model.SendMailRequest
import com.example.data.model.UpdateProfileRequest
import com.example.data.model.UserSession
import com.example.data.model.VerifyLoginRequest
import com.google.gson.Gson
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(
        val message: String,
        val httpCode: Int? = null,
        val isUnauthorized: Boolean = false
    ) : ApiResult<Nothing>()
}

class ZentoraRepository private constructor(
    private val api: ZentoraApiService,
    private val sessionManager: SessionManager,
    private val gson: Gson
) {

    suspend fun checkUsername(rawInput: String): ApiResult<CheckUsernameResponse> {
        val cleanUsername = extractCleanUsername(rawInput)
        return when (val result = safeCall { api.checkUsername(CheckUsernameRequest(cleanUsername)) }) {
            is ApiResult.Success -> {
                val body = result.data
                if (body.success) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error(body.error ?: "Unable to verify username.")
                }
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun register(
        firstName: String,
        lastName: String,
        dob: String,
        gender: String,
        username: String,
        password: String,
        securityPin: String?,
        avatar: String?
    ): ApiResult<UserSession> {
        return when (
            val result = safeCall {
                api.register(
                    RegisterRequest(
                        firstName = firstName.trim(),
                        lastName = lastName.trim(),
                        dob = dob.trim(),
                        gender = gender.trim(),
                        username = extractCleanUsername(username),
                        password = password,
                        securityPin = securityPin?.trim()?.takeIf { it.isNotEmpty() },
                        avatar = avatar?.takeIf { it.isNotBlank() }
                    )
                )
            }
        ) {
            is ApiResult.Success -> {
                val body = result.data
                val token = body.token
                val user = body.user
                if (body.success && !token.isNullOrBlank() && user != null) {
                    val session = user.toSession(token).let { s ->
                        s.copy(
                            firstName = s.firstName.ifBlank { firstName.trim() },
                            lastName = s.lastName.ifBlank { lastName.trim() },
                            dob = s.dob.ifBlank { dob.trim() },
                            gender = s.gender.ifBlank { gender.trim() },
                            avatar = s.avatar ?: avatar?.takeIf { it.isNotBlank() }
                        )
                    }
                    sessionManager.saveSession(session)
                    ApiResult.Success(session)
                } else {
                    ApiResult.Error(body.error ?: "Unable to create Zentora Account.")
                }
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun login(zentoraId: String, password: String): ApiResult<LoginOutcome> {
        val normalizedId = normalizeZentoraId(zentoraId)
        return when (
            val result = safeCall {
                api.login(LoginRequest(zentoraId = normalizedId, password = password))
            }
        ) {
            is ApiResult.Success -> {
                val body = result.data
                if (body.requires2fa) {
                    val challenge = body.challengeToken
                    if (!challenge.isNullOrBlank()) {
                        ApiResult.Success(
                            LoginOutcome.RequiresTwoFactor(
                                challengeToken = challenge,
                                zentoraId = body.zentoraId ?: body.user?.zentoraId ?: normalizedId
                            )
                        )
                    } else {
                        ApiResult.Error(body.error ?: "Missing 2-Step Verification challenge.")
                    }
                } else {
                    val token = body.token
                    val user = body.user
                    if (body.success && !token.isNullOrBlank() && user != null) {
                        val session = user.toSession(token)
                        sessionManager.saveSession(session)
                        ApiResult.Success(LoginOutcome.Authenticated(session))
                    } else {
                        ApiResult.Error(body.error ?: "Invalid credentials.")
                    }
                }
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun verifyLogin(
        challengeToken: String,
        codeOrPin: String,
        method: String
    ): ApiResult<UserSession> {
        val normalizedMethod = if (method == "otp") "otp" else "pin"
        return when (
            val result = safeCall {
                api.verifyLogin(
                    VerifyLoginRequest(
                        challengeToken = challengeToken,
                        codeOrPin = codeOrPin.trim(),
                        method = normalizedMethod
                    )
                )
            }
        ) {
            is ApiResult.Success -> {
                val body = result.data
                val token = body.token
                val user = body.user
                if (body.success && !token.isNullOrBlank() && user != null) {
                    val session = user.toSession(token)
                    sessionManager.saveSession(session)
                    ApiResult.Success(session)
                } else {
                    ApiResult.Error(body.error ?: "Verification failed.")
                }
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun fetchProfile(): ApiResult<UserSession> {
        val current = sessionManager.getCurrentSession()
            ?: return ApiResult.Error("Not signed in.", isUnauthorized = true)
        return when (val result = safeCall { api.getProfile() }) {
            is ApiResult.Success -> {
                val user = result.data.user
                if (result.data.success && user != null) {
                    val synced = user.toSession(current.token)
                    sessionManager.saveSession(synced)
                    ApiResult.Success(synced)
                } else {
                    ApiResult.Error(result.data.error ?: "Unable to load profile.")
                }
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun updateProfile(
        firstName: String? = null,
        lastName: String? = null,
        dob: String? = null,
        gender: String? = null,
        avatar: String? = null,
        twoFactorEnabled: Boolean? = null,
        securityPin: String? = null
    ): ApiResult<UserSession> {
        val current = sessionManager.getCurrentSession()
            ?: return ApiResult.Error("Not signed in.", isUnauthorized = true)

        return when (
            val result = safeCall {
                api.updateProfile(
                    UpdateProfileRequest(
                        firstName = firstName?.trim(),
                        lastName = lastName?.trim(),
                        dob = dob?.trim(),
                        gender = gender?.trim(),
                        avatar = avatar,
                        twoFactorEnabled = twoFactorEnabled?.let { if (it) 1 else 0 },
                        securityPin = securityPin?.trim()
                    )
                )
            }
        ) {
            is ApiResult.Success -> {
                val body = result.data
                if (body.success) {
                    val updatedSession = if (body.user != null) {
                        body.user.toSession(current.token)
                    } else {
                        val nextFirst = firstName?.trim() ?: current.firstName
                        val nextLast = lastName?.trim() ?: current.lastName
                        val nextDisplay = listOf(nextFirst, nextLast)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { current.displayName }
                        current.copy(
                            firstName = nextFirst,
                            lastName = nextLast,
                            displayName = nextDisplay,
                            dob = dob?.trim() ?: current.dob,
                            gender = gender?.trim() ?: current.gender,
                            avatar = avatar ?: current.avatar,
                            twoFactorEnabled = twoFactorEnabled ?: current.twoFactorEnabled
                        )
                    }
                    sessionManager.saveSession(updatedSession)
                    ApiResult.Success(updatedSession)
                } else {
                    ApiResult.Error(body.error ?: "Failed to update profile.")
                }
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun getInbox(): ApiResult<List<MailItem>> {
        return when (val result = safeCall { api.getInbox() }) {
            is ApiResult.Success -> {
                if (result.data.success) {
                    ApiResult.Success(result.data.mails.orEmpty())
                } else {
                    ApiResult.Error(result.data.error ?: "Failed to load inbox.")
                }
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun getSent(): ApiResult<List<MailItem>> {
        return when (val result = safeCall { api.getSent() }) {
            is ApiResult.Success -> {
                if (result.data.success) {
                    ApiResult.Success(result.data.mails.orEmpty())
                } else {
                    ApiResult.Error(result.data.error ?: "Failed to load sent mail.")
                }
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun sendMail(receiverId: String, subject: String, body: String): ApiResult<Int> {
        val normalizedReceiver = normalizeZentoraId(receiverId)
        return when (
            val result = safeCall {
                api.sendMail(
                    SendMailRequest(
                        receiverId = normalizedReceiver,
                        subject = subject.trim(),
                        body = body.trim()
                    )
                )
            }
        ) {
            is ApiResult.Success -> {
                if (result.data.success) {
                    ApiResult.Success(result.data.mailId ?: 0)
                } else {
                    ApiResult.Error(result.data.error ?: "Failed to send message.")
                }
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun markRead(mailId: Int): ApiResult<Unit> {
        return when (val result = safeCall { api.markRead(MarkReadRequest(mailId = mailId)) }) {
            is ApiResult.Success -> {
                if (result.data.success) {
                    ApiResult.Success(Unit)
                } else {
                    ApiResult.Error(result.data.error ?: "Failed to mark message as read.")
                }
            }
            is ApiResult.Error -> result
        }
    }

    private suspend fun <T> safeCall(block: suspend () -> Response<T>): ApiResult<T> {
        return try {
            val response = block()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("Empty response from server.", httpCode = response.code())
                }
            } else {
                val errorText = response.errorBody()?.string()
                val parsedMessage = parseErrorMessage(errorText)
                    ?: "Request failed (${response.code()})"
                ApiResult.Error(
                    message = parsedMessage,
                    httpCode = response.code(),
                    isUnauthorized = response.code() == 401
                )
            }
        } catch (_: IOException) {
            ApiResult.Error("Network unavailable. Check your connection.")
        } catch (e: Exception) {
            ApiResult.Error(e.message?.take(120) ?: "Unexpected error occurred.")
        }
    }

    private fun parseErrorMessage(rawJson: String?): String? {
        if (rawJson.isNullOrBlank()) return null
        return try {
            gson.fromJson(rawJson, ApiErrorResponse::class.java)?.error?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val BASE_URL = "https://zentora-id-server.mssk742402.workers.dev/"

        @Volatile
        private var instance: ZentoraRepository? = null

        fun extractCleanUsername(input: String): String {
            val trimmed = input.trim().lowercase()
            return trimmed.substringBefore("@").trim()
        }

        fun normalizeZentoraId(input: String): String {
            val cleaned = input.trim().lowercase()
            return if (cleaned.isEmpty() || cleaned.contains("@")) {
                cleaned
            } else {
                "$cleaned@zentora"
            }
        }

        fun getInstance(context: Context): ZentoraRepository {
            return instance ?: synchronized(this) {
                instance ?: createRepository(context.applicationContext).also { instance = it }
            }
        }

        private fun createRepository(context: Context): ZentoraRepository {
            val sessionManager = SessionManager.getInstance(context)
            val gson = Gson()

            val authInterceptor = Interceptor { chain ->
                val original = chain.request()
                val path = original.url.encodedPath
                val isProtectedRoute = path.startsWith("/api/mail/") || path.startsWith("/api/user/")
                val token = sessionManager.getToken()

                val request = if (isProtectedRoute && !token.isNullOrBlank()) {
                    original.newBuilder()
                        .header("Authorization", "Bearer $token")
                        .build()
                } else {
                    original
                }
                chain.proceed(request)
            }

            val loggingInterceptor = HttpLoggingInterceptor().apply {
                redactHeader("Authorization")
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }

            val okHttpClient = OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(loggingInterceptor)
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build()

            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()

            return ZentoraRepository(
                api = retrofit.create(ZentoraApiService::class.java),
                sessionManager = sessionManager,
                gson = gson
            )
        }
    }
}
