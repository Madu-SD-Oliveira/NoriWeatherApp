package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class ForecastTest {

    private fun hour(time: String, rain: Int = 0) = HourlyForecast(
        time = LocalDateTime.parse(time),
        temperature = 20.0,
        rainProbability = rain,
        condition = WeatherCondition.CLEAR,
        uvIndex = 0.0,
    )

    private fun weather(timezone: String?, hourly: List<HourlyForecast> = emptyList()) = Weather(
        city = DefaultCity.copy(timezone = timezone),
        current = CurrentWeather(
            temperature = 20.0, feelsLike = 20.0, condition = WeatherCondition.CLEAR, isDay = true,
            humidity = null, windSpeed = 5.0, windGusts = null, pressure = null, visibility = null,
        ),
        hourly = hourly,
        daily = emptyList(),
        airQuality = null,
        fetchedAt = Instant.EPOCH,
    )

    @Test
    fun `chuva provavel a partir de 50 por cento`() {
        assertFalse(hour("2026-12-14T10:00", rain = 49).isRainLikely())
        assertTrue(hour("2026-12-14T10:00", rain = 50).isRainLikely())
    }

    @Test
    fun `usa o fuso da cidade`() {
        assertEquals(ZoneId.of("Europe/Lisbon"), weather("Europe/Lisbon").zone())
    }

    @Test
    fun `sem fuso ou com fuso invalido usa o do aparelho`() {
        assertEquals(ZoneId.systemDefault(), weather(null).zone())
        assertEquals(ZoneId.systemDefault(), weather("Lugar/Inexistente").zone())
    }

    @Test
    fun `proximas horas comecam na hora atual e descartam as que ja passaram`() {
        val forecast = weather(
            "America/Sao_Paulo",
            listOf(hour("2026-12-14T08:00"), hour("2026-12-14T09:00"), hour("2026-12-14T10:00"), hour("2026-12-14T11:00")),
        )

        val upcoming = forecast.upcomingHours(LocalDateTime.parse("2026-12-14T09:59"))

        assertEquals(listOf(9, 10, 11), upcoming.map { it.time.hour })
    }
}
