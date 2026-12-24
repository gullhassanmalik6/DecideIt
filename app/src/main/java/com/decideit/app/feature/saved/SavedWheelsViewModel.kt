package com.decideit.app.feature.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.decideit.app.domain.model.Wheel
import com.decideit.app.domain.repository.StorageException
import com.decideit.app.domain.repository.WheelNotFoundException
import com.decideit.app.domain.repository.WheelRepository
import com.decideit.app.domain.rules.WheelLimits
import com.decideit.app.domain.rules.WheelValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SavedSort { RECENT, NAME }

data class SavedUiState(
    val loading: Boolean = true,
    val wheels: List<Wheel> = emptyList(),
    val query: String = "",
    val favoritesOnly: Boolean = false,
    val sort: SavedSort = SavedSort.RECENT,
    val storageError: Boolean = false,
) {
    val visible: List<Wheel>
        get() {
            val filtered = wheels.filter { wheel ->
                (!favoritesOnly || wheel.isFavorite) &&
                    (query.isBlank() || wheel.title.contains(query, ignoreCase = true))
            }
            return when (sort) {
                SavedSort.RECENT -> filtered.sortedByDescending { it.lastUsedAt }
                SavedSort.NAME -> filtered.sortedBy { it.title.lowercase() }
            }
        }
}

sealed interface SavedEvent {
    data object StorageFailed : SavedEvent
    data object MissingWheel : SavedEvent
}

@HiltViewModel
class SavedWheelsViewModel @Inject constructor(
    private val wheels: WheelRepository,
    private val validator: WheelValidator,
    private val limits: WheelLimits,
) : ViewModel() {
    val maxTitleLength: Int get() = limits.maxTitleLength
    private val _state = MutableStateFlow(SavedUiState())
    val state: StateFlow<SavedUiState> = _state.asStateFlow()
    private val _events = MutableSharedFlow<SavedEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SavedEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            wheels.observeWheels()
                .catch { error ->
                    if (error is CancellationException) throw error
                    _state.update { it.copy(loading = false, storageError = true) }
                }
                .collect { list ->
                    _state.update { it.copy(loading = false, wheels = list, storageError = false) }
                }
        }
    }

    fun rename(id: Long, title: String): Boolean {
        val clipped = validator.clip(title)
        if (validator.titleProblem(clipped) != null) return false
        viewModelScope.launch { run { wheels.rename(id, clipped) } }
        return true
    }

    fun duplicate(id: Long, requestedTitle: String) {
        viewModelScope.launch { run { wheels.duplicate(id, validator.clip(requestedTitle)) } }
    }

    fun delete(id: Long) {
        viewModelScope.launch { run { wheels.delete(id) } }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun setFavoritesOnly(enabled: Boolean) {
        _state.update { it.copy(favoritesOnly = enabled) }
    }

    fun setSort(sort: SavedSort) {
        _state.update { it.copy(sort = sort) }
    }

    fun toggleFavorite(wheel: Wheel) {
        viewModelScope.launch { run { wheels.setFavorite(wheel.id, !wheel.isFavorite) } }
    }

    private suspend fun run(block: suspend () -> Unit) {
        try {
            block()
        } catch (_: WheelNotFoundException) {
            _events.tryEmit(SavedEvent.MissingWheel)
        } catch (_: StorageException) {
            _events.tryEmit(SavedEvent.StorageFailed)
        }
    }
}
