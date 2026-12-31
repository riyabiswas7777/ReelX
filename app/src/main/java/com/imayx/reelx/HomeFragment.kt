package com.imayx.reelx

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.imayx.reelx.databinding.FragmentHomeBinding
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReelXViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val settings = viewModel.repository.settingsManager
        val header = binding.homeHeader
        header.visibility = if (settings.headerVisible) View.VISIBLE else View.GONE
        if (settings.compactHeader) {
            val lp = header.layoutParams
            lp.height = (42 * resources.displayMetrics.density).toInt()
            header.layoutParams = lp
        }
        binding.headerSourceName.visibility = if (settings.showSourceName) View.VISIBLE else View.GONE

        if (childFragmentManager.findFragmentByTag("viewer") == null) {
            childFragmentManager.beginTransaction()
                .replace(R.id.viewerHost, VideoViewerFragment(), "viewer")
                .commit()
        }

        val host = activity as? MainActivity
        binding.btnHeaderSearch.setOnClickListener { host?.openGlobalSearch() }
        binding.btnHeaderSources.setOnClickListener { host?.navigateToTab(R.id.nav_sources) }
        binding.btnHeaderDownload.setOnClickListener {
            (childFragmentManager.findFragmentByTag("viewer") as? VideoViewerFragment)?.triggerDownload()
        }
        binding.btnHeaderSettings.setOnClickListener { host?.navigateToTab(R.id.nav_settings) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.activeSource.collect { src ->
                    binding.headerSourceName.text = src?.name ?: getString(R.string.tagline)
                }
            }
        }
    }

    fun setHeaderFullscreenHidden(hidden: Boolean) {
        _binding?.homeHeader?.visibility = if (hidden) View.GONE else {
            if (viewModel.repository.settingsManager.headerVisible) View.VISIBLE else View.GONE
        }
    }

    fun handleBack(): Boolean =
        (childFragmentManager.findFragmentByTag("viewer") as? VideoViewerFragment)?.handleBack() == true

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
