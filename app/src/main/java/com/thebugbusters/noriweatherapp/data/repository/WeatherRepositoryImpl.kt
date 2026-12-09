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
import com.thebugbusters.noriweatherapp.data.remote.api.MetarApi
import com.thebugbusters.noriweatherapp.data.remote.api.WeatherApi
import com.thebugbusters.noriweatherapp.data.remote.api.decodeForecastList
import com.thebugbusters.noriweatherapp.data.remote.dto.AirQualityResponseDto
import com.thebugbusters.noriweatherapp.data.remote.dto.WeatherForecastResponseDto
import com.thebugbusters.noriweatherapp.data.remote.dto.toReading
import com.thebugbusters.noriweatherapp.data.remote.mapper.mapWmoCodeToWeatherCondition
import com.thebugbusters.noriweatherapp.domain.model.AirQuality
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.StationReading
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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max

class WeatherRepositoryImpl(
    private val weatherApi: WeatherApi,
    private val airQualityApi: AirQualityApi,
    private val weatherCacheDao: WeatherCacheDao,
    private val dispatchers: AppDispatchers,
    /** `null` desliga a medição das estações (a temperatura fica a do modelo). */
    private val metarApi: MetarApi? = null,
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
            val response = withContext(dispatchers.io) {
                weatherApi.getCurrentForMany(
                    latitudes = cities.joinToString(",") { it.latitude.toString() },
                    longitudes = cities.joinToString(",") { it.longitude.toString() },
                )
            }
            val forecasts = NetworkJson.decodeForecastList(response)
            // A resposta segue a ordem das coordenadas; tamanho diferente é resposta inesperada.
            if (forecasts.size != cities.size) {
                throw SerializationException("Esperava ${cities.size} cidades e vieram ${forecasts.size}")
            }
            cities.zip(forecasts)
                .mapNotNull { (city, forecast) ->
                    // Sem temperatura ou condição, a cidade fica sem valor: melhor que 0 °C inventado.
                    val current = forecast.current ?: return@mapNotNull null
                    val temperature = current.temperature ?: return@mapNotNull null
                    val code = current.weatherCode ?: return@mapNotNull null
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

        val readingsDeferred = async(dispatchers.io) { stationReadings(city) }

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

    /**
     * Boletins das estações em volta da cidade. São opcionais: sem estação, sem internet ou com
     * resposta estranha, fica a temperatura do modelo (o cancelamento é repassado).
     */
    private suspend fun stationReadings(city: City): List<StationReading> {
        val api = metarApi ?: return emptyList()
        val latDelta = ObservedTemperature.MAX_DISTANCE_KM / KM_PER_DEGREE
        // Perto dos polos o grau de longitude encolhe; o máximo evita dividir por quase zero.
        val lonDelta = latDelta / max(abs(cos(Math.toRadians(city.latitude))), MIN_COS_LATITUDE)
        val bbox = listOf(
            (city.latitude - latDelta).coerceAtLeast(-90.0),
            city.longitude - lonDelta,
            (city.latitude + latDelta).coerceAtMost(90.0),
            city.longitude + lonDelta,
        ).joinToString(",") { String.format(Locale.US, "%.3f", it) }
        val result = runCatchingData { api.getMetars(bbox).orEmpty().mapNotNull { it.toReading() } }
        return (result as? DataResult.Success)?.data.orEmpty()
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
        private const val KM_PER_DEGREE = 111.0
        private const val MIN_COS_LATITUDE = 0.1
    }
}
