package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionManager
import com.example.data.model.LoginOutcome
import com.example.data.model.MailItem
import com.example.data.model.UserSession
import com.example.data.remote.ApiResult
import com.example.data.remote.ZentoraRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MailFolder {
    INBOX,
    SENT
}

enum class AuthMode {
    SIGN_IN,
    CREATE_ID
}

enum class SignInStep {
    IDENTIFY,
    PASSWORD,
    TWO_FACTOR
}

enum class TwoFactorMethod(val apiValue: String) {
    PIN("pin"),
    OTP("otp")
}

sealed class UsernameAvailability {
    data object Idle : UsernameAvailability()
    data class Checking(val username: String) : UsernameAvailability()
    data class Available(val username: String) : UsernameAvailability()
    data class Unavailable(val username: String, val reason: String) : UsernameAvailability()
}

data class MainUiState(
    val session: UserSession? = null,
    val authMode: AuthMode = AuthMode.SIGN_IN,
    val signInStep: SignInStep = SignInStep.IDENTIFY,
    val verifiedSignInId: String = "",
    val accountNotFoundId: String? = null,
    val signInError: String? = null,
    val twoFactorMethod: TwoFactorMethod = TwoFactorMethod.PIN,
    val registerPrefillUsername: String = "",
    val usernameAvailability: UsernameAvailability = UsernameAvailability.Idle,
    val isAuthLoading: Boolean = false,
    val activeFolder: MailFolder = MailFolder.INBOX,
    val searchQuery: String = "",
    val inboxMails: List<MailItem> = emptyList(),
    val sentMails: List<MailItem> = emptyList(),
    val isInboxLoading: Boolean = false,
    val isSentLoading: Boolean = false,
    val isSendingMail: Boolean = false,
    val isUpdatingProfile: Boolean = false,
    val showAccountScreen: Boolean = false,
    val selectedMail: MailItem? = null,
    val selectedMailIsSent: Boolean = false,
    val showCompose: Boolean = false,
    val composeInitialRecipient: String = "",
    val composeInitialSubject: String = ""
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager.getInstance(application)
    private val repository = ZentoraRepository.getInstance(application)

    private val _uiState = MutableStateFlow(
        MainUiState(session = sessionManager.getCurrentSession())
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    // Held strictly in memory; never written to SharedPreferences.
    private var pendingChallengeToken: String? = null
    private var usernameCheckJob: Job? = null

    init {
        viewModelScope.launch {
            sessionManager.session.collect { userSession ->
                val previousId = _uiState.value.session?.zentoraId
                _uiState.update { state ->
                    if (userSession == null) {
                        pendingChallengeToken = null
                        MainUiState(session = null, authMode = AuthMode.SIGN_IN)
                    } else {
                        state.copy(session = userSession)
                    }
                }
                if (userSession != null && userSession.zentoraId != previousId) {
                    refreshAll()
                }
            }
        }
        if (sessionManager.getCurrentSession() != null) {
            refreshAll()
        }
    }

    fun switchToCreateAccount(prefillUsername: String = "") {
        pendingChallengeToken = null
        val clean = ZentoraRepository.extractCleanUsername(prefillUsername)
            .filter { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.' }
            .take(30)
        _uiState.update {
            it.copy(
                authMode = AuthMode.CREATE_ID,
                signInError = null,
                accountNotFoundId = null,
                registerPrefillUsername = clean,
                usernameAvailability = UsernameAvailability.Idle
            )
        }
    }

    fun switchToSignIn() {
        pendingChallengeToken = null
        usernameCheckJob?.cancel()
        _uiState.update {
            it.copy(
                authMode = AuthMode.SIGN_IN,
                signInStep = SignInStep.IDENTIFY,
                signInError = null,
                accountNotFoundId = null,
                usernameAvailability = UsernameAvailability.Idle
            )
        }
    }

    // --- 3-Step Google-Style Sign-In ---

    fun checkSignInAccount(rawInput: String) {
        val cleanUsername = ZentoraRepository.extractCleanUsername(rawInput)
        if (!USERNAME_REGEX.matches(cleanUsername)) {
            _uiState.update {
                it.copy(
                    signInError = "Enter a valid Zentora ID (3–30 lowercase letters, numbers, dots, or underscores).",
                    accountNotFoundId = null
                )
            }
            return
        }
        val normalizedId = ZentoraRepository.normalizeZentoraId(rawInput)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAuthLoading = true,
                    signInError = null,
                    accountNotFoundId = null
                )
            }
            when (val result = repository.checkUsername(cleanUsername)) {
                is ApiResult.Success -> {
                    val data = result.data
                    val reason = data.reason.orEmpty()
                    when {
                        data.available -> {
                            _uiState.update {
                                it.copy(
                                    isAuthLoading = false,
                                    signInError = "Couldn't find your Zentora Account",
                                    accountNotFoundId = normalizedId
                                )
                            }
                        }

                        reason.contains("reserved", ignoreCase = true) -> {
                            _uiState.update {
                                it.copy(
                                    isAuthLoading = false,
                                    signInError = reason.ifBlank { "This Zentora ID is reserved." },
                                    accountNotFoundId = null
                                )
                            }
                        }

                        else -> {
                            _uiState.update {
                                it.copy(
                                    isAuthLoading = false,
                                    verifiedSignInId = data.zentoraId?.takeIf { id -> id.isNotBlank() } ?: normalizedId,
                                    signInStep = SignInStep.PASSWORD,
                                    signInError = null,
                                    accountNotFoundId = null
                                )
                            }
                        }
                    }
                }

                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            signInError = result.message,
                            accountNotFoundId = null
                        )
                    }
                    emitMessage(result.message)
                }
            }
        }
    }

    fun changeSignInAccount() {
        pendingChallengeToken = null
        _uiState.update {
            it.copy(
                signInStep = SignInStep.IDENTIFY,
                signInError = null,
                accountNotFoundId = null
            )
        }
    }

    fun submitSignInPassword(password: String) {
        val targetId = _uiState.value.verifiedSignInId
        if (targetId.isBlank()) {
            changeSignInAccount()
            return
        }
        if (password.isEmpty()) {
            _uiState.update { it.copy(signInError = "Enter your password.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, signInError = null) }
            when (val result = repository.login(targetId, password)) {
                is ApiResult.Success -> {
                    when (val outcome = result.data) {
                        is LoginOutcome.Authenticated -> {
                            pendingChallengeToken = null
                            _uiState.update {
                                it.copy(
                                    isAuthLoading = false,
                                    session = outcome.session,
                                    signInStep = SignInStep.IDENTIFY,
                                    signInError = null,
                                    activeFolder = MailFolder.INBOX
                                )
                            }
                            refreshAll()
                        }

                        is LoginOutcome.RequiresTwoFactor -> {
                            pendingChallengeToken = outcome.challengeToken
                            _uiState.update {
                                it.copy(
                                    isAuthLoading = false,
                                    verifiedSignInId = outcome.zentoraId,
                                    signInStep = SignInStep.TWO_FACTOR,
                                    twoFactorMethod = TwoFactorMethod.PIN,
                                    signInError = null
                                )
                            }
                        }
                    }
                }

                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            signInError = result.message
                        )
                    }
                    emitMessage(result.message)
                }
            }
        }
    }

    fun selectTwoFactorMethod(method: TwoFactorMethod) {
        _uiState.update { it.copy(twoFactorMethod = method, signInError = null) }
    }

    fun backToPasswordStep() {
        pendingChallengeToken = null
        _uiState.update {
            it.copy(
                signInStep = SignInStep.PASSWORD,
                signInError = null
            )
        }
    }

    fun submitTwoFactorVerification(codeOrPin: String) {
        val challenge = pendingChallengeToken
        if (challenge.isNullOrBlank()) {
            backToPasswordStep()
            emitMessage("Verification session expired. Enter your password again.")
            return
        }
        val cleanCode = codeOrPin.filter { it.isDigit() }
        if (cleanCode.length != 6) {
            _uiState.update { it.copy(signInError = "Enter a 6-digit numeric code.") }
            return
        }

        val method = _uiState.value.twoFactorMethod.apiValue
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, signInError = null) }
            when (val result = repository.verifyLogin(challenge, cleanCode, method)) {
                is ApiResult.Success -> {
                    pendingChallengeToken = null
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            session = result.data,
                            signInStep = SignInStep.IDENTIFY,
                            signInError = null,
                            activeFolder = MailFolder.INBOX
                        )
                    }
                    refreshAll()
                }

                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            signInError = result.message
                        )
                    }
                    emitMessage(result.message)
                }
            }
        }
    }

    // --- 4-Step Create Account ---

    fun checkRegisterUsername(rawUsername: String) {
        val clean = ZentoraRepository.extractCleanUsername(rawUsername)
        usernameCheckJob?.cancel()
        if (!USERNAME_REGEX.matches(clean)) {
            _uiState.update { it.copy(usernameAvailability = UsernameAvailability.Idle) }
            return
        }

        usernameCheckJob = viewModelScope.launch {
            _uiState.update { it.copy(usernameAvailability = UsernameAvailability.Checking(clean)) }
            when (val result = repository.checkUsername(clean)) {
                is ApiResult.Success -> {
                    val data = result.data
                    _uiState.update {
                        it.copy(
                            usernameAvailability = if (data.available) {
                                UsernameAvailability.Available(clean)
                            } else {
                                UsernameAvailability.Unavailable(
                                    username = clean,
                                    reason = data.reason?.takeIf { r -> r.isNotBlank() }
                                        ?: "This Zentora ID is already taken."
                                )
                            }
                        )
                    }
                }

                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            usernameAvailability = UsernameAvailability.Unavailable(
                                username = clean,
                                reason = result.message
                            )
                        )
                    }
                }
            }
        }
    }

    fun clearRegisterUsernameState() {
        usernameCheckJob?.cancel()
        _uiState.update { it.copy(usernameAvailability = UsernameAvailability.Idle) }
    }

    fun submitRegistration(
        firstName: String,
        lastName: String,
        dob: String,
        gender: String,
        username: String,
        password: String,
        securityPin: String?,
        avatar: String?
    ) {
        val cleanUsername = ZentoraRepository.extractCleanUsername(username)
        if (!USERNAME_REGEX.matches(cleanUsername)) {
            emitMessage("Username must be 3–30 lowercase letters, numbers, dots, or underscores.")
            return
        }
        if (password.length !in 8..128) {
            emitMessage("Password must be 8–128 characters.")
            return
        }
        val cleanPin = securityPin?.filter { it.isDigit() }?.takeIf { it.isNotEmpty() }
        if (cleanPin != null && cleanPin.length != 6) {
            emitMessage("Security PIN must be 6 digits.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true) }
            when (
                val result = repository.register(
                    firstName = firstName,
                    lastName = lastName,
                    dob = dob,
                    gender = gender,
                    username = cleanUsername,
                    password = password,
                    securityPin = cleanPin,
                    avatar = avatar
                )
            ) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            session = result.data,
                            authMode = AuthMode.SIGN_IN,
                            signInStep = SignInStep.IDENTIFY,
                            activeFolder = MailFolder.INBOX
                        )
                    }
                    refreshAll()
                }

                is ApiResult.Error -> {
                    _uiState.update { it.copy(isAuthLoading = false) }
                    emitMessage(result.message)
                }
            }
        }
    }

    // --- Profile & 2FA Settings ---

    fun openAccountScreen() {
        _uiState.update { it.copy(showAccountScreen = true) }
        refreshProfile()
    }

    fun closeAccountScreen() {
        _uiState.update { it.copy(showAccountScreen = false) }
    }

    fun refreshProfile() {
        if (_uiState.value.session == null) return
        viewModelScope.launch {
            when (val result = repository.fetchProfile()) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(session = result.data) }
                }
                is ApiResult.Error -> {
                    if (result.isUnauthorized) handleApiError(result)
                }
            }
        }
    }

    fun updateProfile(
        firstName: String,
        lastName: String,
        dob: String,
        gender: String,
        avatar: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingProfile = true) }
            when (
                val result = repository.updateProfile(
                    firstName = firstName,
                    lastName = lastName,
                    dob = dob.takeIf { it.isNotBlank() },
                    gender = gender.takeIf { it.isNotBlank() },
                    avatar = avatar
                )
            ) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isUpdatingProfile = false,
                            session = result.data
                        )
                    }
                    onSuccess()
                    emitMessage("Profile updated")
                }

                is ApiResult.Error -> {
                    _uiState.update { it.copy(isUpdatingProfile = false) }
                    handleApiError(result)
                }
            }
        }
    }

    fun toggleTwoFactor(
        enabled: Boolean,
        securityPin: String,
        onSuccess: () -> Unit,
        onInlineError: (String) -> Unit
    ) {
        val cleanPin = securityPin.filter { it.isDigit() }
        if (cleanPin.length != 6) {
            onInlineError("Enter your 6-digit Security PIN.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingProfile = true) }
            when (
                val result = repository.updateProfile(
                    twoFactorEnabled = enabled,
                    securityPin = cleanPin
                )
            ) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isUpdatingProfile = false,
                            session = result.data
                        )
                    }
                    onSuccess()
                    emitMessage(
                        if (enabled) "2-Step Verification turned on" else "2-Step Verification turned off"
                    )
                }

                is ApiResult.Error -> {
                    _uiState.update { it.copy(isUpdatingProfile = false) }
                    if (result.isUnauthorized) {
                        handleApiError(result)
                    } else {
                        onInlineError(result.message)
                    }
                }
            }
        }
    }

    // --- Mail Folders, Search, Reader & Compose ---

    fun selectFolder(folder: MailFolder) {
        _uiState.update {
            it.copy(
                activeFolder = folder,
                showAccountScreen = false,
                selectedMail = null
            )
        }
        when (folder) {
            MailFolder.INBOX -> refreshInbox(silent = _uiState.value.inboxMails.isNotEmpty())
            MailFolder.SENT -> refreshSent(silent = _uiState.value.sentMails.isNotEmpty())
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun refreshAll() {
        refreshInbox()
        refreshSent()
        refreshProfile()
    }

    fun refreshInbox(silent: Boolean = false) {
        if (_uiState.value.session == null) return
        viewModelScope.launch {
            if (!silent) _uiState.update { it.copy(isInboxLoading = true) }
            when (val result = repository.getInbox()) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isInboxLoading = false, inboxMails = result.data) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isInboxLoading = false) }
                    handleApiError(result)
                }
            }
        }
    }

    fun refreshSent(silent: Boolean = false) {
        if (_uiState.value.session == null) return
        viewModelScope.launch {
            if (!silent) _uiState.update { it.copy(isSentLoading = true) }
            when (val result = repository.getSent()) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSentLoading = false, sentMails = result.data) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSentLoading = false) }
                    handleApiError(result)
                }
            }
        }
    }

    fun openMail(mail: MailItem, isSent: Boolean) {
        _uiState.update {
            it.copy(
                selectedMail = if (!isSent && mail.isUnread) mail.copy(isRead = 1) else mail,
                selectedMailIsSent = isSent,
                inboxMails = if (!isSent && mail.isUnread) {
                    it.inboxMails.map { item -> if (item.id == mail.id) item.copy(isRead = 1) else item }
                } else {
                    it.inboxMails
                }
            )
        }
        if (!isSent && mail.isUnread) {
            viewModelScope.launch {
                val result = repository.markRead(mail.id)
                if (result is ApiResult.Error && result.isUnauthorized) {
                    handleApiError(result)
                }
            }
        }
    }

    fun closeMailReader() {
        _uiState.update { it.copy(selectedMail = null) }
    }

    fun openCompose(recipient: String = "", subject: String = "") {
        _uiState.update {
            it.copy(
                showCompose = true,
                composeInitialRecipient = recipient,
                composeInitialSubject = subject
            )
        }
    }

    fun closeCompose() {
        _uiState.update {
            it.copy(
                showCompose = false,
                composeInitialRecipient = "",
                composeInitialSubject = ""
            )
        }
    }

    fun sendMail(receiverId: String, subject: String, body: String) {
        val cleanReceiver = receiverId.trim()
        val cleanSubject = subject.trim()
        val cleanBody = body.trim()

        if (cleanReceiver.isEmpty()) {
            emitMessage("Recipient is required.")
            return
        }
        if (cleanSubject.isEmpty()) {
            emitMessage("Subject is required.")
            return
        }
        if (cleanBody.isEmpty()) {
            emitMessage("Message body cannot be empty.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingMail = true) }
            when (val result = repository.sendMail(cleanReceiver, cleanSubject, cleanBody)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSendingMail = false,
                            showCompose = false,
                            composeInitialRecipient = "",
                            composeInitialSubject = ""
                        )
                    }
                    emitMessage("Message sent")
                    refreshSent(silent = true)
                    refreshInbox(silent = true)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSendingMail = false) }
                    handleApiError(result)
                }
            }
        }
    }

    fun signOut() {
        pendingChallengeToken = null
        sessionManager.clearSession()
        emitMessage("Signed out")
    }

    fun showMessage(message: String) {
        emitMessage(message)
    }

    private fun handleApiError(error: ApiResult.Error) {
        if (error.isUnauthorized) {
            pendingChallengeToken = null
            sessionManager.clearSession()
            emitMessage("Session expired. Sign in again.")
        } else {
            emitMessage(error.message)
        }
    }

    private fun emitMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    companion object {
        val USERNAME_REGEX = Regex("^[a-z0-9_.]{3,30}$")
    }
}
