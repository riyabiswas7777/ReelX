package com.imayx.reelx

import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.imayx.reelx.adapters.AdapterRegistry
import com.imayx.reelx.data.SourceEntity
import com.imayx.reelx.databinding.FragmentVideoViewerBinding
import kotlinx.coroutines.launch

class VideoViewerFragment : Fragment(), WebViewManager.Callbacks {
    private var _binding: FragmentVideoViewerBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReelXViewModel by activityViewModels()

    private lateinit var webViewManager: WebViewManager
    private val handler = Handler(Looper.getMainLooper())
    private var safetyRunnable: Runnable? = null
    private var currentSource: SourceEntity? = null
    private var currentErrorUrl: String? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVideoViewerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val repo = viewModel.repository
        webViewManager = WebViewManager(
            context = requireContext(),
            settingsManager = repo.settingsManager,
            videoPlaybackManager = repo.videoPlaybackManager,
            privacyManager = repo.privacyManager,
            advertisementManager = repo.advertisementManager,
            historyDao = repo.db.historyDao(),
            callbacks = this
        )
        (activity as? MainActivity)?.registerActiveWebViewManager(webViewManager)

        repo.videoOverlayManager.setOverlayVisible(binding.videoOverlay, repo.settingsManager.overlayVisible)
        updateMuteIcon()
        setupOverlayButtons()
        setupErrorButtons()
        registerNetworkMonitor()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.activeSource.collect { src ->
                    if (src != null) loadSource(src)
                }
            }
        }
    }

    private fun setupOverlayButtons() {
        val repo = viewModel.repository
        binding.btnOverlayLike.setOnClickListener {
            val src = currentSource ?: return@setOnClickListener
            val wv = webViewManager.getIfCached(src.sourceId) ?: return@setOnClickListener
            repo.videoPlaybackManager.queryActiveMediaInfo(wv) { info ->
                val targetUrl = info.url.ifBlank { src.officialUrl }
                viewLifecycleOwner.lifecycleScope.launch {
                    val saved = repo.bookmarkManager.toggle(src.sourceId, targetUrl, info.title.ifBlank { src.name }, info.thumbnail)
                    repo.videoOverlayManager.animateHeart(binding.btnOverlayLike, saved)
                    Toast.makeText(requireContext(), if (saved) R.string.msg_bookmarked else R.string.msg_bookmark_removed, Toast.LENGTH_SHORT).show()
                }
            }
        }
        binding.btnOverlayMute.setOnClickListener {
            val src = currentSource ?: return@setOnClickListener
            val wv = webViewManager.getIfCached(src.sourceId) ?: return@setOnClickListener
            val next = !repo.videoPlaybackManager.isMuted()
            repo.videoPlaybackManager.setMuted(wv, next)
            updateMuteIcon()
            Toast.makeText(requireContext(), if (next) R.string.msg_muted else R.string.msg_unmuted, Toast.LENGTH_SHORT).show()
        }
        binding.btnOverlayDownload.setOnClickListener { triggerDownload() }
        binding.btnOverlayShare.setOnClickListener {
            val src = currentSource ?: return@setOnClickListener
            val wv = webViewManager.getIfCached(src.sourceId)
            repo.videoOverlayManager.shareUrl(wv?.url ?: src.officialUrl, wv?.title ?: src.name)
        }
        binding.btnOverlayFullscreen.setOnClickListener {
            (activity as? MainActivity)?.toggleManualFullscreen()
        }
    }

    fun triggerDownload() {
        val src = currentSource ?: return
        val adapter = AdapterRegistry.bySourceId(src.sourceId)
        val wv = webViewManager.getIfCached(src.sourceId) ?: return
        val repo = viewModel.repository
        if (!src.downloadPermission && !adapter.downloadPermission) {
            // Still check only for explicitly direct unprotected file exposed by page
        }
        repo.videoPlaybackManager.queryActiveMediaInfo(wv) { info ->
            if (!repo.downloadManager.isDirectPermittedVideoUrl(info.directVideoUrl)) {
                Toast.makeText(requireContext(), R.string.msg_download_unavailable, Toast.LENGTH_LONG).show()
                return@queryActiveMediaInfo
            }
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    repo.downloadManager.enqueueDownload(src.sourceId, info.directVideoUrl)
                    Toast.makeText(requireContext(), R.string.msg_download_started, Toast.LENGTH_SHORT).show()
                } catch (_: Throwable) {
                    Toast.makeText(requireContext(), R.string.msg_download_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupErrorButtons() {
        binding.btnErrorRetry.setOnClickListener {
            val src = currentSource ?: return@setOnClickListener
            if (binding.errorTitle.text == getString(R.string.err_title_crash)) {
                mount(webViewManager.recreateAfterCrash(src))
            } else {
                webViewManager.reload(src)
            }
        }
        binding.btnErrorSources.setOnClickListener {
            (activity as? MainActivity)?.navigateToTab(R.id.nav_sources)
        }
        binding.btnErrorExternal.setOnClickListener {
            val url = currentErrorUrl ?: currentSource?.officialUrl ?: return@setOnClickListener
            if (url.startsWith("https://")) {
                try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Throwable) {}
            }
        }
    }

    private fun loadSource(src: SourceEntity) {
        currentSource = src
        val overrideUrl = viewModel.consumePendingUrl()
        val wv = webViewManager.ensureLoaded(src, overrideUrl)
        mount(wv)
        binding.errorOverlay.visibility = View.GONE
        val adapter = AdapterRegistry.bySourceId(src.sourceId)
        binding.btnOverlayLike.visibility = if (adapter.bookmarkSupport) View.VISIBLE else View.GONE
        binding.btnOverlayFullscreen.visibility = if (adapter.fullscreenSupport) View.VISIBLE else View.GONE
        webViewManager.resume(src.sourceId)
        val currentPageUrl = wv.url ?: src.officialUrl
        viewLifecycleOwner.lifecycleScope.launch {
            val liked = viewModel.repository.bookmarkManager.isBookmarked(currentPageUrl)
            _binding?.btnOverlayLike?.setImageResource(if (liked) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline)
        }
    }

    private fun mount(wv: android.webkit.WebView) {
        val c = binding.webViewContainer
        if (c.childCount == 1 && c.getChildAt(0) === wv) return
        c.removeAllViews()
        (wv.parent as? ViewGroup)?.removeView(wv)
        c.addView(wv)
    }

    private fun updateMuteIcon() {
        binding.btnOverlayMute.setImageResource(
            if (viewModel.repository.videoPlaybackManager.isMuted()) R.drawable.ic_volume_off else R.drawable.ic_volume_on
        )
    }

    private fun setLoading(visible: Boolean) {
        safetyRunnable?.let { handler.removeCallbacks(it) }
        val overlay = _binding?.loadingOverlay ?: return
        if (visible) {
            overlay.animate().cancel(); overlay.alpha = 1f; overlay.visibility = View.VISIBLE
            safetyRunnable = Runnable { setLoading(false) }
            handler.postDelayed(safetyRunnable!!, 6500L)
        } else if (overlay.visibility == View.VISIBLE) {
            overlay.animate().alpha(0f).setDuration(200L).withEndAction { overlay.visibility = View.GONE }.start()
        }
    }

    private fun registerNetworkMonitor() {
        val cm = requireContext().getSystemService(AppCompatActivity.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        val online = cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        binding.offlineBanner.visibility = if (online) View.GONE else View.VISIBLE
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { activity?.runOnUiThread { _binding?.offlineBanner?.visibility = View.GONE } }
            override fun onLost(network: Network) { activity?.runOnUiThread { _binding?.offlineBanner?.visibility = View.VISIBLE } }
        }
        networkCallback = cb
        try { cm.registerNetworkCallback(NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), cb) } catch (_: Throwable) {}
    }

    fun handleBack(): Boolean {
        val src = currentSource ?: return false
        val wv = webViewManager.getIfCached(src.sourceId) ?: return false
        if (wv.canGoBack()) { wv.goBack(); return true }
        return false
    }

    override fun onLoadingStateChanged(sourceId: String, loading: Boolean) {
        if (sourceId == currentSource?.sourceId) setLoading(loading)
    }

    override fun onPageError(sourceId: String, title: String, message: String, url: String?) {
        if (sourceId != currentSource?.sourceId) return
        setLoading(false); currentErrorUrl = url
        _binding?.errorTitle?.text = title
        _binding?.errorMessage?.text = message
        _binding?.errorOverlay?.visibility = View.VISIBLE
    }

    override fun onRendererCrashed(sourceId: String) {
        if (sourceId == currentSource?.sourceId) {
            onPageError(sourceId, getString(R.string.err_title_crash), getString(R.string.err_body_crash), currentSource?.officialUrl)
        }
    }

    override fun onShowFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
        (activity as? MainActivity)?.showCustomFullscreen(view, callback)
    }

    override fun onHideFullscreen() { (activity as? MainActivity)?.hideCustomFullscreen() }
    override fun onClearError(sourceId: String) { if (sourceId == currentSource?.sourceId) _binding?.errorOverlay?.visibility = View.GONE }

    override fun onPlaybackStatusDetected(sourceId: String, status: String, reason: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.repository.healthMonitor.recordPlaybackStatus(sourceId, status, reason)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.repository.statisticsManager.onViewerResumed()
        currentSource?.let { webViewManager.resume(it.sourceId) }
    }

    override fun onPause() {
        viewModel.repository.statisticsManager.onViewerPaused()
        if (viewModel.repository.settingsManager.autoPause) webViewManager.pauseAll()
        super.onPause()
    }

    override fun onDestroyView() {
        safetyRunnable?.let { handler.removeCallbacks(it) }
        networkCallback?.let { try { connectivityManager?.unregisterNetworkCallback(it) } catch (_: Throwable) {} }
        val ids = viewModel.activeSource.value?.let { listOf(it.sourceId) } ?: emptyList()
        webViewManager.destroyAll(ids)
        _binding = null
        super.onDestroyView()
    }
}
