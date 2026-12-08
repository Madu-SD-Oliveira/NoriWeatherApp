package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** Dicas do dia calculadas da previsão. Só dados: quem exibe monta os textos. */
data class DailyTips(
    val clothing: ClothingTip,
    val outing: OutingTip,
    val windUv: WindUvTip,
)

sealed interface ClothingTip {
    /** Chuva provável nas próximas horas; [startHour] é `null` quando já é na hora atual. */
    data class RainExpected(val probability: Int, val startHour: Int?) : ClothingTip

    /** A condição atual é chuva, mesmo sem chance alta nas próximas horas. */
    data object RainingNow : ClothingTip

    data class Cold(val temperature: Int) : ClothingTip

    data class Hot(val temperature: Int) : ClothingTip

    data class Mild(val temperature: Int) : ClothingTip
}

sealed interface OutingTip {
    /** Chuva agora; [dryFromHour] é quando seca, ou `null` se não secar nas próximas horas. */
    data class WaitForRainToStop(val dryFromHour: Int?) : OutingTip

    data class LeaveBefore(val rainHour: Int) : OutingTip

    data object NoRain : OutingTip
}

data class WindUvTip(val maxUvIndex: Int, val windKmh: Int) {
    val isUvHigh: Boolean get() = maxUvIndex >= HIGH_UV_INDEX

    private companion object {
        const val HIGH_UV_INDEX = 6
    }
}

object TipRules {
    private const val TIP_HOURS = 12
    private const val COLD_BELOW = 16
    private const val HOT_FROM = 26

    fun calculate(
        weather: Weather,
        now: LocalDateTime = weather.localNow(),
    ): DailyTips {
        val currentTemp = weather.current.temperature.roundToInt()
        val nextHours = weather.upcomingHours(now).take(TIP_HOURS)
        val rainIndex = nextHours.indexOfFirst { it.isRainLikely() }
        val rainItem = nextHours.getOrNull(rainIndex)
        val rainingNow = rainIndex == 0

        val clothing = when {
            rainItem != null -> ClothingTip.RainExpected(
                probability = rainItem.rainProbability,
                startHour = if (rainingNow) null else rainItem.time.hour,
            )
            weather.current.condition == WeatherCondition.RAIN ||
                weather.current.condition == WeatherCondition.THUNDERSTORM -> ClothingTip.RainingNow
            currentTemp < COLD_BELOW -> ClothingTip.Cold(currentTemp)
            currentTemp >= HOT_FROM -> ClothingTip.Hot(currentTemp)
            else -> ClothingTip.Mild(currentTemp)
        }

        val outing = when {
            rainingNow -> OutingTip.WaitForRainToStop(
                dryFromHour = nextHours.firstOrNull { !it.isRainLikely() }?.time?.hour,
            )
            rainItem != null -> OutingTip.LeaveBefore(rainItem.time.hour)
            else -> OutingTip.NoRain
        }

        val windUv = WindUvTip(
            maxUvIndex = (nextHours.maxOfOrNull { it.uvIndex } ?: 0.0).roundToInt(),
            windKmh = weather.current.windSpeed.roundToInt(),
        )

        return DailyTips(clothing, outing, windUv)
    }
}
