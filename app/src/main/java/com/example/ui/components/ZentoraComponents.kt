package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AvatarTonalAmber
import com.example.ui.theme.AvatarTonalBlue
import com.example.ui.theme.AvatarTonalCoral
import com.example.ui.theme.AvatarTonalMint
import com.example.ui.theme.ZentoraMonoFamily
import com.example.ui.theme.ZentoraThemeTokens
import com.example.util.AvatarImageUtil
import kotlin.math.abs

/**
 * Minimal geometric Zentora "Z" mark rendered purely with Compose Canvas.
 */
@Composable
fun ZentoraMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val colors = ZentoraThemeTokens.colors
    val markDescription = stringResource(R.string.cd_brand_mark)

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = markDescription }
    ) {
        val w = this.size.width
        val h = this.size.height

        // Top crisp bar
        val topBar = Path().apply {
            moveTo(w * 0.14f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.30f)
            lineTo(w * 0.14f, h * 0.30f)
            close()
        }
        drawPath(path = topBar, color = colors.textPrimary, style = Fill)

        // Material periwinkle diagonal spine
        val diagonal = Path().apply {
            moveTo(w * 0.86f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.31f)
            lineTo(w * 0.34f, h * 0.84f)
            lineTo(w * 0.14f, h * 0.84f)
            lineTo(w * 0.14f, h * 0.69f)
            lineTo(w * 0.66f, h * 0.16f)
            close()
        }
        drawPath(path = diagonal, color = colors.accentBlue, style = Fill)

        // Bottom anchoring bar
        val bottomBar = Path().apply {
            moveTo(w * 0.36f, h * 0.70f)
            lineTo(w * 0.86f, h * 0.70f)
            lineTo(w * 0.86f, h * 0.84f)
            lineTo(w * 0.22f, h * 0.84f)
            close()
        }
        drawPath(path = bottomBar, color = colors.textPrimary, style = Fill)
    }
}

private val TonalAvatarColors = listOf(
    AvatarTonalBlue,
    AvatarTonalCoral,
    AvatarTonalMint,
    AvatarTonalAmber
)

/**
 * Gmail Material You circular sender avatar with soft tonal fill and dark #041E49 initial.
 */
@Composable
fun TonalSenderAvatar(
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val colors = ZentoraThemeTokens.colors
    val cleaned = label.trim().removePrefix("@")
    val initial = cleaned.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "Z"
    val fillColor = TonalAvatarColors[abs(cleaned.lowercase().hashCode()) % TonalAvatarColors.size]

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fillColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = when {
                    size >= 56.dp -> 22.sp
                    size >= 38.dp -> 16.sp
                    else -> 13.sp
                }
            ),
            color = colors.avatarInk
        )
    }
}

/**
 * Displays decoded Base64 photo if valid, otherwise falls back cleanly to TonalSenderAvatar.
 */
@Composable
fun UserAvatar(
    label: String,
    avatarDataUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val decodedBitmap = remember(avatarDataUri) {
        AvatarImageUtil.decodeBase64Avatar(avatarDataUri)
    }
    if (decodedBitmap != null) {
        Image(
            bitmap = decodedBitmap,
            contentDescription = label,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        TonalSenderAvatar(
            label = label,
            modifier = modifier,
            size = size
        )
    }
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 0.5.dp,
        color = ZentoraThemeTokens.colors.divider
    )
}

/**
 * Gmail-style inline OTP pill button right below message snippet.
 */
@Composable
fun CopyCodePill(
    code: String,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZentoraThemeTokens.colors
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCopy(code)
            }
            .testTag("copy_code_pill_$code"),
        shape = RoundedCornerShape(20.dp),
        color = colors.elevatedSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.cd_copy),
                tint = colors.textPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Copy code: $code",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = ZentoraMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp
                ),
                color = colors.textPrimary
            )
        }
    }
}

/**
 * Google Sign-In verified account pill badge (e.g. sharif@zentora).
 */
