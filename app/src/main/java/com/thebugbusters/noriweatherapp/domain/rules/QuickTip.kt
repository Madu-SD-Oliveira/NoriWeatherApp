package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition

/** Dica de uma linha para listas de cidades: o que esperar e o que levar. Só dados. */
sealed interface QuickTip {
    /** A condição de agora já é chuva. */
    data object RainingNow : QuickTip

    /** Chance alta de chuva na hora atual, mas a condição ainda não é chuva. */
    data object RainLikelyNow : QuickTip

    data class RainAt(val hour: Int) : QuickTip

    data object Cold : QuickTip

    data object Cool : QuickTip

    data object Pleasant : QuickTip

    data object Hot : QuickTip

    companion object {
        private const val COOL_FROM = 12
        private const val PLEASANT_FROM = 20
        private const val HOT_FROM = 26

        /**
         * Chuva (agora ou nas próximas horas) vem antes da temperatura.
         * [currentHour] é a hora local da cidade; [rainStartHour] igual a ela é chuva agora.
         */
        fun from(
            temperature: Int,
            condition: WeatherCondition,
            rainStartHour: Int?,
            currentHour: Int?,
        ): QuickTip = when {
            condition.isRain() -> RainingNow
            rainStartHour != null && rainStartHour == currentHour -> RainLikelyNow
            rainStartHour != null -> RainAt(rainStartHour)
            temperature < COOL_FROM -> Cold
            temperature < PLEASANT_FROM -> Cool
            temperature < HOT_FROM -> Pleasant
            else -> Hot
        }

        private fun WeatherCondition.isRain() =
            this == WeatherCondition.DRIZZLE || this == WeatherCondition.RAIN || this == WeatherCondition.THUNDERSTORM
    }
}
