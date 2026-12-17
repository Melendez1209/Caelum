package com.melendez.caelum.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.melendez.caelum.data.entity.AiSummary
import kotlinx.coroutines.flow.Flow

/** Reads and writes the cached AI summary cards. */
@Dao
interface AiSummaryDao {

    /** The cached summary for one kind and scope, or null while it has never been generated. */
    @Query("SELECT * FROM ai_summaries WHERE kind = :kind AND examId IS :examId LIMIT 1")
    fun observe(kind: String, examId: Long?): Flow<AiSummary?>

    @Query("SELECT * FROM ai_summaries WHERE kind = :kind AND examId IS :examId LIMIT 1")
    suspend fun get(kind: String, examId: Long?): AiSummary?

    /** Drops the cached row of one kind and scope so a save cannot leave a stale copy behind. */
    @Query("DELETE FROM ai_summaries WHERE kind = :kind AND examId IS :examId")
    suspend fun delete(kind: String, examId: Long?)

    /** Every cached summary for one scope, used to drop a deleted exam's per-exam summaries. */
    @Query("SELECT * FROM ai_summaries WHERE examId IS :examId")
    fun observeForExam(examId: Long?): Flow<List<AiSummary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(summary: AiSummary)

    @Query("DELETE FROM ai_summaries WHERE examId = :examId")
    suspend fun deleteForExam(examId: Long)

    @Query("DELETE FROM ai_summaries")
    suspend fun clear()
}
