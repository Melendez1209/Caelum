package com.melendez.caelum.util.llm

/**
 * Produces the text of one summary card. Kept separate from the view model so the prompt assembly
 * and the model call can be unit tested without Android.
 */
class SummaryGenerator(
    private val service: LlmService,
    private val strings: LlmStrings
) {

    /** Generates [kind] from the exam [context], returning the model's text or a failure. */
    suspend fun generate(kind: SummaryKind, context: String): LlmResult {
        val instruction = strings.get(kind.promptRes)
        return service.summarize(instruction, context)
    }
}
