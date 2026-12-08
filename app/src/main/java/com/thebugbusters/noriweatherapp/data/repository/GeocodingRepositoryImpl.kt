package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.core.common.AppDispatchers
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.toErrorType
import com.thebugbusters.noriweatherapp.data.remote.api.GeocodingApi
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.repository.GeocodingRepository
import kotlinx.coroutines.withContext

class GeocodingRepositoryImpl(
    private val geocodingApi: GeocodingApi,
    private val dispatchers: AppDispatchers,
) : GeocodingRepository {

    override suspend fun search(query: String): DataResult<List<City>> = withContext(dispatchers.io) {
        try {
            val response = geocodingApi.searchCities(query)
            val cities = response.results?.map { dto ->
                City(
                    id = dto.id,
                    name = dto.name,
                    region = dto.admin1,
                    country = dto.country,
                    latitude = dto.latitude,
                    longitude = dto.longitude,
                    timezone = dto.timezone,
                )
            } ?: emptyList()
            DataResult.Success(cities)
        } catch (e: Exception) {
            DataResult.Failure(e.toErrorType())
        }
    }
}
