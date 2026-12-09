package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.data.remote.api.MetarApi
import com.thebugbusters.noriweatherapp.data.remote.dto.MetarDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class StationReadingsSourceTest {

    private val api = mockk<MetarApi>()
    private var nowMs = 1_000_000L
    private val source = StationReadingsSource(api, clock = { nowMs })

    private val metar = MetarDto(
        icaoId = "SBSP", name = "Congonhas", obsTime = 1L, temp = 24.0, lat = -23.6, lon = -46.6, cover = "BKN",
    )

    @Test
    fun `a mesma regiao usa o cache por 5 minutos`() = runTest {
        coEvery { api.getMetars(any(), any(), any()) } returns listOf(metar)

        source.near(-23.55, -46.63)
        source.near(-23.551, -46.631)
        nowMs += StationReadingsSource.CACHE_TTL_MS + 1
        source.near(-23.55, -46.63)

        coVerify(exactly = 2) { api.getMetars(any(), any(), any()) }
    }

    @Test
    fun `devolve na mesma ordem das cidades e falha vira lista vazia sem cache`() = runTest {
        coEvery { api.getMetars(match { ",-46." in it }, any(), any()) } returns listOf(metar)
        coEvery { api.getMetars(match { ",-43." in it }, any(), any()) } throws IOException()

        val result = source.nearAll(listOf(-22.9 to -43.18, -23.55 to -46.63))

        assertTrue(result[0].isEmpty())
        assertEquals("SBSP", result[1].single().stationId)
        source.near(-22.9, -43.18)
        coVerify(exactly = 2) { api.getMetars(match { ",-43." in it }, any(), any()) }
    }

    @Test
    fun `tempo limite deixa sem boletins so as cidades que nao responderam`() = runTest {
        coEvery { api.getMetars(match { ",-46." in it }, any(), any()) } returns listOf(metar)
        coEvery { api.getMetars(match { ",-43." in it }, any(), any()) } coAnswers {
            delay(StationReadingsSource.TIMEOUT_MS + 1_000)
            listOf(metar)
        }

        val result = source.nearAll(listOf(-23.55 to -46.63, -22.9 to -43.18))

        assertEquals("SBSP", result[0].single().stationId)
        assertTrue(result[1].isEmpty())
    }
}
