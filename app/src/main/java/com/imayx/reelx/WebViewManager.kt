package com.imayx.reelx

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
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
import com.imayx.reelx.adapters.AdapterRegistry
import com.imayx.reelx.data.BrowsingHistoryEntity
import com.imayx.reelx.data.HistoryDao
import com.imayx.reelx.data.SourceCatalog
import com.imayx.reelx.data.SourceEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayInputStream

/**
 * Manages up to [MAX_CACHED_WEBVIEWS] LRU-cached, hardened WebView instances.
 */
class WebViewManager(
    private val context: Context,
    private val settingsManager: SettingsManager,
    private val videoPlaybackManager: VideoPlaybackManager,
    private val privacyManager: PrivacyManager,
    private val advertisementManager: AdvertisementManager,
    private val historyDao: HistoryDao,
    private val callbacks: Callbacks
) {
    interface Callbacks {
        fun onLoadingStateChanged(sourceId: String, loading: Boolean)
        fun onPageError(sourceId: String, title: String, message: String, url: String?)
        fun onRendererCrashed(sourceId: String)
        fun onShowFullscreen(view: View, callback: WebChromeClient.CustomViewCallback)
        fun onHideFullscreen()
        fun onClearError(sourceId: String)
        fun onPlaybackStatusDetected(sourceId: String, status: String, reason: String)
    }

    private data class CacheKey(val sourceId: String, val privateMode: Boolean)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cached = LinkedHashMap<CacheKey, WebView>(6, 0.75f, true)
    private val loaded = mutableSetOf<CacheKey>()

    fun ensureLoaded(source: SourceEntity, overrideUrl: String? = null): WebView {
        val key = CacheKey(source.sourceId, settingsManager.privateModeEnabled)
        val wv = cached[key] ?: createWebView(source, key.privateMode).also {
            evictIfNeeded()
            cached[key] = it
        }
        if (overrideUrl != null && overrideUrl.startsWith("https://")) {
            loaded.add(key)
            callbacks.onLoadingStateChanged(source.sourceId, true)
            wv.loadUrl(overrideUrl)
        } else if (!loaded.contains(key)) {
            loaded.add(key)
            callbacks.onLoadingStateChanged(source.sourceId, true)
            wv.loadUrl(source.officialUrl)
        } else {
            callbacks.onLoadingStateChanged(source.sourceId, false)
        }
        return wv
    }

    fun getIfCached(sourceId: String): WebView? =
        cached[CacheKey(sourceId, settingsManager.privateModeEnabled)]

    fun reload(source: SourceEntity) {
        val key = CacheKey(source.sourceId, settingsManager.privateModeEnabled)
        callbacks.onClearError(source.sourceId)
        val wv = cached[key]
        if (wv == null || wv.url.isNullOrBlank()) ensureLoaded(source)
        else {
            callbacks.onLoadingStateChanged(source.sourceId, true)
            wv.reload()
        }
    }

    fun recreateAfterCrash(source: SourceEntity): WebView {
        val key = CacheKey(source.sourceId, settingsManager.privateModeEnabled)
        cached.remove(key)?.let { destroySafely(it) }
        loaded.remove(key)
        callbacks.onClearError(source.sourceId)
        return ensureLoaded(source)
    }

    fun pauseAll() {
        cached.values.forEach { videoPlaybackManager.pauseAll(it); it.onPause() }
    }

    fun resume(sourceId: String) {
        cached[CacheKey(sourceId, settingsManager.privateModeEnabled)]?.let { wv ->
            wv.onResume()
            applyCleanMode(wv, sourceId)
            videoPlaybackManager.resumeVisible(wv)
        }
    }

    fun reapplyCleanModeAll() {
        cached.forEach { (k, wv) -> applyCleanMode(wv, k.sourceId) }
    }

    fun allWebViews(): Collection<WebView> = cached.values.toList()
    fun privateWebViews(): Collection<WebView> = cached.filterKeys { it.privateMode }.values.toList()

    fun releasePrivateWebViews(sourceIds: List<String>) {
        val privKeys = cached.keys.filter { it.privateMode }
        privacyManager.clearPrivateSessionData(sourceIds, privKeys.mapNotNull { cached[it] })
        privKeys.forEach { cached.remove(it)?.let { wv -> destroySafely(wv) }; loaded.remove(it) }
    }

    fun trimMemory() {
        while (cached.size > 1) {
            val eldest = cached.entries.firstOrNull() ?: break
            cached.remove(eldest.key)
            loaded.remove(eldest.key)
            destroySafely(eldest.value)
        }
    }

    fun destroyAll(sourceIds: List<String>) {
        if (settingsManager.privateModeEnabled) privacyManager.clearPrivateSessionData(sourceIds, privateWebViews())
        cached.values.forEach { destroySafely(it) }
        cached.clear()
        loaded.clear()
    }

    private fun evictIfNeeded() {
        while (cached.size >= MAX_CACHED_WEBVIEWS) {
            val eldest = cached.entries.firstOrNull() ?: break
            cached.remove(eldest.key)
            loaded.remove(eldest.key)
            destroySafely(eldest.value)
        }
    }

    private fun applyCleanMode(wv: WebView, sourceId: String) {
        val adapter = AdapterRegistry.bySourceId(sourceId)
        wv.evaluateJavascript(adapter.buildInjectScript(settingsManager.cleanModeEnabled), null)
    }

    private fun isAllowedNav(source: SourceEntity, uri: Uri): Boolean {
        if (!uri.scheme.equals("https", true)) return false
        val host = uri.host?.lowercase() ?: return false
        if (AdBlocker.isBlockedHost(host)) return false
        val baseHost = Uri.parse(source.officialUrl).host?.lowercase().orEmpty()
        val allowed = SourceCatalog.allowedHostsFor(source.sourceId) +
            AdapterRegistry.bySourceId(source.sourceId).extraAllowedNavigationHosts +
            setOfNotNull(baseHost.removePrefix("www.").takeIf { it.isNotBlank() })
        return allowed.any { host == it || host.endsWith(".$it") }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun createWebView(source: SourceEntity, privateMode: Boolean): WebView {
        WebView.setWebContentsDebuggingEnabled(false)
        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            setLayerType(if (settingsManager.hardwareAcceleration) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_SOFTWARE, null)
        }

        if (privacyManager.isMultiProfileSupported()) {
            try {
                val pname = privacyManager.profileNameFor(source.sourceId, privateMode)
                val profile = ProfileStore.getInstance().getOrCreateProfile(pname)
                WebViewCompat.setProfile(webView, pname)
                profile.cookieManager.setAcceptCookie(true)
                profile.cookieManager.setAcceptThirdPartyCookies(webView, !privateMode)
            } catch (_: Throwable) {
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(webView, !privateMode)
            }
        } else {
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, !privateMode)
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = false
            mediaPlaybackRequiresUserGesture = !settingsManager.autoPlay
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
            loadsImagesAutomatically = !settingsManager.dataSaver
            cacheMode = if (privateMode) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) safeBrowsingEnabled = true
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (view != null && newProgress >= 15) {
                    applyCleanMode(view, source.sourceId)
                    videoPlaybackManager.installPlaybackController(view)
                }
                if (newProgress >= 85) callbacks.onLoadingStateChanged(source.sourceId, false)
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null && callback != null) callbacks.onShowFullscreen(view, callback)
            }

            override fun onHideCustomView() { callbacks.onHideFullscreen() }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                if (request != null && !request.isForMainFrame && AdBlocker.isBlockedHost(request.url?.host)) {
                    advertisementManager.incrementBlockedThirdPartyResource()
                    return WebResourceResponse("text/plain", "utf-8", 204, "No Content", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                }
                return null
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                if (!request.isForMainFrame) return false
                return !isAllowedNav(source, uri)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                callbacks.onClearError(source.sourceId)
                callbacks.onLoadingStateChanged(source.sourceId, true)
                if (view != null) applyCleanMode(view, source.sourceId)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (view == null) return
                applyCleanMode(view, source.sourceId)
                videoPlaybackManager.installPlaybackController(view)
                callbacks.onLoadingStateChanged(source.sourceId, false)
                if (!privateMode) {
                    CookieManager.getInstance().flush()
                    if (!url.isNullOrBlank() && url.startsWith("https://")) {
                        // Capture WebView properties strictly on the main thread before Dispatchers.IO.
                        val pageTitle = view.title.orEmpty()
                        val sourceId = source.sourceId
                        scope.launch {
                            historyDao.insert(BrowsingHistoryEntity(sourceId = sourceId, originalUrl = url, title = pageTitle))
                        }
                    }
                }
                view.postDelayed({
                    if (cached.values.contains(view)) {
                        applyCleanMode(view, source.sourceId)
                        videoPlaybackManager.installPlaybackController(view)
                        inspectPlayback(view, source.sourceId)
                    }
                }, 4000L)
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                if (view != null) { applyCleanMode(view, source.sourceId); videoPlaybackManager.installPlaybackController(view) }
            }

            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                if (request?.isForMainFrame != true) return
                callbacks.onLoadingStateChanged(source.sourceId, false)
                val desc = error?.description?.toString() ?: context.getString(R.string.err_title_network)
                callbacks.onPlaybackStatusDetected(source.sourceId, SourceHealthMonitor.CONNECTION_ERROR, desc)
                callbacks.onPageError(source.sourceId, context.getString(R.string.err_title_network), desc, request.url?.toString())
            }

            override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, resp: WebResourceResponse?) {
                if (request?.isForMainFrame != true || resp == null) return
                if (resp.statusCode >= 400) {
                    callbacks.onLoadingStateChanged(source.sourceId, false)
                    val st = when (resp.statusCode) {
                        401 -> SourceHealthMonitor.LOGIN_REQUIRED
                        403, 451 -> SourceHealthMonitor.REGIONALLY_RESTRICTED
                        else -> SourceHealthMonitor.UNAVAILABLE
                    }
                    callbacks.onPlaybackStatusDetected(source.sourceId, st, "HTTP ${resp.statusCode}")
                    callbacks.onPageError(source.sourceId, context.getString(R.string.err_title_http), "HTTP ${resp.statusCode} — ${resp.reasonPhrase.orEmpty()}", request.url?.toString())
                }
            }

            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                handler?.cancel()
                callbacks.onLoadingStateChanged(source.sourceId, false)
                callbacks.onPlaybackStatusDetected(source.sourceId, SourceHealthMonitor.CONNECTION_ERROR, "SSL error")
                callbacks.onPageError(source.sourceId, context.getString(R.string.err_title_ssl), context.getString(R.string.err_body_ssl), error?.url)
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                callbacks.onLoadingStateChanged(source.sourceId, false)
                callbacks.onRendererCrashed(source.sourceId)
                return true
            }
        }
        return webView
    }

    private fun inspectPlayback(view: WebView, sourceId: String) {
        val adapter = AdapterRegistry.bySourceId(sourceId)
        val sel = JSONArray(adapter.feedContainerSelectors).toString()
        val js = "(function(){try{var v=document.querySelectorAll('video').length>0;var f=v;" +
            "var s=$sel;if(!f){for(var i=0;i<s.length;i++){if(document.querySelector(s[i])){f=true;break;}}}" +
            "var g=!!document.querySelector('[class*=\"ageVerif\"],[class*=\"age-gate\"],[role=\"dialog\"],[aria-modal=\"true\"]');" +
            "return JSON.stringify({v:v,f:f,g:g});}catch(e){return '{}';}})();"
        view.evaluateJavascript(js) { raw ->
            try {
                val str = if (raw != null && raw.startsWith("\"")) JSONTokener(raw).nextValue().toString() else (raw ?: "{}")
                val o = JSONObject(str)
                when {
                    o.optBoolean("v") -> callbacks.onPlaybackStatusDetected(sourceId, SourceHealthMonitor.AVAILABLE, "Video element detected")
                    o.optBoolean("g") -> callbacks.onPlaybackStatusDetected(sourceId, SourceHealthMonitor.AGE_VERIFICATION_REQUIRED, "Prompt/gate visible")
                    !o.optBoolean("f") -> callbacks.onPlaybackStatusDetected(sourceId, SourceHealthMonitor.UNSUPPORTED, "No video/feed container detected")
                }
            } catch (_: Throwable) {}
        }
    }

    private fun destroySafely(wv: WebView) {
        try {
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading(); wv.webChromeClient = null; wv.webViewClient = WebViewClient(); wv.loadUrl("about:blank"); wv.destroy()
        } catch (_: Throwable) {}
    }

    companion object {
        private const val MAX_CACHED_WEBVIEWS = 3
    }
}
