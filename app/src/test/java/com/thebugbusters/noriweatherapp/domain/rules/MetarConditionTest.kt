package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MetarConditionTest {

    @Test
    fun `trovoada com chuva vira tempestade`() {
        assertEquals(WeatherCondition.THUNDERSTORM, metarCondition("+TSRA HZ", "BKN"))
        assertEquals(WeatherCondition.THUNDERSTORM, metarCondition("TS", "FEW"))
    }

    @Test
    fun `chuva e pancada viram chuva, garoa vira garoa`() {
        assertEquals(WeatherCondition.RAIN, metarCondition("-RA", "OVC"))
        assertEquals(WeatherCondition.RAIN, metarCondition("-SHRA", "SCT"))
        assertEquals(WeatherCondition.DRIZZLE, metarCondition("-DZ BR", "OVC"))
    }

    @Test
    fun `fenomeno nas vizinhancas ou recente nao conta`() {
        // Congonhas às 14h de 09/12: trovoada recente (RETSRA vai nas observações) e pancada por perto.
        assertEquals(WeatherCondition.CLOUDY, metarCondition("VCSH", "BKN"))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, metarCondition("RETSRA", "SCT"))
    }

    @Test
    fun `sem fenomeno vale a cobertura de nuvens`() {
        assertEquals(WeatherCondition.CLEAR, metarCondition(null, "CAVOK"))
        assertEquals(WeatherCondition.CLEAR, metarCondition("", "SKC"))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, metarCondition(null, "FEW"))
        assertEquals(WeatherCondition.CLOUDY, metarCondition(null, "OVC"))
        assertEquals(WeatherCondition.FOG, metarCondition("FG", "OVX"))
    }

    @Test
    fun `bruma e fumaca nao mudam a condicao`() {
        assertEquals(WeatherCondition.PARTLY_CLOUDY, metarCondition("HZ", "SCT"))
        assertEquals(WeatherCondition.CLEAR, metarCondition("FU", "CAVOK"))
    }

    @Test
    fun `boletim sem tempo nem nuvem nao diz nada`() {
        assertNull(metarCondition(null, null))
        assertNull(metarCondition("BR", "XYZ"))
    }
}
