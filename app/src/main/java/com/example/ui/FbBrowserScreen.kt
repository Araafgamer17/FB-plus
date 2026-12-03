package com.example.ui

import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BarPosition
import com.example.data.FbPlusSettings
import com.example.webview.FbPlatformActions
import com.example.webview.FbScrollBridge
import com.example.webview.FbWebHelper
import com.example.webview.FbWebViewContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FbBrowserScreen(
    webView: WebView,
    scrollBridge: FbScrollBridge,
    settings: FbPlusSettings,
    webUiState: WebUiState,
    longPressTarget: LongPressTarget?,
    snackbarHostState: SnackbarHostState,
    viewModel: FbPlusViewModel,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    var overflowExpanded by remember { mutableStateOf(false) }

    // Hardware/gesture back navigates WebView history first
    BackHandler(enabled = webUiState.canGoBack) {
        viewModel.emitEvent(FbPlusEvent.GoBack)
    }

    val loadHome = {
        viewModel.emitEvent(FbPlusEvent.LoadUrl(FbWebHelper.homeUrl(settings)))
    }
    val loadMessages = {
        viewModel.emitEvent(FbPlusEvent.LoadUrl(FbWebHelper.messagesUrl(settings)))
    }
    val loadNotifications = {
        viewModel.emitEvent(FbPlusEvent.LoadUrl(FbWebHelper.notificationsUrl(settings)))
    }
    val loadRecent = {
        viewModel.emitEvent(FbPlusEvent.LoadUrl(FbWebHelper.recentUrl(settings)))
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
        topBar = {
            if (settings.barPosition == BarPosition.TOP) {
                FbTopNavigationBar(
                    settings = settings,
                    webUiState = webUiState,
                    overflowExpanded = overflowExpanded,
                    onToggleOverflow = { overflowExpanded = it },
                    onBack = { viewModel.emitEvent(FbPlusEvent.GoBack) },
                    onForward = { viewModel.emitEvent(FbPlusEvent.GoForward) },
                    onHome = loadHome,
                    onMessages = loadMessages,
                    onNotifications = loadNotifications,
                    onRecent = loadRecent,
                    onRefresh = { viewModel.onRefreshTriggered() },
                    onScrollTop = { viewModel.emitEvent(FbPlusEvent.ScrollToTop) },
                    onToggleBasicMode = {
                        val next = !settings.basicMode
                        viewModel.setBasicMode(next)
                        viewModel.emitEvent(
                            FbPlusEvent.LoadUrl(
                                FbWebHelper.homeUrl(settings.copy(basicMode = next)),
                            ),
                        )
                    },
                    onCopyLink = {
                        FbPlatformActions.copyToClipboard(context, webUiState.currentUrl)
                        viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_link_copied))
                    },
                    onShareLink = {
                        FbPlatformActions.shareUrl(
                            context,
                            webUiState.currentUrl,
                            webUiState.pageTitle,
                        )
                    },
                    onOpenExternal = {
                        val opened = FbPlatformActions.openExternalUrl(context, webUiState.currentUrl)
                        if (!opened) {
                            viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_no_browser))
                        }
                    },
                    onOpenSettings = onOpenSettings,
                )
            } else {
                // Status-bar safe strip + progress line when bar is bottom or floating
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .statusBarsPadding(),
                ) {
                    if (webUiState.isLoading && webUiState.progress in 1..99) {
                        LinearProgressIndicator(
                            progress = { webUiState.progress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (settings.barPosition == BarPosition.BOTTOM) {
                FbBottomNavigationBar(
                    settings = settings,
                    webUiState = webUiState,
                    overflowExpanded = overflowExpanded,
                    onToggleOverflow = { overflowExpanded = it },
                    onBack = { viewModel.emitEvent(FbPlusEvent.GoBack) },
                    onForward = { viewModel.emitEvent(FbPlusEvent.GoForward) },
                    onHome = loadHome,
                    onMessages = loadMessages,
                    onNotifications = loadNotifications,
                    onRecent = loadRecent,
                    onRefresh = { viewModel.onRefreshTriggered() },
                    onScrollTop = { viewModel.emitEvent(FbPlusEvent.ScrollToTop) },
                    onToggleBasicMode = {
                        val next = !settings.basicMode
                        viewModel.setBasicMode(next)
                        viewModel.emitEvent(
                            FbPlusEvent.LoadUrl(
                                FbWebHelper.homeUrl(settings.copy(basicMode = next)),
                            ),
                        )
                    },
                    onCopyLink = {
                        FbPlatformActions.copyToClipboard(context, webUiState.currentUrl)
                        viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_link_copied))
                    },
                    onShareLink = {
                        FbPlatformActions.shareUrl(
                            context,
                            webUiState.currentUrl,
                            webUiState.pageTitle,
                        )
                    },
                    onOpenExternal = {
                        val opened = FbPlatformActions.openExternalUrl(context, webUiState.currentUrl)
                        if (!opened) {
                            viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_no_browser))
                        }
                    },
                    onOpenSettings = onOpenSettings,
                )
            }
        },
        floatingActionButton = {
            if (settings.barPosition == BarPosition.COMPACT_FLOATING) {
                Box(modifier = Modifier.navigationBarsPadding()) {
                    FloatingActionButton(
                        onClick = { overflowExpanded = true },
                        modifier = Modifier.testTag("floating_menu_button"),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = stringResource(R.string.nav_more),
                        )
                    }
                    FbOverflowDropdown(
                        expanded = overflowExpanded,
                        onDismiss = { overflowExpanded = false },
                        settings = settings,
                        webUiState = webUiState,
                        includeQuickDestinations = true,
                        onBack = { viewModel.emitEvent(FbPlusEvent.GoBack) },
                        onForward = { viewModel.emitEvent(FbPlusEvent.GoForward) },
                        onHome = loadHome,
                        onMessages = loadMessages,
                        onNotifications = loadNotifications,
                        onRecent = loadRecent,
                        onRefresh = { viewModel.onRefreshTriggered() },
                        onScrollTop = { viewModel.emitEvent(FbPlusEvent.ScrollToTop) },
                        onToggleBasicMode = {
                            val next = !settings.basicMode
                            viewModel.setBasicMode(next)
                            viewModel.emitEvent(
                                FbPlusEvent.LoadUrl(
                                    FbWebHelper.homeUrl(settings.copy(basicMode = next)),
                                ),
                            )
                        },
                        onCopyLink = {
                            FbPlatformActions.copyToClipboard(context, webUiState.currentUrl)
                            viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_link_copied))
                        },
                        onShareLink = {
                            FbPlatformActions.shareUrl(
                                context,
                                webUiState.currentUrl,
                                webUiState.pageTitle,
                            )
                        },
                        onOpenExternal = {
                            val opened =
                                FbPlatformActions.openExternalUrl(context, webUiState.currentUrl)
                            if (!opened) {
                                viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_no_browser))
                            }
                        },
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = if (settings.barPosition == BarPosition.BOTTOM) {
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        } else {
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        }

        Box(modifier = contentModifier) {
            FbWebViewContainer(
                webView = webView,
                scrollBridge = scrollBridge,
                pullToRefreshEnabled = settings.pullToRefresh,
                isRefreshing = webUiState.isRefreshing,
                onRefresh = { viewModel.onRefreshTriggered() },
            )

            AnimatedVisibility(
                visible = webUiState.isOfflineError,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                OfflineFallbackOverlay(
                    errorDetail = webUiState.errorDescription,
                    onRetry = { viewModel.onRefreshTriggered() },
                )
            }
        }
    }

    if (longPressTarget != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissLongPressMenu() },
        ) {
            LongPressSheetContent(
                target = longPressTarget,
                onSaveImage = { imgUrl ->
                    val started = FbPlatformActions.enqueueDownload(
                        context = context,
                        url = imgUrl,
                        userAgent = webView.settings.userAgentString,
                    )
                    viewModel.emitEvent(
                        FbPlusEvent.ShowMessage(
                            if (started) R.string.msg_download_started else R.string.msg_download_failed,
                        ),
                    )
                    viewModel.dismissLongPressMenu()
                },
                onOpenLinkInApp = { linkUrl ->
                    viewModel.emitEvent(
                        FbPlusEvent.LoadUrl(FbWebHelper.unwrapFacebookRedirect(linkUrl)),
                    )
                    viewModel.dismissLongPressMenu()
                },
                onOpenExternal = { url ->
                    val opened = FbPlatformActions.openExternalUrl(context, url)
                    if (!opened) {
                        viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_no_browser))
                    }
                    viewModel.dismissLongPressMenu()
                },
                onCopy = { url ->
                    FbPlatformActions.copyToClipboard(context, url)
                    viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_link_copied))
                    viewModel.dismissLongPressMenu()
                },
                onShare = { url ->
                    FbPlatformActions.shareUrl(context, url)
                    viewModel.dismissLongPressMenu()
                },
                onDismiss = { viewModel.dismissLongPressMenu() },
            )
        }
    }
}

