package com.araafgamer17.fb

import com.araafgamer17.fb.data.FbPlusSettings
import com.araafgamer17.fb.data.MessengerMode
import com.araafgamer17.fb.data.UserAgentProfile
import com.araafgamer17.fb.webview.FbInjectionEngine
import com.araafgamer17.fb.webview.FbWebHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FbWebHelperTest {

    @Test
    fun `homeUrl respects basicMode and recentPostsFirst`() {
        assertEquals("https://m.facebook.com/", FbWebHelper.homeUrl(FbPlusSettings()))
        assertEquals(
            "https://mbasic.facebook.com/",
            FbWebHelper.homeUrl(FbPlusSettings(basicMode = true)),
        )
        assertEquals(
            "https://m.facebook.com/?sk=h_chr",
            FbWebHelper.homeUrl(FbPlusSettings(recentPostsFirst = true)),
        )
        assertEquals(
            "https://mbasic.facebook.com/?sk=h_chr",
            FbWebHelper.homeUrl(FbPlusSettings(basicMode = true, recentPostsFirst = true)),
        )
    }

    @Test
    fun `messagesUrl and rewriteForMessengerIfNeeded bypass mobile app wall`() {
        val defaults = FbPlusSettings()
        assertEquals("https://www.facebook.com/messages/", FbWebHelper.messagesUrl(defaults))
        assertEquals(
            "https://www.facebook.com/messages/t/123",
            FbWebHelper.rewriteForMessengerIfNeeded("https://m.facebook.com/messages/t/123", defaults),
        )
        assertNull(
            FbWebHelper.rewriteForMessengerIfNeeded("https://m.facebook.com/groups/123", defaults),
        )
        assertEquals(
            "https://www.messenger.com/",
            FbWebHelper.messagesUrl(FbPlusSettings(messengerMode = MessengerMode.MESSENGER_COM)),
        )
        assertEquals(
            "https://mbasic.facebook.com/messages/",
            FbWebHelper.messagesUrl(FbPlusSettings(basicMode = true)),
        )
    }

    @Test
    fun `resolveEffectiveUserAgent switches to Desktop UA for web Messenger and restores Mobile UA`() {
        val defaultUa =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8; wv) AppleWebKit/537.36 Chrome/128.0 Mobile Safari/537.36"
        val settings = FbPlusSettings()

        val msgUa = FbWebHelper.resolveEffectiveUserAgent(
            "https://www.facebook.com/messages/t/42",
            settings,
            defaultUa,
        )
        assertEquals(FbWebHelper.DESKTOP_USER_AGENT, msgUa)

        val feedUa = FbWebHelper.resolveEffectiveUserAgent(
            "https://m.facebook.com/",
            settings,
            defaultUa,
        )
        assertFalse(feedUa.contains("; wv"))
        assertTrue(feedUa.contains("Mobile"))
    }

    @Test
    fun `isFacebookDomain allows internal hosts and rejects external domains`() {
        assertTrue(FbWebHelper.isFacebookDomain("m.facebook.com"))
        assertTrue(FbWebHelper.isFacebookDomain("mbasic.facebook.com"))
        assertTrue(FbWebHelper.isFacebookDomain("facebook.com"))
        assertTrue(FbWebHelper.isFacebookDomain("messenger.com"))
        assertTrue(FbWebHelper.isFacebookDomain("scontent.xx.fbcdn.net"))
        assertFalse(FbWebHelper.isFacebookDomain("example.com"))
        assertFalse(FbWebHelper.isFacebookDomain("notfacebook.com"))
        assertFalse(FbWebHelper.isFacebookDomain(null))
    }

    @Test
    fun `unwrapFacebookRedirect decodes u parameter and strips fbclid`() {
        val shim =
            "https://lm.facebook.com/l.php?u=https%3A%2F%2Fexample.org%2Farticle%3Fid%3D42%26fbclid%3DIwAR123&h=AT0"
        assertEquals("https://example.org/article?id=42", FbWebHelper.unwrapFacebookRedirect(shim))
    }

    @Test
    fun `resolveUserAgent uses custom UA when selected`() {
        val custom = "MyCustomAgent/2.0"
        val resolved = FbWebHelper.resolveUserAgent(
            FbPlusSettings(userAgentProfile = UserAgentProfile.CUSTOM, customUserAgent = custom),
            "Default",
        )
        assertEquals(custom, resolved)
    }

    @Test
    fun `injection script includes color-scheme dark mode, touch scroll guard, and reversible filter`() {
        val settings = FbPlusSettings(
            webViewDarkMode = true,
            hideSponsoredPosts = true,
            hideAppInstallBanners = true,
            customCss = ".my-rule { opacity: 0.5; }",
            customJs = "window.__testFlag = true;",
        )
        val script = FbInjectionEngine.buildInjectionScript(settings, isAppDarkTheme = true)
        assertTrue(script.contains("color-scheme: dark"))
        assertTrue(script.contains("FbScrollBridge"))
        assertTrue(script.contains("fbplus-hidden"))
        assertTrue(script.contains("MutationObserver"))
        assertTrue(script.contains(".my-rule"))
        assertTrue(script.contains("window.__testFlag = true;"))
    }
}
