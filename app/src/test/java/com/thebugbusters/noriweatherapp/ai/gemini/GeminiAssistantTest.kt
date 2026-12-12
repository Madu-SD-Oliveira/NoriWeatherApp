package com.thebugbusters.noriweatherapp.ai.gemini

import com.thebugbusters.noriweatherapp.ai.AiAdvice
import com.thebugbusters.noriweatherapp.ai.AiPreferences
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.ai.TipSource
import com.thebugbusters.noriweatherapp.ai.WeatherContext
import com.thebugbusters.noriweatherapp.core.network.NetworkJson
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.model.TipCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GeminiAssistantTest {

    private lateinit var server: MockWebServer
    private lateinit var assistant: GeminiAssistant

    private val context = WeatherContext(
        cityName = "São Paulo",
        localTime = "14:20",
        temperatureC = 18,
        feelsLikeC = 17,
        condition = "nublado",
        maxC = 22,
        minC = 16,
        rainChanceByHour = mapOf("15h" to 10, "17h" to 80),
        windKmh = 12,
        uvIndex = 5,
        aqi = 42,
        bestWindow = null,
    )
    private val prefs = AiPreferences(setOf(AiInterest.BIKE))

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        assistant = GeminiAssistant(
            client = OkHttpClient(),
            json = NetworkJson,
            apiKeyProvider = { "chave-teste" },
            model = "modelo-teste",
            ioDispatcher = Dispatchers.Unconfined,
            baseUrl = server.url("/v1beta/").toString(),
            appHeaders = { mapOf("X-Android-Package" to "com.exemplo") },
        )
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `chat junta os pedacos do streaming e ignora o raciocinio`() = runTest {
        server.enqueue(sse(chunk("Sim, "), thought("pensando..."), chunk("leve guarda-chuva.")))

        val chunks = assistant.chat(history("Preciso de guarda-chuva?"), context, prefs).toList()

        assertEquals("Sim, leve guarda-chuva.", chunks.joinToString("") { it.text })
        assertTrue(chunks.last().isFinal)
    }

    @Test
    fun `chat manda a chave no header e nunca na url`() = runTest {
        server.enqueue(sse(chunk("Oi")))

        assistant.chat(history("Oi"), context, prefs).toList()

        val request = server.takeRequest()
        assertEquals("chave-teste", request.headers["x-goog-api-key"])
        assertEquals("com.exemplo", request.headers["X-Android-Package"])
        val url = request.url.toString()
        assertTrue(url.endsWith("/v1beta/models/modelo-teste:streamGenerateContent?alt=sse"))
        assertFalse(url.contains("chave-teste"))
    }

    @Test
    fun `chat envia a previsao e os interesses, sem coordenadas`() = runTest {
        server.enqueue(sse(chunk("Oi")))

        assistant.chat(history("Oi"), context, prefs).toList()

        val body = server.takeRequest().body?.utf8().orEmpty()
        assertTrue(body.contains("São Paulo"))
        assertTrue(body.contains("andar de bicicleta"))
        assertFalse(body.contains("latitude"))
        assertFalse(body.contains("longitude"))
    }

    @Test
    fun `chat limita o historico e comeca pelo usuario`() = runTest {
        server.enqueue(sse(chunk("Oi")))
        val longHistory = (1..15).map { i ->
            ChatMessage(i.toLong(), if (i % 2 == 1) ChatRole.USER else ChatRole.ASSISTANT, "mensagem $i", 0L)
        }

        assistant.chat(longHistory, context, prefs).toList()

        val request = NetworkJson.decodeFromString(
            GeminiRequest.serializer(),
            server.takeRequest().body?.utf8().orEmpty(),
        )
        assertTrue(request.contents.size <= GeminiPrompt.MAX_HISTORY)
        assertEquals("user", request.contents.first().role)
        assertEquals("mensagem 15", request.contents.last().parts.single().text)
    }

    @Test
    fun `cota esgotada vira GeminiException com o codigo`() = runTest {
        server.enqueue(MockResponse.Builder().code(429).build())

        val error = runCatching { assistant.chat(history("Oi"), context, prefs).toList() }.exceptionOrNull()

        assertEquals(429, (error as GeminiException).code)
    }

    @Test
    fun `erro no meio do stream vira excecao em vez de cortar a resposta calado`() = runTest {
        val overloaded = """{"error":{"code":503,"message":"The model is overloaded.","status":"UNAVAILABLE"}}"""
        server.enqueue(sse(chunk("Sim,"), overloaded))
        val received = mutableListOf<String>()

        val error = runCatching {
            assistant.chat(history("Oi"), context, prefs).collect { received += it.text }
        }.exceptionOrNull()

        assertEquals(listOf("Sim,"), received)
        assertEquals(503, (error as GeminiException).code)
    }

    @Test
    fun `resposta vazia vira erro para o fallback assumir`() = runTest {
        server.enqueue(sse(thought("só pensei")))

        val error = runCatching { assistant.chat(history("Oi"), context, prefs).toList() }.exceptionOrNull()

        assertEquals(GeminiAssistant.EMPTY_REPLY, (error as GeminiException).code)
    }

    @Test
    fun `dicas leem o JSON e ficam em cache na mesma hora`() = runTest {
        val tipsJson = """{"summary":"Dia nublado","tips":["Leve guarda-chuva","Vá de bike até as 16h"]}"""
        server.enqueue(MockResponse.Builder().code(200).body(response(tipsJson)).build())

        val first = assistant.dailyTips(context, prefs).getOrThrow()
        val second = assistant.dailyTips(context.copy(localTime = "14:50"), prefs).getOrThrow()

        assertEquals(TipSource.AI, first.source)
        assertEquals(listOf("Leve guarda-chuva", "Vá de bike até as 16h"), first.tips)
        assertEquals(first, second)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `dicas trazem uma dica por aba da tela Clima e descartam a incompleta`() = runTest {
        val tipsJson = """{"summary":"Dia nublado","tips":["Leve guarda-chuva"],
            "clothing":{"title":"Jaqueta leve","description":"Fresco de manhã e chuva às 17h."},
            "outing":{"title":"Saia antes das 17h","description":""},
            "windUv":{"title":"UV moderado","description":"Protetor solar ao meio-dia."}}"""
        server.enqueue(MockResponse.Builder().code(200).body(response(tipsJson)).build())

        val tips = assistant.dailyTips(context, prefs).getOrThrow()

        assertEquals(AiAdvice("Jaqueta leve", "Fresco de manhã e chuva às 17h."), tips.advice[TipCategory.CLOTHING])
        assertEquals(null, tips.advice[TipCategory.OUTING])
        assertEquals("UV moderado", tips.advice[TipCategory.WIND_UV]?.title)
    }

    @Test
    fun `prompt pede o idioma e a unidade do app`() = runTest {
        server.enqueue(sse(chunk("Hi")))

        assistant.chat(
            history("Hi"),
            context,
            AiPreferences(emptySet(), AppLanguage.ENGLISH, TemperatureUnit.FAHRENHEIT),
        ).toList()

        val body = server.takeRequest().body?.utf8().orEmpty()
        assertTrue(body.contains("inglês"))
        assertTrue(body.contains("Fahrenheit"))
    }

    private fun history(question: String) =
        listOf(ChatMessage(1L, ChatRole.USER, question, 0L))

    private fun sse(vararg events: String) = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "text/event-stream")
        .body(events.joinToString("") { "data: $it\r\n\r\n" })
        .build()

    private fun chunk(text: String) = response(text)

    private fun thought(text: String) =
        """{"candidates":[{"content":{"role":"model","parts":[{"text":${quote(text)},"thought":true}]}}]}"""

    private fun response(text: String) =
        """{"candidates":[{"content":{"role":"model","parts":[{"text":${quote(text)}}]}}]}"""

    private fun quote(text: String) = NetworkJson.encodeToString(String.serializer(), text)
}
