package com.decideit.app.feature.templates

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.decideit.app.R
import com.decideit.app.databinding.ItemTemplateBinding
import com.decideit.app.domain.model.WheelTemplate

class TemplateAdapter(
    private val onCustomize: (WheelTemplate) -> Unit,
    private val onSpin: (WheelTemplate) -> Unit,
) : ListAdapter<WheelTemplate, TemplateAdapter.Holder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemTemplateBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemTemplateBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(template: WheelTemplate) {
            binding.templateTitle.text = template.title
            binding.templatePreview.text = template.options.joinToString(separator = " · ")
            binding.wheelPreview.setSlices(template.options, template.options.indices.toList())
            binding.customize.contentDescription = binding.root.context.getString(
                R.string.cd_customize_template,
                template.title,
            )
            binding.customize.setOnClickListener { onCustomize(template) }
            binding.spinTemplate.contentDescription = binding.root.context.getString(
                R.string.cd_spin_template,
                template.title,
            )
            binding.spinTemplate.setOnClickListener { onSpin(template) }
            binding.root.setOnClickListener { onSpin(template) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<WheelTemplate>() {
        override fun areItemsTheSame(oldItem: WheelTemplate, newItem: WheelTemplate): Boolean = oldItem.key == newItem.key
        override fun areContentsTheSame(oldItem: WheelTemplate, newItem: WheelTemplate): Boolean = oldItem == newItem
    }
}
