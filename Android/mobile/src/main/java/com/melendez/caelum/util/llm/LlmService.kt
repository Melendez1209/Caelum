package com.melendez.caelum.util.llm

import com.melendez.caelum.R
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds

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

    /** How long the add-provider connection test may take before it is reported as a failure. */
    private val testTimeoutMs = 30_000L

    suspend fun isConfigured(): Boolean {
        (val baseUrl, val model, val apiKey) = config.currentConfig() ?: return false
        return baseUrl.isNotBlank() &&
                model.isNotBlank() &&
                apiKey.isNotBlank()
    }

    /** Cancels the in-flight completion, e.g. when the user presses stop. */
    fun cancelActive() = client.cancelActive()

    /** The built-in web search capability of the active provider. */
    suspend fun webSearchCapability(): WebSearchCapability {
        val option = config.currentConfig()?.optionValue?.let(LlmProviderOption::from)
            ?: return WebSearchCapability.NONE
        return option.webSearchCapability()
    }

    /**
     * Sends the conversation and streams the reply through [progress] and, when the model emits
     * one, its thought process through [reasoningProgress]. [webSearch] enables the provider's
     * built-in search, and its cited pages come back in [LlmResult.sources]. The system prompt is
     * only stated on the session's first request; the exam data is labelled as data and kept out of
     * the history the student sees.
     */
    suspend fun complete(
        history: List<LlmMessage>,
        context: String? = null,
        progress: ((String) -> Unit)? = null,
        reasoningProgress: ((String) -> Unit)? = null,
        includeSystemPrompt: Boolean = true,
        webSearch: WebSearchCapability = WebSearchCapability.NONE
    ): LlmResult {
        (val baseUrl, val model, val apiKey) = config.currentConfig() ?: return LlmResult.failure(
            LlmErrorKind.NOT_CONFIGURED
        )
        if (baseUrl.isBlank() || model.isBlank() || apiKey.isBlank()) {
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
            baseUrl,
            apiKey,
            model,
            messages,
            progress = progress,
            reasoningProgress = reasoningProgress,
            webSearch = webSearch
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
        (val baseUrl, val model, val apiKey) = config.currentConfig() ?: return LlmResult.failure(
            LlmErrorKind.NOT_CONFIGURED
        )
        if (baseUrl.isBlank() || model.isBlank() || apiKey.isBlank()) {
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
            baseUrl,
            apiKey,
            model,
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
        return withTestTimeout({ client.cancelActive() }) {
            client.testConnection(baseUrl.trim(), apiKey.trim(), model.trim())
        }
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
        (val baseUrl, val model, val apiKey) = config.currentConfig() ?: return ""
        if (baseUrl.isBlank() || model.isBlank() || apiKey.isBlank()) {
            return ""
        }

        val prompt = strings.format(R.string.llm_title_prompt, firstMessage)
        (val isSuccess, val content) = client.complete(
            baseUrl,
            apiKey,
            model,
            listOf(LlmMessage.user(prompt)),
            stream = false,
            maxTokens = 48
        )
        if (!isSuccess) return ""

        val title = content.trim().ifEmpty { return "" }
        val firstLine = title.lineSequence().first().trim()
        return firstLine.take(40)
    }

    /**
     * Runs a connection test with a hard deadline. The provider's blocking call is cancelled on
     * timeout, so a dead endpoint does not keep the add-provider sheet busy for minutes.
     */
    private suspend fun withTestTimeout(
        onTimeout: () -> Unit,
        block: suspend () -> LlmResult
    ): LlmResult = try {
        withTimeout(testTimeoutMs.milliseconds) { block() }
    } catch (_: TimeoutCancellationException) {
        onTimeout()
        LlmResult.failure(
            LlmErrorKind.NETWORK,
            "Connection test timed out after ${testTimeoutMs / 1000} seconds"
        )
    }
}
