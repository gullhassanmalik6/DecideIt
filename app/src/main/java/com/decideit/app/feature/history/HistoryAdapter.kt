package com.decideit.app.feature.history

import android.text.format.DateUtils
import androidx.core.view.isVisible
import com.decideit.app.R
import com.decideit.app.core.ui.resultIcon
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
    override fun onCurrentListChanged(previousList: List<SpinRecord>, currentList: List<SpinRecord>) {
        super.onCurrentListChanged(previousList, currentList)
        // The first row of a date can change when a result is added or deleted.
        if (currentList.isNotEmpty()) notifyItemRangeChanged(0, currentList.size, "date")
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(record: SpinRecord) {
            binding.historyTitle.text = record.wheelTitle
            binding.historyResult.text = record.selectedOption
            val context = binding.root.context
            val date = android.text.format.DateFormat.getMediumDateFormat(context)
            val day = date.format(java.util.Date(record.spunAt))
            val previous = currentList.getOrNull(bindingAdapterPosition - 1)
            binding.day.isVisible = previous == null || day != date.format(java.util.Date(previous.spunAt))
            val yesterday = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DATE, -1) }
            binding.day.text = when {
                DateUtils.isToday(record.spunAt) -> context.getString(R.string.di_today)
                date.format(yesterday.time) == day -> context.getString(R.string.di_yesterday)
                else -> day
            }
            binding.art.text = resultIcon(record.selectedOption, record.wheelTitle)
            binding.historyTime.text = android.text.format.DateFormat.getTimeFormat(context)
                .format(java.util.Date(record.spunAt))
            binding.root.setOnClickListener { onOpen(record) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<SpinRecord>() {
        override fun areItemsTheSame(oldItem: SpinRecord, newItem: SpinRecord): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: SpinRecord, newItem: SpinRecord): Boolean = oldItem == newItem
    }
}
