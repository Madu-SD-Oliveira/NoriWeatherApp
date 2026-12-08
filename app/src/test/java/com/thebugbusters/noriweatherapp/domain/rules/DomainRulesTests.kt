package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.AirQuality
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class DomainRulesTests {

    private val sampleCity = City(
        id = 1L,
        name = "São Paulo",
        region = "SP",
        country = "Brasil",
        latitude = -23.55,
        longitude = -46.63,
        timezone = "America/Sao_Paulo",
    )

    /** 15h20 no fuso da cidade. A série horária começa às 00h, como na Open-Meteo. */
    private val now = LocalDateTime.of(2026, 12, 4, 15, 20)
    private val midnight = now.toLocalDate().atStartOfDay()

    /** [rainAt] mapeia hora do dia → chance de chuva; as outras horas ficam em 10%. */
    private fun createWeather(
        rainAt: Map<Int, Int> = emptyMap(),
        currentTemp: Double = 20.0,
    ): Weather {
        val hourly = (0 until 48).map { index ->
            val rain = rainAt[index] ?: 10
            HourlyForecast(
                time = midnight.plusHours(index.toLong()),
                temperature = currentTemp,
                rainProbability = rain,
                condition = if (rain >= 50) WeatherCondition.RAIN else WeatherCondition.CLEAR,
                uvIndex = 5.0,
            )
        }
        val daily = listOf(
            DailyForecast(
                date = now.toLocalDate(),
                condition = WeatherCondition.CLEAR,
                tempMin = 15.0,
                tempMax = 25.0,
                rainProbability = rainAt.values.maxOrNull() ?: 10,
                sunrise = now.withHour(6),
                sunset = now.withHour(18),
            ),
        )
        return Weather(
            city = sampleCity,
            current = CurrentWeather(
                temperature = currentTemp,
                feelsLike = currentTemp - 1,
                condition = WeatherCondition.CLEAR,
                isDay = true,
                humidity = 60,
                windSpeed = 10.0,
                windGusts = 15.0,
                pressure = 1013.0,
                visibility = 10000.0,
            ),
            hourly = hourly,
            daily = daily,
            airQuality = AirQuality(usAqi = 40, pm25 = 8.0),
            fetchedAt = Instant.now(),
        )
    }

    @Test
    fun testUnitConverterCelsiusToFahrenheit() {
        val fahrenheit = UnitConverter.celsiusToFahrenheit(0.0)
        assertEquals(32.0, fahrenheit, 0.001)

        val fahrenheit20 = UnitConverter.celsiusToFahrenheit(20.0)
        assertEquals(68.0, fahrenheit20, 0.001)
    }

    @Test
    fun testUnitConverterFormatTemperature() {
        val formattedC = UnitConverter.formatTemperature(20.4, TemperatureUnit.CELSIUS)
        assertEquals("20°C", formattedC)

        val formattedF = UnitConverter.formatTemperature(20.0, TemperatureUnit.FAHRENHEIT)
        assertEquals("68°F", formattedF)
    }

    @Test
    fun testBestWindowNoRain() {
        assertEquals(
            DryWindowForecast.NoRain(windowHours = 12, lastHour = 2),
            BestWindow.calculate(createWeather(), now),
        )
    }

    @Test
    fun testBestWindowWithRain() {
        val dryWindow = BestWindow.calculate(createWeather(rainAt = mapOf(18 to 80)), now)

        assertEquals(
            DryWindowForecast.DryUntilRain(rainIndex = 3, rainHour = 18, probability = 80, windowHours = 12, lastHour = 2),
            dryWindow,
        )
    }

    @Test
    fun `janela seca ignora horas que ja passaram`() {
        // Chuva às 8h (já passou) e tarde seca: não pode dizer «Melhor até 8h».
        val weather = createWeather(rainAt = mapOf(8 to 80))

        assertTrue(BestWindow.calculate(weather, now) is DryWindowForecast.NoRain)
        assertEquals(OutingTip.NoRain, TipRules.calculate(weather, now).outing)
    }

    @Test
    fun `janela seca e dicas usam o mesmo limite de chuva`() {
        val weather = createWeather(rainAt = mapOf(16 to 45))

        assertTrue(BestWindow.calculate(weather, now) is DryWindowForecast.NoRain)
        assertEquals(OutingTip.NoRain, TipRules.calculate(weather, now).outing)
    }

    @Test
    fun `chuva agora mostra quando o tempo seca`() {
        val weather = createWeather(rainAt = mapOf(15 to 90, 16 to 70))

        val dryWindow = BestWindow.calculate(weather, now) as DryWindowForecast.RainingNow
        assertEquals(17, dryWindow.dryFromHour)
        assertEquals(2, dryWindow.dryFromIndex)
        assertEquals(90, dryWindow.probability)

        val tips = TipRules.calculate(weather, now)
        assertEquals(OutingTip.WaitForRainToStop(dryFromHour = 17), tips.outing)
        assertEquals(ClothingTip.RainExpected(probability = 90, startHour = null), tips.clothing)
    }

    @Test
    fun `chuva em toda a janela`() {
        val weather = createWeather(rainAt = (15..30).associateWith { 80 })

        val dryWindow = BestWindow.calculate(weather, now) as DryWindowForecast.RainingNow
        assertNull(dryWindow.dryFromHour)
        assertEquals(OutingTip.WaitForRainToStop(dryFromHour = null), TipRules.calculate(weather, now).outing)
    }

    @Test
    fun testTipRulesClothingAndOuting() {
        val tips = TipRules.calculate(createWeather(rainAt = mapOf(18 to 80)), now)

        assertEquals(ClothingTip.RainExpected(probability = 80, startHour = 18), tips.clothing)
        assertEquals(OutingTip.LeaveBefore(rainHour = 18), tips.outing)
        assertEquals(WindUvTip(maxUvIndex = 5, windKmh = 10), tips.windUv)
    }

    @Test
    fun `roupa segue a temperatura quando nao chove`() {
        assertEquals(ClothingTip.Cold(12), TipRules.calculate(createWeather(currentTemp = 12.0), now).clothing)
        assertEquals(ClothingTip.Hot(30), TipRules.calculate(createWeather(currentTemp = 30.0), now).clothing)
        assertEquals(ClothingTip.Mild(20), TipRules.calculate(createWeather(), now).clothing)
    }
}
