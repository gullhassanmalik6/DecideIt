package com.decideit.app.feature.tools

import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.decideit.app.R
import com.decideit.app.core.ui.GameFx
import com.decideit.app.databinding.FragmentCoinBinding
import com.decideit.app.databinding.FragmentDiceBinding
import com.decideit.app.databinding.FragmentFingerBinding
import com.decideit.app.databinding.FragmentNumberBinding
import com.decideit.app.databinding.FragmentTeamsBinding
import com.decideit.app.databinding.FragmentYesNoBinding
import com.decideit.app.domain.random.CoinSide
import com.decideit.app.domain.random.PartyPrompts
import com.decideit.app.domain.random.TeamRoles
import com.decideit.app.domain.random.ToolRandom
import com.decideit.app.domain.repository.HistoryRepository
import com.decideit.app.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal suspend fun Fragment.saveResult(history: HistoryRepository, title: String, result: String) {
    try {
        history.record(null, title, result)
    } catch (_: com.decideit.app.domain.repository.StorageException) {
        view?.let { com.google.android.material.snackbar.Snackbar.make(it, R.string.storage_error_message, 0).show() }
    }
}

internal suspend fun Fragment.rememberNames(preferences: PreferencesRepository, names: String) {
    try {
        preferences.setLastNames(names)
    } catch (_: java.io.IOException) {
        view?.let { com.google.android.material.snackbar.Snackbar.make(it, R.string.storage_error_message, 0).show() }
    }
}

@AndroidEntryPoint
class CoinFragment : Fragment() {
    @Inject lateinit var random: ToolRandom
    @Inject lateinit var history: HistoryRepository
    @Inject lateinit var preferences: PreferencesRepository
    private var binding: FragmentCoinBinding? = null
    private var flipping = false
    private var animator: ValueAnimator? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentCoinBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.flipButton.setOnClickListener { flip() }
        binding.coin.setOnClickListener { flip() }
        binding.resultText.setFreezesText(true)
        binding.coin.heads = savedInstanceState?.getBoolean("heads") ?: true
        binding.resultText.setText(R.string.coin_ready)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("heads", binding?.coin?.heads ?: true)
    }

    private fun flip() {
        val binding = binding ?: return
        if (flipping) return
        flipping = true
        val heads = random.coin() == CoinSide.HEADS
        binding.coin.heads = heads
        viewLifecycleOwner.lifecycleScope.launch {
            val prefs = preferences.preferences.first()
            GameFx.coin()
            if (!prefs.reduceMotion) {
                animator?.cancel()
                animator = ValueAnimator.ofFloat(0f, 1800f).apply {
                    duration = 1100L
                    interpolator = AccelerateDecelerateInterpolator()
                    addUpdateListener { binding.coin.flipAngle = it.animatedValue as Float }
                    start()
                }
                delay(1100)
            }
            binding.coin.flipAngle = 0f
            binding.coin.heads = heads
            val label = getString(if (heads) R.string.coin_heads else R.string.coin_tails)
            binding.resultText.text = label
            binding.resultText.announceForAccessibility(label)
            GameFx.celebrate(binding.resultText)
            if (prefs.hapticsEnabled) {
                binding.flipButton.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            }
            record(getString(R.string.tool_coin), label)
            flipping = false
        }
    }

    private fun record(title: String, result: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            if (preferences.preferences.first().saveHistory) {
                saveResult(history, title, result)
            }
        }
    }

    override fun onDestroyView() {
        animator?.cancel()
        animator = null
        binding = null
        super.onDestroyView()
    }
}

