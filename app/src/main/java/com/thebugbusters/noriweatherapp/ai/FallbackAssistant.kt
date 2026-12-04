package com.thebugbusters.noriweatherapp.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * Usa [primary] (ex.: Gemini) e, se ele falhar, responde com [fallback] (regras).
 *
 * No chat, só cai para o fallback se a falha acontecer antes do primeiro pedaço da resposta;
 * depois disso, misturar duas respostas confundiria o usuário, então o erro é repassado.
 */
class FallbackAssistant(
    private val primary: AiAssistant,
    private val fallback: AiAssistant,
) : AiAssistant {

    override suspend fun dailyTips(ctx: WeatherContext, prefs: AiPreferences): Result<DailyTips> {
        val result = try {
            primary.dailyTips(ctx, prefs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
        return if (result.isSuccess) result else fallback.dailyTips(ctx, prefs)
    }

    override fun chat(
        history: List<ChatMessage>,
        ctx: WeatherContext,
        prefs: AiPreferences,
    ): Flow<ChatChunk> = flow {
        var emittedAny = false
        primary.chat(history, ctx, prefs)
            .catch { error ->
                if (emittedAny) throw error
                emitAll(fallback.chat(history, ctx, prefs))
            }
            .collect { chunk ->
                emittedAny = true
                emit(chunk)
            }
    }
}
