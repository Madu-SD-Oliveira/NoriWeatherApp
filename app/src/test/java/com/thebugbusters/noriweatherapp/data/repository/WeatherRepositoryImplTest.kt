package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.core.common.AppDispatchers
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.network.NetworkJson
import com.thebugbusters.noriweatherapp.data.local.dao.WeatherCacheDao
import com.thebugbusters.noriweatherapp.data.local.dto.toCacheDto
import com.thebugbusters.noriweatherapp.data.local.entity.WeatherCacheEntity
import com.thebugbusters.noriweatherapp.data.remote.api.AirQualityApi
import com.thebugbusters.noriweatherapp.data.remote.api.WeatherApi
import com.thebugbusters.noriweatherapp.data.remote.dto.WeatherForecastResponseDto
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.Weather
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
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

    private fun repository() = WeatherRepositoryImpl(
        weatherApi = weatherApi,
        airQualityApi = airQualityApi,
        weatherCacheDao = dao,
        dispatchers = AppDispatchers(io = UnconfinedTestDispatcher()),
    )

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

    private suspend fun cachedWeather(): Weather {
        coEvery { dao.get(any()) } returns null
        coEvery { airQualityApi.getAirQuality(any(), any(), any()) } throws IOException()
        coEvery { weatherApi.getForecast(any(), any(), any(), any(), any(), any(), any()) } returns
            forecast(FORECAST_WITH_NULLS)
        return (repository().observeWeather(DefaultCity).toList().single() as DataResult.Success).data
    }

    private companion object {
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
