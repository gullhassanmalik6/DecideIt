package com.decideit.app.feature.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.decideit.app.R
import com.decideit.app.core.ui.applySquareWheelSize
import com.decideit.app.core.ui.launchOnStarted
import com.decideit.app.core.ui.templateSpanCount
import com.decideit.app.databinding.FragmentHomeBinding
import com.decideit.app.databinding.ItemToolShortcutBinding
import com.decideit.app.feature.templates.TemplateAdapter
import com.decideit.app.navigation.NavArgs
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeFragment : Fragment() {
    private val viewModel: HomeViewModel by viewModels()
    private var binding: FragmentHomeBinding? = null
    private val recentAdapter = RecentWheelAdapter { wheel ->
        findNavController().navigate(R.id.spinFragment, NavArgs.of(wheelId = wheel.id))
    }
    private val templateAdapter = TemplateAdapter(
        onCustomize = { template ->
            findNavController().navigate(R.id.editorFragment, NavArgs.of(templateKey = template.key))
        },
        onSpin = { template ->
            findNavController().navigate(R.id.spinFragment, NavArgs.of(templateKey = template.key, autoSpin = true))
        },
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentHomeBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.openSettings.setOnClickListener { findNavController().navigate(R.id.settingsFragment) }
        binding.recentList.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.recentList.adapter = recentAdapter
        binding.templateList.layoutManager = GridLayoutManager(requireContext(), binding.root.templateSpanCount())
        binding.templateList.adapter = templateAdapter
        binding.heroWheel.applySquareWheelSize()
        binding.createWheel.setOnClickListener { findNavController().navigate(R.id.editorFragment) }
        binding.seeAllSaved.setOnClickListener { findNavController().navigate(R.id.savedFragment) }
        binding.seeAllTemplates.setOnClickListener { findNavController().navigate(R.id.templatesFragment) }
        binding.seeAllTools.setOnClickListener { findNavController().navigate(R.id.toolsFragment) }
        bindShortcut(binding.toolCoin, R.drawable.ic_tool_coin, R.string.tool_coin, R.id.coinFragment)
        bindShortcut(binding.toolDice, R.drawable.ic_tool_dice, R.string.tool_dice, R.id.diceFragment)
        bindShortcut(binding.toolFinger, R.drawable.ic_tool_finger, R.string.tool_finger, R.id.fingerFragment)
        binding.heroWheelFrame.setOnClickListener { spinHero() }
        binding.quickSpin.setOnClickListener { spinHero() }
        launchOnStarted {
            viewModel.state.collect { state ->
                val current = this@HomeFragment.binding ?: return@collect
                current.loading.isVisible = state.loading
                recentAdapter.submitList(state.recent)
                templateAdapter.submitList(state.templates.take(4))
                current.savedEmpty.isVisible = !state.loading && state.recent.isEmpty()
                current.recentList.isVisible = state.recent.isNotEmpty()
                current.storageError.isVisible = state.storageError
                val hero = state.hero
                current.heroTitle.text = hero.title
                current.heroWheel.setSlices(hero.options, hero.colors, hero.paletteIndex, hero.weights)
                current.heroWheel.contentDescription = getString(
                    R.string.wheel_content_description,
                    hero.title,
                    hero.options.joinToString(),
                )
            }
        }
    }

    private fun spinHero() {
        val state = viewModel.state.value
        val recent = state.quickSpinWheel
        if (recent != null) {
            findNavController().navigate(R.id.spinFragment, NavArgs.of(wheelId = recent.id, autoSpin = true))
        } else {
            val template = state.templates.firstOrNull() ?: return
            findNavController().navigate(R.id.spinFragment, NavArgs.of(templateKey = template.key, autoSpin = true))
        }
    }

    private fun bindShortcut(include: ItemToolShortcutBinding, icon: Int, label: Int, destination: Int) {
        include.toolIcon.setImageResource(icon)
        include.toolLabel.setText(label)
        include.root.contentDescription = getString(R.string.cd_open_tool, getString(label))
        include.root.setOnClickListener { findNavController().navigate(destination) }
    }

    override fun onDestroyView() {
        binding?.recentList?.adapter = null
        binding?.templateList?.adapter = null
        binding = null
        super.onDestroyView()
    }
}
