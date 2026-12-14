package com.thebugbusters.noriweatherapp.data.remote

import com.thebugbusters.noriweatherapp.data.remote.FakeApiServer.Companion.json
import com.thebugbusters.noriweatherapp.data.remote.FakeApiServer.Companion.noResponse
import com.thebugbusters.noriweatherapp.data.remote.FakeApiServer.Companion.status
import com.thebugbusters.noriweatherapp.data.remote.api.MetarApi
import com.thebugbusters.noriweatherapp.data.repository.StationReadingsSource
import com.thebugbusters.noriweatherapp.domain.model.StationReading
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * Boletins das estações contra um servidor local. Tudo aqui é opcional: qualquer falha deixa a
 * cidade sem boletins (e com a previsão do modelo), nunca derruba a tela.
 */
class MetarNetworkTest {

    private val server = FakeApiServer()
    private val source = StationReadingsSource(server.api(MetarApi::class.java))

    @After
    fun tearDown() {
        server.close()
    }

    private fun readings(): List<StationReading> = runBlocking { source.near(-23.55, -46.63) }

    @Test
    fun `sucesso traz o boletim da estacao`() {
        server.on(METAR, json(CONGONHAS))

        val reading = readings().single()

        assertEquals("SBSP", reading.stationId)
        assertEquals(24.0, reading.temperature, 0.0)
        assertEquals(Instant.ofEpochSecond(1_765_200_000), reading.observedAt)
        assertEquals(WeatherCondition.RAIN, reading.condition)
        assertEquals("json", server.requests(METAR).single().queryParameter("format"))
    }

    @Test
    fun `sem estacao na area a API responde 204 e a lista volta vazia`() {
        server.on(METAR, status(204))

        assertTrue(readings().isEmpty())
    }

    @Test
    fun `erro 500 volta vazio e nao vai para o cache`() {
        server.on(METAR, status(500))
        assertTrue(readings().isEmpty())

        server.on(METAR, json(CONGONHAS))

        // A próxima consulta vai à rede de novo em vez de lembrar da falha.
        assertEquals("SBSP", readings().single().stationId)
    }

    @Test
    fun `timeout volta vazio`() {
        server.on(METAR, noResponse())

        assertTrue(readings().isEmpty())
    }

    @Test
    fun `JSON inesperado volta vazio`() {
        server.on(METAR, json("""{"error": "Invalid bbox"}"""))

        assertTrue(readings().isEmpty())
    }

    @Test
    fun `boletim incompleto e descartado e os outros ficam`() {
        server.on(METAR, json("""[{"icaoId": "SBMT", "lat": -23.5, "lon": -46.6}, ${CONGONHAS.removeSurrounding("[", "]")}]"""))

        assertEquals(listOf("SBSP"), readings().map { it.stationId })
    }

    private companion object {
        const val METAR = "/api/data/metar"

        val CONGONHAS = """
            [{"icaoId": "SBSP", "name": "Sao Paulo/Congonhas, SP, BR", "obsTime": 1765200000, "temp": 24.0,
              "dewp": 18.0, "lat": -23.627, "lon": -46.655, "elev": 802, "wxString": "-RA", "cover": "BKN",
              "rawOb": "METAR SBSP 081300Z 15008KT 9999 -RA BKN020 24/18 Q1016"}]
        """.trimIndent()
    }
}
