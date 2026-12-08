package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.ZentoraRepository
import com.example.ui.components.AccountPillBadge
import com.example.ui.components.GoogleActionFooter
import com.example.ui.components.GoogleOutlinedTextField
import com.example.ui.components.InlineErrorBanner
import com.example.ui.components.SixDigitPinInput
import com.example.ui.components.ZentoraMark
import com.example.ui.theme.ZentoraMonoFamily
import com.example.ui.theme.ZentoraThemeTokens
import com.example.ui.viewmodel.AuthMode
import com.example.ui.viewmodel.SignInStep
import com.example.ui.viewmodel.TwoFactorMethod
import com.example.ui.viewmodel.UsernameAvailability

@Composable
fun AuthScreen(
    mode: AuthMode,
    signInStep: SignInStep,
    verifiedSignInId: String,
    accountNotFoundId: String?,
    signInError: String?,
    twoFactorMethod: TwoFactorMethod,
    isLoading: Boolean,
    registerPrefillUsername: String,
    usernameAvailability: UsernameAvailability,
    onSwitchToCreateAccount: (prefillUsername: String) -> Unit,
    onSwitchToSignIn: () -> Unit,
    onCheckSignInAccount: (rawInput: String) -> Unit,
    onChangeSignInAccount: () -> Unit,
    onSubmitSignInPassword: (password: String) -> Unit,
    onSelectTwoFactorMethod: (TwoFactorMethod) -> Unit,
    onSubmitTwoFactorCode: (codeOrPin: String) -> Unit,
    onBackToPasswordStep: () -> Unit,
    onCheckRegisterUsername: (username: String) -> Unit,
    onClearRegisterUsernameState: () -> Unit,
    onSubmitRegistration: (
        firstName: String,
        lastName: String,
        dob: String,
        gender: String,
        username: String,
        password: String,
        securityPin: String?,
        avatar: String?
    ) -> Unit
) {
    val colors = ZentoraThemeTokens.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.authCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "auth_root_mode"
        ) { currentMode ->
            when (currentMode) {
                AuthMode.SIGN_IN -> {
                    GoogleStyleSignInWizard(
                        step = signInStep,
                        verifiedZentoraId = verifiedSignInId,
                        accountNotFoundId = accountNotFoundId,
                        errorMessage = signInError,
                        twoFactorMethod = twoFactorMethod,
                        isLoading = isLoading,
                        onCheckAccount = onCheckSignInAccount,
                        onChangeAccount = onChangeSignInAccount,
                        onSubmitPassword = onSubmitSignInPassword,
                        onSelectMethod = onSelectTwoFactorMethod,
                        onSubmitTwoFactor = onSubmitTwoFactorCode,
                        onBackToPassword = onBackToPasswordStep,
                        onCreateAccount = onSwitchToCreateAccount
                    )
                }

                AuthMode.CREATE_ID -> {
                    RegisterWizard(
                        initialUsername = registerPrefillUsername,
                        usernameAvailability = usernameAvailability,
                        isLoading = isLoading,
                        onCheckUsername = onCheckRegisterUsername,
                        onClearUsernameCheck = onClearRegisterUsernameState,
                        onSubmitRegistration = onSubmitRegistration,
                        onBackToSignIn = onSwitchToSignIn
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleStyleSignInWizard(
    step: SignInStep,
    verifiedZentoraId: String,
    accountNotFoundId: String?,
    errorMessage: String?,
    twoFactorMethod: TwoFactorMethod,
    isLoading: Boolean,
    onCheckAccount: (String) -> Unit,
    onChangeAccount: () -> Unit,
    onSubmitPassword: (String) -> Unit,
    onSelectMethod: (TwoFactorMethod) -> Unit,
    onSubmitTwoFactor: (String) -> Unit,
    onBackToPassword: () -> Unit,
    onCreateAccount: (String) -> Unit
) {
    val colors = ZentoraThemeTokens.colors
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()

    var accountInput by rememberSaveable { mutableStateOf("") }
    var passwordInput by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var twoFactorCode by rememberSaveable(step, twoFactorMethod) { mutableStateOf("") }
    var showPinDigits by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = step != SignInStep.IDENTIFY && !isLoading) {
        when (step) {
            SignInStep.PASSWORD -> {
                passwordInput = ""
                onChangeAccount()
            }
            SignInStep.TWO_FACTOR -> {
                twoFactorCode = ""
                onBackToPassword()
            }
            SignInStep.IDENTIFY -> Unit
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(48.dp))

                // Centered custom Canvas "Z" mark + "Zentora" wordmark (22.sp Medium, #E3E3E3)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZentoraMark(size = 28.dp)
                    Text(
                        text = stringResource(R.string.brand_wordmark),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.2).sp
                        ),
                        color = colors.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        if (forward) {
                            (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 4 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 4 } + fadeOut())
                        }
                    },
                    label = "sign_in_step_body"
                ) { currentStep ->
                    when (currentStep) {
                        SignInStep.IDENTIFY -> {
                            val previewId = accountInput.trim().lowercase().let { raw ->
                                if (raw.isNotEmpty() && !raw.contains("@")) "$raw@zentora" else null
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.action_sign_in),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Use your Zentora Account",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(34.dp))

                                GoogleOutlinedTextField(
                                    value = accountInput,
                                    onValueChange = { accountInput = it },
                                    label = "Zentora ID",
                                    testTagName = "sign_in_id_input",
                                    useMonospace = true,
                                    isError = !errorMessage.isNullOrBlank(),
                                    supportingText = previewId,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = {
                                            focusManager.clearFocus()
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCheckAccount(accountInput)
                                        }
                                    )
                                )

                                if (!errorMessage.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    InlineErrorBanner(message = errorMessage)
                                }
                            }
                        }

                        SignInStep.PASSWORD -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Welcome",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                AccountPillBadge(
                                    zentoraId = verifiedZentoraId,
                                    onChangeClick = {
                                        if (!isLoading) {
                                            passwordInput = ""
                                            onChangeAccount()
                                        }
                                    }
                                )

                                Spacer(modifier = Modifier.height(32.dp))

                                GoogleOutlinedTextField(
                                    value = passwordInput,
                                    onValueChange = { passwordInput = it },
                                    label = "Enter your password",
                                    testTagName = "sign_in_password_input",
                                    isPassword = true,
                                    passwordVisible = passwordVisible,
                                    onTogglePassword = { passwordVisible = !passwordVisible },
                                    isError = !errorMessage.isNullOrBlank(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            if (passwordInput.isNotEmpty()) {
                                                onSubmitPassword(passwordInput)
                                            }
                                        }
                                    )
                                )

                                if (!errorMessage.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    InlineErrorBanner(message = errorMessage)
                                }
                            }
                        }

                        SignInStep.TWO_FACTOR -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "2-Step Verification",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                AccountPillBadge(zentoraId = verifiedZentoraId)

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = if (twoFactorMethod == TwoFactorMethod.PIN) {
                                        "Enter your 6-digit Security PIN to verify it is you."
                                    } else {
                                        "Enter the 6-digit verification code sent to your inbox."
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(22.dp))

                                // Clean method switcher: Security PIN (default) vs Inbox OTP
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TwoFactorToggleChip(
                                        label = "Security PIN",
                                        icon = Icons.Outlined.Pin,
                                        selected = twoFactorMethod == TwoFactorMethod.PIN,
                                        testTagName = "two_factor_method_pin",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            if (!isLoading) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                twoFactorCode = ""
                                                onSelectMethod(TwoFactorMethod.PIN)
                                            }
                                        }
                                    )
                                    TwoFactorToggleChip(
                                        label = "Inbox OTP",
                                        icon = Icons.Outlined.MailOutline,
                                        selected = twoFactorMethod == TwoFactorMethod.OTP,
                                        testTagName = "two_factor_method_otp",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            if (!isLoading) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                twoFactorCode = ""
                                                onSelectMethod(TwoFactorMethod.OTP)
                                            }
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (twoFactorMethod == TwoFactorMethod.PIN) {
                                            "6-digit Security PIN"
                                        } else {
                                            "6-digit Inbox OTP"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = ZentoraMonoFamily
                                        ),
                                        color = colors.textSecondary
                                    )
                                    if (twoFactorMethod == TwoFactorMethod.PIN) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { showPinDigits = !showPinDigits }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (showPinDigits) {
                                                    Icons.Outlined.VisibilityOff
                                                } else {
                                                    Icons.Outlined.Visibility
                                                },
                                                contentDescription = stringResource(R.string.cd_toggle_password),
                                                tint = colors.accentBlue,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (showPinDigits) "Hide" else "Show",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.accentBlue
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                SixDigitPinInput(
                                    value = twoFactorCode,
                                    onValueChange = { twoFactorCode = it },
                                    maskDigits = twoFactorMethod == TwoFactorMethod.PIN && !showPinDigits,
                                    isError = !errorMessage.isNullOrBlank(),
                                    testTagName = "two_factor_code_input",
                                    onComplete = {
                                        focusManager.clearFocus()
                                        if (!isLoading) onSubmitTwoFactor(twoFactorCode)
                                    }
                                )

                                if (!errorMessage.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    InlineErrorBanner(message = errorMessage)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom-anchored Google Sign-In action bar above software keyboard
            when (step) {
                SignInStep.IDENTIFY -> {
                    val prefill = accountNotFoundId?.let { ZentoraRepository.extractCleanUsername(it) }.orEmpty()
                    GoogleActionFooter(
                        leftText = stringResource(R.string.action_create_account),
                        onLeftClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCreateAccount(prefill)
                        },
                        rightText = stringResource(R.string.action_next),
                        rightEnabled = accountInput.trim().length >= 3,
                        rightLoading = isLoading,
                        leftTestTag = "switch_to_create_account_button",
                        rightTestTag = "sign_in_next_button",
                        onRightClick = {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckAccount(accountInput)
                        }
                    )
                }

                SignInStep.PASSWORD -> {
                    GoogleActionFooter(
                        leftText = stringResource(R.string.action_back),
                        onLeftClick = {
                            passwordInput = ""
                            onChangeAccount()
                        },
                        rightText = stringResource(R.string.action_next),
                        rightEnabled = passwordInput.isNotEmpty(),
                        rightLoading = isLoading,
                        leftTestTag = "sign_in_back_to_id_button",
                        rightTestTag = "sign_in_password_next_button",
                        onRightClick = {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSubmitPassword(passwordInput)
                        }
                    )
                }

                SignInStep.TWO_FACTOR -> {
                    GoogleActionFooter(
                        leftText = stringResource(R.string.action_back),
                        onLeftClick = {
                            twoFactorCode = ""
                            onBackToPassword()
                        },
                        rightText = stringResource(R.string.action_verify),
                        rightEnabled = twoFactorCode.length == 6,
                        rightLoading = isLoading,
                        leftTestTag = "two_factor_back_button",
                        rightTestTag = "verify_sign_in_button",
                        onRightClick = {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSubmitTwoFactor(twoFactorCode)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TwoFactorToggleChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTagName: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = ZentoraThemeTokens.colors
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) colors.accentBlueTint else colors.authCanvas,
        border = BorderStroke(
            1.dp,
            if (selected) colors.accentBlue else colors.outlineResting.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.accentBlue else colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) colors.accentBlue else colors.textSecondary
            )
        }
    }
}
