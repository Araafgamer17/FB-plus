package com.araafgamer17.fb.data

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class BarPosition(val label: String) {
    TOP("Top bar"),
    BOTTOM("Bottom bar"),
    COMPACT_FLOATING("Hidden bar (floating menu)"),
}

enum class UserAgentProfile(val label: String, val description: String) {
    ANDROID_MOBILE(
        label = "Android Mobile (Default)",
        description = "Standard mobile Chrome WebView user-agent",
    ),
    SLIM_LITE(
        label = "Classic Slim Mobile",
        description = "Lightweight mobile browser string for cleaner layout",
    ),
    DESKTOP(
        label = "Desktop Browser",
        description = "Request desktop site layout when needed",
    ),
    CUSTOM(
        label = "Custom User-Agent",
        description = "Use your own user-agent string below",
    ),
}

enum class MessengerMode(val label: String, val description: String) {
    AUTO_WEB_MESSAGES(
        label = "Facebook Web Messages (Recommended)",
        description = "Uses your active Facebook session without requiring Messenger app",
    ),
    MESSENGER_COM(
        label = "Messenger.com",
        description = "Full standalone Messenger web interface",
    ),
    MBASIC_MESSAGES(
        label = "Basic Messages (mbasic)",
        description = "Ultra-lightweight HTML messages for slow connections",
    ),
}

data class FbPlusSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val webViewDarkMode: Boolean = true,
    val barPosition: BarPosition = BarPosition.TOP,
    val hideSponsoredPosts: Boolean = true,
    val hideStories: Boolean = false,
    val hideReels: Boolean = false,
    val hidePeopleYouMayKnow: Boolean = true,
    val hideAppInstallBanners: Boolean = true,
    val recentPostsFirst: Boolean = false,
    val centerPostText: Boolean = false,
    val extraPostSpacing: Boolean = false,
    val hideWebHeader: Boolean = false,
    val pullToRefresh: Boolean = true,
    val basicMode: Boolean = false,
    val messengerMode: MessengerMode = MessengerMode.AUTO_WEB_MESSAGES,
    val openExternalLinksInBrowser: Boolean = true,
    val saveDownloadsToAppFolder: Boolean = true,
    val userAgentProfile: UserAgentProfile = UserAgentProfile.ANDROID_MOBILE,
    val customUserAgent: String = "",
    val customCss: String = "",
    val customJs: String = "",
)