@Composable
fun AccountPillBadge(
    zentoraId: String,
    modifier: Modifier = Modifier,
    onChangeClick: (() -> Unit)? = null
) {
    val colors = ZentoraThemeTokens.colors
    Surface(
        modifier = modifier
            .then(
                if (onChangeClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onChangeClick)
                        .testTag("account_pill_badge")
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, colors.outlineResting.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TonalSenderAvatar(label = zentoraId, size = 22.dp)
            Text(
                text = zentoraId,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = ZentoraMonoFamily,
                    fontSize = 13.sp
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun InlineErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    val colors = ZentoraThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = colors.error,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.error,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Google Account Sign-In outlined text input with RoundedCornerShape(4.dp),
 * #8E918F resting border, #8AB4F8 focused border, and floating label.
 */
@Composable
fun GoogleOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    testTagName: String = "",
    singleLine: Boolean = true,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    useMonospace: Boolean = false,
    suffixText: String? = null,
    supportingText: String? = null,
    supportingColor: Color? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = ZentoraThemeTokens.colors
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 16.sp,
        fontFamily = if (useMonospace) ZentoraMonoFamily else MaterialTheme.typography.bodyLarge.fontFamily
    )

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTagName.isNotEmpty()) Modifier.testTag(testTagName) else Modifier),
            singleLine = singleLine,
            textStyle = textStyle,
            label = {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            suffix = if (!suffixText.isNullOrBlank()) {
                {
                    Text(
                        text = suffixText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = ZentoraMonoFamily
                        ),
                        color = colors.textMuted
                    )
                }
            } else {
                null
            },
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            trailingIcon = if (isPassword && onTogglePassword != null) {
                {
                    IconButton(
                        onClick = onTogglePassword,
                        modifier = Modifier.testTag("${testTagName}_toggle")
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = stringResource(R.string.cd_toggle_password),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                null
            },
            isError = isError,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(4.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                errorContainerColor = Color.Transparent,
                focusedBorderColor = colors.accentBlue,
                unfocusedBorderColor = colors.outlineResting,
                errorBorderColor = colors.error,
                focusedLabelColor = colors.accentBlue,
                unfocusedLabelColor = colors.textSecondary,
                errorLabelColor = colors.error,
                cursorColor = colors.accentBlue,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary
            )
        )

        if (!supportingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (supportingText.contains("@zentora")) {
                        ZentoraMonoFamily
                    } else {
                        FontFamily.Default
                    }
                ),
                color = supportingColor ?: if (isError) colors.error else colors.textMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

/**
 * Bottom action row matching Google Account Sign-In:
 * Left-aligned #8AB4F8 text action, right-aligned solid #8AB4F8 button (#062E6F text, 40.dp height, 6.dp radius).
 */
@Composable
fun GoogleActionFooter(
    leftText: String?,
    onLeftClick: (() -> Unit)?,
    rightText: String,
    onRightClick: () -> Unit,
    modifier: Modifier = Modifier,
    rightEnabled: Boolean = true,
    rightLoading: Boolean = false,
    leftTestTag: String = "google_footer_left_button",
    rightTestTag: String = "google_footer_right_button"
) {
    val colors = ZentoraThemeTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (!leftText.isNullOrBlank() && onLeftClick != null) {
            TextButton(
                onClick = onLeftClick,
                enabled = !rightLoading,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag(leftTestTag)
            ) {
                Text(
                    text = leftText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    ),
                    color = colors.accentBlue
                )
            }
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }

        Button(
            onClick = onRightClick,
            enabled = rightEnabled && !rightLoading,
            modifier = Modifier
                .defaultMinSize(minWidth = 88.dp, minHeight = 40.dp)
                .height(40.dp)
                .testTag(rightTestTag),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accentBlue,
                contentColor = colors.accentBlueOn,
                disabledContainerColor = colors.accentBlue.copy(alpha = 0.30f),
                disabledContentColor = colors.accentBlueOn.copy(alpha = 0.6f)
            )
        ) {
            if (rightLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    strokeCap = StrokeCap.Round,
                    color = colors.accentBlueOn
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = rightText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            )
        }
    }
}

/**
 * 6-digit segmented monospace PIN / OTP input.
 */
@Composable
fun SixDigitPinInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    maskDigits: Boolean = false,
    isError: Boolean = false,
    testTagName: String = "six_digit_pin_input",
    onComplete: (() -> Unit)? = null
) {
    val colors = ZentoraThemeTokens.colors
    val haptic = LocalHapticFeedback.current

    Column(modifier = modifier.fillMaxWidth()) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = value,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(6)
                    if (filtered != value) {
                        if (filtered.length > value.length) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onValueChange(filtered)
                        if (filtered.length == 6 && value.length < 6) {
                            onComplete?.invoke()
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (value.length == 6) onComplete?.invoke()
                    }
                ),
                cursorBrush = SolidColor(colors.accentBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .alpha(0.01f)
                    .testTag(testTagName)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (index in 0 until 6) {
                    val char = value.getOrNull(index)
                    val isCurrent = index == value.length || (value.length == 6 && index == 5)
                    val borderColor = when {
                        isError -> colors.error
                        isCurrent -> colors.accentBlue
                        else -> colors.outlineResting
                    }
                    val borderWidth = if (isCurrent || isError) 1.5.dp else 1.dp

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .border(borderWidth, borderColor, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (char != null) {
                            if (maskDigits) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(colors.textPrimary)
                                )
                            } else {
                                Text(
                                    text = char.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = ZentoraMonoFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 20.sp
                                    ),
                                    color = colors.textPrimary
                                )
                            }
                        } else if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(20.dp)
                                    .background(colors.accentBlue.copy(alpha = 0.8f))
                            )
                        }
                    }
                }
            }
        }
    }
}
