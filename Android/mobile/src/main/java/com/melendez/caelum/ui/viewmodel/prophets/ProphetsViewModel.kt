package com.melendez.caelum.ui.viewmodel.prophets

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.melendez.caelum.R
import com.melendez.caelum.data.entity.ChatMessage
import com.melendez.caelum.data.entity.Settings
import com.melendez.caelum.util.llm.AssistantGraph
import com.melendez.caelum.util.llm.CitationParser
import com.melendez.caelum.util.llm.ExamContextBuilder
import com.melendez.caelum.util.llm.LlmErrorKind
import com.melendez.caelum.util.llm.LlmMessage
import com.melendez.caelum.util.llm.LlmProviderOption
import com.melendez.caelum.util.llm.LlmResult
import com.melendez.caelum.util.llm.WebSearchCapability
import com.melendez.caelum.util.llm.completeWithNetworkRetry
import com.melendez.caelum.util.llm.webSearchCapability
import com.melendez.caelum.util.notification.ChatKeepAliveService
import com.melendez.caelum.util.notification.ChatNotifier
import com.melendez.caelum.util.notification.replyNotificationText
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdown
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

/**
 * Drives the assistant chat: session management, history, streaming replies and the exam context
 * injected on the first request of a session.
 */
class ProphetsViewModel(
    application: Application,
    private val initialExamId: Long = 0L
) : AndroidViewModel(application) {

    private val deps = AssistantGraph.get(application)
    private val _uiState = MutableStateFlow(ProphetsUiState())
    val uiState: StateFlow<ProphetsUiState> = _uiState.asStateFlow()

    /** The composer keeps its own text and cursor state, independent of the message list. */
    val draftState = TextFieldState()

    private var messagesJob: Job? = null
    private var generateJob: Job? = null
    private var titleJob: Job? = null
    private var persistedMessages: List<ChatMessage> = emptyList()
    private var currentExamId: Long = 0L

    /** Tokens of the chat composables currently resumed, so an off-screen reply can be notified */
    private val visibleTokens = mutableSetOf<Any>()

    /** Set by [stop] so a user-requested cancellation is told apart from a cleared ViewModel */
    private var stopRequested = false

    /** Completed once the initial session has been chosen, so [openSession] cannot race it */
    private val initialSessionResolved = CompletableDeferred<Unit>()

    /** A network failure is retried this many times before the reply is given up on */
    private val maxRetries = 2

    /** Base delay before the first retry, doubling for each subsequent attempt */
    private val retryBaseDelayMs = 1_000L

    /** Parsed Markdown ASTs keyed by message id, reused when a scrolled-off row is recomposed. */
    private val markdownCache = mutableMapOf<Long, State>()
    private val parsingIds = mutableSetOf<Long>()

    init {
        // A provider being added, removed or switched changes whether the assistant is configured
        // and whether its built-in web search can be used, so both follow the stored providers
        // instead of being read once at construction.
        viewModelScope.launch {
            deps.llmProviderRepository.providers.collect { providers ->
                val active = providers.firstOrNull { it.isActive }
                val option = active?.let { LlmProviderOption.from(it.optionValue) }
                val supported = option?.webSearchCapability()?.isSupported == true
                val storedSearch = deps.settingsRepository.currentSettings()?.searchEnabled ?: false
                _uiState.value = _uiState.value.copy(
                    isConfigured = deps.llmService.isConfigured(),
                    searchSupported = supported,
                    searchEnabled = storedSearch && supported
                )
            }
        }
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isConfigured = deps.llmService.isConfigured())
                selectSessionInternal(resolveInitialSession())
            } finally {
                initialSessionResolved.complete(Unit)
            }
        }
        viewModelScope.launch {
            deps.chatRepository.sessions.collect { sessions ->
                _uiState.value = _uiState.value.copy(
                    sessions = sessions.map { (val id, val title, val examId, val updatedAt) ->
                        ChatSessionUi(id, title, examId, updatedAt)
                    }
                )
            }
        }
    }

    private suspend fun resolveInitialSession(): Long {
        val remembered = deps.settingsRepository.currentSettings()?.currentChatSessionId ?: 0L
        val sessionId = when {
            initialExamId != 0L ->
                deps.chatRepository.getSessionForExam(initialExamId)?.id
                    ?: deps.chatRepository.createSession(examId = initialExamId)

            remembered != 0L && deps.chatRepository.getSession(remembered) != null -> remembered

            else -> deps.chatRepository.createSession()
        }
        deps.settingsRepository.updateCurrentChatSession(sessionId)
        return sessionId
    }

    fun dismissMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    fun setShowSessions(show: Boolean) {
        _uiState.value = _uiState.value.copy(showSessions = show)
    }

    /** Toggles web search for the next message; ignored when the provider has no built-in search. */
    fun setSearchEnabled(enabled: Boolean) {
        if (enabled && !_uiState.value.searchSupported) return
        _uiState.value = _uiState.value.copy(searchEnabled = enabled)
        viewModelScope.launch { deps.settingsRepository.updateSearchEnabled(enabled) }
    }

    fun newSession() {
        viewModelScope.launch {
            selectSession(deps.chatRepository.createSession())
        }
    }

    fun selectSession(sessionId: Long) {
        viewModelScope.launch { selectSessionInternal(sessionId) }
    }

    /**
     * Opens a specific session, e.g. after a notification tap. Waits for the initial selection so
     * it cannot overwrite the session the student asked for.
     */
    fun openSession(sessionId: Long) {
        if (sessionId == 0L) return
        viewModelScope.launch {
            initialSessionResolved.await()
            selectSessionInternal(sessionId)
        }
    }

    private suspend fun selectSessionInternal(sessionId: Long) {
        if (sessionId == 0L) return
        (val title, val examId) = deps.chatRepository.getSession(sessionId) ?: return
        if (sessionId != _uiState.value.currentSessionId) {
            // Message ids are session-scoped in the cache; drop the previous session's ASTs.
            markdownCache.clear()
            parsingIds.clear()
        }
        currentExamId = examId ?: 0L
        deps.settingsRepository.updateCurrentChatSession(sessionId)
        _uiState.value = _uiState.value.copy(
            currentSessionId = sessionId,
            currentTitle = title,
            showSessions = false,
            message = null
        )
        // Opening a conversation is what reads it, so a reply that arrived while it was away stops
        // counting towards the navigation bar badge
        deps.chatRepository.markSessionRead(sessionId)
        observeMessages(sessionId)
    }

    fun renameSession(sessionId: Long, title: String) {
        viewModelScope.launch {
            val clean = title.trim().take(40)
            if (clean.isEmpty()) return@launch
            deps.chatRepository.renameSession(sessionId, clean)
            if (sessionId == _uiState.value.currentSessionId) {
                _uiState.value = _uiState.value.copy(currentTitle = clean)
            }
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            deps.chatRepository.deleteSession(sessionId)
            if (sessionId == _uiState.value.currentSessionId) {
                val next = deps.chatRepository.sessions.first().firstOrNull()?.id
                    ?: deps.chatRepository.createSession()
                selectSession(next)
            }
        }
    }

    fun send() {
        val text = draftState.text.trim().toString()
        val sessionId = _uiState.value.currentSessionId
        if (text.isEmpty() || sessionId == 0L || _uiState.value.isGenerating) return

        stopRequested = false
        generateJob = viewModelScope.launch {
            // Re-check at send time: settings may have changed since the screen opened. When the
            // assistant is not configured, keep the draft, show a hint and leave no error bubble.
            if (!deps.llmService.isConfigured()) {
                _uiState.value = _uiState.value.copy(
                    message = deps.strings.get(R.string.llm_not_configured)
                )
                return@launch
            }

            draftState.clearText()
            _uiState.value = _uiState.value.copy(
                isGenerating = true,
                streamingText = "",
                streamingReasoning = "",
                message = null
            )

            // Keep the process in the foreground while the reply streams, so switching away from
            // the chat does not let the system kill the generation. Best effort: if the platform
            // refuses to start the service, the generation still proceeds.
            try {
                ChatKeepAliveService.start(getApplication(), sessionId)
            } catch (_: Exception) {
                // Ignore: the keep-alive is an optimisation, not a requirement
            }

            // How the reply ended, captured here so the notification is posted after the answer
            // has been persisted and the student can open it straight away
            var outcome: ReplyOutcome? = null

            try {
                val isFirst = deps.chatRepository.getMessagesSync(sessionId).isEmpty()

                deps.chatRepository.addMessage(sessionId, "user", text)
                deps.chatRepository.touchSession(sessionId)

                val history = deps.chatRepository.getMessagesSync(sessionId)
                    .map { (val role, val content) -> LlmMessage(role, content) }
                // Rebuild the exam context on every turn, not just the first one. Conversation
                // history only carries user/assistant text, so without this the model loses all
                // score data as soon as the student asks a follow-up question.
                val context = buildContext()
                val webSearch = if (_uiState.value.searchEnabled) {
                    deps.llmService.webSearchCapability()
                } else {
                    WebSearchCapability.NONE
                }

                val result = completeWithNetworkRetry(
                    maxRetries = maxRetries,
                    onRetry = { retry ->
                        // Start the next attempt from a clean bubble so the partial text of the
                        // failed one is not mixed into the retry
                        _uiState.value = _uiState.value.copy(
                            streamingText = "",
                            streamingReasoning = ""
                        )
                        renderMessages()
                        delay((retryBaseDelayMs * retry).milliseconds)
                    },
                    attempt = {
                        deps.llmService.complete(
                            history = history,
                            context = context,
                            includeSystemPrompt = isFirst,
                            progress = { delta ->
                                _uiState.value = _uiState.value.copy(
                                    streamingText = _uiState.value.streamingText.orEmpty() + delta
                                )
                                renderMessages()
                            },
                            reasoningProgress = { delta ->
                                _uiState.value = _uiState.value.copy(
                                    streamingReasoning =
                                        _uiState.value.streamingReasoning.orEmpty() + delta
                                )
                                renderMessages()
                            },
                            webSearch = webSearch
                        )
                    }
                )

                _uiState.value = _uiState.value
                    .copy(streamingText = null, streamingReasoning = null)
                renderMessages()

                val cancelled = result.errorKind == LlmErrorKind.CANCELLED
                if (!result.isSuccess && !cancelled) {
                    _uiState.value = _uiState.value.copy(message = messageFor(result))
                }

                // Only the pages the model actually cited are kept, so the chips match the answer.
                val citedSources = CitationParser.citedSources(result.content, result.sources)

                // Only persist real model output. A plain failure with no partial answer is surfaced
                // via the Snackbar and must not leave an error bubble in the transcript. A cancelled
                // stream keeps whatever arrived, shown as a normal (not red) bubble. A thought-only
                // reply is kept too, so a model that spends its budget on thinking is not silent.
                if (result.content.isNotEmpty() || result.reasoning.isNotEmpty()) {
                    deps.chatRepository.addMessage(
                        sessionId,
                        "assistant",
                        result.content,
                        result.reasoning,
                        citedSources
                    )
                    deps.chatRepository.touchSession(sessionId)
                }

                // Generate the title in its own coroutine so it is never cancelled by "stop" and
                // never blocks the reply. Only attempt it on the first successful answer of a
                // session that still has no title.
                if (result.isSuccess && result.content.isNotEmpty()) {
                    maybeGenerateTitle(sessionId)
                }

                outcome = ReplyOutcome(
                    result.isSuccess,
                    result.content,
                    result.errorKind,
                    hasAnswer = result.content.isNotEmpty() || result.reasoning.isNotEmpty()
                )
            } catch (_: CancellationException) {
                val partial = _uiState.value.streamingText.orEmpty()
                val partialReasoning = _uiState.value.streamingReasoning.orEmpty()
                // A cancellation that did not come from the stop button means the ViewModel is
                // going away; there is nobody to notify. Set this before the writes below, which
                // can themselves be interrupted by the cancellation.
                if (stopRequested) {
                    outcome = ReplyOutcome(
                        false,
                        partial,
                        LlmErrorKind.CANCELLED,
                        hasAnswer = partial.isNotBlank() || partialReasoning.isNotBlank()
                    )
                }
                if (partial.isNotBlank() || partialReasoning.isNotBlank()) {
                    deps.chatRepository.addMessage(
                        sessionId,
                        "assistant",
                        partial,
                        partialReasoning
                    )
                    deps.chatRepository.touchSession(sessionId)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    message = deps.strings.get(R.string.llm_error_unknown) +
                            (e.message?.let { ": $it" } ?: "")
                )
                outcome = ReplyOutcome(false, "", LlmErrorKind.UNKNOWN)
            } finally {
                _uiState.value = _uiState.value.copy(
                    isGenerating = false,
                    streamingText = null,
                    streamingReasoning = null
                )
                renderMessages()
                generateJob = null
                val finished = outcome
                if (finished != null) {
                    // The job may already be cancelled, so neither the unread write nor the
                    // notification may run in the cancelled context. Both run before dropping the
                    // foreground state, so the process is still alive when the notification is
                    // handed to the system.
                    withContext(NonCancellable) {
                        handleFinishedReply(sessionId, finished)
                    }
                }
                ChatKeepAliveService.stop(getApplication())
            }
        }
    }

    fun stop() {
        // Cancel the coroutine first so the client sees a cancelled job, then cancel the blocking
        // OkHttp call explicitly: a blocked read ignores coroutine cancellation and would otherwise
        // keep producing tokens.
        stopRequested = true
        generateJob?.cancel()
        generateJob = null
        deps.llmService.cancelActive()
    }

    /** Marks the chat screen as resumed or paused, keyed by a per-composition token */
    fun setScreenVisible(token: Any, visible: Boolean) {
        if (visible) {
            visibleTokens += token
            // A reply may have landed while the app was in the background, so the conversation the
            // screen is showing counts as read as soon as it comes back
            viewModelScope.launch { markCurrentSessionRead() }
        } else {
            visibleTokens -= token
        }
    }

    private fun isChatVisible(): Boolean = visibleTokens.isNotEmpty()

    /**
     * Whether [sessionId] is the conversation shown by a resumed chat screen. The chat ViewModel is
     * activity scoped, so the tab and the full screen route always show the same current session.
     */
    private fun isSessionVisible(sessionId: Long): Boolean =
        isChatVisible() && _uiState.value.currentSessionId == sessionId

    private suspend fun markCurrentSessionRead() {
        val sessionId = _uiState.value.currentSessionId
        if (sessionId != 0L) deps.chatRepository.markSessionRead(sessionId)
    }

    /**
     * Records an unread reply when its conversation is not on screen, then posts a notification when
     * the student is away from the chat. Silently skipped when the switch is off, when the chat is on
     * screen, or when there is no session.
     */
    private suspend fun handleFinishedReply(sessionId: Long, outcome: ReplyOutcome) {
        val visible = isSessionVisible(sessionId)
        if (!visible && outcome.hasAnswer) {
            deps.chatRepository.markSessionUnread(sessionId)
        }
        if (visible) return
        val settings = deps.settingsRepository.currentSettings() ?: return
        if (!settings.chatNotificationEnabled) return

        val session = deps.chatRepository.getSession(sessionId)
        val title = session?.title?.takeIf { it.isNotBlank() }
            ?: deps.strings.get(R.string.prophets)
        val text = replyNotificationText(
            content = outcome.content,
            success = outcome.success,
            cancelled = outcome.errorKind == LlmErrorKind.CANCELLED,
            strings = deps.strings
        )
        ChatNotifier.show(getApplication(), sessionId, title, text)
    }

    /**
     * Generates a title once, on the first successful reply of an untitled session. Runs separately
     * from the reply job so a later "stop" cannot cancel it, and falls back to the first user's
     * message when the model is unavailable.
     */
    private fun maybeGenerateTitle(sessionId: Long) {
        titleJob?.cancel()
        titleJob = viewModelScope.launch {
            val session = deps.chatRepository.getSession(sessionId) ?: return@launch
            if (session.title.isNotBlank()) return@launch

            val firstUserMessage = deps.chatRepository.getMessagesSync(sessionId)
                .firstOrNull { it.role == "user" }
            val seed = firstUserMessage?.content ?: return@launch

            val generated = try {
                deps.llmService.generateTitle(seed)
            } catch (_: Exception) {
                ensureActive()
                ""
            }
            val title = generated.ifBlank { seed.take(40) }

            deps.chatRepository.renameSession(sessionId, title)
            if (sessionId == _uiState.value.currentSessionId) {
                _uiState.value = _uiState.value.copy(currentTitle = title)
            }
        }
    }

    private fun observeMessages(sessionId: Long) {
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            deps.chatRepository.messages(sessionId).collect { messages ->
                persistedMessages = messages
                renderMessages()
            }
        }
    }

    private fun renderMessages() {
        val base = persistedMessages.map { message ->
            ChatMessageUi(
                id = message.id,
                role = message.role,
                content = message.content,
                reasoning = message.reasoning,
                sources = deps.chatRepository.sourcesOf(message),
                markdownState = markdownCache[message.id]
            )
                .also { ensureParsed(message.id, message.role, message.content) }
        }
        val streaming = _uiState.value.streamingText
        val streamingReasoning = _uiState.value.streamingReasoning
        _uiState.value = _uiState.value.copy(
            messages = if (streaming == null && streamingReasoning == null) {
                base
            } else {
                base + ChatMessageUi(
                    id = -1L,
                    role = "assistant",
                    content = streaming.orEmpty(),
                    reasoning = streamingReasoning.orEmpty(),
                    isStreaming = true
                )
            }
        )
    }

    /** Parse a non-streaming message's Markdown once and cache it for later recompositions. */
    private fun ensureParsed(id: Long, role: String, content: String) {
        if (role == "user" || content.isBlank() || id in parsingIds ||
            markdownCache.containsKey(id)
        ) {
            return
        }
        parsingIds += id
        viewModelScope.launch {
            val state = withContext(Dispatchers.Default) { parseMarkdown(content) }
            markdownCache[id] = state
            parsingIds -= id
            // Only refresh when the session is unchanged, so a stale parse cannot disturb the UI.
            if (_uiState.value.messages.any { it.id == id }) renderMessages()
        }
    }

    private suspend fun buildContext(): String {
        val settings = deps.settingsRepository.currentSettings() ?: Settings()
        val exams = deps.examRepository.exams.first()
        // The global summary covers every exam, so its subject averages must too; the per-exam
        // comparison deliberately excludes the exam it describes so the two are not mixed up.
        val globalStats = deps.examRepository.getAllSubjectStats().first()
        val parts = mutableListOf(
            ExamContextBuilder.buildGlobal(settings, exams, globalStats, deps.strings)
        )
        if (currentExamId != 0L) {
            val historicalStats = deps.examRepository.getSubjectStats(currentExamId).first()
            deps.examRepository.getExamWithScores(currentExamId).first()?.let { detail ->
                parts += ExamContextBuilder.buildExam(
                    detail,
                    exams,
                    historicalStats,
                    deps.strings
                )
            }
        }
        return parts.joinToString("\n\n")
    }

    private fun messageFor(result: LlmResult): String {
        val resource = when (result.errorKind) {
            LlmErrorKind.NOT_CONFIGURED -> R.string.llm_error_not_configured
            LlmErrorKind.NETWORK -> R.string.llm_error_network
            LlmErrorKind.UNAUTHORIZED -> R.string.llm_error_unauthorized
            LlmErrorKind.NOT_FOUND -> R.string.llm_error_not_found
            LlmErrorKind.RATE_LIMITED -> R.string.llm_error_rate_limited
            LlmErrorKind.CANCELLED -> R.string.llm_error_cancelled
            LlmErrorKind.UNKNOWN, null -> R.string.llm_error_unknown
        }
        val base = deps.strings.get(resource)
        return if (result.message.isNotBlank()) "$base: ${result.message}" else base
    }
}

/** How a reply ended, used to pick the notification body after the answer is persisted */
private data class ReplyOutcome(
    val success: Boolean,
    val content: String,
    val errorKind: LlmErrorKind?,
    /** Whether an assistant message was written to the transcript and is waiting to be read */
    val hasAnswer: Boolean = false
)
