package com.decideit.app.feature.tools

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.decideit.app.R
import com.decideit.app.databinding.FragmentPickerBinding
import com.decideit.app.domain.random.ToolRandom
import com.decideit.app.domain.repository.HistoryRepository
import com.decideit.app.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PickerFragment : Fragment(R.layout.fragment_picker) {
    @Inject lateinit var random: ToolRandom
    @Inject lateinit var preferences: PreferencesRepository
    @Inject lateinit var history: HistoryRepository

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ui = FragmentPickerBinding.bind(view)
        val numbers = arguments?.getBoolean("numbers") == true
        val title = getString(if (numbers) R.string.pick_number else R.string.pick_names)
        ui.toolbar.title = title
        ui.pickerArt.text = if (numbers) "🔢" else "👥"
        ui.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        ui.result.setFreezesText(true)
        ui.names.isVisible = !numbers
        ui.pickerHelp.setText(if (numbers) R.string.range_help else R.string.name_help)
        ui.lowLabel.isVisible = numbers
        ui.highLabel.isVisible = numbers
        ui.low.isVisible = numbers
        ui.high.isVisible = numbers
        ui.pick.setOnClickListener {
            val value = if (numbers) {
                val low = ui.low.text.toString().toIntOrNull()
                val high = ui.high.text.toString().toIntOrNull()
                if (low == null || high == null || low > high || high.toLong() - low >= Int.MAX_VALUE) {
                    ui.high.error = getString(R.string.number_invalid)
                    return@setOnClickListener
                }
                random.number(low, high).toString()
            } else {
                val entries = ui.names.text.toString().lines().map { it.trim() }.filter { it.isNotBlank() }
                if (entries.size < 2 || entries.distinctBy { it.lowercase() }.size != entries.size) {
                    ui.names.error = getString(R.string.picker_invalid)
                    return@setOnClickListener
                }
                entries[random.pickIndex(entries.size)]
            }
            ui.result.text = value
            viewLifecycleOwner.lifecycleScope.launch {
                if (preferences.preferences.first().saveHistory) saveResult(history, title, value)
            }
        }
    }
}