@AndroidEntryPoint
class DiceFragment : Fragment() {
    @Inject lateinit var random: ToolRandom
    @Inject lateinit var history: HistoryRepository
    @Inject lateinit var preferences: PreferencesRepository
    private var binding: FragmentDiceBinding? = null
    private var count = 2
    private var sides = 6
    private var rolling = false
    private var animator: ValueAnimator? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentDiceBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.countDown.setOnClickListener { count = (count - 1).coerceAtLeast(1); renderMeta() }
        binding.countUp.setOnClickListener { count = (count + 1).coerceAtMost(6); renderMeta() }
        binding.sidesDown.setOnClickListener { sides = (sides - 1).coerceAtLeast(2); renderMeta() }
        binding.sidesUp.setOnClickListener { sides = (sides + 1).coerceAtMost(20); renderMeta() }
        binding.rollButton.setOnClickListener { roll() }
        binding.taskInput.doAfterTextChanged { showResult() }
        binding.diceBoard.setOnClickListener { roll() }
        count = savedInstanceState?.getInt("count", count) ?: count
        sides = savedInstanceState?.getInt("sides", sides) ?: sides
        renderMeta()
        lastRoll = savedInstanceState?.getIntArray("faces")
        lastRoll?.let {
            binding.diceBoard.show(it.toList(), sides)
            showResult()
        }
    }

    private fun renderMeta() {
        val binding = binding ?: return
        binding.countValue.text = getString(R.string.count_with_value, getString(R.string.dice_count), count)
        binding.sidesValue.text = getString(R.string.die_value, sides)
        binding.possibleTotal.text = getString(R.string.dice_preview, count, count * sides)
        updateControls(binding)
        if (!rolling) {
            lastRoll = null
            binding.diceTotal.text = ""
            binding.diceTask.isVisible = false
            binding.diceBoard.showIdle(count, sides)
        }
    }

    private fun updateControls(ui: FragmentDiceBinding) {
        ui.countDown.isEnabled = !rolling && count > 1
        ui.countUp.isEnabled = !rolling && count < 6
        ui.sidesDown.isEnabled = !rolling && sides > 2
        ui.sidesUp.isEnabled = !rolling && sides < 20
        ui.rollButton.isEnabled = !rolling
    }

    private fun showResult() {
        val ui = binding ?: return
        val faces = lastRoll ?: return
        val total = faces.sum()
        ui.diceTotal.text = if (faces.size == 1) {
            getString(R.string.count_with_value, getString(R.string.dice_total), total)
        } else {
            getString(R.string.dice_equation, faces.joinToString(" + "), total)
        }
        val task = ui.taskInput.text.toString().trim()
        ui.diceTask.isVisible = task.isNotEmpty()
        ui.diceTask.text = when {
            task.isEmpty() -> ""
            total == 1 -> getString(R.string.dice_once_named, task)
            else -> getString(R.string.dice_task_named, task, total)
        }
    }

    private var lastRoll: IntArray? = null

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("count", count)
        outState.putInt("sides", sides)
        outState.putIntArray("faces", lastRoll)
    }

    private fun roll() {
        val binding = binding ?: return
        if (rolling) return
        rolling = true
        val result = random.dice(count, sides)
        lastRoll = null
        binding.diceTask.isVisible = false
        binding.diceTotal.text = ""
        updateControls(binding)
        viewLifecycleOwner.lifecycleScope.launch {
            val prefs = preferences.preferences.first()
            GameFx.dice()
            var spinning = false
            if (!prefs.reduceMotion) {
                spinning = true
                binding.diceBoard.rolling = true
                animator?.cancel()
                animator = ValueAnimator.ofFloat(0f, 18f).apply {
                    duration = 700L
                    addUpdateListener {
                        if (!spinning) return@addUpdateListener
                        val wobble = it.animatedValue as Float
                        binding.diceBoard.wobble = wobble
                        val flicker = List(count) { random.dice(1, sides).faces.first() }
                        binding.diceBoard.show(flicker, sides)
                    }
                    start()
                }
                delay(700)
                spinning = false
                animator?.cancel()
            }
            binding.diceBoard.rolling = false
            binding.diceBoard.wobble = 0f
            binding.diceBoard.show(result.faces, result.sides)
            lastRoll = result.faces.toIntArray()
            showResult()
            rolling = false
            updateControls(binding)
            binding.diceTotal.announceForAccessibility(binding.diceTotal.text)
            GameFx.celebrate(binding.diceTotal)
            if (preferences.preferences.first().saveHistory) {
                saveResult(history, getString(R.string.tool_dice), result.faces.joinToString() + " = ${result.total}")
            }
        }
    }

    override fun onDestroyView() {
        animator?.cancel()
        animator = null
        rolling = false
        binding = null
        super.onDestroyView()
    }
}

