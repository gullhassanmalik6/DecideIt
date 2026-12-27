package com.decideit.app.feature.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.decideit.app.domain.model.DraftOption
import com.decideit.app.domain.model.WheelDraft
import com.decideit.app.domain.repository.StorageException
import com.decideit.app.domain.repository.TemplateRepository
import com.decideit.app.domain.repository.WheelNotFoundException
import com.decideit.app.domain.repository.WheelRepository
import com.decideit.app.domain.rules.OptionsProblem
import com.decideit.app.domain.rules.TitleProblem
import com.decideit.app.domain.rules.WheelLimits
import com.decideit.app.domain.rules.WheelValidator
import com.decideit.app.navigation.NavArgs
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditableOption(
    val key: Long,
    val text: String,
    val colorIndex: Int,
    val weight: Int = 1,
)

data class EditorUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val isNew: Boolean = true,
    val title: String = "",
    val paletteIndex: Int = 0,
    val options: List<EditableOption> = emptyList(),
    val showErrors: Boolean = false,
    val titleProblem: TitleProblem? = null,
    val optionsProblem: OptionsProblem? = null,
    val duplicateExample: String? = null,
    val saving: Boolean = false,
    val canAdd: Boolean = true,
)

sealed interface EditorEvent {
    data object Saved : EditorEvent
    data class OpenSpin(val wheelId: Long) : EditorEvent
    data object StorageFailed : EditorEvent
    data object MissingWheel : EditorEvent
}

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val wheels: WheelRepository,
    private val templates: TemplateRepository,
    private val validator: WheelValidator,
    private val limits: WheelLimits,
) : ViewModel() {
    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()
    private val _events = MutableSharedFlow<EditorEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<EditorEvent> = _events.asSharedFlow()
    private var nextKey = 1L
    private var baselineTitle = ""
    private var baselinePalette = 0
    private var baselineOptions = emptyList<String>()
    private var baselineWeights = emptyList<Int>()
    private var editingId: Long? = null

    val maxTitleLength: Int get() = limits.maxTitleLength
    val maxOptionLength: Int get() = limits.maxOptionLength

    init {
        if (savedStateHandle.contains(KEY_TEXTS)) {
            restoreDraft()
        } else {
            viewModelScope.launch { load() }
        }
    }

    fun onTitleChanged(title: String) = updateDraft(_state.value.options, title, _state.value.paletteIndex)

    fun onPaletteChanged(paletteIndex: Int) {
        updateDraft(_state.value.options, _state.value.title, paletteIndex)
    }

    fun onOptionChanged(key: Long, text: String) {
        val updated = _state.value.options.map { option ->
            if (option.key == key) option.copy(text = text) else option
        }
        updateDraft(updated, _state.value.title, _state.value.paletteIndex)
    }

    fun onWeightChanged(key: Long, delta: Int) {
        val updated = _state.value.options.map { option ->
            if (option.key == key) option.copy(weight = (option.weight + delta).coerceIn(1, 20)) else option
        }
        updateDraft(updated, _state.value.title, _state.value.paletteIndex)
    }

    // Validate the entire paste before modifying the draft.
    fun addBulk(raw: String): Boolean {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val current = _state.value.options.filter { it.text.isNotBlank() }.toMutableList()
        if (lines.isEmpty() || lines.size + current.size > limits.maxOptions ||
            lines.any { it.length > limits.maxOptionLength } || _state.value.saving
        ) return false
        var color = (current.maxOfOrNull { it.colorIndex } ?: -1) + 1
        lines.forEach { current += EditableOption(nextKey++, it, color++) }
        updateDraft(current, _state.value.title, _state.value.paletteIndex)
        return true
    }

    fun addOption() {
        val current = _state.value.options
        if (current.size >= limits.maxOptions) return
        val color = (current.maxOfOrNull { it.colorIndex } ?: -1) + 1
        updateDraft(current + EditableOption(nextKey++, "", color), _state.value.title, _state.value.paletteIndex)
    }

    fun removeOption(key: Long) {
        updateDraft(_state.value.options.filterNot { it.key == key }, _state.value.title, _state.value.paletteIndex)
    }

    fun move(key: Long, direction: Int) {
        val current = _state.value.options.toMutableList()
        val index = current.indexOfFirst { it.key == key }
        val target = index + direction
        if (index < 0 || target !in current.indices) return
        val item = current.removeAt(index)
        current.add(target, item)
        updateDraft(current, _state.value.title, _state.value.paletteIndex)
    }

    fun isDirty(): Boolean {
        val current = _state.value
        if (current.loading || current.missing) return false
        return current.title != baselineTitle ||
            current.paletteIndex != baselinePalette ||
            current.options.map { it.text } != baselineOptions ||
            current.options.map { it.weight } != baselineWeights
    }

    fun save(openSpin: Boolean) {
        val current = _state.value
        if (current.saving) return
        val assessment = validator.assess(current.title, current.options.map { it.text })
        if (!assessment.canSave) {
            _state.update {
                it.copy(
                    showErrors = true,
                    titleProblem = assessment.titleProblem,
                    optionsProblem = assessment.optionsProblem,
                    duplicateExample = assessment.duplicateExample,
                )
            }
            return
        }
        val kept = current.options.map { it.copy(text = it.text.trim()) }.filter { it.text.isNotEmpty() }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, showErrors = false) }
            try {
                val id = wheels.save(
                    WheelDraft(
                        id = editingId,
                        title = assessment.normalizedTitle,
                        options = kept.map { DraftOption(it.text, it.colorIndex, it.weight) },
                        paletteIndex = current.paletteIndex,
                    ),
                )
                editingId = id
                baselineTitle = assessment.normalizedTitle
                baselinePalette = current.paletteIndex
                baselineOptions = kept.map { it.text }
                baselineWeights = kept.map { it.weight }
                _state.update { it.copy(saving = false, isNew = false, title = assessment.normalizedTitle) }
                publish(assessment.normalizedTitle, kept, false, false, current.paletteIndex)
                _events.tryEmit(if (openSpin) EditorEvent.OpenSpin(id) else EditorEvent.Saved)
            } catch (_: WheelNotFoundException) {
                _state.update { it.copy(saving = false) }
                _events.tryEmit(EditorEvent.MissingWheel)
            } catch (_: StorageException) {
                _state.update { it.copy(saving = false) }
                _events.tryEmit(EditorEvent.StorageFailed)
            }
        }
    }

    private suspend fun load() {
        val wheelId = savedStateHandle.get<Long>(NavArgs.WHEEL_ID) ?: 0L
        val templateKey = savedStateHandle.get<String>(NavArgs.TEMPLATE_KEY).orEmpty()
        try {
            when {
                wheelId > 0L -> {
                    val wheel = wheels.getWheel(wheelId)
                    if (wheel == null) {
                        _state.value = EditorUiState(loading = false, missing = true)
                        return
                    }
                    editingId = wheel.id
                    applyLoaded(
                        title = wheel.title,
                        options = wheel.options.map {
                            EditableOption(nextKey++, it.text, it.colorIndex, it.weight)
                        },
                        isNew = false,
                        paletteIndex = wheel.paletteIndex,
                    )
                }
                templateKey.isNotEmpty() -> {
                    val template = templates.getTemplate(templateKey)
                    if (template == null) {
                        _state.value = EditorUiState(loading = false, missing = true)
                        return
                    }
                    applyLoaded(
                        title = template.title,
                        options = template.options.mapIndexed { index, text ->
                            EditableOption(nextKey++, text, index)
                        },
                        isNew = true,
                        paletteIndex = 0,
                    )
                }
                else -> applyLoaded("", listOf(blank(), blank()), isNew = true, paletteIndex = 0)
            }
        } catch (_: StorageException) {
            _state.value = EditorUiState(loading = false, missing = true)
            _events.tryEmit(EditorEvent.StorageFailed)
        }
    }

    private fun applyLoaded(title: String, options: List<EditableOption>, isNew: Boolean, paletteIndex: Int) {
        baselineTitle = title
        baselinePalette = paletteIndex
        baselineOptions = options.map { it.text }
        baselineWeights = options.map { it.weight }
        publish(title, options, isNew, loading = false, paletteIndex = paletteIndex)
    }

    private fun updateDraft(options: List<EditableOption>, title: String, paletteIndex: Int) {
        publish(title, options, _state.value.isNew, loading = false, paletteIndex = paletteIndex)
    }

    private fun publish(
        title: String,
        options: List<EditableOption>,
        isNew: Boolean,
        loading: Boolean,
        paletteIndex: Int,
    ) {
        val assessment = validator.assess(title, options.map { it.text })
        _state.value = EditorUiState(
            loading = loading,
            missing = false,
            isNew = isNew,
            title = title,
            paletteIndex = paletteIndex,
            options = options,
            showErrors = _state.value.showErrors,
            titleProblem = assessment.titleProblem,
            optionsProblem = assessment.optionsProblem,
            duplicateExample = assessment.duplicateExample,
            saving = _state.value.saving,
            canAdd = options.size < limits.maxOptions,
        )
        savedStateHandle[KEY_TITLE] = title
        savedStateHandle[KEY_PALETTE] = paletteIndex
        savedStateHandle[KEY_TEXTS] = ArrayList(options.map { it.text })
        savedStateHandle[KEY_COLORS] = options.map { it.colorIndex }.toIntArray()
        savedStateHandle[KEY_WEIGHTS] = options.map { it.weight }.toIntArray()
        savedStateHandle[KEY_IDS] = options.map { it.key }.toLongArray()
        savedStateHandle[KEY_BASELINE_TITLE] = baselineTitle
        savedStateHandle[KEY_BASELINE_PALETTE] = baselinePalette
        savedStateHandle[KEY_BASELINE_TEXTS] = ArrayList(baselineOptions)
        savedStateHandle[KEY_BASELINE_WEIGHTS] = baselineWeights.toIntArray()
        savedStateHandle[KEY_NEXT] = nextKey
        savedStateHandle[KEY_EDITING_ID] = editingId ?: 0L
        savedStateHandle[KEY_IS_NEW] = isNew
    }

    private fun restoreDraft() {
        val texts = savedStateHandle.get<ArrayList<String>>(KEY_TEXTS).orEmpty()
        val colors = savedStateHandle.get<IntArray>(KEY_COLORS) ?: IntArray(texts.size)
        val weights = savedStateHandle.get<IntArray>(KEY_WEIGHTS) ?: IntArray(texts.size) { 1 }
        val keys = savedStateHandle.get<LongArray>(KEY_IDS) ?: LongArray(texts.size) { it + 1L }
        nextKey = savedStateHandle.get<Long>(KEY_NEXT) ?: (keys.maxOrNull()?.plus(1L) ?: 1L)
        baselineTitle = savedStateHandle.get<String>(KEY_BASELINE_TITLE).orEmpty()
        baselinePalette = savedStateHandle.get<Int>(KEY_BASELINE_PALETTE) ?: 0
        baselineOptions = savedStateHandle.get<ArrayList<String>>(KEY_BASELINE_TEXTS).orEmpty()
        baselineWeights = savedStateHandle.get<IntArray>(KEY_BASELINE_WEIGHTS)?.toList()
            ?: List(baselineOptions.size) { 1 }
        val storedId = savedStateHandle.get<Long>(KEY_EDITING_ID) ?: 0L
        editingId = storedId.takeIf { it > 0L }
        val options = texts.mapIndexed { index, text ->
            EditableOption(
                key = keys.getOrElse(index) { index + 1L },
                text = text,
                colorIndex = colors.getOrElse(index) { index },
                weight = weights.getOrElse(index) { 1 }.coerceAtLeast(1),
            )
        }
        publish(
            title = savedStateHandle.get<String>(KEY_TITLE).orEmpty(),
            options = options,
            isNew = savedStateHandle.get<Boolean>(KEY_IS_NEW) ?: (editingId == null),
            loading = false,
            paletteIndex = savedStateHandle.get<Int>(KEY_PALETTE) ?: 0,
        )
    }

    private fun blank() = EditableOption(nextKey++, "", (nextKey - 2).toInt())

    private companion object {
        const val KEY_TITLE = "editor_title"
        const val KEY_PALETTE = "editor_palette"
        const val KEY_BASELINE_PALETTE = "editor_baseline_palette"
        const val KEY_TEXTS = "editor_texts"
        const val KEY_COLORS = "editor_colors"
        const val KEY_WEIGHTS = "editor_weights"
        const val KEY_IDS = "editor_keys"
        const val KEY_BASELINE_TITLE = "editor_baseline_title"
        const val KEY_BASELINE_TEXTS = "editor_baseline_texts"
        const val KEY_BASELINE_WEIGHTS = "editor_baseline_weights"
        const val KEY_NEXT = "editor_next_key"
        const val KEY_EDITING_ID = "editor_id"
        const val KEY_IS_NEW = "editor_is_new"
    }
}
