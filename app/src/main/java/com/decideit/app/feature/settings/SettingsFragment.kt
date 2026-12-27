package com.decideit.app.feature.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.decideit.app.R
import com.decideit.app.core.ui.launchOnStarted
import com.decideit.app.core.ui.toNightMode
import com.decideit.app.databinding.FragmentSettingsBinding
import com.decideit.app.domain.model.ThemeMode
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import androidx.appcompat.app.AppCompatDelegate

@AndroidEntryPoint
class SettingsFragment : Fragment() {
    private val viewModel: SettingsViewModel by viewModels()
    private var binding: FragmentSettingsBinding? = null
    private var rendering = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentSettingsBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        val host = requireActivity() as com.decideit.app.MainActivity
        binding.versionInfo.text = getString(R.string.version_info, com.decideit.app.BuildConfig.VERSION_NAME)
        binding.forgetNames.setOnClickListener { viewModel.forgetNames() }
        binding.privacyPolicy.setOnClickListener {
            val policy = resources.openRawResource(R.raw.privacy_policy).bufferedReader().use { it.readText() }
            MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.privacy_policy)
                .setMessage(policy).setPositiveButton(android.R.string.ok, null).show()
        }
        binding.privacyChoices.setOnClickListener { host.showPrivacyChoices() }
        launchOnStarted {
            host.privacyRequired.collect { binding.privacyChoices.visibility = if (it) View.VISIBLE else View.GONE }
        }
        launchOnStarted {
            viewModel.messages.collect { Snackbar.make(binding.root, it, Snackbar.LENGTH_LONG).show() }
        }
        binding.soundSwitch.setOnCheckedChangeListener { _, checked ->
            if (!rendering) viewModel.setSound(checked)
        }
        binding.hapticsSwitch.setOnCheckedChangeListener { _, checked ->
            if (!rendering) viewModel.setHaptics(checked)
        }
        binding.motionSwitch.setOnCheckedChangeListener { _, checked ->
            if (!rendering) viewModel.setReduceMotion(checked)
        }
        binding.historySwitch.setOnCheckedChangeListener { _, checked ->
            if (!rendering) viewModel.setSaveHistory(checked)
        }
        binding.themeGroup.setOnCheckedChangeListener { _, checkedId ->
            if (rendering) return@setOnCheckedChangeListener
            val mode = when (checkedId) {
                R.id.theme_light -> ThemeMode.LIGHT
                R.id.theme_dark -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }
            viewModel.setTheme(mode)
            AppCompatDelegate.setDefaultNightMode(mode.toNightMode())
        }
        binding.clearHistory.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.clear_history)
                .setMessage(R.string.clear_history_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.clear_confirm) { _, _ -> viewModel.clearHistory() }
                .show()
        }
        launchOnStarted {
            viewModel.preferencesState.collect { prefs ->
                val current = this@SettingsFragment.binding ?: return@collect
                rendering = true
                current.soundSwitch.isChecked = prefs.soundEnabled
                current.hapticsSwitch.isChecked = prefs.hapticsEnabled
                current.motionSwitch.isChecked = prefs.reduceMotion
                current.historySwitch.isChecked = prefs.saveHistory
                val themeId = when (prefs.themeMode) {
                    ThemeMode.LIGHT -> R.id.theme_light
                    ThemeMode.DARK -> R.id.theme_dark
                    ThemeMode.SYSTEM -> R.id.theme_system
                }
                if (current.themeGroup.checkedRadioButtonId != themeId) {
                    current.themeGroup.check(themeId)
                }
                rendering = false
            }
        }
        launchOnStarted {
            viewModel.historyCleared.collect { succeeded ->
                val message = if (succeeded) R.string.history_cleared else R.string.storage_error_message
                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }
}
