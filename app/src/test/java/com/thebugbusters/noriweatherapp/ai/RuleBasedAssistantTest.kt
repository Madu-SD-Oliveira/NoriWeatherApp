package com.thebugbusters.noriweatherapp.ai

import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleBasedAssistantTest {

    private val assistant = RuleBasedAssistant()
    private val prefs = AiPreferences(emptySet())
    private val context = WeatherContext(
        cityName = "São Paulo",
        localTime = "14:20",
        temperatureC = 18,
        feelsLikeC = 17,
        condition = "nublado",
        maxC = 22,
        minC = 16,
        rainChanceByHour = mapOf("14h" to 10, "15h" to 20, "17h" to 80),
        windKmh = 12,
        uvIndex = 7,
        aqi = 42,
        bestWindow = null,
    )

    private suspend fun ask(question: String, ctx: WeatherContext = context): String =
        assistant.chat(listOf(ChatMessage(1L, ChatRole.USER, question, 0L)), ctx, prefs).single().text

    @Test
    fun `guarda-chuva cita a hora da chuva`() = runTest {
        assertTrue(ask("Preciso levar GUARDA-CHUVA?").contains("17h"))
    }

    @Test
    fun `sem chuva prevista libera o guarda-chuva`() = runTest {
        val dry = context.copy(rainChanceByHour = mapOf("14h" to 0, "15h" to 10))
        assertTrue(ask("Vai chover?", dry).startsWith("Sem chuva"))
    }

    @Test
    fun `atividade sugere sair antes da chuva`() = runTest {
        assertTrue(ask("Dá pra andar de bicicleta?").contains("até umas 17h"))
    }

    @Test
    fun `UV alto recomenda protetor, mesmo com acento`() = runTest {
        assertTrue(ask("Preciso de protetor solar? Tô na praia").contains("protetor solar"))
    }

    @Test
    fun `pergunta generica recebe o resumo`() = runTest {
        assertTrue(ask("Como está agora?").startsWith("Agora em São Paulo: 18°"))
    }

    @Test
    fun `responde no idioma e na unidade do app`() = runTest {
        val english = AiPreferences(emptySet(), AppLanguage.ENGLISH, TemperatureUnit.FAHRENHEIT)
        val reply = assistant.chat(listOf(ChatMessage(1L, ChatRole.USER, "How is it now?", 0L)), context, english)
            .single().text

        // 18 °C = 64 °F; a condição também sai traduzida.
        assertTrue(reply.startsWith("Right now in São Paulo: 64°F"))
        assertTrue(reply.contains("cloudy"))
    }

    @Test
    fun `entende a pergunta em espanhol`() = runTest {
        val spanish = AiPreferences(emptySet(), AppLanguage.SPANISH)
        val reply = assistant.chat(listOf(ChatMessage(1L, ChatRole.USER, "¿Necesito paraguas?", 0L)), context, spanish)
            .single().text

        assertTrue(reply.contains("17:00"))
        assertTrue(reply.contains("paraguas"))
    }

    @Test
    fun `dicas do dia vem das regras`() = runTest {
        val tips = assistant.dailyTips(context, prefs).getOrThrow()
        assertEquals(TipSource.RULES, tips.source)
        assertEquals(3, tips.tips.size)
    }
}
