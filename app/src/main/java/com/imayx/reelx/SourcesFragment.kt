package com.imayx.reelx

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
        binding.actionRow.addView(MaterialButton(requireContext()).apply {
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
        binding.actionRow.addView(MaterialButton(requireContext()).apply {
            text = getString(R.string.action_import_sources)
            setOnClickListener { importLauncher.launch(arrayOf("application/json", "text/plain")) }
        })
        binding.actionRow.addView(MaterialButton(requireContext()).apply {
            text = getString(R.string.action_export_sources)
            setOnClickListener { exportLauncher.launch("reelx-sources.json") }
        })

        val adapter = SourceListAdapter()
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.sources.collect { list ->
                    adapter.submit(list)
                    binding.pageSubtitle.visibility = View.VISIBLE
                    binding.pageSubtitle.text = "${list.count { it.enabled }} / ${list.size} enabled (scalable 1,000+ Room registry)"
                }
            }
        }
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
            holder.b.itemMeta.text = "${s.category} • ${s.feedType} • ${s.guestAccessStatus}" +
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
