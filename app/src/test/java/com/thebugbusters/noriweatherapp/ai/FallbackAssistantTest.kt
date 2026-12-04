package com.thebugbusters.noriweatherapp.ai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FallbackAssistantTest {

    private val context = WeatherContext(
        cityName = "São Paulo",
        localTime = "14:20",
        temperatureC = 18,
        feelsLikeC = 17,
        condition = "nublado",
        maxC = 22,
        minC = 16,
        rainChanceByHour = mapOf("17h" to 80),
        windKmh = 12,
        uvIndex = 5,
        aqi = 42,
        bestWindow = null,
    )
    private val prefs = AiPreferences(emptySet())

    @Test
    fun `dicas usam o fallback quando o primario falha`() = runTest {
        val assistant = FallbackAssistant(primary = FailingAssistant(), fallback = RuleBasedAssistant())

        val tips = assistant.dailyTips(context, prefs).getOrThrow()

        assertEquals(TipSource.RULES, tips.source)
    }

    @Test
    fun `chat usa o fallback quando o primario falha antes de responder`() = runTest {
        val assistant = FallbackAssistant(primary = FailingAssistant(), fallback = FixedAssistant("regras"))

        val chunks = assistant.chat(emptyList(), context, prefs).toList()

        assertEquals(listOf("regras"), chunks.map { it.text })
    }

    @Test
    fun `chat nao mistura respostas quando o primario falha no meio`() = runTest {
        val assistant = FallbackAssistant(primary = FailsMidwayAssistant(), fallback = FixedAssistant("regras"))
        val received = mutableListOf<String>()

        val error = runCatching {
            assistant.chat(emptyList(), context, prefs).collect { received += it.text }
        }.exceptionOrNull()

        assertEquals(listOf("Olá"), received)
        assertTrue(error is IllegalStateException)
    }

    private class FailingAssistant : AiAssistant {
        override suspend fun dailyTips(ctx: WeatherContext, prefs: AiPreferences): Result<DailyTips> =
            Result.failure(IllegalStateException("cota esgotada"))

        override fun chat(history: List<ChatMessage>, ctx: WeatherContext, prefs: AiPreferences): Flow<ChatChunk> =
            flow { throw IllegalStateException("cota esgotada") }
    }

    private class FailsMidwayAssistant : AiAssistant {
        override suspend fun dailyTips(ctx: WeatherContext, prefs: AiPreferences): Result<DailyTips> =
            error("não usado")

        override fun chat(history: List<ChatMessage>, ctx: WeatherContext, prefs: AiPreferences): Flow<ChatChunk> =
            flow {
                emit(ChatChunk("Olá", isFinal = false))
                throw IllegalStateException("conexão caiu")
            }
    }

    private class FixedAssistant(private val reply: String) : AiAssistant {
        override suspend fun dailyTips(ctx: WeatherContext, prefs: AiPreferences): Result<DailyTips> =
            Result.success(DailyTips(reply, emptyList(), TipSource.RULES))

        override fun chat(history: List<ChatMessage>, ctx: WeatherContext, prefs: AiPreferences): Flow<ChatChunk> =
            flowOf(ChatChunk(reply, isFinal = true))
    }
}
