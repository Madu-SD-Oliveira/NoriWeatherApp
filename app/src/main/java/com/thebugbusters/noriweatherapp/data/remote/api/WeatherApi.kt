package com.thebugbusters.noriweatherapp.data.remote.api

import com.thebugbusters.noriweatherapp.data.remote.dto.WeatherForecastResponseDto
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.Json
import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApi {
    @GET("forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = CURRENT_PARAMS,
        @Query("hourly") hourly: String = HOURLY_PARAMS,
        @Query("daily") daily: String = DAILY_PARAMS,
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7,
    ): WeatherForecastResponseDto

    /**
     * Condição atual de várias cidades de uma vez: coordenadas separadas por vírgula.
     * A Open-Meteo responde um objeto para uma cidade e uma lista, na mesma ordem, para várias;
     * por isso o retorno é [JsonElement] (ver [decodeForecastList]).
     */
    @GET("forecast")
    suspend fun getCurrentForMany(
        @Query("latitude") latitudes: String,
        @Query("longitude") longitudes: String,
        @Query("current") current: String = MANY_CURRENT_PARAMS,
        @Query("hourly") hourly: String = MANY_HOURLY_PARAMS,
        @Query("daily") daily: String = MANY_DAILY_PARAMS,
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 2,
    ): JsonElement

    companion object {
        private const val MANY_CURRENT_PARAMS = "temperature_2m,is_day,weather_code"
        private const val MANY_HOURLY_PARAMS = "precipitation_probability"
        private const val MANY_DAILY_PARAMS = "temperature_2m_max,temperature_2m_min"

        private const val CURRENT_PARAMS =
            "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m,visibility"
        private const val HOURLY_PARAMS =
            "temperature_2m,apparent_temperature,relative_humidity_2m,precipitation_probability,weather_code,uv_index,surface_pressure"
        private const val DAILY_PARAMS =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset"
    }
}

/** Uma cidade vem como objeto; várias, como lista na ordem pedida. */
fun Json.decodeForecastList(element: JsonElement): List<WeatherForecastResponseDto> =
    if (element is JsonArray) {
        element.map { decodeFromJsonElement(WeatherForecastResponseDto.serializer(), it) }
    } else {
        listOf(decodeFromJsonElement(WeatherForecastResponseDto.serializer(), element))
    }
