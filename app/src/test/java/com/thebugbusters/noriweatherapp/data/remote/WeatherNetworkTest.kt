package com.thebugbusters.noriweatherapp.data.remote

import com.thebugbusters.noriweatherapp.core.common.AppDispatchers
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.network.NetworkJson
import com.thebugbusters.noriweatherapp.data.local.dao.WeatherCacheDao
import com.thebugbusters.noriweatherapp.data.local.dto.toCacheDto
import com.thebugbusters.noriweatherapp.data.local.entity.WeatherCacheEntity
import com.thebugbusters.noriweatherapp.data.remote.FakeApiServer.Companion.json
import com.thebugbusters.noriweatherapp.data.remote.FakeApiServer.Companion.noResponse
import com.thebugbusters.noriweatherapp.data.remote.FakeApiServer.Companion.status
import com.thebugbusters.noriweatherapp.data.remote.api.AirQualityApi
import com.thebugbusters.noriweatherapp.data.remote.api.WeatherApi
import com.thebugbusters.noriweatherapp.data.repository.WeatherRepositoryImpl
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Previsão e condição atual passando pela rede de verdade (Retrofit, OkHttp com nova tentativa
 * e JSON do app) contra um servidor local: sucesso, erro 500, timeout e JSON inesperado.
 *
 * Usa `runBlocking` e dispatchers reais: a resposta chega por uma thread do OkHttp, e o tempo
 * virtual do `runTest` não espera por ela.
 */
class WeatherNetworkTest {

    private val server = FakeApiServer()
    private val dao = mockk<WeatherCacheDao>(relaxed = true)
    private val repository = WeatherRepositoryImpl(
        weatherApi = server.api(WeatherApi::class.java),
        airQualityApi = server.api(AirQualityApi::class.java),
        weatherCacheDao = dao,
        dispatchers = AppDispatchers(),
    )

    @After
    fun tearDown() {
        server.close()
    }

    private fun loadWeather(): List<DataResult<Weather>> = runBlocking {
        repository.observeWeather(DefaultCity).toList()
    }

    // Previsão da tela Clima

