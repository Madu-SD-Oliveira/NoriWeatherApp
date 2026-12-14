package com.thebugbusters.noriweatherapp.feature.home

import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.uiText
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.domain.rules.DryWindowForecast
import com.thebugbusters.noriweatherapp.feature.home.components.iconRes
import com.thebugbusters.noriweatherapp.feature.home.components.labelRes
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

        assertEquals(14, state.hourly.first().time.hour)
        assertEquals(true, state.hourly.first().isNow)
        assertNull(state.conditionsByPeriod.getValue(DayPeriod.AFTERNOON).rainStartHour)
    }

    @Test
    fun `cada periodo mostra a previsao da sua hora e o atual mostra agora`() {
        // 14h20: Tarde é o período atual; Noite é 21h de hoje; Manhã já passou, então é 9h de amanhã.
        val state = weather(rainByHour = List(48) { 10 }).toHomeUiState(now)

        assertEquals(DayPeriod.AFTERNOON, state.currentPeriod)

        val afternoon = state.conditionsByPeriod.getValue(DayPeriod.AFTERNOON)
        assertNull(afternoon.forecastHour)
        assertEquals(18, afternoon.temperature)

        val night = state.conditionsByPeriod.getValue(DayPeriod.NIGHT)
        assertEquals(21, night.forecastHour)
        assertEquals(11, night.temperature) // 18 - 7 horas
        assertEquals(22, night.max) // máxima de hoje
        assertNull(night.feelsLike) // a hora não traz sensação térmica

        val morning = state.conditionsByPeriod.getValue(DayPeriod.MORNING)
        assertEquals(9, morning.forecastHour)
        assertEquals(-1, morning.temperature) // 18 - 19 horas
        assertEquals(25, morning.max) // máxima de amanhã
        assertEquals(15, morning.min)
    }

    @Test
    fun `sem a hora do periodo na previsao usa as condicoes de agora`() {
        val state = weather(rainByHour = listOf(10, 10)).toHomeUiState(now)

        assertNull(state.conditionsByPeriod.getValue(DayPeriod.NIGHT).forecastHour)
    }

    @Test
    fun `dicas e janela seca viram textos do strings xml com os valores`() {
        val state = weather().toHomeUiState(now)

        val outing = state.adviceByCategory.getValue(AdviceCategory.OUTING)
        assertEquals(uiText(R.string.advice_outing_leave_before_title, 17), outing.title)
        assertEquals(uiText(R.string.dry_window_best_until, 17), state.dryWindow.badge)
        assertEquals(
            uiText(R.string.dry_window_marker_rain_at, 17, 80),
            state.dryWindow.markers.single { it.highlighted }.label,
        )
    }

    @Test
    fun `chuva o tempo todo destaca o agora`() {
        val dryWindow = DryWindowForecast.RainingNow(
            probability = 90, dryFromIndex = null, dryFromHour = null, windowHours = 12, lastHour = 2,
        ).toDryWindow()

        assertEquals(uiText(R.string.dry_window_rain_all), dryWindow.badge)
        assertEquals(uiText(R.string.dry_window_marker_now_rain, 90), dryWindow.markers.first().label)
        assertEquals(true, dryWindow.markers.first().highlighted)
    }

    @Test
    fun `hora escolhida segue a hora e nao a posicao`() {
        val before = weather().toHomeUiState(now).hourly
        val chosen = before[3].time.toString() // 17h

        // Uma hora depois, a lista começa às 15h: as 17h passam para a posição 2.
        val after = weather().toHomeUiState(now.plusHours(1)).hourly

        assertEquals(17, after[after.indexOfHour(chosen)].time.hour)
        assertEquals(2, after.indexOfHour(chosen))
        assertEquals(0, after.indexOfHour(null))
        assertEquals(0, after.indexOfHour(before[0].time.toString())) // 14h já saiu: volta ao Agora
    }

    @Test
    fun `icone noturno segue o sol de agora e a hora da previsao`() {
        val state = weather(rainByHour = List(48) { 10 }).toHomeUiState(now)

        assertEquals(false, state.conditionsByPeriod.getValue(DayPeriod.AFTERNOON).isNight) // isDay = true
        assertEquals(true, state.conditionsByPeriod.getValue(DayPeriod.NIGHT).isNight) // 21h, sem nascer/pôr: fallback
        assertEquals(false, state.conditionsByPeriod.getValue(DayPeriod.MORNING).isNight) // 9h
    }

    @Test
    fun `ceu limpo a noite nao aparece como ensolarado`() {
        val base = weather()
        val clear = base.current.copy(condition = WeatherCondition.CLEAR)
        val state = base.copy(current = clear.copy(isDay = false)).toHomeUiState(now.withHour(19))
        val conditions = state.conditionsByPeriod.getValue(DayPeriod.NIGHT)

        assertEquals(R.string.condition_clear_sky, conditions.condition.labelRes(conditions.isNight))
        assertEquals(R.drawable.ic_dark_mode, conditions.condition.iconRes(conditions.isNight))
        assertEquals(R.string.condition_sunny, conditions.condition.labelRes(isNight = false))
        assertEquals(true, state.hourly.first().isNight)
    }

    @Test
    fun `icone noturno usa o por do sol da previsao`() {
        // Pôr do sol às 20h30: às 21h já é noite; nascer às 9h30: às 9h ainda é noite.
        val base = weather(rainByHour = List(48) { 10 })
        val withSun = base.copy(
            daily = base.daily.map { it.copy(sunrise = it.date.atTime(9, 30), sunset = it.date.atTime(20, 30)) },
        )
        val state = withSun.toHomeUiState(now)

        assertEquals(true, state.conditionsByPeriod.getValue(DayPeriod.NIGHT).isNight)
        assertEquals(true, state.conditionsByPeriod.getValue(DayPeriod.MORNING).isNight)
        assertEquals(false, state.hourly.first { it.time.hour == 20 }.isNight)
        assertEquals(true, state.hourly.first { it.time.hour == 21 }.isNight)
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
