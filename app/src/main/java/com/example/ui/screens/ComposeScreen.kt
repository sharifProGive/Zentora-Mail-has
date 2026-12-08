package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.ZentoraMonoFamily
import com.example.ui.theme.ZentoraThemeTokens

@Composable
fun ComposeScreen(
    fromZentoraId: String,
    initialRecipient: String,
    initialSubject: String,
    isSending: Boolean,
    onClose: () -> Unit,
    onSend: (receiverId: String, subject: String, body: String) -> Unit
) {
    BackHandler(enabled = !isSending, onBack = onClose)

    val colors = ZentoraThemeTokens.colors
    var recipient by rememberSaveable(initialRecipient) { mutableStateOf(initialRecipient) }
    var subject by rememberSaveable(initialSubject) { mutableStateOf(initialSubject) }
    var body by rememberSaveable { mutableStateOf("") }

    val canSend = recipient.isNotBlank() && subject.isNotBlank() && body.isNotBlank() && !isSending

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.mailCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onClose,
                    enabled = !isSending,
                    modifier = Modifier.testTag("compose_close_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.action_compose),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
            }

            IconButton(
                onClick = { onSend(recipient, subject, body) },
                enabled = canSend,
                modifier = Modifier.testTag("compose_send_button")
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        strokeCap = StrokeCap.Round,
                        color = colors.accentBlue
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send),
                        tint = if (canSend) colors.accentBlue else colors.textMuted
                    )
                }
            }
        }

        HairlineDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "From",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                modifier = Modifier.width(64.dp)
            )
            Text(
                text = fromZentoraId,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ZentoraMonoFamily),
                color = colors.textSecondary
            )
        }

        HairlineDivider()

        ComposeFieldRow(
            label = "To",
            value = recipient,
            onValueChange = { recipient = it },
            placeholder = "user@zentora",
            useMonospace = true,
            testTagName = "compose_to_input",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            )
        )

        HairlineDivider()

        ComposeFieldRow(
            label = "Subject",
            value = subject,
            onValueChange = { subject = it },
            placeholder = "Subject",
            useMonospace = false,
            testTagName = "compose_subject_input",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            )
        )

        HairlineDivider()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            if (body.isEmpty()) {
                Text(
                    text = "Compose email",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted
                )
            }
            BasicTextField(
                value = body,
                onValueChange = { body = it },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("compose_body_input"),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accentBlue),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                )
            )
        }
    }
}

@Composable
private fun ComposeFieldRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    useMonospace: Boolean,
    testTagName: String,
    keyboardOptions: KeyboardOptions
) {
    val colors = ZentoraThemeTokens.colors
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        color = colors.textPrimary,
        fontFamily = if (useMonospace) ZentoraMonoFamily else FontFamily.Default
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            modifier = Modifier.width(64.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle,
                    color = colors.textMuted
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = textStyle,
                cursorBrush = SolidColor(colors.accentBlue),
                keyboardOptions = keyboardOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTagName)
            )
        }
    }
}
