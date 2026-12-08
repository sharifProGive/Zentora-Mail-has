package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Outbox
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DateFormatterUtil
import com.example.data.model.MailItem
import com.example.data.model.UserSession
import com.example.ui.components.CopyCodePill
import com.example.ui.components.TonalSenderAvatar
import com.example.ui.components.UserAvatar
import com.example.ui.theme.ZentoraThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MailFolderScreen(
    folderLabel: String,
    isSentFolder: Boolean,
    session: UserSession,
    mails: List<MailItem>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isLoading: Boolean,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    onAvatarClick: () -> Unit,
    onRefresh: () -> Unit,
    onOpenMail: (MailItem) -> Unit,
    onCopyOtp: (String) -> Unit
) {
    val colors = ZentoraThemeTokens.colors
    val refreshState = rememberPullToRefreshState()

    val filteredMails = remember(mails, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            mails
        } else {
            mails.filter { mail ->
                mail.senderId.contains(q, ignoreCase = true) ||
                    mail.receiverId.contains(q, ignoreCase = true) ||
                    mail.subject.contains(q, ignoreCase = true) ||
                    mail.body.contains(q, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.mailCanvas)
    ) {
        GmailPillSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            session = session,
            showMenuButton = showMenuButton,
            onMenuClick = onMenuClick,
            onAvatarClick = onAvatarClick
        )

        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = onRefresh,
            state = refreshState,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = refreshState,
                    isRefreshing = isLoading,
                    containerColor = colors.searchSurface,
                    color = colors.accentBlue,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        ) {
            if (filteredMails.isEmpty() && !isLoading) {
                val emptyIcon = when {
                    searchQuery.isNotBlank() -> Icons.Outlined.SearchOff
                    isSentFolder -> Icons.Outlined.Outbox
                    else -> Icons.Outlined.Inbox
                }
                val emptyText = when {
                    searchQuery.isNotBlank() -> stringResource(R.string.empty_search)
                    isSentFolder -> stringResource(R.string.empty_sent)
                    else -> stringResource(R.string.empty_inbox)
                }
                EmptyMailPlaceholder(icon = emptyIcon, message = emptyText)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(if (isSentFolder) "sent_mail_list" else "inbox_mail_list"),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    item(key = "folder_section_header") {
                        Text(
                            text = folderLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.8.sp
                            ),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 6.dp
                            )
                        )
                    }

                    items(filteredMails, key = { it.id }) { mail ->
                        if (isSentFolder) {
                            SentMailRow(
                                mail = mail,
                                onClick = { onOpenMail(mail) }
                            )
                        } else {
                            InboxMailRow(
                                mail = mail,
                                onClick = { onOpenMail(mail) },
                                onCopyOtp = onCopyOtp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GmailPillSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    session: UserSession,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val colors = ZentoraThemeTokens.colors
    val accountDesc = stringResource(R.string.cd_account)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(48.dp),
        shape = RoundedCornerShape(24.dp),
        color = colors.searchSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showMenuButton) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("drawer_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = stringResource(R.string.cd_menu),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(16.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_mail_placeholder),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        color = colors.textPrimary
                    ),
                    cursorBrush = SolidColor(colors.accentBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_mail_input")
                )
            }

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("clear_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onAvatarClick)
                    .semantics { contentDescription = accountDesc }
                    .testTag("search_bar_avatar_button"),
                contentAlignment = Alignment.Center
            ) {
                UserAvatar(
                    label = session.displayName,
                    avatarDataUri = session.avatar,
                    size = 30.dp
                )
            }
        }
    }
}

@Composable
private fun InboxMailRow(
    mail: MailItem,
    onClick: () -> Unit,
    onCopyOtp: (String) -> Unit
) {
    val colors = ZentoraThemeTokens.colors
    val unread = mail.isUnread
    val otpCode = mail.extractOtpCode()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("inbox_row_${mail.id}"),
        verticalAlignment = Alignment.Top
    ) {
        TonalSenderAvatar(
            label = mail.senderId,
            size = 40.dp,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = mail.senderId,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (unread) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = DateFormatterUtil.formatCompact(mail.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (unread) colors.accentBlue else colors.textMuted
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = mail.subject.ifBlank { "(No subject)" },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (unread) colors.textPrimary else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = mail.body.replace('\n', ' ').trim(),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (otpCode != null) {
                Spacer(modifier = Modifier.height(10.dp))
                CopyCodePill(
                    code = otpCode,
                    onCopy = onCopyOtp
                )
            }
        }
    }
}

@Composable
private fun SentMailRow(
    mail: MailItem,
    onClick: () -> Unit
) {
    val colors = ZentoraThemeTokens.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("sent_row_${mail.id}"),
        verticalAlignment = Alignment.Top
    ) {
        TonalSenderAvatar(
            label = mail.receiverId,
            size = 40.dp,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "To: ${mail.receiverId}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = DateFormatterUtil.formatCompact(mail.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = colors.textMuted
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = mail.subject.ifBlank { "(No subject)" },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = mail.body.replace('\n', ' ').trim(),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyMailPlaceholder(
    icon: ImageVector,
    message: String
) {
    val colors = ZentoraThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary
            )
        }
    }
}
