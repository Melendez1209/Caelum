package com.melendez.caelum.data.repository

import androidx.room.withTransaction
import com.melendez.caelum.data.AppDatabase
import com.melendez.caelum.data.entity.AiSummary
import kotlinx.coroutines.flow.Flow

/** Cached AI summary storage, mirroring the chat repository's database-scoped style. */
class AiSummaryRepository(private val database: AppDatabase) {

    private val aiSummaryDao = database.aiSummaryDao()

    /** The cached summary for one kind and scope, or null while it has never been generated. */
    fun get(kind: String, examId: Long?): Flow<AiSummary?> = aiSummaryDao.observe(kind, examId)

    /** Every cached summary for one scope. */
    fun getForExam(examId: Long?): Flow<List<AiSummary>> = aiSummaryDao.observeForExam(examId)

    suspend fun getSync(kind: String, examId: Long?): AiSummary? = aiSummaryDao.get(kind, examId)

    /**
     * Replaces the single cached row of one kind and scope. The row is dropped first because the
     * table keys on an auto-generated id, so a plain upsert would keep appending copies and the
     * read could then return a stale row whose fingerprint no longer matches.
     */
    suspend fun save(summary: AiSummary) = database.withTransaction {
        aiSummaryDao.delete(summary.kind, summary.examId)
        aiSummaryDao.upsert(summary)
    }

    /** Drops a single exam's cached summaries, called when that exam is deleted. */
    suspend fun deleteForExam(examId: Long) = aiSummaryDao.deleteForExam(examId)
}
