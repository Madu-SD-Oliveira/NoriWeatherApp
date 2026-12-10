package com.thebugbusters.noriweatherapp.data.local.dto

import com.thebugbusters.noriweatherapp.domain.model.AirQuality
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.StationObservation
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

@Serializable
data class WeatherCacheDto(
    val cityId: Long,
    val cityName: String,
    val cityRegion: String?,
    val cityCountry: String?,
    val cityLat: Double,
    val cityLon: Double,
    val cityTimezone: String?,
    val currentTemp: Double,
    val currentFeelsLike: Double,
    val currentCondition: String,
    val currentIsDay: Boolean,
    val currentHumidity: Int?,
    val currentWindSpeed: Double,
    val currentWindGusts: Double?,
    val currentPressure: Double?,
    val currentVisibility: Double?,
    /** Ausente em caches gravados antes da direção do vento. */
    val currentWindDirection: Int? = null,
    val hourlyList: List<HourlyForecastCacheDto>,
    val dailyList: List<DailyForecastCacheDto>,
    val airQualityAqi: Int?,
    val airQualityPm25: Double?,
    val fetchedAtEpochMillis: Long,
    /** Ausente em caches gravados antes da medição das estações. */
    val observation: StationObservationCacheDto? = null,
)

@Serializable
data class StationObservationCacheDto(
    val stationId: String,
    val stationName: String,
    val temperature: Double,
    val observedAtEpochMillis: Long,
    val distanceKm: Double,
    val condition: String? = null,
)

@Serializable
data class HourlyForecastCacheDto(
    val timeIso: String,
    val temperature: Double,
    val rainProbability: Int,
    val condition: String,
    val uvIndex: Double,
    /** Ausente em caches gravados antes da sensação por hora. */
    val feelsLike: Double? = null,
    /** Ausente em caches gravados antes da pressão por hora. */
    val pressure: Double? = null,
)

@Serializable
data class DailyForecastCacheDto(
    val dateIso: String,
    val condition: String,
    val tempMin: Double,
    val tempMax: Double,
    val rainProbability: Int,
    val sunriseIso: String?,
    val sunsetIso: String?,
)

fun Weather.toCacheDto(): WeatherCacheDto = WeatherCacheDto(
    cityId = city.id,
    cityName = city.name,
    cityRegion = city.region,
    cityCountry = city.country,
    cityLat = city.latitude,
    cityLon = city.longitude,
    cityTimezone = city.timezone,
    currentTemp = current.temperature,
    currentFeelsLike = current.feelsLike,
    currentCondition = current.condition.name,
    currentIsDay = current.isDay,
    currentHumidity = current.humidity,
    currentWindSpeed = current.windSpeed,
    currentWindGusts = current.windGusts,
    currentPressure = current.pressure,
    currentVisibility = current.visibility,
    currentWindDirection = current.windDirection,
    hourlyList = hourly.map {
        HourlyForecastCacheDto(
            timeIso = it.time.toString(),
            temperature = it.temperature,
            rainProbability = it.rainProbability,
            condition = it.condition.name,
            uvIndex = it.uvIndex,
            feelsLike = it.feelsLike,
            pressure = it.pressure,
        )
    },
    dailyList = daily.map {
        DailyForecastCacheDto(
            dateIso = it.date.toString(),
            condition = it.condition.name,
            tempMin = it.tempMin,
            tempMax = it.tempMax,
            rainProbability = it.rainProbability,
            sunriseIso = it.sunrise?.toString(),
            sunsetIso = it.sunset?.toString(),
        )
    },
    airQualityAqi = airQuality?.usAqi,
    airQualityPm25 = airQuality?.pm25,
    fetchedAtEpochMillis = fetchedAt.toEpochMilli(),
    observation = current.observation?.let {
        StationObservationCacheDto(
            stationId = it.stationId,
            stationName = it.stationName,
            temperature = it.temperature,
            observedAtEpochMillis = it.observedAt.toEpochMilli(),
            distanceKm = it.distanceKm,
            condition = it.condition?.name,
        )
    },
)

fun WeatherCacheDto.toDomainWeather(): Weather = Weather(
    city = City(
        id = cityId,
        name = cityName,
        region = cityRegion,
        country = cityCountry,
        latitude = cityLat,
        longitude = cityLon,
        timezone = cityTimezone ?: "America/Sao_Paulo",
    ),
    current = CurrentWeather(
        temperature = currentTemp,
        feelsLike = currentFeelsLike,
        condition = runCatching { WeatherCondition.valueOf(currentCondition) }.getOrDefault(WeatherCondition.CLEAR),
        isDay = currentIsDay,
        humidity = currentHumidity,
        windSpeed = currentWindSpeed,
        windGusts = currentWindGusts,
        pressure = currentPressure,
        visibility = currentVisibility,
        windDirection = currentWindDirection,
        observation = observation?.let {
            StationObservation(
                stationId = it.stationId,
                stationName = it.stationName,
                temperature = it.temperature,
                observedAt = Instant.ofEpochMilli(it.observedAtEpochMillis),
                distanceKm = it.distanceKm,
                condition = it.condition?.let { name -> runCatching { WeatherCondition.valueOf(name) }.getOrNull() },
            )
        },
    ),
    hourly = hourlyList.map {
        HourlyForecast(
            time = LocalDateTime.parse(it.timeIso),
            temperature = it.temperature,
            rainProbability = it.rainProbability,
            condition = runCatching { WeatherCondition.valueOf(it.condition) }.getOrDefault(WeatherCondition.CLEAR),
            uvIndex = it.uvIndex,
            feelsLike = it.feelsLike,
            pressure = it.pressure,
        )
    },
    daily = dailyList.map {
        DailyForecast(
            date = LocalDate.parse(it.dateIso),
            condition = runCatching { WeatherCondition.valueOf(it.condition) }.getOrDefault(WeatherCondition.CLEAR),
            tempMin = it.tempMin,
            tempMax = it.tempMax,
            rainProbability = it.rainProbability,
            sunrise = it.sunriseIso?.let { s -> LocalDateTime.parse(s) },
            sunset = it.sunsetIso?.let { s -> LocalDateTime.parse(s) },
        )
    },
    airQuality = if (airQualityAqi != null) AirQuality(usAqi = airQualityAqi, pm25 = airQualityPm25) else null,
    fetchedAt = Instant.ofEpochMilli(fetchedAtEpochMillis),
)

