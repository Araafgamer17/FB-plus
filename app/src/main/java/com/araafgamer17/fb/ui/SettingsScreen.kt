package com.araafgamer17.fb.ui

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Css
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatLineSpacing
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ViewHeadline
import androidx.compose.material.icons.outlined.WebAssetOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.araafgamer17.fb.BuildConfig
import com.araafgamer17.fb.R
import com.araafgamer17.fb.data.AppFilesStorage
import com.araafgamer17.fb.data.BarPosition
import com.araafgamer17.fb.data.FbPlusSettings
import com.araafgamer17.fb.data.MessengerMode
import com.araafgamer17.fb.data.ThemeMode
import com.araafgamer17.fb.data.UserAgentProfile
import com.araafgamer17.fb.webview.FbWebHelper

private enum class ActiveDialog {
    THEME_MODE,
    BAR_POSITION,
    MESSENGER_MODE,
    USER_AGENT_PROFILE,
    CUSTOM_USER_AGENT,
    CUSTOM_CSS,
    CUSTOM_JS,
    CONFIRM_CLEAR_COOKIES,
    CONFIRM_RESET_SETTINGS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: FbPlusSettings,
    snackbarHostState: SnackbarHostState,
    viewModel: FbPlusViewModel,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val appFilesPath = remember(context) { AppFilesStorage.getDisplayPath(context) }
    var activeDialog by remember { mutableStateOf<ActiveDialog?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                    SettingsActionRow(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(R.string.pref_theme_mode),
                        subtitle = settings.themeMode.label,
                        testTag = "pref_theme_mode",
                        onClick = { activeDialog = ActiveDialog.THEME_MODE },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.DarkMode,
                        title = stringResource(R.string.pref_webview_dark),
                        subtitle = stringResource(R.string.pref_webview_dark_desc),
                        checked = settings.webViewDarkMode,
                        testTag = "pref_webview_dark",
                        onCheckedChange = { viewModel.setWebViewDarkMode(it) },
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SectionDivider()
                        SettingsSwitchRow(
                            icon = Icons.Outlined.PhoneAndroid,
                            title = stringResource(R.string.pref_dynamic_color),
                            subtitle = stringResource(R.string.pref_dynamic_color_desc),
                            checked = settings.dynamicColor,
                            testTag = "pref_dynamic_color",
                            onCheckedChange = { viewModel.setDynamicColor(it) },
                        )
                    }
                    SectionDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.ViewHeadline,
                        title = stringResource(R.string.pref_bar_position),
                        subtitle = settings.barPosition.label,
                        testTag = "pref_bar_position",
                        onClick = { activeDialog = ActiveDialog.BAR_POSITION },
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_section_feed)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Block,
                        title = stringResource(R.string.pref_hide_ads),
                        subtitle = stringResource(R.string.pref_hide_ads_desc),
                        checked = settings.hideSponsoredPosts,
                        testTag = "pref_hide_ads",
                        onCheckedChange = { viewModel.setHideSponsoredPosts(it) },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.HideImage,
                        title = stringResource(R.string.pref_hide_stories),
                        subtitle = stringResource(R.string.pref_hide_stories_desc),
                        checked = settings.hideStories,
                        testTag = "pref_hide_stories",
                        onCheckedChange = { viewModel.setHideStories(it) },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.SmartDisplay,
                        title = stringResource(R.string.pref_hide_reels),
                        subtitle = stringResource(R.string.pref_hide_reels_desc),
                        checked = settings.hideReels,
                        testTag = "pref_hide_reels",
                        onCheckedChange = { viewModel.setHideReels(it) },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.PersonOff,
                        title = stringResource(R.string.pref_hide_pymk),
                        subtitle = stringResource(R.string.pref_hide_pymk_desc),
                        checked = settings.hidePeopleYouMayKnow,
                        testTag = "pref_hide_pymk",
                        onCheckedChange = { viewModel.setHidePeopleYouMayKnow(it) },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.WebAssetOff,
                        title = stringResource(R.string.pref_hide_app_banner),
                        subtitle = stringResource(R.string.pref_hide_app_banner_desc),
                        checked = settings.hideAppInstallBanners,
                        testTag = "pref_hide_app_banner",
                        onCheckedChange = { viewModel.setHideAppInstallBanners(it) },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Schedule,
                        title = stringResource(R.string.pref_recent_first),
                        subtitle = stringResource(R.string.pref_recent_first_desc),
                        checked = settings.recentPostsFirst,
                        testTag = "pref_recent_first",
                        onCheckedChange = { viewModel.setRecentPostsFirst(it) },
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_section_layout)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.CenterFocusStrong,
                        title = stringResource(R.string.pref_center_text),
                        subtitle = stringResource(R.string.pref_center_text_desc),
                        checked = settings.centerPostText,
                        testTag = "pref_center_text",
                        onCheckedChange = { viewModel.setCenterPostText(it) },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.FormatLineSpacing,
                        title = stringResource(R.string.pref_extra_spacing),
                        subtitle = stringResource(R.string.pref_extra_spacing_desc),
                        checked = settings.extraPostSpacing,
                        testTag = "pref_extra_spacing",
                        onCheckedChange = { viewModel.setExtraPostSpacing(it) },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.WebAssetOff,
                        title = stringResource(R.string.pref_hide_fb_header),
                        subtitle = stringResource(R.string.pref_hide_fb_header_desc),
                        checked = settings.hideWebHeader,
                        testTag = "pref_hide_fb_header",
                        onCheckedChange = { viewModel.setHideWebHeader(it) },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Refresh,
                        title = stringResource(R.string.pref_pull_to_refresh),
                        subtitle = stringResource(R.string.pref_pull_to_refresh_desc),
                        checked = settings.pullToRefresh,
                        testTag = "pref_pull_to_refresh",
                        onCheckedChange = { viewModel.setPullToRefresh(it) },
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_section_browsing)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Speed,
                        title = stringResource(R.string.pref_basic_mode),
                        subtitle = stringResource(R.string.pref_basic_mode_desc),
                        checked = settings.basicMode,
                        testTag = "pref_basic_mode",
                        onCheckedChange = { enabled ->
                            viewModel.setBasicMode(enabled)
                            viewModel.emitEvent(
                                FbPlusEvent.LoadUrl(
                                    FbWebHelper.homeUrl(settings.copy(basicMode = enabled)),
                                ),
                            )
                        },
                    )
                    SectionDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = stringResource(R.string.pref_messenger_mode),
                        subtitle = settings.messengerMode.label,
                        testTag = "pref_messenger_mode",
                        onClick = { activeDialog = ActiveDialog.MESSENGER_MODE },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.OpenInBrowser,
                        title = stringResource(R.string.pref_external_links),
                        subtitle = stringResource(R.string.pref_external_links_desc),
                        checked = settings.openExternalLinksInBrowser,
                        testTag = "pref_external_links",
                        onCheckedChange = { viewModel.setOpenExternalLinks(it) },
                    )
                    SectionDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Folder,
                        title = stringResource(R.string.pref_save_app_folder),
                        subtitle = stringResource(R.string.pref_save_app_folder_desc),
                        checked = settings.saveDownloadsToAppFolder,
                        testTag = "pref_save_app_folder",
                        onCheckedChange = { viewModel.setSaveDownloadsToAppFolder(it) },
                    )
                    SectionDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.Devices,
                        title = stringResource(R.string.pref_user_agent),
                        subtitle = settings.userAgentProfile.label,
                        testTag = "pref_user_agent",
                        onClick = { activeDialog = ActiveDialog.USER_AGENT_PROFILE },
                    )
                    if (settings.userAgentProfile == UserAgentProfile.CUSTOM) {
                        SectionDivider()
                        SettingsActionRow(
                            icon = Icons.Outlined.Code,
                            title = stringResource(R.string.pref_custom_user_agent),
                            subtitle = settings.customUserAgent.ifBlank { "Tap to set custom User-Agent" },
                            testTag = "pref_custom_user_agent",
                            onClick = { activeDialog = ActiveDialog.CUSTOM_USER_AGENT },
                        )
                    }
                }

                SettingsSection(title = stringResource(R.string.settings_section_power)) {
                    SettingsActionRow(
                        icon = Icons.Outlined.Css,
                        title = stringResource(R.string.pref_custom_css),
                        subtitle = if (settings.customCss.isBlank()) {
                            stringResource(R.string.pref_custom_css_desc)
                        } else {
                            "${settings.customCss.lines().size} lines configured"
                        },
                        testTag = "pref_custom_css",
                        onClick = { activeDialog = ActiveDialog.CUSTOM_CSS },
                    )
                    SectionDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.Code,
                        title = stringResource(R.string.pref_custom_js),
                        subtitle = if (settings.customJs.isBlank()) {
                            stringResource(R.string.pref_custom_js_desc)
                        } else {
                            "${settings.customJs.lines().size} lines configured"
                        },
                        testTag = "pref_custom_js",
                        onClick = { activeDialog = ActiveDialog.CUSTOM_JS },
                    )
                    SectionDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.SaveAlt,
                        title = stringResource(R.string.pref_export_scripts),
                        subtitle = stringResource(R.string.pref_export_scripts_desc),
                        testTag = "pref_export_scripts",
                        onClick = { viewModel.exportScriptsToAppFiles() },
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_section_privacy)) {
                    SettingsActionRow(
                        icon = Icons.Outlined.CleaningServices,
                        title = stringResource(R.string.pref_clear_cache),
                        subtitle = stringResource(R.string.pref_clear_cache_desc),
                        testTag = "pref_clear_cache",
                        onClick = { viewModel.emitEvent(FbPlusEvent.ClearCache) },
                    )
                    SectionDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.DeleteSweep,
                        title = stringResource(R.string.pref_clear_cookies),
                        subtitle = stringResource(R.string.pref_clear_cookies_desc),
                        testTag = "pref_clear_cookies",
                        onClick = { activeDialog = ActiveDialog.CONFIRM_CLEAR_COOKIES },
                    )
                    SectionDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.RestartAlt,
                        title = stringResource(R.string.pref_reset_settings),
                        subtitle = stringResource(R.string.pref_reset_settings_desc),
                        testTag = "pref_reset_settings",
                        onClick = { activeDialog = ActiveDialog.CONFIRM_RESET_SETTINGS },
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_section_about)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.about_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} • ${BuildConfig.APPLICATION_ID}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.about_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "App files: $appFilesPath",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    when (activeDialog) {
        ActiveDialog.THEME_MODE -> {
            SingleChoiceDialog(
                title = stringResource(R.string.pref_theme_mode),
                options = ThemeMode.entries,
                selected = settings.themeMode,
                labelProvider = { it.label },
                onSelect = {
                    viewModel.setThemeMode(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        ActiveDialog.BAR_POSITION -> {
            SingleChoiceDialog(
                title = stringResource(R.string.pref_bar_position),
                options = BarPosition.entries,
                selected = settings.barPosition,
                labelProvider = { it.label },
                onSelect = {
                    viewModel.setBarPosition(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        ActiveDialog.MESSENGER_MODE -> {
            SingleChoiceDialog(
                title = stringResource(R.string.pref_messenger_mode),
                options = MessengerMode.entries,
                selected = settings.messengerMode,
                labelProvider = { it.label },
                subtitleProvider = { it.description },
                onSelect = {
                    viewModel.setMessengerMode(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        ActiveDialog.USER_AGENT_PROFILE -> {
            SingleChoiceDialog(
                title = stringResource(R.string.pref_user_agent),
                options = UserAgentProfile.entries,
                selected = settings.userAgentProfile,
                labelProvider = { it.label },
                subtitleProvider = { it.description },
                onSelect = { profile ->
                    viewModel.setUserAgentProfile(profile)
                    activeDialog = if (profile == UserAgentProfile.CUSTOM &&
                        settings.customUserAgent.isBlank()
                    ) {
                        ActiveDialog.CUSTOM_USER_AGENT
                    } else {
                        null
                    }
                },
                onDismiss = { activeDialog = null },
            )
        }
        ActiveDialog.CUSTOM_USER_AGENT -> {
            CodeOrTextEditorDialog(
                title = stringResource(R.string.pref_custom_user_agent),
                placeholder = "Mozilla/5.0 (Linux; Android 14) ...",
                initialValue = settings.customUserAgent,
                singleLine = false,
                onSave = {
                    viewModel.setCustomUserAgent(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        ActiveDialog.CUSTOM_CSS -> {
            CodeOrTextEditorDialog(
                title = stringResource(R.string.pref_custom_css),
                placeholder = "/* e.g. #MStoriesTray { display: none !important; } */",
                initialValue = settings.customCss,
                singleLine = false,
                onSave = {
                    viewModel.setCustomCss(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        ActiveDialog.CUSTOM_JS -> {
            CodeOrTextEditorDialog(
                title = stringResource(R.string.pref_custom_js),
                placeholder = "// Runs on every page finish",
                initialValue = settings.customJs,
                singleLine = false,
                onSave = {
                    viewModel.setCustomJs(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        ActiveDialog.CONFIRM_CLEAR_COOKIES -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text(stringResource(R.string.pref_clear_cookies)) },
                text = { Text(stringResource(R.string.pref_clear_cookies_desc)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            activeDialog = null
                            viewModel.emitEvent(FbPlusEvent.ClearCookiesAndSession)
                        },
                    ) {
                        Text(stringResource(R.string.action_clear))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }
        ActiveDialog.CONFIRM_RESET_SETTINGS -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text(stringResource(R.string.pref_reset_settings)) },
                text = { Text(stringResource(R.string.pref_reset_settings_desc)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            activeDialog = null
                            viewModel.resetAllSettings(R.string.msg_settings_reset)
                        },
                    ) {
                        Text(stringResource(R.string.action_reset))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }
        null -> Unit
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            shadowElevation = 0.5.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelProvider: (T) -> String,
    subtitleProvider: ((T) -> String)? = null,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onSelect(item) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = item == selected,
                            onClick = { onSelect(item) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = labelProvider(item),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            subtitleProvider?.let { sub ->
                                Text(
                                    text = sub(item),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
private fun CodeOrTextEditorDialog(
    title: String,
    placeholder: String,
    initialValue: String,
    singleLine: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(placeholder) },
                singleLine = singleLine,
                minLines = if (singleLine) 1 else 5,
                maxLines = if (singleLine) 1 else 10,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
