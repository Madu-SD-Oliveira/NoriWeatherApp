package com.thebugbusters.noriweatherapp.ai

import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.model.TipCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/**
 * Contrato do assistente (seção 11.1). O ViewModel só conhece esta interface:
 * trocar regras por Gemini é uma linha no módulo Koin.
 */
interface AiAssistant {
    suspend fun dailyTips(ctx: WeatherContext, prefs: AiPreferences): Result<DailyTips>

    fun chat(history: List<ChatMessage>, ctx: WeatherContext, prefs: AiPreferences): Flow<ChatChunk>
}

/**
 * Resumo enxuto da previsão enviado à IA (seção 11.2).
 * Nunca inclui coordenadas exatas, identificadores do aparelho ou dados pessoais.
 */
@Serializable
data class WeatherContext(
    val cityName: String,
    val localTime: String,
    val temperatureC: Int,
    val feelsLikeC: Int,
    val condition: String,
    val maxC: Int,
    val minC: Int,
    /** Chance de chuva por faixa de horário, ex.: "17h" → 80. */
    val rainChanceByHour: Map<String, Int>,
    val windKmh: Int,
    val uvIndex: Int,
    val aqi: Int?,
    val bestWindow: String?,
    /** De onde veio [temperatureC]: estação que mediu ou `null` quando é previsão do modelo. */
    val temperatureSource: String? = null,
)

/**
 * O que personaliza as respostas: interesses, idioma do app e unidade de temperatura.
 * O [WeatherContext] vai sempre em Celsius; o assistente converte quando [unit] é Fahrenheit.
 */
data class AiPreferences(
    val interests: Set<AiInterest>,
    val language: AppLanguage = AppLanguage.PORTUGUESE,
    val unit: TemperatureUnit = TemperatureUnit.CELSIUS,
)

enum class TipSource { RULES, AI }

/** Dica da IA para uma aba do cartão de dicas da tela Clima (Roupa, Saída, Vento & UV). */
data class AiAdvice(val title: String, val description: String)

data class DailyTips(
    val summary: String,
    val tips: List<String>,
    val source: TipSource,
    /** Dicas por aba da tela Clima. Vazio nas regras: a tela usa o `TipRules`. */
    val advice: Map<TipCategory, AiAdvice> = emptyMap(),
)

enum class ChatRole { USER, ASSISTANT }

data class ChatMessage(
    val id: Long,
    val role: ChatRole,
    val text: String,
    val createdAtMillis: Long,
)

/** Pedaço de resposta em streaming. [isFinal] marca o fim da resposta. */
data class ChatChunk(
    val text: String,
    val isFinal: Boolean,
)
