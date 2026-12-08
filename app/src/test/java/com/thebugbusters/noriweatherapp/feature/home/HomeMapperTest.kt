package com.thebugbusters.noriweatherapp.feature.home

import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class HomeMapperTest {

    private val now = LocalDateTime.of(2026, 12, 4, 14, 20)

    @Test
    fun `arredonda temperaturas e usa max e min do dia`() {
        val state = weather(current = 17.6).toHomeUiState(now)
        val conditions = state.conditionsByPeriod.getValue(DayPeriod.AFTERNOON)

        assertEquals(18, conditions.temperature)
        assertEquals(22, conditions.max)
        assertEquals(16, conditions.min)
        assertEquals("14:20", state.localTime)
    }

    @Test
    fun `avisa a hora em que a chuva comeca`() {
        val state = weather(rainByHour = listOf(10, 20, 30, 80, 90)).toHomeUiState(now)

        assertEquals(17, state.conditionsByPeriod.getValue(DayPeriod.AFTERNOON).rainStartHour)
    }

    @Test
    fun `sem chuva forte nao ha aviso`() {
        val state = weather(rainByHour = listOf(10, 20, 30, 40, 49)).toHomeUiState(now)

        assertNull(state.conditionsByPeriod.getValue(DayPeriod.AFTERNOON).rainStartHour)
    }

    @Test
    fun `primeira hora e Agora e dias trazem o deslocamento`() {
        val state = weather().toHomeUiState(now)

        assertEquals(listOf(true, false, false), state.hourly.take(3).map { it.isNow })
        assertEquals(listOf(0, 1), state.daily.map { it.dayOffset })
        assertEquals(18, state.daily.first().current)
        assertNull(state.daily[1].current)
    }

    @Test
    fun `horas que ja passaram ficam de fora`() {
        // A API começa a série às 00h; às 14h20 a primeira hora exibida é 14h.
        val fromMidnight = weather(rainByHour = List(24) { if (it == 8) 90 else 10 })
            .let { it.copy(hourly = it.hourly.map { h -> h.copy(time = h.time.minusHours(14)) }) }
        val state = fromMidnight.toHomeUiState(now)

        assertEquals(14, state.hourly.first().hour)
        assertEquals(true, state.hourly.first().isNow)
        assertNull(state.conditionsByPeriod.getValue(DayPeriod.AFTERNOON).rainStartHour)
    }

    @Test
    fun `periodo inicial segue a hora`() {
        assertEquals(DayPeriod.MORNING, dayPeriodForHour(8))
        assertEquals(DayPeriod.AFTERNOON, dayPeriodForHour(14))
        assertEquals(DayPeriod.NIGHT, dayPeriodForHour(22))
        assertEquals(DayPeriod.NIGHT, dayPeriodForHour(2))
    }

    private fun weather(
        current: Double = 18.0,
        rainByHour: List<Int> = listOf(10, 10, 10, 80, 80, 70),
    ): Weather {
        val start = now.withMinute(0)
        return Weather(
            city = DefaultCity,
            current = CurrentWeather(
                temperature = current,
                feelsLike = 17.0,
                condition = WeatherCondition.CLOUDY,
                isDay = true,
                humidity = 70,
                windSpeed = 12.0,
                windGusts = 20.0,
                pressure = 1015.0,
                visibility = 10_000.0,
            ),
            hourly = rainByHour.mapIndexed { index, rain ->
                HourlyForecast(start.plusHours(index.toLong()), 18.0 - index, rain, WeatherCondition.CLOUDY, 3.0)
            },
            daily = listOf(
                DailyForecast(LocalDate.of(2026, 12, 4), WeatherCondition.RAIN, 15.6, 21.7, 80, null, null),
                DailyForecast(LocalDate.of(2026, 12, 5), WeatherCondition.CLEAR, 15.0, 25.0, 10, null, null),
            ),
            airQuality = null,
            fetchedAt = Instant.EPOCH,
        )
    }
}
