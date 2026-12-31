package com.imayx.reelx

import android.app.DownloadManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.imayx.reelx.databinding.ActivityMainBinding
import com.imayx.reelx.databinding.SheetControlsBinding
import com.imayx.reelx.databinding.SheetProvidersBinding

class MainActivity : AppCompatActivity(), WebViewManager.Callbacks, SourceManager.Listener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var settingsManager: SettingsManager
    private lateinit var sourceManager: SourceManager
    private lateinit var privacyManager: PrivacyManager
    private lateinit var websiteManager: WebsiteManager
    private lateinit var videoPlaybackManager: VideoPlaybackManager
    private lateinit var webViewManager: WebViewManager

    private val mainHandler = Handler(Looper.getMainLooper())
    private var loadingSafetyRunnable: Runnable? = null

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var connectivityManager: ConnectivityManager? = null
    private var currentErrorUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!SecurityGuard.verifyIntegrity(this)) {
            MaterialAlertDialogBuilder(this)
                .setMessage(SecurityGuard.tamperMessage())
                .setCancelable(false)
                .setPositiveButton(R.string.action_close) { _, _ -> finishAndRemoveTask() }
                .show()
            return
        }
        volumeControlStream = AudioManager.STREAM_MUSIC
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyImmersiveSystemBars(fullscreen = false)

        settingsManager = SettingsManager(this)
        sourceManager = SourceManager(settingsManager)
        privacyManager = PrivacyManager(this)
        websiteManager = WebsiteManager(settingsManager)
        videoPlaybackManager = VideoPlaybackManager()
        webViewManager = WebViewManager(
            context = this,
            websiteManager = websiteManager,
            videoPlaybackManager = videoPlaybackManager,
            privacyManager = privacyManager,
            settingsManager = settingsManager,
            callbacks = this
        )

        setupInsets()
        setupControls()
        setupBackNavigation()
        registerNetworkMonitor()

        sourceManager.addListener(this)
        updateMuteButtonUi()
        updatePrivateBadge()
        attachSource(sourceManager.currentSource)

        if (!settingsManager.privacyNoticeAccepted) {
            showPrivacyDialog(requireAccept = true)
        }
    }

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootContainer) { _, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.topOverlay.setPadding(
                dpToPx(10),
                sysBars.top + dpToPx(6),
                dpToPx(10),
                dpToPx(8)
            )
            val offlineParams = binding.offlineBanner.layoutParams as ViewGroup.MarginLayoutParams
            offlineParams.bottomMargin = sysBars.bottom + dpToPx(24)
            binding.offlineBanner.layoutParams = offlineParams
            insets
        }
    }

    private fun showProvidersSheet() {
        val dialog = BottomSheetDialog(this, R.style.Theme_ReelX_BottomSheet)
        val sheetBinding = SheetProvidersBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)
        val list = sheetBinding.providerListContainer
        val active = sourceManager.currentSource
        for (src in VideoSource.entries) {
            val isSelected = src == active
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                isFocusable = true
                setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12))
                setBackgroundResource(if (isSelected) R.drawable.bg_pill_active else 0)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dpToPx(4) }
                setOnClickListener {
                    sourceManager.switchTo(src)
                    dialog.dismiss()
                }
            }
            val label = TextView(this).apply {
                text = src.displayName
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = if (isSelected) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
                setTextColor(getColor(if (isSelected) R.color.accent_on_primary else R.color.text_primary))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            row.addView(label)
            if (isSelected) {
                val badge = TextView(this).apply {
                    text = getString(R.string.label_active_provider)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    setTextColor(getColor(R.color.accent_on_primary))
                }
                row.addView(badge)
            }
            list.addView(row)
        }
        dialog.show()
    }

    private fun setupControls() {
        binding.btnProviders.setOnClickListener {
            showProvidersSheet()
        }
        binding.btnMute.setOnClickListener {
            val nextMuted = !videoPlaybackManager.isMutedByDefault
            val wv = webViewManager.getOrCreate(sourceManager.currentSource)
            videoPlaybackManager.setMuted(wv, nextMuted)
            updateMuteButtonUi()
            Toast.makeText(
                this,
                if (nextMuted) R.string.msg_muted else R.string.msg_unmuted,
                Toast.LENGTH_SHORT
            ).show()
        }
        binding.btnDownload.setOnClickListener {
            downloadActiveVideo()
        }
        binding.btnControls.setOnClickListener {
            showControlsSheet()
        }
        binding.btnErrorRetry.setOnClickListener {
            val active = sourceManager.currentSource
            if (binding.errorTitle.text == getString(R.string.err_title_crash)) {
                mountWebView(webViewManager.recreateAfterCrash(active))
            } else {
                webViewManager.reload(active)
            }
        }
        binding.btnErrorSwitch.setOnClickListener {
            sourceManager.switchTo(sourceManager.otherSource())
        }
        binding.btnErrorExternal.setOnClickListener {
            val url = currentErrorUrl ?: webViewManager.currentUrl(sourceManager.currentSource)
            openExternally(url)
        }
    }

    private fun downloadActiveVideo() {
        val src = sourceManager.currentSource
        val wv = webViewManager.getOrCreate(src)
        videoPlaybackManager.queryActiveDirectVideoUrl(wv) { url ->
            runOnUiThread {
                if (url.isNullOrBlank() || !isDirectDownloadableHttpsVideo(url)) {
                    Toast.makeText(this, R.string.msg_download_unavailable, Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                try {
                    val uri = Uri.parse(url)
                    val ext = if (url.lowercase().contains(".webm")) ".webm" else ".mp4"
                    val fileName = "ReelX_${src.id}_${System.currentTimeMillis()}$ext"
                    val req = DownloadManager.Request(uri)
                        .setTitle(fileName)
                        .setDescription(src.displayName)
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                    CookieManager.getInstance().getCookie(url)?.let { cookie ->
                        req.addRequestHeader("Cookie", cookie)
                    }
                    val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
                    dm.enqueue(req)
                    Toast.makeText(this, R.string.msg_download_started, Toast.LENGTH_SHORT).show()
                } catch (_: Throwable) {
                    Toast.makeText(this, R.string.msg_download_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun isDirectDownloadableHttpsVideo(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("https://")) return false
        if (lower.startsWith("blob:") || lower.contains(".m3u8") || lower.contains(".mpd")) return false
        return lower.contains(".mp4") || lower.contains(".webm") || lower.contains(".mov")
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (customView != null) {
                    onHideFullscreen()
                    return
                }
                val wv = webViewManager.getOrCreate(sourceManager.currentSource)
                if (wv.canGoBack()) {
                    wv.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    override fun onSourceChanged(source: VideoSource, previous: VideoSource) {
        webViewManager.pauseSource(previous)
        hideErrorOverlay()
        attachSource(source)
    }

    private fun attachSource(source: VideoSource) {
        val wv = webViewManager.ensureLoaded(source)
        mountWebView(wv)
        webViewManager.resumeActive(source)
    }

    private fun mountWebView(webView: android.webkit.WebView) {
        val container = binding.webViewContainer
        if (container.childCount == 1 && container.getChildAt(0) === webView) return
        container.removeAllViews()
        (webView.parent as? ViewGroup)?.removeView(webView)
        container.addView(webView)
    }

    private fun updateMuteButtonUi() {
        binding.btnMute.setImageResource(
            if (videoPlaybackManager.isMutedByDefault) R.drawable.ic_volume_off else R.drawable.ic_volume_on
        )
    }

    private fun updatePrivateBadge() {
        binding.privateBadge.visibility = if (settingsManager.privateModeEnabled) View.VISIBLE else View.GONE
    }

    private fun showControlsSheet() {
        val dialog = BottomSheetDialog(this, R.style.Theme_ReelX_BottomSheet)
        val sheetBinding = SheetControlsBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        sheetBinding.switchCleanMode.isChecked = settingsManager.cleanModeEnabled
        sheetBinding.switchCleanMode.setOnCheckedChangeListener { _, checked ->
            settingsManager.cleanModeEnabled = checked
            webViewManager.reapplyCleanModeAll()
        }
        sheetBinding.switchPrivateMode.isChecked = settingsManager.privateModeEnabled
        sheetBinding.switchPrivateMode.setOnCheckedChangeListener { _, checked ->
            if (checked != settingsManager.privateModeEnabled) {
                togglePrivateMode(checked)
            }
            dialog.dismiss()
        }
        sheetBinding.btnReloadFeed.setOnClickListener {
            webViewManager.reload(sourceManager.currentSource)
            dialog.dismiss()
        }
        sheetBinding.btnClearHistory.setOnClickListener {
            privacyManager.clearHistory(webViewManager.allWebViews())
            Toast.makeText(this, R.string.msg_history_cleared, Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        sheetBinding.btnClearCookies.setOnClickListener {
            privacyManager.clearCookies(webViewManager.allWebViews()) {
                runOnUiThread {
                    Toast.makeText(this, R.string.msg_cookies_cleared, Toast.LENGTH_SHORT).show()
                }
            }
            dialog.dismiss()
        }
        sheetBinding.btnPrivacyPolicy.setOnClickListener {
            dialog.dismiss()
            showPrivacyDialog(requireAccept = false)
        }
        dialog.show()
    }

    private fun togglePrivateMode(enabled: Boolean) {
        val current = sourceManager.currentSource
        webViewManager.pauseAll()
        settingsManager.privateModeEnabled = enabled
        if (!enabled) {
            webViewManager.releasePrivateWebViews()
            Toast.makeText(this, R.string.msg_private_off, Toast.LENGTH_SHORT).show()
        } else {
            val msg = if (privacyManager.isMultiProfileSupported()) {
                getString(R.string.msg_private_on)
            } else {
                "${getString(R.string.msg_private_on)}\n${getString(R.string.msg_private_fallback)}"
            }
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }
        updatePrivateBadge()
        hideErrorOverlay()
        attachSource(current)
    }

    private fun showPrivacyDialog(requireAccept: Boolean) {
        MaterialAlertDialogBuilder(this)
            .setTitle(privacyManager.privacyPolicyTitle())
            .setMessage(privacyManager.privacyPolicyBody())
            .setCancelable(!requireAccept)
            .setPositiveButton(if (requireAccept) R.string.action_agree else R.string.action_close) { _, _ ->
                if (requireAccept) {
                    settingsManager.privacyNoticeAccepted = true
                }
            }
            .show()
    }

    private fun openExternally(url: String) {
        try {
            val uri = Uri.parse(url)
            if (uri.scheme?.equals("https", ignoreCase = true) == true) {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            }
        } catch (_: Throwable) {
        }
    }

    private fun applyImmersiveSystemBars(fullscreen: Boolean) {
        val controller = WindowCompat.getInsetsController(window, binding.rootContainer)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun registerNetworkMonitor() {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        binding.offlineBanner.visibility = if (online) View.GONE else View.VISIBLE

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                runOnUiThread { binding.offlineBanner.visibility = View.GONE }
            }

            override fun onLost(network: Network) {
                runOnUiThread { binding.offlineBanner.visibility = View.VISIBLE }
            }
        }
        networkCallback = callback
        try {
            cm.registerNetworkCallback(
                NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build(),
                callback
            )
        } catch (_: Throwable) {
        }
    }

    private fun setAppLoadingVisible(visible: Boolean) {
        loadingSafetyRunnable?.let { mainHandler.removeCallbacks(it) }
        val overlay = binding.appLoadingOverlay
        if (visible) {
            overlay.animate().cancel()
            overlay.alpha = 1f
            overlay.visibility = View.VISIBLE
            val safety = Runnable { setAppLoadingVisible(false) }
            loadingSafetyRunnable = safety
            mainHandler.postDelayed(safety, 6000L)
        } else if (overlay.visibility == View.VISIBLE) {
            overlay.animate()
                .alpha(0f)
                .setDuration(220L)
                .withEndAction { overlay.visibility = View.GONE }
                .start()
        }
    }

    private fun hideErrorOverlay() {
        binding.errorOverlay.visibility = View.GONE
        currentErrorUrl = null
    }

    override fun onLoadingStateChanged(source: VideoSource, loading: Boolean) {
        if (source != sourceManager.currentSource) return
        setAppLoadingVisible(loading)
    }

    override fun onPageError(source: VideoSource, title: String, message: String, url: String?) {
        if (source != sourceManager.currentSource) return
        setAppLoadingVisible(false)
        currentErrorUrl = url
        binding.errorTitle.text = title
        binding.errorMessage.text = message
        binding.errorOverlay.visibility = View.VISIBLE
    }

    override fun onRendererCrashed(source: VideoSource) {
        if (source != sourceManager.currentSource) return
        onPageError(source, getString(R.string.err_title_crash), getString(R.string.err_body_crash), source.baseUrl)
    }

    override fun onClearError(source: VideoSource) {
        if (source == sourceManager.currentSource) hideErrorOverlay()
    }

    override fun onShowFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (customView != null) {
            callback.onCustomViewHidden()
            return
        }
        customView = view
        customViewCallback = callback
        binding.topOverlay.visibility = View.GONE
        binding.fullscreenContainer.addView(
            view,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        binding.fullscreenContainer.visibility = View.VISIBLE
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
        applyImmersiveSystemBars(fullscreen = true)
    }

    override fun onHideFullscreen() {
        val view = customView ?: return
        binding.fullscreenContainer.removeView(view)
        binding.fullscreenContainer.visibility = View.GONE
        binding.topOverlay.visibility = View.VISIBLE
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        applyImmersiveSystemBars(fullscreen = false)
    }

    override fun onResume() {
        super.onResume()
        webViewManager.resumeActive(sourceManager.currentSource)
    }

    override fun onPause() {
        webViewManager.pauseAll()
        super.onPause()
    }

    override fun onDestroy() {
        loadingSafetyRunnable?.let { mainHandler.removeCallbacks(it) }
        sourceManager.removeListener(this)
        networkCallback?.let { cb ->
            try {
                connectivityManager?.unregisterNetworkCallback(cb)
            } catch (_: Throwable) {
            }
        }
        customViewCallback?.onCustomViewHidden()
        webViewManager.destroyAll()
        super.onDestroy()
    }

    private fun dpToPx(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()
}
