package com.melendez.caelum.util.llm

import org.junit.Assert.assertEquals
import org.junit.Test

class CitationParserTest {

    @Test
    fun extractsBracketCitationsInFirstAppearanceOrder() {
        val content = "First [2], then [1], then [2] again."
        assertEquals(listOf(2, 1), CitationParser.citedIndices(content))
    }

    @Test
    fun extractsCaretAndFootnoteCitations() {
        assertEquals(listOf(1, 2), CitationParser.citedIndices("A ^[1]^ and B [^2]"))
    }

    @Test
    fun extractsGroupedCitations() {
        assertEquals(listOf(1, 3, 2), CitationParser.citedIndices("See [1,3] and [2]."))
    }

    @Test
    fun mapsCitationsToSourcesAndSkipsUnknownNumbers() {
        val sources = listOf(
            SearchSource(1, "One", "https://one"),
            SearchSource(2, "Two", "https://two")
        )

        val cited = CitationParser.citedSources("See [2] and [9].", sources)

        assertEquals(listOf("Two"), cited.map { it.title })
    }

    @Test
    fun sourcesRoundTripThroughJson() {
        val sources = listOf(SearchSource(1, "Title", "https://example.com", "Snippet"))

        assertEquals(sources, sources.encodeSources().decodeSources())
    }

    @Test
    fun blankSourcesDecodeToEmptyList() {
        assertEquals(emptyList<SearchSource>(), "".decodeSources())
    }
}