package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.AirQuality
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.feature.home.AdviceCategory
import org.junit.Assert.assertEquals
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

    private fun createWeather(rainProbability: Int = 10, currentTemp: Double = 20.0): Weather {
        val now = LocalDateTime.now()
        val hourly = (0..11).map { index ->
            HourlyForecast(
                time = now.plusHours(index.toLong()),
                temperature = currentTemp,
                rainProbability = if (index >= 3) rainProbability else 10,
                condition = if (index >= 3 && rainProbability >= 50) WeatherCondition.RAIN else WeatherCondition.CLEAR,
                uvIndex = 5.0,
            )
        }
        val daily = listOf(
            DailyForecast(
                date = LocalDate.now(),
                condition = WeatherCondition.CLEAR,
                tempMin = 15.0,
                tempMax = 25.0,
                rainProbability = rainProbability,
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
        val weather = createWeather(rainProbability = 10)
        val dryWindow = BestWindow.calculate(weather)
        assertEquals("Sem chuva prevista", dryWindow.badge)
    }

    @Test
    fun testBestWindowWithRain() {
        val weather = createWeather(rainProbability = 80)
        val dryWindow = BestWindow.calculate(weather)
        assertTrue(dryWindow.badge.startsWith("Melhor até"))
    }

    @Test
    fun testTipRulesClothingAndOuting() {
        val weather = createWeather(rainProbability = 80)
        val adviceMap = TipRules.calculateAdvice(weather)

        assertTrue(adviceMap.containsKey(AdviceCategory.CLOTHING))
        assertTrue(adviceMap.containsKey(AdviceCategory.OUTING))
        assertTrue(adviceMap.containsKey(AdviceCategory.WIND_UV))
    }
}
