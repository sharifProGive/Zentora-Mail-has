package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GoogleActionFooter
import com.example.ui.components.GoogleOutlinedTextField
import com.example.ui.components.InlineErrorBanner
import com.example.ui.components.SixDigitPinInput
import com.example.ui.components.UserAvatar
import com.example.ui.components.ZentoraMark
import com.example.ui.theme.ZentoraMonoFamily
import com.example.ui.theme.ZentoraThemeTokens
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UsernameAvailability
import com.example.util.AvatarImageUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val GenderOptions = listOf(
    "Male",
    "Female",
    "Other",
    "Prefer not to say"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterWizard(
    initialUsername: String,
    usernameAvailability: UsernameAvailability,
    isLoading: Boolean,
    onCheckUsername: (String) -> Unit,
    onClearUsernameCheck: () -> Unit,
    onSubmitRegistration: (
        firstName: String,
        lastName: String,
        dob: String,
        gender: String,
        username: String,
        password: String,
        securityPin: String?,
        avatar: String?
    ) -> Unit,
    onBackToSignIn: () -> Unit
) {
    val colors = ZentoraThemeTokens.colors
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var currentStep by rememberSaveable { mutableIntStateOf(1) }

    // Step 1
    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var avatarDataUri by rememberSaveable { mutableStateOf<String?>(null) }
    var isProcessingAvatar by rememberSaveable { mutableStateOf(false) }
    var avatarError by rememberSaveable { mutableStateOf<String?>(null) }

    // Step 2
    var dobIso by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf("") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    // Step 3
    var username by rememberSaveable(initialUsername) { mutableStateOf(initialUsername) }

    // Step 4
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var securityPin by rememberSaveable { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingAvatar = true
                avatarError = null
                val encoded = AvatarImageUtil.encodeUriToBase64DataUri(context, uri)
                isProcessingAvatar = false
                if (encoded != null) {
                    avatarDataUri = encoded
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    avatarError = "Could not process photo. Try another image."
                }
            }
        }
    }

    LaunchedEffect(currentStep, username) {
        if (currentStep == 3) {
            val clean = username.trim().lowercase()
            if (MainViewModel.USERNAME_REGEX.matches(clean)) {
                delay(420L)
                onCheckUsername(clean)
            } else {
                onClearUsernameCheck()
            }
        }
    }

    fun goBack() {
        if (isLoading) return
        if (currentStep > 1) {
            currentStep -= 1
        } else {
            onBackToSignIn()
        }
    }

    BackHandler(enabled = !isLoading, onBack = ::goBack)

    val cleanUser = username.trim().lowercase()
    val usernameFormatValid = MainViewModel.USERNAME_REGEX.matches(cleanUser)
    val isCheckingUsername = usernameAvailability is UsernameAvailability.Checking
    val isUsernameAvailable = usernameAvailability is UsernameAvailability.Available &&
        usernameAvailability.username == cleanUser
    val unavailableReason = (usernameAvailability as? UsernameAvailability.Unavailable)
        ?.takeIf { it.username == cleanUser }?.reason

    val dobEntered = dobIso.isNotBlank()
    val dobValid = dobEntered && AvatarImageUtil.isAtLeast13YearsOld(dobIso)
    val passwordLengthOk = password.length in 8..128
    val pinValidOrEmpty = securityPin.isEmpty() || securityPin.length == 6

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.authCanvas),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
        ) {
            LinearProgressIndicator(
                progress = { currentStep / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .testTag("register_progress_bar"),
                color = colors.accentBlue,
                trackColor = colors.searchSurface,
                strokeCap = StrokeCap.Square
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(34.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZentoraMark(size = 26.dp)
                    Text(
                        text = stringResource(R.string.brand_wordmark),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        if (forward) {
                            (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 4 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 4 } + fadeOut())
                        }
                    },
                    label = "register_wizard_step"
                ) { step ->
                    when (step) {
                        1 -> {
                            val previewLabel = listOf(firstName.trim(), lastName.trim())
                                .filter { it.isNotEmpty() }
                                .joinToString(" ")
                                .ifBlank { "Z" }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "Create a Zentora Account",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Enter your name and optional photo",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = !isProcessingAvatar) {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(
                                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                                )
                                            )
                                        }
                                        .testTag("register_avatar_picker"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isProcessingAvatar) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.accentBlue
                                        )
                                    } else {
                                        UserAvatar(
                                            label = previewLabel,
                                            avatarDataUri = avatarDataUri,
                                            size = 84.dp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(colors.accentBlue),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AddAPhoto,
                                                contentDescription = "Choose photo",
                                                tint = colors.accentBlueOn,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (avatarDataUri == null) "Add photo" else "Change photo",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentBlue,
                                        modifier = Modifier
                                            .clickable(enabled = !isProcessingAvatar) {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(
                                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                                    )
                                                )
                                            }
                                            .padding(4.dp)
                                    )
                                    if (avatarDataUri != null) {
                                        Text(
                                            text = "Remove",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textMuted,
                                            modifier = Modifier
                                                .clickable { avatarDataUri = null }
                                                .padding(4.dp)
                                                .testTag("register_remove_avatar_button")
                                        )
                                    }
                                }

                                if (!avatarError.isNullOrBlank()) {
                                    InlineErrorBanner(message = avatarError!!)
                                }

                                GoogleOutlinedTextField(
                                    value = firstName,
                                    onValueChange = { firstName = it.take(40) },
                                    label = "First name",
                                    testTagName = "register_first_name_input",
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    )
                                )

                                GoogleOutlinedTextField(
                                    value = lastName,
                                    onValueChange = { lastName = it.take(40) },
                                    label = "Last name",
                                    testTagName = "register_last_name_input",
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    )
                                )
                            }
                        }

                        2 -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "Basic information",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Enter your birthday and gender",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 56.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { showDatePicker = true }
                                            .testTag("register_dob_picker_button"),
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(
                                            1.dp,
                                            if (dobEntered && !dobValid) colors.error else colors.outlineResting
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Date of birth",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textSecondary
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = if (dobEntered) dobIso else "YYYY-MM-DD",
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontFamily = ZentoraMonoFamily
                                                    ),
                                                    color = if (dobEntered) colors.textPrimary else colors.textMuted
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarToday,
                                                contentDescription = "Select date of birth",
                                                tint = colors.accentBlue,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    if (dobEntered && !dobValid) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        InlineErrorBanner(
                                            message = "You must be at least 13 years old to create an account."
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Gender",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    GenderOptions.forEach { option ->
                                        val selected = gender == option
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    gender = option
                                                }
                                                .testTag("register_gender_${option.lowercase().replace(" ", "_")}"),
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (selected) colors.accentBlueTint else Color.Transparent,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) colors.accentBlue else colors.outlineResting.copy(alpha = 0.7f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = if (selected) colors.textPrimary else colors.textSecondary
                                                )
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = colors.accentBlue,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "Choose your Zentora address",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Pick a unique @zentora username",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                GoogleOutlinedTextField(
                                    value = username,
                                    onValueChange = { input ->
                                        username = input.lowercase().filter {
                                            it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.'
                                        }.take(30)
                                    },
                                    label = "Username",
                                    suffixText = "@zentora",
                                    testTagName = "register_username_input",
                                    useMonospace = true,
                                    isError = (cleanUser.isNotEmpty() && !usernameFormatValid) || unavailableReason != null,
                                    supportingText = when {
                                        cleanUser.isEmpty() -> "3–30 lowercase letters, numbers, dots, or underscores"
                                        !usernameFormatValid -> "Use 3–30 characters: a-z, 0-9, _ or ."
                                        else -> "$cleanUser@zentora"
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Ascii,
                                        imeAction = ImeAction.Done
                                    )
                                )

                                when {
                                    isCheckingUsername -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = colors.accentBlue
                                            )
                                            Text(
                                                text = "Checking availability...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }

                                    isUsernameAvailable -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                tint = colors.verified,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = "$cleanUser@zentora is available",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = ZentoraMonoFamily
                                                ),
                                                color = colors.verified
                                            )
                                        }
                                    }

                                    unavailableReason != null -> {
                                        InlineErrorBanner(message = unavailableReason)
                                    }
                                }
                            }
                        }

                        4 -> {
                            val hasLetterAndNumber = password.any { it.isLetter() } &&
                                password.any { it.isDigit() || !it.isLetterOrDigit() }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "Create a strong password",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Add a password and 6-digit Security PIN",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                GoogleOutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it.take(128) },
                                    label = "Password",
                                    testTagName = "register_password_input",
                                    isPassword = true,
                                    passwordVisible = passwordVisible,
                                    onTogglePassword = { passwordVisible = !passwordVisible },
                                    isError = password.isNotEmpty() && !passwordLengthOk,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    )
                                )

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RequirementIndicatorRow(
                                        text = "8 to 128 characters",
                                        satisfied = passwordLengthOk
                                    )
                                    RequirementIndicatorRow(
                                        text = "Mix of letters and numbers or symbols",
                                        satisfied = hasLetterAndNumber
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                SixDigitPinInput(
                                    value = securityPin,
                                    onValueChange = { securityPin = it },
                                    label = "6-digit Security PIN (recommended for 2-Step Verification)",
                                    maskDigits = true,
                                    isError = securityPin.isNotEmpty() && securityPin.length < 6,
                                    testTagName = "register_pin_input"
                                )

                                if (securityPin.isNotEmpty() && securityPin.length < 6) {
                                    InlineErrorBanner(message = "Enter all 6 digits or leave empty.")
                                }
                            }
                        }
                    }
                }
            }

            // Bottom-anchored Google action bar
            GoogleActionFooter(
                leftText = if (currentStep == 1) "Sign in instead" else stringResource(R.string.action_back),
                onLeftClick = ::goBack,
                rightText = if (currentStep == 4) "Create" else stringResource(R.string.action_next),
                rightLoading = isLoading || (currentStep == 3 && isCheckingUsername),
                rightEnabled = when (currentStep) {
                    1 -> firstName.isNotBlank() && lastName.isNotBlank() && !isProcessingAvatar
                    2 -> dobValid && gender.isNotBlank()
                    3 -> usernameFormatValid && isUsernameAvailable
                    4 -> passwordLengthOk && pinValidOrEmpty
                    else -> false
                },
                leftTestTag = "register_back_button",
                rightTestTag = "register_next_button",
                onRightClick = {
                    focusManager.clearFocus()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (currentStep < 4) {
                        currentStep += 1
                    } else {
                        onSubmitRegistration(
                            firstName.trim(),
                            lastName.trim(),
                            dobIso,
                            gender,
                            cleanUser,
                            password,
                            securityPin.takeIf { it.length == 6 },
                            avatarDataUri
                        )
                    }
                }
            )
        }
    }

    if (showDatePicker) {
        val initialMillis = AvatarImageUtil.parseIsoDateToUtcMillis(dobIso)
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = colors.searchSurface),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dobIso = AvatarImageUtil.formatUtcMillisToIsoDate(millis)
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("dob_picker_confirm_button")
                ) {
                    Text(text = "Select", color = colors.accentBlue)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.testTag("dob_picker_cancel_button")
                ) {
                    Text(text = "Cancel", color = colors.textSecondary)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = colors.searchSurface,
                    titleContentColor = colors.textPrimary,
                    headlineContentColor = colors.textPrimary,
                    weekdayContentColor = colors.textMuted,
                    dayContentColor = colors.textPrimary,
                    selectedDayContainerColor = colors.accentBlue,
                    selectedDayContentColor = colors.accentBlueOn,
                    todayContentColor = colors.accentBlue,
                    todayDateBorderColor = colors.accentBlue,
                    yearContentColor = colors.textPrimary,
                    selectedYearContainerColor = colors.accentBlue,
                    selectedYearContentColor = colors.accentBlueOn,
                    navigationContentColor = colors.textPrimary
                )
            )
        }
    }
}

@Composable
private fun RequirementIndicatorRow(
    text: String,
    satisfied: Boolean
) {
    val colors = ZentoraThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (satisfied) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (satisfied) colors.verified else colors.textMuted,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (satisfied) colors.verified else colors.textMuted
        )
    }
}
