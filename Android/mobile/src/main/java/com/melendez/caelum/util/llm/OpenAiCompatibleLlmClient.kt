package com.melendez.caelum.util.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

/**
 * Talks to any OpenAI-compatible chat completion endpoint. Accepts a root URL, a `/v1` URL or a full
 * `/v1/chat/completions` URL and normalises them to the latter. Streamed replies are delivered to
 * `progress` and, when the provider emits a thought process, its tokens to `reasoningProgress` as
 * they arrive; a stream that breaks keeps the text received so far.
 */
open class OpenAiCompatibleLlmClient(private val http: OkHttpClient = defaultClient()) {

    /** The in-flight request, kept so a stop button can cancel it directly. */
    @Volatile
    private var activeCall: Call? = null

    /**
     * Cancels the current request immediately. Called from the stop button: blocking reads do not
     * respond to coroutine cancellation on their own, so the underlying OkHttp call must be cancelled
     * explicitly or the stream keeps producing tokens.
     */
    fun cancelActive() {
        activeCall?.cancel()
    }

    open suspend fun complete(
        baseUrl: String,
        apiKey: String,
        model: String,
        messages: List<LlmMessage>,
        stream: Boolean = true,
        maxTokens: Int = 2048,
        progress: ((String) -> Unit)? = null,
        reasoningProgress: ((String) -> Unit)? = null
    ): LlmResult = withContext(Dispatchers.IO) {
        val payload = json.encodeToString(
            ChatCompletionRequest.serializer(),
            ChatCompletionRequest(
                model = model,
                messages = messages.map { (val role, val content) ->
                    RequestMessage(role, content)
                },
                stream = stream,
                maxTokens = maxTokens
            )
        )
        val request = Request.Builder()
            .url(buildChatUrl(baseUrl))
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON_MEDIA))
            .build()

        val call = http.newCall(request)
        activeCall = call
        val job = currentCoroutineContext()[Job]
        fun cancelled() = job?.isCancelled == true
        try {
            val response = call.execute()
            response.use {
                if (!isSuccess(it.code)) return@withContext mapHttpError(it.code, it.message)
                val body = it.body
                val result =
                    if (it.header("Content-Type").orEmpty().contains("text/event-stream", true)) {
                        readEventStream(body.charStream().buffered(), progress, reasoningProgress)
                    } else {
                        readJson(body.string())
                    }
                // A cancelled stream surfaces as an interrupted read with partial text. Report it as
                // CANCELLED rather than a network failure so the UI can stop cleanly and keep the text.
                if (cancelled() && !result.isSuccess) {
                    return@withContext LlmResult.failure(
                        LlmErrorKind.CANCELLED,
                        "Cancelled",
                        result.content
                    )
                }
                result
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            if (cancelled()) {
                LlmResult.failure(LlmErrorKind.CANCELLED, "Cancelled")
            } else {
                LlmResult.failure(LlmErrorKind.NETWORK, e.message ?: "Network error")
            }
        } catch (e: Exception) {
            if (cancelled()) {
                LlmResult.failure(LlmErrorKind.CANCELLED, "Cancelled")
            } else {
                LlmResult.failure(LlmErrorKind.UNKNOWN, e.javaClass.simpleName + ": " + e.message)
            }
        } finally {
            if (activeCall === call) activeCall = null
        }
    }

    /** Non-streaming request with a single token, used by the settings page's test button. */
    open suspend fun testConnection(baseUrl: String, apiKey: String, model: String): LlmResult =
        complete(
            baseUrl,
            apiKey,
            model,
            listOf(LlmMessage.user("Hi")),
            stream = false,
            maxTokens = 1
        )

    /**
     * Fetches the model ids a provider exposes. Used after a connection test so the user picks
     * a model instead of typing its name; providers without this endpoint report a failure and the
     * caller falls back to manual entry.
     */
    open suspend fun listModels(baseUrl: String, apiKey: String): LlmModelsResult =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(buildModelsUrl(baseUrl))
                .header("Authorization", "Bearer $apiKey")
                .get()
                .build()

            try {
                val response = http.newCall(request).execute()
                response.use {
                    if (!isSuccess(it.code)) {
                        return@withContext LlmModelsResult.failure(
                            httpErrorKind(it.code),
                            it.message
                        )
                    }
                    val body = it.body.string()
                    val models = json.decodeFromString<ModelsResponse>(body)
                        .data
                        .map { entry -> entry.id }
                        .filter { id -> id.isNotBlank() }
                        .distinct()
                    LlmModelsResult.success(models)
                }
            } catch (e: IOException) {
                LlmModelsResult.failure(LlmErrorKind.NETWORK, e.message ?: "Network error")
            } catch (e: Exception) {
                LlmModelsResult.failure(
                    LlmErrorKind.UNKNOWN,
                    e.message ?: "Malformed response"
                )
            }
        }

    private fun isSuccess(code: Int): Boolean = code in 200..299

    private fun readEventStream(
        reader: BufferedReader,
        progress: ((String) -> Unit)?,
        reasoningProgress: ((String) -> Unit)?
    ): LlmResult {
        val text = StringBuilder()
        val reasoning = StringBuilder()
        try {
            reader.lineSequence().forEach { line ->
                if (!line.startsWith("data:")) return@forEach
                val data = line.removePrefix("data:").trim()
                if (data.isEmpty() || data == "[DONE]") return@forEach
                val chunk = json.decodeFromString<StreamChunk>(data)
                val delta = chunk.choices.firstOrNull()?.delta ?: return@forEach
                delta.reasoningText?.let { part ->
                    reasoning.append(part)
                    reasoningProgress?.invoke(part)
                }
                delta.content?.let { part ->
                    text.append(part)
                    progress?.invoke(part)
                }
            }
        } catch (e: IOException) {
            return LlmResult.failure(
                LlmErrorKind.NETWORK,
                e.message ?: "Stream interrupted",
                text.toString(),
                reasoning.toString()
            )
        } catch (_: CancellationException) {
            return LlmResult.failure(
                LlmErrorKind.CANCELLED,
                "Cancelled",
                text.toString(),
                reasoning.toString()
            )
        }
        return if (text.isEmpty() && reasoning.isEmpty()) {
            LlmResult.failure(LlmErrorKind.UNKNOWN, "Empty stream")
        } else {
            LlmResult.success(text.toString(), reasoning.toString())
        }
    }

    private fun readJson(raw: String): LlmResult = try {
        val message = json.decodeFromString<CompletionResponse>(raw)
            .choices.firstOrNull()?.message
        val content = message?.content.orEmpty()
        val reasoning = message?.reasoningText.orEmpty()
        if (content.isEmpty() && reasoning.isEmpty()) {
            LlmResult.failure(LlmErrorKind.UNKNOWN, "Empty response")
        } else {
            LlmResult.success(content, reasoning)
        }
    } catch (e: Exception) {
        LlmResult.failure(LlmErrorKind.UNKNOWN, e.message ?: "Malformed response")
    }

    private fun mapHttpError(code: Int, message: String): LlmResult = when (code) {
        401, 403 -> LlmResult.failure(LlmErrorKind.UNAUTHORIZED, message)
        404 -> LlmResult.failure(LlmErrorKind.NOT_FOUND, message)
        429 -> LlmResult.failure(LlmErrorKind.RATE_LIMITED, message)
        else -> LlmResult.failure(LlmErrorKind.UNKNOWN, "HTTP $code: $message")
    }

    private fun httpErrorKind(code: Int): LlmErrorKind = when (code) {
        401, 403 -> LlmErrorKind.UNAUTHORIZED
        404 -> LlmErrorKind.NOT_FOUND
        429 -> LlmErrorKind.RATE_LIMITED
        else -> LlmErrorKind.UNKNOWN
    }

    companion object {
        private val JSON_MEDIA = "application/json".toMediaType()
        private val json = Json { ignoreUnknownKeys = true }

        /** Normalise any accepted base URL form to `{base}/chat/completions`. */
        fun buildChatUrl(baseUrl: String): String {
            val base = normaliseBase(baseUrl)
            return if (hasVersionSegment(base)) "$base/chat/completions"
            else "$base/v1/chat/completions"
        }

        /** Normalise any accepted base URL form to `{base}/models`. */
        fun buildModelsUrl(baseUrl: String): String {
            val base = normaliseBase(baseUrl)
            return if (hasVersionSegment(base)) "$base/models" else "$base/v1/models"
        }

        private fun normaliseBase(baseUrl: String): String {
            var url = baseUrl.trim().trimEnd('/')
            if (url.endsWith("/chat/completions")) url = url.removeSuffix("/chat/completions")
            if (url.endsWith("/models")) url = url.removeSuffix("/models")
            return url
        }

        /**
         * True when the last path segment already carries an API version, e.g. `/v1`, `/v3` or
         * `/paas/v4`. Providers such as Volcengine Ark and Zhipu use those instead of `/v1`, so
         * appending another `/v1` would break the endpoint.
         */
        private fun hasVersionSegment(baseUrl: String): Boolean =
            baseUrl.substringAfterLast('/').matches(Regex("v\\d+.*"))

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.MINUTES)
            .readTimeout(2, TimeUnit.MINUTES)
            .writeTimeout(2, TimeUnit.MINUTES)
            .build()
    }
}

