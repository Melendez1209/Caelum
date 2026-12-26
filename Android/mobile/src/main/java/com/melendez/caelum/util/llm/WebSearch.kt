package com.melendez.caelum.util.llm

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * How a provider exposes its built-in web search. Providers that do not offer one report [NONE]
 * and the chat's search toggle stays disabled.
 */
enum class WebSearchCapability {
    NONE,
    QWEN,
    KIMI,
    GLM,
    DOUBAO;

    val isSupported: Boolean get() = this != NONE
}

/** One web page a provider returned for a search-enabled reply. */
@Serializable
data class SearchSource(
    val index: Int,
    val title: String = "",
    val url: String = "",
    val snippet: String = ""
)

/** The search capability of a provider preset. */
fun LlmProviderOption.webSearchCapability(): WebSearchCapability = when (this) {
    LlmProviderOption.QWEN -> WebSearchCapability.QWEN
    LlmProviderOption.KIMI -> WebSearchCapability.KIMI
    LlmProviderOption.GLM -> WebSearchCapability.GLM
    LlmProviderOption.DOUBAO -> WebSearchCapability.DOUBAO
    else -> WebSearchCapability.NONE
}

/**
 * Extracts the source numbers a model cited in its answer. Providers use `[1]`, `^[1]^` or
 * `[^1]`; the first occurrence order is preserved and duplicates are dropped.
 */
object CitationParser {

    private val bracket = Regex("""\^?\[([0-9,\s]+)]\^?""")
    private val caret = Regex("""\[\^(\d+)]""")

    fun citedIndices(content: String): List<Int> {
        val matches = mutableListOf<Pair<Int, Int>>()
        bracket.findAll(content).forEach { match ->
            match.groupValues[1].split(',')
                .mapNotNull { it.trim().toIntOrNull() }
                .forEach { matches += match.range.first to it }
        }
        caret.findAll(content).forEach { match ->
            match.groupValues[1].toIntOrNull()?.let { matches += match.range.first to it }
        }
        return matches
            .sortedBy { it.first }
            .map { it.second }
            .distinct()
    }

    fun citedSources(content: String, sources: List<SearchSource>): List<SearchSource> {
        val byIndex = sources.associateBy { it.index }
        return citedIndices(content).mapNotNull { byIndex[it] }
    }
}

private val sourceListSerializer = ListSerializer(SearchSource.serializer())
private val sourceJson = Json { ignoreUnknownKeys = true }

/** Encodes cited sources for the chat message column; empty lists stay an empty string. */
fun List<SearchSource>.encodeSources(): String =
    if (isEmpty()) "" else sourceJson.encodeToString(sourceListSerializer, this)

/** Decodes the chat message column, tolerating a blank or malformed value. */
fun String.decodeSources(): List<SearchSource> =
    if (isBlank()) {
        emptyList()
    } else {
        runCatching { sourceJson.decodeFromString(sourceListSerializer, this) }
            .getOrDefault(emptyList())
    }