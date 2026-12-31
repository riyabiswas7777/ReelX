package com.imayx.reelx

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.imayx.reelx.data.SourceEntity
import com.imayx.reelx.databinding.FragmentListPageBinding
import com.imayx.reelx.databinding.ItemCardBinding
import kotlinx.coroutines.launch

class SourcesFragment : Fragment() {
    private var _binding: FragmentListPageBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReelXViewModel by activityViewModels()

    private var allSources: List<SourceEntity> = emptyList()
    private var selectedRegion: String = "ALL"
    private var searchQuery: String = ""
    private lateinit var adapter: SourceListAdapter
    private val regions = listOf("ALL", "Global", "Indonesia", "East Asia", "Russia / CIS", "Europe", "Americas", "Other")

    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@registerForActivityResult
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val raw = requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val n = viewModel.repository.sourceManager.importJson(raw)
                Toast.makeText(requireContext(), "${getString(R.string.msg_imported)} ($n)", Toast.LENGTH_SHORT).show()
            } catch (e: Throwable) {
                Toast.makeText(requireContext(), "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private val exportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@registerForActivityResult
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val json = viewModel.repository.sourceManager.exportJson()
                requireContext().contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                Toast.makeText(requireContext(), R.string.msg_exported, Toast.LENGTH_SHORT).show()
            } catch (e: Throwable) {
                Toast.makeText(requireContext(), "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListPageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.pageTitle.setText(R.string.title_sources)
        binding.actionRow.visibility = View.VISIBLE
        binding.actionRow.orientation = LinearLayout.VERTICAL

        val btnRow = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
        btnRow.addView(MaterialButton(requireContext()).apply {
            text = getString(R.string.action_check_health)
            setOnClickListener {
                Toast.makeText(requireContext(), "Checking sources…", Toast.LENGTH_SHORT).show()
                viewModel.checkAllSourcesHealth {
                    activity?.runOnUiThread {
                        Toast.makeText(requireContext(), R.string.msg_health_done, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
        btnRow.addView(MaterialButton(requireContext()).apply {
            text = getString(R.string.action_import_sources)
            setOnClickListener { importLauncher.launch(arrayOf("application/json", "text/plain")) }
        })
        btnRow.addView(MaterialButton(requireContext()).apply {
            text = getString(R.string.action_export_sources)
            setOnClickListener { exportLauncher.launch("reelx-sources.json") }
        })
        binding.actionRow.addView(HorizontalScrollView(requireContext()).apply {
            isHorizontalScrollBarEnabled = false
            addView(btnRow)
        })

        // Search box for 1,000+ imported sources
        binding.actionRow.addView(EditText(requireContext()).apply {
            hint = "Filter sources by name, category, or region…"
            setTextColor(requireContext().getColor(R.color.text_primary))
            setHintTextColor(requireContext().getColor(R.color.text_muted))
            setBackgroundResource(R.drawable.bg_chip_dark)
            setPadding(32, 20, 32, 20)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 16
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString().orEmpty().trim()
                    applyFilter()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        })

        // Region filter chips
        val chipRow = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
        val chipViews = mutableMapOf<String, TextView>()
        regions.forEach { reg ->
            val tv = TextView(requireContext()).apply {
                text = reg
                textSize = 12f
                setPadding(28, 12, 28, 12)
                setBackgroundResource(if (reg == selectedRegion) R.drawable.bg_pill_active else R.drawable.bg_chip_dark)
                setTextColor(requireContext().getColor(if (reg == selectedRegion) R.color.accent_on_primary else R.color.text_secondary))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = 12
                }
                setOnClickListener {
                    selectedRegion = reg
                    chipViews.forEach { (k, v) ->
                        val active = k == selectedRegion
                        v.setBackgroundResource(if (active) R.drawable.bg_pill_active else R.drawable.bg_chip_dark)
                        v.setTextColor(requireContext().getColor(if (active) R.color.accent_on_primary else R.color.text_secondary))
                    }
                    applyFilter()
                }
            }
            chipViews[reg] = tv
            chipRow.addView(tv)
        }
        binding.actionRow.addView(HorizontalScrollView(requireContext()).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 16
            }
            addView(chipRow)
        })

        adapter = SourceListAdapter()
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.sources.collect { list ->
                    allSources = list
                    applyFilter()
                }
            }
        }
    }

    private fun applyFilter() {
        val filtered = allSources.filter { s ->
            val regionMatch = selectedRegion == "ALL" || s.region.equals(selectedRegion, true)
            val qMatch = searchQuery.isEmpty() ||
                s.name.contains(searchQuery, true) ||
                s.category.contains(searchQuery, true) ||
                s.region.contains(searchQuery, true)
            regionMatch && qMatch
        }
        adapter.submit(filtered)
        binding.pageSubtitle.visibility = View.VISIBLE
        binding.pageSubtitle.text = "${filtered.size} shown • ${allSources.count { it.enabled }} / ${allSources.size} enabled (scalable 1,000+ Room registry)"
        binding.emptyView.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        if (filtered.isEmpty()) binding.emptyView.text = "No sources match this filter. Import regional sources via JSON."
    }

    private inner class SourceListAdapter : RecyclerView.Adapter<SourceListAdapter.VH>() {
        private var items: List<SourceEntity> = emptyList()
        fun submit(list: List<SourceEntity>) { items = list; notifyDataSetChanged() }

        inner class VH(val b: ItemCardBinding) : RecyclerView.ViewHolder(b.root)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(ItemCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        override fun getItemCount() = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val s = items[position]
            holder.b.itemTitle.text = if (s.isDefault) "${s.name} ★" else s.name
            holder.b.itemMeta.text = "${s.region} • ${s.category} • ${s.feedType} • ${s.guestAccessStatus}" +
                if (s.failureReason.isNotBlank()) "\n${s.failureReason}" else ""
            holder.b.itemBadge.visibility = View.VISIBLE
            holder.b.itemBadge.text = s.sourceStatus
            holder.b.itemBadge.setTextColor(
                requireContext().getColor(
                    when (s.sourceStatus) {
                        SourceHealthMonitor.AVAILABLE -> R.color.status_ok
                        SourceHealthMonitor.LOADING, SourceHealthMonitor.AGE_VERIFICATION_REQUIRED -> R.color.status_warning
                        "UNKNOWN" -> R.color.text_secondary
                        else -> R.color.status_error
                    }
                )
            )
            holder.b.itemActions.removeAllViews()
            holder.b.itemActions.addView(MaterialSwitch(requireContext()).apply {
                isChecked = s.enabled
                setOnCheckedChangeListener { _, checked ->
                    viewLifecycleOwner.lifecycleScope.launch { viewModel.repository.sourceManager.setEnabled(s.sourceId, checked) }
                }
            })
            holder.b.itemActions.addView(MaterialButton(requireContext()).apply {
                text = getString(R.string.action_retry)
                setOnClickListener { viewModel.checkSourceHealth(s) }
            })
            holder.b.itemActions.addView(MaterialButton(requireContext()).apply {
                text = getString(R.string.action_open)
                setOnClickListener {
                    viewModel.openSource(s.sourceId)
                    (activity as? MainActivity)?.navigateToTab(R.id.nav_home)
                }
            })
        }
    }

    override fun onDestroyView() { _binding = null; super.onDestroyView() }
}
