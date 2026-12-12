package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.data.local.dao.ApiKeyDao
import com.thebugbusters.noriweatherapp.data.local.entity.ApiKeyEntity
import com.thebugbusters.noriweatherapp.domain.repository.ApiKeyRepository

/** Chave do Gemini salva no Room, uma por dono (`ownerId` da sessão). Só fica neste aparelho. */
class RoomApiKeyRepository(
    private val dao: ApiKeyDao,
    private val sessionManager: SessionManager,
) : ApiKeyRepository {

    override suspend fun get(): String? =
        dao.getKey(sessionManager.currentOwnerId())?.trim()?.takeIf { it.isNotEmpty() }

    override suspend fun save(key: String) {
        dao.upsert(ApiKeyEntity(sessionManager.currentOwnerId(), key.trim()))
    }

    override suspend fun delete() {
        dao.delete(sessionManager.currentOwnerId())
    }
}
