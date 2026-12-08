package com.thebugbusters.noriweatherapp.data.remote.api

import com.thebugbusters.noriweatherapp.data.remote.dto.WeatherForecastResponseDto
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

    companion object {
        private const val CURRENT_PARAMS =
            "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,surface_pressure,wind_speed_10m,wind_gusts_10m,visibility"
        private const val HOURLY_PARAMS =
            "temperature_2m,apparent_temperature,relative_humidity_2m,precipitation_probability,weather_code,uv_index"
        private const val DAILY_PARAMS =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset"
    }
}
