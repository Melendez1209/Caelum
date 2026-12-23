package com.melendez.caelum.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single turn of an assistant conversation. [role] is either "user" or "assistant"; model errors
 * are stored as assistant messages so a failed request stays visible in the transcript. [reasoning]
 * holds the model's thought process when the provider emits one, and [sources] the cited web pages
 * as a JSON array; both are empty for plain replies.
 */
@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: Long,
    val role: String,
    val content: String,
    val reasoning: String = "",
    val sources: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
