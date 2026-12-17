package com.melendez.caelum.util.llm

import com.melendez.caelum.data.entity.Exam
import com.melendez.caelum.data.entity.ExamScore
import com.melendez.caelum.data.entity.ExamWithScores
import com.melendez.caelum.data.entity.ExamWithTotal
import com.melendez.caelum.data.entity.SubjectStat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ExamFingerprintTest {

    private fun exam(name: String = "Midterm") =
        Exam(id = 1L, name = name, startDate = 1000L, endDate = 2000L)

    private fun totals(mark: Float = 80f, name: String = "Midterm") = listOf(
        ExamWithTotal(exam = exam(name), totalMark = mark, totalFullMark = 100f)
    )

    private fun stats(avg: Float = 75f) = listOf(
        SubjectStat(subjectKey = "math", avgMark = avg, avgFullMark = 100f, examCount = 2)
    )

    @Test
    fun globalIsStableForSameData() {
        assertEquals(
            ExamFingerprint.global(totals(), stats()),
            ExamFingerprint.global(totals(), stats())
        )
    }

    @Test
    fun globalChangesWhenMarkChanges() {
        assertNotEquals(
            ExamFingerprint.global(totals(mark = 80f), stats()),
            ExamFingerprint.global(totals(mark = 90f), stats())
        )
    }

    @Test
    fun globalChangesWhenNameChanges() {
        assertNotEquals(
            ExamFingerprint.global(totals(name = "A"), stats()),
            ExamFingerprint.global(totals(name = "B"), stats())
        )
    }

    @Test
    fun examChangesWhenScoreChanges() {
        fun scored(mark: Float) = ExamWithScores(
            exam = exam(),
            scores = listOf(
                ExamScore(examId = 1L, subjectKey = "math", mark = mark, fullMark = 100f)
            )
        )

        assertNotEquals(
            ExamFingerprint.exam(scored(80f), totals(), stats()),
            ExamFingerprint.exam(scored(90f), totals(), stats())
        )
    }

    @Test
    fun globalIsStableWhenRowOrderChanges() {
        val exams = listOf(
            ExamWithTotal(exam = exam("B").copy(id = 2L), totalMark = 90f, totalFullMark = 100f),
            ExamWithTotal(exam = exam("A").copy(id = 1L), totalMark = 80f, totalFullMark = 100f)
        )
        val stats = listOf(
            SubjectStat(subjectKey = "eng", avgMark = 85f, avgFullMark = 100f, examCount = 3),
            SubjectStat(subjectKey = "math", avgMark = 75f, avgFullMark = 100f, examCount = 2)
        )

        assertEquals(
            ExamFingerprint.global(exams, stats),
            ExamFingerprint.global(exams.reversed(), stats.reversed())
        )
    }

    @Test
    fun examIsStableWhenRowOrderChanges() {
        fun scored(): ExamWithScores = ExamWithScores(
            exam = exam(),
            scores = listOf(
                ExamScore(examId = 1L, subjectKey = "math", mark = 80f, fullMark = 100f),
                ExamScore(examId = 1L, subjectKey = "eng", mark = 90f, fullMark = 100f)
            )
        )
        val exams = listOf(
            ExamWithTotal(exam = exam("B").copy(id = 2L), totalMark = 90f, totalFullMark = 100f),
            ExamWithTotal(exam = exam("A").copy(id = 1L), totalMark = 80f, totalFullMark = 100f)
        )
        val stats = listOf(
            SubjectStat(subjectKey = "eng", avgMark = 85f, avgFullMark = 100f, examCount = 3),
            SubjectStat(subjectKey = "math", avgMark = 75f, avgFullMark = 100f, examCount = 2)
        )
        val reordered = scored().let { it.copy(scores = it.scores.reversed()) }

        assertEquals(
            ExamFingerprint.exam(scored(), exams, stats),
            ExamFingerprint.exam(reordered, exams.reversed(), stats.reversed())
        )
    }
}
