package io.github.lios.wikami.session

import io.github.lios.wikami.agent.ChatMessage
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

data class Session(
    val id: Long,
    val title: String,
    val createdAt: String,
) {
    val messages: MutableList<ChatMessage> = mutableListOf()
}

/**
 * In-memory session store. Good enough for the learning phase; swap for JPA later.
 */
@Service
class ConversationStore {
    private val sessions = ConcurrentHashMap<Long, Session>()
    private val nextId = AtomicLong(1)

    fun create(title: String, createdAt: String): Session {
        val id = nextId.getAndIncrement()
        val s = Session(id, title.ifBlank { "Session $id" }, createdAt)
        sessions[id] = s
        return s
    }

    fun get(id: Long): Session? = sessions[id]

    fun list(): List<Session> = sessions.values.sortedBy { it.id }

    fun append(id: Long, message: ChatMessage): Session? {
        val s = sessions[id] ?: return null
        synchronized(s.messages) { s.messages += message }
        return s
    }
}
