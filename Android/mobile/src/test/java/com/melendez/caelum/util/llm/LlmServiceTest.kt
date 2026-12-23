package com.melendez.caelum.util.llm

import com.melendez.caelum.R
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LlmServiceTest {

    private fun configured() =
        LlmProviderConfig("https://api.example.com", "model-a", "secret")

    @Test
    fun isConfiguredRequiresBaseUrlModelAndKey() = runBlocking {
        val config = FakeConfigSource(configured())
        val service = LlmService(config, FakeStrings(), RecordingLlmClient())

        assertTrue(service.isConfigured())

        config.config = LlmProviderConfig("https://api.example.com", "model-a", "")
        assertFalse(service.isConfigured())

        config.config = LlmProviderConfig("https://api.example.com", "", "secret")
        assertFalse(service.isConfigured())

        config.config = null
        assertFalse(service.isConfigured())
    }

    @Test
    fun completeUsesTheActiveProvider() = runBlocking {
        val client = RecordingLlmClient()
        val service = LlmService(FakeConfigSource(configured()), FakeStrings(), client)

        val result = service.complete(listOf(LlmMessage.user("hi")))

        assertTrue(result.isSuccess)
        assertEquals("https://api.example.com", client.capturedBaseUrl)
        assertEquals("model-a", client.capturedModel)
    }

    @Test
    fun completeForwardsReasoningProgress() = runBlocking {
        val client = RecordingLlmClient().apply {
            result = LlmResult.success("answer", "thought")
        }
        val service = LlmService(FakeConfigSource(configured()), FakeStrings(), client)
        val thoughts = mutableListOf<String>()

        (val isSuccess, val content, val reasoning) = service.complete(
            listOf(LlmMessage.user("hi")),
            reasoningProgress = { thoughts.add(it) }
        )

        assertTrue(isSuccess)
        assertEquals("answer", content)
        assertEquals("thought", reasoning)
        assertEquals(listOf("thought"), thoughts)
    }

    @Test
    fun completeForwardsWebSearchCapability() = runBlocking {
        val client = RecordingLlmClient()
        val service = LlmService(FakeConfigSource(configured()), FakeStrings(), client)

        service.complete(
            listOf(LlmMessage.user("hi")),
            webSearch = WebSearchCapability.QWEN
        )

        assertEquals(WebSearchCapability.QWEN, client.capturedWebSearch)
    }

    @Test
    fun completeFailsWhenNothingIsConfigured() = runBlocking {
        val service = LlmService(FakeConfigSource(null), FakeStrings(), RecordingLlmClient())

        (val isSuccess, val errorKind) = service.complete(listOf(LlmMessage.user("hi")))

        assertFalse(isSuccess)
        assertEquals(LlmErrorKind.NOT_CONFIGURED, errorKind)
    }

    @Test
    fun completePrependsSystemPromptAndTrimsHistory() = runBlocking {
        val client = RecordingLlmClient()
        val strings = FakeStrings().apply { put(R.string.llm_system_prompt, "SYSTEM") }
        val service = LlmService(FakeConfigSource(configured()), strings, client)

        val history = (1..30).map { LlmMessage.user("m$it") }
        service.complete(history, context = "EXAM DATA")

        assertEquals("system", client.capturedMessages[0].role)
        assertEquals("SYSTEM", client.capturedMessages[0].content)
        assertEquals("system", client.capturedMessages[1].role)
        assertTrue(client.capturedMessages[1].content.contains("EXAM DATA"))
        assertEquals(22, client.capturedMessages.size) // 2 system + 20 history
        assertEquals("m11", client.capturedMessages[2].content)
        assertEquals("m30", client.capturedMessages.last().content)
    }

    @Test
    fun completeSkipsSystemPromptAfterFirstRequest() = runBlocking {
        val client = RecordingLlmClient()
        val service = LlmService(FakeConfigSource(configured()), FakeStrings(), client)

        service.complete(listOf(LlmMessage.user("hi")), includeSystemPrompt = false)

        assertEquals("user", client.capturedMessages[0].role)
    }

    @Test
    fun listModelsDelegatesToTheClient() = runBlocking {
        val client = RecordingLlmClient()
        val service = LlmService(FakeConfigSource(null), FakeStrings(), client)

        (val isSuccess, val models) = service.listModels("https://api.example.com", "secret")

        assertTrue(isSuccess)
        assertEquals(listOf("model-a", "model-b"), models)
        assertEquals("https://api.example.com", client.capturedModelsBaseUrl)
        assertEquals("secret", client.capturedModelsApiKey)
    }

    @Test
    fun listModelsRequiresEndpointAndKey() = runBlocking {
        val service = LlmService(FakeConfigSource(null), FakeStrings(), RecordingLlmClient())

        (val isSuccess, val errorKind) = service.listModels(" ", "secret")

        assertFalse(isSuccess)
        assertEquals(LlmErrorKind.NOT_CONFIGURED, errorKind)
    }

    @Test
    fun generateTitleUsesNonStreamingRequestAndReturnsTitle() = runBlocking {
        val client = RecordingLlmClient().apply { result = LlmResult.success("My title") }
        val strings = FakeStrings().apply { put(R.string.llm_title_prompt, $$"Title of: %1$s") }
        val service = LlmService(FakeConfigSource(configured()), strings, client)

        val title = service.generateTitle("first message")

        assertEquals("My title", title)
        assertFalse(client.capturedStream)
        assertEquals(48, client.capturedMaxTokens)
        assertEquals("Title of: first message", client.capturedMessages[0].content)
    }

    @Test
    fun generateTitleIsEmptyWhenNotConfigured() = runBlocking {
        val service = LlmService(
            FakeConfigSource(null),
            FakeStrings(),
            RecordingLlmClient()
        )
        assertEquals("", service.generateTitle("hello"))
    }

    @Test
    fun testConnectionUsesTheThirtySecondTimeout() = runBlocking {
        val client = RecordingLlmClient()
        val service = LlmService(FakeConfigSource(null), FakeStrings(), client)

        service.testConnection("https://api.example.com", "model-a", "secret")

        assertEquals(30_000L, client.capturedCallTimeoutMs)
    }

    @Test
    fun completeDoesNotUseTheTestTimeout() = runBlocking {
        val client = RecordingLlmClient()
        val strings = FakeStrings().apply { put(R.string.llm_system_prompt, "SYSTEM") }
        val service = LlmService(FakeConfigSource(configured()), strings, client)

        service.complete(listOf(LlmMessage.user("hi")))

        assertNull(client.capturedCallTimeoutMs)
    }

    @Test
    fun summarizeDoesNotUseTheTestTimeout() = runBlocking {
        val client = RecordingLlmClient()
        val service = LlmService(FakeConfigSource(configured()), FakeStrings(), client)

        service.summarize("Summarize", "EXAM DATA")

        assertNull(client.capturedCallTimeoutMs)
    }

    @Test
    fun generateTitleDoesNotUseTheTestTimeout() = runBlocking {
        val client = RecordingLlmClient()
        val strings = FakeStrings().apply { put(R.string.llm_title_prompt, $$"Title of: %1$s") }
        val service = LlmService(FakeConfigSource(configured()), strings, client)

        service.generateTitle("first message")

        assertNull(client.capturedCallTimeoutMs)
    }
}
