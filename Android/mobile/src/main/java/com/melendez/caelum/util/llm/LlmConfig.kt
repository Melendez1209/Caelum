package com.melendez.caelum.util.llm

/** The endpoint, model and key of the provider the assistant should use. */
data class LlmProviderConfig(
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    /** Which preset the provider came from, used to pick its web search capability. */
    val optionValue: Int = LlmProviderOption.CUSTOM.value
)

/** Supplies the active provider configuration to the assistant service, so it can be faked in tests. */
interface LlmConfigSource {
    suspend fun currentConfig(): LlmProviderConfig?
}

/** Where the assistant API keys are kept, so it can be faked in tests. */
interface LlmSecretStore {
    fun read(slot: String): String?
    fun write(slot: String, value: String)
    fun delete(slot: String)
}
