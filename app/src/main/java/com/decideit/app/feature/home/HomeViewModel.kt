package com.decideit.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.decideit.app.domain.model.Wheel
import com.decideit.app.domain.model.WheelTemplate
import com.decideit.app.domain.repository.TemplateRepository
import com.decideit.app.domain.repository.WheelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeHero(
    val title: String,
    val options: List<String>,
    val colors: List<Int>,
    val weights: List<Int>,
    val paletteIndex: Int,
)

data class HomeUiState(
    val loading: Boolean = true,
    val recent: List<Wheel> = emptyList(),
    val templates: List<WheelTemplate> = emptyList(),
    val storageError: Boolean = false,
) {
    val quickSpinWheel: Wheel? get() = recent.firstOrNull()
    val hero: HomeHero
        get() {
            val wheel = quickSpinWheel
            if (wheel != null) {
                return HomeHero(
                    title = wheel.title,
                    options = wheel.options.map { it.text },
                    colors = wheel.options.map { it.colorIndex },
                    weights = wheel.options.map { it.weight },
                    paletteIndex = wheel.paletteIndex,
                )
            }
            val template = templates.firstOrNull()
            return HomeHero(
                title = template?.title.orEmpty(),
                options = template?.options.orEmpty(),
                colors = template?.options?.indices?.toList().orEmpty(),
                weights = List(template?.options?.size ?: 0) { 1 },
                paletteIndex = 0,
            )
        }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val wheels: WheelRepository,
    private val templates: TemplateRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState(templates = templates.getTemplates()))
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var selectedId: Long? = null
    private var available = emptyList<Wheel>()

    init {
        observe()
    }

    fun selectWheel(id: Long) {
        selectedId = id
        _state.update { it.copy(recent = selectedFirst()) }
    }

    private fun selectedFirst(): List<Wheel> {
        val selected = available.firstOrNull { it.id == selectedId }
        return if (selected == null) available.take(RECENT_LIMIT)
        else listOf(selected) + available.asSequence().filterNot { it.id == selectedId }.take(RECENT_LIMIT - 1).toList()
    }

    private fun observe() {
        viewModelScope.launch {
            wheels.observeWheels()
                .catch { error ->
                    if (error is CancellationException) throw error
                    _state.update { it.copy(loading = false, storageError = true) }
                }
                .collect { wheels ->
                    available = wheels
                    _state.update {
                        it.copy(
                            loading = false,
                            recent = selectedFirst(),
                            storageError = false,
                            templates = templates.getTemplates(),
                        )
                    }
                }
        }
    }

    private companion object {
        const val RECENT_LIMIT = 8
    }
}
