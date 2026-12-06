package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import kotlin.math.roundToInt

object UnitConverter {

    fun celsiusToFahrenheit(celsius: Double): Double = celsius * 9.0 / 5.0 + 32.0

    fun fahrenheitToCelsius(fahrenheit: Double): Double = (fahrenheit - 32.0) * 5.0 / 9.0

    fun kmhToMph(kmh: Double): Double = kmh * 0.621371

    fun formatTemperature(celsius: Double, unit: TemperatureUnit): String {
        val value = when (unit) {
            TemperatureUnit.CELSIUS -> celsius.roundToInt()
            TemperatureUnit.FAHRENHEIT -> celsiusToFahrenheit(celsius).roundToInt()
        }
        val symbol = if (unit == TemperatureUnit.CELSIUS) "°C" else "°F"
        return "$value$symbol"
    }
}
