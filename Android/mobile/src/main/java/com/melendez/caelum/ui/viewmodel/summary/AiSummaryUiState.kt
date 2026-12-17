package com.melendez.caelum.ui.viewmodel.summary

import com.melendez.caelum.util.llm.SummaryKind

/** Identifies one card: its kind and the exam scope, where `null` means the global home screen. */
data class SummaryKey(val kind: SummaryKind, val examId: Long?)

/**
 * The render state of one summary card. A card is only composed when [visible] is true, so a
 * summary that was never generated, is not configured, or failed stays out of the UI.
 */
data class SummaryCardUi(
    val kind: SummaryKind,
    val content: String? = null,
    val loading: Boolean = false,
    val visible: Boolean = false
)
