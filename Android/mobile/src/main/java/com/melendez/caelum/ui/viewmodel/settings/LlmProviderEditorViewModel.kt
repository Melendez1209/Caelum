package com.melendez.caelum.ui.viewmodel.settings

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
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
    /** No preset is selected until the user picks one, so LongCat is not preselected. */
    val option: LlmProviderOption? = null,
    val models: List<String> = emptyList(),
    val isLoadingModels: Boolean = false,
    val modelsError: String? = null,
    /** True when the provider has no model-list endpoint, so the model is typed by hand. */
    val modelsUnavailable: Boolean = false,
    val isTesting: Boolean = false,
    /** True once the endpoint, key and model have passed a connection test. */
    val tested: Boolean = false,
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

    // The name does not affect connectivity, so editing it must not invalidate a passing test.
    val nameState = TextFieldState(onTextChanged = { clearMessageOnly() })
    val baseUrlState = TextFieldState(onTextChanged = { invalidateTest() })
    val apiKeyState = TextFieldState(onTextChanged = { invalidateTest() })
    val modelState = TextFieldState(onTextChanged = { clearMessage() })

    val name: String get() = nameState.text.toString()
    val baseUrl: String get() = baseUrlState.text.toString()
    val apiKey: String get() = apiKeyState.text.toString()
    val model: String get() = modelState.text.toString()

    fun onOptionChange(option: LlmProviderOption) {
        (val defaultBaseUrl, val defaultModel) = LlmProviderPresets.find(option)
        nameState.setTextAndPlaceCursorAtEnd(deps.strings.get(option.labelRes))
        baseUrlState.setTextAndPlaceCursorAtEnd(defaultBaseUrl)
        modelState.setTextAndPlaceCursorAtEnd(defaultModel)
        _uiState.value = _uiState.value.copy(
            option = option,
            models = emptyList(),
            modelsUnavailable = false,
            modelsError = null,
            tested = false,
            message = null
        )
    }

    fun onModelChange(value: String) {
        modelState.setTextAndPlaceCursorAtEnd(value)
        // Picking from the verified list keeps the test valid; typing one by hand does not.
        _uiState.value = _uiState.value.copy(tested = _uiState.value.models.isNotEmpty())
    }

    /**
     * Tests the endpoint by asking for its model list. On success the models are shown for the
     * student to pick; on failure the sheet falls back to typing a model name by hand.
     */
    fun fetchModels() {
        if (_uiState.value.isLoadingModels || baseUrl.isBlank() || apiKey.isBlank()) return
        _uiState.value =
            _uiState.value.copy(isLoadingModels = true, modelsError = null, message = null)
        viewModelScope.launch {
            val result = deps.llmService.listModels(baseUrl, apiKey)
            if (result.isSuccess) {
                val current = model
                val selected = when {
                    current.isBlank() -> result.models.firstOrNull().orEmpty()
                    current in result.models -> current
                    else -> result.models.firstOrNull().orEmpty()
                }
                modelState.setTextAndPlaceCursorAtEnd(selected)
                _uiState.value = _uiState.value.copy(
                    isLoadingModels = false,
                    models = result.models,
                    modelsUnavailable = false,
                    tested = true
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoadingModels = false,
                    modelsUnavailable = true,
                    modelsError = modelsErrorText(result),
                    tested = false
                )
            }
        }
    }

    /**
     * Runs the connection test: fetches the model list when the provider exposes one, otherwise
     * verifies the typed model with a real completion. A successful test unlocks saving.
     */
    fun testConnection() {
        val state = _uiState.value
        if (state.isTesting || state.isLoadingModels) return
        if (baseUrl.isBlank() || model.isBlank() || apiKey.isBlank()) {
            _uiState.value = state.copy(
                message = deps.strings.get(R.string.llm_error_not_configured)
            )
            return
        }
        if (state.modelsUnavailable) {
            testTypedModel()
        } else {
            fetchModels()
        }
    }

    /** Verifies a manually typed model with a real completion, for providers without a model list. */
    private fun testTypedModel() {
        if (_uiState.value.isTesting) return
        _uiState.value = _uiState.value
            .copy(isTesting = true, message = null, modelsError = null, tested = false)
        viewModelScope.launch {
            (val isSuccess, val message1 = message) = deps.llmService.testConnection(
                baseUrl,
                model,
                apiKey
            )
            val message = if (isSuccess) {
                deps.strings.get(R.string.llm_test_success)
            } else {
                deps.strings.format(
                    R.string.llm_test_failure,
                    message1.ifBlank { deps.strings.get(R.string.llm_error_unknown) }
                )
            }
            _uiState.value = _uiState.value.copy(
                isTesting = false,
                message = message,
                tested = isSuccess
            )
        }
    }

    fun save() {
        if (!_uiState.value.tested) return
        // A hand-typed endpoint has no preset; fall back to the endpoint itself as the name.
        val option = _uiState.value.option
        val name = this.name.trim()
            .ifBlank { option?.let { deps.strings.get(it.labelRes) }.orEmpty() }
            .ifBlank { baseUrl }
        if (baseUrl.isBlank() || model.isBlank() || apiKey.isBlank()) {
            _uiState.value = _uiState.value.copy(
                message = deps.strings.get(R.string.llm_error_not_configured)
            )
            return
        }
        viewModelScope.launch {
            deps.llmProviderRepository.add(
                name = name,
                baseUrl = baseUrl,
                model = model,
                optionValue = option?.value ?: LlmProviderOption.NONE_VALUE,
                apiKey = apiKey,
                models = _uiState.value.models
            )
            _uiState.value = _uiState.value.copy(saved = true)
        }
    }

    private fun clearMessage() {
        if (_uiState.value.message != null || _uiState.value.tested) {
            _uiState.value = _uiState.value.copy(message = null, tested = false)
        }
    }

    /** Clears a stale message without invalidating a passing connection test. */
    private fun clearMessageOnly() {
        if (_uiState.value.message != null) {
            _uiState.value = _uiState.value.copy(message = null)
        }
    }

    /** Editing the endpoint or key invalidates the fetched model list as well as the test. */
    private fun invalidateTest() {
        clearMessage()
        if (_uiState.value.models.isNotEmpty() || _uiState.value.modelsUnavailable) {
            _uiState.value = _uiState.value.copy(
                models = emptyList(),
                modelsUnavailable = false,
                modelsError = null
            )
        }
    }

    private fun modelsErrorText(result: LlmModelsResult): String = when (result.errorKind) {
        LlmErrorKind.UNAUTHORIZED -> deps.strings.get(R.string.llm_error_unauthorized)
        LlmErrorKind.NETWORK -> deps.strings.get(R.string.llm_error_network)
        LlmErrorKind.RATE_LIMITED -> deps.strings.get(R.string.llm_error_rate_limited)
        else -> deps.strings.get(R.string.llm_models_unsupported)
    }
}