@AndroidEntryPoint
class NumberFragment : Fragment() {
    @Inject lateinit var random: ToolRandom
    @Inject lateinit var history: HistoryRepository
    @Inject lateinit var preferences: PreferencesRepository
    private var binding: FragmentNumberBinding? = null
    private var secret: Int? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentNumberBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.generateButton.setOnClickListener { play() }
        secret = savedInstanceState?.takeIf { it.containsKey("secret") }?.getInt("secret")
        binding.secretLayout.isVisible = secret == null
        binding.minInput.isEnabled = secret == null
        binding.maxInput.isEnabled = secret == null
        binding.generateButton.setText(if (secret == null) R.string.truth_hide else R.string.truth_guess)
        binding.resultText.setFreezesText(true)
        binding.promptText.setFreezesText(true)
        binding.generateButton.setFreezesText(true)
        binding.giftBox.showClosed()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        secret?.let { outState.putInt("secret", it) }
    }

    private fun play() {
        val binding = binding ?: return
        val min = binding.minInput.text?.toString()?.toIntOrNull()
        val max = binding.maxInput.text?.toString()?.toIntOrNull()
        if (min == null || max == null || min > max) {
            binding.errorText.setText(R.string.number_invalid)
            binding.errorText.visibility = View.VISIBLE
            return
        }
        binding.errorText.visibility = View.GONE
        val current = secret
        if (current == null) {
            if (binding.generateButton.text == getString(R.string.truth_again)) {
                resetTruthRound()
                return
            }
            val typed = binding.secretInput.text?.toString()?.toIntOrNull()
            if (typed == null || typed !in min..max) {
                binding.errorText.setText(R.string.invalid_guess)
                binding.errorText.visibility = View.VISIBLE
                return
            }
            binding.errorText.setText(R.string.number_invalid)
            secret = typed
            binding.minInput.isEnabled = false
            binding.maxInput.isEnabled = false
            binding.secretInput.setText("")
            binding.secretLayout.isVisible = false
            binding.giftBox.showClosed()
            binding.resultText.setText(R.string.truth_hidden)
            binding.promptText.text = getString(R.string.truth_range, min, max)
            binding.generateButton.setText(R.string.truth_guess)
            GameFx.bounce(binding.giftBox)
            return
        }
        val guess = binding.guessInput.text?.toString()?.toIntOrNull()
        if (guess == null || guess !in min..max) {
            binding.errorText.setText(R.string.invalid_guess)
            binding.errorText.visibility = View.VISIBLE
            return
        }
        val correct = guess == current
        val prompt = if (correct) {
            PartyPrompts.truths[random.pickIndex(PartyPrompts.truths.size)]
        } else {
            PartyPrompts.dares[random.pickIndex(PartyPrompts.dares.size)]
        }
        val title = getString(if (correct) R.string.truth_win else R.string.dare_lose, current)
        binding.resultText.text = title
        binding.promptText.text = prompt
        if (!correct) {
            viewLifecycleOwner.lifecycleScope.launch {
                val animate = !preferences.preferences.first().reduceMotion
                binding.giftBox.revealWithJump(current, animate)
                GameFx.commiserate(binding.giftBox)
            }
        } else {
            GameFx.celebrate(binding.resultText)
        }
        secret = null
        binding.generateButton.setText(R.string.truth_again)
        viewLifecycleOwner.lifecycleScope.launch {
            if (preferences.preferences.first().saveHistory) {
                saveResult(history, getString(R.string.tool_number), "$title · $prompt")
            }
        }
    }

    private fun resetTruthRound() {
        val binding = binding ?: return
        secret = null
        binding.minInput.isEnabled = true
        binding.maxInput.isEnabled = true
        binding.secretLayout.isVisible = true
        binding.secretInput.setText("")
        binding.guessInput.setText("")
        binding.giftBox.showClosed()
        binding.resultText.setText(R.string.truth_ready)
        binding.promptText.text = ""
        binding.generateButton.setText(R.string.truth_hide)
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }
}

