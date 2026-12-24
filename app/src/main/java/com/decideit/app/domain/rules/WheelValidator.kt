package com.decideit.app.domain.rules

enum class TitleProblem {
    Blank,
    TooLong,
}

enum class OptionsProblem {
    TooFew,
    TooMany,
}

data class WheelAssessment(
    val normalizedTitle: String,
    val keptOptions: List<String>,
    val titleProblem: TitleProblem?,
    val optionsProblem: OptionsProblem?,
    val duplicateExample: String?,
) {
    val canSave: Boolean get() = titleProblem == null && optionsProblem == null
}

class WheelValidator(
    private val limits: WheelLimits,
) {
    fun assess(title: String, optionTexts: List<String>): WheelAssessment {
        val normalizedTitle = title.trim()
        val titleProblem = when {
            normalizedTitle.isEmpty() -> TitleProblem.Blank
            normalizedTitle.length > limits.maxTitleLength -> TitleProblem.TooLong
            else -> null
        }
        val keptOptions = optionTexts.map { it.trim() }.filter { it.isNotEmpty() }
        val optionsProblem = when {
            keptOptions.size < limits.minOptions -> OptionsProblem.TooFew
            keptOptions.size > limits.maxOptions -> OptionsProblem.TooMany
            else -> null
        }
        val duplicateExample = keptOptions
            .groupBy { it.lowercase() }
            .values
            .firstOrNull { it.size > 1 }
            ?.first()
        return WheelAssessment(
            normalizedTitle = normalizedTitle,
            keptOptions = keptOptions,
            titleProblem = titleProblem,
            optionsProblem = optionsProblem,
            duplicateExample = duplicateExample,
        )
    }

    fun titleProblem(title: String): TitleProblem? = when {
        title.trim().isEmpty() -> TitleProblem.Blank
        title.trim().length > limits.maxTitleLength -> TitleProblem.TooLong
        else -> null
    }

    fun clip(text: String): String = text.trim().take(limits.maxTitleLength)
}
