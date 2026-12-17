package com.melendez.caelum.util.llm

import com.melendez.caelum.R
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryGeneratorTest {

    private fun configured() =
        LlmProviderConfig("https://api.example.com", "model-a", "secret")

    @Test
    fun generateUsesKindPromptAndExamContext() = runBlocking {
        val strings = FakeStrings().apply {
            put(R.string.ai_summary_overview_prompt, "OVERVIEW PROMPT")
            put(R.string.llm_system_prompt, "SYSTEM")
            put(R.string.llm_exam_context_lead, "CONTEXT LEAD")
        }
        val client = RecordingLlmClient().apply { result = LlmResult.success("summary text") }
        val generator = SummaryGenerator(
            LlmService(FakeConfigSource(configured()), strings, client),
            strings
        )

        val result = generator.generate(SummaryKind.OVERVIEW, "EXAM DATA")

        assertTrue(result.isSuccess)
        assertEquals("summary text", result.content)
        // A summary card only needs the final text, so the request must not stream
        assertFalse(client.capturedStream)
        val messages = client.capturedMessages
        assertEquals("system", messages[0].role)
        assertEquals("SYSTEM", messages[0].content)
        assertTrue(messages[1].content.contains("EXAM DATA"))
        assertEquals("OVERVIEW PROMPT", messages.last().content)
    }

    @Test
    fun generateFailsWhenNotConfigured() = runBlocking {
        val generator = SummaryGenerator(
            LlmService(FakeConfigSource(null), FakeStrings(), RecordingLlmClient()),
            FakeStrings()
        )

        val result = generator.generate(SummaryKind.ADVICE, "EXAM DATA")

        assertFalse(result.isSuccess)
        assertEquals(LlmErrorKind.NOT_CONFIGURED, result.errorKind)
    }
}
