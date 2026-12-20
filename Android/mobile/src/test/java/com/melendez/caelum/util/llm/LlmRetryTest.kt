package com.melendez.caelum.util.llm

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LlmRetryTest {

    @Test
    fun `success on the first attempt does not retry`() = runBlocking {
        var attempts = 0
        val retries = mutableListOf<Int>()

        val result = completeWithNetworkRetry(
            maxRetries = 2,
            onRetry = { retries += it }
        ) {
            attempts++
            LlmResult.success("ok")
        }

        assertTrue(result.isSuccess)
        assertEquals(1, attempts)
        assertEquals(emptyList<Int>(), retries)
    }

    @Test
    fun `network failure is retried until it succeeds`() = runBlocking {
        val results = ArrayDeque(
            listOf(
                LlmResult.failure(LlmErrorKind.NETWORK, "down", "part"),
                LlmResult.failure(LlmErrorKind.NETWORK),
                LlmResult.success("done")
            )
        )
        val retries = mutableListOf<Int>()
        var attempts = 0

        val result = completeWithNetworkRetry(
            maxRetries = 2,
            onRetry = { retries += it }
        ) {
            attempts++
            results.removeFirst()
        }

        assertTrue(result.isSuccess)
        assertEquals("done", result.content)
        assertEquals(3, attempts)
        assertEquals(listOf(1, 2), retries)
    }

    @Test
    fun `non-network failure is not retried`() = runBlocking {
        var attempts = 0

        val result = completeWithNetworkRetry(maxRetries = 2) {
            attempts++
            LlmResult.failure(LlmErrorKind.UNAUTHORIZED, "bad key")
        }

        assertEquals(LlmErrorKind.UNAUTHORIZED, result.errorKind)
        assertEquals(1, attempts)
    }

    @Test
    fun `all network failures return the last result after the retry budget`() = runBlocking {
        val retries = mutableListOf<Int>()
        var attempts = 0

        val result = completeWithNetworkRetry(
            maxRetries = 2,
            onRetry = { retries += it }
        ) {
            attempts++
            LlmResult.failure(LlmErrorKind.NETWORK, "attempt $attempts")
        }

        assertEquals(3, attempts)
        assertEquals(listOf(1, 2), retries)
        assertEquals(LlmErrorKind.NETWORK, result.errorKind)
        assertEquals("attempt 3", result.message)
    }

    @Test
    fun `the longest partial answer survives when every attempt fails`() = runBlocking {
        val contents = ArrayDeque(listOf("a long partial answer", "short", "medium length"))

        val result = completeWithNetworkRetry(maxRetries = 2) {
            LlmResult.failure(LlmErrorKind.NETWORK, "down", contents.removeFirst())
        }

        assertEquals("a long partial answer", result.content)
    }
}
