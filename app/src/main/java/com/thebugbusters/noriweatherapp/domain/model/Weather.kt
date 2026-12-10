package com.thebugbusters.noriweatherapp.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Condição do tempo, mapeada a partir do `weather_code` (WMO) da Open-Meteo.
 * Temperaturas no domínio são sempre em Celsius; a conversão para °F é feita na exibição.
 */
enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    THUNDERSTORM,
    SNOW,
}

data class Weather(
    val city: City,
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
    val airQuality: AirQuality?,
    val fetchedAt: Instant,
)

/** Campos anuláveis ficam `null` quando a API não os informa: a UI os mostra como indisponíveis. */
data class CurrentWeather(
    val temperature: Double,
    val feelsLike: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val humidity: Int?,
    val windSpeed: Double,
    val windGusts: Double?,
    /**
     * Pressão ao nível do mar, em hPa (a que barômetros e boletins mostram). A da superfície
     * cai com a altitude: em São Paulo, ~930 hPa.
     */
    val pressure: Double?,
    /** Em metros. */
    val visibility: Double?,
    /** Em graus, de onde o vento sopra (0 = norte). */
    val windDirection: Int? = null,
    /**
     * Estação meteorológica cuja medição substituiu a temperatura (e a condição, quando o
     * boletim diz) prevista pelo modelo; `null` quando os valores são a previsão da Open-Meteo.
     */
    val observation: StationObservation? = null,
)

/** Temperatura medida por uma estação perto da cidade (boletim METAR de aeroporto). */
data class StationObservation(
    /** Código ICAO do aeroporto, ex.: SBGR. */
    val stationId: String,
    val stationName: String,
    val temperature: Double,
    val observedAt: Instant,
    val distanceKm: Double,
    /** Condição pelo boletim; `null` quando ele não diz o bastante (fica a do modelo). */
    val condition: WeatherCondition? = null,
)

/** Boletim de uma estação, antes de saber se serve para a cidade. */
data class StationReading(
    val stationId: String,
    val stationName: String,
    val latitude: Double,
    val longitude: Double,
    /** Em metros; `null` quando o boletim não informa. */
    val elevation: Double?,
    val temperature: Double,
    val observedAt: Instant,
    val condition: WeatherCondition? = null,
)

/**
 * [time] está no fuso da cidade (a API responde com `timezone=auto`).
 * [feelsLike] é `null` quando a API não informa a sensação térmica daquela hora.
 */
data class HourlyForecast(
    val time: LocalDateTime,
    val temperature: Double,
    val rainProbability: Int,
    val condition: WeatherCondition,
    val uvIndex: Double,
    val feelsLike: Double? = null,
    /** Pressão ao nível do mar, em hPa. */
    val pressure: Double? = null,
)

data class DailyForecast(
    val date: LocalDate,
    val condition: WeatherCondition,
    val tempMin: Double,
    val tempMax: Double,
    val rainProbability: Int,
    val sunrise: LocalDateTime?,
    val sunset: LocalDateTime?,
)

data class AirQuality(
    val usAqi: Int,
    val pm25: Double?,
)

/** Condição de agora de uma cidade, para listas com várias cidades (favoritas). Sempre em °C. */
data class CurrentSnapshot(
    val temperature: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    /** Hora local da cidade, quando a API informa. */
    val localTime: LocalDateTime? = null,
    /** Mínima e máxima de hoje. */
    val min: Double? = null,
    val max: Double? = null,
    /** Hora (0–23) em que a chuva começa nas próximas 12 horas; `null` se não houver. */
    val rainStartHour: Int? = null,
    /** Estação cuja medição substituiu a temperatura e a condição do modelo. */
    val observation: StationObservation? = null,
)
