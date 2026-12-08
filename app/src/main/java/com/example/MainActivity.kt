package com.example

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Outbox
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Outbox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.MailItem
import com.example.ui.components.HairlineDivider
import com.example.ui.components.ZentoraMark
import com.example.ui.screens.AccountSecurityScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ComposeScreen
import com.example.ui.screens.MailFolderScreen
import com.example.ui.screens.MailReaderScreen
import com.example.ui.theme.ZentoraMonoFamily
import com.example.ui.theme.ZentoraTheme
import com.example.ui.theme.ZentoraThemeTokens
import com.example.ui.viewmodel.MailFolder
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            ZentoraTheme {
                val vm: MainViewModel = viewModel()
                ZentoraMailApp(viewModel = vm)
            }
        }
    }
}

@Composable
private fun ZentoraMailApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = ZentoraThemeTokens.colors

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    fun copyToClipboard(label: String, text: String, confirmation: String, sensitive: Boolean) {
        copyTextSafely(context, label, text, sensitive)
        viewModel.showMessage(confirmation)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = if (uiState.session == null) colors.authCanvas else colors.mailCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.elevatedSurface,
                    contentColor = colors.textPrimary,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }
    ) { _ ->
        val session = uiState.session
        when {
            session == null -> {
                AuthScreen(
                    mode = uiState.authMode,
                    signInStep = uiState.signInStep,
                    verifiedSignInId = uiState.verifiedSignInId,
                    accountNotFoundId = uiState.accountNotFoundId,
                    signInError = uiState.signInError,
                    twoFactorMethod = uiState.twoFactorMethod,
                    isLoading = uiState.isAuthLoading,
                    registerPrefillUsername = uiState.registerPrefillUsername,
                    usernameAvailability = uiState.usernameAvailability,
                    onSwitchToCreateAccount = viewModel::switchToCreateAccount,
                    onSwitchToSignIn = viewModel::switchToSignIn,
                    onCheckSignInAccount = viewModel::checkSignInAccount,
                    onChangeSignInAccount = viewModel::changeSignInAccount,
                    onSubmitSignInPassword = viewModel::submitSignInPassword,
                    onSelectTwoFactorMethod = viewModel::selectTwoFactorMethod,
                    onSubmitTwoFactorCode = viewModel::submitTwoFactorVerification,
                    onBackToPasswordStep = viewModel::backToPasswordStep,
                    onCheckRegisterUsername = viewModel::checkRegisterUsername,
                    onClearRegisterUsernameState = viewModel::clearRegisterUsernameState,
                    onSubmitRegistration = viewModel::submitRegistration
                )
            }

            uiState.showCompose -> {
                ComposeScreen(
                    fromZentoraId = session.zentoraId,
                    initialRecipient = uiState.composeInitialRecipient,
                    initialSubject = uiState.composeInitialSubject,
                    isSending = uiState.isSendingMail,
                    onClose = viewModel::closeCompose,
                    onSend = viewModel::sendMail
                )
            }

            uiState.selectedMail != null -> {
                val mail = uiState.selectedMail!!
                MailReaderScreen(
                    mail = mail,
                    isSent = uiState.selectedMailIsSent,
                    onBack = viewModel::closeMailReader,
                    onReply = { recipient, subject ->
                        viewModel.closeMailReader()
                        viewModel.openCompose(recipient = recipient, subject = subject)
                    },
                    onCopyOtp = { code ->
                        copyToClipboard("OTP Code", code, "Copied code: $code", true)
                    }
                )
            }

            uiState.showAccountScreen -> {
                AccountSecurityScreen(
                    session = session,
                    isUpdatingProfile = uiState.isUpdatingProfile,
                    onBack = viewModel::closeAccountScreen,
                    onCopyZentoraId = { id ->
                        copyToClipboard("Zentora ID", id, "Copied $id", false)
                    },
                    onUpdateProfile = viewModel::updateProfile,
                    onToggleTwoFactor = viewModel::toggleTwoFactor,
                    onSignOut = viewModel::signOut
                )
            }

            else -> {
                GmailDrawerShell(
                    uiState = uiState,
                    onSelectFolder = viewModel::selectFolder,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onRefreshInbox = { viewModel.refreshInbox() },
                    onRefreshSent = { viewModel.refreshSent() },
                    onOpenMail = viewModel::openMail,
                    onOpenCompose = { viewModel.openCompose() },
                    onOpenAccount = viewModel::openAccountScreen,
                    onCopyOtp = { code ->
                        copyToClipboard("OTP Code", code, "Copied code: $code", true)
                    },
                    onSignOut = viewModel::signOut
                )
            }
        }
    }
}

