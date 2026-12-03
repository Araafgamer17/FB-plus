package com.example.webview

import com.example.data.FbPlusSettings

object FbInjectionEngine {

    fun buildInjectionScript(settings: FbPlusSettings, isAppDarkTheme: Boolean): String {
        val css = buildCss(settings, isAppDarkTheme)
        val escapedCss = escapeJsString(css)
        val customJs = settings.customJs.trim()

        return buildString {
            append("(function(){")
            append("try{")
            // 1. Apply or replace non-destructive FB+ stylesheet
            append("var old=document.getElementById('fbplus-style');")
            append("if(old){old.remove();}")
            append("var st=document.createElement('style');")
            append("st.id='fbplus-style';")
            append("st.type='text/css';")
            append("st.textContent=").append(escapedCss).append(";")
            append("(document.head||document.documentElement).appendChild(st);")

            // 2. Sync color-scheme meta for native Chromium algorithmic darkening (zero scroll lag)
            append(buildColorSchemeScript(isAppDarkTheme && settings.webViewDarkMode))

            // 3. Touch-scroll detection bridge so SwipeRefreshLayout never hijacks inner scrolling
            append(buildTouchScrollBridgeScript())

            // 4. Responsive viewport for desktop-mode Messenger on mobile screens
            append(buildMessengerViewportScript())

            // 5. Safe, reversible DOM sweep for Open App prompts & ads (safe for recycled React nodes)
            append(buildDomFilterScript(settings))

            // 6. Optional user-provided JS snippet
            if (customJs.isNotEmpty()) {
                append("try{")
                append(customJs)
                append("}catch(customErr){console.warn('FB+ custom JS error:',customErr);}")
            }

            append("}catch(e){console.warn('FB+ injection error:',e);}")
            append("})();")
        }
    }

    internal fun buildCss(settings: FbPlusSettings, isAppDarkTheme: Boolean): String {
        return buildString {
            // Core UI polish WITHOUT breaking root scroll or position:fixed/sticky
            append(
                """
                html {
                    -webkit-tap-highlight-color: transparent !important;
                }
                .fbplus-hidden {
                    display: none !important;
                }
                @media (min-width: 760px) {
                    body > div#viewport,
                    body > div#root,
                    div[role="feed"] {
                        max-width: 680px !important;
                        margin-left: auto !important;
                        margin-right: auto !important;
                    }
                }
                """.trimIndent(),
            )

            if (isAppDarkTheme && settings.webViewDarkMode) {
                append(
                    """
                    html {
                        color-scheme: dark !important;
                    }
                    """.trimIndent(),
                )
            }

            // Aggressive CSS hiding for "Open App" & app store upsells
            if (settings.hideAppInstallBanners) {
                append(
                    """
                    [data-sigil*="app-upsell"],
                    [data-sigil*="m-promo"],
                    [data-sigil*="app-banner"],
                    [id*="header-notices"],
                    #MAppUpsellBanner,
                    .mAppUpsellBanner,
                    div[data-testid="app_banner"],
                    a[href*="play.google.com/store/apps"],
                    a[href^="intent:"],
                    a[href^="fb://"],
                    a[href^="fb-messenger://"],
                    [aria-label="Open app" i],
                    [aria-label="Open in app" i],
                    [aria-label="Use app" i],
                    [aria-label="Get app" i],
                    [aria-label*="Open Facebook" i],
                    [aria-label*="Get the app" i],
                    [aria-label*="Open Messenger" i] {
                        display: none !important;
                    }
                    """.trimIndent(),
                )
            }

            if (settings.hideSponsoredPosts) {
                append(
                    """
                    [data-ad-preview],
                    [aria-label*="Why am I seeing this ad" i] {
                        display: none !important;
                    }
                    """.trimIndent(),
                )
            }

            if (settings.hideStories) {
                append(
                    """
                    #MStoriesTray,
                    [data-pagelet="Stories"],
                    [data-sigil="stories-tray"],
                    [aria-label="Stories" i] {
                        display: none !important;
                    }
                    """.trimIndent(),
                )
            }

            if (settings.hideReels) {
                append(
                    """
                    [aria-label="Reels" i],
                    a[href*="/reels/"] {
                        display: none !important;
                    }
                    """.trimIndent(),
                )
            }

            if (settings.hideWebHeader) {
                append(
                    """
                    #header,
                    #MChromeHeader,
                    [data-sigil="MTopBlueBarHeader"] {
                        display: none !important;
                    }
                    """.trimIndent(),
                )
            }

            if (settings.centerPostText) {
                append(
                    """
                    article p,
                    [role="article"] p,
                    .story_body_container p,
                    [data-ft] .story_body_container,
                    [data-tracking-duration-id] p {
                        text-align: center !important;
                    }
                    """.trimIndent(),
                )
            }

            if (settings.extraPostSpacing) {
                append(
                    """
                    article,
                    [role="article"],
                    [data-sigil*="story-div"],
                    [data-tracking-duration-id] {
                        margin-bottom: 12px !important;
                        padding-bottom: 8px !important;
                        border-bottom: 1px solid rgba(128, 128, 128, 0.2) !important;
                    }
                    """.trimIndent(),
                )
            }

            // Messenger mobile-friendly rules when Desktop UA is used for /messages or messenger.com
            append(
                """
                html.fbplus-messenger div[role="banner"] {
                    display: none !important;
                }
                html.fbplus-messenger [role="main"],
                html.fbplus-messenger [role="navigation"] {
                    min-width: 0 !important;
                    max-width: 100vw !important;
                }
                """.trimIndent(),
            )

            if (settings.customCss.isNotBlank()) {
                append("\n/* User Custom CSS */\n")
                append(settings.customCss)
            }
        }
    }