@Composable
private fun FbTopNavigationBar(
    settings: FbPlusSettings,
    webUiState: WebUiState,
    overflowExpanded: Boolean,
    onToggleOverflow: (Boolean) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onMessages: () -> Unit,
    onNotifications: () -> Unit,
    onRecent: () -> Unit,
    onRefresh: () -> Unit,
    onScrollTop: () -> Unit,
    onToggleBasicMode: () -> Unit,
    onCopyLink: () -> Unit,
    onShareLink: () -> Unit,
    onOpenExternal: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (webUiState.canGoBack) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("nav_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                        )
                    }
                }

                // Tappable brand pill that scrolls to top or opens Home Feed
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onScrollTop() }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "FB+",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    if (settings.basicMode) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LITE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = webUiState.pageTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("nav_home_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Home,
                        contentDescription = stringResource(R.string.nav_home),
                    )
                }

                IconButton(
                    onClick = onMessages,
                    modifier = Modifier.testTag("nav_messages_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.nav_messages),
                    )
                }

                IconButton(
                    onClick = onNotifications,
                    modifier = Modifier.testTag("nav_notifications_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = stringResource(R.string.nav_notifications),
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("nav_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.nav_refresh),
                    )
                }

                Box {
                    IconButton(
                        onClick = { onToggleOverflow(true) },
                        modifier = Modifier.testTag("nav_more_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.nav_more),
                        )
                    }

                    FbOverflowDropdown(
                        expanded = overflowExpanded,
                        onDismiss = { onToggleOverflow(false) },
                        settings = settings,
                        webUiState = webUiState,
                        includeQuickDestinations = false,
                        onBack = onBack,
                        onForward = onForward,
                        onHome = onHome,
                        onMessages = onMessages,
                        onNotifications = onNotifications,
                        onRecent = onRecent,
                        onRefresh = onRefresh,
                        onScrollTop = onScrollTop,
                        onToggleBasicMode = onToggleBasicMode,
                        onCopyLink = onCopyLink,
                        onShareLink = onShareLink,
                        onOpenExternal = onOpenExternal,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }

            if (webUiState.isLoading && webUiState.progress in 1..99) {
                LinearProgressIndicator(
                    progress = { webUiState.progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                )
            } else {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
            }
        }
    }
}

