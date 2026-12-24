package com.decideit.app.testing

import com.decideit.app.domain.model.DraftOption
import com.decideit.app.domain.model.SpinRecord
import com.decideit.app.domain.model.ThemeMode
import com.decideit.app.domain.model.UserPreferences
import com.decideit.app.domain.model.Wheel
import com.decideit.app.domain.model.WheelDraft
import com.decideit.app.domain.model.WheelOption
import com.decideit.app.domain.model.WheelTemplate
import com.decideit.app.domain.repository.HistoryRepository
import com.decideit.app.domain.repository.PreferencesRepository
import com.decideit.app.domain.repository.TemplateRepository
import com.decideit.app.domain.repository.WheelNotFoundException
import com.decideit.app.domain.repository.WheelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeWheelRepository : WheelRepository {
    private val wheels = MutableStateFlow<List<Wheel>>(emptyList())
    private var nextId = 1L
    private var nextOptionId = 1L

    override fun observeWheels(): Flow<List<Wheel>> = wheels.map { list ->
        list.sortedByDescending { it.lastUsedAt }
    }

    override suspend fun getWheel(id: Long): Wheel? = wheels.value.firstOrNull { it.id == id }

    override suspend fun save(draft: WheelDraft): Long {
        val now = 1_000L + nextId
        val existing = draft.id?.let { id -> wheels.value.firstOrNull { it.id == id } }
        if (draft.id != null && existing == null) throw WheelNotFoundException()
        val id = existing?.id ?: nextId++
        val wheel = Wheel(
            id = id,
            title = draft.title.trim(),
            options = draft.options.mapIndexed { index, option ->
                WheelOption(nextOptionId++, option.text, index, option.colorIndex, option.weight)
            },
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            lastUsedAt = existing?.lastUsedAt ?: now,
            paletteIndex = draft.paletteIndex,
            isFavorite = existing?.isFavorite ?: draft.isFavorite,
        )
        wheels.update { current -> current.filterNot { it.id == id } + wheel }
        return id
    }

    override suspend fun rename(id: Long, title: String) {
        val current = getWheel(id) ?: throw WheelNotFoundException()
        save(
            WheelDraft(
                id = id,
                title = title,
                options = current.options.map { DraftOption(it.text, it.colorIndex, it.weight) },
                paletteIndex = current.paletteIndex,
                isFavorite = current.isFavorite,
            ),
        )
    }

    override suspend fun duplicate(id: Long, title: String): Long {
        val current = getWheel(id) ?: throw WheelNotFoundException()
        return save(
            WheelDraft(
                id = null,
                title = title,
                options = current.options.map { DraftOption(it.text, it.colorIndex, it.weight) },
                paletteIndex = current.paletteIndex,
            ),
        )
    }

    override suspend fun delete(id: Long) {
        wheels.update { current -> current.filterNot { it.id == id } }
    }

    override suspend fun markUsed(id: Long) {
        wheels.update { current ->
            current.map { wheel -> if (wheel.id == id) wheel.copy(lastUsedAt = wheel.lastUsedAt + 1) else wheel }
        }
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        val current = getWheel(id) ?: throw WheelNotFoundException()
        wheels.update { list ->
            list.map { wheel -> if (wheel.id == id) current.copy(isFavorite = favorite) else wheel }
        }
    }
}

class FakeHistoryRepository : HistoryRepository {
    private val records = MutableStateFlow<List<SpinRecord>>(emptyList())
    private var nextId = 1L

    override fun observeHistory(): Flow<List<SpinRecord>> = records

    override suspend fun record(wheelId: Long?, wheelTitle: String, selectedOption: String) {
        records.update {
            it + SpinRecord(nextId++, wheelId, wheelTitle, selectedOption, nextId)
        }
    }

    override suspend fun attachWheel(wheelId: Long, wheelTitle: String, selectedOption: String) {
        records.update { current ->
            val index = current.indexOfLast {
                it.wheelId == null && it.wheelTitle == wheelTitle && it.selectedOption == selectedOption
            }
            if (index < 0) current else current.toMutableList().also { list ->
                list[index] = list[index].copy(wheelId = wheelId)
            }
        }
    }

    override suspend fun clear() {
        records.value = emptyList()
    }

    fun snapshot(): List<SpinRecord> = records.value
}

class FakePreferencesRepository(
    initial: UserPreferences = UserPreferences(),
) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state

    override suspend fun setSoundEnabled(enabled: Boolean) = state.update { it.copy(soundEnabled = enabled) }
    override suspend fun setHapticsEnabled(enabled: Boolean) = state.update { it.copy(hapticsEnabled = enabled) }
    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
    override suspend fun setReduceMotion(enabled: Boolean) = state.update { it.copy(reduceMotion = enabled) }
    override suspend fun setSaveHistory(enabled: Boolean) = state.update { it.copy(saveHistory = enabled) }
    override suspend fun setOnboardingComplete(complete: Boolean) = state.update { it.copy(onboardingComplete = complete) }
    override suspend fun setLastNames(names: String) = state.update { it.copy(lastNames = names) }
}

class FakeTemplateRepository : TemplateRepository {
    private val templates = listOf(
        WheelTemplate("eat", "What should I eat?", listOf("Pizza", "Soup", "Salad")),
    )

    override fun getTemplates(): List<WheelTemplate> = templates

    override fun getTemplate(key: String): WheelTemplate? = templates.firstOrNull { it.key == key }
}
