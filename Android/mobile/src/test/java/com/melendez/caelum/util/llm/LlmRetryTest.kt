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

        (val isSuccess, val content) = completeWithNetworkRetry(
            maxRetries = 2,
            onRetry = { retries += it }
        ) {
            attempts++
            results.removeFirst()
        }

        assertTrue(isSuccess)
        assertEquals("done", content)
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

        (val errorKind, val message) = completeWithNetworkRetry(
            maxRetries = 2,
            onRetry = { retries += it }
        ) {
            attempts++
            LlmResult.failure(LlmErrorKind.NETWORK, "attempt $attempts")
        }

        assertEquals(3, attempts)
        assertEquals(listOf(1, 2), retries)
        assertEquals(LlmErrorKind.NETWORK, errorKind)
        assertEquals("attempt 3", message)
    }

    @Test
    fun `the longest partial answer survives when every attempt fails`() = runBlocking {
        val contents = ArrayDeque(listOf("a long partial answer", "short", "medium length"))

        val result = completeWithNetworkRetry(maxRetries = 2) {
            LlmResult.failure(LlmErrorKind.NETWORK, "down", contents.removeFirst())
        }

        assertEquals("a long partial answer", result.content)
    }

    @Test
    fun `the thought belonging to the longest partial answer survives`() = runBlocking {
        val attempts = ArrayDeque(
            listOf(
                "short" to "first thought",
                "a much longer partial answer" to "the thought that belongs to it",
                "mid" to "third thought"
            )
        )

        (val content1 = content, val reasoning1 = reasoning) = completeWithNetworkRetry(maxRetries = 2) {
            val [content, reasoning] = attempts.removeFirst()
            LlmResult.failure(LlmErrorKind.NETWORK, "down", content, reasoning)
        }

        assertEquals("a much longer partial answer", content1)
        assertEquals("the thought that belongs to it", reasoning1)
    }

    @Test
    fun `the sources belonging to the longest partial answer survive`() = runBlocking {
        val source = SearchSource(1, "Title", "https://example.com")
        val attempts = ArrayDeque(
            listOf(
                Triple("short", "first", emptyList()),
                Triple("a much longer partial answer", "second", listOf(source)),
                Triple("mid", "third", emptyList())
            )
        )

        val result = completeWithNetworkRetry(maxRetries = 2) {
            val [content, reasoning, sources] = attempts.removeFirst()
            LlmResult.failure(LlmErrorKind.NETWORK, "down", content, reasoning, sources)
        }

        assertEquals(listOf(source), result.sources)
    }
}
