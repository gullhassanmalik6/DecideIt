package com.decideit.app.feature.editor

import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.core.view.isEmpty
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.decideit.app.R
import com.decideit.app.databinding.ItemEditorHeaderBinding
import com.decideit.app.databinding.ItemEditorOptionBinding
import com.decideit.app.feature.wheel.WheelColors

class EditorAdapter(
    private val maxOptionLength: Int,
    private val onTitleChanged: (String) -> Unit,
    private val onOptionChanged: (Long, String) -> Unit,
    private val onRemove: (Long) -> Unit,
    private val onMove: (Long, Int) -> Unit,
    private val onWeight: (Long, Int) -> Unit,
    private val onPaletteChanged: (Int) -> Unit,
) : ListAdapter<EditorRow, RecyclerView.ViewHolder>(Diff) {
    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is EditorRow.Header -> VIEW_HEADER
        is EditorRow.OptionRow -> VIEW_OPTION
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_HEADER) {
            HeaderHolder(ItemEditorHeaderBinding.inflate(inflater, parent, false))
        } else {
            OptionHolder(ItemEditorOptionBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is EditorRow.Header -> (holder as HeaderHolder).bind(row)
            is EditorRow.OptionRow -> (holder as OptionHolder).bind(row)
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is OptionHolder) holder.unbind()
        if (holder is HeaderHolder) holder.unbind()
        super.onViewRecycled(holder)
    }

    private inner class HeaderHolder(
        private val binding: ItemEditorHeaderBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        private var watcher: android.text.TextWatcher? = null

        fun bind(row: EditorRow.Header) {
            binding.wheelPreview.setSlices(row.previewLabels, row.previewColors, row.paletteIndex, row.previewWeights)
            bindPalettes(row.paletteIndex)
            binding.wheelPreview.importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
            binding.titleInput.filters = arrayOf(android.text.InputFilter.LengthFilter(row.maxTitleLength))
            watcher?.let { binding.titleInput.removeTextChangedListener(it) }
            setTextIfChanged(binding.titleInput, row.title)
            watcher = binding.titleInput.doAfterTextChanged { editable ->
                onTitleChanged(editable?.toString().orEmpty())
            }
            val titleError = row.titleError
            binding.titleLayout.error = titleError
            binding.duplicateWarning.text = row.duplicateWarning.orEmpty()
            binding.duplicateWarning.visibility = if (row.duplicateWarning.isNullOrBlank()) {
                android.view.View.GONE
            } else {
                android.view.View.VISIBLE
            }
            binding.optionsError.text = row.optionsError.orEmpty()
            binding.optionsError.visibility = if (row.optionsError.isNullOrBlank()) {
                android.view.View.GONE
            } else {
                android.view.View.VISIBLE
            }
        }

        fun unbind() {
            watcher?.let { binding.titleInput.removeTextChangedListener(it) }
            watcher = null
            binding.paletteGroup.setOnCheckedStateChangeListener(null)
        }

        private fun bindPalettes(selected: Int) {
            val group = binding.paletteGroup
            group.setOnCheckedStateChangeListener(null)
            if (group.isEmpty()) {
                WheelColors.palettes.forEachIndexed { index, palette ->
                    val chip = com.google.android.material.chip.Chip(group.context).apply {
                        id = android.view.View.generateViewId()
                        text = group.context.getString(palette.nameRes)
                        isCheckable = true
                        isCheckedIconVisible = true
                        tag = index
                        minHeight = group.resources.getDimensionPixelSize(R.dimen.min_touch_target)
                    }
                    group.addView(chip)
                }
            }
            for (index in 0 until group.childCount) {
                val chip = group.getChildAt(index) as com.google.android.material.chip.Chip
                chip.isChecked = chip.tag == selected
            }
            group.setOnCheckedStateChangeListener { chipGroup, checkedIds ->
                val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
                val chip = chipGroup.findViewById<com.google.android.material.chip.Chip>(checkedId)
                val palette = chip?.tag as? Int ?: return@setOnCheckedStateChangeListener
                onPaletteChanged(palette)
            }
        }
    }

    private inner class OptionHolder(
        private val binding: ItemEditorOptionBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        private var watcher: android.text.TextWatcher? = null

        fun bind(row: EditorRow.OptionRow) {
            val option = row.option
            binding.optionInput.filters = arrayOf(android.text.InputFilter.LengthFilter(maxOptionLength))
            binding.optionInput.hint = binding.root.context.getString(R.string.option_hint_numbered, row.index + 1)
            watcher?.let { binding.optionInput.removeTextChangedListener(it) }
            setTextIfChanged(binding.optionInput, option.text)
            watcher = binding.optionInput.doAfterTextChanged { editable ->
                onOptionChanged(option.key, editable?.toString().orEmpty())
            }
            binding.optionInput.imeOptions = if (row.index == row.count - 1) {
                EditorInfo.IME_ACTION_DONE
            } else {
                EditorInfo.IME_ACTION_NEXT
            }
            binding.moveUp.isEnabled = row.index > 0
            binding.moveDown.isEnabled = row.index < row.count - 1
            binding.weightValue.text = java.text.NumberFormat.getIntegerInstance().format(option.weight)
            binding.chance.text = if (option.text.isBlank() || row.totalWeight == 0) "" else {
                java.text.NumberFormat.getPercentInstance().apply {
                    maximumFractionDigits = 2
                }.format(option.weight.toDouble() / row.totalWeight)
            }
            binding.weightDown.setOnClickListener { onWeight(option.key, -1) }
            binding.weightUp.setOnClickListener { onWeight(option.key, 1) }
            binding.moveUp.setOnClickListener { onMove(option.key, -1) }
            binding.moveDown.setOnClickListener { onMove(option.key, 1) }
            binding.removeOption.setOnClickListener { onRemove(option.key) }
        }

        fun unbind() {
            watcher?.let { binding.optionInput.removeTextChangedListener(it) }
            watcher = null
        }
    }

    private fun setTextIfChanged(field: EditText, value: String) {
        if (field.text.toString() != value) {
            field.setText(value)
            field.setSelection(value.length)
        }
    }

    private object Diff : DiffUtil.ItemCallback<EditorRow>() {
        override fun areItemsTheSame(oldItem: EditorRow, newItem: EditorRow): Boolean = when {
            oldItem is EditorRow.Header && newItem is EditorRow.Header -> true
            oldItem is EditorRow.OptionRow && newItem is EditorRow.OptionRow -> oldItem.option.key == newItem.option.key
            else -> false
        }

        override fun areContentsTheSame(oldItem: EditorRow, newItem: EditorRow): Boolean = oldItem == newItem
    }

    companion object {
        private const val VIEW_HEADER = 0
        private const val VIEW_OPTION = 1
    }
}

sealed interface EditorRow {
    data class Header(
        val title: String,
        val maxTitleLength: Int,
        val paletteIndex: Int,
        val previewLabels: List<String>,
        val previewColors: List<Int>,
        val previewWeights: List<Int>,
        val titleError: String?,
        val optionsError: String?,
        val duplicateWarning: String?,
    ) : EditorRow

    data class OptionRow(
        val option: EditableOption,
        val index: Int,
        val count: Int,
        val totalWeight: Int,
    ) : EditorRow
}
