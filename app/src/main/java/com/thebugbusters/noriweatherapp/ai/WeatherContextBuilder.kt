package com.thebugbusters.noriweatherapp.ai

import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.domain.rules.localNow
import com.thebugbusters.noriweatherapp.domain.rules.upcomingHours
import com.thebugbusters.noriweatherapp.domain.rules.zone
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Monta o resumo da previsão enviado ao assistente (seção 11.2).
 * Só leva o necessário: cidade, hora local e números da previsão.
 * Nunca inclui latitude/longitude nem identificadores do aparelho.
 */
class WeatherContextBuilder {

    fun build(
        weather: Weather,
        now: LocalDateTime = weather.localNow(),
        bestWindow: String? = null,
    ): WeatherContext {
        val today = weather.daily.firstOrNull()
        val nextHours = weather.upcomingHours(now).take(CONTEXT_HOURS)
        return WeatherContext(
            cityName = weather.city.name,
            localTime = now.format(TimeFormatter),
            temperatureC = weather.current.temperature.roundToInt(),
            feelsLikeC = weather.current.feelsLike.roundToInt(),
            condition = weather.current.condition.promptLabel(),
            maxC = (today?.tempMax ?: weather.current.temperature).roundToInt(),
            minC = (today?.tempMin ?: weather.current.temperature).roundToInt(),
            rainChanceByHour = nextHours.associate { "${it.time.hour}h" to it.rainProbability },
            windKmh = weather.current.windSpeed.roundToInt(),
            uvIndex = (nextHours.maxOfOrNull { it.uvIndex } ?: 0.0).roundToInt(),
            aqi = weather.airQuality?.usAqi,
            bestWindow = bestWindow,
            temperatureSource = weather.current.observation?.let { obs ->
                val time = obs.observedAt.atZone(weather.zone()).toLocalTime().format(TimeFormatter)
                "medida às $time na estação ${obs.stationName}, a ${obs.distanceKm.roundToInt()} km"
            },
        )
    }

    private companion object {
        const val CONTEXT_HOURS = 12
        val TimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}

/** Rótulo em pt-BR usado como dado no prompt (não é texto de interface). */
private fun WeatherCondition.promptLabel(): String = when (this) {
    WeatherCondition.CLEAR -> "céu limpo"
    WeatherCondition.PARTLY_CLOUDY -> "parcialmente nublado"
    WeatherCondition.CLOUDY -> "nublado"
    WeatherCondition.FOG -> "neblina"
    WeatherCondition.DRIZZLE -> "garoa"
    WeatherCondition.RAIN -> "chuva"
    WeatherCondition.THUNDERSTORM -> "tempestade"
    WeatherCondition.SNOW -> "neve"
}