@Composable
private fun FbBottomNavigationBar(
    settings: FbPlusSettings,
    webUiState: WebUiState,
    overflowExpanded: Boolean,
    onToggleOverflow: (Boolean) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onMessages: () -> Unit,
    onNotifications: () -> Unit,
    onRecent: () -> Unit,
    onRefresh: () -> Unit,
    onScrollTop: () -> Unit,
    onToggleBasicMode: () -> Unit,
    onCopyLink: () -> Unit,
    onShareLink: () -> Unit,
    onOpenExternal: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = webUiState.canGoBack,
                    modifier = Modifier.testTag("bottom_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.nav_back),
                    )
                }
                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("bottom_home_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Home,
                        contentDescription = stringResource(R.string.nav_home),
                    )
                }
                IconButton(
                    onClick = onMessages,
                    modifier = Modifier.testTag("bottom_messages_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.nav_messages),
                    )
                }
                IconButton(
                    onClick = onNotifications,
                    modifier = Modifier.testTag("bottom_notifications_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = stringResource(R.string.nav_notifications),
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("bottom_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.nav_refresh),
                    )
                }
                Box {
                    IconButton(
                        onClick = { onToggleOverflow(true) },
                        modifier = Modifier.testTag("bottom_more_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.nav_more),
                        )
                    }
                    FbOverflowDropdown(
                        expanded = overflowExpanded,
                        onDismiss = { onToggleOverflow(false) },
                        settings = settings,
                        webUiState = webUiState,
                        includeQuickDestinations = false,
                        onBack = onBack,
                        onForward = onForward,
                        onHome = onHome,
                        onMessages = onMessages,
                        onNotifications = onNotifications,
                        onRecent = onRecent,
                        onRefresh = onRefresh,
                        onScrollTop = onScrollTop,
                        onToggleBasicMode = onToggleBasicMode,
                        onCopyLink = onCopyLink,
                        onShareLink = onShareLink,
                        onOpenExternal = onOpenExternal,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun FbOverflowDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    settings: FbPlusSettings,
    webUiState: WebUiState,
    includeQuickDestinations: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onMessages: () -> Unit,
    onNotifications: () -> Unit,
    onRecent: () -> Unit,
    onRefresh: () -> Unit,
    onScrollTop: () -> Unit,
    onToggleBasicMode: () -> Unit,
    onCopyLink: () -> Unit,
    onShareLink: () -> Unit,
    onOpenExternal: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        if (includeQuickDestinations) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.nav_home)) },
                leadingIcon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onHome()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.nav_messages)) },
                leadingIcon = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onMessages()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.nav_notifications)) },
                leadingIcon = { Icon(Icons.Outlined.NotificationsNone, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onNotifications()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.nav_refresh)) },
                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onRefresh()
                },
            )
            HorizontalDivider()
        }

        if (webUiState.canGoForward) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.nav_forward)) },
                leadingIcon = {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                },
                onClick = {
                    onDismiss()
                    onForward()
                },
            )
        }
        if (includeQuickDestinations && webUiState.canGoBack) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.nav_back)) },
                leadingIcon = {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                },
                onClick = {
                    onDismiss()
                    onBack()
                },
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.nav_recent)) },
            leadingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
            onClick = {
                onDismiss()
                onRecent()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.nav_scroll_top)) },
            leadingIcon = { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null) },
            onClick = {
                onDismiss()
                onScrollTop()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    if (settings.basicMode) "Switch to Standard Mobile" else "Switch to Basic Mode (mbasic)",
                )
            },
            leadingIcon = { Icon(Icons.Outlined.Speed, contentDescription = null) },
            onClick = {
                onDismiss()
                onToggleBasicMode()
            },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(stringResource(R.string.nav_share)) },
            leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
            onClick = {
                onDismiss()
                onShareLink()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.nav_copy_link)) },
            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
            onClick = {
                onDismiss()
                onCopyLink()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.nav_open_browser)) },
            leadingIcon = { Icon(Icons.Outlined.OpenInBrowser, contentDescription = null) },
            onClick = {
                onDismiss()
                onOpenExternal()
            },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(stringResource(R.string.nav_settings)) },
            leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
            modifier = Modifier.testTag("menu_settings_item"),
            onClick = {
                onDismiss()
                onOpenSettings()
            },
        )
    }
}

