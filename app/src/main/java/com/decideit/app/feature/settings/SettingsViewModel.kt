package com.decideit.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.decideit.app.domain.model.ThemeMode
import com.decideit.app.domain.model.UserPreferences
import com.decideit.app.domain.repository.HistoryRepository
import com.decideit.app.domain.repository.PreferencesRepository
import com.decideit.app.domain.repository.StorageException
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
    private val history: HistoryRepository,
) : ViewModel() {
    val preferencesState: StateFlow<UserPreferences> = preferences.preferences.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserPreferences(),
    )
    private val _historyCleared = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    val historyCleared: SharedFlow<Boolean> = _historyCleared.asSharedFlow()

    val messages = MutableSharedFlow<Int>(extraBufferCapacity = 1)

    fun forgetNames() = update {
        preferences.setLastNames("")
        messages.tryEmit(com.decideit.app.R.string.names_cleared)
    }

    fun setSound(enabled: Boolean) = update { preferences.setSoundEnabled(enabled) }

    fun setHaptics(enabled: Boolean) = update { preferences.setHapticsEnabled(enabled) }

    fun setReduceMotion(enabled: Boolean) = update { preferences.setReduceMotion(enabled) }

    fun setSaveHistory(enabled: Boolean) = update { preferences.setSaveHistory(enabled) }

    fun setTheme(mode: ThemeMode) = update { preferences.setThemeMode(mode) }

    fun clearHistory() {
        viewModelScope.launch {
            try {
                history.clear()
                _historyCleared.tryEmit(true)
            } catch (_: StorageException) {
                _historyCleared.tryEmit(false)
            }
        }
    }

    private fun update(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (_: java.io.IOException) {
                messages.tryEmit(com.decideit.app.R.string.storage_error_message)
            }
        }
    }
}
