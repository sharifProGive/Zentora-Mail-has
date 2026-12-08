package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DateFormatterUtil
import com.example.data.model.MailItem
import com.example.ui.components.CopyCodePill
import com.example.ui.components.HairlineDivider
import com.example.ui.components.TonalSenderAvatar
import com.example.ui.theme.ZentoraMonoFamily
import com.example.ui.theme.ZentoraThemeTokens

@Composable
fun MailReaderScreen(
    mail: MailItem,
    isSent: Boolean,
    onBack: () -> Unit,
    onReply: (recipient: String, subject: String) -> Unit,
    onCopyOtp: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val colors = ZentoraThemeTokens.colors
    val otpCode = mail.extractOtpCode()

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("reader_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = colors.textPrimary
                )
            }

            if (!isSent) {
                IconButton(
                    onClick = {
                        val replySubject = if (mail.subject.startsWith("Re:", ignoreCase = true)) {
                            mail.subject
                        } else {
                            "Re: ${mail.subject}"
                        }
                        onReply(mail.senderId, replySubject)
                    },
                    modifier = Modifier.testTag("reader_reply_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = "Reply",
                        tint = colors.textPrimary
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = mail.subject.ifBlank { "(No subject)" },
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 28.sp
                ),
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TonalSenderAvatar(
                    label = if (isSent) mail.receiverId else mail.senderId,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = mail.senderId,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ZentoraMonoFamily,
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = DateFormatterUtil.formatCompact(mail.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "to ${mail.receiverId}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = ZentoraMonoFamily
                        ),
                        color = colors.textSecondary
                    )
                }
            }

            if (otpCode != null) {
                Spacer(modifier = Modifier.height(18.dp))
                CopyCodePill(
                    code = otpCode,
                    onCopy = onCopyOtp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(18.dp))

            SelectionContainer {
                Text(
                    text = mail.body,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        lineHeight = 24.sp
                    ),
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = DateFormatterUtil.formatFull(mail.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }
    }
}
