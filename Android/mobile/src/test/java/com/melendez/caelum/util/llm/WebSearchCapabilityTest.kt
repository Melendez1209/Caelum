package com.melendez.caelum.util.llm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebSearchCapabilityTest {

    @Test
    fun mapsProviderPresetsToCapabilities() {
        assertEquals(WebSearchCapability.QWEN, LlmProviderOption.QWEN.webSearchCapability())
        assertEquals(WebSearchCapability.KIMI, LlmProviderOption.KIMI.webSearchCapability())
        assertEquals(WebSearchCapability.GLM, LlmProviderOption.GLM.webSearchCapability())
        assertEquals(WebSearchCapability.DOUBAO, LlmProviderOption.DOUBAO.webSearchCapability())
    }

    @Test
    fun unsupportedProvidersReportNone() {
        listOf(
            LlmProviderOption.LONG_CAT,
            LlmProviderOption.DEEPSEEK,
            LlmProviderOption.MIMO,
            LlmProviderOption.CUSTOM
        ).forEach { option ->
            assertEquals(WebSearchCapability.NONE, option.webSearchCapability())
        }
    }

    @Test
    fun onlyNoneIsUnsupported() {
        assertTrue(WebSearchCapability.QWEN.isSupported)
        assertFalse(WebSearchCapability.NONE.isSupported)
    }
}