    @Test
    fun `sucesso traz a previsao e a qualidade do ar e salva no cache`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, json(FORECAST_OK))
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))

        val weather = (loadWeather().single() as DataResult.Success).data

        assertEquals(21.4, weather.current.temperature, 0.0)
        assertEquals(WeatherCondition.PARTLY_CLOUDY, weather.current.condition)
        assertEquals(2, weather.hourly.size)
        assertEquals(1, weather.daily.size)
        assertEquals(42, weather.airQuality?.usAqi)
        assertEquals("America/Sao_Paulo", weather.city.timezone)
        coVerify(exactly = 1) { dao.upsert(any()) }
    }

    @Test
    fun `pede a previsao com as coordenadas da cidade e o fuso automatico`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, json(FORECAST_OK))
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))

        loadWeather()

        val url = server.requests(FORECAST).single()
        assertEquals(DefaultCity.latitude, url.queryParameter("latitude")!!.toDouble(), 0.0)
        assertEquals(DefaultCity.longitude, url.queryParameter("longitude")!!.toDouble(), 0.0)
        assertEquals("auto", url.queryParameter("timezone"))
        assertEquals("7", url.queryParameter("forecast_days"))
        assertTrue("temperature_2m" in url.queryParameter("current")!!)
    }

    @Test
    fun `erro 500 tenta de novo uma vez e vira falha de servidor`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, status(500))
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))

        val results = loadWeather()

        assertEquals(DataResult.Failure(ErrorType.Server), results.single())
        assertEquals(2, server.requests(FORECAST).size)
        coVerify(exactly = 0) { dao.upsert(any()) }
    }

    @Test
    fun `erro 500 seguido de sucesso mostra a previsao`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, status(500), json(FORECAST_OK))
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))

        val result = loadWeather().single()

        assertEquals(21.4, (result as DataResult.Success).data.current.temperature, 0.0)
        assertEquals(2, server.requests(FORECAST).size)
    }

    @Test
    fun `erro 404 vira nao encontrado`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, status(404))
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))

        assertEquals(DataResult.Failure(ErrorType.NotFound), loadWeather().single())
        // 4xx não melhora repetindo: uma chamada só.
        assertEquals(1, server.requests(FORECAST).size)
    }

    @Test
    fun `timeout tenta de novo uma vez e vira falha de tempo esgotado`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, noResponse())
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))

        val results = loadWeather()

        assertEquals(DataResult.Failure(ErrorType.Timeout), results.single())
        assertEquals(2, server.requests(FORECAST).size)
    }

    @Test
    fun `resposta que nao e JSON vira falha sem derrubar o app`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, json("<html>Service Unavailable</html>"))
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))

        assertEquals(DataResult.Failure(ErrorType.Unknown), loadWeather().single())
        coVerify(exactly = 0) { dao.upsert(any()) }
    }

    @Test
    fun `JSON com tipo trocado vira falha`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, json(FORECAST_OK.replace("\"temperature_2m\": 21.4", "\"temperature_2m\": \"quente\"")))
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))

        assertEquals(DataResult.Failure(ErrorType.Unknown), loadWeather().single())
    }

    @Test
    fun `JSON vazio vira falha em vez de previsao inventada`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, json("{}"))
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))

        assertEquals(DataResult.Failure(ErrorType.Unknown), loadWeather().single())
    }

    @Test
    fun `campos novos na resposta sao ignorados`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, json(FORECAST_OK.replace("\"timezone\"", "\"campo_novo\": [1, 2], \"timezone\"")))
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))

        assertTrue(loadWeather().single() is DataResult.Success)
    }

    @Test
    fun `falha da qualidade do ar nao derruba a previsao`() {
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, json(FORECAST_OK))
        server.on(AIR_QUALITY, status(500))

        val weather = (loadWeather().single() as DataResult.Success).data

        assertEquals(21.4, weather.current.temperature, 0.0)
        assertNull(weather.airQuality)
    }

    @Test
    fun `com cache, erro 500 mostra o cache e avisa que a atualizacao falhou`() {
        // Primeiro carrega com sucesso para ter um cache de verdade.
        coEvery { dao.get(any()) } returns null
        server.on(FORECAST, json(FORECAST_OK))
        server.on(AIR_QUALITY, json(AIR_QUALITY_OK))
        val cached = (loadWeather().single() as DataResult.Success).data
        coEvery { dao.get(any()) } returns WeatherCacheEntity(
            cityKey = DefaultCity.id.toString(),
            payloadJson = NetworkJson.encodeToString(cached.toCacheDto()),
            fetchedAt = System.currentTimeMillis(),
        )
        server.on(FORECAST, status(500))

        val results = loadWeather()

        assertEquals(2, results.size)
        val first = results[0] as DataResult.Success
        assertFalse(first.refreshFailed)
        val second = results[1] as DataResult.Success
        assertTrue(second.refreshFailed)
        assertEquals(21.4, second.data.current.temperature, 0.0)
    }

    // Condição atual de várias cidades (Busca e Favoritas)

    @Test
    fun `varias cidades numa requisicao so`() {
        server.on(FORECAST, json(MANY_CURRENT))

        val result = runBlocking { repository.currentConditions(listOf(DefaultCity, RIO)) }

        val data = (result as DataResult.Success).data
        assertEquals(CurrentSnapshot(24.3, WeatherCondition.PARTLY_CLOUDY, isDay = true), data[DefaultCity.id])
        assertEquals(CurrentSnapshot(19.0, WeatherCondition.RAIN, isDay = false), data[RIO.id])
        val url = server.requests(FORECAST).single()
        assertEquals("${DefaultCity.latitude},${RIO.latitude}", url.queryParameter("latitude"))
    }

    @Test
    fun `varias cidades com erro 500 vira falha de servidor`() {
        server.on(FORECAST, status(500))

        val result = runBlocking { repository.currentConditions(listOf(DefaultCity, RIO)) }

        assertEquals(DataResult.Failure(ErrorType.Server), result)
        assertEquals(2, server.requests(FORECAST).size)
    }

    @Test
    fun `varias cidades com timeout vira falha de tempo esgotado`() {
        server.on(FORECAST, noResponse())

        val result = runBlocking { repository.currentConditions(listOf(DefaultCity, RIO)) }

        assertEquals(DataResult.Failure(ErrorType.Timeout), result)
    }

    @Test
    fun `varias cidades com JSON inesperado vira falha`() {
        server.on(FORECAST, json("""{"error": true, "reason": "Latitude must be in range"}"""))

        val result = runBlocking { repository.currentConditions(listOf(DefaultCity, RIO)) }

        assertEquals(DataResult.Failure(ErrorType.Unknown), result)
    }

    private companion object {
        const val FORECAST = "/forecast"
        const val AIR_QUALITY = "/air-quality"

        val RIO = DefaultCity.copy(id = 3451190, name = "Rio de Janeiro", latitude = -22.9, longitude = -43.18)

        val FORECAST_OK = """
            {
              "latitude": -23.5, "longitude": -46.6, "elevation": 760.0,
              "timezone": "America/Sao_Paulo",
              "current": {
                "time": "2026-12-04T10:00",
                "temperature_2m": 21.4, "relative_humidity_2m": 70, "apparent_temperature": 21.0,
                "is_day": 1, "weather_code": 2, "pressure_msl": 1015.2,
                "wind_speed_10m": 8.0, "wind_direction_10m": 120, "wind_gusts_10m": 15.0, "visibility": 20000.0
              },
              "hourly": {
                "time": ["2026-12-04T10:00", "2026-12-04T11:00"],
                "temperature_2m": [21.4, 22.0],
                "apparent_temperature": [21.0, 21.8],
                "relative_humidity_2m": [70, 65],
                "precipitation_probability": [10, 20],
                "weather_code": [2, 3],
                "uv_index": [4.0, 5.5],
                "pressure_msl": [1015.2, 1014.8]
              },
              "daily": {
                "time": ["2026-12-04"],
                "weather_code": [2],
                "temperature_2m_max": [25.0],
                "temperature_2m_min": [16.0],
                "precipitation_probability_max": [20],
                "sunrise": ["2026-12-04T05:15"],
                "sunset": ["2026-12-04T18:40"]
              }
            }
        """.trimIndent()

        val AIR_QUALITY_OK = """
            {"latitude": -23.5, "longitude": -46.6, "current": {"us_aqi": 42, "pm2_5": 9.5}}
        """.trimIndent()

        val MANY_CURRENT = """
            [
              {"latitude": 0.0, "longitude": 0.0, "current": {"temperature_2m": 24.3, "is_day": 1, "weather_code": 2}},
              {"latitude": 0.0, "longitude": 0.0, "current": {"temperature_2m": 19.0, "is_day": 0, "weather_code": 63}}
            ]
        """.trimIndent()
    }
}