@AndroidEntryPoint
class YesNoFragment : Fragment() {
    @Inject lateinit var random: ToolRandom
    @Inject lateinit var history: HistoryRepository
    @Inject lateinit var preferences: PreferencesRepository
    private var binding: FragmentYesNoBinding? = null
    private var deciding = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentYesNoBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.resultText.setFreezesText(true)
        binding.askedText.setFreezesText(true)
        savedInstanceState?.getString("answer")?.let { binding.magicOrb.label = it }
        binding.decideButton.setOnClickListener { decide() }
        binding.magicOrb.setOnClickListener { decide() }
        binding.questionInput.setOnEditorActionListener { _, _, _ ->
            decide()
            true
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!deciding) outState.putString("answer", binding?.magicOrb?.label)
    }

    private fun decide() {
        val binding = binding ?: return
        if (deciding) return
        val question = binding.questionInput.text?.toString()?.trim().orEmpty()
        binding.questionError.visibility = View.GONE
        binding.questionInput.clearFocus()
        val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(binding.questionInput.windowToken, 0)
        deciding = true
        viewLifecycleOwner.lifecycleScope.launch {
            val prefs = preferences.preferences.first()
            if (!prefs.reduceMotion) {
                repeat(8) { tick ->
                    binding.magicOrb.glow = (tick % 2).toFloat()
                    binding.magicOrb.label = if (tick % 2 == 0) "?" else "!"
                    binding.magicOrb.rotation = if (tick % 2 == 0) -8f else 8f
                    delay(70)
                }
                binding.magicOrb.rotation = 0f
            }
            val yes = random.yesNo()
            val lines = if (yes) PartyPrompts.yesLines else PartyPrompts.noLines
            val label = lines[random.pickIndex(lines.size)]
            binding.magicOrb.label = getString(if (yes) R.string.yes_label else R.string.no_label)
            binding.magicOrb.glow = 1f
            binding.askedText.text = if (question.isBlank()) "" else getString(R.string.yesno_asked, question)
            binding.resultText.text = label
            GameFx.celebrate(binding.magicOrb)
            if (prefs.saveHistory) {
                saveResult(history, getString(R.string.tool_yesno), if (question.isBlank()) label else "$question · $label")
            }
            deciding = false
        }
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }
}

