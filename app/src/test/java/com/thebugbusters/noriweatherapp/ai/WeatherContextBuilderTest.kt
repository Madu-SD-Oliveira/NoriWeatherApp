package com.thebugbusters.noriweatherapp.ai

import com.thebugbusters.noriweatherapp.domain.model.AirQuality
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.StationObservation
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class WeatherContextBuilderTest {

    private val builder = WeatherContextBuilder()
    private val now = LocalDateTime.parse("2026-12-14T10:30")

    /** 16 horas a partir das 08h; a UV sobe até as 13h e depois cai. */
    private val hourly = (0 until 16).map { i ->
        HourlyForecast(
            time = LocalDateTime.parse("2026-12-14T08:00").plusHours(i.toLong()),
            temperature = 20.0 + i,
            rainProbability = i * 5,
            condition = WeatherCondition.CLOUDY,
            uvIndex = if (i <= 5) i * 2.0 else 1.0,
        )
    }

    private val weather = Weather(
        city = DefaultCity,
        current = CurrentWeather(
            temperature = 23.6, feelsLike = 25.4, condition = WeatherCondition.THUNDERSTORM, isDay = true,
            humidity = 70, windSpeed = 12.5, windGusts = 30.0, pressure = 1013.0, visibility = 10_000.0,
        ),
        hourly = hourly,
        daily = listOf(
            DailyForecast(LocalDate.parse("2026-12-14"), WeatherCondition.RAIN, 18.4, 28.6, 80, null, null),
        ),
        airQuality = AirQuality(usAqi = 71, pm25 = 20.0),
        fetchedAt = Instant.EPOCH,
    )

    @Test
    fun `resume a previsao com numeros arredondados`() {
        val context = builder.build(weather, now, bestWindow = "até 15h")

        assertEquals("São Paulo", context.cityName)
        assertEquals("10:30", context.localTime)
        assertEquals(24, context.temperatureC)
        assertEquals(25, context.feelsLikeC)
        assertEquals("tempestade", context.condition)
        assertEquals(29, context.maxC)
        assertEquals(18, context.minC)
        assertEquals(13, context.windKmh)
        assertEquals(71, context.aqi)
        assertEquals("até 15h", context.bestWindow)
        assertNull(context.temperatureSource)
    }

    @Test
    fun `chuva das proximas 12 horas a partir da hora atual`() {
        val context = builder.build(weather, now)

        assertEquals((10..21).map { "${it}h" }, context.rainChanceByHour.keys.toList())
        assertEquals(10, context.rainChanceByHour["10h"])
    }

    @Test
    fun `UV e o maximo das proximas horas, nao do dia todo`() {
        // Às 15h30 o pico das 13h (10) já passou: o máximo à frente é 1.
        val context = builder.build(weather, LocalDateTime.parse("2026-12-14T15:30"))

        assertEquals(1, context.uvIndex)
        assertEquals(10, builder.build(weather, now).uvIndex)
    }

    @Test
    fun `sem previsao diaria a maxima e a minima sao a temperatura atual`() {
        val context = builder.build(weather.copy(daily = emptyList(), hourly = emptyList()), now)

        assertEquals(24, context.maxC)
        assertEquals(24, context.minC)
        assertEquals(0, context.uvIndex)
        assertEquals(emptyMap<String, Int>(), context.rainChanceByHour)
    }

    @Test
    fun `temperatura medida informa a estacao e a hora local`() {
        val observed = weather.copy(
            current = weather.current.copy(
                observation = StationObservation(
                    stationId = "SBSP",
                    stationName = "Congonhas",
                    temperature = 23.6,
                    observedAt = Instant.parse("2026-12-14T13:20:00Z"),
                    distanceKm = 8.6,
                ),
            ),
        )

        val context = builder.build(observed, now)

        assertEquals("medida às 10:20 na estação Congonhas, a 9 km", context.temperatureSource)
    }

    @Test
    fun `nunca leva as coordenadas da cidade`() {
        val text = builder.build(weather, now).toString()

        assertFalse(text.contains(DefaultCity.latitude.toString()))
        assertFalse(text.contains(DefaultCity.longitude.toString()))
        assertFalse(text.contains("-23.5"))
        assertFalse(text.contains("-46.6"))
    }
}
