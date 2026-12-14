package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.auth.GuestAuthRepository
import com.thebugbusters.noriweatherapp.auth.LOCAL_OWNER_ID
import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.data.local.dao.ChatMessageDao
import com.thebugbusters.noriweatherapp.data.local.entity.ChatMessageEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomChatHistoryRepositoryTest {

    private val dao = mockk<ChatMessageDao>(relaxed = true)
    private val repository = RoomChatHistoryRepository(
        dao = dao,
        sessionManager = SessionManager(GuestAuthRepository()),
        clock = { 1_000L },
    )

    @Test
    fun `salva a mensagem do dono da sessao e devolve com o id do banco`() = runTest {
        val saved = slot<ChatMessageEntity>()
        coEvery { dao.insert(capture(saved)) } returns 42L

        val message = repository.add(ChatRole.USER, "Vai chover?")

        assertEquals(ChatMessageEntity(ownerId = LOCAL_OWNER_ID, role = "user", text = "Vai chover?", createdAt = 1_000L), saved.captured)
        assertEquals(ChatMessage(42L, ChatRole.USER, "Vai chover?", 1_000L), message)
    }

    @Test
    fun `resposta do assistente e salva com o papel assistant`() = runTest {
        val saved = slot<ChatMessageEntity>()
        coEvery { dao.insert(capture(saved)) } returns 1L

        repository.add(ChatRole.ASSISTANT, "Leve guarda-chuva.")

        assertEquals("assistant", saved.captured.role)
    }

    @Test
    fun `le o historico do dono da sessao na ordem do banco`() = runTest {
        every { dao.observeAll(LOCAL_OWNER_ID) } returns flowOf(
            listOf(
                ChatMessageEntity(id = 1, ownerId = LOCAL_OWNER_ID, role = "user", text = "Oi", createdAt = 10),
                ChatMessageEntity(id = 2, ownerId = LOCAL_OWNER_ID, role = "assistant", text = "Olá!", createdAt = 20),
            ),
        )

        val messages = repository.observeMessages().first()

        assertEquals(
            listOf(
                ChatMessage(1, ChatRole.USER, "Oi", 10),
                ChatMessage(2, ChatRole.ASSISTANT, "Olá!", 20),
            ),
            messages,
        )
    }

    @Test
    fun `papel desconhecido no banco vira mensagem do assistente`() = runTest {
        every { dao.observeAll(any()) } returns flowOf(
            listOf(ChatMessageEntity(id = 1, ownerId = LOCAL_OWNER_ID, role = "system", text = "x", createdAt = 0)),
        )

        assertEquals(ChatRole.ASSISTANT, repository.observeMessages().first().single().role)
    }

    @Test
    fun `apagar conversa apaga so a do dono da sessao`() = runTest {
        repository.clear()

        coVerify(exactly = 1) { dao.clear(LOCAL_OWNER_ID) }
    }
}
