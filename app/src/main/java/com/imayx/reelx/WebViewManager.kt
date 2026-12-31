package com.imayx.reelx

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.http.SslError
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import java.io.ByteArrayInputStream

/**
 * Manages up to [MAX_CACHED_WEBVIEWS] LRU-cached isolated WebViews so switching
 * across 20 supported sources stays fast without exhausting device RAM.
 */
class WebViewManager(
    private val context: Context,
    private val websiteManager: WebsiteManager,
    private val videoPlaybackManager: VideoPlaybackManager,
    private val privacyManager: PrivacyManager,
    private val settingsManager: SettingsManager,
    private val callbacks: Callbacks
) {

    interface Callbacks {
        fun onLoadingStateChanged(source: VideoSource, loading: Boolean)
        fun onPageError(source: VideoSource, title: String, message: String, url: String?)
        fun onRendererCrashed(source: VideoSource)
        fun onShowFullscreen(view: View, callback: WebChromeClient.CustomViewCallback)
        fun onHideFullscreen()
        fun onClearError(source: VideoSource)
    }

    private data class CacheKey(val source: VideoSource, val privateMode: Boolean)

    private val cachedWebViews = LinkedHashMap<CacheKey, WebView>(8, 0.75f, true)
    private val loadedOnce = mutableSetOf<CacheKey>()

    fun getOrCreate(source: VideoSource): WebView {
        val key = CacheKey(source, settingsManager.privateModeEnabled)
        cachedWebViews[key]?.let { return it }

        // Keep memory bounded when browsing across 20 websites
        while (cachedWebViews.size >= MAX_CACHED_WEBVIEWS) {
            val eldest = cachedWebViews.entries.firstOrNull() ?: break
            cachedWebViews.remove(eldest.key)
            loadedOnce.remove(eldest.key)
            destroySafely(eldest.value)
        }

        val webView = createConfiguredWebView(source, key.privateMode)
        cachedWebViews[key] = webView
        return webView
    }

    fun ensureLoaded(source: VideoSource): WebView {
        val key = CacheKey(source, settingsManager.privateModeEnabled)
        val alreadyLoaded = loadedOnce.contains(key)
        val wv = getOrCreate(source)
        if (!alreadyLoaded) {
            loadedOnce.add(key)
            callbacks.onLoadingStateChanged(source, true)
            wv.loadUrl(source.baseUrl)
        } else {
            callbacks.onLoadingStateChanged(source, false)
        }
        return wv
    }

    fun reload(source: VideoSource) {
        val key = CacheKey(source, settingsManager.privateModeEnabled)
        val wv = cachedWebViews[key]
        callbacks.onClearError(source)
        callbacks.onLoadingStateChanged(source, true)
        if (wv == null) {
            ensureLoaded(source)
        } else if (wv.url.isNullOrBlank()) {
            loadedOnce.add(key)
            wv.loadUrl(source.baseUrl)
        } else {
            wv.reload()
        }
    }

    fun recreateAfterCrash(source: VideoSource): WebView {
        val key = CacheKey(source, settingsManager.privateModeEnabled)
        cachedWebViews.remove(key)?.let { destroySafely(it) }
        loadedOnce.remove(key)
        callbacks.onClearError(source)
        return ensureLoaded(source)
    }

    fun pauseSource(source: VideoSource) {
        cachedWebViews.entries
            .filter { it.key.source == source }
            .forEach { (_, wv) ->
                videoPlaybackManager.pauseAll(wv)
                wv.onPause()
            }
    }

    fun resumeActive(source: VideoSource) {
        val key = CacheKey(source, settingsManager.privateModeEnabled)
        cachedWebViews[key]?.let { wv ->
            wv.onResume()
            websiteManager.applyCleanMode(wv, source)
            videoPlaybackManager.resumeVisible(wv)
        }
    }

    fun pauseAll() {
        cachedWebViews.values.forEach { wv ->
            videoPlaybackManager.pauseAll(wv)
            wv.onPause()
        }
    }

    fun reapplyCleanModeAll() {
        cachedWebViews.forEach { (key, wv) ->
            websiteManager.applyCleanMode(wv, key.source)
        }
    }

    fun allWebViews(): Collection<WebView> = cachedWebViews.values.toList()

    fun privateWebViews(): Collection<WebView> =
        cachedWebViews.filterKeys { it.privateMode }.values.toList()

    fun releasePrivateWebViews() {
        val privateKeys = cachedWebViews.keys.filter { it.privateMode }.toList()
        val toClear = privateKeys.mapNotNull { cachedWebViews[it] }
        privacyManager.clearPrivateSessionData(toClear)
        privateKeys.forEach { key ->
            cachedWebViews.remove(key)?.let { destroySafely(it) }
            loadedOnce.remove(key)
        }
    }

    fun currentUrl(source: VideoSource): String =
        cachedWebViews[CacheKey(source, settingsManager.privateModeEnabled)]?.url ?: source.baseUrl

    fun destroyAll() {
        if (settingsManager.privateModeEnabled) {
            privacyManager.clearPrivateSessionData(privateWebViews())
        }
        cachedWebViews.values.forEach { destroySafely(it) }
        cachedWebViews.clear()
        loadedOnce.clear()
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun createConfiguredWebView(source: VideoSource, privateMode: Boolean): WebView {
        WebView.setWebContentsDebuggingEnabled(false)
        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.BLACK)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
        }

        if (privacyManager.isMultiProfileSupported()) {
            try {
                val profileName = privacyManager.profileNameFor(source, privateMode)
                val profile = ProfileStore.getInstance().getOrCreateProfile(profileName)
                WebViewCompat.setProfile(webView, profileName)
                profile.cookieManager.setAcceptCookie(true)
                profile.cookieManager.setAcceptThirdPartyCookies(webView, !privateMode)
            } catch (_: Throwable) {
                configureDefaultCookies(webView, privateMode)
            }
        } else {
            configureDefaultCookies(webView, privateMode)
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = false
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            displayZoomControls = false
            setSupportZoom(false)
            setSupportMultipleWindows(false)
            javaScriptCanOpenWindowsAutomatically = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            saveFormData = false
            cacheMode = if (privateMode) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (view != null && newProgress >= 15) {
                    websiteManager.applyCleanMode(view, source)
                    videoPlaybackManager.installPlaybackController(view)
                }
                if (newProgress >= 85) {
                    callbacks.onLoadingStateChanged(source, false)
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null && callback != null) {
                    callbacks.onShowFullscreen(view, callback)
                }
            }

            override fun onHideCustomView() {
                callbacks.onHideFullscreen()
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val req = request ?: return null
                if (!req.isForMainFrame && AdBlocker.isBlockedHost(req.url?.host)) {
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        204,
                        "No Content",
                        emptyMap(),
                        ByteArrayInputStream(ByteArray(0))
                    )
                }
                return null
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                if (!request.isForMainFrame) return false
                return !websiteManager.isAllowedNavigation(source, uri)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                callbacks.onClearError(source)
                callbacks.onLoadingStateChanged(source, true)
                if (view != null) {
                    websiteManager.applyCleanMode(view, source)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (view == null) return
                websiteManager.applyCleanMode(view, source)
                videoPlaybackManager.installPlaybackController(view)
                callbacks.onLoadingStateChanged(source, false)
                if (!privateMode) {
                    CookieManager.getInstance().flush()
                }
                view.postDelayed({
                    if (cachedWebViews.values.contains(view)) {
                        websiteManager.applyCleanMode(view, source)
                        videoPlaybackManager.installPlaybackController(view)
                        websiteManager.inspectPageHealth(view, source) { hasFeed, hasGate, empty ->
                            if (!hasFeed && !hasGate && empty) {
                                callbacks.onPageError(
                                    source,
                                    context.getString(R.string.err_title_layout),
                                    context.getString(R.string.err_body_layout),
                                    view.getUrl() ?: source.baseUrl
                                )
                            }
                        }
                    }
                }, 4500L)
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                if (view != null) {
                    websiteManager.applyCleanMode(view, source)
                    videoPlaybackManager.installPlaybackController(view)
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame != true) return
                callbacks.onLoadingStateChanged(source, false)
                val desc = error?.description?.toString()
                    ?: context.getString(R.string.err_title_network)
                callbacks.onPageError(
                    source,
                    context.getString(R.string.err_title_network),
                    desc,
                    request.url?.toString()
                )
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                if (request?.isForMainFrame != true) return
                val code = errorResponse?.statusCode ?: return
                if (code >= 400) {
                    callbacks.onLoadingStateChanged(source, false)
                    callbacks.onPageError(
                        source,
                        context.getString(R.string.err_title_http),
                        "HTTP $code — ${errorResponse.reasonPhrase.orEmpty()}",
                        request.url?.toString()
                    )
                }
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                handler?.cancel()
                callbacks.onLoadingStateChanged(source, false)
                callbacks.onPageError(
                    source,
                    context.getString(R.string.err_title_ssl),
                    context.getString(R.string.err_body_ssl),
                    error?.url
                )
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                callbacks.onLoadingStateChanged(source, false)
                callbacks.onRendererCrashed(source)
                return true
            }
        }

        return webView
    }

    private fun configureDefaultCookies(webView: WebView, privateMode: Boolean) {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(webView, !privateMode)
    }

    private fun destroySafely(webView: WebView) {
        try {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.webChromeClient = null
            webView.webViewClient = WebViewClient()
            webView.loadUrl("about:blank")
            webView.destroy()
        } catch (_: Throwable) {
        }
    }

    companion object {
        private const val MAX_CACHED_WEBVIEWS = 3
    }
}
