package com.thebugbusters.noriweatherapp.ai.gemini

import kotlinx.serialization.Serializable

/*
 * DTOs da API REST do Gemini (`generateContent` e `streamGenerateContent`).
 * Só os campos que o app usa; o resto da resposta é ignorado pelo JSON tolerante.
 */

@Serializable
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val systemInstruction: GeminiContent? = null,
    val generationConfig: GeminiGenerationConfig? = null,
)

@Serializable
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart> = emptyList(),
)

@Serializable
data class GeminiPart(
    val text: String? = null,
    /** `true` quando o pedaço é raciocínio do modelo, que não vai para a tela. */
    val thought: Boolean? = null,
)

@Serializable
data class GeminiGenerationConfig(
    val temperature: Double? = null,
    val maxOutputTokens: Int? = null,
    val responseMimeType: String? = null,
)

@Serializable
data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val promptFeedback: GeminiPromptFeedback? = null,
    val error: GeminiError? = null,
)

@Serializable
data class GeminiError(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null,
)

@Serializable
data class GeminiCandidate(
    val content: GeminiContent? = null,
    val finishReason: String? = null,
)

@Serializable
data class GeminiPromptFeedback(val blockReason: String? = null)

/** Formato pedido ao Gemini nas dicas do dia (`responseMimeType = application/json`). */
@Serializable
data class GeminiTipsPayload(
    val summary: String = "",
    val tips: List<String> = emptyList(),
    /** Uma dica por aba da tela Clima; faltando, a tela usa as regras naquela aba. */
    val clothing: GeminiAdvicePayload? = null,
    val outing: GeminiAdvicePayload? = null,
    val windUv: GeminiAdvicePayload? = null,
)

@Serializable
data class GeminiAdvicePayload(
    val title: String = "",
    val description: String = "",
)

/** Texto visível da resposta: junta as partes e descarta o raciocínio. */
internal fun GeminiResponse.visibleText(): String =
    candidates.firstOrNull()?.content?.parts.orEmpty()
        .filter { it.thought != true }
        .mapNotNull { it.text }
        .joinToString("")
