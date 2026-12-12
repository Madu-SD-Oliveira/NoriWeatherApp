package com.thebugbusters.noriweatherapp.data.fake

import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.AirQuality
import com.thebugbusters.noriweatherapp.domain.model.AppTheme
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.DailyForecast
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.model.TextSize
import com.thebugbusters.noriweatherapp.domain.model.UserPreferences
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.domain.repository.ApiKeyRepository
import com.thebugbusters.noriweatherapp.domain.repository.ChatHistoryRepository
import com.thebugbusters.noriweatherapp.domain.repository.FavoritesRepository
import com.thebugbusters.noriweatherapp.domain.repository.GeocodingRepository
import com.thebugbusters.noriweatherapp.domain.repository.LocationRepository
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/*
 * Repositórios fake da fase 1: dados determinísticos, sem rede, com um pequeno atraso
 * para os estados de carregamento aparecerem. Saem do módulo Koin quando as
 * implementações reais chegarem (fases 2 e 3).
 */

private const val FAKE_LATENCY_MS = 600L

object FakeCities {
    val SaoPaulo = DefaultCity

    val all = listOf(
        SaoPaulo,
        City(3451190, "Rio de Janeiro", "Rio de Janeiro", "Brasil", -22.90642, -43.18223, "America/Sao_Paulo"),
        City(3470127, "Belo Horizonte", "Minas Gerais", "Brasil", -19.92083, -43.93778, "America/Sao_Paulo"),
        City(3469058, "Brasília", "Distrito Federal", "Brasil", -15.77972, -47.92972, "America/Sao_Paulo"),
        City(3464975, "Curitiba", "Paraná", "Brasil", -25.42778, -49.27306, "America/Sao_Paulo"),
        City(3452925, "Porto Alegre", "Rio Grande do Sul", "Brasil", -30.03306, -51.23, "America/Sao_Paulo"),
        City(3463237, "Florianópolis", "Santa Catarina", "Brasil", -27.59667, -48.54917, "America/Sao_Paulo"),
        City(3450554, "Salvador", "Bahia", "Brasil", -12.97111, -38.51083, "America/Bahia"),
        City(3390760, "Recife", "Pernambuco", "Brasil", -8.05389, -34.88111, "America/Recife"),
        City(3399415, "Fortaleza", "Ceará", "Brasil", -3.71722, -38.54306, "America/Fortaleza"),
        City(3663517, "Manaus", "Amazonas", "Brasil", -3.10194, -60.025, "America/Manaus"),
    )
}

class FakeWeatherRepository : WeatherRepository {

    override fun observeWeather(city: City): Flow<DataResult<Weather>> = flow {
        delay(FAKE_LATENCY_MS)
        emit(DataResult.Success(fakeWeather(city)))
    }

    override suspend fun currentConditions(cities: List<City>): DataResult<Map<Long, CurrentSnapshot>> {
        delay(FAKE_LATENCY_MS)
        return DataResult.Success(
            cities.associate { city ->
                val current = fakeWeather(city).current
                city.id to CurrentSnapshot(current.temperature, current.condition, current.isDay)
            },
        )
    }

    private fun fakeWeather(city: City): Weather {
        // Variação estável por cidade, para cidades diferentes não mostrarem o mesmo número.
        val offset = (abs(city.id) % 9).toInt() - 3
        val now = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS)
        val baseHourly = listOf(18, 19, 18, 17, 16, 16, 15, 15, 14, 14, 13, 13, 13, 14, 15, 17, 19, 20, 21, 22, 22, 21, 20, 19)
        val hourly = baseHourly.mapIndexed { index, temp ->
            val rain = if (index in 3..5) 80 - (index - 3) * 5 else 10
            HourlyForecast(
                time = now.plusHours(index.toLong()),
                temperature = (temp + offset).toDouble(),
                rainProbability = rain,
                condition = if (rain >= 50) WeatherCondition.RAIN else WeatherCondition.CLOUDY,
                uvIndex = if (now.plusHours(index.toLong()).hour in 10..15) 5.0 else 1.0,
                feelsLike = (temp + offset - 1).toDouble(),
            )
        }
        val today = LocalDate.now()
        val daily = listOf(
            Triple(WeatherCondition.RAIN, 16 to 22, 80),
            Triple(WeatherCondition.PARTLY_CLOUDY, 15 to 25, 15),
            Triple(WeatherCondition.CLEAR, 17 to 28, 0),
            Triple(WeatherCondition.CLEAR, 18 to 29, 0),
            Triple(WeatherCondition.RAIN, 17 to 23, 70),
            Triple(WeatherCondition.CLOUDY, 15 to 22, 25),
            Triple(WeatherCondition.PARTLY_CLOUDY, 16 to 24, 10),
        ).mapIndexed { index, (condition, range, rain) ->
            val date = today.plusDays(index.toLong())
            DailyForecast(
                date = date,
                condition = condition,
                tempMin = (range.first + offset).toDouble(),
                tempMax = (range.second + offset).toDouble(),
                rainProbability = rain,
                sunrise = date.atTime(5, 40),
                sunset = date.atTime(18, 55),
            )
        }
        return Weather(
            city = city,
            current = CurrentWeather(
                temperature = (18 + offset).toDouble(),
                feelsLike = (17 + offset).toDouble(),
                condition = WeatherCondition.CLOUDY,
                isDay = now.hour in 6..18,
                humidity = 72,
                windSpeed = 12.0,
                windGusts = 24.0,
                pressure = 1016.0,
                visibility = 10_000.0,
                windDirection = 135,
            ),
            hourly = hourly,
            daily = daily,
            airQuality = AirQuality(usAqi = 42, pm25 = 9.5),
            fetchedAt = Instant.now(),
        )
    }
}

