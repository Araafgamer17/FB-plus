package com.example.webview

import com.example.data.FbPlusSettings
import com.example.data.MessengerMode
import com.example.data.UserAgentProfile
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object FbWebHelper {

    private const val MOBILE_BASE = "https://m.facebook.com"
    private const val MBASIC_BASE = "https://mbasic.facebook.com"
    private const val WEB_MESSAGES_BASE = "https://www.facebook.com/messages/"
    private const val MESSENGER_COM_BASE = "https://www.messenger.com/"

    private const val SLIM_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"

    private val internalHostSuffixes = listOf(
        "facebook.com",
        "fb.com",
        "messenger.com",
        "fbcdn.net",
        "fbsbx.com",
        "accountkit.com",
    )

    private val redirectShimHosts = setOf(
        "l.facebook.com",
        "lm.facebook.com",
        "l.messenger.com",
    )

    fun baseOrigin(basicMode: Boolean): String = if (basicMode) MBASIC_BASE else MOBILE_BASE

    fun homeUrl(settings: FbPlusSettings): String {
        val base = baseOrigin(settings.basicMode)
        return if (settings.recentPostsFirst) {
            "$base/?sk=h_chr"
        } else {
            "$base/"
        }
    }

    fun recentUrl(settings: FbPlusSettings): String = "${baseOrigin(settings.basicMode)}/?sk=h_chr"

    fun messagesUrl(settings: FbPlusSettings): String {
        if (settings.basicMode || settings.messengerMode == MessengerMode.MBASIC_MESSAGES) {
            return "$MBASIC_BASE/messages/"
        }
        return when (settings.messengerMode) {
            MessengerMode.AUTO_WEB_MESSAGES -> WEB_MESSAGES_BASE
            MessengerMode.MESSENGER_COM -> MESSENGER_COM_BASE
            MessengerMode.MBASIC_MESSAGES -> "$MBASIC_BASE/messages/"
        }
    }

    fun notificationsUrl(settings: FbPlusSettings): String =
        "${baseOrigin(settings.basicMode)}/notifications.php"

    fun isFacebookDomain(host: String?): Boolean {
        val normalized = host?.lowercase()?.trimEnd('.') ?: return false
        return internalHostSuffixes.any { suffix ->
            normalized == suffix || normalized.endsWith(".$suffix")
        }
    }

    fun isMessengerUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path?.lowercase() ?: ""
        return host == "messenger.com" ||
            host.endsWith(".messenger.com") ||
            (isFacebookDomain(host) && (path.startsWith("/messages") || path.startsWith("/msg/")))
    }

    /**
     * Rewrites mobile `m.facebook.com/messages...` links to `www.facebook.com/messages...`
     * (or `messenger.com`) so WebView avoids Facebook's mobile "Get Messenger app" block.
     * Returns null when no rewrite is needed.
     */
    fun rewriteForMessengerIfNeeded(url: String, settings: FbPlusSettings): String? {
        if (settings.basicMode || settings.messengerMode == MessengerMode.MBASIC_MESSAGES) {
            return null
        }
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val path = uri.path ?: ""
        val isMobileMessages = (host == "m.facebook.com" || host == "touch.facebook.com") &&
            (path.startsWith("/messages") || path.startsWith("/msg/"))
        if (!isMobileMessages) return null

        val querySuffix = uri.rawQuery?.let { "?$it" } ?: ""
        return when (settings.messengerMode) {
            MessengerMode.AUTO_WEB_MESSAGES -> "https://www.facebook.com$path$querySuffix"
            MessengerMode.MESSENGER_COM -> MESSENGER_COM_BASE
            MessengerMode.MBASIC_MESSAGES -> null
        }
    }

    fun isRedirectShimUrl(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        return host in redirectShimHosts && (uri.path?.startsWith("/l.php") == true)
    }

    fun unwrapFacebookRedirect(url: String): String {
        val uri = runCatching { URI(url) }.getOrNull() ?: return url
        val host = uri.host?.lowercase() ?: return url
        val target = if (host in redirectShimHosts && uri.path?.startsWith("/l.php") == true) {
            extractQueryParam(uri.rawQuery, "u") ?: url
        } else {
            url
        }
        return stripFbclid(target)
    }

    fun stripFbclid(url: String): String {
        val uri = runCatching { URI(url) }.getOrNull() ?: return url
        val rawQuery = uri.rawQuery ?: return url
        if (!rawQuery.contains("fbclid=")) return url
        val filtered = rawQuery.split("&")
            .filterNot { it.startsWith("fbclid=") || it.isEmpty() }
            .joinToString("&")
        return URI(
            uri.scheme,
            uri.rawAuthority,
            uri.rawPath,
            filtered.ifEmpty { null },
            uri.rawFragment,
        ).toASCIIString()
    }

    fun resolveUserAgent(settings: FbPlusSettings, defaultWebViewUa: String): String {
        return when (settings.userAgentProfile) {
            UserAgentProfile.ANDROID_MOBILE -> sanitizeDefaultUa(defaultWebViewUa)
            UserAgentProfile.SLIM_LITE -> SLIM_USER_AGENT
            UserAgentProfile.DESKTOP -> DESKTOP_USER_AGENT
            UserAgentProfile.CUSTOM -> settings.customUserAgent.trim().ifEmpty {
                sanitizeDefaultUa(defaultWebViewUa)
            }
        }
    }

    /**
     * Automatically switches to a Desktop User-Agent for Messenger web pages so
     * `www.facebook.com/messages` and `messenger.com` render full chat UI instead
     * of an "Install Messenger App" wall, and restores the mobile UA on feed pages.
     */
    fun resolveEffectiveUserAgent(
        url: String?,
        settings: FbPlusSettings,
        defaultWebViewUa: String,
    ): String {
        if (settings.userAgentProfile == UserAgentProfile.CUSTOM &&
            settings.customUserAgent.isNotBlank()
        ) {
            return settings.customUserAgent.trim()
        }
        if (!url.isNullOrBlank() &&
            !settings.basicMode &&
            settings.messengerMode != MessengerMode.MBASIC_MESSAGES
        ) {
            val uri = runCatching { URI(url) }.getOrNull()
            val host = uri?.host?.lowercase()
            val path = uri?.path?.lowercase() ?: ""
            val needsDesktopForMessages =
                host == "messenger.com" ||
                    host?.endsWith(".messenger.com") == true ||
                    (host == "www.facebook.com" && (path.startsWith("/messages") || path.startsWith("/msg/")))
            if (needsDesktopForMessages) {
                return DESKTOP_USER_AGENT
            }
        }
        return resolveUserAgent(settings, defaultWebViewUa)
    }

    private fun sanitizeDefaultUa(defaultUa: String): String {
        return defaultUa.replace("; wv", "").trim()
    }

    private fun extractQueryParam(rawQuery: String?, key: String): String? {
        if (rawQuery.isNullOrBlank()) return null
        val prefix = "$key="
        val part = rawQuery.split("&").firstOrNull { it.startsWith(prefix) } ?: return null
        val encoded = part.removePrefix(prefix)
        return runCatching {
            URLDecoder.decode(encoded, StandardCharsets.UTF_8.name())
        }.getOrNull()
    }
}
