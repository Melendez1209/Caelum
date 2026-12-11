package com.melendez.caelum.ui.viewmodel.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.melendez.caelum.R
import com.melendez.caelum.util.llm.AssistantGraph
import com.melendez.caelum.util.llm.LlmErrorKind
import com.melendez.caelum.util.llm.LlmModelsResult
import com.melendez.caelum.util.llm.LlmProviderOption
import com.melendez.caelum.util.llm.LlmProviderPresets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** State of the add-provider sheet, shared by the settings page and the onboarding guide. */
data class LlmProviderEditorUiState(
    val option: LlmProviderOption = LlmProviderOption.LONG_CAT,
    val name: String = "",
    val baseUrl: String = LlmProviderPresets.LONG_CAT.defaultBaseUrl,
    val apiKey: String = "",
    val model: String = "",
    val models: List<String> = emptyList(),
    val isLoadingModels: Boolean = false,
    val modelsError: String? = null,
    /** True when the provider has no model-list endpoint, so the model is typed by hand. */
    val modelsUnavailable: Boolean = false,
    val isTesting: Boolean = false,
    val message: String? = null,
    val saved: Boolean = false
)

/**
 * Drives the add-provider sheet: filling the endpoint and key, fetching the available models and
 * saving the provider. The API key only ever lives in this state and is written to the secret
 * store on save.
 */
class LlmProviderEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val deps = AssistantGraph.get(application)
    private val _uiState = MutableStateFlow(LlmProviderEditorUiState())
    val uiState: StateFlow<LlmProviderEditorUiState> = _uiState.asStateFlow()

    fun onOptionChange(option: LlmProviderOption) {
        val preset = LlmProviderPresets.find(option)
        val state = _uiState.value
        _uiState.value = state.copy(
            option = option,
            name = deps.strings.get(option.labelRes),
            baseUrl = preset.defaultBaseUrl,
            model = preset.defaultModel,
            models = emptyList(),
            modelsUnavailable = false,
            modelsError = null,
            message = null
        )
    }

    fun onNameChange(value: String) {
        _uiState.value = _uiState.value.copy(name = value, message = null)
    }

    fun onBaseUrlChange(value: String) {
        _uiState.value = _uiState.value.copy(baseUrl = value, message = null)
    }

    fun onApiKeyChange(value: String) {
        _uiState.value = _uiState.value.copy(apiKey = value, message = null)
    }

    fun onModelChange(value: String) {
        _uiState.value = _uiState.value.copy(model = value, message = null)
    }

    /**
     * Tests the endpoint by asking for its model list. On success the models are shown for the
     * student to pick; on failure the sheet falls back to typing a model name by hand.
     */
    fun fetchModels() {
        val state = _uiState.value
        if (state.isLoadingModels || state.baseUrl.isBlank() || state.apiKey.isBlank()) return
        _uiState.value = state.copy(isLoadingModels = true, modelsError = null, message = null)
        viewModelScope.launch {
            val result = deps.llmService.listModels(state.baseUrl, state.apiKey)
            if (result.isSuccess) {
                val current = _uiState.value.model
                val selected = when {
                    current.isBlank() -> result.models.firstOrNull().orEmpty()
                    current in result.models -> current
                    else -> result.models.firstOrNull().orEmpty()
                }
                _uiState.value = _uiState.value.copy(
                    isLoadingModels = false,
                    models = result.models,
                    model = selected,
                    modelsUnavailable = false
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoadingModels = false,
                    modelsUnavailable = true,
                    modelsError = modelsErrorText(result)
                )
            }
        }
    }

    /** Verifies a manually typed model with a real completion, for providers without a model list. */
    fun testConnection() {
        val state = _uiState.value
        if (state.isTesting || state.baseUrl.isBlank() || state.model.isBlank()) return
        _uiState.value = state.copy(isTesting = true, message = null, modelsError = null)
        viewModelScope.launch {
            val result = deps.llmService.testConnection(
                state.baseUrl,
                state.model,
                state.apiKey
            )
            val message = if (result.isSuccess) {
                deps.strings.get(R.string.llm_test_success)
            } else {
                deps.strings.format(
                    R.string.llm_test_failure,
                    result.message.ifBlank { deps.strings.get(R.string.llm_error_unknown) }
                )
            }
            _uiState.value = _uiState.value.copy(isTesting = false, message = message)
        }
    }

    fun save() {
        val state = _uiState.value
        val name = state.name.trim().ifBlank { deps.strings.get(state.option.labelRes) }
        if (state.baseUrl.isBlank() || state.model.isBlank() || state.apiKey.isBlank()) {
            _uiState.value = state.copy(
                message = deps.strings.get(R.string.llm_error_not_configured)
            )
            return
        }
        viewModelScope.launch {
            deps.llmProviderRepository.add(
                name = name,
                baseUrl = state.baseUrl,
                model = state.model,
                optionValue = state.option.value,
                apiKey = state.apiKey,
                models = state.models
            )
            _uiState.value = _uiState.value.copy(saved = true)
        }
    }

    private fun modelsErrorText(result: LlmModelsResult): String = when (result.errorKind) {
        LlmErrorKind.UNAUTHORIZED -> deps.strings.get(R.string.llm_error_unauthorized)
        LlmErrorKind.NETWORK -> deps.strings.get(R.string.llm_error_network)
        LlmErrorKind.RATE_LIMITED -> deps.strings.get(R.string.llm_error_rate_limited)
        else -> deps.strings.get(R.string.llm_models_unsupported)
    }
}
