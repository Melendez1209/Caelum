package com.melendez.caelum.util.llm

import androidx.annotation.StringRes
import com.melendez.caelum.R

/**
 * The AI summary cards the app can show. Each kind has a user-facing title and the instruction
 * handed to the model. The instruction is kept in English because it is prompt text, not UI text;
 * the model is told by the shared system prompt to answer in the student's language.
 */
enum class SummaryKind(
    @StringRes val titleRes: Int,
    @StringRes val promptRes: Int
) {
    OVERVIEW(
        R.string.ai_summary_overview_title,
        R.string.ai_summary_overview_prompt
    ),
    STRENGTHS(
        R.string.ai_summary_strengths_title,
        R.string.ai_summary_strengths_prompt
    ),
    ADVICE(
        R.string.ai_summary_advice_title,
        R.string.ai_summary_advice_prompt
    ),
    RECENT_EXAM(
        R.string.ai_summary_recent_title,
        R.string.ai_summary_recent_prompt
    )
}
