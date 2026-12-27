package com.decideit.app.feature.wheel

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.view.HapticFeedbackConstants
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.decideit.app.R
import com.decideit.app.core.ui.GameFx
import com.decideit.app.core.ui.launchOnStarted
import com.decideit.app.databinding.FragmentSpinBinding
import com.decideit.app.domain.spin.SpinPlanner
import com.decideit.app.navigation.NavArgs
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SpinFragment : Fragment() {
    private val viewModel: SpinViewModel by viewModels()
    private var binding: FragmentSpinBinding? = null
    private var animator: ObjectAnimator? = null
    private var tone: ToneGenerator? = null
    private var runningToken = -1L
    private var revealedToken = -1L

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentSpinBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.toolbar.menu.findItem(R.id.action_edit_wheel)?.icon?.setTint(
            com.google.android.material.color.MaterialColors.getColor(binding.toolbar, com.google.android.material.R.attr.colorOnSurface),
        )
        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_edit_wheel) {
                openEditor()
                true
            } else {
                false
            }
        }
        binding.spinButton.setOnClickListener { viewModel.spin(binding.wheel.rotation) }
        binding.wheel.setOnClickListener { viewModel.spin(binding.wheel.rotation) }
        binding.spinAgain.setOnClickListener { viewModel.spin(binding.wheel.rotation) }
        binding.dismissResult.setOnClickListener { viewModel.dismissResult() }
        binding.removeWinner.setOnClickListener { viewModel.removeWinner() }
        binding.resetWheel.setOnClickListener { viewModel.resetWheel() }
        binding.shareResult.setOnClickListener { shareResult() }
        binding.saveWheel.setOnClickListener { viewModel.saveWheel() }
        binding.eliminationSwitch.setOnCheckedChangeListener { _, checked ->
            viewModel.setEliminationMode(checked)
        }
        binding.goHome.setOnClickListener { findNavController().popBackStack(R.id.homeFragment, false) }
        launchOnStarted {
            viewModel.state.collect { state -> render(state) }
        }
        launchOnStarted {
            viewModel.events.collect { event ->
                when (event) {
                    SpinEvent.StorageFailed -> snackbar(R.string.storage_error_message)
                    SpinEvent.NotEnoughOptions -> snackbar(R.string.error_need_options)
                    SpinEvent.WheelSaved -> snackbar(R.string.wheel_saved)
                    is SpinEvent.Celebrate -> celebrate(event)
                }
            }
        }
    }

    private fun render(state: SpinUiState) {
        val binding = binding ?: return
        binding.loading.isVisible = state.phase == SpinPhase.Loading
        binding.missingGroup.isVisible = state.phase == SpinPhase.Missing
        binding.contentGroup.isVisible = state.phase != SpinPhase.Loading && state.phase != SpinPhase.Missing
        binding.toolbar.title = state.title
        binding.wheel.setSlices(state.options, state.colorIndexes, state.paletteIndex, state.weights)
        binding.wheel.contentDescription = getString(
            R.string.wheel_content_description,
            state.title,
            state.options.joinToString(),
        )
        if (binding.eliminationSwitch.isChecked != state.eliminationMode) {
            binding.eliminationSwitch.isChecked = state.eliminationMode
        }
        val showResult = state.phase == SpinPhase.Result && state.winnerIndex != null
        binding.resultPanel.isVisible = showResult
        binding.spinButton.isVisible = !showResult
        binding.eliminationSwitch.isVisible = !showResult
        binding.spinButton.isEnabled = state.phase == SpinPhase.Idle
        binding.wheel.isEnabled = state.phase == SpinPhase.Idle || state.phase == SpinPhase.Result
        binding.saveWheel.isVisible = showResult && state.wheelId == 0L
        binding.saveWheel.isEnabled = !state.saving
        val final = state.options.size == 1
        binding.spinAgain.isVisible = !final
        binding.spinAgain.isEnabled = !state.saving
        binding.wheel.isEnabled = binding.wheel.isEnabled && !final && !state.saving
        binding.dismissResult.isVisible = !final
        binding.dismissResult.isEnabled = !state.saving
        binding.removeWinner.isVisible = showResult && state.eliminationMode && !final
        binding.removeWinner.isEnabled = !state.saving
        binding.removeWinner.setText(if (state.options.size == 2) R.string.final_pair else R.string.remove_winner)
        binding.resetWheel.isEnabled = !state.saving
        binding.resetWheel.isVisible = state.eliminationMode
        if (showResult) {
            binding.resultText.text = if (final) getString(R.string.last_remaining, state.options.first())
                else state.options[state.winnerIndex]
            binding.winnerArt.text = com.decideit.app.core.ui.resultIcon(
                binding.resultText.text.toString(), binding.toolbar.title.toString(),
            )
            revealResult(state)
        }
        if (state.phase != SpinPhase.Spinning) {
            binding.wheel.rotation = state.rotation
        } else if (runningToken != state.spinToken) {
            runningToken = state.spinToken
            if (viewModel.claimAnimation(state.spinToken)) {
                animateTo(state)
            } else {
                binding.wheel.rotation = state.targetRotation
                viewModel.onAnimationFinished()
            }
        }
    }

    private fun revealResult(state: SpinUiState) {
        val panel = binding?.resultPanel ?: return
        if (revealedToken == state.spinToken) return
        revealedToken = state.spinToken
        if (state.reduceMotion || animatorScale() == 0f) {
            panel.alpha = 1f
            panel.scaleX = 1f
            panel.scaleY = 1f
            return
        }
        panel.alpha = 0f
        panel.scaleX = 0.92f
        panel.scaleY = 0.92f
        panel.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(280L)
            .start()
    }

    private fun animateTo(state: SpinUiState) {
        val wheel = binding?.wheel ?: return
        animator?.cancel()
        val reducedBySystem = animatorScale() == 0f
        val duration = if (state.reduceMotion || reducedBySystem) 0L else SpinPlanner.ANIMATION_DURATION_MS
        wheel.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        animator = ObjectAnimator.ofFloat(wheel, View.ROTATION, wheel.rotation, state.targetRotation).apply {
            this.duration = duration
            interpolator = PathInterpolator(0.08f, 0.72f, 0.12f, 1f)
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false

                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    wheel.setLayerType(View.LAYER_TYPE_NONE, null)
                    if (!cancelled) viewModel.onAnimationFinished()
                }
            })
            start()
        }
    }

    private fun celebrate(event: SpinEvent.Celebrate) {
        val binding = binding ?: return
        @Suppress("DEPRECATION")
        binding.resultText.announceForAccessibility(
            getString(R.string.result_announcement, event.option),
        )
        if (event.haptics) {
            val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            binding.spinButton.performHapticFeedback(feedback)
        }
        GameFx.celebrate(binding.resultText)
    }

    private fun animatorScale(): Float = try {
        Settings.Global.getFloat(requireContext().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE)
    } catch (_: Settings.SettingNotFoundException) {
        1f
    }

    private fun openEditor() {
        val state = viewModel.state.value
        findNavController().navigate(
            R.id.editorFragment,
            NavArgs.of(wheelId = state.wheelId, templateKey = state.templateKey),
        )
    }

    private fun shareResult() {
        val state = viewModel.state.value
        val winner = state.winnerIndex?.let { state.options.getOrNull(it) } ?: return
        val text = getString(R.string.share_tool_body, state.title, winner)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, text)
        }
        startActivity(android.content.Intent.createChooser(intent, getString(R.string.share_chooser)))
    }

    private fun snackbar(message: Int) {
        val root = binding?.root ?: return
        Snackbar.make(root, message, Snackbar.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        animator?.cancel()
        animator = null
        runningToken = -1L
        revealedToken = -1L
        tone?.release()
        tone = null
        binding = null
        super.onDestroyView()
    }
}
