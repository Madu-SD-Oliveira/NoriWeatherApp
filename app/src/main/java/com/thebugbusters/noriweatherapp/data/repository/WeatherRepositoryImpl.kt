package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.core.common.AppDispatchers
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.toErrorType
import com.thebugbusters.noriweatherapp.core.network.NetworkJson
import com.thebugbusters.noriweatherapp.data.local.dao.WeatherCacheDao
import com.thebugbusters.noriweatherapp.data.local.dto.WeatherCacheDto
import com.thebugbusters.noriweatherapp.data.local.dto.toCacheDto
import com.thebugbusters.noriweatherapp.data.local.dto.toDomainWeather
import com.thebugbusters.noriweatherapp.data.local.entity.WeatherCacheEntity
import com.thebugbusters.noriweatherapp.data.remote.api.AirQualityApi
import com.thebugbusters.noriweatherapp.data.remote.api.WeatherApi
import com.thebugbusters.noriweatherapp.data.remote.dto.WeatherForecastResponseDto
import com.thebugbusters.noriweatherapp.data.remote.mapper.mapWmoCodeToWeatherCondition
import com.thebugbusters.noriweatherapp.domain.model.AirQuality
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.encodeToString
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class WeatherRepositoryImpl(
    private val weatherApi: WeatherApi,
    private val airQualityApi: AirQualityApi,
    private val weatherCacheDao: WeatherCacheDao,
    private val dispatchers: AppDispatchers,
) : WeatherRepository {

    override fun observeWeather(city: City): Flow<DataResult<Weather>> = flow {
        val cityKey = city.id.toString()
        var hasEmittedCache = false

        // 1. Ler e emitir cache offline se disponível
        val cachedEntity = weatherCacheDao.get(cityKey)
        if (cachedEntity != null) {
            val cacheAgeMs = System.currentTimeMillis() - cachedEntity.fetchedAt
            val isStale = cacheAgeMs > CACHE_STALE_THRESHOLD_MS
            runCatching {
                val dto = NetworkJson.decodeFromString<WeatherCacheDto>(cachedEntity.payloadJson)
                val domainWeather = dto.toDomainWeather().copy(city = city)
                emit(DataResult.Success(domainWeather, isStale = isStale))
                hasEmittedCache = true
            }
        }

        // 2. Tentar buscar dados atualizados da rede
        try {
            val freshWeather = fetchFreshWeather(city)
            val json = NetworkJson.encodeToString(freshWeather.toCacheDto())
            weatherCacheDao.upsert(
                WeatherCacheEntity(
                    cityKey = cityKey,
                    payloadJson = json,
                    fetchedAt = freshWeather.fetchedAt.toEpochMilli(),
                ),
            )
            emit(DataResult.Success(freshWeather, isStale = false))
        } catch (e: Exception) {
            if (!hasEmittedCache) {
                emit(DataResult.Failure(e.toErrorType()))
            }
        }
    }.flowOn(dispatchers.io)

    override suspend fun currentTemperatures(cities: List<City>): DataResult<Map<Long, Double>> =
        coroutineScope {
            try {
                val results = cities.map { city ->
                    async(dispatchers.io) {
                        val forecast = weatherApi.getForecast(city.latitude, city.longitude)
                        city.id to (forecast.current?.temperature ?: 0.0)
                    }
                }.map { it.await() }.toMap()
                DataResult.Success(results)
            } catch (e: Exception) {
                DataResult.Failure(e.toErrorType())
            }
        }


    private suspend fun fetchFreshWeather(city: City): Weather = coroutineScope {
        val forecastDeferred = async(dispatchers.io) {
            weatherApi.getForecast(city.latitude, city.longitude)
        }
        val airQualityDeferred = async(dispatchers.io) {
            runCatching { airQualityApi.getAirQuality(city.latitude, city.longitude) }.getOrNull()
        }

        val forecastDto = forecastDeferred.await()
        val airQualityDto = airQualityDeferred.await()

        mapToDomainWeather(city, forecastDto, airQualityDto)
    }

    private fun mapToDomainWeather(
        city: City,
        forecast: WeatherForecastResponseDto,
        airQualityDto: com.thebugbusters.noriweatherapp.data.remote.dto.AirQualityResponseDto?,
    ): Weather {
        val now = Instant.now()
        val currentDto = forecast.current

        val current = CurrentWeather(
            temperature = currentDto?.temperature ?: 0.0,
            feelsLike = currentDto?.feelsLike ?: (currentDto?.temperature ?: 0.0),
            condition = mapWmoCodeToWeatherCondition(currentDto?.weatherCode ?: 0),
            isDay = (currentDto?.isDay ?: 1) == 1,
            humidity = currentDto?.humidity ?: 0,
            windSpeed = currentDto?.windSpeed ?: 0.0,
            windGusts = currentDto?.windGusts ?: 0.0,
            pressure = currentDto?.pressure ?: 1013.0,
            visibility = 10_000.0,
        )

        val hourlyList = mutableListOf<HourlyForecast>()
        forecast.hourly?.let { h ->
            val size = h.time.size
            for (i in 0 until size) {
                val timeStr = h.time[i]
                val time = runCatching { LocalDateTime.parse(timeStr) }.getOrNull() ?: continue
                hourlyList.add(
                    HourlyForecast(
                        time = time,
                        temperature = h.temperature.getOrElse(i) { 0.0 },
                        rainProbability = h.precipitationProbability.getOrElse(i) { 0 },
                        condition = mapWmoCodeToWeatherCondition(h.weatherCode.getOrElse(i) { 0 }),
                        uvIndex = h.uvIndex.getOrElse(i) { 0.0 },
                    ),
                )
            }
        }

        val dailyList = mutableListOf<DailyForecast>()
        forecast.daily?.let { d ->
            val size = d.time.size
            for (i in 0 until size) {
                val dateStr = d.time[i]
                val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: continue
                val sunrise = d.sunrise.getOrNull(i)?.let { s -> runCatching { LocalDateTime.parse(s) }.getOrNull() }
                val sunset = d.sunset.getOrNull(i)?.let { s -> runCatching { LocalDateTime.parse(s) }.getOrNull() }

                dailyList.add(
                    DailyForecast(
                        date = date,
                        condition = mapWmoCodeToWeatherCondition(d.weatherCode.getOrElse(i) { 0 }),
                        tempMin = d.tempMin.getOrElse(i) { 0.0 },
                        tempMax = d.tempMax.getOrElse(i) { 0.0 },
                        rainProbability = d.rainProbability.getOrElse(i) { 0 },
                        sunrise = sunrise,
                        sunset = sunset,
                    ),
                )
            }
        }

        val airQuality = airQualityDto?.current?.let { aq ->
            AirQuality(usAqi = aq.usAqi, pm25 = aq.pm25)
        }

        return Weather(
            city = city.copy(timezone = forecast.timezone ?: city.timezone),
            current = current,
            hourly = hourlyList,
            daily = dailyList,
            airQuality = airQuality,
            fetchedAt = now,
        )
    }

    private companion object {
        private const val CACHE_STALE_THRESHOLD_MS = 30 * 60 * 1000L // 30 minutos
    }
}
