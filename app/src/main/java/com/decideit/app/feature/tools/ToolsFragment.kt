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
        binding.openSettings.setOnClickListener { findNavController().navigate(R.id.settingsFragment) }
        val tools = listOf(
            ToolItem(R.string.tool_coin, "🪙", R.id.coinFragment, R.string.di_coin_hint, 0xFFFFF1D2.toInt()),
            ToolItem(R.string.tool_dice, "🎲", R.id.diceFragment, R.string.di_dice_hint, 0xFFEDE5FF.toInt()),
            ToolItem(R.string.pick_number, "🔢", R.id.randomNumber, R.string.di_range_hint, 0xFFDFF2FF.toInt()),
            ToolItem(R.string.tool_yesno, "✅", R.id.yesNoFragment, R.string.di_yes_hint, 0xFFDCFAEE.toInt()),
            ToolItem(R.string.pick_names, "👥", R.id.namePicker, R.string.di_people_hint, 0xFFEBE7FF.toInt()),
            ToolItem(R.string.tool_teams, "🚩", R.id.teamsFragment, R.string.di_team_hint, 0xFFFFF0D6.toInt()),
            ToolItem(R.string.tool_finger, "👆", R.id.fingerFragment, R.string.di_touch_hint, 0xFFDCF9F4.toInt()),
            ToolItem(R.string.tool_number, "🎭", R.id.numberFragment, R.string.di_truth_hint, 0xFFFFE2ED.toInt()),
            ToolItem(R.string.tool_names, "🐇", R.id.namesFragment, R.string.di_race_hint, 0xFFE8F7DA.toInt()),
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

    private data class ToolItem(val title: Int, val icon: String, val destination: Int, val hint: Int, val tint: Int)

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
                binding.toolIcon.text = item.icon
                binding.toolHint.setText(item.hint)
                binding.root.background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = 22 * binding.root.resources.displayMetrics.density
                    setColor(item.tint)
                }
                binding.root.setOnClickListener { onOpen(item) }
            }
        }
    }
}
