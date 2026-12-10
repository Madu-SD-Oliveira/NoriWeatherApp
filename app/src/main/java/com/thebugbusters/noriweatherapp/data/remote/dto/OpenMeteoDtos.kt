package com.thebugbusters.noriweatherapp.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WeatherForecastResponseDto(
    val latitude: Double,
    val longitude: Double,
    /** Altitude do ponto da previsão, em metros. */
    val elevation: Double? = null,
    val timezone: String? = null,
    val current: CurrentWeatherDto? = null,
    val hourly: HourlyForecastDto? = null,
    val daily: DailyForecastDto? = null,
)

/**
 * Campos ausentes ou `null` chegam como `null`, nunca como um valor plausível inventado:
 * quem mapeia decide entre «indisponível» e falha.
 */
@Serializable
data class CurrentWeatherDto(
    val time: String? = null,
    @SerialName("temperature_2m") val temperature: Double? = null,
    @SerialName("relative_humidity_2m") val humidity: Int? = null,
    @SerialName("apparent_temperature") val feelsLike: Double? = null,
    @SerialName("is_day") val isDay: Int? = null,
    @SerialName("weather_code") val weatherCode: Int? = null,
    @SerialName("surface_pressure") val pressure: Double? = null,
    @SerialName("wind_speed_10m") val windSpeed: Double? = null,
    @SerialName("wind_direction_10m") val windDirection: Int? = null,
    @SerialName("wind_gusts_10m") val windGusts: Double? = null,
    /** Em metros. */
    val visibility: Double? = null,
)

/** A Open-Meteo pode mandar `null` dentro das séries (ex.: no fim do período previsto). */
@Serializable
data class HourlyForecastDto(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
    @SerialName("apparent_temperature") val feelsLike: List<Double?> = emptyList(),
    @SerialName("relative_humidity_2m") val humidity: List<Int?> = emptyList(),
    @SerialName("precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("uv_index") val uvIndex: List<Double?> = emptyList(),
    @SerialName("surface_pressure") val pressure: List<Double?> = emptyList(),
)

@Serializable
data class DailyForecastDto(
    val time: List<String> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max") val tempMax: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val tempMin: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max") val rainProbability: List<Int?> = emptyList(),
    val sunrise: List<String?> = emptyList(),
    val sunset: List<String?> = emptyList(),
)

@Serializable
data class AirQualityResponseDto(
    val latitude: Double,
    val longitude: Double,
    val current: AirQualityCurrentDto? = null,
)

@Serializable
data class AirQualityCurrentDto(
    @SerialName("us_aqi") val usAqi: Int = 0,
    @SerialName("pm2_5") val pm25: Double? = null,
)

@Serializable
data class GeocodingResponseDto(
    val results: List<GeocodingResultDto>? = null,
)

@Serializable
data class GeocodingResultDto(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val admin1: String? = null,
    val country: String? = null,
    val timezone: String? = null,
)
