package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionManager private constructor(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _session = MutableStateFlow(readSession())
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    fun getCurrentSession(): UserSession? = _session.value ?: readSession()

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun saveSession(userSession: UserSession) {
        prefs.edit()
            .putString(KEY_TOKEN, userSession.token)
            .putString(KEY_ZENTORA_ID, userSession.zentoraId)
            .putString(KEY_FIRST_NAME, userSession.firstName)
            .putString(KEY_LAST_NAME, userSession.lastName)
            .putString(KEY_DISPLAY_NAME, userSession.displayName)
            .putString(KEY_DOB, userSession.dob)
            .putString(KEY_GENDER, userSession.gender)
            .putString(KEY_AVATAR, userSession.avatar)
            .putBoolean(KEY_TWO_FACTOR_ENABLED, userSession.twoFactorEnabled)
            .apply()
        _session.value = userSession
    }

    fun clearSession() {
        prefs.edit().clear().apply()
        _session.value = null
    }

    fun refreshFromDisk() {
        _session.value = readSession()
    }

    private fun readSession(): UserSession? {
        val token = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() } ?: return null
        val zentoraId = prefs.getString(KEY_ZENTORA_ID, null)?.takeIf { it.isNotBlank() } ?: return null
        val firstName = prefs.getString(KEY_FIRST_NAME, "") ?: ""
        val lastName = prefs.getString(KEY_LAST_NAME, "") ?: ""
        val displayName = prefs.getString(KEY_DISPLAY_NAME, null)
            ?.takeIf { it.isNotBlank() }
            ?: listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { zentoraId }
        val dob = prefs.getString(KEY_DOB, "") ?: ""
        val gender = prefs.getString(KEY_GENDER, "") ?: ""
        val avatar = prefs.getString(KEY_AVATAR, null)?.takeIf { it.isNotBlank() }
        val twoFactorEnabled = prefs.getBoolean(KEY_TWO_FACTOR_ENABLED, false)

        return UserSession(
            token = token,
            zentoraId = zentoraId,
            firstName = firstName,
            lastName = lastName,
            displayName = displayName,
            dob = dob,
            gender = gender,
            avatar = avatar,
            twoFactorEnabled = twoFactorEnabled
        )
    }

    companion object {
        private const val PREFS_NAME = "zentora_mail_session"
        private const val KEY_TOKEN = "token"
        private const val KEY_ZENTORA_ID = "zentora_id"
        private const val KEY_FIRST_NAME = "first_name"
        private const val KEY_LAST_NAME = "last_name"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_DOB = "dob"
        private const val KEY_GENDER = "gender"
        private const val KEY_AVATAR = "avatar"
        private const val KEY_TWO_FACTOR_ENABLED = "two_factor_enabled"

        @Volatile
        private var instance: SessionManager? = null

        fun getInstance(context: Context): SessionManager {
            return instance ?: synchronized(this) {
                instance ?: SessionManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
