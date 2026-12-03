package com.example.webview

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.R
import com.example.data.FbPlusSettings
import com.example.ui.FbPlusEvent
import com.example.ui.FbPlusViewModel
import com.example.ui.LongPressTarget

class FbScrollBridge {
    @Volatile
    var isScrolledDown: Boolean = false
        private set

    @JavascriptInterface
    fun setScrolledDown(scrolled: Boolean) {
        isScrolledDown = scrolled
    }

    fun reset() {
        isScrolledDown = false
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun rememberRetainedFbWebView(
    context: Context,
    initialSettings: FbPlusSettings,
    isDarkTheme: Boolean,
    viewModel: FbPlusViewModel,
): Pair<WebView, FbScrollBridge> {
    val currentSettings by rememberUpdatedState(initialSettings)
    val currentDarkTheme by rememberUpdatedState(isDarkTheme)

    var pendingFileCallback by remember {
        mutableStateOf<ValueCallback<Array<Uri>>?>(null)
    }

    fun deliverFileUris(uris: Array<Uri>?) {
        pendingFileCallback?.onReceiveValue(uris)
        pendingFileCallback = null
    }

    // Zero-permission Android Photo Picker (single & multiple)
    val singleMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        deliverFileUris(uri?.let { arrayOf(it) })
    }

    val multiMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        deliverFileUris(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    // Storage Access Framework fallback for non-media file inputs
    val singleDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        deliverFileUris(uri?.let { arrayOf(it) })
    }

    val multiDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        deliverFileUris(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    val defaultUserAgent = remember(context) {
        WebSettings.getDefaultUserAgent(context)
    }

    val scrollBridge = remember { FbScrollBridge() }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )

            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = false
            addJavascriptInterface(scrollBridge, "FbScrollBridge")

            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, true)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = true
                displayZoomControls = false
                allowFileAccess = false
                allowContentAccess = true
                mediaPlaybackRequiresUserGesture = true
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                setSupportMultipleWindows(false)
                userAgentString = FbWebHelper.resolveEffectiveUserAgent(
                    url = FbWebHelper.homeUrl(currentSettings),
                    settings = currentSettings,
                    defaultWebViewUa = defaultUserAgent,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    isAlgorithmicDarkeningAllowed =
                        currentDarkTheme && currentSettings.webViewDarkMode
                }
            }

            fun syncUserAgentAndLoad(targetUrl: String) {
                val desiredUa = FbWebHelper.resolveEffectiveUserAgent(
                    url = targetUrl,
                    settings = currentSettings,
                    defaultWebViewUa = defaultUserAgent,
                )
                if (settings.userAgentString != desiredUa) {
                    settings.userAgentString = desiredUa
                }
                loadUrl(targetUrl)
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return false
                    val url = uri.toString()
                    val scheme = uri.scheme?.lowercase()
                    val isGet = request.method == null || request.method.equals("GET", ignoreCase = true)
                    val isMainFrame = request.isForMainFrame

                    if (scheme == "http" || scheme == "https") {
                        // Never convert POST submissions (login, comments, reactions) into GET loadUrl calls
                        if (!isGet || !isMainFrame) {
                            return false
                        }

                        if (FbWebHelper.isRedirectShimUrl(url)) {
                            val unwrapped = FbWebHelper.unwrapFacebookRedirect(url)
                            val unwrappedHost = runCatching { Uri.parse(unwrapped).host }.getOrNull()
                            if (currentSettings.openExternalLinksInBrowser &&
                                !FbWebHelper.isFacebookDomain(unwrappedHost)
                            ) {
                                val opened = FbPlatformActions.openExternalUrl(context, unwrapped)
                                if (!opened) {
                                    viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_no_browser))
                                }
                                return true
                            }
                            syncUserAgentAndLoad(unwrapped)
                            return true
                        }

                        val rewrittenMessenger =
                            FbWebHelper.rewriteForMessengerIfNeeded(url, currentSettings)
                        if (rewrittenMessenger != null) {
                            syncUserAgentAndLoad(rewrittenMessenger)
                            return true
                        }

                        if (FbWebHelper.isFacebookDomain(uri.host)) {
                            val desiredUa = FbWebHelper.resolveEffectiveUserAgent(
                                url = url,
                                settings = currentSettings,
                                defaultWebViewUa = defaultUserAgent,
                            )
                            if (view != null && view.settings.userAgentString != desiredUa) {
                                view.settings.userAgentString = desiredUa
                                view.loadUrl(url)
                                return true
                            }
                            return false
                        }

                        if (currentSettings.openExternalLinksInBrowser) {
                            val opened = FbPlatformActions.openExternalUrl(context, url)
                            if (!opened) {
                                viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_no_browser))
                            }
                            return true
                        }
                        return false
                    }

                    // Route Messenger deep-links into FB+'s web Messenger instead of failing
                    if (scheme == "fb-messenger" ||
                        (scheme == "fb" && url.contains("messaging", ignoreCase = true))
                    ) {
                        syncUserAgentAndLoad(FbWebHelper.messagesUrl(currentSettings))
                        return true
                    }

                    if (scheme == "intent") {
                        val parsed = runCatching {
                            Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                        }.getOrNull()
                        if (parsed?.`package` == "com.facebook.orca") {
                            syncUserAgentAndLoad(FbWebHelper.messagesUrl(currentSettings))
                            return true
                        }
                        val fallbackUrl = parsed?.getStringExtra("browser_fallback_url")
                        if (!fallbackUrl.isNullOrBlank() &&
                            !fallbackUrl.contains("play.google.com", ignoreCase = true)
                        ) {
                            syncUserAgentAndLoad(fallbackUrl)
                        }
                        return true
                    }

                    if (scheme == "tel" || scheme == "mailto" || scheme == "geo") {
                        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                        return true
                    }

                    return true
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    scrollBridge.reset()
                    viewModel.onPageStarted(
                        url = url,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false,
                    )
                }

                override fun onPageCommitVisible(view: WebView?, url: String?) {
                    super.onPageCommitVisible(view, url)
                    view?.let { wv ->
                        val script = FbInjectionEngine.buildInjectionScript(
                            settings = currentSettings,
                            isAppDarkTheme = currentDarkTheme,
                        )
                        wv.evaluateJavascript(script, null)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    CookieManager.getInstance().flush()
                    view?.let { wv ->
                        val script = FbInjectionEngine.buildInjectionScript(
                            settings = currentSettings,
                            isAppDarkTheme = currentDarkTheme,
                        )
                        wv.evaluateJavascript(script, null)
                        viewModel.onPageFinished(
                            url = url,
                            title = wv.title,
                            canGoBack = wv.canGoBack(),
                            canGoForward = wv.canGoForward(),
                        )
                    }
                }

                override fun doUpdateVisitedHistory(
                    view: WebView?,
                    url: String?,
                    isReload: Boolean,
                ) {
                    super.doUpdateVisitedHistory(view, url, isReload)
                    view?.let { wv ->
                        viewModel.onVisitedHistoryUpdated(
                            url = url,
                            title = wv.title,
                            canGoBack = wv.canGoBack(),
                            canGoForward = wv.canGoForward(),
                        )
                        val script = FbInjectionEngine.buildInjectionScript(
                            settings = currentSettings,
                            isAppDarkTheme = currentDarkTheme,
                        )
                        wv.evaluateJavascript(script, null)
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        viewModel.onMainFrameError(error?.description?.toString())
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    viewModel.onProgressChanged(newProgress)
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    viewModel.onTitleReceived(title)
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?,
                ) {
                    callback?.invoke(origin, false, false)
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    request?.deny()
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?,
                ): Boolean {
                    pendingFileCallback?.onReceiveValue(null)
                    pendingFileCallback = filePathCallback

                    val allowMultiple =
                        fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
                    val acceptTypes = fileChooserParams?.acceptTypes.orEmpty()
                        .flatMap { it.split(",") }
                        .map { it.trim().lowercase() }
                        .filter { it.isNotEmpty() }

                    val wantsImage = acceptTypes.any { it.startsWith("image/") }
                    val wantsVideo = acceptTypes.any { it.startsWith("video/") }
                    val isMediaOnly = acceptTypes.isNotEmpty() &&
                        acceptTypes.all { it.startsWith("image/") || it.startsWith("video/") }

                    return try {
                        if (isMediaOnly || acceptTypes.isEmpty()) {
                            val visualType = when {
                                wantsImage && !wantsVideo ->
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                wantsVideo && !wantsImage ->
                                    ActivityResultContracts.PickVisualMedia.VideoOnly
                                else -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
                            }
                            if (allowMultiple) {
                                multiMediaPicker.launch(PickVisualMediaRequest(visualType))
                            } else {
                                singleMediaPicker.launch(PickVisualMediaRequest(visualType))
                            }
                        } else {
                            val mimeArray = acceptTypes.toTypedArray()
                            if (allowMultiple) {
                                multiDocPicker.launch(mimeArray)
                            } else {
                                singleDocPicker.launch(mimeArray)
                            }
                        }
                        true
                    } catch (_: Exception) {
                        deliverFileUris(null)
                        false
                    }
                }
            }

            setDownloadListener(
                DownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                    val started = FbPlatformActions.enqueueDownload(
                        context = context,
                        url = url,
                        userAgent = userAgent,
                        contentDisposition = contentDisposition,
                        mimeType = mimetype,
                    )
                    viewModel.emitEvent(
                        FbPlusEvent.ShowMessage(
                            if (started) R.string.msg_download_started else R.string.msg_download_failed,
                        ),
                    )
                },
            )

            setOnLongClickListener { view ->
                val wv = view as? WebView ?: return@setOnLongClickListener false
                val hit = wv.hitTestResult
                when (hit.type) {
                    WebView.HitTestResult.IMAGE_TYPE -> {
                        val imageUrl = hit.extra ?: return@setOnLongClickListener false
                        viewModel.showLongPressMenu(LongPressTarget(imageUrl = imageUrl))
                        true
                    }
                    WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                        val linkUrl = hit.extra ?: return@setOnLongClickListener false
                        viewModel.showLongPressMenu(LongPressTarget(linkUrl = linkUrl))
                        true
                    }
                    WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                        val imageUrl = hit.extra
                        val msg = Message.obtain(
                            Handler(Looper.getMainLooper()) { result ->
                                val href = result.data.getString("url")
                                if (!imageUrl.isNullOrBlank() || !href.isNullOrBlank()) {
                                    viewModel.showLongPressMenu(
                                        LongPressTarget(imageUrl = imageUrl, linkUrl = href),
                                    )
                                }
                                true
                            },
                        )
                        wv.requestFocusNodeHref(msg)
                        true
                    }
                    else -> false
                }
            }

            loadUrl(FbWebHelper.homeUrl(initialSettings))
        }
    }

    LaunchedEffect(
        initialSettings.userAgentProfile,
        initialSettings.customUserAgent,
        initialSettings.webViewDarkMode,
        isDarkTheme,
    ) {
        val resolvedUa = FbWebHelper.resolveEffectiveUserAgent(
            url = webView.url,
            settings = initialSettings,
            defaultWebViewUa = defaultUserAgent,
        )
        if (webView.settings.userAgentString != resolvedUa) {
            webView.settings.userAgentString = resolvedUa
            webView.reload()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            webView.settings.isAlgorithmicDarkeningAllowed =
                isDarkTheme && initialSettings.webViewDarkMode
        }
        val script = FbInjectionEngine.buildInjectionScript(
            settings = initialSettings,
            isAppDarkTheme = isDarkTheme,
        )
        webView.evaluateJavascript(script, null)
    }

    LaunchedEffect(webView) {
        viewModel.events.collect { event ->
            when (event) {
                is FbPlusEvent.LoadUrl -> {
                    val desiredUa = FbWebHelper.resolveEffectiveUserAgent(
                        url = event.url,
                        settings = currentSettings,
                        defaultWebViewUa = defaultUserAgent,
                    )
                    if (webView.settings.userAgentString != desiredUa) {
                        webView.settings.userAgentString = desiredUa
                    }
                    webView.loadUrl(event.url)
                }
                FbPlusEvent.Reload -> webView.reload()
                FbPlusEvent.GoBack -> if (webView.canGoBack()) webView.goBack()
                FbPlusEvent.GoForward -> if (webView.canGoForward()) webView.goForward()
                FbPlusEvent.ScrollToTop -> {
                    webView.scrollTo(0, 0)
                    webView.evaluateJavascript(
                        "window.scrollTo({top:0,behavior:'smooth'});",
                        null,
                    )
                }
                FbPlusEvent.ReapplyInjection -> {
                    val script = FbInjectionEngine.buildInjectionScript(
                        settings = currentSettings,
                        isAppDarkTheme = currentDarkTheme,
                    )
                    webView.evaluateJavascript(script, null)
                }
                FbPlusEvent.ClearCache -> {
                    webView.clearCache(true)
                    viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_cache_cleared))
                }
                FbPlusEvent.ClearCookiesAndSession -> {
                    webView.clearCache(true)
                    webView.clearFormData()
                    webView.clearHistory()
                    WebStorage.getInstance().deleteAllData()
                    val cm = CookieManager.getInstance()
                    cm.removeAllCookies {
                        cm.flush()
                        webView.loadUrl(FbWebHelper.homeUrl(currentSettings))
                    }
                    viewModel.emitEvent(FbPlusEvent.ShowMessage(R.string.msg_cookies_cleared))
                }
                is FbPlusEvent.ShowMessage -> Unit
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, webView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    CookieManager.getInstance().flush()
                    webView.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
        }
    }

    return webView to scrollBridge
}

@Composable
fun FbWebViewContainer(
    webView: WebView,
    scrollBridge: FbScrollBridge,
    pullToRefreshEnabled: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val surfaceColor = MaterialTheme.colorScheme.surface.toArgb()

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            SwipeRefreshLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setColorSchemeColors(primaryColor)
                setProgressBackgroundColorSchemeColor(surfaceColor)
                setDistanceToTriggerSync(320)
                setOnChildScrollUpCallback { _, _ ->
                    webView.canScrollVertically(-1) ||
                        webView.scrollY > 0 ||
                        scrollBridge.isScrolledDown
                }
                setOnRefreshListener { onRefresh() }

                (webView.parent as? ViewGroup)?.removeView(webView)
                addView(
                    webView,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ),
                )
            }
        },
        update = { swipeLayout ->
            swipeLayout.isEnabled = pullToRefreshEnabled
            if (swipeLayout.isRefreshing != isRefreshing) {
                swipeLayout.isRefreshing = isRefreshing
            }
            swipeLayout.setColorSchemeColors(primaryColor)
            swipeLayout.setProgressBackgroundColorSchemeColor(surfaceColor)
        },
        onRelease = { swipeLayout ->
            swipeLayout.removeView(webView)
        },
    )
}
