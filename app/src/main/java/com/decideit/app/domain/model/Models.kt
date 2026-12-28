package com.decideit.app.domain.model

data class Wheel(
    val id: Long,
    val title: String,
    val options: List<WheelOption>,
    val createdAt: Long,
    val updatedAt: Long,
    val lastUsedAt: Long,
    val paletteIndex: Int = 0,
    val isFavorite: Boolean = false,
)

data class WheelOption(
    val id: Long,
    val text: String,
    val orderIndex: Int,
    val colorIndex: Int,
    val weight: Int = 1,
)

data class DraftOption(
    val text: String,
    val colorIndex: Int,
    val weight: Int = 1,
)

data class WheelDraft(
    val id: Long?,
    val title: String,
    val options: List<DraftOption>,
    val paletteIndex: Int = 0,
    val isFavorite: Boolean = false,
)

data class WheelTemplate(
    val key: String,
    val title: String,
    val options: List<String>,
    val category: String = "",
)

data class SpinRecord(
    val id: Long,
    val wheelId: Long?,
    val wheelTitle: String,
    val selectedOption: String,
    val spunAt: Long,
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    companion object {
        fun fromStored(value: String?): ThemeMode = entries.find { it.name == value } ?: SYSTEM
    }
}

data class UserPreferences(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val reduceMotion: Boolean = false,
    val saveHistory: Boolean = true,
    val onboardingComplete: Boolean = false,
    val lastNames: String = "",
)
