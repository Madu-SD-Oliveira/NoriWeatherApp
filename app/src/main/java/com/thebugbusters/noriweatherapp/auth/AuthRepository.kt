package com.thebugbusters.noriweatherapp.auth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface AuthRepository {
    val session: Flow<Session>

    suspend fun signIn(credential: AuthCredential): Result<User>

    suspend fun signOut()
}

/** Implementação do MVP: o app roda sempre como convidado. */
class GuestAuthRepository : AuthRepository {
    private val state = MutableStateFlow<Session>(Session.Guest)

    override val session: Flow<Session> = state.asStateFlow()

    override suspend fun signIn(credential: AuthCredential): Result<User> =
        Result.failure(UnsupportedOperationException("Login ainda não está disponível no MVP"))

    override suspend fun signOut() {
        state.value = Session.Guest
    }
}

/** Fonte única do `ownerId` usado por Room e DataStore. */
class SessionManager(authRepository: AuthRepository) {
    val ownerId: Flow<String> = authRepository.session
        .map { it.ownerId }
        .distinctUntilChanged()

    suspend fun currentOwnerId(): String = ownerId.first()
}
