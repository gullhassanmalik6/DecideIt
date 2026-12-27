package com.decideit.app.feature.tools

import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.decideit.app.R
import com.decideit.app.core.ui.GameFx
import com.decideit.app.databinding.FragmentNamesBinding
import com.decideit.app.domain.random.BunnyRaceRules
import com.decideit.app.domain.random.ToolRandom
import com.decideit.app.domain.repository.HistoryRepository
import com.decideit.app.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class BunnyRaceFragment : Fragment() {
    @Inject lateinit var random: ToolRandom
    @Inject lateinit var history: HistoryRepository
    @Inject lateinit var preferences: PreferencesRepository
    private var binding: FragmentNamesBinding? = null
    private var bunnies = mutableListOf<BunnyBoardView.Bunny>()
    private var turn = 0
    private var pendingDice: Int? = null
    private var busy = false
    private var committedCells = intArrayOf()

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (bunnies.isEmpty()) return
        outState.putStringArrayList("players", ArrayList(bunnies.map { it.name }))
        outState.putIntArray("cells", committedCells)
        outState.putInt("turn", turn)
        outState.putInt("roll", pendingDice ?: 0)
    }
    private var diceAnimator: ValueAnimator? = null
    private val colors = intArrayOf(
        0xFFFF8FB8.toInt(),
        0xFF8EC8F0.toInt(),
        0xFFF4B942.toInt(),
        0xFF7BC67E.toInt(),
        0xFFB388FF.toInt(),
        0xFFFF8A65.toInt(),
        0xFF80CBC4.toInt(),
        0xFFFFAB91.toInt(),
        0xFF90CAF9.toInt(),
        0xFFF48FB1.toInt(),
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentNamesBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.pickButton.setOnClickListener { startRace() }
        binding.ludoDice.setOnClickListener { rollDice() }
        binding.bunnyBoard.contentDescription = getString(R.string.hop_now)
        binding.bunnyBoard.isClickable = true
        binding.bunnyBoard.onBunnyTapped = { index -> moveBunny(index) }
        val players = savedInstanceState?.getStringArrayList("players")
        val cells = savedInstanceState?.getIntArray("cells")
        if (players != null && cells != null && players.size == cells.size && players.isNotEmpty()) {
            committedCells = cells
            bunnies = players.mapIndexed { i, name ->
                BunnyBoardView.Bunny(name, cells[i], colors[i % colors.size])
            }.toMutableList()
            turn = savedInstanceState.getInt("turn")
            binding.setupGroup.isVisible = false
            binding.playGroup.isVisible = true
            binding.bunnyBoard.bunnies = bunnies
            binding.bunnyBoard.activeIndex = turn
            if (cells[turn] >= BunnyRaceRules.FINISH) {
                renderTurn(getString(R.string.bunny_wins, players[turn]))
                binding.turnText.text = ""
                binding.ludoDice.isEnabled = false
            } else {
                renderTurn(getString(R.string.bunny_next, players[turn]))
                val roll = savedInstanceState.getInt("roll")
                if (roll > 0) {
                    pendingDice = roll
                    binding.ludoDice.face = roll
                    moveBunny(turn)
                }
            }
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = preferences.preferences.first().lastNames
            if (binding.namesInput.text.isNullOrBlank() && saved.isNotBlank()) {
                binding.namesInput.setText(saved)
            }
        }
    }

    private fun names(): List<String> =
        binding?.namesInput?.text?.toString().orEmpty()
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }


    private fun startRace() {
        val binding = binding ?: return
        val pool = names()
        if (pool.size !in 2..BunnyRaceRules.MAX_PLAYERS || pool.distinctBy { it.lowercase() }.size != pool.size) {
            binding.namesInput.error = getString(R.string.race_limit)
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            rememberNames(preferences, binding.namesInput.text?.toString().orEmpty())
        }
        val order = random.shuffled(pool.size).map { pool[it] }
        bunnies = order.mapIndexed { index, name ->
            BunnyBoardView.Bunny(name, 1, colors[index % colors.size])
        }.toMutableList()
        committedCells = IntArray(bunnies.size) { 1 }
        turn = 0
        pendingDice = null
        busy = false
        binding.setupGroup.isVisible = false
        binding.playGroup.isVisible = true
        binding.bunnyBoard.bunnies = bunnies
        binding.bunnyBoard.activeIndex = 0
        binding.ludoDice.face = 1
        renderTurn(getString(R.string.bunny_order, order.joinToString(" → ")))
    }

    private fun rollDice() {
        val binding = binding ?: return
        if (busy || pendingDice != null || bunnies.isEmpty() || bunnies.any { it.cell >= BunnyRaceRules.FINISH }) return
        busy = true
        viewLifecycleOwner.lifecycleScope.launch {
            val prefs = preferences.preferences.first()
            GameFx.dice()
            val value = random.dice(1, 6).faces.first()
            if (!prefs.reduceMotion) {
                binding.ludoDice.rolling = true
                diceAnimator?.cancel()
                diceAnimator = ValueAnimator.ofFloat(0f, 24f).apply {
                    duration = 650L
                    addUpdateListener {
                        binding.ludoDice.wobble = it.animatedValue as Float
                        binding.ludoDice.face = random.dice(1, 6).faces.first()
                    }
                    start()
                }
                delay(650)
            }
            diceAnimator?.cancel()
            binding.ludoDice.rolling = false
            binding.ludoDice.wobble = 0f
            binding.ludoDice.face = value
            pendingDice = value
            busy = false
            renderTurn(getString(R.string.bunny_tap_bunny, bunnies[turn].name, value))
            // Auto-move: the bunny must always move exactly the rolled number.
            // Tapping the bunny also works, but the move no longer depends on
            // hitting the small bunny target on the board.
            delay(600)
            if (pendingDice == value && !busy) {
                moveBunny(turn)
            }
        }
    }

    private fun moveBunny(index: Int) {
        val binding = binding ?: return
        val dice = pendingDice ?: return
        if (busy || index != turn) return
        busy = true
        viewLifecycleOwner.lifecycleScope.launch {
            val bunny = bunnies[turn]
            val move = BunnyRaceRules.move(bunny.cell, dice)
            val prefs = preferences.preferences.first()
            if (!prefs.reduceMotion) {
                var cell = bunny.cell
                while (cell < move.landed) {
                    cell += 1
                    bunny.cell = cell
                    binding.bunnyBoard.bunnies = bunnies.toList()
                    delay(160)
                }
            } else {
                bunny.cell = move.landed
                binding.bunnyBoard.bunnies = bunnies.toList()
            }
            if (move.snake) {
                GameFx.hiss()
                binding.bunnyBoard.hissHead = move.landed
                delay(if (prefs.reduceMotion) 200 else 700)
                bunny.cell = move.to
                binding.bunnyBoard.bunnies = bunnies.toList()
                binding.bunnyBoard.hissHead = null
            }
            committedCells = bunnies.map { it.cell }.toIntArray()
            pendingDice = null
            if (move.won) {
                renderTurn(getString(R.string.bunny_wins, bunny.name))
                binding.turnText.text = ""
                binding.ludoDice.isEnabled = false
                GameFx.celebrate(binding.bunnyBoard)
                if (prefs.saveHistory) {
                    saveResult(history, getString(R.string.tool_names), getString(R.string.bunny_wins, bunny.name))
                }
                busy = false
                return@launch
            }
            turn = (turn + 1) % bunnies.size
            binding.bunnyBoard.activeIndex = turn
            busy = false
            renderTurn(getString(R.string.bunny_next, bunnies[turn].name))
        }
    }

    private fun renderTurn(message: String) {
        val binding = binding ?: return
        binding.statusText.text = message
        binding.turnText.text = if (bunnies.isEmpty()) {
            ""
        } else {
            getString(R.string.bunny_turn_help, bunnies[turn].name)
        }
    }

    override fun onDestroyView() {
        diceAnimator?.cancel()
        diceAnimator = null
        binding = null
        super.onDestroyView()
    }
}
