package com.decideit.app.data.repository

import android.content.Context
import com.decideit.app.R
import com.decideit.app.domain.model.WheelTemplate
import com.decideit.app.domain.repository.TemplateRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TemplateRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : TemplateRepository {
    private val specs = listOf(
        Spec("eat", R.string.template_eat_title, R.array.template_eat_options),
        Spec("movie", R.string.template_movie_title, R.array.template_movie_options),
        Spec("study", R.string.template_study_title, R.array.template_study_options),
        Spec("weekend", R.string.template_weekend_title, R.array.template_weekend_options),
        Spec("tasks", R.string.template_tasks_title, R.array.template_tasks_options),
        Spec("chores", R.string.template_chores_title, R.array.template_chores_options),
        Spec("games", R.string.template_games_title, R.array.template_games_options),
        Spec("exercise", R.string.template_exercise_title, R.array.template_exercise_options),
        Spec("travel", R.string.template_travel_title, R.array.template_travel_options),
        Spec("first", R.string.template_first_title, R.array.template_first_options),
    )

    override fun getTemplates(): List<WheelTemplate> = specs.map { it.toTemplate() }

    override fun getTemplate(key: String): WheelTemplate? = specs.firstOrNull { it.key == key }?.toTemplate()

    private fun Spec.toTemplate(): WheelTemplate = WheelTemplate(
        key = key,
        title = context.getString(titleRes),
        options = context.resources.getStringArray(optionsRes).toList(),
    )

    private data class Spec(val key: String, val titleRes: Int, val optionsRes: Int)
}
