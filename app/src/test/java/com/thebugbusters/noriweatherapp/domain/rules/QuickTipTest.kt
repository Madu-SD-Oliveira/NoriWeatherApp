package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class QuickTipTest {

    @Test
    fun `chuva vem antes da temperatura`() {
        assertEquals(QuickTip.RainAt(17), QuickTip.from(30, WeatherCondition.CLEAR, rainStartHour = 17, currentHour = 14))
        assertEquals(QuickTip.RainLikelyNow, QuickTip.from(30, WeatherCondition.CLEAR, rainStartHour = 14, currentHour = 14))
        assertEquals(QuickTip.RainingNow, QuickTip.from(20, WeatherCondition.RAIN, rainStartHour = null, currentHour = 14))
    }

    @Test
    fun `sem chuva segue as faixas de temperatura`() {
        assertEquals(QuickTip.Cold, QuickTip.from(11, WeatherCondition.CLEAR, null, 10))
        assertEquals(QuickTip.Cool, QuickTip.from(14, WeatherCondition.CLOUDY, null, 10))
        assertEquals(QuickTip.Pleasant, QuickTip.from(22, WeatherCondition.CLEAR, null, 10))
        assertEquals(QuickTip.Hot, QuickTip.from(29, WeatherCondition.CLEAR, null, 10))
    }

    @Test
    fun `primeira chuva ignora horas passadas e olha so 12 horas`() {
        val now = LocalDateTime.of(2026, 12, 8, 10, 30)
        val series = (0 until 36).map { now.withHour(0).plusHours(it.toLong()) to if (it == 8 || it == 30) 90 else 10 }

        assertEquals(null, firstRainHour(series, now)) // 8h já passou; 6h de amanhã está fora das 12h
        assertEquals(6, firstRainHour(series, now.plusHours(10))) // às 20h30, 6h de amanhã está dentro
    }
}
