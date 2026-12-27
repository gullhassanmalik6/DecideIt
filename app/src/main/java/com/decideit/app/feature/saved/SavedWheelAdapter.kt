package com.decideit.app.feature.saved

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.decideit.app.R
import com.decideit.app.databinding.ItemSavedWheelBinding
import com.decideit.app.domain.model.Wheel

class SavedWheelAdapter(
    private val onSpin: (Wheel) -> Unit,
    private val onEdit: (Wheel) -> Unit,
    private val onFavorite: (Wheel) -> Unit,
    private val onMore: (Wheel, android.view.View) -> Unit,
) : ListAdapter<Wheel, SavedWheelAdapter.Holder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemSavedWheelBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemSavedWheelBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(wheel: Wheel) {
            binding.wheelTitle.text = wheel.title
            binding.optionCount.text = binding.root.resources.getQuantityString(
                R.plurals.option_count,
                wheel.options.size,
                wheel.options.size,
            )
            binding.wheelPreview.setSlices(
                wheel.options.map { it.text },
                wheel.options.map { it.colorIndex },
                wheel.paletteIndex,
                wheel.options.map { it.weight },
            )
            binding.moreActions.contentDescription = binding.root.context.getString(R.string.cd_more_actions, wheel.title)
            binding.favoriteWheel.contentDescription = binding.root.context.getString(R.string.cd_favorite, wheel.title)
            binding.favoriteWheel.setColorFilter(if (wheel.isFavorite) 0xFFFFAD00.toInt() else 0xFF9692AE.toInt())
            binding.favoriteWheel.isSelected = wheel.isFavorite
            binding.root.setOnLongClickListener { onEdit(wheel); true }
            binding.favoriteWheel.setOnClickListener { onFavorite(wheel) }
            binding.moreActions.setOnClickListener { onMore(wheel, it) }
            binding.root.setOnClickListener { onSpin(wheel) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Wheel>() {
        override fun areItemsTheSame(oldItem: Wheel, newItem: Wheel): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Wheel, newItem: Wheel): Boolean = oldItem == newItem
    }
}
