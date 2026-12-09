package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.Weather
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ln

/** Ponto de orvalho em °C pela fórmula de Magnus. */
fun dewPoint(temperatureC: Double, humidity: Int): Double {
    val gamma = ln(humidity.coerceIn(1, 100) / 100.0) + MAGNUS_B * temperatureC / (MAGNUS_C + temperatureC)
    return MAGNUS_C * gamma / (MAGNUS_B - gamma)
}

private const val MAGNUS_B = 17.62
private const val MAGNUS_C = 243.12

enum class CompassDirection {
    NORTH, NORTHEAST, EAST, SOUTHEAST, SOUTH, SOUTHWEST, WEST, NORTHWEST;

    companion object {
        /** [degrees] é de onde o vento sopra (0 = norte, sentido horário). */
        fun fromDegrees(degrees: Int): CompassDirection =
            entries[((degrees.mod(360) + 22.5) / 45).toInt() % entries.size]
    }
}

enum class PressureTrend { RISING, RISING_SLIGHTLY, STEADY, FALLING_SLIGHTLY, FALLING }

/** Horas à frente comparadas para a tendência da pressão. */
private const val PRESSURE_TREND_HOURS = 3L
private const val PRESSURE_STEADY_HPA = 1.0
private const val PRESSURE_FAST_HPA = 3.5

/** Tendência da pressão nas próximas horas; `null` sem pressão na previsão horária. */
fun Weather.pressureTrend(now: LocalDateTime): PressureTrend? {
    val currentHour = now.truncatedTo(ChronoUnit.HOURS)
    fun pressureAt(time: LocalDateTime) = hourly.firstOrNull { it.time == time }?.pressure
    val start = pressureAt(currentHour) ?: return null
    val end = pressureAt(currentHour.plusHours(PRESSURE_TREND_HOURS)) ?: return null
    val delta = end - start
    return when {
        abs(delta) < PRESSURE_STEADY_HPA -> PressureTrend.STEADY
        delta >= PRESSURE_FAST_HPA -> PressureTrend.RISING
        delta > 0 -> PressureTrend.RISING_SLIGHTLY
        delta <= -PRESSURE_FAST_HPA -> PressureTrend.FALLING
        else -> PressureTrend.FALLING_SLIGHTLY
    }
}

enum class VisibilityLevel {
    EXCELLENT, GOOD, LIGHT_FOG, DENSE_FOG;

    companion object {
        fun fromMeters(meters: Double): VisibilityLevel = when {
            meters >= 10_000 -> EXCELLENT
            meters >= 5_000 -> GOOD
            meters >= 1_000 -> LIGHT_FOG
            else -> DENSE_FOG
        }
    }
}

/** Faixas do índice de qualidade do ar americano (US AQI), usado pela Open-Meteo. */
enum class AirQualityLevel(val maxAqi: Int) {
    GOOD(50),
    MODERATE(100),
    UNHEALTHY_FOR_SENSITIVE(150),
    UNHEALTHY(200),
    VERY_UNHEALTHY(300),
    HAZARDOUS(Int.MAX_VALUE);

    companion object {
        fun fromAqi(aqi: Int): AirQualityLevel = entries.first { aqi <= it.maxAqi }
    }
}

/** Valor a partir do qual o ar é perigoso: a barra do índice fica cheia. */
const val AQI_SCALE_MAX = 300
