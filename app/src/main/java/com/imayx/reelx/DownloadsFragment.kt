package com.imayx.reelx

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.imayx.reelx.data.DownloadEntity
import com.imayx.reelx.databinding.FragmentListPageBinding
import com.imayx.reelx.databinding.ItemCardBinding
import kotlinx.coroutines.launch

class DownloadsFragment : Fragment() {
    private var _binding: FragmentListPageBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReelXViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListPageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val repo = viewModel.repository
        binding.pageTitle.setText(R.string.title_downloads)
        binding.emptyView.setText(R.string.empty_downloads)
        binding.actionRow.visibility = View.VISIBLE
        binding.actionRow.addView(MaterialButton(requireContext()).apply {
            text = getString(R.string.action_retry) + " / Refresh"
            setOnClickListener {
                viewLifecycleOwner.lifecycleScope.launch { repo.downloadManager.refreshStatuses() }
            }
        })

        val adapter = DownloadAdapter()
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            repo.downloadManager.refreshStatuses()
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.downloads.collect { list ->
                        adapter.submit(list)
                        binding.emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    repo.downloadManager.observeTotalBytes().collect { bytes ->
                        binding.pageSubtitle.visibility = View.VISIBLE
                        binding.pageSubtitle.text = "Storage used: ${repo.statisticsManager.formatBytes(bytes)}"
                    }
                }
            }
        }
    }

    private inner class DownloadAdapter : RecyclerView.Adapter<DownloadAdapter.VH>() {
        private var items: List<DownloadEntity> = emptyList()
        fun submit(list: List<DownloadEntity>) { items = list; notifyDataSetChanged() }

        inner class VH(val b: ItemCardBinding) : RecyclerView.ViewHolder(b.root)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(ItemCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        override fun getItemCount() = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val repo = viewModel.repository
            val pct = if (item.fileSize > 0) ((item.downloadedBytes * 100) / item.fileSize).toInt().coerceIn(0, 100) else 0
            holder.b.itemTitle.text = item.fileName
            holder.b.itemMeta.text = "${item.sourceId} • ${repo.statisticsManager.formatBytes(item.fileSize)} • $pct%"
            holder.b.itemBadge.visibility = View.VISIBLE
            holder.b.itemBadge.text = item.status
            holder.b.itemBadge.setTextColor(
                requireContext().getColor(
                    when (item.status) {
                        "COMPLETED" -> R.color.status_ok
                        "FAILED" -> R.color.status_error
                        else -> R.color.status_warning
                    }
                )
            )
            holder.b.itemActions.removeAllViews()
            if (item.status == "COMPLETED") {
                holder.b.itemActions.addView(MaterialButton(requireContext()).apply {
                    text = getString(R.string.action_open)
                    setOnClickListener {
                        if (!repo.downloadManager.openDownload(item)) {
                            Toast.makeText(requireContext(), "File unavailable on disk.", Toast.LENGTH_SHORT).show()
                        }
                    }
                })
            } else if (item.status == "FAILED" && item.originalUrl.startsWith("https://")) {
                holder.b.itemActions.addView(MaterialButton(requireContext()).apply {
                    text = getString(R.string.action_retry)
                    setOnClickListener {
                        viewLifecycleOwner.lifecycleScope.launch {
                            repo.downloadManager.deleteDownload(item, false)
                            repo.downloadManager.enqueueDownload(item.sourceId, item.originalUrl)
                        }
                    }
                })
            }
            holder.b.itemActions.addView(TextView(requireContext()).apply {
                text = getString(R.string.action_delete)
                setTextColor(requireContext().getColor(R.color.status_error))
                setPadding(32, 16, 16, 16)
                setOnClickListener {
                    viewLifecycleOwner.lifecycleScope.launch { repo.downloadManager.deleteDownload(item, true) }
                }
            })
        }
    }

    override fun onDestroyView() { _binding = null; super.onDestroyView() }
}
