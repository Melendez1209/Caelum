package com.melendez.caelum.util.share

import com.melendez.caelum.data.entity.ExamWithScores
import com.melendez.caelum.data.entity.ExamWithTotal
import com.melendez.caelum.data.entity.SubjectStat
import com.melendez.caelum.util.averageDelta
import com.melendez.caelum.util.formatDateRange
import com.melendez.caelum.util.percentage
import com.melendez.caelum.util.rankOf
import com.melendez.caelum.util.totalFullMark
import com.melendez.caelum.util.totalMark

/**
 * Builds a formatted plain-text summary of an exam for sharing via text.
 */
object ShareTextGenerator {

    /**
     * Produces a human-readable text summary of [examWithScores], including total marks,
     * percentage, rank, and per-subject breakdown.
     */
    fun buildText(
        examWithScores: ExamWithScores,
        allExams: List<ExamWithTotal>,
        subjectStats: List<SubjectStat>,
        subjectNameResolver: (String) -> String,
        labels: ShareLabels
    ): String {
        (val id, val name, val startDate, val endDate) = examWithScores.exam
        val scores = examWithScores.scores
        val totalMark = totalMark(scores)
        val totalFullMark = totalFullMark(scores)
        val pct = percentage(totalMark, totalFullMark)
        val rank = rankOf(id, allExams)
        val examCount = allExams.size

        val dateRange = formatDateRange(startDate, endDate)

        val sb = StringBuilder()
        sb.appendLine("${labels.appName} | ${labels.scoreShare}")
        sb.appendLine()
        sb.appendLine("${labels.exam}: $name")
        sb.appendLine("${labels.date}: $dateRange")
        sb.appendLine()
        sb.appendLine("━━━━━━━━━━━━━━━━━━")
        sb.appendLine(
            "${labels.total}: ${formatScore(totalMark)} / ${formatScore(totalFullMark)} (${
                "%.1f".format(pct)
            }%)"
        )
        sb.appendLine("${labels.rank}: $rank / $examCount")

        // Historical comparison
        val historicalAvg = allExams
            .filter { it.exam.id != id }
            .map { (val totalMark1 = totalMark, val totalFullMark1 = totalFullMark) ->
                percentage(
                    mark = totalMark1,
                    fullMark = totalFullMark1
                )
            }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.toFloat()
        if (historicalAvg != null) {
            val delta = pct - historicalAvg
            val sign = if (delta >= 0) "+" else ""
            sb.appendLine(
                "${labels.vsHistory}: ${"%.1f".format(historicalAvg)}% ($sign${
                    "%.1f".format(
                        delta
                    )
                })"
            )
        }

        sb.appendLine("━━━━━━━━━━━━━━━━━━")
        sb.appendLine()
        sb.appendLine("${labels.subjects}:")

        for ((id, examId, subjectKey, mark, fullMark) in scores) {
            val subjectName = subjectNameResolver(subjectKey)
            val subjectPct = percentage(mark, fullMark)
            val stat = subjectStats.firstOrNull { it.subjectKey == subjectKey }
            val deltaStr = if (stat != null) {
                val delta = averageDelta(mark, fullMark, stat)
                if (delta != null) {
                    val sign = if (delta >= 0) "+" else ""
                    " ($sign${"%.1f".format(delta)})"
                } else ""
            } else ""
            sb.appendLine(
                "  $subjectName: ${formatScore(mark)} / ${formatScore(fullMark)} (${
                    "%.1f".format(subjectPct)
                }%)$deltaStr"
            )
        }

        sb.appendLine()
        sb.appendLine("━━━━━━━━━━━━━━━━━━")
        sb.appendLine(labels.sharedFrom)

        return sb.toString()
    }

    private fun formatScore(value: Float): String =
        if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
}
