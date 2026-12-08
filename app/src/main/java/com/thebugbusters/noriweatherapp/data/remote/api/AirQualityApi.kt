package com.thebugbusters.noriweatherapp.data.remote.api

import com.thebugbusters.noriweatherapp.data.remote.dto.AirQualityResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface AirQualityApi {
    @GET("air-quality")
    suspend fun getAirQuality(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = CURRENT_AQI_PARAMS,
    ): AirQualityResponseDto

    companion object {
        private const val CURRENT_AQI_PARAMS = "us_aqi,pm2_5"
    }
}