@Serializable
private data class ChatCompletionRequest(
    val model: String,
    val messages: List<RequestMessage>,
    val stream: Boolean,
    @SerialName("max_tokens") val maxTokens: Int
)

@Serializable
private data class RequestMessage(val role: String, val content: String)

@Serializable
private data class StreamChunk(val choices: List<StreamChoice> = emptyList())

@Serializable
private data class StreamChoice(val delta: Delta = Delta())

/**
 * One streamed delta. Providers disagree on the name of the thought field: DeepSeek, Doubao, GLM
 * and Kimi send `reasoning_content`, OpenRouter sends `reasoning` and some others `thinking`.
 */
@Serializable
private data class Delta(
    val content: String? = null,
    @SerialName("reasoning_content") val reasoningContent: String? = null,
    val reasoning: String? = null,
    val thinking: String? = null
) {
    /** The first non-empty thought field, or null when this delta carries none. */
    val reasoningText: String?
        get() = reasoningContent?.takeIf { it.isNotEmpty() }
            ?: reasoning?.takeIf { it.isNotEmpty() }
            ?: thinking
}

@Serializable
private data class CompletionResponse(val choices: List<CompletionChoice> = emptyList())

@Serializable
private data class CompletionChoice(val message: ResponseMessage? = null)

@Serializable
private data class ResponseMessage(
    val content: String? = null,
    @SerialName("reasoning_content") val reasoningContent: String? = null,
    val reasoning: String? = null,
    val thinking: String? = null
) {
    val reasoningText: String
        get() = reasoningContent?.takeIf { it.isNotEmpty() }
            ?: reasoning?.takeIf { it.isNotEmpty() }
            ?: thinking.orEmpty()
}

@Serializable
private data class ModelsResponse(val data: List<ModelEntry> = emptyList())

@Serializable
private data class ModelEntry(val id: String = "")
