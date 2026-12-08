package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.Weather
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Chance de chuva a partir da qual o app considera que vai chover.
 * Única fonte para a janela seca, as dicas e o aviso «Chuva às Xh» da Home.
 */
const val RAIN_LIKELY_PROBABILITY = 50

fun HourlyForecast.isRainLikely(): Boolean = rainProbability >= RAIN_LIKELY_PROBABILITY

/** Fuso da cidade; a previsão horária da Open-Meteo vem nesse fuso (`timezone=auto`). */
fun Weather.zone(): ZoneId =
    city.timezone?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()

/** Hora atual no fuso da cidade. */
fun Weather.localNow(): LocalDateTime = LocalDateTime.now(zone())

/**
 * Previsão horária a partir da hora atual. A API começa a série às 00h do dia,
 * e o cache pode ter horas antigas: tudo antes da hora corrente é descartado.
 */
fun Weather.upcomingHours(now: LocalDateTime): List<HourlyForecast> {
    val currentHour = now.truncatedTo(ChronoUnit.HOURS)
    return hourly.filterNot { it.time.isBefore(currentHour) }
}

/** Horas à frente em que os avisos de chuva procuram chuva. */
const val RAIN_ALERT_HOURS = 12

/**
 * Hora (0–23) da primeira chance de chuva provável nas próximas [RAIN_ALERT_HOURS] horas,
 * a partir da hora de [now]. [probabilities] é a série horária (hora → chance), em qualquer ordem.
 */
fun firstRainHour(probabilities: List<Pair<LocalDateTime, Int?>>, now: LocalDateTime): Int? {
    val currentHour = now.truncatedTo(ChronoUnit.HOURS)
    return probabilities
        .filterNot { (time, _) -> time.isBefore(currentHour) }
        .sortedBy { it.first }
        .take(RAIN_ALERT_HOURS)
        .firstOrNull { (_, probability) -> probability != null && probability >= RAIN_LIKELY_PROBABILITY }
        ?.first?.hour
}
