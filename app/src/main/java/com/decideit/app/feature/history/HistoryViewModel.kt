package com.decideit.app.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.decideit.app.domain.model.SpinRecord
import com.decideit.app.domain.repository.HistoryRepository
import com.decideit.app.domain.repository.StorageException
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

data class HistoryUiState(
    val loading: Boolean = true,
    val records: List<SpinRecord> = emptyList(),
    val query: String = "",
    val storageError: Boolean = false,
) {
    val visible: List<SpinRecord>
        get() = if (query.isBlank()) {
            records
        } else {
            records.filter {
                it.selectedOption.contains(query, ignoreCase = true) ||
                    it.wheelTitle.contains(query, ignoreCase = true)
            }
        }
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val history: HistoryRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()
    private val _storageFailed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val storageFailed: SharedFlow<Unit> = _storageFailed.asSharedFlow()

    init {
        viewModelScope.launch {
            history.observeHistory()
                .catch { error ->
                    if (error is CancellationException) throw error
                    _state.update { it.copy(loading = false, storageError = true) }
                }
                .collect { records ->
                    _state.update { it.copy(loading = false, records = records, storageError = false) }
                }
        }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun clear() {
        viewModelScope.launch {
            try {
                history.clear()
            } catch (_: StorageException) {
                _storageFailed.tryEmit(Unit)
            }
        }
    }
}
