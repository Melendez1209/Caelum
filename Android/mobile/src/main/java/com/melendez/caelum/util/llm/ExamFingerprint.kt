package com.melendez.caelum.util.llm

import com.melendez.caelum.data.entity.ExamWithScores
import com.melendez.caelum.data.entity.ExamWithTotal
import com.melendez.caelum.data.entity.SubjectStat

/**
 * Stable fingerprints of the exam data a summary was generated from. Stored next to the cached
 * summary so the UI can tell that the underlying exams changed and the text is stale.
 */
object ExamFingerprint {

    /** Fingerprint of the whole record, for the home screen's global cards. */
    fun global(exams: List<ExamWithTotal>, stats: List<SubjectStat>): String = fingerprint(
        exams.sortedBy { it.exam.id }.joinToString("|") {
            "${it.exam.id}:${it.exam.name}:${it.exam.startDate}:${it.exam.endDate}:" +
                    "${it.exam.isFavorite}:${it.totalMark}:${it.totalFullMark}"
        } + "#" + stats.sortedBy { it.subjectKey }.joinToString("|") {
            "${it.subjectKey}:${it.avgMark}:${it.avgFullMark}:${it.examCount}"
        }
    )

    /** Fingerprint of one exam and the history it is compared against. */
    fun exam(
        exam: ExamWithScores,
        exams: List<ExamWithTotal>,
        stats: List<SubjectStat>
    ): String = fingerprint(
        "${exam.exam.id}:${exam.exam.name}:${exam.exam.startDate}:${exam.exam.endDate}:" +
                exam.scores.sortedBy { it.subjectKey }
                    .joinToString("|") { "${it.subjectKey}:${it.mark}:${it.fullMark}" } +
                "#" + exams.sortedBy { it.exam.id }
                    .joinToString("|") { "${it.exam.id}:${it.totalMark}:${it.totalFullMark}" } +
                "#" + stats.sortedBy { it.subjectKey }.joinToString("|") {
            "${it.subjectKey}:${it.avgMark}:${it.avgFullMark}:${it.examCount}"
        }
    )

    private fun fingerprint(raw: String): String = raw.hashCode().toString()
}
