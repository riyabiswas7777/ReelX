package com.imayx.reelx

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.imayx.reelx.databinding.FragmentScrollCardsBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Real-event Dashboard & Advertisement Statistics screen.
 * Distinguishes ReelX's own verified ad callbacks from third-party website ads.
 * Never displays fabricated numbers.
 */
class DashboardFragment : Fragment() {
    private var _binding: FragmentScrollCardsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReelXViewModel by activityViewModels()
    private val tf = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentScrollCardsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        renderStats()
    }

    private fun renderStats() {
        val root = binding.scrollContent
        root.removeAllViews()
        val repo = viewModel.repository
        root.addView(TextView(requireContext()).apply {
            text = "${getString(R.string.title_dashboard)} & Ads"
            setTextColor(requireContext().getColor(R.color.text_primary))
            textSize = 21f
            setTypeface(null, android.graphics.Typeface.BOLD)
        })

        viewLifecycleOwner.lifecycleScope.launch {
            val allSources = repo.sourceManager.getAll()
            val bookmarks = repo.bookmarkManager.observeCount().first()
            val dlCount = repo.downloadManager.observeCompletedCount().first()
            val dlBytes = repo.downloadManager.observeTotalBytes().first()
            val adSummary = repo.advertisementManager.getTodaySummary()
            val adHistory = repo.advertisementManager.observeHistory().first()

            val enabled = allSources.count { it.enabled }
            val avail = allSources.count { it.sourceStatus == SourceHealthMonitor.AVAILABLE }
            val unavail = allSources.count {
                it.sourceStatus == SourceHealthMonitor.UNAVAILABLE ||
                    it.sourceStatus == SourceHealthMonitor.CONNECTION_ERROR ||
                    it.sourceStatus == SourceHealthMonitor.REGIONALLY_RESTRICTED
            }

            addInfoCard(root, "REELX DASHBOARD (REAL EVENTS)", listOf(
                "Total sources configured" to "${allSources.size}",
                "Enabled sources" to "$enabled",
                "Available sources" to "$avail",
                "Unavailable / error sources" to "$unavail",
                "Videos bookmarked" to "$bookmarks",
                "Downloads completed" to "$dlCount",
                "Total download storage" to repo.statisticsManager.formatBytes(dlBytes),
                "Viewing time today" to repo.statisticsManager.formatDuration(repo.statisticsManager.viewingTimeTodayMs()),
                "Viewing time this month" to repo.statisticsManager.formatDuration(repo.statisticsManager.viewingTimeThisMonthMs()),
                "App data consumption (session)" to repo.statisticsManager.formatBytes(repo.statisticsManager.appDataBytes())
            ))

            addInfoCard(root, "A. REELX APP ADS (VERIFIED CALLBACKS ONLY)", listOf(
                "Ads displayed today" to "${adSummary.displayedToday}",
                "Ads completed today" to "${adSummary.completedToday}",
                "Rewarded ads completed" to "${adSummary.rewardedCompletedToday}",
                "Daily rewarded-ad limit" to "${adSummary.dailyRewardedLimit}",
                "Remaining opportunities" to "${adSummary.remainingOpportunities}",
                "Total rewards verified" to "${adSummary.totalRewardsVerified}",
                "Ad loading failures today" to "${adSummary.loadFailuresToday}",
                "Last ad watched" to (adSummary.lastWatchedAt?.let { tf.format(Date(it)) } ?: "Never")
            ))

            addInfoCard(root, "B. THIRD-PARTY WEBSITE ADS (INFORMATIONAL)", listOf(
                "Status" to "Independent of ReelX",
                "Blocked ad-network requests (session)" to "${adSummary.thirdPartyBlockedResourcesSession}",
                "Accuracy note" to "Third-party ad impressions inside websites cannot all be counted accurately."
            ))

            val histLines = if (adHistory.isEmpty()) {
                listOf("Ad History" to getString(R.string.empty_ad_history))
            } else {
                adHistory.take(15).map {
                    "${tf.format(Date(it.displayedAt))} • ${it.adType}" to
                        (if (it.rewardVerified) "Reward verified" else if (it.completed) "Completed" else "Shown")
                }
            }
            addInfoCard(root, "C. AD HISTORY", histLines)

            root.addView(MaterialButton(requireContext()).apply {
                text = "Clear Local Ad Statistics"
                setOnClickListener {
                    viewLifecycleOwner.lifecycleScope.launch {
                        repo.advertisementManager.clearStatistics()
                        Toast.makeText(requireContext(), R.string.msg_cleared, Toast.LENGTH_SHORT).show()
                        renderStats()
                    }
                }
            })
        }
    }

    private fun addInfoCard(root: LinearLayout, title: String, pairs: List<Pair<String, String>>) {
        root.addView(TextView(requireContext()).apply {
            text = title
            setTextColor(requireContext().getColor(R.color.text_muted))
            textSize = 11f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(4, 24, 0, 8)
        })
        val card = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            setPadding(16, 12, 16, 12)
        }
        pairs.forEach { (k, v) ->
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 6, 0, 6)
            }
            row.addView(TextView(requireContext()).apply {
                text = k; setTextColor(requireContext().getColor(R.color.text_secondary)); textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(requireContext()).apply {
                text = v; setTextColor(requireContext().getColor(R.color.text_primary)); textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            card.addView(row)
        }
        root.addView(card)
    }

    override fun onDestroyView() { _binding = null; super.onDestroyView() }
}
