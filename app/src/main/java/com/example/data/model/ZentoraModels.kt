package com.example.data.model

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import java.lang.reflect.Type
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Handles both JSON booleans (true/false) and SQLite/D1 integer flags (1/0).
 */
class FlexibleBooleanDeserializer : JsonDeserializer<Boolean> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): Boolean {
        if (json == null || json.isJsonNull) return false
        return try {
            val primitive = json.asJsonPrimitive
            when {
                primitive.isBoolean -> primitive.asBoolean
                primitive.isNumber -> primitive.asInt != 0
                primitive.isString -> {
                    val v = primitive.asString.trim().lowercase()
                    v == "true" || v == "1"
                }
                else -> false
            }
        } catch (_: Exception) {
            false
        }
    }
}

data class UserSession(
    val token: String,
    val zentoraId: String,
    val firstName: String = "",
    val lastName: String = "",
    val displayName: String,
    val dob: String = "",
    val gender: String = "",
    val avatar: String? = null,
    val twoFactorEnabled: Boolean = false
)

data class ApiErrorResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("error") val error: String? = null
)

data class CheckUsernameRequest(
    @SerializedName("username") val username: String
)

data class CheckUsernameResponse(
    @SerializedName("success") val success: Boolean = true,
    @SerializedName("available")
    @JsonAdapter(FlexibleBooleanDeserializer::class)
    val available: Boolean = false,
    @SerializedName("zentora_id") val zentoraId: String? = null,
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("error") val error: String? = null
)

data class RegisterRequest(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("dob") val dob: String,
    @SerializedName("gender") val gender: String,
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String,
    @SerializedName("security_pin") val securityPin: String? = null,
    @SerializedName("avatar") val avatar: String? = null
)

data class LoginRequest(
    @SerializedName("zentora_id") val zentoraId: String,
    @SerializedName("password") val password: String
)

data class VerifyLoginRequest(
    @SerializedName("challenge_token") val challengeToken: String,
    @SerializedName("code_or_pin") val codeOrPin: String,
    @SerializedName("method") val method: String
)

data class AuthUserDto(
    @SerializedName("zentora_id") val zentoraId: String,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("display_name") val displayName: String? = null,
    @SerializedName("dob") val dob: String? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("avatar") val avatar: String? = null,
    @SerializedName("two_factor_enabled")
    @JsonAdapter(FlexibleBooleanDeserializer::class)
    val twoFactorEnabled: Boolean = false
) {
    fun resolvedDisplayName(): String {
        val explicit = displayName?.trim().orEmpty()
        if (explicit.isNotEmpty()) return explicit
        val combined = listOfNotNull(firstName?.trim(), lastName?.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        return combined.ifEmpty { zentoraId }
    }

    fun toSession(token: String): UserSession = UserSession(
        token = token,
        zentoraId = zentoraId,
        firstName = firstName?.trim().orEmpty(),
        lastName = lastName?.trim().orEmpty(),
        displayName = resolvedDisplayName(),
        dob = dob?.trim().orEmpty(),
        gender = gender?.trim().orEmpty(),
        avatar = avatar?.takeIf { it.isNotBlank() },
        twoFactorEnabled = twoFactorEnabled
    )
}

data class AuthResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("requires_2fa")
    @JsonAdapter(FlexibleBooleanDeserializer::class)
    val requires2fa: Boolean = false,
    @SerializedName("challenge_token") val challengeToken: String? = null,
    @SerializedName("zentora_id") val zentoraId: String? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("user") val user: AuthUserDto? = null,
    @SerializedName("error") val error: String? = null
)

sealed class LoginOutcome {
    data class Authenticated(val session: UserSession) : LoginOutcome()
    data class RequiresTwoFactor(
        val challengeToken: String,
        val zentoraId: String
    ) : LoginOutcome()
}

data class UpdateProfileRequest(
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("dob") val dob: String? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("avatar") val avatar: String? = null,
    @SerializedName("two_factor_enabled") val twoFactorEnabled: Int? = null,
    @SerializedName("security_pin") val securityPin: String? = null
)

data class ProfileResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("user") val user: AuthUserDto? = null,
    @SerializedName("error") val error: String? = null
)

data class MailItem(
    @SerializedName("id") val id: Int,
    @SerializedName("sender_id") val senderId: String,
    @SerializedName("receiver_id") val receiverId: String,
    @SerializedName("subject") val subject: String,
    @SerializedName("body") val body: String,
    @SerializedName("is_otp") val isOtp: Int = 0,
    @SerializedName("is_read") val isRead: Int = 0,
    @SerializedName("created_at") val createdAt: String = ""
) {
    val isUnread: Boolean get() = isRead == 0
    val isOtpMessage: Boolean get() = isOtp == 1

    fun extractOtpCode(): String? {
        if (!isOtpMessage) return null
        return OTP_REGEX.find(body)?.value ?: OTP_REGEX.find(subject)?.value
    }

    companion object {
        private val OTP_REGEX = Regex("\\b\\d{6}\\b")
    }
}

data class MailListResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("mails") val mails: List<MailItem>? = null,
    @SerializedName("error") val error: String? = null
)

data class SendMailRequest(
    @SerializedName("receiver_id") val receiverId: String,
    @SerializedName("subject") val subject: String,
    @SerializedName("body") val body: String
)

data class SendMailResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("mail_id") val mailId: Int? = null,
    @SerializedName("error") val error: String? = null
)

data class MarkReadRequest(
    @SerializedName("mail_id") val mailId: Int
)

data class BasicResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("error") val error: String? = null
)

object DateFormatterUtil {
    private val inputPatterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd HH:mm:ss"
    )

    fun formatCompact(raw: String): String {
        val date = parseDate(raw) ?: return raw.take(10)
        val now = Date()
        val sameDay = SimpleDateFormat("yyyyMMdd", Locale.US).let { fmt ->
            fmt.format(date) == fmt.format(now)
        }
        return if (sameDay) {
            SimpleDateFormat("h:mm a", Locale.US).format(date)
        } else {
            val sameYear = SimpleDateFormat("yyyy", Locale.US).let { fmt ->
                fmt.format(date) == fmt.format(now)
            }
            if (sameYear) {
                SimpleDateFormat("MMM d", Locale.US).format(date)
            } else {
                SimpleDateFormat("MMM d, yy", Locale.US).format(date)
            }
        }
    }

    fun formatFull(raw: String): String {
        val date = parseDate(raw) ?: return raw
        return SimpleDateFormat("MMM d, yyyy, h:mm a", Locale.US).format(date)
    }

    private fun parseDate(raw: String): Date? {
        if (raw.isBlank()) return null
        val trimmed = raw.trim()
        trimmed.toLongOrNull()?.let { millis ->
            val adjusted = if (millis < 10_000_000_000L) millis * 1000L else millis
            return Date(adjusted)
        }
        for (pattern in inputPatterns) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                parser.parse(trimmed)?.let { return it }
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return null
    }
}
