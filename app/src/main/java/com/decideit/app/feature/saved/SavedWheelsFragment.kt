package com.decideit.app.feature.saved

import android.os.Bundle
import android.text.InputFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.decideit.app.R
import com.decideit.app.core.ui.launchOnStarted
import com.decideit.app.databinding.DialogRenameBinding
import com.decideit.app.databinding.FragmentSavedBinding
import com.decideit.app.domain.model.Wheel
import com.decideit.app.navigation.NavArgs
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SavedWheelsFragment : Fragment() {
    private val viewModel: SavedWheelsViewModel by viewModels()
    private var binding: FragmentSavedBinding? = null
    private val adapter = SavedWheelAdapter(
        onOpen = { wheel ->
            val nav = findNavController()
            nav.getBackStackEntry(R.id.homeFragment).savedStateHandle["selectedWheel"] = wheel.id
            nav.popBackStack(R.id.homeFragment, false)
        },
        onEdit = { wheel -> findNavController().navigate(R.id.editorFragment, NavArgs.of(wheelId = wheel.id)) },
        onFavorite = { wheel -> viewModel.toggleFavorite(wheel) },
        onMore = { wheel, anchor -> showMenu(wheel, anchor) },
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentSavedBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.openSettings.setOnClickListener { findNavController().navigate(R.id.settingsFragment) }
        binding.wheelList.layoutManager = LinearLayoutManager(requireContext())
        binding.wheelList.adapter = adapter
        binding.createWheel.setOnClickListener { findNavController().navigate(R.id.editorFragment) }
        binding.openTemplates.setOnClickListener { findNavController().navigate(R.id.templatesFragment) }
        binding.searchInput.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        binding.filterAll.setOnClickListener { viewModel.setFavoritesOnly(false) }
        binding.filterFavorites.setOnClickListener { viewModel.setFavoritesOnly(true) }
        binding.sortRecent.setOnClickListener { viewModel.setSort(SavedSort.RECENT) }
        binding.sortName.setOnClickListener { viewModel.setSort(SavedSort.NAME) }
        launchOnStarted {
            viewModel.state.collect { state ->
                val current = this@SavedWheelsFragment.binding ?: return@collect
                current.loading.isVisible = state.loading
                val searching = current.searchInput.text.isNotBlank()
                current.emptyTitle.setText(when {
                    searching -> R.string.saved_no_match
                    state.favoritesOnly -> R.string.saved_no_fav
                    else -> R.string.empty_wheels_title
                })
                current.emptyBody.setText(when {
                    searching -> R.string.saved_search_help
                    state.favoritesOnly -> R.string.saved_fav_help
                    else -> R.string.empty_wheels_body
                })
                current.empty.isVisible = !state.loading && state.visible.isEmpty()
                current.filterAll.isChecked = !state.favoritesOnly
                current.filterFavorites.isChecked = state.favoritesOnly
                current.sortRecent.isChecked = state.sort == SavedSort.RECENT
                current.sortName.isChecked = state.sort == SavedSort.NAME
                adapter.submitList(state.visible)
            }
        }
        launchOnStarted {
            viewModel.events.collect { event ->
                val message = when (event) {
                    SavedEvent.StorageFailed -> R.string.storage_error_message
                    SavedEvent.MissingWheel -> R.string.missing_wheel
                }
                binding.root.let { Snackbar.make(it, message, Snackbar.LENGTH_LONG).show() }
            }
        }
    }

    private fun showMenu(wheel: Wheel, anchor: View) {
        PopupMenu(requireContext(), anchor).apply {
            menuInflater.inflate(R.menu.menu_wheel, menu)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.di_spin_saved -> {
                        findNavController().navigate(R.id.spinFragment, NavArgs.of(wheelId = wheel.id, autoSpin = true))
                        true
                    }
                    R.id.di_edit_saved -> {
                        findNavController().navigate(R.id.editorFragment, NavArgs.of(wheelId = wheel.id))
                        true
                    }
                    R.id.action_rename -> {
                        showRename(wheel)
                        true
                    }
                    R.id.action_duplicate -> {
                        viewModel.duplicate(wheel.id, getString(R.string.wheel_copy_title, wheel.title))
                        true
                    }
                    R.id.action_share -> {
                        shareWheel(wheel)
                        true
                    }
                    R.id.action_delete -> {
                        confirmDelete(wheel)
                        true
                    }
                    else -> false
                }
            }
            show()
        }
    }

    private fun showRename(wheel: Wheel) {
        val dialogBinding = DialogRenameBinding.inflate(layoutInflater)
        dialogBinding.renameInput.setText(wheel.title)
        dialogBinding.renameInput.filters = arrayOf(InputFilter.LengthFilter(viewModel.maxTitleLength))
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.rename_wheel)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.rename_confirm, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val accepted = viewModel.rename(wheel.id, dialogBinding.renameInput.text?.toString().orEmpty())
                if (accepted) {
                    dialog.dismiss()
                } else {
                    dialogBinding.renameLayout.error = getString(R.string.error_title_blank)
                }
            }
        }
        dialog.show()
    }

    private fun shareWheel(wheel: Wheel) {
        val options = wheel.options.joinToString(separator = "\n") { getString(R.string.share_option_line, it.text) }
        val text = getString(R.string.share_wheel_body, wheel.title, options)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, text)
        }
        startActivity(android.content.Intent.createChooser(intent, getString(R.string.share_chooser)))
    }

    private fun confirmDelete(wheel: Wheel) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_wheel_title)
            .setMessage(getString(R.string.delete_wheel_message, wheel.title))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete_confirm) { _, _ -> viewModel.delete(wheel.id) }
            .show()
    }

    override fun onDestroyView() {
        binding?.wheelList?.adapter = null
        binding = null
        super.onDestroyView()
    }
}
