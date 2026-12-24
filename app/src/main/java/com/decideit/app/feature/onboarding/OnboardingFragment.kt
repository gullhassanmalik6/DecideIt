package com.decideit.app.feature.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
        binding.startButton.setOnClickListener { finishOnboarding() }
        binding.skipButton.setOnClickListener { finishOnboarding() }
        binding.demoWheel.setOnClickListener {
            binding.demoWheel.animate().rotationBy(360f).setDuration(900L).start()
        }
    }

    private fun finishOnboarding() {
        viewLifecycleOwner.lifecycleScope.launch {
            preferences.setOnboardingComplete(true)
            findNavController().popBackStack(R.id.homeFragment, false)
        }
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }
}
