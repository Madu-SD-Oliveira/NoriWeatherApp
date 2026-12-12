package com.thebugbusters.noriweatherapp.domain.repository

import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.AppTheme
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.model.TextSize
import com.thebugbusters.noriweatherapp.domain.model.UserPreferences
import com.thebugbusters.noriweatherapp.domain.model.Weather
import kotlinx.coroutines.flow.Flow

interface WeatherRepository {
    /**
     * Offline first: emite o cache (com `isStale` se tiver mais de 30 min), atualiza pela rede
     * e emite o dado novo. Se a rede falhar e houver cache, reemite o cache com
     * `refreshFailed = true`; sem cache, emite [DataResult.Failure]. O flow termina depois
     * da tentativa pela rede. Coletar de novo força uma nova atualização.
     */
    fun observeWeather(city: City): Flow<DataResult<Weather>>

    /**
     * Condição atual de várias cidades em uma única requisição. Chave: [City.id].
     * Cidade sem temperatura ou condição na resposta fica de fora do mapa.
     */
    suspend fun currentConditions(cities: List<City>): DataResult<Map<Long, CurrentSnapshot>>
}

interface GeocodingRepository {
    suspend fun search(query: String): DataResult<List<City>>
}

interface LocationRepository {
    /**
     * Cidade onde o aparelho está, pela localização aproximada. `null` sem permissão,
     * com a localização desligada ou se nenhuma cidade for encontrada.
     */
    suspend fun currentCity(): City?
}

interface FavoritesRepository {
    fun observeFavorites(): Flow<List<City>>

    suspend fun add(city: City)

    suspend fun remove(cityId: Long)
}

interface SettingsRepository {
    val preferences: Flow<UserPreferences>

    suspend fun setUnit(unit: TemperatureUnit)

    suspend fun setTextSize(textSize: TextSize)

    suspend fun setLanguage(languageTag: String)

    /** `null` volta ao automático: localização do aparelho ou, sem ela, a cidade padrão. */
    suspend fun setSelectedCity(city: City?)

    suspend fun setAiInterests(interests: Set<AiInterest>)

    suspend fun setTheme(theme: AppTheme)

    suspend fun setShowQuickPrompts(show: Boolean)
}

/**
 * Histórico do chat salvo no aparelho (tabela `chat_message`), separado por dono.
 * Guarda só as mensagens completas: a resposta em streaming entra quando termina.
 */
interface ChatHistoryRepository {
    fun observeMessages(): Flow<List<ChatMessage>>

    /** Salva e devolve a mensagem com o id gerado pelo banco. */
    suspend fun add(role: ChatRole, text: String): ChatMessage

    suspend fun clear()
}

/** Chave do Gemini que a pessoa salvou no app (tabela `api_key`), separada por dono. */
interface ApiKeyRepository {
    /** `null` quando a pessoa não salvou chave. */
    suspend fun get(): String?

    suspend fun save(key: String)

    suspend fun delete()
}

/** Confere se uma chave do Gemini funciona, antes de salvar. */
fun interface ApiKeyValidator {
    /** `true` se a API aceitou a chave; `false` se recusou ou não respondeu. */
    suspend fun isValid(key: String): Boolean
}
