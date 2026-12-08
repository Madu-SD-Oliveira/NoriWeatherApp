package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.auth.GuestAuthRepository
import com.thebugbusters.noriweatherapp.auth.LOCAL_OWNER_ID
import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.data.local.dao.FavoriteCityDao
import com.thebugbusters.noriweatherapp.data.local.entity.FavoriteCityEntity
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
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

class RoomFavoritesRepositoryTest {

    private val dao = mockk<FavoriteCityDao>(relaxed = true)
    private val repository = RoomFavoritesRepository(
        dao = dao,
        sessionManager = SessionManager(GuestAuthRepository()),
        clock = { 1_000L },
    )

    @Test
    fun `salva a cidade do dono da sessao no fim da lista`() = runTest {
        val saved = slot<FavoriteCityEntity>()
        coEvery { dao.insertAtEnd(capture(saved)) } returns Unit

        repository.add(DefaultCity)

        with(saved.captured) {
            assertEquals(LOCAL_OWNER_ID, ownerId)
            assertEquals(DefaultCity.id, cityId)
            assertEquals(DefaultCity.name, name)
            assertEquals(DefaultCity.latitude, lat, 0.0)
            assertEquals(1_000L, createdAt)
        }
    }

    @Test
    fun `remove pelo dono da sessao`() = runTest {
        repository.remove(42L)

        coVerify { dao.delete(LOCAL_OWNER_ID, 42L) }
    }

    @Test
    fun `le as favoritas do dono na ordem do banco`() = runTest {
        every { dao.observeAll(LOCAL_OWNER_ID) } returns flowOf(
            listOf(entity(cityId = 2, position = 0, name = "Rio"), entity(cityId = 1, position = 1, name = "São Paulo")),
        )

        val cities = repository.observeFavorites().first()

        assertEquals(listOf("Rio", "São Paulo"), cities.map { it.name })
        assertEquals(listOf(2L, 1L), cities.map { it.id })
    }

    private fun entity(cityId: Long, position: Int, name: String) = FavoriteCityEntity(
        ownerId = LOCAL_OWNER_ID,
        cityId = cityId,
        name = name,
        region = null,
        country = "Brasil",
        lat = 0.0,
        lon = 0.0,
        position = position,
        createdAt = 0L,
    )
}
