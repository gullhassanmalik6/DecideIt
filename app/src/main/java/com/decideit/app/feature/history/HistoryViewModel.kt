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
    val more: Boolean = false,
    val storageError: Boolean = false,
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val history: HistoryRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()
    private val _storageFailed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val storageFailed: SharedFlow<Unit> = _storageFailed.asSharedFlow()

    var dayFilter = 0
        private set

    fun filterDay(index: Int) {
        dayFilter = index
        limit = 50
        load()
    }

    private var query = ""
    private var limit = 50
    private var subscription: kotlinx.coroutines.Job? = null

    init { load() }

    private fun load() {
        subscription?.cancel()
        _state.update { it.copy(loading = true, storageError = false) }
        subscription = viewModelScope.launch {
            val midnight = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
                if (dayFilter == 2) add(java.util.Calendar.DATE, -1)
            }
            val start = if (dayFilter == 0) Long.MIN_VALUE else midnight.timeInMillis
            midnight.add(java.util.Calendar.DATE, 1)
            val end = if (dayFilter == 0) Long.MAX_VALUE else midnight.timeInMillis
            history.observeHistory(query, limit + 1, start, end)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _state.update { it.copy(loading = false, storageError = true) }
                    _storageFailed.emit(Unit)
                }
                .collect { rows ->
                    _state.value = HistoryUiState(false, rows.take(limit), rows.size > limit)
                }
        }
    }

    fun setQuery(value: String) {
        if (value.trim() == query) return
        query = value.trim()
        limit = 50
        load()
    }

    fun loadMore() {
        if (_state.value.more && !_state.value.loading) {
            limit += 50
            load()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            try {
                history.deleteRecord(id)
            } catch (_: StorageException) {
                _storageFailed.emit(Unit)
            }
        }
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
