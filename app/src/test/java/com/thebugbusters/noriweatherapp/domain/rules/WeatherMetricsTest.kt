package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import kotlin.math.roundToInt

class WeatherMetricsTest {

    private val now = LocalDateTime.of(2026, 12, 4, 14, 20)

    @Test
    fun `ponto de orvalho pela formula de Magnus`() {
        assertEquals(14, dewPoint(18.0, 78).roundToInt())
        assertEquals(20, dewPoint(20.0, 100).roundToInt())
    }

    @Test
    fun `direcao do vento pelos oito pontos cardeais`() {
        assertEquals(CompassDirection.NORTH, CompassDirection.fromDegrees(0))
        assertEquals(CompassDirection.NORTH, CompassDirection.fromDegrees(350))
        assertEquals(CompassDirection.SOUTHEAST, CompassDirection.fromDegrees(135))
        assertEquals(CompassDirection.WEST, CompassDirection.fromDegrees(270))
        assertEquals(CompassDirection.NORTH, CompassDirection.fromDegrees(360))
    }

    @Test
    fun `tendencia da pressao compara a hora atual com tres horas depois`() {
        assertEquals(PressureTrend.STEADY, weather(1014.0, 1014.5).pressureTrend(now))
        assertEquals(PressureTrend.FALLING_SLIGHTLY, weather(1014.0, 1012.0).pressureTrend(now))
        assertEquals(PressureTrend.FALLING, weather(1014.0, 1010.0).pressureTrend(now))
        assertEquals(PressureTrend.RISING_SLIGHTLY, weather(1014.0, 1016.0).pressureTrend(now))
        assertEquals(PressureTrend.RISING, weather(1014.0, 1018.0).pressureTrend(now))
    }

    @Test
    fun `sem pressao por hora nao ha tendencia`() {
        assertNull(weather(null, null).pressureTrend(now))
    }

    @Test
    fun `faixas de visibilidade e qualidade do ar`() {
        assertEquals(VisibilityLevel.GOOD, VisibilityLevel.fromMeters(8_500.0))
        assertEquals(VisibilityLevel.DENSE_FOG, VisibilityLevel.fromMeters(400.0))
        assertEquals(AirQualityLevel.GOOD, AirQualityLevel.fromAqi(34))
        assertEquals(AirQualityLevel.MODERATE, AirQualityLevel.fromAqi(51))
        assertEquals(AirQualityLevel.HAZARDOUS, AirQualityLevel.fromAqi(420))
    }

    private fun weather(startPressure: Double?, endPressure: Double?): Weather {
        val start = now.withMinute(0)
        val pressures = listOf(startPressure, null, null, endPressure)
        return Weather(
            city = DefaultCity,
            current = CurrentWeather(
                temperature = 18.0,
                feelsLike = 17.0,
                condition = WeatherCondition.CLOUDY,
                isDay = true,
                humidity = 78,
                windSpeed = 20.0,
                windGusts = 32.0,
                pressure = startPressure,
                visibility = 8_500.0,
            ),
            hourly = pressures.mapIndexed { index, pressure ->
                HourlyForecast(
                    time = start.plusHours(index.toLong()),
                    temperature = 18.0,
                    rainProbability = 0,
                    condition = WeatherCondition.CLOUDY,
                    uvIndex = 3.0,
                    pressure = pressure,
                )
            },
            daily = emptyList(),
            airQuality = null,
            fetchedAt = Instant.EPOCH,
        )
    }
}
