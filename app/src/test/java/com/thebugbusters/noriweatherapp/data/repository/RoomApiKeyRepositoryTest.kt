package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.auth.GuestAuthRepository
import com.thebugbusters.noriweatherapp.auth.LOCAL_OWNER_ID
import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.data.local.dao.ApiKeyDao
import com.thebugbusters.noriweatherapp.data.local.entity.ApiKeyEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoomApiKeyRepositoryTest {

    private val dao = mockk<ApiKeyDao>(relaxed = true)
    private val repository = RoomApiKeyRepository(dao, SessionManager(GuestAuthRepository()))

    @Test
    fun `le a chave do dono da sessao sem espacos em volta`() = runTest {
        coEvery { dao.getKey(LOCAL_OWNER_ID) } returns "  AIza-chave \n"

        assertEquals("AIza-chave", repository.get())
    }

    @Test
    fun `chave ausente ou em branco vira null`() = runTest {
        coEvery { dao.getKey(any()) } returns null
        assertNull(repository.get())

        coEvery { dao.getKey(any()) } returns "   "
        assertNull(repository.get())
    }

    @Test
    fun `salva a chave colada sem espacos em volta`() = runTest {
        repository.save(" AIza-chave ")

        coVerify(exactly = 1) { dao.upsert(ApiKeyEntity(LOCAL_OWNER_ID, "AIza-chave")) }
    }

    @Test
    fun `remover apaga so a chave do dono da sessao`() = runTest {
        repository.delete()

        coVerify(exactly = 1) { dao.delete(LOCAL_OWNER_ID) }
    }
}
