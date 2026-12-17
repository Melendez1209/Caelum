package com.melendez.caelum.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One cached AI summary card. [examId] is null for the global summaries shown on the home screen
 * and set to the exam being viewed for the per-exam summaries. [dataHash] records the fingerprint
 * of the exam data the summary was generated from, so a stale summary can be detected and replaced.
 */
@Entity(tableName = "ai_summaries")
data class AiSummary(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** The [com.melendez.caelum.util.llm.SummaryKind] name this row belongs to. */
    val kind: String,
    val examId: Long? = null,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val dataHash: String = ""
)