@Composable
private fun OfflineFallbackOverlay(
    errorDetail: String?,
    onRetry: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.msg_offline_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.msg_offline_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!errorDetail.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorDetail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("offline_retry_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

@Composable
private fun LongPressSheetContent(
    target: LongPressTarget,
    onSaveImage: (String) -> Unit,
    onOpenLinkInApp: (String) -> Unit,
    onOpenExternal: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val primaryUrl = target.linkUrl ?: target.imageUrl ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 16.dp),
    ) {
        Text(
            text = primaryUrl,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        HorizontalDivider()

        target.imageUrl?.let { imgUrl ->
            ListItem(
                headlineContent = { Text(stringResource(R.string.ctx_save_image)) },
                leadingContent = { Icon(Icons.Outlined.Download, contentDescription = null) },
                modifier = Modifier
                    .clickable { onSaveImage(imgUrl) }
                    .testTag("ctx_save_image"),
            )
        }
        target.linkUrl?.let { link ->
            ListItem(
                headlineContent = { Text(stringResource(R.string.ctx_open_link)) },
                leadingContent = { Icon(Icons.Outlined.Home, contentDescription = null) },
                modifier = Modifier
                    .clickable { onOpenLinkInApp(link) }
                    .testTag("ctx_open_link"),
            )
        }
        ListItem(
            headlineContent = { Text(stringResource(R.string.ctx_open_external)) },
            leadingContent = { Icon(Icons.Outlined.OpenInBrowser, contentDescription = null) },
            modifier = Modifier
                .clickable { onOpenExternal(primaryUrl) }
                .testTag("ctx_open_external"),
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.ctx_copy_link)) },
            leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
            modifier = Modifier
                .clickable { onCopy(primaryUrl) }
                .testTag("ctx_copy_link"),
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.ctx_share_link)) },
            leadingContent = { Icon(Icons.Outlined.Share, contentDescription = null) },
            modifier = Modifier
                .clickable { onShare(primaryUrl) }
                .testTag("ctx_share_link"),
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.action_cancel)) },
            leadingContent = { Icon(Icons.Rounded.Close, contentDescription = null) },
            modifier = Modifier.clickable { onDismiss() },
        )
    }
}
