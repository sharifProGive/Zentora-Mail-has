package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.UserSession
import com.example.ui.components.GoogleOutlinedTextField
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineErrorBanner
import com.example.ui.components.SixDigitPinInput
import com.example.ui.components.UserAvatar
import com.example.ui.theme.ZentoraMonoFamily
import com.example.ui.theme.ZentoraThemeTokens
import com.example.util.AvatarImageUtil
import kotlinx.coroutines.launch

private val AccountGenderOptions = listOf(
    "Male",
    "Female",
    "Other",
    "Prefer not to say"
)

@Composable
fun AccountSecurityScreen(
    session: UserSession,
    isUpdatingProfile: Boolean,
    onBack: () -> Unit,
    onCopyZentoraId: (String) -> Unit,
    onUpdateProfile: (
        firstName: String,
        lastName: String,
        dob: String,
        gender: String,
        avatar: String?,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleTwoFactor: (
        enabled: Boolean,
        securityPin: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)

    val colors = ZentoraThemeTokens.colors
    val haptic = LocalHapticFeedback.current

    var showEditProfileDialog by rememberSaveable { mutableStateOf(false) }
    var pendingTwoFactorTarget by rememberSaveable { mutableStateOf<Boolean?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.mailCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("account_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.nav_security),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        }

        HairlineDivider()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Account identity card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.searchSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        UserAvatar(
                            label = session.displayName,
                            avatarDataUri = session.avatar,
                            size = 76.dp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = session.displayName,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCopyZentoraId(session.zentoraId)
                                }
                                .testTag("copy_zentora_id_button"),
                            shape = RoundedCornerShape(20.dp),
                            color = colors.elevatedSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = session.zentoraId,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = ZentoraMonoFamily
                                    ),
                                    color = colors.accentBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        if (session.dob.isNotBlank() || session.gender.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val meta = listOf(session.dob, session.gender)
                                .filter { it.isNotBlank() }
                                .joinToString("  •  ")
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = ZentoraMonoFamily
                                ),
                                color = colors.textMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { showEditProfileDialog = true }
                                .testTag("edit_profile_button"),
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, colors.outlineResting.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = colors.accentBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Edit Profile",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentBlue
                                )
                            }
                        }
                    }
                }

                // Security & 2FA card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.searchSurface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = if (session.twoFactorEnabled) colors.verified else colors.textMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "2-Step Verification",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 15.sp
                                        ),
                                        color = colors.textPrimary
                                    )
                                    if (session.twoFactorEnabled) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.verifiedBg
                                        ) {
                                            Text(
                                                text = "On",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.verified,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (session.twoFactorEnabled) {
                                        "Protect sign-in with your 6-digit Security PIN or Inbox OTP"
                                    } else {
                                        "Add a second step when signing in to Zentora Mail"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Switch(
                            checked = session.twoFactorEnabled,
                            onCheckedChange = { target ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pendingTwoFactorTarget = target
                            },
                            enabled = !isUpdatingProfile,
                            modifier = Modifier.testTag("two_factor_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.accentBlueOn,
                                checkedTrackColor = colors.accentBlue,
                                uncheckedThumbColor = colors.textSecondary,
                                uncheckedTrackColor = colors.elevatedSurface,
                                uncheckedBorderColor = colors.outlineResting
                            )
                        )
                    }
                }

                // Sign out button
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSignOut)
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.searchSurface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.action_sign_out),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.error
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.brand_org),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            session = session,
            isSaving = isUpdatingProfile,
            onDismiss = { if (!isUpdatingProfile) showEditProfileDialog = false },
            onSave = { first, last, dob, gender, avatar ->
                onUpdateProfile(first, last, dob, gender, avatar) {
                    showEditProfileDialog = false
                }
            }
        )
    }

    pendingTwoFactorTarget?.let { targetEnabled ->
        TwoFactorPinConfirmDialog(
            targetEnabled = targetEnabled,
            isSaving = isUpdatingProfile,
            onDismiss = { if (!isUpdatingProfile) pendingTwoFactorTarget = null },
            onConfirm = { pin, onInlineError ->
                onToggleTwoFactor(
                    targetEnabled,
                    pin,
                    { pendingTwoFactorTarget = null },
                    onInlineError
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileDialog(
    session: UserSession,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (firstName: String, lastName: String, dob: String, gender: String, avatar: String?) -> Unit
) {
    val colors = ZentoraThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val fallbackParts = session.displayName.trim().split(" ", limit = 2)
    var firstName by rememberSaveable {
        mutableStateOf(session.firstName.ifBlank { fallbackParts.getOrNull(0).orEmpty() })
    }
    var lastName by rememberSaveable {
        mutableStateOf(session.lastName.ifBlank { fallbackParts.getOrNull(1).orEmpty() })
    }
    var dobIso by rememberSaveable { mutableStateOf(session.dob) }
    var gender by rememberSaveable { mutableStateOf(session.gender) }
    var avatarDataUri by rememberSaveable { mutableStateOf(session.avatar) }
    var isProcessingPhoto by rememberSaveable { mutableStateOf(false) }
    var photoError by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    val dobValid = dobIso.isBlank() || AvatarImageUtil.isAtLeast13YearsOld(dobIso)

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                photoError = null
                val encoded = AvatarImageUtil.encodeUriToBase64DataUri(context, uri)
                isProcessingPhoto = false
                if (encoded != null) {
                    avatarDataUri = encoded
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    photoError = "Could not process selected photo."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.searchSurface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(text = "Edit Profile", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isProcessingPhoto && !isSaving) {
                                photoLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            }
                            .testTag("edit_profile_avatar_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isProcessingPhoto) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.accentBlue
                            )
                        } else {
                            UserAvatar(
                                label = firstName.ifBlank { session.displayName },
                                avatarDataUri = avatarDataUri,
                                size = 62.dp
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddAPhoto,
                                    contentDescription = "Change photo",
                                    tint = colors.accentBlueOn,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Profile photo",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Choose photo",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentBlue,
                                modifier = Modifier.clickable(enabled = !isProcessingPhoto && !isSaving) {
                                    photoLauncher.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                }
                            )
                            if (!avatarDataUri.isNullOrBlank()) {
                                Text(
                                    text = "Remove",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted,
                                    modifier = Modifier.clickable(enabled = !isSaving) {
                                        avatarDataUri = ""
                                    }
                                )
                            }
                        }
                    }
                }

                if (!photoError.isNullOrBlank()) {
                    InlineErrorBanner(message = photoError!!)
                }

                GoogleOutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it.take(40) },
                    label = "First name",
                    testTagName = "edit_profile_first_name",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )

                GoogleOutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it.take(40) },
                    label = "Last name",
                    testTagName = "edit_profile_last_name",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(enabled = !isSaving) { showDatePicker = true }
                        .testTag("edit_profile_dob_button"),
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (!dobValid) colors.error else colors.outlineResting
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Date of birth",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = dobIso.ifBlank { "YYYY-MM-DD" },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = ZentoraMonoFamily
                                ),
                                color = if (dobIso.isNotBlank()) colors.textPrimary else colors.textMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = "Select date of birth",
                            tint = colors.accentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (!dobValid) {
                    InlineErrorBanner(message = "Must be at least 13 years old.")
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Gender",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    AccountGenderOptions.forEach { option ->
                        val selected = gender == option
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(enabled = !isSaving) { gender = option },
                            shape = RoundedCornerShape(4.dp),
                            color = if (selected) colors.accentBlueTint else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.accentBlue else colors.outlineResting.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) colors.textPrimary else colors.textSecondary
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.accentBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        firstName.trim(),
                        lastName.trim(),
                        dobIso.trim(),
                        gender.trim(),
                        avatarDataUri?.takeIf { it.isNotBlank() }
                    )
                },
                enabled = firstName.isNotBlank() && lastName.isNotBlank() && dobValid && !isProcessingPhoto && !isSaving,
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentBlue,
                    contentColor = colors.accentBlueOn
                ),
                modifier = Modifier.testTag("save_profile_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        strokeCap = StrokeCap.Round,
                        color = colors.accentBlueOn
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = "Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
                modifier = Modifier.testTag("cancel_profile_button")
            ) {
                Text(text = "Cancel", color = colors.textSecondary)
            }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = AvatarImageUtil.parseIsoDateToUtcMillis(dobIso)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = colors.searchSurface),
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        dobIso = AvatarImageUtil.formatUtcMillisToIsoDate(millis)
                    }
                    showDatePicker = false
                }) {
                    Text(text = "Select", color = colors.accentBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(text = "Cancel", color = colors.textSecondary)
                }
            }
        ) {
            DatePicker(
                state = state,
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
private fun TwoFactorPinConfirmDialog(
    targetEnabled: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (pin: String, onError: (String) -> Unit) -> Unit
) {
    val colors = ZentoraThemeTokens.colors
    var pin by rememberSaveable { mutableStateOf("") }
    var inlineError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.searchSurface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (targetEnabled) "Turn on 2-Step Verification" else "Turn off 2-Step Verification",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Enter your 6-digit Security PIN to confirm this change.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                SixDigitPinInput(
                    value = pin,
                    onValueChange = {
                        pin = it
                        inlineError = null
                    },
                    maskDigits = true,
                    isError = !inlineError.isNullOrBlank(),
                    testTagName = "two_factor_confirm_pin_input"
                )

                if (!inlineError.isNullOrBlank()) {
                    InlineErrorBanner(message = inlineError!!)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    inlineError = null
                    onConfirm(pin) { err -> inlineError = err }
                },
                enabled = pin.length == 6 && !isSaving,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentBlue,
                    contentColor = colors.accentBlueOn
                ),
                modifier = Modifier.testTag("confirm_two_factor_toggle_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        strokeCap = StrokeCap.Round,
                        color = colors.accentBlueOn
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (targetEnabled) "Turn on" else "Turn off",
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
                modifier = Modifier.testTag("cancel_two_factor_toggle_button")
            ) {
                Text(text = "Cancel", color = colors.textSecondary)
            }
        }
    )
}
