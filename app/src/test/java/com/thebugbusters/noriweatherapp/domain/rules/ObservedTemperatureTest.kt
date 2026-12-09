package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.StationObservation
import com.thebugbusters.noriweatherapp.domain.model.StationReading
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.time.ZoneId

class ObservedTemperatureTest {

    private val now = Instant.parse("2026-12-09T17:10:00Z")

    /** Jaçanã, zona norte de São Paulo (745 m). */
    private val jacanaLat = -23.4601
    private val jacanaLon = -46.5749
    private val jacanaElevation = 745.0

    private fun reading(
        id: String,
        lat: Double,
        lon: Double,
        temp: Double,
        minutesAgo: Long,
        elevation: Double? = 750.0,
    ) = StationReading(id, "Estação $id", lat, lon, elevation, temp, now.minus(Duration.ofMinutes(minutesAgo)))

    private val campoDeMarte = { temp: Double, minutesAgo: Long -> reading("SBMT", -23.509, -46.638, temp, minutesAgo) }
    private val guarulhos = { temp: Double, minutesAgo: Long -> reading("SBGR", -23.432, -46.469, temp, minutesAgo) }

    private fun pick(vararg readings: StationReading) =
        ObservedTemperature.pick(readings.toList(), jacanaLat, jacanaLon, jacanaElevation, now)

    @Test
    fun `escolhe a estacao mais proxima`() {
        val picked = pick(guarulhos(25.0, 10), campoDeMarte(26.0, 10))

        assertEquals("SBMT", picked?.stationId)
        assertEquals(26.0, picked!!.temperature, 0.0)
        assertEquals(8.4, picked.distanceKm, 0.5)
    }

    @Test
    fun `medicao recente um pouco mais longe vence medicao velha de perto`() {
        // Jaçanã às 14h10 de 09/12: Campo de Marte mediu 26° às 13h; Guarulhos, 25° às 14h.
        val picked = pick(campoDeMarte(26.0, 70), guarulhos(25.0, 10))

        assertEquals("SBGR", picked?.stationId)
    }

    @Test
    fun `de cada estacao vale o boletim mais novo`() {
        val picked = pick(campoDeMarte(28.0, 70), campoDeMarte(26.0, 10))

        assertEquals(26.0, picked!!.temperature, 0.0)
    }

    @Test
    fun `boletim com mais de 90 minutos fica de fora`() {
        val picked = pick(campoDeMarte(28.0, 120), guarulhos(25.0, 20))

        assertEquals("SBGR", picked?.stationId)
    }

    @Test
    fun `estacao a mais de 25 km fica de fora`() {
        val viracopos = reading("SBKP", -23.007, -47.134, 30.0, 10)

        assertNull(pick(viracopos))
    }

    @Test
    fun `estacao com altitude muito diferente fica de fora`() {
        val serra = reading("SERRA", -23.48, -46.60, 15.0, 10, elevation = 1200.0)

        assertNull(pick(serra))
    }

    @Test
    fun `boletim adiantado alem da tolerancia do relogio fica de fora`() {
        assertNull(pick(campoDeMarte(26.0, -30)))
    }

    @Test
    fun `sem boletins nao ha medicao`() {
        assertNull(pick())
    }

    @Test
    fun `withObservation troca a temperatura e ajusta sensacao, maxima e minima de hoje`() {
        val zone = ZoneId.of("America/Sao_Paulo")
        val today = LocalDate.now(zone)
        val nowHour = LocalDateTime.now(zone).truncatedTo(ChronoUnit.HOURS)
        val weather = Weather(
            city = City(1L, "São Paulo", null, "Brasil", -23.55, -46.63, zone.id),
            current = CurrentWeather(23.7, 25.4, WeatherCondition.THUNDERSTORM, true, 80, 10.0, null, null, null),
            hourly = listOf(
                HourlyForecast(nowHour, 22.4, 80, WeatherCondition.THUNDERSTORM, 1.0, feelsLike = 24.0),
                HourlyForecast(nowHour.plusHours(1), 22.5, 60, WeatherCondition.RAIN, 1.0),
            ),
            daily = listOf(
                DailyForecast(today, WeatherCondition.THUNDERSTORM, 19.0, 24.0, 90, null, null),
                DailyForecast(today.plusDays(1), WeatherCondition.CLEAR, 18.0, 23.0, 10, null, null),
            ),
            airQuality = null,
            fetchedAt = now,
        )
        val observation = StationObservation("SBMT", "Campo de Marte", 26.0, now, 8.0)

        val result = weather.withObservation(observation)

        assertEquals(26.0, result.current.temperature, 0.0)
        assertEquals(27.7, result.current.feelsLike, 0.001)
        assertEquals(26.0, result.hourly[0].temperature, 0.0)
        assertEquals(27.6, result.hourly[0].feelsLike!!, 0.001)
        assertEquals(22.5, result.hourly[1].temperature, 0.0)
        assertEquals(26.0, result.daily[0].tempMax, 0.0)
        assertEquals(23.0, result.daily[1].tempMax, 0.0)
        assertEquals(observation, result.current.observation)
        assertSame(weather, weather.withObservation(null))
    }

    @Test
    fun `condicao medida substitui a do modelo, e sem condicao fica a do modelo`() {
        val zone = ZoneId.of("America/Sao_Paulo")
        val weather = Weather(
            city = City(1L, "São Paulo", null, "Brasil", -23.55, -46.63, zone.id),
            current = CurrentWeather(23.7, 25.4, WeatherCondition.THUNDERSTORM, true, 80, 10.0, null, null, null),
            hourly = listOf(
                HourlyForecast(
                    LocalDateTime.now(zone).truncatedTo(ChronoUnit.HOURS), 23.0, 80, WeatherCondition.THUNDERSTORM, 1.0,
                ),
            ),
            daily = emptyList(),
            airQuality = null,
            fetchedAt = now,
        )
        val cloudy = StationObservation("SBSP", "Congonhas", 24.0, now, 9.0, WeatherCondition.CLOUDY)

        val result = weather.withObservation(cloudy)

        assertEquals(WeatherCondition.CLOUDY, result.current.condition)
        assertEquals(WeatherCondition.CLOUDY, result.hourly.single().condition)
        assertEquals(
            WeatherCondition.THUNDERSTORM,
            weather.withObservation(cloudy.copy(condition = null)).current.condition,
        )
    }

    @Test
    fun `resumo da cidade recebe temperatura, condicao e ajusta minima e maxima`() {
        val snapshot = CurrentSnapshot(22.4, WeatherCondition.THUNDERSTORM, isDay = true, min = 19.0, max = 23.0)
        val observation = StationObservation("SBSP", "Congonhas", 24.0, now, 9.0, WeatherCondition.CLOUDY)

        val result = snapshot.withObservation(observation)

        assertEquals(24.0, result.temperature, 0.0)
        assertEquals(WeatherCondition.CLOUDY, result.condition)
        assertEquals(24.0, result.max!!, 0.0)
        assertEquals(19.0, result.min!!, 0.0)
        assertSame(snapshot, snapshot.withObservation(null))
    }
}
