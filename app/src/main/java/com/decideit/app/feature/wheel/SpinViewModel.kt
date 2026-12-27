package com.decideit.app.feature.wheel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.decideit.app.domain.model.DraftOption
import com.decideit.app.domain.model.Wheel
import com.decideit.app.domain.model.WheelDraft
import com.decideit.app.domain.model.WheelTemplate
import com.decideit.app.domain.repository.HistoryRepository
import com.decideit.app.domain.repository.PreferencesRepository
import com.decideit.app.domain.repository.StorageException
import com.decideit.app.domain.repository.TemplateRepository
import com.decideit.app.domain.repository.WheelRepository
import com.decideit.app.domain.spin.SpinPlanResult
import com.decideit.app.domain.spin.SpinPlanner
import com.decideit.app.domain.spin.WheelGeometry
import com.decideit.app.navigation.NavArgs
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SpinPhase {
    Loading,
    Missing,
    Idle,
    Spinning,
    Result,
}

data class SpinUiState(
    val phase: SpinPhase = SpinPhase.Loading,
    val wheelId: Long = 0,
    val templateKey: String = "",
    val title: String = "",
    val options: List<String> = emptyList(),
    val colorIndexes: List<Int> = emptyList(),
    val weights: List<Int> = emptyList(),
    val paletteIndex: Int = 0,
    val rotation: Float = 0f,
    val winnerIndex: Int? = null,
    val targetRotation: Float = 0f,
    val spinToken: Long = 0,
    val saving: Boolean = false,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    val eliminationMode: Boolean = false,
    val remainingCount: Int = 0,
)

sealed interface SpinEvent {
    data object StorageFailed : SpinEvent
    data object NotEnoughOptions : SpinEvent
    data object WheelSaved : SpinEvent
    data class Celebrate(val option: String, val sound: Boolean, val haptics: Boolean) : SpinEvent
}