@AndroidEntryPoint
class TeamsFragment : Fragment() {
    @Inject lateinit var random: ToolRandom
    @Inject lateinit var history: HistoryRepository
    @Inject lateinit var preferences: PreferencesRepository
    private var binding: FragmentTeamsBinding? = null
    private var teamCount = 2
    private var teams: List<List<String>> = emptyList()
    private var starterIndex: Int? = null
    private var sharerIndex: Int? = null
    private var timerJob: kotlinx.coroutines.Job? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentTeamsBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        teamCount = savedInstanceState?.getInt("count", 2) ?: teamCount
        binding.countDown.setOnClickListener { teamCount = (teamCount - 1).coerceAtLeast(2); renderCount() }
        binding.countUp.setOnClickListener { teamCount = (teamCount + 1).coerceAtMost(50); renderCount() }
        binding.generateButton.setOnClickListener { generate() }
        binding.spinStarter.setOnClickListener { spinStarter() }
        binding.spinSharer.setOnClickListener { spinSharer() }
        binding.startTimer.setOnClickListener { startTimer() }
        renderCount()
        if (savedInstanceState != null) {
            teams = List(savedInstanceState.getInt("groups")) { index ->
                savedInstanceState.getStringArrayList("group$index").orEmpty()
            }
            starterIndex = savedInstanceState.getInt("starter", -1).takeIf { it in teams.indices }
            sharerIndex = savedInstanceState.getInt("sharer", -1).takeIf { it in teams.indices }
            binding.teamsResult.text = savedInstanceState.getString("summary")
            binding.rolesText.text = savedInstanceState.getString("roles")
            binding.spinStarter.isEnabled = teams.isNotEmpty()
            binding.spinSharer.isEnabled = starterIndex != null
            binding.startTimer.isEnabled = sharerIndex != null
            val deadline = savedInstanceState.getLong("deadline")
            if (deadline > 0L) runTimer(deadline)
        }
        if (timerJob == null) renderClock(binding.timerInput.text?.toString()?.toIntOrNull() ?: 30)
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = preferences.preferences.first().lastNames
            if (binding.namesInput.text.isNullOrBlank() && saved.isNotBlank()) {
                binding.namesInput.setText(saved)
            }
        }
    }

    private var deadline = 0L

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("count", teamCount)
        outState.putInt("groups", teams.size)
        teams.forEachIndexed { index, group -> outState.putStringArrayList("group$index", ArrayList(group)) }
        outState.putInt("starter", starterIndex ?: -1)
        outState.putInt("sharer", sharerIndex ?: -1)
        outState.putString("summary", binding?.teamsResult?.text?.toString())
        outState.putString("roles", binding?.rolesText?.text?.toString())
        outState.putLong("deadline", deadline)
    }

    private fun renderCount() {
        binding?.countValue?.text = getString(R.string.count_with_value, getString(R.string.teams_count), teamCount)
    }

    private fun generate() {
        val binding = binding ?: return
        val names = binding.namesInput.text?.toString().orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (names.size < teamCount) {
            binding.namesInput.error = getString(R.string.team_limit)
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            rememberNames(preferences, binding.namesInput.text?.toString().orEmpty())
        }
        val order = random.shuffled(names.size).map { names[it] }
        val built = List(teamCount) { mutableListOf<String>() }
        order.forEachIndexed { index, name -> built[index % teamCount].add(name) }
        teams = built
        starterIndex = null
        sharerIndex = null
        timerJob?.cancel()
        deadline = 0L
        binding.startTimer.isEnabled = false
        renderClock(binding.timerInput.text?.toString()?.toIntOrNull() ?: 30)
        val summary = teams.mapIndexed { index, members ->
            getString(R.string.teams_card, index + 1, members.joinToString(", "))
        }.joinToString("\n\n")
        binding.teamsResult.text = summary
        binding.rolesText.setText(R.string.teams_next)
        binding.spinStarter.isEnabled = true
        binding.spinSharer.isEnabled = false
        GameFx.bounce(binding.teamsResult)
        viewLifecycleOwner.lifecycleScope.launch {
            if (preferences.preferences.first().saveHistory) {
                saveResult(history, getString(R.string.tool_teams), summary.replace("\n", " · "))
            }
        }
    }

    private fun lockRoleControls(binding: FragmentTeamsBinding) {
        timerJob?.cancel()
        deadline = 0L
        binding.startTimer.isEnabled = false
        binding.generateButton.isEnabled = false
        binding.spinStarter.isEnabled = false
        binding.spinSharer.isEnabled = false
    }

    private fun spinStarter() {
        val binding = binding ?: return
        if (teams.isEmpty()) return
        lockRoleControls(binding)
        viewLifecycleOwner.lifecycleScope.launch {
            animateSpin(binding.rolesText)
            binding.generateButton.isEnabled = true
            binding.spinStarter.isEnabled = true
            binding.spinSharer.isEnabled = true
            starterIndex = random.pickIndex(teams.size)
            sharerIndex = null
            binding.rolesText.text = getString(R.string.teams_starter_result, starterIndex!! + 1)
            binding.spinSharer.isEnabled = teams.size >= 2
            GameFx.celebrate(binding.rolesText)
        }
    }

    private fun spinSharer() {
        val binding = binding ?: return
        val starter = starterIndex ?: return
        lockRoleControls(binding)
        viewLifecycleOwner.lifecycleScope.launch {
            animateSpin(binding.rolesText)
            binding.generateButton.isEnabled = true
            binding.spinStarter.isEnabled = true
            binding.spinSharer.isEnabled = true
            val pick = random.pickIndex((teams.size - 1).coerceAtLeast(1))
            sharerIndex = TeamRoles.sharerIndex(teams.size, starter, pick)
            val task = binding.taskInput.text?.toString()?.ifBlank { getString(R.string.teams_default_task) }
                ?: getString(R.string.teams_default_task)
            binding.rolesText.text = getString(
                R.string.teams_roles_result,
                starter + 1,
                sharerIndex!! + 1,
                task,
            )
            GameFx.celebrate(binding.rolesText)
            binding.startTimer.isEnabled = true
            if (preferences.preferences.first().saveHistory) {
                saveResult(history, getString(R.string.tool_teams), binding.rolesText.text.toString())
            }
        }
    }

    private fun startTimer() {
        val binding = binding ?: return
        val seconds = binding.timerInput.text?.toString()?.toIntOrNull()
        if (seconds == null || seconds <= 0) {
            binding.timerClock.text = getString(R.string.teams_timer_invalid)
            return
        }
        runTimer(android.os.SystemClock.elapsedRealtime() + seconds * 1000L)
    }

    private fun runTimer(end: Long) {
        val binding = binding ?: return
        deadline = end
        timerJob?.cancel()
        timerJob = viewLifecycleOwner.lifecycleScope.launch {
            while (true) {
                val left = ((end - android.os.SystemClock.elapsedRealtime() + 999) / 1000)
                    .coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
                renderClock(left)
                if (left == 0) break
                delay(1000)
            }
            deadline = 0L
            binding.timerClock.text = getString(R.string.teams_timer_up)
            GameFx.celebrate(binding.timerClock)
        }
    }

    private fun renderClock(totalSeconds: Int) {
        val safe = totalSeconds.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        binding?.timerClock?.text = getString(R.string.clock_time, minutes, seconds)
    }

    private suspend fun animateSpin(target: View) {
        val prefs = preferences.preferences.first()
        if (prefs.reduceMotion) return
        repeat(6) { tick ->
            target.rotation = if (tick % 2 == 0) -4f else 4f
            delay(60)
        }
        target.rotation = 0f
    }

    override fun onDestroyView() {
        timerJob?.cancel()
        timerJob = null
        binding = null
        super.onDestroyView()
    }
}

