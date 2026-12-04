package com.araafgamer17.fb.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.fbPlusDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "fb_plus_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val WEBVIEW_DARK_MODE = booleanPreferencesKey("webview_dark_mode")
        val BAR_POSITION = stringPreferencesKey("bar_position")
        val HIDE_SPONSORED_POSTS = booleanPreferencesKey("hide_sponsored_posts")
        val HIDE_STORIES = booleanPreferencesKey("hide_stories")
        val HIDE_REELS = booleanPreferencesKey("hide_reels")
        val HIDE_PYMK = booleanPreferencesKey("hide_pymk")
        val HIDE_APP_BANNERS = booleanPreferencesKey("hide_app_banners")
        val RECENT_POSTS_FIRST = booleanPreferencesKey("recent_posts_first")
        val CENTER_POST_TEXT = booleanPreferencesKey("center_post_text")
        val EXTRA_POST_SPACING = booleanPreferencesKey("extra_post_spacing")
        val HIDE_WEB_HEADER = booleanPreferencesKey("hide_web_header")
        val PULL_TO_REFRESH = booleanPreferencesKey("pull_to_refresh")
        val BASIC_MODE = booleanPreferencesKey("basic_mode")
        val MESSENGER_MODE = stringPreferencesKey("messenger_mode")
        val OPEN_EXTERNAL_LINKS = booleanPreferencesKey("open_external_links")
        val SAVE_TO_APP_FOLDER = booleanPreferencesKey("save_to_app_folder")
        val USER_AGENT_PROFILE = stringPreferencesKey("user_agent_profile")
        val CUSTOM_USER_AGENT = stringPreferencesKey("custom_user_agent")
        val CUSTOM_CSS = stringPreferencesKey("custom_css")
        val CUSTOM_JS = stringPreferencesKey("custom_js")
    }

    val settingsFlow: Flow<FbPlusSettings> = context.fbPlusDataStore.data.map { prefs ->
        FbPlusSettings(
            themeMode = enumValueOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            webViewDarkMode = prefs[Keys.WEBVIEW_DARK_MODE] ?: true,
            barPosition = enumValueOrDefault(prefs[Keys.BAR_POSITION], BarPosition.TOP),
            hideSponsoredPosts = prefs[Keys.HIDE_SPONSORED_POSTS] ?: true,
            hideStories = prefs[Keys.HIDE_STORIES] ?: false,
            hideReels = prefs[Keys.HIDE_REELS] ?: false,
            hidePeopleYouMayKnow = prefs[Keys.HIDE_PYMK] ?: true,
            hideAppInstallBanners = prefs[Keys.HIDE_APP_BANNERS] ?: true,
            recentPostsFirst = prefs[Keys.RECENT_POSTS_FIRST] ?: false,
            centerPostText = prefs[Keys.CENTER_POST_TEXT] ?: false,
            extraPostSpacing = prefs[Keys.EXTRA_POST_SPACING] ?: false,
            hideWebHeader = prefs[Keys.HIDE_WEB_HEADER] ?: false,
            pullToRefresh = prefs[Keys.PULL_TO_REFRESH] ?: true,
            basicMode = prefs[Keys.BASIC_MODE] ?: false,
            messengerMode = enumValueOrDefault(
                prefs[Keys.MESSENGER_MODE],
                MessengerMode.AUTO_WEB_MESSAGES,
            ),
            openExternalLinksInBrowser = prefs[Keys.OPEN_EXTERNAL_LINKS] ?: true,
            saveDownloadsToAppFolder = prefs[Keys.SAVE_TO_APP_FOLDER] ?: true,
            userAgentProfile = enumValueOrDefault(
                prefs[Keys.USER_AGENT_PROFILE],
                UserAgentProfile.ANDROID_MOBILE,
            ),
            customUserAgent = prefs[Keys.CUSTOM_USER_AGENT] ?: "",
            customCss = prefs[Keys.CUSTOM_CSS] ?: "",
            customJs = prefs[Keys.CUSTOM_JS] ?: "",
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = updateString(Keys.THEME_MODE, mode.name)
    suspend fun setDynamicColor(enabled: Boolean) = updateBool(Keys.DYNAMIC_COLOR, enabled)
    suspend fun setWebViewDarkMode(enabled: Boolean) = updateBool(Keys.WEBVIEW_DARK_MODE, enabled)
    suspend fun setBarPosition(pos: BarPosition) = updateString(Keys.BAR_POSITION, pos.name)
    suspend fun setHideSponsoredPosts(enabled: Boolean) = updateBool(Keys.HIDE_SPONSORED_POSTS, enabled)
    suspend fun setHideStories(enabled: Boolean) = updateBool(Keys.HIDE_STORIES, enabled)
    suspend fun setHideReels(enabled: Boolean) = updateBool(Keys.HIDE_REELS, enabled)
    suspend fun setHidePeopleYouMayKnow(enabled: Boolean) = updateBool(Keys.HIDE_PYMK, enabled)
    suspend fun setHideAppInstallBanners(enabled: Boolean) = updateBool(Keys.HIDE_APP_BANNERS, enabled)
    suspend fun setRecentPostsFirst(enabled: Boolean) = updateBool(Keys.RECENT_POSTS_FIRST, enabled)
    suspend fun setCenterPostText(enabled: Boolean) = updateBool(Keys.CENTER_POST_TEXT, enabled)
    suspend fun setExtraPostSpacing(enabled: Boolean) = updateBool(Keys.EXTRA_POST_SPACING, enabled)
    suspend fun setHideWebHeader(enabled: Boolean) = updateBool(Keys.HIDE_WEB_HEADER, enabled)
    suspend fun setPullToRefresh(enabled: Boolean) = updateBool(Keys.PULL_TO_REFRESH, enabled)
    suspend fun setBasicMode(enabled: Boolean) = updateBool(Keys.BASIC_MODE, enabled)
    suspend fun setMessengerMode(mode: MessengerMode) = updateString(Keys.MESSENGER_MODE, mode.name)
    suspend fun setOpenExternalLinks(enabled: Boolean) = updateBool(Keys.OPEN_EXTERNAL_LINKS, enabled)
    suspend fun setSaveDownloadsToAppFolder(enabled: Boolean) =
        updateBool(Keys.SAVE_TO_APP_FOLDER, enabled)
    suspend fun setUserAgentProfile(profile: UserAgentProfile) =
        updateString(Keys.USER_AGENT_PROFILE, profile.name)
    suspend fun setCustomUserAgent(ua: String) = updateString(Keys.CUSTOM_USER_AGENT, ua)
    suspend fun setCustomCss(css: String) = updateString(Keys.CUSTOM_CSS, css)
    suspend fun setCustomJs(js: String) = updateString(Keys.CUSTOM_JS, js)

    suspend fun resetAll() {
        context.fbPlusDataStore.edit { it.clear() }
    }

    private suspend fun updateBool(key: Preferences.Key<Boolean>, value: Boolean) {
        context.fbPlusDataStore.edit { it[key] = value }
    }

    private suspend fun updateString(key: Preferences.Key<String>, value: String) {
        context.fbPlusDataStore.edit { it[key] = value }
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