class FakeGeocodingRepository : GeocodingRepository {
    override suspend fun search(query: String): DataResult<List<City>> {
        delay(FAKE_LATENCY_MS / 2)
        val normalized = query.normalizeForSearch()
        return DataResult.Success(FakeCities.all.filter { it.name.normalizeForSearch().contains(normalized) })
    }

    private fun String.normalizeForSearch(): String =
        Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
}

/** Favoritas em memória. A versão com Room entra na fase 3 (o DAO já existe). */
class FakeFavoritesRepository(
    initial: List<City> = listOf(FakeCities.SaoPaulo),
) : FavoritesRepository {
    private val favorites = MutableStateFlow(initial)

    override fun observeFavorites(): Flow<List<City>> = favorites.asStateFlow()

    override suspend fun add(city: City) {
        favorites.update { current -> if (current.any { it.id == city.id }) current else current + city }
    }

    override suspend fun remove(cityId: Long) {
        favorites.update { current -> current.filterNot { it.id == cityId } }
    }
}

/** Localização fixa para previews e testes: [city] `null` simula permissão negada ou GPS desligado. */
class FakeLocationRepository(var city: City? = FakeCities.SaoPaulo) : LocationRepository {
    override suspend fun currentCity(): City? = city
}

/** Preferências em memória para previews e testes. */
class FakeSettingsRepository(initial: UserPreferences = UserPreferences()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state.asStateFlow()

    override suspend fun setUnit(unit: TemperatureUnit) = state.update { it.copy(unit = unit) }

    override suspend fun setTextSize(textSize: TextSize) = state.update { it.copy(textSize = textSize) }

    override suspend fun setLanguage(languageTag: String) = state.update { it.copy(languageTag = languageTag) }

    override suspend fun setSelectedCity(city: City?) = state.update { it.copy(selectedCity = city) }

    override suspend fun setAiInterests(interests: Set<AiInterest>) = state.update { it.copy(aiInterests = interests) }

    override suspend fun setTheme(theme: AppTheme) = state.update { it.copy(theme = theme) }

    override suspend fun setShowQuickPrompts(show: Boolean) = state.update { it.copy(showQuickPrompts = show) }
}

/** Histórico do chat em memória para previews e testes. */
class FakeChatHistoryRepository(initial: List<ChatMessage> = emptyList()) : ChatHistoryRepository {
    private val messages = MutableStateFlow(initial)
    private var lastId = initial.maxOfOrNull { it.id } ?: 0L

    override fun observeMessages(): Flow<List<ChatMessage>> = messages.asStateFlow()

    override suspend fun add(role: ChatRole, text: String): ChatMessage {
        val message = ChatMessage(++lastId, role, text, System.currentTimeMillis())
        messages.update { it + message }
        return message
    }

    override suspend fun clear() = messages.update { emptyList() }
}

/** Chave do Gemini em memória, para testes e previews. */
class FakeApiKeyRepository(private var key: String? = null) : ApiKeyRepository {
    override suspend fun get(): String? = key

    override suspend fun save(key: String) {
        this.key = key
    }

    override suspend fun delete() {
        key = null
    }
}
