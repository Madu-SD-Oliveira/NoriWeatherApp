package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.Weather
import java.time.LocalDateTime

/**
 * Janela seca nas próximas horas. Só dados: quem exibe monta os textos e o desenho.
 *
 * [windowHours] é quantas horas foram analisadas (a partir da hora atual) e
 * [lastHour] a hora do dia (0–23) da última delas.
 */
sealed interface DryWindowForecast {
    /** Sem previsão horária a partir de agora. */
    data object NoData : DryWindowForecast

    data class NoRain(
        val windowHours: Int,
        val lastHour: Int,
    ) : DryWindowForecast

    /** Chuva já na hora atual. [dryFromIndex] e [dryFromHour] são `null` se não secar na janela. */
    data class RainingNow(
        val probability: Int,
        val dryFromIndex: Int?,
        val dryFromHour: Int?,
        val windowHours: Int,
        val lastHour: Int,
    ) : DryWindowForecast

    /** Seco agora; a chuva começa na posição [rainIndex] da janela, às [rainHour]. */
    data class DryUntilRain(
        val rainIndex: Int,
        val rainHour: Int,
        val probability: Int,
        val windowHours: Int,
        val lastHour: Int,
    ) : DryWindowForecast
}

object BestWindow {
    private const val WINDOW_HOURS = 12

    fun calculate(weather: Weather, now: LocalDateTime = weather.localNow()): DryWindowForecast {
        val hours = weather.upcomingHours(now).take(WINDOW_HOURS)
        if (hours.isEmpty()) return DryWindowForecast.NoData

        val lastHour = hours.last().time.hour
        val rainIndex = hours.indexOfFirst { it.isRainLikely() }
        return when {
            rainIndex < 0 -> DryWindowForecast.NoRain(hours.size, lastHour)
            rainIndex == 0 -> rainingNow(hours, lastHour)
            else -> DryWindowForecast.DryUntilRain(
                rainIndex = rainIndex,
                rainHour = hours[rainIndex].time.hour,
                probability = hours[rainIndex].rainProbability,
                windowHours = hours.size,
                lastHour = lastHour,
            )
        }
    }

    private fun rainingNow(hours: List<HourlyForecast>, lastHour: Int): DryWindowForecast {
        val dryIndex = hours.indexOfFirst { !it.isRainLikely() }.takeIf { it >= 0 }
        return DryWindowForecast.RainingNow(
            probability = hours.first().rainProbability,
            dryFromIndex = dryIndex,
            dryFromHour = dryIndex?.let { hours[it].time.hour },
            windowHours = hours.size,
            lastHour = lastHour,
        )
    }
}
