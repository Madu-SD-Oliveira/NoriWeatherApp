package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.StationObservation
import com.thebugbusters.noriweatherapp.domain.model.StationReading
import com.thebugbusters.noriweatherapp.domain.model.Weather
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Temperatura de "agora" medida por uma estação, no lugar da previsão do modelo.
 *
 * A temperatura atual da Open-Meteo é calculada por modelo, não medida: num dia de
 * tempestade ela pode errar vários graus para mais ou para menos. Quando há uma estação perto e
 * com medição recente, o app mostra o que ela mediu.
 */
object ObservedTemperature {
    /** Mais longe que isso, a estação pode estar sob outro tempo (tempestades são locais). */
    const val MAX_DISTANCE_KM = 25.0

    /** Os boletins METAR saem de hora em hora; 90 min garante um sem usar dado velho. */
    val MaxAge: Duration = Duration.ofMinutes(90)

    /** Cada 100 m de altitude mudam a temperatura em cerca de 0,65 °C. */
    const val MAX_ELEVATION_DIFF_M = 300.0

    /**
     * Quanto a idade do boletim pesa contra a distância: cada 10 min contam como 1 km a mais.
     * Num dia de tempestade, uma medição de 1 hora atrás, mesmo de perto, pode já não valer.
     */
    const val KM_PER_MINUTE_OLD = 0.1

    /** Relógios de estação e aparelho não batem ao segundo: tolera boletim "do futuro". */
    private val ClockSkew: Duration = Duration.ofMinutes(10)

    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * Entre as estações a até [MAX_DISTANCE_KM], com boletim de até [MaxAge] e altitude parecida
     * com a da cidade, escolhe a de menor distância somada à idade do boletim
     * ([KM_PER_MINUTE_OLD]). De cada estação vale o boletim mais novo.
     */
    fun pick(
        readings: List<StationReading>,
        latitude: Double,
        longitude: Double,
        elevation: Double?,
        now: Instant,
    ): StationObservation? =
        readings
            .filter { reading ->
                val age = Duration.between(reading.observedAt, now)
                age <= MaxAge && age >= ClockSkew.negated()
            }
            .filter { reading ->
                elevation == null || reading.elevation == null ||
                    abs(reading.elevation - elevation) <= MAX_ELEVATION_DIFF_M
            }
            .groupBy { it.stationId }
            .map { (_, sameStation) -> sameStation.maxBy { it.observedAt } }
            .map { it to distanceKm(latitude, longitude, it.latitude, it.longitude) }
            .filter { (_, distance) -> distance <= MAX_DISTANCE_KM }
            .minByOrNull { (reading, distance) ->
                val minutesOld = Duration.between(reading.observedAt, now).toMinutes().coerceAtLeast(0)
                distance + minutesOld * KM_PER_MINUTE_OLD
            }
            ?.let { (reading, distance) ->
                StationObservation(
                    stationId = reading.stationId,
                    stationName = reading.stationName,
                    temperature = reading.temperature,
                    observedAt = reading.observedAt,
                    distanceKm = distance,
                    condition = reading.condition,
                )
            }

    /** Distância em linha reta (fórmula de haversine). */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a))
    }
}

/**
 * Troca a temperatura e a condição atuais pelas medidas em [observation]. A sensação térmica
 * acompanha a diferença; a hora atual da previsão horária (o "Agora" da lista) passa a mostrar o
 * medido; e a máxima e a mínima de hoje se ajustam para não ficarem abaixo ou acima do medido.
 */
fun Weather.withObservation(observation: StationObservation?): Weather {
    if (observation == null) return this
    val delta = observation.temperature - current.temperature
    val now = localNow()
    val today = now.toLocalDate()
    val currentHour = now.truncatedTo(ChronoUnit.HOURS)
    return copy(
        current = current.copy(
            temperature = observation.temperature,
            feelsLike = current.feelsLike + delta,
            condition = observation.condition ?: current.condition,
            observation = observation,
        ),
        hourly = hourly.map { hour ->
            if (hour.time != currentHour) {
                hour
            } else {
                hour.copy(
                    temperature = observation.temperature,
                    condition = observation.condition ?: hour.condition,
                    feelsLike = hour.feelsLike?.plus(observation.temperature - hour.temperature),
                )
            }
        },
        daily = daily.map { day ->
            if (day.date != today) {
                day
            } else {
                day.copy(
                    tempMax = max(day.tempMax, observation.temperature),
                    tempMin = min(day.tempMin, observation.temperature),
                )
            }
        },
    )
}

/** O mesmo que [Weather.withObservation], para o resumo de uma cidade (Busca e Favoritas). */
fun CurrentSnapshot.withObservation(observation: StationObservation?): CurrentSnapshot {
    if (observation == null) return this
    return copy(
        temperature = observation.temperature,
        condition = observation.condition ?: condition,
        min = min?.let { min(it, observation.temperature) },
        max = max?.let { max(it, observation.temperature) },
        observation = observation,
    )
}
