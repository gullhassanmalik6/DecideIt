package com.decideit.app.feature.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.decideit.app.R
import com.decideit.app.databinding.ItemRecentWheelBinding
import com.decideit.app.domain.model.Wheel

class RecentWheelAdapter(
    private val onSpin: (Wheel) -> Unit,
) : ListAdapter<Wheel, RecentWheelAdapter.Holder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemRecentWheelBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemRecentWheelBinding) : RecyclerView.ViewHolder(binding.root) {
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
            binding.root.contentDescription = binding.root.context.getString(R.string.cd_open_wheel, wheel.title)
            binding.root.setOnClickListener { onSpin(wheel) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Wheel>() {
        override fun areItemsTheSame(oldItem: Wheel, newItem: Wheel): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Wheel, newItem: Wheel): Boolean = oldItem == newItem
    }
}
