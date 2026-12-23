package com.melendez.caelum.ui.viewmodel.prophets

import com.melendez.caelum.util.llm.SearchSource
import com.mikepenz.markdown.model.State

/** A message as shown in the chat. The streaming row is a transient item with a negative id. */
data class ChatMessageUi(
    val id: Long,
    val role: String,
    val content: String,
    /** The model's thought process, empty when the provider does not emit one. */
    val reasoning: String = "",
    /** The web pages the model cited, empty when search was off or nothing was cited. */
    val sources: List<SearchSource> = emptyList(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    /** Pre-parsed Markdown AST, cached so scrolling an item off-screen does not reparse it. */
    val markdownState: State? = null
)

/** A conversation as shown in the session list. */
data class ChatSessionUi(
    val id: Long,
    val title: String,
    val examId: Long?,
    val updatedAt: Long
)

data class ProphetsUiState(
    val sessions: List<ChatSessionUi> = emptyList(),
    val currentSessionId: Long = 0L,
    val currentTitle: String = "",
    val messages: List<ChatMessageUi> = emptyList(),
    val isGenerating: Boolean = false,
    val streamingText: String? = null,
    val streamingReasoning: String? = null,
    val isConfigured: Boolean = false,
    val searchEnabled: Boolean = false,
    val searchSupported: Boolean = false,
    val showSessions: Boolean = false,
    val message: String? = null
)