@AndroidEntryPoint
class FingerFragment : Fragment() {
    @Inject lateinit var random: ToolRandom
    @Inject lateinit var history: HistoryRepository
    @Inject lateinit var preferences: PreferencesRepository
    private var binding: FragmentFingerBinding? = null
    private var selecting = false
    private var firstWinner: Int? = null
    private var pickingLast = false
    private var roundLocked = false
    private var countdownJob: Job? = null
    private var lastDismissAt = 0L
    private val remainingIds = mutableListOf<Int>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentFingerBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.statusText.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        binding.pickByName.setOnClickListener { findNavController().navigate(R.id.namePicker) }
        savedInstanceState?.getIntArray("match")?.let {
            startTtt(false)
            binding.ticTacToe.restore(it)
            binding.statusText.text = savedInstanceState.getString("status")
        }
        binding.fingerArea.onFingersChanged = { count ->
            if (!roundLocked && binding.ticTacToe.visibility != View.VISIBLE) {
                binding.statusText.text = when {
                    count >= 2 -> getString(R.string.finger_waiting) + " · $count"
                    binding.fingerArea.tapMode -> getString(R.string.finger_tap_instruction)
                    else -> getString(R.string.finger_instruction)
                }
                if (count >= 2) {
                    startCountdown()
                } else {
                    countdownJob?.cancel()
                    selecting = false
                }
            }
        }
        binding.fingerArea.contentDescription = getString(R.string.select_marker)
        binding.fingerArea.isClickable = true
        binding.fingerArea.onIndicatedTapped = { dismissIndicatedFinger() }
        binding.fallbackButton.setOnClickListener {
            if (binding.ticTacToe.isVisible) {
                resetGame()
            } else if (firstWinner != null && !pickingLast) {
                dismissIndicatedFinger()
            } else if (!roundLocked) {
                countdownJob?.cancel()
                selecting = false
                binding.fingerArea.tapMode = true
                binding.statusText.setText(R.string.finger_tap_instruction)
            }
        }
        binding.ticTacToe.onMove = {
            val game = binding.ticTacToe.game
            when {
                game.winner == 1 -> finishTtt(getString(R.string.ttt_x_wins))
                game.winner == 2 -> finishTtt(getString(R.string.ttt_o_wins))
                game.draw -> finishTtt(getString(R.string.ttt_draw), lose = true)
                else -> binding.statusText.text = getString(
                    if (game.xTurn) R.string.ttt_x_turn else R.string.ttt_o_turn,
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val ui = binding ?: return
        if (ui.ticTacToe.isVisible) {
            outState.putIntArray("match", ui.ticTacToe.snapshot())
            outState.putString("status", ui.statusText.text.toString())
        }
    }

    private fun startCountdown() {
        if (roundLocked) return
        countdownJob?.cancel()
        selecting = true
        countdownJob = viewLifecycleOwner.lifecycleScope.launch {
            val settled = binding?.fingerArea?.fingerIds().orEmpty()
            delay(700)
            val idsNow = binding?.fingerArea?.fingerIds().orEmpty()
            if (idsNow.size < 2) {
                selecting = false
                return@launch
            }
            if (idsNow != settled) {
                selecting = false
                startCountdown()
                return@launch
            }
            roundLocked = true
            binding?.fingerArea?.freeze()
            for (tick in 3 downTo 1) {
                binding?.statusText?.text = java.text.NumberFormat.getIntegerInstance().format(tick)
                delay(500)
            }
            val ids = binding?.fingerArea?.fingerIds().orEmpty()
            if (ids.size >= 2) {
                choose(ids)
            } else {
                roundLocked = false
                selecting = false
                binding?.fingerArea?.unlock()
            }
        }
    }

    private fun choose(ids: List<Int>) {
        val binding = binding ?: return
        if (ids.isEmpty()) {
            selecting = false
            roundLocked = false
            return
        }
        val live = ids.filter { it in binding.fingerArea.fingerIds() }
        if (live.isEmpty()) {
            selecting = false
            roundLocked = false
            return
        }
        val winner = live[random.pickIndex(live.size)]
        binding.fingerArea.freeze()
        binding.fingerArea.winnerId = winner
        selecting = false
        if (firstWinner == null) {
            firstWinner = winner
            remainingIds.clear()
            remainingIds.addAll(live.filter { it != winner })
            binding.statusText.setText(R.string.finger_first)
            binding.fallbackButton.setText(R.string.again_or_match)
            GameFx.bounce(binding.statusText)
        } else if (pickingLast) {
            remainingIds.remove(winner)
            binding.statusText.setText(R.string.finger_keep_going)
        }
    }

    private var dismissing = false

    private fun dismissIndicatedFinger() {
        val binding = binding ?: return
        if (dismissing) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastDismissAt < 280L) return
        val winner = binding.fingerArea.winnerId ?: return
        dismissing = true
        lastDismissAt = now
        if (!pickingLast) {
            dismissing = false
            com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.finger_winner)
                .setNegativeButton(R.string.finger_again) { _, _ -> resetGame() }
                .setPositiveButton(R.string.play_match) { _, _ ->
                    binding.fingerArea.removeFinger(winner)
                    continueToLastFinger()
                }.show()
            return
        }
        binding.fingerArea.removeFinger(winner)
        continueToLastFinger()
        dismissing = false
    }

