package com.imayx.reelx

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.imayx.reelx.databinding.FragmentScrollCardsBinding
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {
    private var _binding: FragmentScrollCardsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReelXViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentScrollCardsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val root = binding.scrollContent
        val repo = viewModel.repository
        val s = repo.settingsManager

        root.addView(TextView(requireContext()).apply {
            text = getString(R.string.title_settings)
            setTextColor(requireContext().getColor(R.color.text_primary))
            textSize = 22f
            setTypeface(null, android.graphics.Typeface.BOLD)
        })

        addCard(root, "OVERVIEW", listOf(
            actionRow("ReelX Dashboard", "Sources, bookmarks, storage, viewing time & data usage") {
                (activity as? MainActivity)?.openDashboard(focusAds = false)
            },
            actionRow("Advertisement Statistics", "ReelX app ads vs third-party site ad status & history") {
                (activity as? MainActivity)?.openDashboard(focusAds = true)
            }
        ))

        addCard(root, "GENERAL", listOf(
            switchRow("Auto-start last source", "Reopen your last selected source on launch", s.autoStartLastSource) { s.autoStartLastSource = it },
            switchRow("Remember last position", "Preserve scroll/playback position when supported", s.rememberLastPosition) { s.rememberLastPosition = it },
            switchRow("Auto-play", "Auto-play visible videos when supported", s.autoPlay) { s.autoPlay = it },
            switchRow("Auto-pause", "Pause videos leaving the viewport or background", s.autoPause) { s.autoPause = it },
            switchRow("Compact header", "Reduce header height while scrolling", s.compactHeader) { s.compactHeader = it },
            switchRow("Show source name", "Display active source under ReelX title", s.showSourceName) { s.showSourceName = it },
            switchRow("Full-screen preference", "Prefer immersive mode during viewing", s.fullscreenPreference) { s.fullscreenPreference = it },
            choiceRow("Video orientation", s.videoOrientation, arrayOf("auto", "portrait", "landscape")) { s.videoOrientation = it }
        ))

        addCard(root, "APPEARANCE", listOf(
            choiceRow("Theme", s.themeMode, arrayOf("amoled", "dark", "light")) {
                s.themeMode = it
                Toast.makeText(requireContext(), R.string.msg_restart_theme, Toast.LENGTH_SHORT).show()
                activity?.recreate()
            },
            choiceRow("Accent colour", s.accentColor, arrayOf("rose", "violet", "cyan", "emerald")) {
                s.accentColor = it; activity?.recreate()
            },
            choiceRow("Card corner radius", "${s.cardCornerRadiusDp}dp", arrayOf("12", "18", "24")) { s.cardCornerRadiusDp = it.toInt() },
            switchRow("Compact cards", "Tighter spacing on lists", s.compactCards) { s.compactCards = it },
            choiceRow("Animation speed", s.animationSpeed, arrayOf("fast", "normal", "reduced")) { s.animationSpeed = it },
            switchRow("Overlay visibility", "Show floating right-side video buttons", s.overlayVisible) { s.overlayVisible = it },
            switchRow("Header visibility", "Show WhatsAyX header on Home", s.headerVisible) { s.headerVisible = it }
        ))

        addCard(root, "VIDEO & CLEAN MODE", listOf(
            switchRow("Clean Mode", "Hide non-essential site headers/nav/promos (preserves age/login/controls)", s.cleanModeEnabled) {
                s.cleanModeEnabled = it
                (activity as? MainActivity)?.activeWebViewManager()?.reapplyCleanModeAll()
            },
            choiceRow("Preferred quality", s.preferredQuality, arrayOf("auto", "1080p", "720p", "480p")) { s.preferredQuality = it },
            switchRow("Data saver", "Reduce automatic image loading", s.dataSaver) { s.dataSaver = it },
            switchRow("Remember mute preference", "Start videos muted automatically", s.rememberMute) { s.rememberMute = it },
            switchRow("Start muted", "Keep videos muted until unmuted", s.mutedByDefault) { s.mutedByDefault = it },
            choiceRow("Playback speed", s.playbackSpeed, arrayOf("0.75x", "1.0x", "1.25x", "1.5x", "2.0x")) { s.playbackSpeed = it },
            switchRow("Hardware acceleration", "Use GPU layer for smooth video", s.hardwareAcceleration) { s.hardwareAcceleration = it }
        ))

        addCard(root, "PRIVACY", listOf(
            switchRow("Private browsing", "Isolated WebView profile when supported & clears on exit", s.privateModeEnabled) { checked ->
                s.privateModeEnabled = checked
                Toast.makeText(requireContext(), if (checked) R.string.msg_private_on else R.string.msg_private_off, Toast.LENGTH_SHORT).show()
            },
            actionRow("Clear browsing history", "Remove visited URLs from WebView & Room") {
                viewLifecycleOwner.lifecycleScope.launch {
                    val wvs = (activity as? MainActivity)?.activeWebViewManager()?.allWebViews().orEmpty()
                    repo.privacyManager.clearHistory(wvs)
                    Toast.makeText(requireContext(), R.string.msg_cleared, Toast.LENGTH_SHORT).show()
                }
            },
            actionRow("Clear cache", "Clear WebView cache and WebStorage") {
                val wvs = (activity as? MainActivity)?.activeWebViewManager()?.allWebViews().orEmpty()
                repo.privacyManager.clearCache(wvs)
                Toast.makeText(requireContext(), R.string.msg_cleared, Toast.LENGTH_SHORT).show()
            },
            actionRow("Clear cookies", "Clear website cookies across profiles") {
                viewLifecycleOwner.lifecycleScope.launch {
                    val ids = repo.sourceManager.getAll().map { it.sourceId }
                    val wvs = (activity as? MainActivity)?.activeWebViewManager()?.allWebViews().orEmpty()
                    repo.privacyManager.clearCookies(ids, wvs) {
                        activity?.runOnUiThread { Toast.makeText(requireContext(), R.string.msg_cleared, Toast.LENGTH_SHORT).show() }
                    }
                }
            },
            actionRow("Clear saved bookmarks", "Delete all locally bookmarked videos") {
                viewLifecycleOwner.lifecycleScope.launch { repo.bookmarkManager.clearAll(); Toast.makeText(requireContext(), R.string.msg_cleared, Toast.LENGTH_SHORT).show() }
            },
            actionRow("Clear search history", "Delete recent search queries") {
                viewLifecycleOwner.lifecycleScope.launch { repo.searchManager.clearSearchHistory(); Toast.makeText(requireContext(), R.string.msg_cleared, Toast.LENGTH_SHORT).show() }
            },
            actionRow("Clear downloaded files", "Delete ReelX download records & files") {
                viewLifecycleOwner.lifecycleScope.launch { repo.downloadManager.clearAllDownloads(true); Toast.makeText(requireContext(), R.string.msg_cleared, Toast.LENGTH_SHORT).show() }
            },
            actionRow("Privacy information", "View ReelX Privacy Policy") {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(repo.privacyManager.privacyPolicyTitle())
                    .setMessage(repo.privacyManager.privacyPolicyBody())
                    .setPositiveButton(R.string.action_close, null)
                    .show()
            }
        ))

        addCard(root, "DOWNLOADS", listOf(
            switchRow("Wi-Fi only", "Only download over unmetered connections", s.wifiOnlyDownloads) { s.wifiOnlyDownloads = it },
            switchRow("Download notifications", "Show system notification on completion", s.downloadNotifications) { s.downloadNotifications = it },
            actionRow("Download location", "Public Downloads folder (/Download/ReelX_*)") {}
        ))
    }

    private fun addCard(root: LinearLayout, sectionTitle: String, rows: List<View>) {
        root.addView(TextView(requireContext()).apply {
            text = sectionTitle
            setTextColor(requireContext().getColor(R.color.text_muted))
            textSize = 11f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(4, 28, 0, 8)
        })
        val card = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            setPadding(16, 8, 16, 8)
        }
        rows.forEachIndexed { idx, row ->
            card.addView(row)
            if (idx < rows.lastIndex) {
                card.addView(View(requireContext()).apply {
                    setBackgroundColor(requireContext().getColor(R.color.border_subtle))
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1)
                })
            }
        }
        root.addView(card)
    }

    private fun switchRow(title: String, desc: String, initial: Boolean, onChange: (Boolean) -> Unit): View {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 14, 4, 14)
        }
        val textCol = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        textCol.addView(TextView(requireContext()).apply { text = title; setTextColor(requireContext().getColor(R.color.text_primary)); textSize = 14f })
        textCol.addView(TextView(requireContext()).apply { text = desc; setTextColor(requireContext().getColor(R.color.text_secondary)); textSize = 11f })
        row.addView(textCol)
        row.addView(MaterialSwitch(requireContext()).apply {
            isChecked = initial
            setOnCheckedChangeListener { _, checked -> onChange(checked) }
        })
        return row
    }

    private fun actionRow(title: String, desc: String, onClick: () -> Unit): View {
        val col = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            isFocusable = true
            setPadding(4, 14, 4, 14)
            setOnClickListener { onClick() }
        }
        col.addView(TextView(requireContext()).apply { text = title; setTextColor(requireContext().getColor(R.color.text_primary)); textSize = 14f })
        col.addView(TextView(requireContext()).apply { text = desc; setTextColor(requireContext().getColor(R.color.text_secondary)); textSize = 11f })
        return col
    }

    private fun choiceRow(title: String, current: String, options: Array<String>, onPick: (String) -> Unit): View {
        val tvDesc = TextView(requireContext()).apply { text = current; setTextColor(requireContext().getColor(R.color.accent_primary)); textSize = 12f }
        val col = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            setPadding(4, 14, 4, 14)
            setOnClickListener {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(title)
                    .setItems(options) { _, which ->
                        tvDesc.text = options[which]
                        onPick(options[which])
                    }
                    .show()
            }
        }
        col.addView(TextView(requireContext()).apply { text = title; setTextColor(requireContext().getColor(R.color.text_primary)); textSize = 14f })
        col.addView(tvDesc)
        return col
    }

    override fun onDestroyView() { _binding = null; super.onDestroyView() }
}
