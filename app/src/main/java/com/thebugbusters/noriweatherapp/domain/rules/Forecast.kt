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
