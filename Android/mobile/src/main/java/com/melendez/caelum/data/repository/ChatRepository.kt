package com.melendez.caelum.data.repository

import androidx.room.withTransaction
import com.melendez.caelum.data.AppDatabase
import com.melendez.caelum.data.dao.ChatDao
import com.melendez.caelum.data.entity.ChatMessage
import com.melendez.caelum.data.entity.ChatSession
import com.melendez.caelum.util.llm.SearchSource
import com.melendez.caelum.util.llm.decodeSources
import com.melendez.caelum.util.llm.encodeSources
import kotlinx.coroutines.flow.Flow

/**
 * Assistant conversation storage. Takes the database so that deleting a session and its messages is
 * a single transaction, mirroring the desktop repository.
 */
class ChatRepository(private val database: AppDatabase) {

    private val chatDao: ChatDao = database.chatDao()

    val sessions: Flow<List<ChatSession>> = chatDao.getSessions()

    /** How many conversations hold a reply that finished while they were not on screen. */
    val unreadSessionCount: Flow<Int> = chatDao.observeUnreadSessionCount()

    /** Sessions whose title contains [query]. */
    fun searchSessions(query: String): Flow<List<ChatSession>> = chatDao.searchSessions(query)

    fun messages(sessionId: Long): Flow<List<ChatMessage>> = chatDao.getMessages(sessionId)

    suspend fun getSession(sessionId: Long): ChatSession? = chatDao.getSession(sessionId)

    suspend fun getSessionForExam(examId: Long): ChatSession? = chatDao.getSessionForExam(examId)

    suspend fun createSession(examId: Long? = null, title: String = ""): Long =
        chatDao.insertSession(ChatSession(title = title, examId = examId))

    suspend fun renameSession(sessionId: Long, title: String) =
        chatDao.renameSession(sessionId, title)

    suspend fun touchSession(sessionId: Long) =
        chatDao.touchSession(sessionId, System.currentTimeMillis())

    /** Marks a conversation as holding a reply the student has not read yet. */
    suspend fun markSessionUnread(sessionId: Long) = chatDao.markUnread(sessionId)

    /** Clears the unread marker once the student opens the conversation. */
    suspend fun markSessionRead(sessionId: Long) = chatDao.markRead(sessionId)

    suspend fun deleteSession(sessionId: Long) {
        database.withTransaction {
            chatDao.deleteMessages(sessionId)
            chatDao.deleteSession(sessionId)
        }
    }

    suspend fun addMessage(
        sessionId: Long,
        role: String,
        content: String,
        reasoning: String = "",
        sources: List<SearchSource> = emptyList()
    ): Long = chatDao.insertMessage(
        ChatMessage(
            sessionId = sessionId,
            role = role,
            content = content,
            reasoning = reasoning,
            sources = sources.encodeSources()
        )
    )

    /** The cited web pages stored with a message, empty for plain replies. */
    fun sourcesOf(message: ChatMessage): List<SearchSource> = message.sources.decodeSources()

    suspend fun getMessagesSync(sessionId: Long): List<ChatMessage> =
        chatDao.getMessagesSync(sessionId)
}
