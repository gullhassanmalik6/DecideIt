package com.decideit.app.feature.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.decideit.app.R
import com.decideit.app.core.ui.applySquareWheelSize
import com.decideit.app.databinding.FragmentOnboardingBinding
import com.decideit.app.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class OnboardingFragment : Fragment() {
    @Inject lateinit var preferences: PreferencesRepository
    private var binding: FragmentOnboardingBinding? = null
    private var page = 0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentOnboardingBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.demoWheel.setSlices(
            listOf("Pizza", "Sushi", "Tacos", "Pasta"),
            listOf(0, 1, 2, 3),
        )
        binding.demoWheel.applySquareWheelSize()
        binding.demoWheel.setOnClickListener {
            binding.demoWheel.animate().rotationBy(360f).setDuration(900L).start()
        }
        binding.nextButton.setOnClickListener {
            if (page < LAST_PAGE) {
                showPage(page + 1)
            } else {
                finishOnboarding()
            }
        }
        binding.skipButton.setOnClickListener { finishOnboarding() }
        showPage(savedInstanceState?.getInt("page") ?: page)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("page", page)
    }

    private fun showPage(index: Int) {
        val binding = binding ?: return
        page = index
        binding.page1.isVisible = index == 0
        binding.page2.isVisible = index == 1
        binding.page3.isVisible = index == 2
        binding.dot1.alpha = if (index == 0) 1f else 0.3f
        binding.dot2.alpha = if (index == 1) 1f else 0.3f
        binding.dot3.alpha = if (index == 2) 1f else 0.3f
        binding.nextButton.setText(
            if (index == LAST_PAGE) R.string.onboarding_start else R.string.onboarding_next,
        )
        binding.skipButton.isVisible = index != LAST_PAGE
    }

    private fun finishOnboarding() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                preferences.setOnboardingComplete(true)
            } catch (_: java.io.IOException) {
                android.widget.Toast.makeText(requireContext(), R.string.storage_error_message, android.widget.Toast.LENGTH_LONG).show()
            }
            findNavController().popBackStack(R.id.homeFragment, false)
        }
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }

    private companion object {
        const val LAST_PAGE = 2
    }
}
