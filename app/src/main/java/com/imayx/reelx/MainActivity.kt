package com.imayx.reelx

import android.content.pm.ActivityInfo
import android.content.res.ColorStateList
import android.media.AudioManager
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.imayx.reelx.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

/**
 * ReelX — Just Scroll. (iMAYX)
 * Multi-source AMOLED short-video viewer hosting Room-backed sources, bookmarks,
 * downloads, source health monitor, search, dashboard, and WhatsAyX-inspired settings.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: ReelXViewModel by viewModels()

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var manualFullscreen = false
    private var webViewManagerRef: WebViewManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val settings = SettingsManager(this)
        when (settings.themeMode) {
            "dark" -> setTheme(R.style.Theme_ReelX_Dark)
            "light" -> setTheme(R.style.Theme_ReelX_Light)
            else -> setTheme(R.style.Theme_ReelX)
        }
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

        val accent = settings.accentHex()
        binding.bottomNav.itemIconTintList = ColorStateList.valueOf(accent)
        binding.bottomNav.itemTextColor = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(accent, getColor(R.color.text_secondary))
        )

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout) { _, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.fragmentContainer.setPadding(0, sysBars.top, 0, 0)
            binding.bottomNav.setPadding(0, 0, 0, sysBars.bottom)
            insets
        }

        setupBottomNav()
        setupBackHandler()

        if (savedInstanceState == null) {
            showFragment(HomeFragment(), "home")
        }

        if (!viewModel.repository.settingsManager.privacyNoticeAccepted) {
            MaterialAlertDialogBuilder(this)
                .setTitle(viewModel.repository.privacyManager.privacyPolicyTitle())
                .setMessage(viewModel.repository.privacyManager.privacyPolicyBody())
                .setCancelable(false)
                .setPositiveButton(R.string.action_agree) { _, _ ->
                    viewModel.repository.settingsManager.privacyNoticeAccepted = true
                }
                .show()
        }
    }

    private fun setupBottomNav() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> showFragment(HomeFragment(), "home")
                R.id.nav_liked -> showFragment(LikedFragment(), "liked")
                R.id.nav_downloads -> showFragment(DownloadsFragment(), "downloads")
                R.id.nav_sources -> showFragment(SourcesFragment(), "sources")
                R.id.nav_settings -> showFragment(SettingsFragment(), "settings")
                else -> return@setOnItemSelectedListener false
            }
            true
        }
    }

    private fun showFragment(fragment: Fragment, tag: String) {
        val current = supportFragmentManager.findFragmentByTag(tag)
        if (current != null && current.isVisible) return
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, current ?: fragment, tag)
            .commit()
    }

    fun navigateToTab(menuId: Int) {
        binding.bottomNav.selectedItemId = menuId
    }

    fun openDashboard(focusAds: Boolean) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, DashboardFragment(), "dashboard")
            .addToBackStack("dashboard")
            .commit()
    }

    fun registerActiveWebViewManager(mgr: WebViewManager) {
        webViewManagerRef = mgr
    }

    fun activeWebViewManager(): WebViewManager? = webViewManagerRef

    fun openGlobalSearch() {
        val repo = viewModel.repository
        val input = EditText(this).apply {
            hint = "Search sources, bookmarks, downloads, history…"
            setTextColor(getColor(R.color.text_primary))
            setHintTextColor(getColor(R.color.text_muted))
            setPadding(40, 32, 40, 24)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.title_search)
            .setView(input)
            .setPositiveButton(R.string.action_search) { _, _ ->
                val q = input.text.toString().trim()
                if (q.isEmpty()) return@setPositiveButton
                lifecycleScope.launch {
                    val res = repo.searchManager.searchAll(q)
                    val active = viewModel.activeSource.value
                    val items = mutableListOf<Pair<String, () -> Unit>>()
                    active?.let { src ->
                        repo.searchManager.buildNativeWebsiteSearchUrl(src.sourceId, q)?.let { searchUrl ->
                            items.add("Search on ${src.name}: \"$q\"" to {
                                viewModel.openSource(src.sourceId, searchUrl)
                                navigateToTab(R.id.nav_home)
                            })
                        }
                    }
                    res.sources.take(5).forEach { s ->
                        items.add("Source: ${s.name}" to {
                            viewModel.openSource(s.sourceId)
                            navigateToTab(R.id.nav_home)
                        })
                    }
                    res.bookmarks.take(5).forEach { b ->
                        items.add("Saved: ${b.title}" to {
                            viewModel.openSource(b.sourceId, b.originalUrl)
                            navigateToTab(R.id.nav_home)
                        })
                    }
                    res.downloads.take(5).forEach { d ->
                        items.add("Download: ${d.fileName}" to { repo.downloadManager.openDownload(d) })
                    }
                    res.history.take(5).forEach { h ->
                        items.add("History: ${h.title.ifBlank { h.originalUrl }}" to {
                            viewModel.openSource(h.sourceId, h.originalUrl)
                            navigateToTab(R.id.nav_home)
                        })
                    }
                    if (items.isEmpty()) {
                        Toast.makeText(this@MainActivity, R.string.empty_search, Toast.LENGTH_SHORT).show()
                    } else {
                        MaterialAlertDialogBuilder(this@MainActivity)
                            .setTitle("Results for \"$q\"")
                            .setItems(items.map { it.first }.toTypedArray()) { _, idx -> items[idx].second.invoke() }
                            .setNegativeButton(R.string.action_close, null)
                            .show()
                    }
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    fun showCustomFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (customView != null) { callback.onCustomViewHidden(); return }
        customView = view
        customViewCallback = callback
        binding.bottomNav.visibility = View.GONE
        binding.bottomNavDivider.visibility = View.GONE
        binding.fullscreenHost.addView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        binding.fullscreenHost.visibility = View.VISIBLE
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
        applySystemBars(hidden = true)
    }

    fun hideCustomFullscreen() {
        val v = customView ?: return
        binding.fullscreenHost.removeView(v)
        binding.fullscreenHost.visibility = View.GONE
        binding.bottomNav.visibility = View.VISIBLE
        binding.bottomNavDivider.visibility = View.VISIBLE
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        applySystemBars(hidden = false)
    }

    fun toggleManualFullscreen() {
        manualFullscreen = !manualFullscreen
        binding.bottomNav.visibility = if (manualFullscreen) View.GONE else View.VISIBLE
        binding.bottomNavDivider.visibility = if (manualFullscreen) View.GONE else View.VISIBLE
        (supportFragmentManager.findFragmentByTag("home") as? HomeFragment)?.setHeaderFullscreenHidden(manualFullscreen)
        applySystemBars(hidden = manualFullscreen)
    }

    private fun applySystemBars(hidden: Boolean) {
        val c = WindowCompat.getInsetsController(window, binding.rootLayout)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hidden) c.hide(WindowInsetsCompat.Type.systemBars()) else c.show(WindowInsetsCompat.Type.systemBars())
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (customView != null) { hideCustomFullscreen(); return }
                if (manualFullscreen) { toggleManualFullscreen(); return }
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack(); return
                }
                val home = supportFragmentManager.findFragmentByTag("home") as? HomeFragment
                if (home != null && home.isVisible && home.handleBack()) return
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            }
        })
    }

    override fun onLowMemory() {
        super.onLowMemory()
        webViewManagerRef?.trimMemory()
    }

    override fun onDestroy() {
        customViewCallback?.onCustomViewHidden()
        super.onDestroy()
    }
}
