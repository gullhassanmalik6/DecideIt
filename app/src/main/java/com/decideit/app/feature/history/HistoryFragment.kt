package com.decideit.app.feature.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.decideit.app.R
import com.decideit.app.core.ui.launchOnStarted
import com.decideit.app.databinding.FragmentHistoryBinding
import com.decideit.app.navigation.NavArgs
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HistoryFragment : Fragment() {
    private val viewModel: HistoryViewModel by viewModels()
    private var binding: FragmentHistoryBinding? = null
    private val adapter = HistoryAdapter { record ->
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(record.wheelTitle)
            .setMessage(record.selectedOption)
            .setNegativeButton(android.R.string.cancel, null)
            .setNeutralButton(R.string.delete_record) { _, _ ->
                MaterialAlertDialogBuilder(requireContext())
                    .setMessage(R.string.confirm_delete_record)
                    .setPositiveButton(R.string.delete_confirm) { _, _ -> viewModel.delete(record.id) }
                    .setNegativeButton(android.R.string.cancel, null).show()
            }
        record.wheelId?.let { id ->
            dialog.setPositiveButton(R.string.spin) { _, _ ->
                findNavController().navigate(R.id.spinFragment, NavArgs.of(wheelId = id, autoSpin = true))
            }
        }
        dialog.show()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentHistoryBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.openSettings.setOnClickListener { findNavController().navigate(R.id.settingsFragment) }
        val filters = arrayOf(getString(R.string.di_days), getString(R.string.di_today), getString(R.string.di_yesterday))
        fun updateDate() {
            binding.dateFilter.text = getString(R.string.di_choose, filters[viewModel.dayFilter])
        }
        updateDate()
        binding.dateFilter.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.di_filter)
                .setSingleChoiceItems(filters, viewModel.dayFilter) { dialog, index ->
                    viewModel.filterDay(index)
                    updateDate()
                    dialog.dismiss()
                }.show()
        }
        binding.clearHistory.setOnClickListener { confirmClear() }
        binding.searchInput.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        binding.historyList.layoutManager = LinearLayoutManager(requireContext())
        binding.historyList.adapter = adapter
        binding.historyList.addOnScrollListener(object : androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
            override fun onScrolled(list: androidx.recyclerview.widget.RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 && !list.canScrollVertically(1)) viewModel.loadMore()
            }
        })
        launchOnStarted {
            viewModel.state.collect { state ->
                val current = this@HistoryFragment.binding ?: return@collect
                current.loading.isVisible = state.loading
                current.empty.isVisible = !state.loading && state.records.isEmpty() && !state.storageError
                current.historyError.isVisible = state.storageError
                adapter.submitList(state.records)
            }
        }
        launchOnStarted {
            viewModel.storageFailed.collect {
                Snackbar.make(binding.root, R.string.storage_error_message, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.clear_history)
            .setMessage(R.string.clear_history_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.clear_confirm) { _, _ -> viewModel.clear() }
            .show()
    }

    override fun onDestroyView() {
        binding?.historyList?.adapter = null
        binding = null
        super.onDestroyView()
    }
}
