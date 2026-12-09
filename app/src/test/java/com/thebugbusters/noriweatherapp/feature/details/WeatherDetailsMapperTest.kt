package com.thebugbusters.noriweatherapp.feature.details

import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.uiText
import com.thebugbusters.noriweatherapp.domain.model.AirQuality
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class WeatherDetailsMapperTest {

    private val now = LocalDateTime.of(2026, 12, 4, 14, 20)

    @Test
    fun `monta cabecalho, metricas, qualidade do ar e sol`() {
        val state = weather().toWeatherDetailsUiState(now)

        assertEquals("14:20", state.localTime)
        assertEquals(18, state.temperature)
        val (humidity, wind, pressure, visibility) = state.metrics
        assertEquals(uiText(R.string.details_percent, 78), humidity.value)
        assertEquals(listOf(uiText(R.string.details_dew_point, 14)), humidity.supporting)
        assertEquals(
            listOf(uiText(R.string.direction_southeast), uiText(R.string.details_gusts, 32)),
            wind.supporting,
        )
        assertEquals(uiText(R.string.details_pressure_hpa, 1014), pressure.value)
        assertEquals(uiText(R.string.details_distance_km_decimal, 8.5), visibility.value)
        assertEquals(uiText(R.string.details_aqi_value, uiText(R.string.aqi_good), 34), state.airQuality?.label)
        assertEquals(SunTimes("06:14", "18:42"), state.sunTimes)
    }

    @Test
    fun `dados ausentes ficam indisponiveis em vez de inventados`() {
        val base = weather()
        val state = base.copy(
            current = base.current.copy(humidity = null, pressure = null, visibility = null, windDirection = null, windGusts = null),
            airQuality = null,
            daily = emptyList(),
        ).toWeatherDetailsUiState(now)

        state.metrics.filterNot { it.label == uiText(R.string.details_wind) }.forEach {
            assertEquals(uiText(R.string.details_unavailable), it.value)
            assertEquals(emptyList<Any>(), it.supporting)
        }
        assertNull(state.airQuality)
        assertNull(state.sunTimes)
    }

    private fun weather() = Weather(
        city = DefaultCity,
        current = CurrentWeather(
            temperature = 18.2,
            feelsLike = 17.0,
            condition = WeatherCondition.CLOUDY,
            isDay = true,
            humidity = 78,
            windSpeed = 20.0,
            windGusts = 32.0,
            pressure = 1014.2,
            visibility = 8_500.0,
            windDirection = 135,
        ),
        hourly = emptyList(),
        daily = listOf(
            DailyForecast(
                date = LocalDate.of(2026, 12, 4),
                condition = WeatherCondition.RAIN,
                tempMin = 16.0,
                tempMax = 22.0,
                rainProbability = 80,
                sunrise = LocalDateTime.of(2026, 12, 4, 6, 14),
                sunset = LocalDateTime.of(2026, 12, 4, 18, 42),
            ),
        ),
        airQuality = AirQuality(usAqi = 34, pm25 = 8.0),
        fetchedAt = Instant.EPOCH,
    )
}
