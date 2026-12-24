package com.decideit.app.feature.history

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.decideit.app.databinding.ItemHistoryBinding
import com.decideit.app.domain.model.SpinRecord

class HistoryAdapter(
    private val onOpen: (SpinRecord) -> Unit,
) : ListAdapter<SpinRecord, HistoryAdapter.Holder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(record: SpinRecord) {
            binding.historyTitle.text = record.wheelTitle
            binding.historyResult.text = record.selectedOption
            binding.historyTime.text = DateUtils.getRelativeTimeSpanString(
                record.spunAt,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
            )
            binding.root.setOnClickListener { onOpen(record) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<SpinRecord>() {
        override fun areItemsTheSame(oldItem: SpinRecord, newItem: SpinRecord): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: SpinRecord, newItem: SpinRecord): Boolean = oldItem == newItem
    }
}