    private fun continueToLastFinger() {
        val binding = binding ?: return
        if (remainingIds.size <= 1) {
            startTtt()
            return
        }
        pickingLast = true
        choose(remainingIds.toList())
    }

    private fun startTtt(celebrate: Boolean = true) {
        val binding = binding ?: return
        pickingLast = false
        roundLocked = true
        binding.fingerArea.isVisible = false
        binding.pickByName.isVisible = false
        binding.ticTacToe.isVisible = true
        binding.ticTacToe.reset()
        binding.ticTacToe.requestLayout()
        binding.statusText.setText(R.string.ttt_start)
        binding.fallbackButton.setText(R.string.ttt_again)
        if (celebrate) GameFx.celebrate(binding.ticTacToe)

    }

    private fun finishTtt(message: String, lose: Boolean = false) {
        val binding = binding ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            if (preferences.preferences.first().saveHistory) saveResult(history, getString(R.string.tool_match), message)
        }
        binding.statusText.text = message
        if (lose) GameFx.commiserate(binding.ticTacToe) else GameFx.celebrate(binding.ticTacToe)
    }

    private fun resetGame() {
        val binding = binding ?: return
        firstWinner = null
        pickingLast = false
        selecting = false
        roundLocked = false
        dismissing = false
        lastDismissAt = 0L
        countdownJob?.cancel()
        countdownJob = null
        remainingIds.clear()
        binding.ticTacToe.isVisible = false
        binding.pickByName.isVisible = true
        binding.fingerArea.isVisible = true
        binding.fingerArea.unlock()
        binding.fingerArea.tapMode = false
        binding.fallbackButton.setText(R.string.finger_fallback)
        binding.statusText.setText(R.string.finger_instruction)
    }

    override fun onDestroyView() {
        countdownJob?.cancel()
        countdownJob = null
        binding = null
        super.onDestroyView()
    }
}
