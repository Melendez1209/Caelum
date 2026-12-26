package com.melendez.caelum.util.llm

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LlmClientTest {

    @Test
    fun buildChatUrlAcceptsEveryBaseUrlForm() {
        assertEquals(
            "https://api.longcat.chat/openai/v1/chat/completions",
            OpenAiCompatibleLlmClient.buildChatUrl("https://api.longcat.chat/openai")
        )
        assertEquals(
            "https://api.longcat.chat/openai/v1/chat/completions",
            OpenAiCompatibleLlmClient.buildChatUrl("https://api.longcat.chat/openai/")
        )
        assertEquals(
            "https://api.openai.com/v1/chat/completions",
            OpenAiCompatibleLlmClient.buildChatUrl("https://api.openai.com/v1")
        )
        assertEquals(
            "https://api.openai.com/v1/chat/completions",
            OpenAiCompatibleLlmClient.buildChatUrl("https://api.openai.com/v1/chat/completions")
        )
        assertEquals(
            "https://ark.cn-beijing.volces.com/api/v3/chat/completions",
            OpenAiCompatibleLlmClient.buildChatUrl("https://ark.cn-beijing.volces.com/api/v3")
        )
        assertEquals(
            "https://open.bigmodel.cn/api/paas/v4/chat/completions",
            OpenAiCompatibleLlmClient.buildChatUrl("https://open.bigmodel.cn/api/paas/v4")
        )
    }

    @Test
    fun parsesStreamedDeltas() = runBlocking {
        val sse = "data: {\"choices\":[{\"delta\":{\"content\":\"Hel\"}}]}\n\n" +
                "data: {\"choices\":[{\"delta\":{\"content\":\"lo\"}}]}\n\n" +
                "data: [DONE]\n\n"
        val client = clientReturning(200, sse, "text/event-stream")
        val deltas = mutableListOf<String>()
        (val isSuccess, val content) = client.complete(
            "https://api.example.com", "key", "model",
            listOf(LlmMessage.user("hi")),
            progress = { deltas.add(it) }
        )
        assertTrue(isSuccess)
        assertEquals("Hello", content)
        assertEquals(listOf("Hel", "lo"), deltas)
    }

    @Test
    fun parsesStreamedReasoningContent() = runBlocking {
        val sse = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"Think\"}}]}\n\n" +
                "data: {\"choices\":[{\"delta\":{\"content\":\"Hel\"}}]}\n\n" +
                "data: [DONE]\n\n"
        val client = clientReturning(200, sse, "text/event-stream")
        val deltas = mutableListOf<String>()
        val thoughts = mutableListOf<String>()
        (val isSuccess, val content, val reasoning) = client.complete(
            "https://api.example.com", "key", "model",
            listOf(LlmMessage.user("hi")),
            progress = { deltas.add(it) },
            reasoningProgress = { thoughts.add(it) }
        )
        assertTrue(isSuccess)
        assertEquals("Hel", content)
        assertEquals("Think", reasoning)
        assertEquals(listOf("Think"), thoughts)
    }

    @Test
    fun parsesEveryReasoningAliasInPlainJson() = runBlocking {
        listOf("reasoning_content", "reasoning", "thinking").forEach { field ->
            val json =
                "{\"choices\":[{\"message\":{\"content\":\"answer\",\"$field\":\"thought\"}}]}"
            val client = clientReturning(200, json, "application/json")

            (val isSuccess, val content, val reasoning) = client.complete(
                "https://api.example.com", "key", "model",
                listOf(LlmMessage.user("hi"))
            )

            assertTrue(isSuccess)
            assertEquals("answer", content)
            assertEquals("thought", reasoning)
        }
    }

    @Test
    fun aThoughtOnlyStreamStillSucceeds() = runBlocking {
        val sse =
            "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"only thoughts\"}}]}\n\n" +
                    "data: [DONE]\n\n"
        val client = clientReturning(200, sse, "text/event-stream")

        (val isSuccess, val content, val reasoning) = client.complete(
            "https://api.example.com", "key", "model",
            listOf(LlmMessage.user("hi"))
        )

        assertTrue(isSuccess)
        assertEquals("", content)
        assertEquals("only thoughts", reasoning)
    }

    @Test
    fun parsesPlainJsonWhenServerIgnoresStreaming() = runBlocking {
        val json = "{\"choices\":[{\"message\":{\"content\":\"plain answer\"}}]}"
        val client = clientReturning(200, json, "application/json")
        (val isSuccess, val content) = client.complete(
            "https://api.example.com", "key", "model",
            listOf(LlmMessage.user("hi"))
        )
        assertTrue(isSuccess)
        assertEquals("plain answer", content)
    }

    @Test
    fun qwenSearchAddsEnableSearch() = runBlocking {
        val bodies = mutableListOf<String>()
        val client = clientCapturingBody(bodies, 200, "{}", "application/json")

        client.complete(
            "https://api.example.com", "key", "model",
            listOf(LlmMessage.user("hi")),
            webSearch = WebSearchCapability.QWEN
        )

        val body = bodies.single()
        assertTrue(body.contains("\"enable_search\":true"))
        assertTrue(body.contains("\"search_options\""))
    }

    @Test
    fun kimiSearchAddsBuiltinWebSearchTool() = runBlocking {
        val bodies = mutableListOf<String>()
        val client = clientCapturingBody(bodies, 200, "{}", "application/json")

        client.complete(
            "https://api.example.com", "key", "model",
            listOf(LlmMessage.user("hi")),
            webSearch = WebSearchCapability.KIMI
        )

        val body = bodies.single()
        assertTrue(body.contains("\"builtin_function\""))
        assertTrue(body.contains($$"$web_search"))
        assertTrue(body.contains("\"tool_choice\":\"auto\""))
    }

    @Test
    fun parsesQwenSearchInfo() = runBlocking {
        val json = "{\"choices\":[{\"message\":{\"content\":\"answer ^[1]\"}}]," +
                "\"search_info\":[{\"title\":\"T\",\"link\":\"https://a\",\"snippet\":\"S\"}]}"
        val client = clientReturning(200, json, "application/json")

        (val isSuccess, val sources) = client.complete(
            "https://api.example.com", "key", "model",
            listOf(LlmMessage.user("hi"))
        )

        assertTrue(isSuccess)
        assertEquals(1, sources.size)
        assertEquals("T", sources[0].title)
        assertEquals("https://a", sources[0].url)
    }

    @Test
    fun parsesSearchResultsFromTheMessage() = runBlocking {
        val json = "{\"choices\":[{\"message\":{\"content\":\"answer [1]\"," +
                "\"search_results\":[{\"title\":\"T\",\"url\":\"https://a\",\"content\":\"S\"}]}}]}"
        val client = clientReturning(200, json, "application/json")

        (val isSuccess, val sources) = client.complete(
            "https://api.example.com", "key", "model",
            listOf(LlmMessage.user("hi"))
        )

        assertTrue(isSuccess)
        assertEquals(1, sources.size)
        assertEquals("https://a", sources[0].url)
        assertEquals("S", sources[0].snippet)
    }

    @Test
    fun mapsHttpErrors() = runBlocking {
        val cases = mapOf(
            401 to LlmErrorKind.UNAUTHORIZED,
            403 to LlmErrorKind.UNAUTHORIZED,
            404 to LlmErrorKind.NOT_FOUND,
            429 to LlmErrorKind.RATE_LIMITED,
            500 to LlmErrorKind.UNKNOWN
        )
        cases.forEach { [code, expected] ->
            val client = clientReturning(code, "{}", "application/json")
            (val isSuccess, val errorKind) = client.complete(
                "https://api.example.com", "key", "model",
                listOf(LlmMessage.user("hi"))
            )
            assertFalse(isSuccess)
            assertEquals(expected, errorKind)
        }
    }

    @Test
    fun testConnectionIsNonStreaming() = runBlocking {
        val client = RecordingLlmClient()
        client.testConnection("https://api.example.com", "key", "model")
        assertEquals("https://api.example.com", client.capturedBaseUrl)
        assertFalse(client.capturedStream)
    }

    @Test
    fun buildModelsUrlAcceptsEveryBaseUrlForm() {
        assertEquals(
            "https://api.longcat.chat/openai/v1/models",
            OpenAiCompatibleLlmClient.buildModelsUrl("https://api.longcat.chat/openai")
        )
        assertEquals(
            "https://api.longcat.chat/openai/v1/models",
            OpenAiCompatibleLlmClient.buildModelsUrl("https://api.longcat.chat/openai/")
        )
        assertEquals(
            "https://api.openai.com/v1/models",
            OpenAiCompatibleLlmClient.buildModelsUrl("https://api.openai.com/v1")
        )
        assertEquals(
            "https://api.openai.com/v1/models",
            OpenAiCompatibleLlmClient.buildModelsUrl("https://api.openai.com/v1/models")
        )
        assertEquals(
            "https://ark.cn-beijing.volces.com/api/v3/models",
            OpenAiCompatibleLlmClient.buildModelsUrl("https://ark.cn-beijing.volces.com/api/v3")
        )
        assertEquals(
            "https://open.bigmodel.cn/api/paas/v4/models",
            OpenAiCompatibleLlmClient.buildModelsUrl("https://open.bigmodel.cn/api/paas/v4")
        )
    }

    @Test
    fun listModelsParsesIds() = runBlocking {
        val json = "{\"data\":[{\"id\":\"gpt-4o\"},{\"id\":\"gpt-4o-mini\"},{\"id\":\"\"}]}"
        val client = clientReturning(200, json, "application/json")

        (val isSuccess, val models) = client.listModels("https://api.example.com", "key")

        assertTrue(isSuccess)
        assertEquals(listOf("gpt-4o", "gpt-4o-mini"), models)
    }

    @Test
    fun listModelsMapsHttpErrors() = runBlocking {
        val cases = mapOf(
            401 to LlmErrorKind.UNAUTHORIZED,
            404 to LlmErrorKind.NOT_FOUND,
            429 to LlmErrorKind.RATE_LIMITED,
            500 to LlmErrorKind.UNKNOWN
        )
        cases.forEach { [code, expected] ->
            val client = clientReturning(code, "{}", "application/json")
            (val isSuccess, val errorKind) = client.listModels("https://api.example.com", "key")
            assertFalse(isSuccess)
            assertEquals(expected, errorKind)
        }
    }

    private fun clientReturning(
        code: Int,
        body: String,
        contentType: String
    ): OpenAiCompatibleLlmClient {
        val interceptor = Interceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(okhttp3.Protocol.HTTP_1_1)
                .code(code)
                .message("test")
                .header("Content-Type", contentType)
                .body(body.toResponseBody(contentType.toMediaTypeOrNull()))
                .build()
        }
        return OpenAiCompatibleLlmClient(OkHttpClient.Builder().addInterceptor(interceptor).build())
    }

    private fun clientCapturingBody(
        bodies: MutableList<String>,
        code: Int,
        body: String,
        contentType: String
    ): OpenAiCompatibleLlmClient {
        val interceptor = Interceptor { chain ->
            chain.request().body?.let { requestBody ->
                val buffer = okio.Buffer()
                requestBody.writeTo(buffer)
                bodies += buffer.readUtf8()
            }
            Response.Builder()
                .request(chain.request())
                .protocol(okhttp3.Protocol.HTTP_1_1)
                .code(code)
                .message("test")
                .header("Content-Type", contentType)
                .body(body.toResponseBody(contentType.toMediaTypeOrNull()))
                .build()
        }
        return OpenAiCompatibleLlmClient(OkHttpClient.Builder().addInterceptor(interceptor).build())
    }
}