    private fun buildColorSchemeScript(enableDark: Boolean): String {
        return """
            (function(){
                var meta = document.querySelector('meta[name="color-scheme"]');
                if (!meta) {
                    meta = document.createElement('meta');
                    meta.name = 'color-scheme';
                    (document.head || document.documentElement).appendChild(meta);
                }
                meta.content = $enableDark ? 'dark' : 'light';
            })();
        """.trimIndent()
    }

    private fun buildTouchScrollBridgeScript(): String {
        return """
            (function(){
                if (window.__fbplusTouchBridge) return;
                window.__fbplusTouchBridge = true;
                function isInnerScrolled(target) {
                    if ((window.scrollY || document.documentElement.scrollTop || document.body.scrollTop || 0) > 2) {
                        return true;
                    }
                    var el = target;
                    while (el && el !== document.documentElement) {
                        if (el.scrollTop && el.scrollTop > 2) {
                            return true;
                        }
                        el = el.parentElement;
                    }
                    return false;
                }
                document.addEventListener('touchstart', function(e) {
                    if (window.FbScrollBridge && window.FbScrollBridge.setScrolledDown) {
                        window.FbScrollBridge.setScrolledDown(isInnerScrolled(e.target));
                    }
                }, { passive: true, capture: true });
            })();
        """.trimIndent()
    }

    private fun buildMessengerViewportScript(): String {
        return """
            (function(){
                var host = (location.hostname || '').toLowerCase();
                var path = (location.pathname || '').toLowerCase();
                var isMsg = host.indexOf('messenger.com') !== -1 || path.indexOf('/messages') === 0 || path.indexOf('/msg/') === 0;
                if (isMsg) {
                    document.documentElement.classList.add('fbplus-messenger');
                    var meta = document.querySelector('meta[name="viewport"]');
                    if (!meta) {
                        meta = document.createElement('meta');
                        meta.name = 'viewport';
                        (document.head || document.documentElement).appendChild(meta);
                    }
                    meta.content = 'width=device-width, initial-scale=1.0';
                } else {
                    document.documentElement.classList.remove('fbplus-messenger');
                }
            })();
        """.trimIndent()
    }

