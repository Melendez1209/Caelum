package com.melendez.caelum.util.llm

/** One conversation turn sent to the model. */
data class LlmMessage(val role: String, val content: String) {
    companion object {
        fun system(content: String) = LlmMessage("system", content)
        fun user(content: String) = LlmMessage("user", content)
        fun assistant(content: String) = LlmMessage("assistant", content)
    }
}

/** Why a request did not produce a complete answer. */
enum class LlmErrorKind {
    NOT_CONFIGURED,
    NETWORK,
    UNAUTHORIZED,
    NOT_FOUND,
    RATE_LIMITED,
    CANCELLED,
    UNKNOWN
}

/**
 * Result of a completion. On a stream that breaks midway, [content] carries the partial answer and
 * [reasoning] the partial thinking so the caller can still show what arrived before the failure.
 * [reasoning] stays empty for providers or models that do not emit a thought process, and [sources]
 * for providers that were not asked to search the web.
 */
data class LlmResult(
    val isSuccess: Boolean,
    val content: String = "",
    val reasoning: String = "",
    val sources: List<SearchSource> = emptyList(),
    val errorKind: LlmErrorKind? = null,
    val message: String = ""
) {
    companion object {
        fun success(
            content: String,
            reasoning: String = "",
            sources: List<SearchSource> = emptyList()
        ) = LlmResult(
            isSuccess = true,
            content = content,
            reasoning = reasoning,
            sources = sources
        )

        fun failure(
            kind: LlmErrorKind,
            message: String = "",
            partial: String = "",
            partialReasoning: String = "",
            partialSources: List<SearchSource> = emptyList()
        ) = LlmResult(
            isSuccess = false,
            content = partial,
            reasoning = partialReasoning,
            sources = partialSources,
            errorKind = kind,
            message = message
        )
    }
}

/** Result of asking a provider which model ids it exposes, for the picker. */
data class LlmModelsResult(
    val isSuccess: Boolean,
    val models: List<String> = emptyList(),
    val errorKind: LlmErrorKind? = null,
    val message: String = ""
) {
    companion object {
        fun success(models: List<String>) = LlmModelsResult(isSuccess = true, models = models)

        fun failure(kind: LlmErrorKind, message: String = "") =
            LlmModelsResult(isSuccess = false, errorKind = kind, message = message)
    }
}
