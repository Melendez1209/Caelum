package com.melendez.caelum.util.llm

import com.melendez.caelum.R

/**
 * The model behind the assistant. Reads the active provider configuration, then sends the
 * conversation to an OpenAI-compatible endpoint through [client].
 */
class LlmService(
    private val config: LlmConfigSource,
    private val strings: LlmStrings,
    private val client: OpenAiCompatibleLlmClient = OpenAiCompatibleLlmClient()
) {

    /** How many conversation turns are sent, counting from the most recent. */
    private val maxHistoryMessages = 20

    suspend fun isConfigured(): Boolean {
        val active = config.currentConfig() ?: return false
        return active.baseUrl.isNotBlank() &&
                active.model.isNotBlank() &&
                active.apiKey.isNotBlank()
    }

    /** Cancels the in-flight completion, e.g. when the user presses stop. */
    fun cancelActive() = client.cancelActive()

    /**
     * Sends the conversation and streams the reply through [progress]. The system prompt is only
     * stated on the session's first request; the exam data is labelled as data and kept out of the
     * history the student sees.
     */
    suspend fun complete(
        history: List<LlmMessage>,
        context: String? = null,
        progress: ((String) -> Unit)? = null,
        includeSystemPrompt: Boolean = true
    ): LlmResult {
        val active = config.currentConfig() ?: return LlmResult.failure(LlmErrorKind.NOT_CONFIGURED)
        if (active.baseUrl.isBlank() || active.model.isBlank() || active.apiKey.isBlank()) {
            return LlmResult.failure(LlmErrorKind.NOT_CONFIGURED)
        }

        val messages = mutableListOf<LlmMessage>()
        if (includeSystemPrompt) {
            messages += LlmMessage.system(strings.get(R.string.llm_system_prompt))
        }
        if (!context.isNullOrBlank()) {
            messages += LlmMessage.system(
                strings.get(R.string.llm_exam_context_lead) + "\n\n" + context
            )
        }
        messages += history.takeLast(maxHistoryMessages)

        return client.complete(
            active.baseUrl,
            active.apiKey,
            active.model,
            messages,
            progress = progress
        )
    }

    /**
     * Produces a one-shot summary from a single [instruction] and the exam [context]. Unlike
     * [complete] there is no conversation history and no streaming, because a summary card only
     * needs the final text.
     */
    suspend fun summarize(
        instruction: String,
        context: String? = null,
        maxTokens: Int = 700
    ): LlmResult {
        val active = config.currentConfig() ?: return LlmResult.failure(LlmErrorKind.NOT_CONFIGURED)
        if (active.baseUrl.isBlank() || active.model.isBlank() || active.apiKey.isBlank()) {
            return LlmResult.failure(LlmErrorKind.NOT_CONFIGURED)
        }

        val messages = mutableListOf<LlmMessage>()
        messages += LlmMessage.system(strings.get(R.string.llm_system_prompt))
        if (!context.isNullOrBlank()) {
            messages += LlmMessage.system(
                strings.get(R.string.llm_exam_context_lead) + "\n\n" + context
            )
        }
        messages += LlmMessage.user(instruction)

        return client.complete(
            active.baseUrl,
            active.apiKey,
            active.model,
            messages,
            stream = false,
            maxTokens = maxTokens
        )
    }

    /** Tests configuration typed into the add dialogue without saving it first. */
    suspend fun testConnection(baseUrl: String, model: String, apiKey: String): LlmResult {
        if (baseUrl.isBlank() || model.isBlank() || apiKey.isBlank()) {
            return LlmResult.failure(LlmErrorKind.NOT_CONFIGURED)
        }
        return client.testConnection(baseUrl.trim(), apiKey.trim(), model.trim())
    }

    /** Fetches the model ids a provider exposes, for the add dialogue and the settings list. */
    suspend fun listModels(baseUrl: String, apiKey: String): LlmModelsResult {
        if (baseUrl.isBlank() || apiKey.isBlank()) {
            return LlmModelsResult.failure(LlmErrorKind.NOT_CONFIGURED)
        }
        return client.listModels(baseUrl.trim(), apiKey.trim())
    }

    /** Asks the model for a short title; returns an empty string when it is unavailable. */
    suspend fun generateTitle(firstMessage: String): String {
        val active = config.currentConfig() ?: return ""
        if (active.baseUrl.isBlank() || active.model.isBlank() || active.apiKey.isBlank()) {
            return ""
        }

        val prompt = strings.format(R.string.llm_title_prompt, firstMessage)
        val result = client.complete(
            active.baseUrl,
            active.apiKey,
            active.model,
            listOf(LlmMessage.user(prompt)),
            stream = false,
            maxTokens = 48
        )
        if (!result.isSuccess) return ""

        val title = result.content.trim().ifEmpty { return "" }
        val firstLine = title.lineSequence().first().trim()
        return firstLine.take(40)
    }
}
