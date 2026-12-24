package com.decideit.app.data.repository

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.decideit.app.domain.model.ThemeMode
import com.decideit.app.domain.model.UserPreferences
import com.decideit.app.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore by preferencesDataStore(name = "user_preferences")

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : PreferencesRepository {
    override val preferences: Flow<UserPreferences> = context.userPreferencesDataStore.data
        .map { prefs -> prefs.toUserPreferences() }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.e(TAG, "Unable to read preferences", error)
            emit(UserPreferences())
        }

    override suspend fun setSoundEnabled(enabled: Boolean) = edit { it[SOUND] = enabled }

    override suspend fun setHapticsEnabled(enabled: Boolean) = edit { it[HAPTICS] = enabled }

    override suspend fun setThemeMode(mode: ThemeMode) = edit { it[THEME] = mode.name }

    override suspend fun setReduceMotion(enabled: Boolean) = edit { it[REDUCE_MOTION] = enabled }

    override suspend fun setSaveHistory(enabled: Boolean) = edit { it[SAVE_HISTORY] = enabled }

    override suspend fun setOnboardingComplete(complete: Boolean) = edit { it[ONBOARDING] = complete }

    override suspend fun setLastNames(names: String) = edit { it[LAST_NAMES] = names }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.userPreferencesDataStore.edit(block)
    }

    private fun Preferences.toUserPreferences(): UserPreferences = UserPreferences(
        soundEnabled = this[SOUND] ?: true,
        hapticsEnabled = this[HAPTICS] ?: true,
        themeMode = ThemeMode.fromStored(this[THEME]),
        reduceMotion = this[REDUCE_MOTION] ?: false,
        saveHistory = this[SAVE_HISTORY] ?: true,
        onboardingComplete = this[ONBOARDING] ?: false,
        lastNames = this[LAST_NAMES].orEmpty(),
    )

    private companion object {
        const val TAG = "PreferencesRepository"
        val SOUND = booleanPreferencesKey("sound_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val THEME = stringPreferencesKey("theme_mode")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val ONBOARDING = booleanPreferencesKey("onboarding_complete")
        val LAST_NAMES = stringPreferencesKey("last_names")
    }
}
