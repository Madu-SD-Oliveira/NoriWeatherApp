package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.core.common.AppDispatchers
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.network.NetworkJson
import com.thebugbusters.noriweatherapp.data.local.dao.WeatherCacheDao
import com.thebugbusters.noriweatherapp.data.local.dto.WeatherCacheDto
import com.thebugbusters.noriweatherapp.data.local.dto.toCacheDto
import com.thebugbusters.noriweatherapp.data.local.dto.toDomainWeather
import com.thebugbusters.noriweatherapp.data.local.entity.WeatherCacheEntity
import com.thebugbusters.noriweatherapp.data.remote.api.AirQualityApi
import com.thebugbusters.noriweatherapp.data.remote.api.MetarApi
import com.thebugbusters.noriweatherapp.data.remote.dto.MetarDto
import com.thebugbusters.noriweatherapp.data.remote.api.WeatherApi
import com.thebugbusters.noriweatherapp.data.remote.dto.WeatherForecastResponseDto
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherRepositoryImplTest {

    private val weatherApi = mockk<WeatherApi>()
    private val airQualityApi = mockk<AirQualityApi>()
    private val dao = mockk<WeatherCacheDao>(relaxed = true)
    private val metarApi = mockk<MetarApi>()

    /** O dispatcher usa o agendador do `runTest`, para os tempos limite andarem com o teste. */
    private fun TestScope.repository(metar: MetarApi? = null) = WeatherRepositoryImpl(
        weatherApi = weatherApi,
        airQualityApi = airQualityApi,
        weatherCacheDao = dao,
        dispatchers = AppDispatchers(io = UnconfinedTestDispatcher(testScheduler)),
        stations = metar?.let(::StationReadingsSource),
    )

    private fun stubForecastWithoutCache() {
        coEvery { dao.get(any()) } returns null
        coEvery { airQualityApi.getAirQuality(any(), any(), any()) } throws IOException()
        coEvery { weatherApi.getForecast(any(), any(), any(), any(), any(), any(), any()) } returns
            forecast(FORECAST_WITH_NULLS)
    }

    /** Estação a ~9 km do centro de São Paulo (Congonhas). */
    private fun congonhas(temp: Double, minutesAgo: Long, wx: String? = null, cover: String? = "BKN") = MetarDto(
        icaoId = "SBSP",
        name = "Sao Paulo/Congonhas, SP, BR",
        obsTime = System.currentTimeMillis() / 1000 - minutesAgo * 60,
        temp = temp,
        lat = -23.627,
        lon = -46.655,
        elev = 802.0,
        wxString = wx,
        cover = cover,
    )

    @Test
    fun `temperatura atual vem da estacao proxima quando o boletim e recente`() = runTest {
        stubForecastWithoutCache()
        coEvery { metarApi.getMetars(any(), any(), any()) } returns listOf(congonhas(temp = 24.0, minutesAgo = 20))

        val weather = (repository(metarApi).observeWeather(DefaultCity).toList().single() as DataResult.Success).data

        assertEquals(24.0, weather.current.temperature, 0.0)
        // A sensação acompanha a diferença entre medido e previsto (21,0 − 21,4 + 24).
        assertEquals(23.6, weather.current.feelsLike, 0.001)
        assertEquals("SBSP", weather.current.observation?.stationId)
        // FORECAST_WITH_NULLS diz neblina (45); Congonhas relata nuvens BKN.
        assertEquals(WeatherCondition.CLOUDY, weather.current.condition)
    }

    @Test
    fun `Busca e Favoritas usam a medicao da estacao de cada cidade`() = runTest {
        coEvery { weatherApi.getCurrentForMany(any(), any(), any(), any(), any(), any(), any()) } returns
            NetworkJson.parseToJsonElement(MANY_CURRENT)
        // A consulta perto de São Paulo traz Congonhas; perto do Rio, nada.
        coEvery { metarApi.getMetars(any(), any(), any()) } answers {
            val minLat = firstArg<String>().substringBefore(',').toDouble()
            if (minLat < -23.3) listOf(congonhas(temp = 26.0, minutesAgo = 15, wx = "-TSRA")) else null
        }

        val result = repository(metarApi).currentConditions(listOf(DefaultCity, RIO)) as DataResult.Success

        val saoPaulo = result.data.getValue(DefaultCity.id)
        assertEquals(26.0, saoPaulo.temperature, 0.0)
        assertEquals(WeatherCondition.THUNDERSTORM, saoPaulo.condition)
        assertEquals("SBSP", saoPaulo.observation?.stationId)
        assertEquals(CurrentSnapshot(19.0, WeatherCondition.RAIN, isDay = false), result.data[RIO.id])
    }

    @Test
    fun `falha das estacoes nao derruba Busca e Favoritas`() = runTest {
        coEvery { weatherApi.getCurrentForMany(any(), any(), any(), any(), any(), any(), any()) } returns
            NetworkJson.parseToJsonElement(MANY_CURRENT)
        coEvery { metarApi.getMetars(any(), any(), any()) } throws IOException()

        val result = repository(metarApi).currentConditions(listOf(DefaultCity, RIO)) as DataResult.Success

        assertEquals(CurrentSnapshot(24.3, WeatherCondition.PARTLY_CLOUDY, isDay = true), result.data[DefaultCity.id])
    }

    @Test
    fun `boletim velho fica de fora e vale a previsao`() = runTest {
        stubForecastWithoutCache()
        coEvery { metarApi.getMetars(any(), any(), any()) } returns listOf(congonhas(temp = 24.0, minutesAgo = 180))

        val weather = (repository(metarApi).observeWeather(DefaultCity).toList().single() as DataResult.Success).data

        assertEquals(21.4, weather.current.temperature, 0.0)
        assertNull(weather.current.observation)
    }

    @Test
    fun `falha das estacoes nao derruba a previsao`() = runTest {
        stubForecastWithoutCache()
        coEvery { metarApi.getMetars(any(), any(), any()) } throws IOException()

        val result = repository(metarApi).observeWeather(DefaultCity).toList().single()

        assertEquals(21.4, (result as DataResult.Success).data.current.temperature, 0.0)
    }

    @Test
    fun `sem estacao na area (204) vale a previsao`() = runTest {
        stubForecastWithoutCache()
        coEvery { metarApi.getMetars(any(), any(), any()) } returns null

        val result = repository(metarApi).observeWeather(DefaultCity).toList().single()

        assertEquals(21.4, (result as DataResult.Success).data.current.temperature, 0.0)
    }

    @Test
    fun `busca as estacoes num quadrado de uns 25 km em volta da cidade`() = runTest {
        stubForecastWithoutCache()
        coEvery { metarApi.getMetars(any(), any(), any()) } returns emptyList()

        repository(metarApi).observeWeather(DefaultCity).toList()

        coVerify {
            metarApi.getMetars(
                match { bbox ->
                    val (minLat, minLon, maxLat, maxLon) = bbox.split(",").map(String::toDouble)
                    minLat < DefaultCity.latitude && maxLat > DefaultCity.latitude &&
                        minLon < DefaultCity.longitude && maxLon > DefaultCity.longitude &&
                        maxLat - minLat in 0.4..0.5
                },
                any(),
                any(),
            )
        }
    }

    @Test
    fun `a medicao vai para o cache e volta igual`() = runTest {
        stubForecastWithoutCache()
        coEvery { metarApi.getMetars(any(), any(), any()) } returns listOf(congonhas(temp = 24.0, minutesAgo = 20))
        val weather = (repository(metarApi).observeWeather(DefaultCity).toList().single() as DataResult.Success).data

        val json = NetworkJson.encodeToString(weather.toCacheDto())
        val restored = NetworkJson.decodeFromString<WeatherCacheDto>(json).toDomainWeather()

        assertEquals(weather.current.observation, restored.current.observation)
    }

    private fun forecast(json: String): WeatherForecastResponseDto =
        NetworkJson.decodeFromString(json)

    @Test
    fun `null dentro das series nao derruba a previsao e a hora incompleta sai`() = runTest {
        coEvery { dao.get(any()) } returns null
        coEvery { airQualityApi.getAirQuality(any(), any(), any()) } throws IOException()
        coEvery { weatherApi.getForecast(any(), any(), any(), any(), any(), any(), any()) } returns
            forecast(FORECAST_WITH_NULLS)

        val results = repository().observeWeather(DefaultCity).toList()

        val weather = (results.single() as DataResult.Success).data
        assertEquals(1, weather.hourly.size)
        assertEquals(1, weather.daily.size)
        assertEquals(200.0, weather.current.visibility!!, 0.0)
        assertNull(weather.current.pressure)
        assertNull(weather.airQuality)
    }

    @Test
    fun `campo essencial ausente vira falha em vez de valor inventado`() = runTest {
        coEvery { dao.get(any()) } returns null
        coEvery { airQualityApi.getAirQuality(any(), any(), any()) } throws IOException()
        coEvery { weatherApi.getForecast(any(), any(), any(), any(), any(), any(), any()) } returns
            forecast(FORECAST_WITHOUT_TEMPERATURE)

        val results = repository().observeWeather(DefaultCity).toList()

        assertEquals(DataResult.Failure(ErrorType.Unknown), results.single())
        coVerify(exactly = 0) { dao.upsert(any()) }
    }

    @Test
    fun `falha na rede com cache reemite o cache marcando refreshFailed`() = runTest {
        val cachedWeather = cachedWeather()
        coEvery { dao.get(any()) } returns WeatherCacheEntity(
            cityKey = DefaultCity.id.toString(),
            payloadJson = NetworkJson.encodeToString(cachedWeather.toCacheDto()),
            fetchedAt = System.currentTimeMillis(),
        )
        coEvery { airQualityApi.getAirQuality(any(), any(), any()) } throws IOException()
        coEvery { weatherApi.getForecast(any(), any(), any(), any(), any(), any(), any()) } throws IOException()

        val results = repository().observeWeather(DefaultCity).toList()

        assertEquals(2, results.size)
        val first = results[0] as DataResult.Success
        assertFalse(first.isStale)
        assertFalse(first.refreshFailed)
        val second = results[1] as DataResult.Success
        assertTrue(second.refreshFailed)
        assertTrue(second.isStale)
    }

    @Test
    fun `falha na rede sem cache emite Failure`() = runTest {
        coEvery { dao.get(any()) } returns null
        coEvery { airQualityApi.getAirQuality(any(), any(), any()) } throws IOException()
        coEvery { weatherApi.getForecast(any(), any(), any(), any(), any(), any(), any()) } throws IOException()

        val results = repository().observeWeather(DefaultCity).toList()

        assertEquals(DataResult.Failure(ErrorType.NoInternet), results.single())
    }

    private suspend fun TestScope.cachedWeather(): Weather {
        coEvery { dao.get(any()) } returns null
        coEvery { airQualityApi.getAirQuality(any(), any(), any()) } throws IOException()
        coEvery { weatherApi.getForecast(any(), any(), any(), any(), any(), any(), any()) } returns
            forecast(FORECAST_WITH_NULLS)
        return (repository().observeWeather(DefaultCity).toList().single() as DataResult.Success).data
    }

    @Test
    fun `condicoes de varias cidades em uma requisicao so`() = runTest {
        val cities = listOf(DefaultCity, RIO)
        coEvery { weatherApi.getCurrentForMany(any(), any(), any(), any(), any(), any(), any()) } returns
            NetworkJson.parseToJsonElement(MANY_CURRENT)

        val result = repository().currentConditions(cities) as DataResult.Success

        coVerify(exactly = 1) {
            weatherApi.getCurrentForMany(
                "${DefaultCity.latitude},${RIO.latitude}",
                "${DefaultCity.longitude},${RIO.longitude}",
                any(), any(), any(), any(), any(),
            )
        }
        assertEquals(CurrentSnapshot(24.3, WeatherCondition.PARTLY_CLOUDY, isDay = true), result.data[DefaultCity.id])
        assertEquals(CurrentSnapshot(19.0, WeatherCondition.RAIN, isDay = false), result.data[RIO.id])
    }

    @Test
    fun `traz minima e maxima de hoje e a hora da proxima chuva`() = runTest {
        coEvery { weatherApi.getCurrentForMany(any(), any(), any(), any(), any(), any(), any()) } returns
            NetworkJson.parseToJsonElement(ONE_WITH_DAILY_AND_RAIN)

        val snapshot = (repository().currentConditions(listOf(DefaultCity)) as DataResult.Success)
            .data.getValue(DefaultCity.id)

        assertEquals(16.0, snapshot.min!!, 0.0)
        assertEquals(22.4, snapshot.max!!, 0.0)
        assertEquals(15, snapshot.localTime!!.hour)
        assertEquals(17, snapshot.rainStartHour) // 13h (80%) já passou; 16h tem 40%
    }

    @Test
    fun `uma cidade so vem como objeto e tambem funciona`() = runTest {
        coEvery { weatherApi.getCurrentForMany(any(), any(), any(), any(), any(), any(), any()) } returns
            NetworkJson.parseToJsonElement(ONE_CURRENT)

        val result = repository().currentConditions(listOf(DefaultCity)) as DataResult.Success

        assertEquals(31.0, result.data.getValue(DefaultCity.id).temperature, 0.0)
    }

    @Test
    fun `cidade sem temperatura fica de fora e resposta de tamanho errado vira falha`() = runTest {
        coEvery { weatherApi.getCurrentForMany(any(), any(), any(), any(), any(), any(), any()) } returns
            NetworkJson.parseToJsonElement(MANY_WITH_MISSING)

        val partial = repository().currentConditions(listOf(DefaultCity, RIO)) as DataResult.Success
        assertEquals(setOf(RIO.id), partial.data.keys)

        val wrongSize = repository().currentConditions(listOf(DefaultCity, RIO, DefaultCity.copy(id = 9)))
        assertEquals(DataResult.Failure(ErrorType.Unknown), wrongSize)
    }

    @Test
    fun `sem cidades nao chama a rede`() = runTest {
        assertEquals(DataResult.Success(emptyMap<Long, CurrentSnapshot>()), repository().currentConditions(emptyList()))
        coVerify(exactly = 0) { weatherApi.getCurrentForMany(any(), any(), any(), any(), any(), any(), any()) }
    }

    private companion object {
        val RIO = DefaultCity.copy(id = 3451190, name = "Rio de Janeiro", latitude = -22.9, longitude = -43.18)

        val MANY_CURRENT = """
            [
              {"latitude": 0.0, "longitude": 0.0, "current": {"temperature_2m": 24.3, "is_day": 1, "weather_code": 2}},
              {"latitude": 0.0, "longitude": 0.0, "current": {"temperature_2m": 19.0, "is_day": 0, "weather_code": 63}}
            ]
        """.trimIndent()

        val ONE_CURRENT = """
            {"latitude": 0.0, "longitude": 0.0, "current": {"temperature_2m": 31.0, "is_day": 1, "weather_code": 0}}
        """.trimIndent()

        val ONE_WITH_DAILY_AND_RAIN = """
            {
              "latitude": 0.0, "longitude": 0.0,
              "current": {"time": "2026-12-08T15:30", "temperature_2m": 18.0, "is_day": 1, "weather_code": 3},
              "hourly": {
                "time": ["2026-12-08T13:00", "2026-12-08T15:00", "2026-12-08T16:00", "2026-12-08T17:00"],
                "precipitation_probability": [80, 10, 40, 70]
              },
              "daily": {
                "time": ["2026-12-08", "2026-12-09"],
                "temperature_2m_max": [22.4, 25.0],
                "temperature_2m_min": [16.0, 15.0]
              }
            }
        """.trimIndent()

        val MANY_WITH_MISSING = """
            [
              {"latitude": 0.0, "longitude": 0.0, "current": {"temperature_2m": null, "is_day": 1, "weather_code": 2}},
              {"latitude": 0.0, "longitude": 0.0, "current": {"temperature_2m": 19.0, "is_day": 0, "weather_code": 63}}
            ]
        """.trimIndent()

        val FORECAST_WITH_NULLS = """
            {
              "latitude": -23.5, "longitude": -46.6, "timezone": "America/Sao_Paulo",
              "current": {
                "temperature_2m": 21.4, "relative_humidity_2m": 70, "apparent_temperature": 21.0,
                "is_day": 1, "weather_code": 45, "surface_pressure": null,
                "wind_speed_10m": 8.0, "wind_gusts_10m": 15.0, "visibility": 200.0
              },
              "hourly": {
                "time": ["2026-12-04T00:00", "2026-12-04T01:00"],
                "temperature_2m": [20.0, 19.5],
                "relative_humidity_2m": [70, null],
                "precipitation_probability": [10, null],
                "weather_code": [1, 2],
                "uv_index": [0.0, null]
              },
              "daily": {
                "time": ["2026-12-04", "2026-12-05"],
                "weather_code": [1, null],
                "temperature_2m_max": [25.0, null],
                "temperature_2m_min": [16.0, null],
                "precipitation_probability_max": [20, null],
                "sunrise": ["2026-12-04T05:15", null],
                "sunset": ["2026-12-04T18:40", null]
              }
            }
        """.trimIndent()

        val FORECAST_WITHOUT_TEMPERATURE = """
            {
              "latitude": -23.5, "longitude": -46.6,
              "current": { "apparent_temperature": 21.0, "is_day": 1, "weather_code": 1, "wind_speed_10m": 8.0 }
            }
        """.trimIndent()
    }
}
