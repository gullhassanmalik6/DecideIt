package com.decideit.app.feature.templates

import androidx.lifecycle.ViewModel
import com.decideit.app.domain.model.WheelTemplate
import com.decideit.app.domain.repository.TemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class TemplatesViewModel @Inject constructor(
    templates: TemplateRepository,
) : ViewModel() {
    private val _templates = MutableStateFlow(templates.getTemplates())
    val templates: StateFlow<List<WheelTemplate>> = _templates.asStateFlow()
}
