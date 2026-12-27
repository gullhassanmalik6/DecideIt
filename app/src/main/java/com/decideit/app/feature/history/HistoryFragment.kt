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
        val wheelId = record.wheelId
        if (wheelId != null) {
            findNavController().navigate(R.id.spinFragment, NavArgs.of(wheelId = wheelId))
        } else if (isToolRecord(record.wheelTitle)) {
            binding?.root?.let {
                Snackbar.make(
                    it,
                    getString(R.string.history_tool_result, record.wheelTitle, record.selectedOption),
                    Snackbar.LENGTH_LONG,
                ).show()
            }
        } else {
            binding?.root?.let { Snackbar.make(it, R.string.history_wheel_deleted, Snackbar.LENGTH_LONG).show() }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentHistoryBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.clearHistory.setOnClickListener { confirmClear() }
        binding.searchInput.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        binding.historyList.layoutManager = LinearLayoutManager(requireContext())
        binding.historyList.adapter = adapter
        launchOnStarted {
            viewModel.state.collect { state ->
                val current = this@HistoryFragment.binding ?: return@collect
                current.loading.isVisible = state.loading
                current.empty.isVisible = !state.loading && state.visible.isEmpty()
                adapter.submitList(state.visible)
            }
        }
        launchOnStarted {
            viewModel.storageFailed.collect {
                Snackbar.make(binding.root, R.string.storage_error_message, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun isToolRecord(title: String): Boolean {
        val tools = setOf(
            getString(R.string.pick_names),
            getString(R.string.pick_number),
            getString(R.string.tool_match),
            getString(R.string.tool_coin),
            getString(R.string.tool_dice),
            getString(R.string.tool_number),
            getString(R.string.tool_yesno),
            getString(R.string.tool_names),
            getString(R.string.tool_teams),
            getString(R.string.tool_finger),
        )
        return title in tools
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
