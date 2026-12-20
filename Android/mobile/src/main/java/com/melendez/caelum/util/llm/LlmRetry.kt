package com.melendez.caelum.util.llm

/**
 * Runs [attempt] until it succeeds, returns a non-network failure, or the retry budget is spent.
 *
 * Only a broken connection is retried: the other error kinds are permanent, so another request
 * would just fail the same way. [onRetry] runs with the 1-based retry number before each retry.
 * The longest partial answer seen across attempts is attached to the final failure, so a flaky
 * connection does not throw away the text that already arrived.
 */
suspend fun completeWithNetworkRetry(
    maxRetries: Int,
    onRetry: suspend (Int) -> Unit = {},
    attempt: suspend () -> LlmResult
): LlmResult {
    var bestContent = ""
    var lastResult: LlmResult? = null

    for (retry in 0..maxRetries) {
        if (retry > 0) onRetry(retry)

        val result = attempt()
        if (result.content.length > bestContent.length) bestContent = result.content
        lastResult = result

        if (result.isSuccess || result.errorKind != LlmErrorKind.NETWORK) return result
    }

    val failed = lastResult ?: return LlmResult.failure(LlmErrorKind.UNKNOWN)
    return if (failed.content.length >= bestContent.length) {
        failed
    } else {
        LlmResult.failure(
            failed.errorKind ?: LlmErrorKind.UNKNOWN,
            failed.message,
            bestContent
        )
    }
}
