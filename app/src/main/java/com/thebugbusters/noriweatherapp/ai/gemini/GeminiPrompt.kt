package com.thebugbusters.noriweatherapp.ai.gemini

import com.thebugbusters.noriweatherapp.ai.AiPreferences
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.ai.WeatherContext
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import kotlinx.serialization.json.Json

/**
 * Monta os prompts enviados ao Gemini. O modelo recebe só o [WeatherContext]
 * (sem coordenadas) e os interesses da pessoa, nunca dados pessoais.
 */
internal class GeminiPrompt(private val json: Json) {

    fun chatSystemInstruction(ctx: WeatherContext, prefs: AiPreferences): GeminiContent =
        system(
            """
            Você é o Nori, assistente do app de clima Nori Weather.
            Responda em ${languageName(prefs.languageTag)}, em tom simpático e direto, com no máximo 4 frases curtas.
            Use SOMENTE os dados de previsão abaixo; se a pergunta pedir algo que eles não cobrem
            (outra cidade, outro dia além de hoje, notícias), diga que não tem esse dado.
            Transforme números em decisões: o que vestir, se leva guarda-chuva, a melhor hora para sair.
            Se o assunto não for clima ou o dia a dia ligado ao clima, recuse com gentileza e volte ao clima.
            Não use markdown, listas nem emojis em excesso.
            ${interestsLine(prefs)}

            Previsão atual (JSON): ${json.encodeToString(WeatherContext.serializer(), ctx)}
            """.trimIndent(),
        )

    fun tipsSystemInstruction(ctx: WeatherContext, prefs: AiPreferences): GeminiContent =
        system(
            """
            Você é o Nori, assistente do app de clima Nori Weather.
            Com base SOMENTE na previsão abaixo, escreva em ${languageName(prefs.languageTag)}:
            - "summary": uma frase curta resumindo o dia;
            - "tips": de 2 a 4 dicas práticas e curtas (roupa, guarda-chuva, melhor hora para sair, UV).
            Responda apenas com JSON no formato {"summary": "...", "tips": ["...", "..."]}.
            ${interestsLine(prefs)}

            Previsão atual (JSON): ${json.encodeToString(WeatherContext.serializer(), ctx)}
            """.trimIndent(),
        )

    /**
     * Histórico no formato do Gemini: só as últimas [MAX_HISTORY] mensagens, começando
     * por uma do usuário (o Gemini espera a conversa alternando a partir do usuário).
     */
    fun chatContents(history: List<ChatMessage>): List<GeminiContent> =
        history
            .filter { it.text.isNotBlank() }
            .takeLast(MAX_HISTORY)
            .dropWhile { it.role != ChatRole.USER }
            .map { message ->
                GeminiContent(
                    role = if (message.role == ChatRole.USER) "user" else "model",
                    parts = listOf(GeminiPart(text = message.text)),
                )
            }

    private fun system(text: String) = GeminiContent(parts = listOf(GeminiPart(text = text)))

    private fun interestsLine(prefs: AiPreferences): String =
        if (prefs.interests.isEmpty()) {
            ""
        } else {
            "A pessoa se interessa por: ${prefs.interests.joinToString { it.label() }}. " +
                "Quando fizer sentido, personalize as respostas para esses interesses."
        }

    private fun languageName(tag: String): String = when (tag.take(2)) {
        "es" -> "espanhol"
        "en" -> "inglês"
        else -> "português do Brasil"
    }

    private fun AiInterest.label(): String = when (this) {
        AiInterest.WALKING -> "caminhada"
        AiInterest.SKINCARE -> "cuidados com a pele"
        AiInterest.CLOTHING -> "o que vestir"
        AiInterest.BIKE -> "andar de bicicleta"
        AiInterest.RUNNING -> "corrida"
        AiInterest.LAUNDRY -> "lavar e secar roupa"
    }

    companion object {
        /** Limite de mensagens enviadas por pergunta: segura o consumo da cota gratuita. */
        const val MAX_HISTORY = 10
    }
}
