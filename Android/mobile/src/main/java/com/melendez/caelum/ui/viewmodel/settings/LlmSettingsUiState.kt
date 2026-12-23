package com.melendez.caelum.ui.viewmodel.settings

import com.melendez.caelum.util.llm.LlmProviderOption

/** One added provider as shown in the settings list. */
data class LlmProviderUi(
    val id: Long,
    val name: String,
    val model: String,
    /** Never rendered; only used to request the local-network permission when it is local. */
    val baseUrl: String,
    val optionValue: Int = LlmProviderOption.CUSTOM.value,
    val models: List<String> = emptyList(),
    val modelsLoading: Boolean = false,
    val modelsError: String? = null,
    val isActive: Boolean = false
)

data class LlmSettingsUiState(
    val providers: List<LlmProviderUi> = emptyList(),
    val message: String? = null
)
