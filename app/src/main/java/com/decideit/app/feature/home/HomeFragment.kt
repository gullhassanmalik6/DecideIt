package com.decideit.app.feature.home

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.decideit.app.R
import com.decideit.app.core.ui.applySquareWheelSize
import com.decideit.app.core.ui.launchOnStarted
import com.decideit.app.databinding.FragmentHomeBinding
import com.decideit.app.databinding.ItemToolShortcutBinding
import com.decideit.app.navigation.NavArgs
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeFragment : Fragment() {
    private val viewModel: HomeViewModel by viewModels()
    private var binding: FragmentHomeBinding? = null
    @javax.inject.Inject lateinit var preferences: com.decideit.app.domain.repository.PreferencesRepository

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentHomeBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.openSettings.setOnClickListener { findNavController().navigate(R.id.settingsFragment) }
        val entry = findNavController().getBackStackEntry(R.id.homeFragment)
        entry.savedStateHandle.getLiveData<Long>("selectedWheel").observe(viewLifecycleOwner) {
            viewModel.selectWheel(it)
        }
        binding.heroWheel.applySquareWheelSize()
        binding.heroTitle.setOnClickListener { findNavController().navigate(R.id.savedFragment) }
        binding.editOptions.setOnClickListener {
            val state = viewModel.state.value
            val args = state.quickSpinWheel?.let { NavArgs.of(wheelId = it.id) }
                ?: NavArgs.of(templateKey = state.templates.firstOrNull()?.key.orEmpty())
            findNavController().navigate(R.id.editorFragment, args)
        }
        launchOnStarted {
            preferences.preferences.collect { prefs ->
                binding.soundToggle.text = if (prefs.soundEnabled) "🔊" else "🔇"
                binding.soundToggle.isSelected = prefs.soundEnabled
                binding.soundToggle.setOnClickListener {
                    viewLifecycleOwner.lifecycleScope.launch { preferences.setSoundEnabled(!prefs.soundEnabled) }
                }
            }
        }
        binding.seeAllTools.setOnClickListener { findNavController().navigate(R.id.toolsFragment) }
        bindShortcut(binding.toolCoin, "🪙", 0xFFFFF1D2.toInt(), R.string.tool_coin, R.id.coinFragment)
        bindShortcut(binding.toolDice, "🎲", 0xFFEDE5FF.toInt(), R.string.di_dice, R.id.diceFragment)
        bindShortcut(binding.toolNames, "👥", 0xFFE2EFFF.toInt(), R.string.di_names, R.id.namePicker)
        bindShortcut(binding.toolYes, "✅", 0xFFDCFAEE.toInt(), R.string.di_yes, R.id.yesNoFragment)
        binding.heroWheelFrame.setOnClickListener { spinHero() }
        binding.browseReady.setOnClickListener { findNavController().navigate(R.id.templatesFragment) }
        binding.quickSpin.setOnClickListener { spinHero() }
        launchOnStarted {
            viewModel.state.collect { state ->
                val current = this@HomeFragment.binding ?: return@collect
                current.loading.isVisible = state.loading
                current.storageError.isVisible = state.storageError
                val hero = state.hero
                current.heroTitle.text = getString(R.string.di_choose, hero.title)
                current.editOptions.text = getString(R.string.di_edit, hero.options.size)
                current.heroWheel.rotation = -180f * (hero.weights.firstOrNull() ?: 1) / hero.weights.sum().coerceAtLeast(1)
                current.heroWheel.setSlices(hero.options, hero.colors, hero.paletteIndex, hero.weights)
                current.heroWheelFrame.contentDescription = getString(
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

    private fun bindShortcut(include: ItemToolShortcutBinding, icon: String, tint: Int, label: Int, destination: Int) {
        include.toolIcon.text = icon
        include.toolIcon.background = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = 17 * resources.displayMetrics.density
            setColor(tint)
        }
        include.toolLabel.setText(label)
        include.root.contentDescription = getString(R.string.cd_open_tool, getString(label))
        include.root.setOnClickListener { findNavController().navigate(destination) }
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }
}
