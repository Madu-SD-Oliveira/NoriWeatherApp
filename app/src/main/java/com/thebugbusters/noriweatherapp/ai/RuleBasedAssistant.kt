package com.thebugbusters.noriweatherapp.ai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Assistente offline, baseado em regras. É o padrão do MVP e o fallback quando a IA falha.
 *
 * Esqueleto da fase 1: as regras de verdade (`domain/rules/TipRules`) entram na fase 2
 * e o chat por regras na fase 5.
 */
class RuleBasedAssistant : AiAssistant {

    override suspend fun dailyTips(ctx: WeatherContext, prefs: AiPreferences): Result<DailyTips> =
        Result.success(
            DailyTips(
                summary = "${ctx.cityName}: ${ctx.temperatureC}°, ${ctx.condition}.",
                tips = emptyList(),
                source = TipSource.RULES,
            ),
        )

    override fun chat(
        history: List<ChatMessage>,
        ctx: WeatherContext,
        prefs: AiPreferences,
    ): Flow<ChatChunk> = flowOf(
        ChatChunk(
            text = "Agora em ${ctx.cityName}: ${ctx.temperatureC}°, ${ctx.condition}. " +
                "As respostas personalizadas chegam em breve.",
            isFinal = true,
        ),
    )
}
