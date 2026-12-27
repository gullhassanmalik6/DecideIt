package com.decideit.app.feature.editor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.decideit.app.R
import com.decideit.app.core.ui.launchOnStarted
import com.decideit.app.databinding.FragmentEditorBinding
import com.decideit.app.domain.rules.OptionsProblem
import com.decideit.app.domain.rules.TitleProblem
import com.decideit.app.navigation.NavArgs
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class EditorFragment : Fragment() {
    private val viewModel: EditorViewModel by viewModels()
    private var binding: FragmentEditorBinding? = null
    private val adapter by lazy {
        EditorAdapter(
            maxOptionLength = viewModel.maxOptionLength,
            onTitleChanged = viewModel::onTitleChanged,
            onOptionChanged = viewModel::onOptionChanged,
            onRemove = viewModel::removeOption,
            onMove = viewModel::move,
            onWeight = viewModel::onWeightChanged,
            onPaletteChanged = viewModel::onPaletteChanged,
        )
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentEditorBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { close() }
        binding.optionsList.layoutManager = LinearLayoutManager(requireContext())
        binding.optionsList.adapter = adapter
        binding.addOption.setOnClickListener { viewModel.addOption() }
        binding.bulkAdd.setOnClickListener { showBulkAdd() }
        binding.cancelEdit.setOnClickListener { close() }
        binding.saveWheel.setOnClickListener { viewModel.save(openSpin = false) }
        binding.spinWheel.setOnClickListener { viewModel.save(openSpin = true) }
        binding.goHome.setOnClickListener { findNavController().popBackStack(R.id.homeFragment, false) }
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = close()
            },
        )
        launchOnStarted {
            viewModel.state.collect { state -> render(state) }
        }
        launchOnStarted {
            viewModel.events.collect { event ->
                when (event) {
                    is EditorEvent.OpenSpin -> findNavController().navigate(
                        R.id.spinFragment,
                        NavArgs.of(wheelId = event.wheelId, autoSpin = true),
                    )
                    EditorEvent.Saved -> snackbar(R.string.wheel_saved)
                    EditorEvent.StorageFailed -> snackbar(R.string.storage_error_message)
                    EditorEvent.MissingWheel -> snackbar(R.string.missing_wheel)
                }
            }
        }
    }

    private fun render(state: EditorUiState) {
        val binding = binding ?: return
        binding.loading.isVisible = state.loading
        binding.missingGroup.isVisible = state.missing
        binding.editorContent.isVisible = !state.loading && !state.missing
        binding.toolbar.title = getString(if (state.isNew) R.string.new_wheel else R.string.edit_wheel)
        binding.addOption.isEnabled = state.canAdd && !state.saving
        binding.saveWheel.isEnabled = !state.saving
        binding.spinWheel.isEnabled = !state.saving
        val preview = previewSlices(state)
        val totalWeight = state.options.filter { it.text.isNotBlank() }.sumOf { it.weight }
        adapter.submitList(
            listOf(
                EditorRow.Header(
                    title = state.title,
                    maxTitleLength = viewModel.maxTitleLength,
                    paletteIndex = state.paletteIndex,
                    previewLabels = preview.first,
                    previewColors = preview.second,
                    previewWeights = preview.third,
                    titleError = if (state.showErrors) titleMessage(state.titleProblem) else null,
                    optionsError = if (state.showErrors) optionsMessage(state.optionsProblem) else null,
                    duplicateWarning = state.duplicateExample?.let { getString(R.string.duplicate_warning, it) },
                ),
            ) + state.options.mapIndexed { index, option ->
                EditorRow.OptionRow(option, index, state.options.size, totalWeight)
            },
        )
    }

    private fun previewSlices(state: EditorUiState): Triple<List<String>, List<Int>, List<Int>> {
        val filled = state.options.filter { it.text.isNotBlank() }
        val source = if (filled.size >= 2) filled else state.options
        return Triple(source.map { it.text }, source.map { it.colorIndex }, source.map { it.weight })
    }

    private fun titleMessage(problem: TitleProblem?): String? = when (problem) {
        TitleProblem.Blank -> getString(R.string.error_title_blank)
        TitleProblem.TooLong -> getString(R.string.error_title_long)
        null -> null
    }

    private fun optionsMessage(problem: OptionsProblem?): String? = when (problem) {
        OptionsProblem.TooFew -> getString(R.string.error_need_options)
        OptionsProblem.TooMany -> getString(R.string.error_too_many_options)
        null -> null
    }

    private fun close() {
        if (viewModel.isDirty()) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.discard_title)
                .setMessage(R.string.discard_message)
                .setNegativeButton(R.string.keep_editing, null)
                .setPositiveButton(R.string.discard_confirm) { _, _ -> findNavController().navigateUp() }
                .show()
        } else {
            findNavController().navigateUp()
        }
    }

    private fun showBulkAdd() {
        val input = android.widget.EditText(requireContext()).apply {
            hint = getString(R.string.bulk_hint)
            minLines = 4
            gravity = android.view.Gravity.TOP
            setPadding(48, 32, 48, 32)
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.bulk_add)
            .setView(input)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.add_option, null)
            .show().also { dialog ->
                dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                    if (viewModel.addBulk(input.text.toString())) dialog.dismiss()
                    else input.error = getString(R.string.import_error)
                }
            }
    }

    private fun snackbar(message: Int) {
        val root = binding?.root ?: return
        Snackbar.make(root, message, Snackbar.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        binding?.optionsList?.adapter = null
        binding = null
        super.onDestroyView()
    }
}