@HiltViewModel
class SpinViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val wheels: WheelRepository,
    private val history: HistoryRepository,
    private val preferences: PreferencesRepository,
    private val templates: TemplateRepository,
    private val planner: SpinPlanner,
) : ViewModel() {
    private val _state = MutableStateFlow(SpinUiState())
    val state: StateFlow<SpinUiState> = _state.asStateFlow()
    private val _events = MutableSharedFlow<SpinEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SpinEvent> = _events.asSharedFlow()
    private var historyWrite: kotlinx.coroutines.Job? = null
    private var sourceOptions: List<String> = emptyList()
    private var sourceColors: List<Int> = emptyList()
    private var sourceWeights: List<Int> = emptyList()

    init {
        viewModelScope.launch { load() }
    }

    fun refreshPreferences() {
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            _state.update {
                it.copy(
                    soundEnabled = prefs.soundEnabled,
                    hapticsEnabled = prefs.hapticsEnabled,
                    reduceMotion = prefs.reduceMotion,
                )
            }
        }
    }

    fun setEliminationMode(enabled: Boolean) {
        _state.update { it.copy(eliminationMode = enabled) }
        savedStateHandle[ELIMINATION] = enabled
    }

    fun spin(currentRotation: Float) {
        val current = _state.value
        if (current.saving || current.options.size < 2 || current.phase == SpinPhase.Spinning || current.phase == SpinPhase.Loading || current.phase == SpinPhase.Missing) {
            return
        }
        when (val plan = planner.plan(current.weights.ifEmpty { List(current.options.size) { 1 } }, currentRotation)) {
            SpinPlanResult.NotEnoughOptions, SpinPlanResult.TooManyOptions -> {
                _events.tryEmit(SpinEvent.NotEnoughOptions)
            }
            is SpinPlanResult.Ready -> {
                savedStateHandle.remove<Long>("resultId")
                _state.update {
                    it.copy(
                        phase = SpinPhase.Spinning,
                        winnerIndex = plan.plan.winnerIndex,
                        targetRotation = plan.plan.targetRotationDegrees,
                        spinToken = current.spinToken + 1,
                    )
                }
                persistSession()
            }
        }
    }

    fun claimAnimation(token: Long): Boolean {
        val started = savedStateHandle.get<Long>(STARTED_TOKEN)
        if (started == token) return false
        savedStateHandle[STARTED_TOKEN] = token
        return true
    }

    fun onAnimationFinished() {
        val current = _state.value
        val winner = current.winnerIndex ?: return
        if (current.phase != SpinPhase.Spinning) return
        val option = current.options.getOrNull(winner) ?: return
        _state.update {
            it.copy(phase = SpinPhase.Result, rotation = WheelGeometry.normalize(current.targetRotation))
        }
        persistSession()
        _events.tryEmit(
            SpinEvent.Celebrate(
                option = option,
                sound = current.soundEnabled,
                haptics = current.hapticsEnabled,
            ),
        )
        historyWrite = viewModelScope.launch {
            try {
                if (current.wheelId > 0) wheels.markUsed(current.wheelId)
                if (preferences.preferences.first().saveHistory) {
                    val resultId = history.record(
                        wheelId = current.wheelId.takeIf { it > 0 },
                        wheelTitle = current.title,
                        selectedOption = option,
                    )
                    if (_state.value.spinToken == current.spinToken) savedStateHandle["resultId"] = resultId
                }
            } catch (_: StorageException) {
                _events.tryEmit(SpinEvent.StorageFailed)
            }
        }
    }

    fun dismissResult() {
        if (_state.value.phase == SpinPhase.Result) {
            _state.update { it.copy(phase = SpinPhase.Idle) }
            persistSession()
        }
    }

    fun removeWinner() {
        val current = _state.value
        val winner = current.winnerIndex ?: return
        if (current.phase != SpinPhase.Result) return
        if (current.options.size < 2 || current.saving) return
        val options = current.options.toMutableList().also { it.removeAt(winner) }
        val colors = current.colorIndexes.toMutableList().also { if (winner in it.indices) it.removeAt(winner) }
        val weights = current.weights.toMutableList().also { if (winner in it.indices) it.removeAt(winner) }
        _state.update {
            it.copy(
                phase = if (options.size == 1) SpinPhase.Result else SpinPhase.Idle,
                options = options,
                colorIndexes = colors,
                weights = weights,
                winnerIndex = if (options.size == 1) 0 else null,
                targetRotation = 0f,
                remainingCount = options.size,
                rotation = 0f,
            )
        }
        persistSession()
    }

    fun resetWheel() {
        _state.update {
            it.copy(
                phase = SpinPhase.Idle,
                options = sourceOptions,
                colorIndexes = sourceColors,
                weights = sourceWeights,
                winnerIndex = null,
                remainingCount = sourceOptions.size,
                rotation = 0f,
            )
        }
        persistSession()
    }

    fun saveWheel() {
        val current = _state.value
        if (current.phase != SpinPhase.Result || current.wheelId > 0L || current.saving) return
        val pending = historyWrite
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            try {
                val id = wheels.save(
                    WheelDraft(
                        id = null,
                        title = current.title,
                        options = sourceOptions.mapIndexed { index, text ->
                            DraftOption(
                                text,
                                sourceColors.getOrElse(index) { index },
                                sourceWeights.getOrElse(index) { 1 },
                            )
                        },
                        paletteIndex = current.paletteIndex,
                    ),
                )
                savedStateHandle[SAVED_WHEEL_ID] = id
                _state.update { it.copy(wheelId = id, templateKey = "") }
                pending?.join()
                savedStateHandle.get<Long>("resultId")?.let { history.attachWheel(id, it) }
                _state.update { it.copy(wheelId = id, templateKey = "", saving = false) }
                _events.tryEmit(SpinEvent.WheelSaved)
            } catch (_: StorageException) {
                _state.update { it.copy(saving = false) }
                _events.tryEmit(SpinEvent.StorageFailed)
            }
        }
    }

    private suspend fun load() {
        val wheelId = savedStateHandle.get<Long>(SAVED_WHEEL_ID)
            ?: savedStateHandle.get<Long>(NavArgs.WHEEL_ID)
            ?: 0L
        val templateKey = savedStateHandle.get<String>(NavArgs.TEMPLATE_KEY).orEmpty()
        try {
            val loaded = when {
                wheelId > 0L -> wheels.getWheel(wheelId)?.let(Loaded::fromWheel)
                templateKey.isNotEmpty() -> templates.getTemplate(templateKey)?.let(Loaded::fromTemplate)
                else -> null
            }
            if (loaded == null) {
                _state.value = SpinUiState(phase = SpinPhase.Missing)
                return
            }
            sourceOptions = loaded.options
            sourceColors = loaded.colors
            sourceWeights = loaded.weights
            _state.value = SpinUiState(
                phase = SpinPhase.Idle,
                wheelId = loaded.wheelId,
                templateKey = loaded.templateKey,
                title = loaded.title,
                options = loaded.options,
                colorIndexes = loaded.colors,
                weights = loaded.weights,
                paletteIndex = loaded.paletteIndex,
                remainingCount = loaded.options.size,
                eliminationMode = savedStateHandle.get<Boolean>(ELIMINATION) ?: false,
            )
            restoreSession()
            val prefs = preferences.preferences.first()
            _state.update { it.copy(soundEnabled = prefs.soundEnabled,
                hapticsEnabled = prefs.hapticsEnabled, reduceMotion = prefs.reduceMotion) }
            if (savedStateHandle.remove<Boolean>("autoSpin") == true && _state.value.phase == SpinPhase.Idle) {
                spin(_state.value.rotation)
            }
        } catch (_: StorageException) {
            _state.value = SpinUiState(phase = SpinPhase.Missing)
            _events.tryEmit(SpinEvent.StorageFailed)
        }
    }

    private fun restoreSession() {
        val token = savedStateHandle.get<Long>(TOKEN) ?: 0L
        val phaseName = savedStateHandle.get<String>(PHASE)
        val winner = savedStateHandle.get<Int>(WINNER)
        val target = savedStateHandle.get<Float>(TARGET)
        val remaining = savedStateHandle.get<ArrayList<String>>(REMAINING)
        if (remaining != null && remaining.isNotEmpty()) {
            val colors = savedStateHandle.get<IntArray>(REMAINING_COLORS)?.toList().orEmpty()
            val weights = savedStateHandle.get<IntArray>(REMAINING_WEIGHTS)?.toList().orEmpty()
            _state.update {
                it.copy(
                    options = remaining,
                    colorIndexes = colors.ifEmpty { remaining.indices.toList() },
                    weights = weights.ifEmpty { List(remaining.size) { 1 } },
                    remainingCount = remaining.size,
                )
            }
        }
        if (token == 0L || winner == null || target == null || phaseName == null || phaseName == PHASE_IDLE) return
        val phase = if (phaseName == PHASE_RESULT) SpinPhase.Result else SpinPhase.Spinning
        _state.update {
            it.copy(
                phase = phase,
                winnerIndex = winner,
                targetRotation = target,
                spinToken = token,
                rotation = if (phase == SpinPhase.Result) WheelGeometry.normalize(target) else it.rotation,
            )
        }
    }

    private fun persistSession() {
        val current = _state.value
        savedStateHandle[REMAINING] = ArrayList(current.options)
        savedStateHandle[REMAINING_COLORS] = current.colorIndexes.toIntArray()
        savedStateHandle[REMAINING_WEIGHTS] = current.weights.toIntArray()
        savedStateHandle[ELIMINATION] = current.eliminationMode
        when (current.phase) {
            SpinPhase.Result -> savedStateHandle[PHASE] = PHASE_RESULT
            SpinPhase.Spinning -> savedStateHandle[PHASE] = PHASE_SPINNING
            else -> {
                savedStateHandle[TOKEN] = 0L
                savedStateHandle[PHASE] = PHASE_IDLE
                return
            }
        }
        savedStateHandle[TOKEN] = current.spinToken
        savedStateHandle[WINNER] = current.winnerIndex
        savedStateHandle[TARGET] = current.targetRotation
    }

    private data class Loaded(
        val wheelId: Long,
        val templateKey: String,
        val title: String,
        val options: List<String>,
        val colors: List<Int>,
        val weights: List<Int>,
        val paletteIndex: Int,
    ) {
        companion object {
            fun fromWheel(wheel: Wheel) = Loaded(
                wheelId = wheel.id,
                templateKey = "",
                title = wheel.title,
                options = wheel.options.map { it.text },
                colors = wheel.options.map { it.colorIndex },
                weights = wheel.options.map { it.weight.coerceAtLeast(1) },
                paletteIndex = wheel.paletteIndex,
            )

            fun fromTemplate(template: WheelTemplate) = Loaded(
                wheelId = 0,
                templateKey = template.key,
                title = template.title,
                options = template.options,
                colors = template.options.indices.toList(),
                weights = List(template.options.size) { 1 },
                paletteIndex = 0,
            )
        }
    }

    private companion object {
        const val TOKEN = "spin_token"
        const val WINNER = "spin_winner"
        const val TARGET = "spin_target"
        const val PHASE = "spin_phase"
        const val STARTED_TOKEN = "spin_started_token"
        const val SAVED_WHEEL_ID = "spin_saved_wheel_id"
        const val PHASE_RESULT = "result"
        const val PHASE_SPINNING = "spinning"
        const val PHASE_IDLE = "idle"
        const val ELIMINATION = "spin_elimination"
        const val REMAINING = "spin_remaining"
        const val REMAINING_COLORS = "spin_remaining_colors"
        const val REMAINING_WEIGHTS = "spin_remaining_weights"
    }
}