@Composable
private fun GmailDrawerShell(
    uiState: MainUiState,
    onSelectFolder: (MailFolder) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefreshInbox: () -> Unit,
    onRefreshSent: () -> Unit,
    onOpenMail: (MailItem, Boolean) -> Unit,
    onOpenCompose: () -> Unit,
    onOpenAccount: () -> Unit,
    onCopyOtp: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val colors = ZentoraThemeTokens.colors
    val session = uiState.session ?: return
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val unreadCount = uiState.inboxMails.count { it.isUnread }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val usePermanentDrawer = maxWidth >= 840.dp

        val mainContent: @Composable () -> Unit = {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = colors.mailCanvas,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = onOpenCompose,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .testTag("compose_fab"),
                        shape = RoundedCornerShape(16.dp),
                        containerColor = colors.fabContainer,
                        contentColor = colors.fabContent,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 3.dp,
                            pressedElevation = 4.dp
                        ),
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.cd_compose),
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.action_compose),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                            )
                        }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(innerPadding)
                ) {
                    val isSent = uiState.activeFolder == MailFolder.SENT
                    MailFolderScreen(
                        folderLabel = if (isSent) {
                            stringResource(R.string.nav_sent)
                        } else {
                            stringResource(R.string.nav_inbox)
                        },
                        isSentFolder = isSent,
                        session = session,
                        mails = if (isSent) uiState.sentMails else uiState.inboxMails,
                        searchQuery = uiState.searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        isLoading = if (isSent) uiState.isSentLoading else uiState.isInboxLoading,
                        showMenuButton = !usePermanentDrawer,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onAvatarClick = onOpenAccount,
                        onRefresh = if (isSent) onRefreshSent else onRefreshInbox,
                        onOpenMail = { mail -> onOpenMail(mail, isSent) },
                        onCopyOtp = onCopyOtp
                    )
                }
            }
        }

        if (usePermanentDrawer) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        modifier = Modifier.width(288.dp),
                        drawerContainerColor = colors.drawerSurface,
                        drawerContentColor = colors.textPrimary
                    ) {
                        ZentoraDrawerContent(
                            activeFolder = uiState.activeFolder,
                            unreadCount = unreadCount,
                            onSelectFolder = onSelectFolder,
                            onOpenAccount = onOpenAccount,
                            onSignOut = onSignOut
                        )
                    }
                },
                content = mainContent
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(300.dp),
                        drawerContainerColor = colors.drawerSurface,
                        drawerContentColor = colors.textPrimary
                    ) {
                        ZentoraDrawerContent(
                            activeFolder = uiState.activeFolder,
                            unreadCount = unreadCount,
                            onSelectFolder = { folder ->
                                scope.launch { drawerState.close() }
                                onSelectFolder(folder)
                            },
                            onOpenAccount = {
                                scope.launch { drawerState.close() }
                                onOpenAccount()
                            },
                            onSignOut = {
                                scope.launch { drawerState.close() }
                                onSignOut()
                            }
                        )
                    }
                },
                content = mainContent
            )
        }
    }
}

@Composable
private fun ZentoraDrawerContent(
    activeFolder: MailFolder,
    unreadCount: Int,
    onSelectFolder: (MailFolder) -> Unit,
    onOpenAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val colors = ZentoraThemeTokens.colors
    val itemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = colors.fabContainer.copy(alpha = 0.7f),
        selectedIconColor = colors.fabContent,
        selectedTextColor = colors.fabContent,
        unselectedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
        unselectedIconColor = colors.textSecondary,
        unselectedTextColor = colors.textPrimary
    )

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ZentoraMark(size = 24.dp)
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 20.sp
                ),
                color = colors.textPrimary
            )
        }

        HairlineDivider()
        Spacer(modifier = Modifier.height(10.dp))

        NavigationDrawerItem(
            selected = activeFolder == MailFolder.INBOX,
            onClick = { onSelectFolder(MailFolder.INBOX) },
            icon = {
                Icon(
                    imageVector = if (activeFolder == MailFolder.INBOX) {
                        Icons.Rounded.Inbox
                    } else {
                        Icons.Outlined.Inbox
                    },
                    contentDescription = null
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.nav_inbox),
                    style = MaterialTheme.typography.labelLarge
                )
            },
            badge = if (unreadCount > 0) {
                {
                    Text(
                        text = unreadCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ZentoraMonoFamily
                        ),
                        color = if (activeFolder == MailFolder.INBOX) {
                            colors.fabContent
                        } else {
                            colors.textSecondary
                        }
                    )
                }
            } else {
                null
            },
            colors = itemColors,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .testTag("drawer_inbox_item")
        )

        NavigationDrawerItem(
            selected = activeFolder == MailFolder.SENT,
            onClick = { onSelectFolder(MailFolder.SENT) },
            icon = {
                Icon(
                    imageVector = if (activeFolder == MailFolder.SENT) {
                        Icons.Rounded.Outbox
                    } else {
                        Icons.Outlined.Outbox
                    },
                    contentDescription = null
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.nav_sent),
                    style = MaterialTheme.typography.labelLarge
                )
            },
            colors = itemColors,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .testTag("drawer_sent_item")
        )

        Spacer(modifier = Modifier.height(10.dp))
        HairlineDivider()
        Spacer(modifier = Modifier.height(10.dp))

        NavigationDrawerItem(
            selected = false,
            onClick = onOpenAccount,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.nav_security),
                    style = MaterialTheme.typography.labelLarge
                )
            },
            colors = itemColors,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .testTag("drawer_security_item")
        )

        NavigationDrawerItem(
            selected = false,
            onClick = onSignOut,
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    tint = colors.error
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.action_sign_out),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.error
                )
            },
            colors = itemColors,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .testTag("drawer_sign_out_item")
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = stringResource(R.string.brand_org),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
        )
    }
}

private fun copyTextSafely(
    context: Context,
    label: String,
    text: String,
    sensitive: Boolean
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val clip = ClipData.newPlainText(label, text)
    if (sensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    clipboard.setPrimaryClip(clip)
}
