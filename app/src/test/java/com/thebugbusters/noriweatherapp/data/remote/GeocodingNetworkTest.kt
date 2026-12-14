package com.thebugbusters.noriweatherapp.data.remote

import com.thebugbusters.noriweatherapp.core.common.AppDispatchers
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.data.remote.FakeApiServer.Companion.json
import com.thebugbusters.noriweatherapp.data.remote.FakeApiServer.Companion.noResponse
import com.thebugbusters.noriweatherapp.data.remote.FakeApiServer.Companion.status
import com.thebugbusters.noriweatherapp.data.remote.api.GeocodingApi
import com.thebugbusters.noriweatherapp.data.repository.GeocodingRepositoryImpl
import com.thebugbusters.noriweatherapp.domain.model.City
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/** Busca de cidades contra um servidor local: sucesso, erro 500, timeout e JSON inesperado. */
class GeocodingNetworkTest {

    private val server = FakeApiServer()
    private val repository = GeocodingRepositoryImpl(server.api(GeocodingApi::class.java), AppDispatchers())

    @After
    fun tearDown() {
        server.close()
    }

    private fun search(query: String = "Curitiba"): DataResult<List<City>> = runBlocking { repository.search(query) }

    @Test
    fun `sucesso transforma os resultados em cidades`() {
        server.on(SEARCH, json(CURITIBA))

        val cities = (search() as DataResult.Success).data

        assertEquals(
            City(
                id = 6322752,
                name = "Curitiba",
                region = "Paraná",
                country = "Brasil",
                latitude = -25.42778,
                longitude = -49.27306,
                timezone = "America/Sao_Paulo",
            ),
            cities.single(),
        )
    }

    @Test
    fun `envia o texto digitado e pede os nomes em portugues`() {
        server.on(SEARCH, json(CURITIBA))

        search("São José")

        val url = server.requests(SEARCH).single()
        assertEquals("São José", url.queryParameter("name"))
        assertEquals("pt", url.queryParameter("language"))
        assertEquals("json", url.queryParameter("format"))
    }

    @Test
    fun `sem resultados a API omite a lista e a busca volta vazia`() {
        server.on(SEARCH, json("""{"generationtime_ms": 0.5}"""))

        assertEquals(DataResult.Success(emptyList<City>()), search("xyzxyz"))
    }

    @Test
    fun `erro 500 tenta de novo uma vez e vira falha de servidor`() {
        server.on(SEARCH, status(500))

        assertEquals(DataResult.Failure(ErrorType.Server), search())
        assertEquals(2, server.requests(SEARCH).size)
    }

    @Test
    fun `timeout vira falha de tempo esgotado`() {
        server.on(SEARCH, noResponse())

        assertEquals(DataResult.Failure(ErrorType.Timeout), search())
    }

    @Test
    fun `resultado sem campo obrigatorio vira falha`() {
        // Sem `id` não dá para salvar a cidade nas favoritas.
        server.on(SEARCH, json("""{"results": [{"name": "Curitiba", "latitude": -25.4, "longitude": -49.3}]}"""))

        assertEquals(DataResult.Failure(ErrorType.Unknown), search())
    }

    @Test
    fun `resposta cortada no meio vira falha`() {
        server.on(SEARCH, json(CURITIBA.take(40)))

        assertEquals(DataResult.Failure(ErrorType.Unknown), search())
    }

    private companion object {
        const val SEARCH = "/search"

        val CURITIBA = """
            {
              "results": [
                {
                  "id": 6322752, "name": "Curitiba", "latitude": -25.42778, "longitude": -49.27306,
                  "elevation": 935.0, "feature_code": "PPLA", "country_code": "BR",
                  "admin1": "Paraná", "country": "Brasil", "timezone": "America/Sao_Paulo", "population": 1948626
                }
              ],
              "generationtime_ms": 0.7
            }
        """.trimIndent()
    }
}
