package com.thebugbusters.noriweatherapp.ai.gemini

import com.thebugbusters.noriweatherapp.ai.AiAdvice
import com.thebugbusters.noriweatherapp.ai.AiAssistant
import com.thebugbusters.noriweatherapp.ai.AiPreferences
import com.thebugbusters.noriweatherapp.ai.ChatChunk
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.DailyTips
import com.thebugbusters.noriweatherapp.ai.TipSource
import com.thebugbusters.noriweatherapp.ai.WeatherContext
import com.thebugbusters.noriweatherapp.domain.model.TipCategory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Assistente com o Gemini, pela API REST (sem SDK: usa o OkHttp que o app já tem).
 *
 * - Chat em streaming (`streamGenerateContent?alt=sse`).
 * - Dicas do dia em JSON, guardadas em memória por contexto (mesma hora, mesma previsão).
 * - Qualquer falha vira exceção: o [com.thebugbusters.noriweatherapp.ai.FallbackAssistant]
 *   responde com as regras.
 *
 * A chave vai no header `x-goog-api-key` (nunca na URL, que aparece no log de debug).
 * [appHeaders] manda o pacote e o certificado do app, para a chave poder ser restrita
 * a este app no Google Cloud.
 */
class GeminiAssistant(
    private val client: OkHttpClient,
    private val json: Json,
    private val apiKeyProvider: suspend () -> String?,
    private val model: String,
    private val ioDispatcher: CoroutineDispatcher,
    private val baseUrl: String = BASE_URL,
    private val appHeaders: () -> Map<String, String> = { emptyMap() },
) : AiAssistant {

    private val prompt = GeminiPrompt(json)
    private val tipsCacheLock = Mutex()
    private var tipsCache: Pair<TipsCacheKey, DailyTips>? = null

    override suspend fun dailyTips(ctx: WeatherContext, prefs: AiPreferences): Result<DailyTips> {
        val apiKey = apiKeyProvider()?.takeIf { it.isNotBlank() }
            ?: return Result.failure(GeminiException(MISSING_KEY))

        val key = TipsCacheKey(ctx.copy(localTime = ctx.localTime.substringBefore(':')), prefs)
        tipsCacheLock.withLock { tipsCache?.takeIf { it.first == key }?.let { return Result.success(it.second) } }

        val request = GeminiRequest(
            systemInstruction = prompt.tipsSystemInstruction(ctx, prefs),
            contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt.tipsRequest(prefs))))),
            generationConfig = GeminiGenerationConfig(
                temperature = TEMPERATURE,
                maxOutputTokens = MAX_OUTPUT_TOKENS,
                responseMimeType = "application/json",
            ),
        )
        val tips = withContext(ioDispatcher) {
            newCall("generateContent", request, apiKey).execute().use { response ->
                if (!response.isSuccessful) throw GeminiException(response.code)
                val body = json.decodeFromString(GeminiResponse.serializer(), response.body.string())
                val payload = json.decodeFromString(GeminiTipsPayload.serializer(), body.requireText())
                if (payload.summary.isBlank() && payload.tips.isEmpty()) throw GeminiException(EMPTY_REPLY)
                DailyTips(
                    summary = payload.summary.trim(),
                    tips = payload.tips.map(String::trim),
                    source = TipSource.AI,
                    advice = buildMap {
                        payload.clothing.toAdvice()?.let { put(TipCategory.CLOTHING, it) }
                        payload.outing.toAdvice()?.let { put(TipCategory.OUTING, it) }
                        payload.windUv.toAdvice()?.let { put(TipCategory.WIND_UV, it) }
                    },
                )
            }
        }
        tipsCacheLock.withLock { tipsCache = key to tips }
        return Result.success(tips)
    }

    override fun chat(
        history: List<ChatMessage>,
        ctx: WeatherContext,
        prefs: AiPreferences,
    ): Flow<ChatChunk> = flow {
        val apiKey = apiKeyProvider()?.takeIf { it.isNotBlank() }
            ?: throw GeminiException(MISSING_KEY)

        val request = GeminiRequest(
            systemInstruction = prompt.chatSystemInstruction(ctx, prefs),
            contents = prompt.chatContents(history),
            generationConfig = GeminiGenerationConfig(
                temperature = TEMPERATURE,
                maxOutputTokens = MAX_OUTPUT_TOKENS,
            ),
        )
        val call = newCall("streamGenerateContent?alt=sse", request, apiKey)
        // A leitura do stream bloqueia: cancelar a coroutine precisa cancelar a chamada.
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { call.cancel() }
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) throw GeminiException(response.code)
                val source = response.body.source()
                var emittedAny = false
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith(SSE_DATA)) continue
                    val event = json.decodeFromString(GeminiResponse.serializer(), line.removePrefix(SSE_DATA).trim())
                    event.throwIfFailed()
                    val text = event.visibleText()
                    if (text.isNotEmpty()) {
                        emit(ChatChunk(text, isFinal = false))
                        emittedAny = true
                    }
                }
                if (!emittedAny) throw GeminiException(EMPTY_REPLY)
                emit(ChatChunk("", isFinal = true))
            }
        } finally {
            cancelHandle?.dispose()
        }
    }.flowOn(ioDispatcher)

    private fun newCall(method: String, body: GeminiRequest, apiKey: String): Call {
        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/models/$model:$method")
            .header("x-goog-api-key", apiKey)
            .apply { appHeaders().forEach { (name, value) -> header(name, value) } }
            .post(json.encodeToString(GeminiRequest.serializer(), body).toRequestBody(JsonMediaType))
            .build()
        return client.newCall(request)
    }

    /** Dica sem título ou sem texto não entra: a aba fica com as regras. */
    private fun GeminiAdvicePayload?.toAdvice(): AiAdvice? {
        if (this == null || title.isBlank() || description.isBlank()) return null
        return AiAdvice(title.trim().take(MAX_ADVICE_TITLE), description.trim().take(MAX_ADVICE_DESCRIPTION))
    }

    private fun GeminiResponse.requireText(): String {
        throwIfFailed()
        return visibleText().ifBlank { throw GeminiException(EMPTY_REPLY) }
    }

    /**
     * O stream pode trazer um erro no meio (ex.: modelo sobrecarregado) no lugar de texto.
     * Ignorar esse evento cortaria a resposta sem aviso.
     */
    private fun GeminiResponse.throwIfFailed() {
        error?.let { throw GeminiException(it.code ?: STREAM_ERROR) }
        promptFeedback?.blockReason?.let { throw GeminiException(BLOCKED) }
    }

    private data class TipsCacheKey(val ctx: WeatherContext, val prefs: AiPreferences)

    companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/"

        private const val SSE_DATA = "data:"
        private const val TEMPERATURE = 0.4

        /** Cortes de segurança: o cartão de dicas tem espaço para textos curtos. */
        private const val MAX_ADVICE_TITLE = 60
        private const val MAX_ADVICE_DESCRIPTION = 160

        /** Inclui o raciocínio do modelo; baixo demais pode cortar a resposta. */
        private const val MAX_OUTPUT_TOKENS = 2048

        /** Códigos internos de [GeminiException] que não são HTTP. */
        const val EMPTY_REPLY = -1
        const val BLOCKED = -2
        const val STREAM_ERROR = -3
        const val MISSING_KEY = -4

        private val JsonMediaType = "application/json".toMediaType()
    }
}

/**
 * Falha do Gemini. [code] é o HTTP (429 = cota gratuita esgotada, 400/403 = chave ou
 * modelo inválido, 503 = modelo sobrecarregado) ou [GeminiAssistant.EMPTY_REPLY],
 * [GeminiAssistant.BLOCKED], [GeminiAssistant.STREAM_ERROR] e [GeminiAssistant.MISSING_KEY].
 */
class GeminiException(val code: Int) : RuntimeException("Gemini falhou (código $code)")
