package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.data.local.dao.ChatMessageDao
import com.thebugbusters.noriweatherapp.data.local.entity.ChatMessageEntity
import com.thebugbusters.noriweatherapp.domain.repository.ChatHistoryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** Histórico do chat na tabela `chat_message`, separado pelo `ownerId` da sessão. */
class RoomChatHistoryRepository(
    private val dao: ChatMessageDao,
    private val sessionManager: SessionManager,
    private val clock: () -> Long = System::currentTimeMillis,
) : ChatHistoryRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeMessages(): Flow<List<ChatMessage>> = sessionManager.ownerId
        .flatMapLatest { ownerId -> dao.observeAll(ownerId) }
        .map { entities -> entities.map { it.toChatMessage() } }

    override suspend fun add(role: ChatRole, text: String): ChatMessage {
        val entity = ChatMessageEntity(
            ownerId = sessionManager.currentOwnerId(),
            role = role.toStored(),
            text = text,
            createdAt = clock(),
        )
        val id = dao.insert(entity)
        return entity.copy(id = id).toChatMessage()
    }

    override suspend fun clear() {
        dao.clear(sessionManager.currentOwnerId())
    }
}

private const val ROLE_USER = "user"
private const val ROLE_ASSISTANT = "assistant"

private fun ChatRole.toStored(): String = when (this) {
    ChatRole.USER -> ROLE_USER
    ChatRole.ASSISTANT -> ROLE_ASSISTANT
}

private fun ChatMessageEntity.toChatMessage() = ChatMessage(
    id = id,
    role = if (role == ROLE_USER) ChatRole.USER else ChatRole.ASSISTANT,
    text = text,
    createdAtMillis = createdAt,
)
