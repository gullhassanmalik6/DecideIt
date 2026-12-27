package com.decideit.app.feature.tools

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.decideit.app.R
import com.decideit.app.databinding.FragmentToolsBinding
import com.decideit.app.databinding.ItemToolBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ToolsFragment : Fragment() {
    private var binding: FragmentToolsBinding? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentToolsBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        val tools = listOf(
            ToolItem(R.string.tool_coin, R.drawable.ic_tool_coin, R.id.coinFragment),
            ToolItem(R.string.tool_dice, R.drawable.ic_tool_dice, R.id.diceFragment),
            ToolItem(R.string.pick_names, R.drawable.ic_tool_teams, R.id.namePicker),
            ToolItem(R.string.pick_number, R.drawable.ic_tool_number, R.id.randomNumber),
            ToolItem(R.string.tool_number, R.drawable.ic_tool_number, R.id.numberFragment),
            ToolItem(R.string.tool_yesno, R.drawable.ic_tool_yesno, R.id.yesNoFragment),
            ToolItem(R.string.tool_names, R.drawable.ic_tool_bunny, R.id.namesFragment),
            ToolItem(R.string.tool_teams, R.drawable.ic_tool_teams, R.id.teamsFragment),
            ToolItem(R.string.tool_finger, R.drawable.ic_tool_finger, R.id.fingerFragment),
        )
        binding.toolList.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.toolList.adapter = ToolAdapter(tools) { item ->
            findNavController().navigate(item.destination)
        }
    }

    override fun onDestroyView() {
        binding?.toolList?.adapter = null
        binding = null
        super.onDestroyView()
    }

    private data class ToolItem(val title: Int, val icon: Int, val destination: Int)

    private class ToolAdapter(
        private val items: List<ToolItem>,
        private val onOpen: (ToolItem) -> Unit,
    ) : RecyclerView.Adapter<ToolAdapter.Holder>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            return Holder(ItemToolBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

        inner class Holder(private val binding: ItemToolBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(item: ToolItem) {
                binding.toolTitle.setText(item.title)
                binding.toolIcon.setImageResource(item.icon)
                binding.root.contentDescription = binding.root.context.getString(
                    R.string.cd_open_tool,
                    binding.root.context.getString(item.title),
                )
                binding.root.setOnClickListener { onOpen(item) }
            }
        }
    }
}
