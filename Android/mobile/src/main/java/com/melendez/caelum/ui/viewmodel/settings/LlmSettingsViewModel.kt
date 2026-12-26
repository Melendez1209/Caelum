package com.melendez.caelum.ui.viewmodel.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.melendez.caelum.R
import com.melendez.caelum.util.llm.AssistantGraph
import com.melendez.caelum.util.llm.LlmErrorKind
import com.melendez.caelum.util.llm.LlmModelsResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Drives the assistant settings list: the added providers, activation, model choice and removal. */
class LlmSettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val deps = AssistantGraph.get(application)
    private val _uiState = MutableStateFlow(LlmSettingsUiState())
    val uiState: StateFlow<LlmSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            deps.llmProviderRepository.providers.collect { providers ->
                val previous = _uiState.value.providers
                _uiState.value = _uiState.value.copy(
                    providers = providers.map { provider ->
                        val old = previous.firstOrNull { it.id == provider.id }
                        LlmProviderUi(
                            id = provider.id,
                            name = provider.name,
                            model = provider.model,
                            baseUrl = provider.baseUrl,
                            optionValue = provider.optionValue,
                            models = deps.llmProviderRepository.modelsOf(provider),
                            modelsLoading = old?.modelsLoading ?: false,
                            modelsError = old?.modelsError,
                            isActive = provider.isActive
                        )
                    }
                )
            }
        }
    }

    fun activate(id: Long) {
        viewModelScope.launch { deps.llmProviderRepository.activate(id) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { deps.llmProviderRepository.delete(id) }
    }

    fun updateModel(id: Long, model: String) {
        if (model.isBlank()) return
        viewModelScope.launch { deps.llmProviderRepository.updateModel(id, model) }
    }

    /** Re-fetches the model list of one provider and keeps its current model when still valid. */
    fun refreshModels(id: Long) {
        (val model, val baseUrl, val modelsLoading) = _uiState.value.providers.firstOrNull { it.id == id }
            ?: return
        if (modelsLoading) return
        viewModelScope.launch {
            updateProvider(id) { it.copy(modelsLoading = true, modelsError = null) }
            val key = deps.llmProviderRepository.apiKey(id)
            val result = deps.llmService.listModels(baseUrl, key)
            if (result.isSuccess) {
                val selected = model.ifBlank { result.models.firstOrNull().orEmpty() }
                deps.llmProviderRepository.updateModels(id, result.models, selected)
                updateProvider(id) {
                    it.copy(modelsLoading = false, modelsError = null)
                }
            } else {
                updateProvider(id) {
                    it.copy(modelsLoading = false, modelsError = modelsErrorText(result))
                }
            }
        }
    }

    private fun modelsErrorText(result: LlmModelsResult): String = when (result.errorKind) {
        LlmErrorKind.UNAUTHORIZED -> deps.strings.get(R.string.llm_error_unauthorized)
        LlmErrorKind.NETWORK -> deps.strings.get(R.string.llm_error_network)
        LlmErrorKind.RATE_LIMITED -> deps.strings.get(R.string.llm_error_rate_limited)
        else -> deps.strings.get(R.string.llm_models_unsupported)
    }

    private fun updateProvider(id: Long, transform: (LlmProviderUi) -> LlmProviderUi) {
        _uiState.value = _uiState.value.copy(
            providers = _uiState.value.providers.map {
                if (it.id == id) transform(it) else it
            }
        )
    }
}
