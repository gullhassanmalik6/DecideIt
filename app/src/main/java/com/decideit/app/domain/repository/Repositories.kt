package com.decideit.app.domain.repository

import com.decideit.app.domain.model.SpinRecord
import com.decideit.app.domain.model.ThemeMode
import com.decideit.app.domain.model.UserPreferences
import com.decideit.app.domain.model.Wheel
import com.decideit.app.domain.model.WheelDraft
import com.decideit.app.domain.model.WheelTemplate
import kotlinx.coroutines.flow.Flow

interface WheelRepository {
    fun observeWheels(): Flow<List<Wheel>>
    suspend fun getWheel(id: Long): Wheel?
    suspend fun save(draft: WheelDraft): Long
    suspend fun rename(id: Long, title: String)
    suspend fun duplicate(id: Long, title: String): Long
    suspend fun delete(id: Long)
    suspend fun markUsed(id: Long)
    suspend fun setFavorite(id: Long, favorite: Boolean)
}

interface HistoryRepository {
    suspend fun deleteRecord(id: Long)
    fun observeHistory(query: String = "", limit: Int = Int.MAX_VALUE, from: Long = Long.MIN_VALUE, until: Long = Long.MAX_VALUE): Flow<List<SpinRecord>>
    suspend fun record(wheelId: Long?, wheelTitle: String, selectedOption: String): Long
    suspend fun attachWheel(wheelId: Long, recordId: Long)
    suspend fun clear()
}

interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setReduceMotion(enabled: Boolean)
    suspend fun setSaveHistory(enabled: Boolean)
    suspend fun setOnboardingComplete(complete: Boolean)
    suspend fun setLastNames(names: String)
}

interface TemplateRepository {
    fun getTemplates(): List<WheelTemplate>
    fun getTemplate(key: String): WheelTemplate?
}

class WheelNotFoundException : Exception()

class StorageException(cause: Throwable) : Exception(cause)
