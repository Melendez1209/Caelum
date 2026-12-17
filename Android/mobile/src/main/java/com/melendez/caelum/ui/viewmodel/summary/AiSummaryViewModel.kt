package com.melendez.caelum.ui.viewmodel.summary

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.melendez.caelum.data.entity.AiSummary
import com.melendez.caelum.data.entity.ExamWithTotal
import com.melendez.caelum.data.entity.Settings
import com.melendez.caelum.util.llm.AssistantGraph
import com.melendez.caelum.util.llm.ExamContextBuilder
import com.melendez.caelum.util.llm.ExamFingerprint
import com.melendez.caelum.util.llm.SummaryGenerator
import com.melendez.caelum.util.llm.SummaryKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Loads the cached AI summary cards for one scope (global or a single exam) and regenerates the
 * ones whose data fingerprint no longer matches. A card that is not configured, has no data or
 * failed to generate is reported as not visible and therefore renders nothing.
 */
class AiSummaryViewModel(application: Application) : AndroidViewModel(application) {

    private val deps = AssistantGraph.get(application)
    private val generator = SummaryGenerator(deps.llmService, deps.strings)

    private val _cards = MutableStateFlow<Map<SummaryKey, SummaryCardUi>>(emptyMap())
    val cards: StateFlow<Map<SummaryKey, SummaryCardUi>> = _cards.asStateFlow()

    private var bindJob: Job? = null
    private val generating = mutableSetOf<SummaryKey>()

    // The scope the last bind call asked for, so a provider change can reload the same cards
    private var boundExamId: Long? = null
    private var boundKinds: List<SummaryKind> = emptyList()

    init {
        // Adding, removing or switching a provider changes whether the assistant is configured at
        // all, so the bound scope is reloaded rather than waiting for the exam data to change
        viewModelScope.launch {
            deps.llmProviderRepository.providers.collect {
                val examId = boundExamId ?: return@collect
                bindJob?.cancel()
                bindJob = viewModelScope.launch { load(examId, boundKinds) }
            }
        }
    }

    /**
     * Binds the view model to [kinds] for [examId], where a null id means the global summaries.
     * Calling it again is cheap: cards that already hold a valid cache are left alone, and a card
     * that is generating is never restarted.
     */
    fun bind(examId: Long?, kinds: List<SummaryKind>) {
        boundExamId = examId
        boundKinds = kinds
        _cards.update { current ->
            current.filterKeys { it.examId == examId && it.kind in kinds }
        }
        bindJob?.cancel()
        bindJob = viewModelScope.launch { load(examId, kinds) }
    }

    /** Forces a card to be regenerated, even when a cached copy is still valid. */
    fun refresh(kind: SummaryKind, examId: Long?) {
        val key = SummaryKey(kind, examId)
        if (key in generating) return
        viewModelScope.launch {
            val settings = deps.settingsRepository.currentSettings() ?: Settings()
            val exams = deps.examRepository.exams.first()
            if (exams.isEmpty()) return@launch
            val context = buildContext(examId, settings, exams) ?: return@launch
            val fingerprint = fingerprintFor(examId, exams) ?: return@launch
            generate(key, kind, examId, context, fingerprint)
        }
    }

    private suspend fun load(examId: Long?, kinds: List<SummaryKind>) {
        // Not configured: hide this scope's cards, the same as a failed generation.
        if (!deps.llmService.isConfigured()) {
            hide(examId, kinds)
            return
        }

        val settings = deps.settingsRepository.currentSettings() ?: Settings()
        val exams = deps.examRepository.exams.first()
        if (exams.isEmpty()) {
            hide(examId, kinds)
            return
        }
        val context = buildContext(examId, settings, exams) ?: run {
            hide(examId, kinds)
            return
        }
        val fingerprint = fingerprintFor(examId, exams) ?: run {
            hide(examId, kinds)
            return
        }

        kinds.forEach { kind ->
            val key = SummaryKey(kind, examId)
            if (key in generating) return@forEach
            val cached = deps.aiSummaryRepository.getSync(kind.name, examId)
            if (cached != null && cached.dataHash == fingerprint && cached.content.isNotBlank()) {
                updateCard(key) { SummaryCardUi(kind, content = cached.content, visible = true) }
            } else {
                updateCard(key) { SummaryCardUi(kind, loading = true, visible = true) }
                // Each card is generated independently so one failure does not hold back the rest.
                viewModelScope.launch {
                    generate(key, kind, examId, context, fingerprint)
                }
            }
        }
    }

    /** Marks every card of one scope as not composed. */
    private fun hide(examId: Long?, kinds: List<SummaryKind>) {
        _cards.update { current ->
            current.mapValues { (key, card) ->
                if (key.examId == examId && key.kind in kinds) card.copy(visible = false) else card
            }
        }
    }

    private suspend fun generate(
        key: SummaryKey,
        kind: SummaryKind,
        examId: Long?,
        context: String,
        fingerprint: String
    ) {
        if (!generating.add(key)) return
        updateCard(key) { SummaryCardUi(kind, loading = true, visible = true) }
        try {
            val result = generator.generate(kind, context)
            if (result.isSuccess && result.content.isNotBlank()) {
                val content = result.content.trim()
                deps.aiSummaryRepository.save(
                    AiSummary(
                        kind = kind.name,
                        examId = examId,
                        content = content,
                        dataHash = fingerprint
                    )
                )
                updateCard(key) { SummaryCardUi(kind, content = content, visible = true) }
            } else {
                updateCard(key) { SummaryCardUi(kind, visible = false) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            updateCard(key) { SummaryCardUi(kind, visible = false) }
        } finally {
            generating.remove(key)
        }
    }

    private fun updateCard(key: SummaryKey, transform: (SummaryCardUi) -> SummaryCardUi) {
        _cards.update { current ->
            val existing = current[key] ?: SummaryCardUi(kind = key.kind)
            current + (key to transform(existing))
        }
    }

    /** The exam data handed to the model, or null when the scope has no exam to describe. */
    private suspend fun buildContext(
        examId: Long?,
        settings: Settings,
        exams: List<ExamWithTotal>
    ): String? = if (examId == null) {
        val stats = deps.examRepository.getAllSubjectStats().first()
        ExamContextBuilder.buildGlobal(settings, exams, stats, deps.strings)
    } else {
        val detail = deps.examRepository.getExamWithScores(examId).first() ?: return null
        val stats = deps.examRepository.getSubjectStats(examId).first()
        ExamContextBuilder.buildExam(detail, exams, stats, deps.strings)
    }

    private suspend fun fingerprintFor(examId: Long?, exams: List<ExamWithTotal>): String? =
        if (examId == null) {
            val stats = deps.examRepository.getAllSubjectStats().first()
            ExamFingerprint.global(exams, stats)
        } else {
            val detail = deps.examRepository.getExamWithScores(examId).first() ?: return null
            val stats = deps.examRepository.getSubjectStats(examId).first()
            ExamFingerprint.exam(detail, exams, stats)
        }
}
