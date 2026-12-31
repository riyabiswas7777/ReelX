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
import com.imayx.reelx.data.BookmarkEntity
import com.imayx.reelx.databinding.FragmentListPageBinding
import com.imayx.reelx.databinding.ItemCardBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LikedFragment : Fragment() {
    private var _binding: FragmentListPageBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReelXViewModel by activityViewModels()
    private val df = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentListPageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.pageTitle.setText(R.string.title_liked)
        binding.emptyView.setText(R.string.empty_liked)
        val adapter = BookmarkAdapter(
            onOpen = { item ->
                viewModel.openSource(item.sourceId, item.originalUrl)
                (activity as? MainActivity)?.navigateToTab(R.id.nav_home)
            },
            onRemove = { item ->
                viewLifecycleOwner.lifecycleScope.launch {
                    viewModel.repository.bookmarkManager.remove(item.bookmarkId)
                    Toast.makeText(requireContext(), R.string.msg_bookmark_removed, Toast.LENGTH_SHORT).show()
                }
            }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.bookmarks.collect { list ->
                    adapter.submit(list)
                    binding.emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                    binding.pageSubtitle.visibility = View.VISIBLE
                    binding.pageSubtitle.text = "${list.size} saved locally"
                }
            }
        }
    }

    private inner class BookmarkAdapter(
        private val onOpen: (BookmarkEntity) -> Unit,
        private val onRemove: (BookmarkEntity) -> Unit
    ) : RecyclerView.Adapter<BookmarkAdapter.VH>() {
        private var items: List<BookmarkEntity> = emptyList()
        fun submit(list: List<BookmarkEntity>) { items = list; notifyDataSetChanged() }

        inner class VH(val b: ItemCardBinding) : RecyclerView.ViewHolder(b.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(ItemCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount() = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.b.itemTitle.text = item.title
            holder.b.itemMeta.text = "${item.sourceId} • ${df.format(Date(item.savedAt))}"
            holder.b.itemActions.removeAllViews()
            holder.b.itemActions.addView(MaterialButton(requireContext()).apply {
                text = getString(R.string.action_open)
                setOnClickListener { onOpen(item) }
            })
            holder.b.itemActions.addView(TextView(requireContext()).apply {
                text = getString(R.string.action_remove)
                setTextColor(requireContext().getColor(R.color.status_error))
                setPadding(32, 16, 16, 16)
                setOnClickListener { onRemove(item) }
            })
        }
    }

    override fun onDestroyView() { _binding = null; super.onDestroyView() }
}
