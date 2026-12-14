package com.thebugbusters.noriweatherapp.data.remote.mapper

import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tabela WMO usada pela Open-Meteo: https://open-meteo.com/en/docs (seção "WMO Weather interpretation codes"). */
class WmoWeatherCodeMapperTest {

    private val table = mapOf(
        WeatherCondition.CLEAR to listOf(0),
        WeatherCondition.PARTLY_CLOUDY to listOf(1, 2),
        WeatherCondition.CLOUDY to listOf(3),
        WeatherCondition.FOG to listOf(45, 48),
        WeatherCondition.DRIZZLE to listOf(51, 53, 55, 56, 57),
        WeatherCondition.RAIN to listOf(61, 63, 65, 66, 67, 80, 81, 82),
        WeatherCondition.SNOW to listOf(71, 73, 75, 77, 85, 86),
        WeatherCondition.THUNDERSTORM to listOf(95, 96, 99),
    )

    @Test
    fun `cada codigo da tabela WMO vira a condicao certa`() {
        table.forEach { (condition, codes) ->
            codes.forEach { code -> assertEquals("código $code", condition, mapWmoCodeToWeatherCondition(code)) }
        }
    }

    @Test
    fun `todas as condicoes do app tem pelo menos um codigo`() {
        assertEquals(WeatherCondition.entries.toSet(), table.keys)
    }

    @Test
    fun `codigo fora da tabela vira ceu limpo`() {
        listOf(-1, 4, 50, 100).forEach { code ->
            assertEquals("código $code", WeatherCondition.CLEAR, mapWmoCodeToWeatherCondition(code))
        }
    }
}