    private fun buildDomFilterScript(settings: FbPlusSettings): String {
        val hideAds = settings.hideSponsoredPosts
        val hidePymk = settings.hidePeopleYouMayKnow
        val hideApp = settings.hideAppInstallBanners
        val hideReels = settings.hideReels
        val hideStories = settings.hideStories

        return """
            (function(){
                window.__fbplusCfg = {
                    hideAds: $hideAds,
                    hidePymk: $hidePymk,
                    hideApp: $hideApp,
                    hideReels: $hideReels,
                    hideStories: $hideStories
                };

                function cleanText(el) {
                    if (!el) return '';
                    var out = '';
                    var walk = document.createTreeWalker(el, NodeFilter.SHOW_TEXT, null, false);
                    var node;
                    while ((node = walk.nextNode())) {
                        var parent = node.parentElement;
                        if (!parent) continue;
                        var cs = window.getComputedStyle(parent);
                        if (!cs || cs.display === 'none' || cs.visibility === 'hidden' || cs.opacity === '0') continue;
                        if (parseFloat(cs.fontSize) < 2) continue;
                        if (cs.position === 'absolute') {
                            var rect = parent.getBoundingClientRect();
                            if (rect.width === 0 || rect.height === 0 || rect.left < -80 || rect.top < -80) continue;
                        }
                        out += node.nodeValue || '';
                    }
                    return out.replace(/[\u200B-\u200D\uFEFF]/g, '').replace(/\s+/g, ' ').trim();
                }

                function findCardContainer(el) {
                    var cur = el;
                    for (var depth = 0; depth < 12 && cur && cur !== document.body; depth++) {
                        if (cur.matches && (
                            cur.matches('article, [role="article"], [data-sigil*="story-div"], [data-pagelet*="FeedUnit"], [data-tracking-duration-id]') ||
                            (cur.parentElement && cur.parentElement.matches && cur.parentElement.matches('[role="feed"]'))
                        )) {
                            return cur;
                        }
                        cur = cur.parentElement;
                    }
                    return null;
                }

                function sweepAll() {
                    var cfg = window.__fbplusCfg || {};

                    // Reset previous reversible marks only on visible/active feed cards
                    var prevHidden = document.querySelectorAll('.fbplus-hidden');
                    var shouldRemainHidden = new Set();

                    if (cfg.hideApp) {
                        var appPhrases = [
                            'open app', 'open in app', 'use app', 'get app', 'get the app',
                            'use facebook app', 'use the facebook app', 'open in facebook',
                            'open facebook', 'open messenger', 'get messenger', 'install app',
                            'continue in app', 'log in on the app', 'switch to the app'
                        ];
                        var buttons = document.querySelectorAll('a, button, [role="button"]');
                        for (var i = 0; i < buttons.length; i++) {
                            var btn = buttons[i];
                            var txt = (btn.innerText || btn.getAttribute('aria-label') || '').replace(/\s+/g, ' ').trim().toLowerCase();
                            if (!txt || txt.length > 48) continue;
                            var matched = false;
                            for (var p = 0; p < appPhrases.length; p++) {
                                if (txt === appPhrases[p] || txt.indexOf(appPhrases[p]) === 0) {
                                    matched = true;
                                    break;
                                }
                            }
                            if (!matched) continue;
                            shouldRemainHidden.add(btn);
                            var anc = btn.parentElement;
                            for (var d = 0; d < 3 && anc && anc !== document.body; d++) {
                                var st = window.getComputedStyle(anc);
                                var h = anc.offsetHeight;
                                var allTxt = (anc.innerText || '').trim();
                                if ((st.position === 'fixed' || st.position === 'sticky') && h > 20 && h < 130 && allTxt.length < 130) {
                                    shouldRemainHidden.add(anc);
                                    break;
                                }
                                anc = anc.parentElement;
                            }
                        }
                    }

                    if (cfg.hideAds) {
                        var adMarkers = document.querySelectorAll(
                            'a[href*="/ads/about"], a[href*="ad_id="], a[href*="ads_transparency"], a[href*="campaign_id="], [data-ad-preview], [aria-label*="Sponsored" i], [aria-label*="Why am I seeing this ad" i]'
                        );
                        for (var a = 0; a < adMarkers.length; a++) {
                            var card = findCardContainer(adMarkers[a]);
                            if (card) shouldRemainHidden.add(card);
                        }
                        var labelCandidates = document.querySelectorAll(
                            'header span, header a, [data-sigil="m-feed-voice-subtitle"] span, [data-tracking-duration-id] span, [data-tracking-duration-id] a, [role="article"] span, article span'
                        );
                        for (var j = 0; j < labelCandidates.length; j++) {
                            var el = labelCandidates[j];
                            if (el.children.length > 16) continue;
                            var t = cleanText(el).toLowerCase();
                            if (!t || t.length > 40) continue;
                            if (
                                t === 'sponsored' ||
                                /^sponsored\s*[·•\-\|]/.test(t) ||
                                t === 'suggested for you' ||
                                t === 'paid partnership' ||
                                t === 'sponsorizzato' ||
                                t === 'publicidad' ||
                                t === 'sponsorisé' ||
                                t === 'gesponsert' ||
                                t === 'patrocinado'
                            ) {
                                var adCard = findCardContainer(el);
                                if (adCard) shouldRemainHidden.add(adCard);
                            }
                        }
                    }

                    if (cfg.hidePymk || cfg.hideReels || cfg.hideStories) {
                        var headings = document.querySelectorAll('h2, h3, h4, strong, span[dir="auto"]');
                        for (var k = 0; k < headings.length; k++) {
                            var hNode = headings[k];
                            var ht = (hNode.innerText || '').trim().toLowerCase();
                            if (!ht || ht.length > 48) continue;
                            if (cfg.hidePymk && (ht === 'people you may know' || ht === 'friends you may know')) {
                                var c1 = findCardContainer(hNode);
                                if (c1) shouldRemainHidden.add(c1);
                            } else if (cfg.hideReels && (ht === 'reels' || ht === 'reels and short videos')) {
                                var c2 = findCardContainer(hNode);
                                if (c2) shouldRemainHidden.add(c2);
                            } else if (cfg.hideStories && ht === 'stories') {
                                var c3 = findCardContainer(hNode);
                                if (c3) shouldRemainHidden.add(c3);
                            }
                        }
                    }

                    for (var r = 0; r < prevHidden.length; r++) {
                        if (!shouldRemainHidden.has(prevHidden[r])) {
                            prevHidden[r].classList.remove('fbplus-hidden');
                        }
                    }
                    shouldRemainHidden.forEach(function(node) {
                        node.classList.add('fbplus-hidden');
                    });
                }

                window.__fbplusSweep = sweepAll;

                var timer = null;
                function scheduleSweep() {
                    if (timer) return;
                    timer = setTimeout(function() {
                        timer = null;
                        sweepAll();
                    }, 180);
                }

                sweepAll();

                if (!window.__fbplusObserver) {
                    window.__fbplusObserver = new MutationObserver(scheduleSweep);
                    window.__fbplusObserver.observe(document.documentElement || document.body, {
                        childList: true,
                        subtree: true
                    });
                }

                if (hideApp && !window.__fbplusClickGuard) {
                    window.__fbplusClickGuard = true;
                    document.addEventListener('click', function(ev) {
                        var a = ev.target && ev.target.closest ? ev.target.closest('a[href]') : null;
                        if (!a) return;
                        var href = (a.getAttribute('href') || '').toLowerCase();
                        if (href.indexOf('fb://') === 0 || href.indexOf('fb-messenger://') === 0 || href.indexOf('intent:') === 0 || href.indexOf('play.google.com/store/apps') !== -1) {
                            ev.preventDefault();
                            ev.stopPropagation();
                        }
                    }, true);
                }
            })();
        """.trimIndent()
    }

    internal fun escapeJsString(input: String): String {
        val sb = StringBuilder(input.length + 16)
        sb.append('"')
        for (ch in input) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '<' -> sb.append("\\u003C")
                '\u2028' -> sb.append("\\u2028")
                '\u2029' -> sb.append("\\u2029")
                else -> sb.append(ch)
            }
        }
        sb.append('"')
        return sb.toString()
    }
}
