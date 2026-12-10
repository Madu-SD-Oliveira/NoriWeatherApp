package com.thebugbusters.noriweatherapp.data.repository

import com.thebugbusters.noriweatherapp.core.common.AppDispatchers
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.runCatchingData
import com.thebugbusters.noriweatherapp.core.network.NetworkJson
import com.thebugbusters.noriweatherapp.data.local.dao.WeatherCacheDao
import com.thebugbusters.noriweatherapp.data.local.dto.WeatherCacheDto
import com.thebugbusters.noriweatherapp.data.local.dto.toCacheDto
import com.thebugbusters.noriweatherapp.data.local.dto.toDomainWeather
import com.thebugbusters.noriweatherapp.data.local.entity.WeatherCacheEntity
import com.thebugbusters.noriweatherapp.data.remote.api.AirQualityApi
import com.thebugbusters.noriweatherapp.data.remote.api.WeatherApi
import com.thebugbusters.noriweatherapp.data.remote.api.decodeForecastList
import com.thebugbusters.noriweatherapp.data.remote.dto.AirQualityResponseDto
import com.thebugbusters.noriweatherapp.data.remote.dto.WeatherForecastResponseDto
import com.thebugbusters.noriweatherapp.data.remote.mapper.mapWmoCodeToWeatherCondition
import com.thebugbusters.noriweatherapp.domain.model.AirQuality
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import com.thebugbusters.noriweatherapp.domain.rules.ObservedTemperature
import com.thebugbusters.noriweatherapp.domain.rules.firstRainHour
import com.thebugbusters.noriweatherapp.domain.rules.withObservation
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class WeatherRepositoryImpl(
    private val weatherApi: WeatherApi,
    private val airQualityApi: AirQualityApi,
    private val weatherCacheDao: WeatherCacheDao,
    private val dispatchers: AppDispatchers,
    /** `null` desliga a medição das estações (temperatura e condição ficam as do modelo). */
    private val stations: StationReadingsSource? = null,
) : WeatherRepository {

    /**
     * Emite o cache (se houver) e depois o resultado da rede.
     * Se a rede falhar com cache já exibido, reemite o cache com `refreshFailed = true`
     * para a tela avisar que a atualização não aconteceu.
     */
    override fun observeWeather(city: City): Flow<DataResult<Weather>> = flow {
        val cityKey = city.id.toString()

        // 1. Cache offline. Só o parse fica dentro do try: `emit` nunca é envolvido,
        // para não engolir exceções nem o cancelamento de quem coleta.
        val cached = weatherCacheDao.get(cityKey)?.let { entity ->
            val weather = runCatchingData {
                val weather = NetworkJson.decodeFromString<WeatherCacheDto>(entity.payloadJson).toDomainWeather()
                // O fuso salvo veio da API; a cidade pedida pode não ter um.
                weather.copy(city = city.copy(timezone = city.timezone ?: weather.city.timezone))
            }
            (weather as? DataResult.Success)?.data?.let { it to entity.fetchedAt }
        }
        if (cached != null) {
            val isStale = System.currentTimeMillis() - cached.second > CACHE_STALE_THRESHOLD_MS
            emit(DataResult.Success(cached.first, isStale = isStale))
        }

        // 2. Dados atualizados da rede.
        val fresh = runCatchingData {
            fetchFreshWeather(city).also { weather ->
                weatherCacheDao.upsert(
                    WeatherCacheEntity(
                        cityKey = cityKey,
                        payloadJson = NetworkJson.encodeToString(weather.toCacheDto()),
                        fetchedAt = weather.fetchedAt.toEpochMilli(),
                    ),
                )
            }
        }
        when {
            fresh is DataResult.Success -> emit(fresh)
            cached != null -> emit(DataResult.Success(cached.first, isStale = true, refreshFailed = true))
            else -> emit(fresh)
        }
    }.flowOn(dispatchers.io)

    override suspend fun currentConditions(cities: List<City>): DataResult<Map<Long, CurrentSnapshot>> {
        if (cities.isEmpty()) return DataResult.Success(emptyMap())
        return runCatchingData {
            val (response, readings) = withContext(dispatchers.io) {
                coroutineScope {
                    val readings = async {
                        stations?.nearAll(cities.map { it.latitude to it.longitude })
                    }
                    val response = weatherApi.getCurrentForMany(
                        latitudes = cities.joinToString(",") { it.latitude.toString() },
                        longitudes = cities.joinToString(",") { it.longitude.toString() },
                    )
                    response to readings.await()
                }
            }
            val now = Instant.now()
            val forecasts = NetworkJson.decodeForecastList(response)
            // A resposta segue a ordem das coordenadas; tamanho diferente é resposta inesperada.
            if (forecasts.size != cities.size) {
                throw SerializationException("Esperava ${cities.size} cidades e vieram ${forecasts.size}")
            }
            cities.zip(forecasts)
                .mapIndexedNotNull { index, (city, forecast) ->
                    // Sem temperatura ou condição, a cidade fica sem valor: melhor que 0 °C inventado.
                    val current = forecast.current ?: return@mapIndexedNotNull null
                    val temperature = current.temperature ?: return@mapIndexedNotNull null
                    val code = current.weatherCode ?: return@mapIndexedNotNull null
                    val localTime = current.time?.let(::parseDateTime)
                    val daily = forecast.daily
                    val todayIndex = localTime?.toLocalDate()?.toString()
                        ?.let { today -> daily?.time?.indexOf(today) }
                        ?.takeIf { it >= 0 } ?: 0
                    val hourly = forecast.hourly
                    city.id to CurrentSnapshot(
                        temperature = temperature,
                        condition = mapWmoCodeToWeatherCondition(code),
                        isDay = current.isDay != 0,
                        localTime = localTime,
                        min = daily?.tempMin?.getOrNull(todayIndex),
                        max = daily?.tempMax?.getOrNull(todayIndex),
                        rainStartHour = if (localTime == null || hourly == null) {
                            null
                        } else {
                            firstRainHour(
                                hourly.time.mapIndexedNotNull { i, time ->
                                    parseDateTime(time)?.let { it to hourly.precipitationProbability.getOrNull(i) }
                                },
                                localTime,
                            )
                        },
                    ).withObservation(
                        ObservedTemperature.pick(
                            readings = readings?.getOrNull(index).orEmpty(),
                            latitude = city.latitude,
                            longitude = city.longitude,
                            elevation = forecast.elevation,
                            now = now,
                        ),
                    )
                }
                .toMap()
        }
    }

    private suspend fun fetchFreshWeather(city: City): Weather = coroutineScope {
        val forecastDeferred = async(dispatchers.io) {
            weatherApi.getForecast(city.latitude, city.longitude)
        }
        val airQualityDeferred = async(dispatchers.io) {
            // Qualidade do ar é opcional: falha vira null, mas cancelamento é repassado.
            (runCatchingData { airQualityApi.getAirQuality(city.latitude, city.longitude) }
                as? DataResult.Success)?.data
        }

        val readingsDeferred = async(dispatchers.io) {
            stations?.near(city.latitude, city.longitude).orEmpty()
        }

        val forecast = forecastDeferred.await()
        val weather = mapToDomainWeather(city, forecast, airQualityDeferred.await())
        val observation = ObservedTemperature.pick(
            readings = readingsDeferred.await(),
            latitude = city.latitude,
            longitude = city.longitude,
            elevation = forecast.elevation,
            now = weather.fetchedAt,
        )
        weather.withObservation(observation)
    }

    private fun mapToDomainWeather(
        city: City,
        forecast: WeatherForecastResponseDto,
        airQualityDto: AirQualityResponseDto?,
    ): Weather {
        val now = Instant.now()
        val currentDto = forecast.current ?: missingField("current")

        // O que a Home mostra ou usa nas regras é obrigatório; o resto fica indisponível (null).
        val current = CurrentWeather(
            temperature = currentDto.temperature ?: missingField("temperature_2m"),
            feelsLike = currentDto.feelsLike ?: missingField("apparent_temperature"),
            condition = mapWmoCodeToWeatherCondition(currentDto.weatherCode ?: missingField("weather_code")),
            isDay = (currentDto.isDay ?: missingField("is_day")) == 1,
            humidity = currentDto.humidity,
            windSpeed = currentDto.windSpeed ?: missingField("wind_speed_10m"),
            windGusts = currentDto.windGusts,
            pressure = currentDto.pressure,
            visibility = currentDto.visibility,
            windDirection = currentDto.windDirection,
        )

        // Horas e dias incompletos (null em algum campo) são descartados, não preenchidos.
        val hourlyList = forecast.hourly?.let { h ->
            h.time.indices.mapNotNull { i ->
                HourlyForecast(
                    time = parseDateTime(h.time[i]) ?: return@mapNotNull null,
                    temperature = h.temperature.getOrNull(i) ?: return@mapNotNull null,
                    rainProbability = h.precipitationProbability.getOrNull(i) ?: return@mapNotNull null,
                    condition = mapWmoCodeToWeatherCondition(h.weatherCode.getOrNull(i) ?: return@mapNotNull null),
                    uvIndex = h.uvIndex.getOrNull(i) ?: return@mapNotNull null,
                    feelsLike = h.feelsLike.getOrNull(i),
                    pressure = h.pressure.getOrNull(i),
                )
            }
        }.orEmpty()

        val dailyList = forecast.daily?.let { d ->
            d.time.indices.mapNotNull { i ->
                DailyForecast(
                    date = runCatching { LocalDate.parse(d.time[i]) }.getOrNull() ?: return@mapNotNull null,
                    condition = mapWmoCodeToWeatherCondition(d.weatherCode.getOrNull(i) ?: return@mapNotNull null),
                    tempMin = d.tempMin.getOrNull(i) ?: return@mapNotNull null,
                    tempMax = d.tempMax.getOrNull(i) ?: return@mapNotNull null,
                    rainProbability = d.rainProbability.getOrNull(i) ?: return@mapNotNull null,
                    sunrise = d.sunrise.getOrNull(i)?.let(::parseDateTime),
                    sunset = d.sunset.getOrNull(i)?.let(::parseDateTime),
                )
            }
        }.orEmpty()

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

    private fun parseDateTime(value: String): LocalDateTime? =
        runCatching { LocalDateTime.parse(value) }.getOrNull()

    /** Resposta sem um campo essencial: vira [DataResult.Failure] em vez de um número falso na tela. */
    private fun missingField(name: String): Nothing =
        throw SerializationException("Campo ausente na resposta da Open-Meteo: $name")

    private companion object {
        private const val CACHE_STALE_THRESHOLD_MS = 30 * 60 * 1000L // 30 minutos
    }
}
